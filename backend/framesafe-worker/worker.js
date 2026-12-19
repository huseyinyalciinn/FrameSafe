/**
 * FpsPal (FrameSafe) Community Profile Voting, In-App Feedback & Catalog Manifest API
 * (Cloudflare Worker + D1)
 *
 * Endpoints:
 *   GET  /health
 *   GET  /v1/catalog/manifest.json
 *   GET  /v1/votes?profileId=...&socKey=...&tier=...
 *   POST /v1/votes
 *   POST /v1/feedback
 *
 * Privacy-by-design: zero user accounts, zero AD_ID/ANDROID_ID, zero raw IP persistence.
 */

const VALID_PROFILE_ID = /^[a-z0-9_]{3,64}$/;
const VALID_SOC_KEY = /^[a-z0-9_-]{2,48}$/;
const VALID_GAME_ID = /^[a-z0-9_-]{0,64}$/;
const VALID_VOTER_HASH = /^[0-9a-f]{64}$/;
const VALID_TIERS = new Set(["TIER_S", "TIER_A", "TIER_B", "TIER_C", "TIER_D"]);
const VALID_VOTES = new Set(["STABLE", "HEATED"]);
const VALID_FEEDBACK_CATEGORIES = new Set([
  "GAME_REQUEST",
  "RECIPE_TUNE",
  "BUG",
  "IDEA",
]);
const VALID_MEMBERSHIP_TIERS = new Set(["FREE", "PRO", "BEAST_PRO"]);
const VALID_ELITE_THEMES = new Set([
  "CLASSIC",
  "ELITE_GOLD",
  "BEAST_CRIMSON",
  "CYBER_EMERALD",
]);
const VALID_EMAIL = /^[^\s@]{1,64}@[^\s@]{1,120}\.[^\s@]{2,24}$/;
const VALID_PURCHASE_TOKEN = /^[A-Za-z0-9._:-]{16,1024}$/;
const TIER_RANK = { FREE: 0, PRO: 1, BEAST_PRO: 2 };
const PLAY_SKU_CATALOG = {
  fpspal_pro_monthly: { productType: "subs", tier: "PRO" },
  fpspal_pro_season_3m: { productType: "subs", tier: "PRO" },
  fpspal_pro_lifetime: { productType: "inapp", tier: "PRO" },
  fpspal_beast_pro_season_3m: { productType: "subs", tier: "BEAST_PRO" },
  fpspal_beast_pro_lifetime: { productType: "inapp", tier: "BEAST_PRO" },
};
const ACTIVE_SUBSCRIPTION_STATES = new Set([
  "SUBSCRIPTION_STATE_ACTIVE",
  "SUBSCRIPTION_STATE_IN_GRACE_PERIOD",
]);

let cachedGoogleAuth = {
  clientEmail: "",
  accessToken: "",
  expiresAtMs: 0,
};

const MAX_BODY_BYTES = 2048;
const MAX_FEEDBACK_BODY_BYTES = 4096;
const MAX_ACCOUNT_BODY_BYTES = 8192;
const MAX_WRITES_PER_HOUR = 30;
const MAX_FEEDBACK_PER_HOUR = 12;
const MAX_ACCOUNT_SYNC_PER_HOUR = 60;
const MIN_FEEDBACK_CHARS = 3;
const MAX_FEEDBACK_CHARS = 1000;

let feedbackTableEnsured = false;
let accountsTableEnsured = false;

async function ensureAccountsTable(db) {
  if (accountsTableEnsured) return;
  await db
    .prepare(
      "CREATE TABLE IF NOT EXISTS user_accounts (" +
        "account_key TEXT PRIMARY KEY, " +
        "email_masked TEXT NOT NULL, " +
        "display_name TEXT NOT NULL DEFAULT '', " +
        "tier TEXT NOT NULL DEFAULT 'FREE' CHECK (tier IN ('FREE', 'PRO', 'BEAST_PRO')), " +
        "active_sku TEXT NOT NULL DEFAULT '', " +
        "elite_theme TEXT NOT NULL DEFAULT 'CLASSIC', " +
        "saved_modes_json TEXT NOT NULL DEFAULT '{}', " +
        "custom_games_json TEXT NOT NULL DEFAULT '[]', " +
        "welcome_sent_at INTEGER NOT NULL DEFAULT 0, " +
        "purchase_verified INTEGER NOT NULL DEFAULT 0, " +
        "purchase_token_hash TEXT NOT NULL DEFAULT '', " +
        "expiry_time_ms INTEGER NOT NULL DEFAULT 0, " +
        "founder_tester INTEGER NOT NULL DEFAULT 0, " +
        "updated_at INTEGER NOT NULL" +
        ") WITHOUT ROWID"
    )
    .run();
  for (const ddl of [
    "ALTER TABLE user_accounts ADD COLUMN purchase_verified INTEGER NOT NULL DEFAULT 0",
    "ALTER TABLE user_accounts ADD COLUMN purchase_token_hash TEXT NOT NULL DEFAULT ''",
    "ALTER TABLE user_accounts ADD COLUMN expiry_time_ms INTEGER NOT NULL DEFAULT 0",
    "ALTER TABLE user_accounts ADD COLUMN founder_tester INTEGER NOT NULL DEFAULT 0",
  ]) {
    try {
      await db.prepare(ddl).run();
    } catch {
      // Column already exists on upgraded D1 databases
    }
  }
  await db
    .prepare(
      "UPDATE user_accounts SET tier = 'FREE', active_sku = '', elite_theme = 'CLASSIC' WHERE purchase_verified = 0 AND tier != 'FREE'"
    )
    .run();
  accountsTableEnsured = true;
}

function maskEmail(email) {
  const [local, domain] = email.split("@");
  if (!local || !domain) return "***";
  const prefix = local.slice(0, Math.min(2, local.length));
  return `${prefix}***@${domain}`;
}

async function ensureFeedbackTable(db) {
  if (feedbackTableEnsured) return;
  await db
    .prepare(
      "CREATE TABLE IF NOT EXISTS user_feedback (" +
        "feedback_id TEXT PRIMARY KEY, " +
        "category TEXT NOT NULL CHECK (category IN ('GAME_REQUEST', 'RECIPE_TUNE', 'BUG', 'IDEA')), " +
        "message TEXT NOT NULL, " +
        "game_id TEXT NOT NULL DEFAULT '', " +
        "soc_key TEXT NOT NULL DEFAULT '', " +
        "tier TEXT NOT NULL DEFAULT '', " +
        "device_model TEXT NOT NULL DEFAULT '', " +
        "app_version TEXT NOT NULL DEFAULT '0.3.0', " +
        "locale TEXT NOT NULL DEFAULT 'en', " +
        "created_at INTEGER NOT NULL" +
        ") WITHOUT ROWID"
    )
    .run();
  feedbackTableEnsured = true;
}

const CATALOG_MANIFEST = {
  schemaVersion: 1,
  catalogVersion: "2026.12.19.1",
  profilesUrl:
    "https://raw.githubusercontent.com/huseyinyalciinn/FrameSafe/master/app/src/main/assets/profiles_v1.json",
  sha256: "7515b1909ae0e0c93f2dbb420ded257bb50f0976ac9608e2de7214ee0e90712b",
};

function jsonResponse(body, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "X-Content-Type-Options": "nosniff",
      ...extraHeaders,
    },
  });
}

async function sha256Hex(input) {
  const bytes = new TextEncoder().encode(input);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function readBoundedJson(request, maxBytes) {
  const contentLength = request.headers.get("content-length");
  if (contentLength !== null) {
    const parsedLen = Number(contentLength);
    if (!Number.isFinite(parsedLen) || parsedLen < 0 || parsedLen > maxBytes) {
      return { error: "Payload too large", status: 413 };
    }
  }
  const reader = request.body?.getReader();
  if (!reader) {
    return { error: "Empty request body", status: 400 };
  }
  const chunks = [];
  let total = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel();
        return { error: "Payload too large", status: 413 };
      }
      chunks.push(value);
    }
  } catch {
    return { error: "Failed to read request body", status: 400 };
  }

  const merged = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    merged.set(chunk, offset);
    offset += chunk.byteLength;
  }

  try {
    const text = new TextDecoder("utf-8", { fatal: true }).decode(merged);
    return { data: JSON.parse(text) };
  } catch {
    return { error: "Invalid JSON payload", status: 400 };
  }
}

async function checkHourlyRateLimit(env, ctx, request, saltSuffix, maxHits) {
  const nowMs = Date.now();
  const windowHour = Math.floor(nowMs / 3600000);
  const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
  const ipBucket = await sha256Hex(`${clientIp}:${windowHour}:${saltSuffix}`);

  const rlRow = await env.DB.prepare(
    "INSERT INTO rate_limits (ip_bucket, window_hour, hit_count) VALUES (?1, ?2, 1) " +
      "ON CONFLICT(ip_bucket, window_hour) DO UPDATE SET hit_count = hit_count + 1 " +
      "RETURNING hit_count"
  )
    .bind(ipBucket, windowHour)
    .first();

  ctx.waitUntil(
    env.DB.prepare("DELETE FROM rate_limits WHERE window_hour < ?1")
      .bind(windowHour - 2)
      .run()
  );

  return !(rlRow && Number(rlRow.hit_count) > maxHits);
}

function buildVoteCacheKey(origin, profileId, socKey, tier) {
  const url = new URL("/v1/votes", origin);
  url.searchParams.set("profileId", profileId);
  url.searchParams.set("socKey", socKey);
  url.searchParams.set("tier", tier);
  return new Request(url.toString(), { method: "GET" });
}

async function fetchTallies(db, profileId, socKey, tier) {
  const socBucket = `soc:${socKey}`;
  const tierBucket = `tier:${tier}`;
  const { results } = await db
    .prepare(
      "SELECT bucket_key, stable_count, heated_count FROM vote_tallies WHERE profile_id = ?1 AND bucket_key IN (?2, ?3)"
    )
    .bind(profileId, socBucket, tierBucket)
    .all();

  let socStable = 0;
  let socHeated = 0;
  let tierStable = 0;
  let tierHeated = 0;

  for (const row of results || []) {
    if (row.bucket_key === socBucket) {
      socStable = Number(row.stable_count) || 0;
      socHeated = Number(row.heated_count) || 0;
    } else if (row.bucket_key === tierBucket) {
      tierStable = Number(row.stable_count) || 0;
      tierHeated = Number(row.heated_count) || 0;
    }
  }

  return {
    profileId,
    socKey,
    tier,
    socStable,
    socHeated,
    tierStable,
    tierHeated,
  };
}

async function handleGetVotes(request, url, env, ctx) {
  const profileId = (url.searchParams.get("profileId") || "").trim();
  const socKey = (url.searchParams.get("socKey") || "").trim();
  const tier = (url.searchParams.get("tier") || "").trim();

  if (
    !VALID_PROFILE_ID.test(profileId) ||
    !VALID_SOC_KEY.test(socKey) ||
    !VALID_TIERS.has(tier)
  ) {
    return jsonResponse({ error: "Invalid profileId, socKey, or tier" }, 400);
  }

  const cache = caches.default;
  const cacheKey = buildVoteCacheKey(url.origin, profileId, socKey, tier);
  const cached = await cache.match(cacheKey);
  if (cached) {
    return cached;
  }

  const summary = await fetchTallies(env.DB, profileId, socKey, tier);
  const response = jsonResponse(summary, 200, {
    "Cache-Control": "public, max-age=30, s-maxage=120",
  });
  ctx.waitUntil(cache.put(cacheKey, response.clone()));
  return response;
}

async function handlePostVotes(request, url, env, ctx) {
  const parsed = await readBoundedJson(request, MAX_BODY_BYTES);
  if (parsed.error) {
    return jsonResponse({ error: parsed.error }, parsed.status);
  }

  const body = parsed.data;
  if (!body || typeof body !== "object") {
    return jsonResponse({ error: "Expected JSON object" }, 400);
  }

  const profileId = typeof body.profileId === "string" ? body.profileId.trim() : "";
  const socKey = typeof body.socKey === "string" ? body.socKey.trim() : "";
  const tier = typeof body.tier === "string" ? body.tier.trim() : "";
  const vote = typeof body.vote === "string" ? body.vote.trim() : "";
  const voterHash = typeof body.voterHash === "string" ? body.voterHash.trim() : "";
  const appVersion =
    typeof body.appVersion === "string"
      ? body.appVersion.trim().slice(0, 24) || "0.2.0"
      : "0.2.0";

  if (
    !VALID_PROFILE_ID.test(profileId) ||
    !VALID_SOC_KEY.test(socKey) ||
    !VALID_TIERS.has(tier) ||
    !VALID_VOTES.has(vote) ||
    !VALID_VOTER_HASH.test(voterHash)
  ) {
    return jsonResponse({ error: "Invalid vote payload fields" }, 400);
  }

  const allowed = await checkHourlyRateLimit(
    env,
    ctx,
    request,
    "framesafe-rl-v1",
    MAX_WRITES_PER_HOUR
  );
  if (!allowed) {
    return jsonResponse(
      { error: "Rate limit exceeded. Please try again later." },
      429,
      { "Retry-After": "3600" }
    );
  }

  const nowMs = Date.now();
  const existing = await env.DB.prepare(
    "SELECT vote FROM profile_votes WHERE profile_id = ?1 AND soc_key = ?2 AND voter_hash = ?3"
  )
    .bind(profileId, socKey, voterHash)
    .first();

  const existingVote = existing?.vote || null;
  if (existingVote !== vote) {
    const socBucket = `soc:${socKey}`;
    const tierBucket = `tier:${tier}`;
    const statements = [];

    if (existingVote === null) {
      const stableInc = vote === "STABLE" ? 1 : 0;
      const heatedInc = vote === "HEATED" ? 1 : 0;

      statements.push(
        env.DB.prepare(
          "INSERT INTO profile_votes (profile_id, soc_key, tier, voter_hash, vote, app_version, updated_at) " +
            "VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)"
        ).bind(profileId, socKey, tier, voterHash, vote, appVersion, nowMs)
      );

      for (const bucket of [socBucket, tierBucket]) {
        statements.push(
          env.DB.prepare(
            "INSERT INTO vote_tallies (profile_id, bucket_key, stable_count, heated_count, updated_at) " +
              "VALUES (?1, ?2, ?3, ?4, ?5) " +
              "ON CONFLICT(profile_id, bucket_key) DO UPDATE SET " +
              "stable_count = stable_count + excluded.stable_count, " +
              "heated_count = heated_count + excluded.heated_count, " +
              "updated_at = excluded.updated_at"
          ).bind(profileId, bucket, stableInc, heatedInc, nowMs)
        );
      }
    } else {
      const stableDelta = vote === "STABLE" ? 1 : -1;
      const heatedDelta = vote === "HEATED" ? 1 : -1;

      statements.push(
        env.DB.prepare(
          "UPDATE profile_votes SET vote = ?1, tier = ?2, app_version = ?3, updated_at = ?4 " +
            "WHERE profile_id = ?5 AND soc_key = ?6 AND voter_hash = ?7"
        ).bind(vote, tier, appVersion, nowMs, profileId, socKey, voterHash)
      );

      for (const bucket of [socBucket, tierBucket]) {
        statements.push(
          env.DB.prepare(
            "INSERT INTO vote_tallies (profile_id, bucket_key, stable_count, heated_count, updated_at) " +
              "VALUES (?1, ?2, MAX(0, ?3), MAX(0, ?4), ?5) " +
              "ON CONFLICT(profile_id, bucket_key) DO UPDATE SET " +
              "stable_count = MAX(0, stable_count + ?3), " +
              "heated_count = MAX(0, heated_count + ?4), " +
              "updated_at = ?5"
          ).bind(profileId, bucket, stableDelta, heatedDelta, nowMs)
        );
      }
    }

    await env.DB.batch(statements);

    const cacheKey = buildVoteCacheKey(url.origin, profileId, socKey, tier);
    ctx.waitUntil(caches.default.delete(cacheKey));
  }

  const summary = await fetchTallies(env.DB, profileId, socKey, tier);
  return jsonResponse(summary, 200, { "Cache-Control": "no-store" });
}

async function handlePostFeedback(request, env, ctx) {
  const parsed = await readBoundedJson(request, MAX_FEEDBACK_BODY_BYTES);
  if (parsed.error) {
    return jsonResponse({ error: parsed.error }, parsed.status);
  }

  const body = parsed.data;
  if (!body || typeof body !== "object") {
    return jsonResponse({ error: "Expected JSON object" }, 400);
  }

  const category =
    typeof body.category === "string" ? body.category.trim().toUpperCase() : "";
  const rawMessage = typeof body.message === "string" ? body.message.trim() : "";
  const message = rawMessage.replace(/\u0000/g, "").slice(0, MAX_FEEDBACK_CHARS);
  const gameId =
    typeof body.gameId === "string" ? body.gameId.trim().slice(0, 64) : "";
  const socKey =
    typeof body.socKey === "string" ? body.socKey.trim().slice(0, 48) : "";
  const tier = typeof body.tier === "string" ? body.tier.trim() : "";
  const deviceModel =
    typeof body.deviceModel === "string"
      ? body.deviceModel.replace(/[^\p{L}\p{N}\s._+-]/gu, "").trim().slice(0, 64)
      : "";
  const appVersion =
    typeof body.appVersion === "string"
      ? body.appVersion.trim().slice(0, 24) || "0.3.0"
      : "0.3.0";
  const locale =
    typeof body.locale === "string"
      ? body.locale.replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 16) || "en"
      : "en";

  if (
    !VALID_FEEDBACK_CATEGORIES.has(category) ||
    message.length < MIN_FEEDBACK_CHARS ||
    !VALID_GAME_ID.test(gameId) ||
    (socKey !== "" && !VALID_SOC_KEY.test(socKey)) ||
    (tier !== "" && !VALID_TIERS.has(tier))
  ) {
    return jsonResponse({ error: "Invalid feedback payload fields" }, 400);
  }

  const allowed = await checkHourlyRateLimit(
    env,
    ctx,
    request,
    "framesafe-fb-v1",
    MAX_FEEDBACK_PER_HOUR
  );
  if (!allowed) {
    return jsonResponse(
      { error: "Rate limit exceeded. Please try again later." },
      429,
      { "Retry-After": "3600" }
    );
  }

  const feedbackId = crypto.randomUUID();
  const nowMs = Date.now();

  await ensureFeedbackTable(env.DB);
  await env.DB.prepare(
    "INSERT INTO user_feedback (feedback_id, category, message, game_id, soc_key, tier, device_model, app_version, locale, created_at) " +
      "VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)"
  )
    .bind(
      feedbackId,
      category,
      message,
      gameId,
      socKey,
      tier,
      deviceModel,
      appVersion,
      locale,
      nowMs
    )
    .run();

  return jsonResponse(
    {
      status: "accepted",
      feedbackId,
    },
    201,
    { "Cache-Control": "no-store" }
  );
}

function base64UrlEncodeBytes(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function base64UrlEncodeJson(obj) {
  return base64UrlEncodeBytes(new TextEncoder().encode(JSON.stringify(obj)));
}

function pemToPkcs8ArrayBuffer(pem) {
  const b64 = pem
    .replace(/-----BEGIN [^-]+-----/g, "")
    .replace(/-----END [^-]+-----/g, "")
    .replace(/\s+/g, "");
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes.buffer;
}

async function getGooglePlayAccessToken(env) {
  const rawJson = env?.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON;
  if (typeof rawJson !== "string" || !rawJson.trim()) return null;

  let creds;
  try {
    creds = JSON.parse(rawJson);
  } catch {
    return null;
  }
  const clientEmail = typeof creds?.client_email === "string" ? creds.client_email.trim() : "";
  const privateKeyPem = typeof creds?.private_key === "string" ? creds.private_key.trim() : "";
  if (!clientEmail || !privateKeyPem) return null;

  const nowMs = Date.now();
  if (
    cachedGoogleAuth.clientEmail === clientEmail &&
    cachedGoogleAuth.accessToken &&
    cachedGoogleAuth.expiresAtMs - 60_000 > nowMs
  ) {
    return cachedGoogleAuth.accessToken;
  }

  const iat = Math.floor(nowMs / 1000);
  const headerB64 = base64UrlEncodeJson({ alg: "RS256", typ: "JWT" });
  const claimB64 = base64UrlEncodeJson({
    iss: clientEmail,
    scope: "https://www.googleapis.com/auth/androidpublisher",
    aud: "https://oauth2.googleapis.com/token",
    iat,
    exp: iat + 3600,
  });
  const signingInput = `${headerB64}.${claimB64}`;

  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToPkcs8ArrayBuffer(privateKeyPem),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sigBuffer = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    key,
    new TextEncoder().encode(signingInput)
  );
  const jwt = `${signingInput}.${base64UrlEncodeBytes(new Uint8Array(sigBuffer))}`;

  const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=${encodeURIComponent(
      "urn:ietf:params:oauth:grant-type:jwt-bearer"
    )}&assertion=${encodeURIComponent(jwt)}`,
  });
  if (!tokenRes.ok) return null;
  const tokenData = await tokenRes.json();
  const accessToken = typeof tokenData?.access_token === "string" ? tokenData.access_token : "";
  const expiresIn = Number(tokenData?.expires_in) || 3600;
  if (!accessToken) return null;

  cachedGoogleAuth = {
    clientEmail,
    accessToken,
    expiresAtMs: nowMs + expiresIn * 1000,
  };
  return accessToken;
}

async function verifyGooglePlayPurchase(env, activeSku, purchaseToken, expectedAccountHash) {
  const skuInfo = PLAY_SKU_CATALOG[activeSku];
  if (!skuInfo || !VALID_PURCHASE_TOKEN.test(purchaseToken)) {
    return { verified: false };
  }

  const accessToken = await getGooglePlayAccessToken(env);
  if (!accessToken) {
    return { verified: false };
  }

  const packageName = env?.ANDROID_PACKAGE_NAME || "com.huseyindev.framesafe";
  const encodedPkg = encodeURIComponent(packageName);
  const encodedSku = encodeURIComponent(activeSku);
  const encodedToken = encodeURIComponent(purchaseToken);

  if (skuInfo.productType === "inapp") {
    const url = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/products/${encodedSku}/tokens/${encodedToken}`;
    const res = await fetch(url, {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    if (!res.ok) return { verified: false };
    const data = await res.json();
    if (Number(data?.purchaseState) !== 0) {
      return { verified: false };
    }
    const obfAccount = typeof data?.obfuscatedExternalAccountId === "string" ? data.obfuscatedExternalAccountId.trim() : "";
    if (obfAccount && expectedAccountHash && obfAccount !== expectedAccountHash) {
      return { verified: false };
    }
    return { verified: true, tier: skuInfo.tier, expiryTimeMs: 0 };
  }

  const url = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodedPkg}/purchases/subscriptionsv2/tokens/${encodedToken}`;
  const res = await fetch(url, {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (!res.ok) return { verified: false };
  const data = await res.json();
  if (!ACTIVE_SUBSCRIPTION_STATES.has(data?.subscriptionState)) {
    return { verified: false };
  }
  const obfAccount =
    typeof data?.externalAccountIdentifiers?.obfuscatedExternalAccountId === "string"
      ? data.externalAccountIdentifiers.obfuscatedExternalAccountId.trim()
      : "";
  if (obfAccount && expectedAccountHash && obfAccount !== expectedAccountHash) {
    return { verified: false };
  }
  const nowMs = Date.now();
  const lineItems = Array.isArray(data?.lineItems) ? data.lineItems : [];
  let maxExpiryMs = 0;
  for (const item of lineItems) {
    if (item?.productId === activeSku) {
      const parsedExpiry = Date.parse(item?.expiryTime || "");
      if (Number.isFinite(parsedExpiry) && parsedExpiry > maxExpiryMs) {
        maxExpiryMs = parsedExpiry;
      }
    }
  }
  if (maxExpiryMs <= nowMs) {
    return { verified: false };
  }
  return { verified: true, tier: skuInfo.tier, expiryTimeMs: maxExpiryMs };
}

async function handleAccountSync(request, env, ctx) {
  const parsed = await readBoundedJson(request, MAX_ACCOUNT_BODY_BYTES);
  if (parsed.error) {
    return jsonResponse({ error: parsed.error }, parsed.status);
  }
  const body = parsed.data;
  if (!body || typeof body !== "object") {
    return jsonResponse({ error: "Expected JSON object" }, 400);
  }

  const email = typeof body.email === "string" ? body.email.trim().toLowerCase() : "";
  const tokenHash = typeof body.tokenHash === "string" ? body.tokenHash.trim().toLowerCase() : "";
  const displayName =
    typeof body.displayName === "string"
      ? body.displayName.replace(/[^\p{L}\p{N}\s._-]/gu, "").trim().slice(0, 48)
      : "";
  const reqTier = typeof body.tier === "string" ? body.tier.trim().toUpperCase() : "FREE";
  const reqSku = typeof body.activeSku === "string" ? body.activeSku.trim().slice(0, 64) : "";
  const reqTheme = typeof body.eliteTheme === "string" ? body.eliteTheme.trim().toUpperCase() : "CLASSIC";
  const purchaseToken = typeof body.purchaseToken === "string" ? body.purchaseToken.trim() : "";
  const explicitDowngrade = body.explicitDowngrade === true;
  const savedModesJson =
    typeof body.savedModesJson === "string" && body.savedModesJson.length <= 2048
      ? body.savedModesJson
      : "{}";
  const customGamesJson =
    typeof body.customGamesJson === "string" && body.customGamesJson.length <= 2048
      ? body.customGamesJson
      : "[]";

  if (
    !VALID_EMAIL.test(email) ||
    !VALID_VOTER_HASH.test(tokenHash) ||
    !VALID_MEMBERSHIP_TIERS.has(reqTier) ||
    !VALID_ELITE_THEMES.has(reqTheme) ||
    (purchaseToken !== "" && !VALID_PURCHASE_TOKEN.test(purchaseToken))
  ) {
    return jsonResponse({ error: "Invalid account sync payload" }, 400);
  }

  const allowed = await checkHourlyRateLimit(
    env,
    ctx,
    request,
    "framesafe-acct-v1",
    MAX_ACCOUNT_SYNC_PER_HOUR
  );
  if (!allowed) {
    return jsonResponse(
      { error: "Rate limit exceeded. Please try again later." },
      429,
      { "Retry-After": "3600" }
    );
  }

  await ensureAccountsTable(env.DB);
  const accountKey = await sha256Hex(`${email}:${tokenHash}`);
  const existing = await env.DB.prepare(
    "SELECT display_name, tier, active_sku, elite_theme, saved_modes_json, custom_games_json, welcome_sent_at, purchase_verified, purchase_token_hash, expiry_time_ms, founder_tester FROM user_accounts WHERE account_key = ?1"
  )
    .bind(accountKey)
    .first();

  const nowMs = Date.now();
  const hasExistingVerifiedPaid =
    existing &&
    Number(existing.purchase_verified) === 1 &&
    VALID_MEMBERSHIP_TIERS.has(existing.tier) &&
    existing.tier !== "FREE" &&
    (Number(existing.expiry_time_ms) === 0 || Number(existing.expiry_time_ms) > nowMs);
  const existingVerifiedTier = hasExistingVerifiedPaid ? existing.tier : "FREE";

  const hasServiceAccount = Boolean(
    typeof env?.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON === "string" &&
      env.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON.trim()
  );
  const strictMode = env?.STRICT_BILLING_ENFORCEMENT === "true" || hasServiceAccount;
  const isFounderTester = Number(existing?.founder_tester) === 1 || !strictMode;
  const persistedFounderTester = isFounderTester ? 1 : 0;

  let verifiedPurchase = { verified: false };
  if (reqTier !== "FREE" && purchaseToken && hasServiceAccount) {
    try {
      verifiedPurchase = await verifyGooglePlayPurchase(env, reqSku, purchaseToken, tokenHash);
    } catch {
      verifiedPurchase = { verified: false };
    }
  }

  // Never persist unverified PRO/BEAST_PRO to D1.
  let persistedTier = explicitDowngrade ? "FREE" : existingVerifiedTier;
  let persistedVerified = persistedTier !== "FREE" ? 1 : 0;
  let persistedSku = persistedTier !== "FREE" ? existing?.active_sku || "" : "";
  let persistedTokenHash = persistedTier !== "FREE" ? existing?.purchase_token_hash || "" : "";
  let persistedExpiryMs = persistedTier !== "FREE" ? Number(existing?.expiry_time_ms) || 0 : 0;

  if (verifiedPurchase.verified) {
    persistedTier = verifiedPurchase.tier;
    persistedVerified = 1;
    persistedSku = reqSku;
    persistedTokenHash = await sha256Hex(purchaseToken);
    persistedExpiryMs = verifiedPurchase.expiryTimeMs || 0;
  }

  const persistedTheme =
    persistedTier === "FREE"
      ? "CLASSIC"
      : reqTheme !== "CLASSIC"
        ? reqTheme
        : existing?.elite_theme && existing.elite_theme !== "CLASSIC"
          ? existing.elite_theme
          : persistedTier === "BEAST_PRO"
            ? "BEAST_CRIMSON"
            : "ELITE_GOLD";

  const finalDisplayName = displayName || existing?.display_name || email.split("@")[0].slice(0, 32);
  const finalSavedModes = savedModesJson !== "{}" ? savedModesJson : existing?.saved_modes_json || "{}";
  const finalCustomGames = customGamesJson !== "[]" ? customGamesJson : existing?.custom_games_json || "[]";
  const prevWelcome = Number(existing?.welcome_sent_at) || 0;
  const welcomeSentAt =
    persistedTier !== "FREE" ? (prevWelcome > 0 ? prevWelcome : nowMs) : prevWelcome;

  await env.DB.prepare(
    "INSERT INTO user_accounts (account_key, email_masked, display_name, tier, active_sku, elite_theme, saved_modes_json, custom_games_json, welcome_sent_at, purchase_verified, purchase_token_hash, expiry_time_ms, founder_tester, updated_at) " +
      "VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14) " +
      "ON CONFLICT(account_key) DO UPDATE SET " +
      "display_name = excluded.display_name, tier = excluded.tier, active_sku = excluded.active_sku, " +
      "elite_theme = excluded.elite_theme, saved_modes_json = excluded.saved_modes_json, " +
      "custom_games_json = excluded.custom_games_json, welcome_sent_at = excluded.welcome_sent_at, " +
      "purchase_verified = excluded.purchase_verified, purchase_token_hash = excluded.purchase_token_hash, " +
      "expiry_time_ms = excluded.expiry_time_ms, founder_tester = excluded.founder_tester, updated_at = excluded.updated_at"
  )
    .bind(
      accountKey,
      maskEmail(email),
      finalDisplayName,
      persistedTier,
      persistedSku,
      persistedTheme,
      finalSavedModes,
      finalCustomGames,
      welcomeSentAt,
      persistedVerified,
      persistedTokenHash,
      persistedExpiryMs,
      persistedFounderTester,
      nowMs
    )
    .run();

  const isPreviewEcho = !strictMode && persistedTier === "FREE" && !explicitDowngrade && reqTier !== "FREE";
  const isFounderGrant = strictMode && persistedTier === "FREE" && isFounderTester && !explicitDowngrade;
  const responseTier = isPreviewEcho ? reqTier : isFounderGrant ? "PRO" : persistedTier;
  const responseSku = isPreviewEcho
    ? reqSku
    : isFounderGrant
      ? "FOUNDER_TESTER_LIFETIME"
      : persistedSku;
  const responseTheme = isPreviewEcho
    ? reqTheme !== "CLASSIC"
      ? reqTheme
      : reqTier === "BEAST_PRO"
        ? "BEAST_CRIMSON"
        : "ELITE_GOLD"
    : isFounderGrant
      ? reqTheme !== "CLASSIC"
        ? reqTheme
        : existing?.elite_theme && existing.elite_theme !== "CLASSIC"
          ? existing.elite_theme
          : "ELITE_GOLD"
      : persistedTheme;
  const responseWelcomeAt = welcomeSentAt > 0 ? welcomeSentAt : isPreviewEcho || isFounderGrant ? nowMs : 0;
  const welcomeReceiptId =
    responseWelcomeAt > 0 ? `ELITE-${accountKey.slice(0, 8).toUpperCase()}` : null;

  return jsonResponse(
    {
      status: "synced",
      tier: responseTier,
      activeSku: responseSku,
      eliteTheme: responseTheme,
      displayName: finalDisplayName,
      savedModesJson: finalSavedModes,
      customGamesJson: finalCustomGames,
      welcomeReceiptId,
      welcomeSentAt: responseWelcomeAt,
      purchaseVerified: persistedVerified === 1,
      founderTester: isFounderTester,
      previewMode: isPreviewEcho,
      updatedAt: nowMs,
    },
    200,
    { "Cache-Control": "no-store" }
  );
}

async function handleDeleteAccount(request, env, ctx) {
  const parsed = await readBoundedJson(request, MAX_BODY_BYTES);
  if (parsed.error) {
    return jsonResponse({ error: parsed.error }, parsed.status);
  }
  const body = parsed.data;
  const email = typeof body?.email === "string" ? body.email.trim().toLowerCase() : "";
  const tokenHash = typeof body?.tokenHash === "string" ? body.tokenHash.trim().toLowerCase() : "";
  if (!VALID_EMAIL.test(email) || !VALID_VOTER_HASH.test(tokenHash)) {
    return jsonResponse({ error: "Invalid account deletion payload" }, 400);
  }

  await ensureAccountsTable(env.DB);
  const accountKey = await sha256Hex(`${email}:${tokenHash}`);
  await env.DB.prepare("DELETE FROM user_accounts WHERE account_key = ?1")
    .bind(accountKey)
    .run();

  return jsonResponse({ status: "deleted" }, 200, { "Cache-Control": "no-store" });
}

export default {
  async fetch(request, env, ctx) {
    const start = Date.now();
    const url = new URL(request.url);
    let response;

    try {
      if (request.method === "GET" && url.pathname === "/health") {
        response = jsonResponse({
          status: "ok",
          service: "framesafe-api",
          version: "0.5.1",
        });
      } else if (
        request.method === "GET" &&
        url.pathname === "/v1/catalog/manifest.json"
      ) {
        response = jsonResponse(CATALOG_MANIFEST, 200, {
          "Cache-Control": "public, max-age=900, s-maxage=3600",
        });
      } else if (request.method === "GET" && url.pathname === "/v1/votes") {
        response = await handleGetVotes(request, url, env, ctx);
      } else if (request.method === "POST" && url.pathname === "/v1/votes") {
        response = await handlePostVotes(request, url, env, ctx);
      } else if (request.method === "POST" && url.pathname === "/v1/feedback") {
        response = await handlePostFeedback(request, env, ctx);
      } else if (request.method === "POST" && url.pathname === "/v1/account/sync") {
        response = await handleAccountSync(request, env, ctx);
      } else if (request.method === "DELETE" && url.pathname === "/v1/account") {
        response = await handleDeleteAccount(request, env, ctx);
      } else {
        response = jsonResponse({ error: "Not found" }, 404);
      }
    } catch (err) {
      console.error(
        JSON.stringify({
          event: "unhandled_error",
          method: request.method,
          path: url.pathname,
          message: err instanceof Error ? err.message : String(err),
        })
      );
      response = jsonResponse({ error: "Internal server error" }, 500);
    }

    console.log(
      JSON.stringify({
        event: "http_request",
        method: request.method,
        path: url.pathname,
        status: response.status,
        durationMs: Date.now() - start,
      })
    );

    return response;
  },
};
