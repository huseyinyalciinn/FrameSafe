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
const VALID_APP_ICONS = new Set([
  "DEFAULT",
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
const APPLE_SKU_CATALOG = {
  fpspal_pro_monthly: { productType: "subs", tier: "PRO" },
  fpspal_pro_season_3m: { productType: "subs", tier: "PRO" },
  fpspal_pro_lifetime: { productType: "inapp", tier: "PRO" },
};
const APPLE_ROOT_CA_G3_SHA256 =
  "63343abfb89a6a03ebb57e9b3f5fa7be7c4f5c756f3017b3a8c488c3653e9179";
const VALID_APPLE_JWS = /^[A-Za-z0-9_-]{10,4096}\.[A-Za-z0-9_-]{10,4096}\.[A-Za-z0-9_-]{10,512}$/;
const VALID_APPLE_TX_ID = /^[0-9]{1,32}$/;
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
const MAX_ACCOUNT_BODY_BYTES = 16384;
const MAX_DELETE_BODY_BYTES = 4096;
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
    "ALTER TABLE user_accounts ADD COLUMN app_icon TEXT NOT NULL DEFAULT 'DEFAULT'",
  ]) {
    try {
      await db.prepare(ddl).run();
    } catch {
      // Column already exists on upgraded D1 databases
    }
  }
  await db
    .prepare(
      "UPDATE user_accounts SET tier = 'FREE', active_sku = '', elite_theme = 'CLASSIC', app_icon = 'DEFAULT' WHERE purchase_verified = 0 AND tier != 'FREE'"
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
  catalogVersion: "2026.12.19.2",
  profilesUrl:
    "https://raw.githubusercontent.com/huseyinyalciinn/FrameSafe/master/app/src/main/assets/profiles_v1.json",
  sha256: "6ea087e7e4ab8749bd98f7a56a0a6fa0507e71650397f81c985ebb3f43cfeac4",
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

async function sha256HexBytes(bytes) {
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function sha256Hex(input) {
  return sha256HexBytes(new TextEncoder().encode(input));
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

async function handleDeleteVotes(request, url, env, ctx) {
  const parsed = await readBoundedJson(request, MAX_DELETE_BODY_BYTES);
  if (parsed.error) {
    return jsonResponse({ error: parsed.error }, parsed.status);
  }
  const entries = Array.isArray(parsed.data?.entries) ? parsed.data.entries.slice(0, 60) : [];
  if (entries.length === 0) {
    return jsonResponse({ error: "Expected non-empty entries array" }, 400);
  }
  const allowed = await checkHourlyRateLimit(env, ctx, request, "framesafe-vote-del-v1", 20);
  if (!allowed) {
    return jsonResponse({ error: "Rate limit exceeded. Please try again later." }, 429, {
      "Retry-After": "3600",
    });
  }

  let deletedCount = 0;
  const nowMs = Date.now();
  for (const item of entries) {
    const profileId = typeof item?.profileId === "string" ? item.profileId.trim() : "";
    const socKey = typeof item?.socKey === "string" ? item.socKey.trim() : "";
    const tier = typeof item?.tier === "string" ? item.tier.trim() : "";
    const voterHash = typeof item?.voterHash === "string" ? item.voterHash.trim() : "";
    if (
      !VALID_PROFILE_ID.test(profileId) ||
      !VALID_SOC_KEY.test(socKey) ||
      !VALID_TIERS.has(tier) ||
      !VALID_VOTER_HASH.test(voterHash)
    ) {
      continue;
    }
    const existing = await env.DB.prepare(
      "SELECT vote, tier FROM profile_votes WHERE profile_id = ?1 AND soc_key = ?2 AND voter_hash = ?3"
    )
      .bind(profileId, socKey, voterHash)
      .first();
    if (!existing || !VALID_VOTES.has(existing.vote)) continue;

    const storedTier = VALID_TIERS.has(existing.tier) ? existing.tier : tier;
    const delRes = await env.DB.prepare(
      "DELETE FROM profile_votes WHERE profile_id = ?1 AND soc_key = ?2 AND voter_hash = ?3"
    )
      .bind(profileId, socKey, voterHash)
      .run();
    const removedRows = Number(delRes?.meta?.changes ?? 1);
    if (removedRows <= 0) continue;

    const stableDelta = existing.vote === "STABLE" ? -1 : 0;
    const heatedDelta = existing.vote === "HEATED" ? -1 : 0;
    const socBucket = `soc:${socKey}`;
    const tierBucket = `tier:${storedTier}`;
    await env.DB.batch([
      env.DB.prepare(
        "UPDATE vote_tallies SET stable_count = MAX(0, stable_count + ?1), heated_count = MAX(0, heated_count + ?2), updated_at = ?3 WHERE profile_id = ?4 AND bucket_key = ?5"
      ).bind(stableDelta, heatedDelta, nowMs, profileId, socBucket),
      env.DB.prepare(
        "UPDATE vote_tallies SET stable_count = MAX(0, stable_count + ?1), heated_count = MAX(0, heated_count + ?2), updated_at = ?3 WHERE profile_id = ?4 AND bucket_key = ?5"
      ).bind(stableDelta, heatedDelta, nowMs, profileId, tierBucket),
    ]);
    deletedCount += 1;
    const cacheKey = buildVoteCacheKey(url.origin, profileId, socKey, storedTier);
    ctx.waitUntil(caches.default.delete(cacheKey));
  }

  return jsonResponse({ status: "deleted", deletedCount }, 200, { "Cache-Control": "no-store" });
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

function base64ToBytes(b64) {
  const normalized = b64.replace(/-/g, "+").replace(/_/g, "/").replace(/\s+/g, "");
  const padded = normalized + "=".repeat((4 - (normalized.length % 4)) % 4);
  const binary = atob(padded);
  const out = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) out[i] = binary.charCodeAt(i);
  return out;
}

function readDerNode(bytes, offset) {
  if (offset >= bytes.length) throw new Error("DER overflow");
  const tag = bytes[offset];
  let idx = offset + 1;
  let len = bytes[idx++];
  if (len & 0x80) {
    const count = len & 0x7f;
    len = 0;
    for (let i = 0; i < count; i++) len = (len << 8) | bytes[idx++];
  }
  const end = idx + len;
  if (end > bytes.length) throw new Error("DER length overflow");
  return { tag, start: offset, contentStart: idx, end };
}

function readDerChildren(bytes, node) {
  const children = [];
  let pos = node.contentStart;
  while (pos < node.end) {
    const child = readDerNode(bytes, pos);
    children.push(child);
    pos = child.end;
  }
  return children;
}

function bytesContainSubsequence(haystack, needle) {
  outer: for (let i = 0; i <= haystack.length - needle.length; i++) {
    for (let j = 0; j < needle.length; j++) {
      if (haystack[i + j] !== needle[j]) continue outer;
    }
    return true;
  }
  return false;
}

function derEcdsaSigToP1363(derSig, componentSize) {
  const seq = readDerNode(derSig, 0);
  const [rNode, sNode] = readDerChildren(derSig, seq);
  const out = new Uint8Array(componentSize * 2);
  for (const [node, targetOffset] of [
    [rNode, 0],
    [sNode, componentSize],
  ]) {
    let slice = derSig.subarray(node.contentStart, node.end);
    while (slice.length > componentSize && slice[0] === 0) slice = slice.subarray(1);
    if (slice.length > componentSize) throw new Error("ECDSA integer too large");
    out.set(slice, targetOffset + (componentSize - slice.length));
  }
  return out;
}

function parseX509Minimal(derBytes) {
  const rootSeq = readDerNode(derBytes, 0);
  const top = readDerChildren(derBytes, rootSeq);
  if (top.length < 3) throw new Error("Invalid X.509");
  const tbsNode = top[0];
  const sigBitString = top[2];
  const tbsBytes = derBytes.subarray(tbsNode.start, tbsNode.end);
  const sigRaw = derBytes.subarray(sigBitString.contentStart + 1, sigBitString.end);

  const tbsChildren = readDerChildren(derBytes, tbsNode);
  let idx = tbsChildren[0].tag === 0xa0 ? 1 : 0; // optional version [0]
  // serialNumber (idx), signature (idx+1), issuer (idx+2), validity (idx+3), subject (idx+4), spki (idx+5)
  const spkiNode = tbsChildren[idx + 5];
  const spkiBytes = derBytes.subarray(spkiNode.start, spkiNode.end);

  // OID 1.3.132.0.34 (secp384r1 / P-384) = 06 05 2b 81 04 00 22
  const P384_OID = new Uint8Array([0x06, 0x05, 0x2b, 0x81, 0x04, 0x00, 0x22]);
  const isP384 = bytesContainSubsequence(spkiBytes, P384_OID);
  return {
    tbsBytes,
    spkiBytes,
    sigRaw,
    namedCurve: isP384 ? "P-384" : "P-256",
    hashName: isP384 ? "SHA-384" : "SHA-256",
    componentSize: isP384 ? 48 : 32,
  };
}

async function verifyAppleStoreKitJws(env, jws, expectedSku, expectedAppAccountToken) {
  if (!VALID_APPLE_JWS.test(jws)) return { verified: false };
  const parts = jws.split(".");
  let header;
  let payload;
  try {
    header = JSON.parse(new TextDecoder().decode(base64ToBytes(parts[0])));
    payload = JSON.parse(new TextDecoder().decode(base64ToBytes(parts[1])));
  } catch {
    return { verified: false };
  }

  if (header?.alg !== "ES256" || !Array.isArray(header?.x5c) || header.x5c.length !== 3) {
    return { verified: false };
  }

  try {
    const leafDer = base64ToBytes(header.x5c[0]);
    const interDer = base64ToBytes(header.x5c[1]);
    const rootDer = base64ToBytes(header.x5c[header.x5c.length - 1]);

    const trustedRoot = (env?.APPLE_TRUSTED_ROOT_SHA256 || APPLE_ROOT_CA_G3_SHA256).toLowerCase();
    const actualRootHash = await sha256HexBytes(rootDer);
    if (actualRootHash !== trustedRoot) {
      return { verified: false };
    }

    const leaf = parseX509Minimal(leafDer);
    const inter = parseX509Minimal(interDer);
    const root = parseX509Minimal(rootDer);

    // Verify Root -> Intermediate
    const rootKey = await crypto.subtle.importKey(
      "spki",
      root.spkiBytes,
      { name: "ECDSA", namedCurve: root.namedCurve },
      false,
      ["verify"]
    );
    const interSig = derEcdsaSigToP1363(inter.sigRaw, root.componentSize);
    const interOk = await crypto.subtle.verify(
      { name: "ECDSA", hash: root.hashName },
      rootKey,
      interSig,
      inter.tbsBytes
    );
    if (!interOk) return { verified: false };

    // Verify Intermediate -> Leaf
    const interKey = await crypto.subtle.importKey(
      "spki",
      inter.spkiBytes,
      { name: "ECDSA", namedCurve: inter.namedCurve },
      false,
      ["verify"]
    );
    const leafSig = derEcdsaSigToP1363(leaf.sigRaw, inter.componentSize);
    const leafOk = await crypto.subtle.verify(
      { name: "ECDSA", hash: inter.hashName },
      interKey,
      leafSig,
      leaf.tbsBytes
    );
    if (!leafOk) return { verified: false };

    // Verify Leaf -> JWS ES256 signature
    const leafKey = await crypto.subtle.importKey(
      "spki",
      leaf.spkiBytes,
      { name: "ECDSA", namedCurve: "P-256" },
      false,
      ["verify"]
    );
    const jwsSig = base64ToBytes(parts[2]);
    const signingInput = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
    const jwsOk = await crypto.subtle.verify(
      { name: "ECDSA", hash: "SHA-256" },
      leafKey,
      jwsSig,
      signingInput
    );
    if (!jwsOk) return { verified: false };
  } catch {
    return { verified: false };
  }

  return validateAppleTransactionPayload(env, payload, expectedSku, expectedAppAccountToken);
}

function validateAppleTransactionPayload(env, payload, expectedSku, expectedAppAccountToken) {
  const expectedBundleId = env?.APPLE_BUNDLE_ID || "com.huseyindev.framesafe";
  if (payload?.bundleId !== expectedBundleId) return { verified: false };

  const productId = typeof payload?.productId === "string" ? payload.productId.trim() : "";
  const skuInfo = APPLE_SKU_CATALOG[productId];
  if (!skuInfo) return { verified: false };
  if (expectedSku && expectedSku !== productId) return { verified: false };

  const allowSandbox = env?.APPLE_ALLOW_SANDBOX === "true";
  const envName = typeof payload?.environment === "string" ? payload.environment.trim() : "";
  if (envName !== "Production" && !(allowSandbox && (envName === "Sandbox" || envName === "Xcode"))) {
    return { verified: false };
  }

  if (payload?.revocationDate) return { verified: false };

  if (
    expectedAppAccountToken &&
    typeof payload?.appAccountToken === "string" &&
    payload.appAccountToken.trim() !== "" &&
    payload.appAccountToken.trim().toLowerCase() !== expectedAppAccountToken.trim().toLowerCase()
  ) {
    return { verified: false };
  }

  const nowMs = Date.now();
  const expiresDate = Number(payload?.expiresDate) || 0;
  if (skuInfo.productType === "subs" && expiresDate <= nowMs) {
    return { verified: false };
  }

  return {
    verified: true,
    tier: skuInfo.tier,
    sku: productId,
    expiryTimeMs: skuInfo.productType === "subs" ? expiresDate : 0,
  };
}

async function signEs256Jwt(privateKeyPem, headerObj, payloadObj) {
  const headerB64 = base64UrlEncodeJson(headerObj);
  const payloadB64 = base64UrlEncodeJson(payloadObj);
  const signingInput = `${headerB64}.${payloadB64}`;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToPkcs8ArrayBuffer(privateKeyPem),
    { name: "ECDSA", namedCurve: "P-256" },
    false,
    ["sign"]
  );
  const sigBuffer = await crypto.subtle.sign(
    { name: "ECDSA", hash: "SHA-256" },
    key,
    new TextEncoder().encode(signingInput)
  );
  return `${signingInput}.${base64UrlEncodeBytes(new Uint8Array(sigBuffer))}`;
}

async function verifyAppleViaServerApi(env, transactionId, expectedSku, expectedAppAccountToken) {
  const keyPem = typeof env?.APPLE_IAP_PRIVATE_KEY_PEM === "string" ? env.APPLE_IAP_PRIVATE_KEY_PEM.trim() : "";
  const keyId = typeof env?.APPLE_IAP_KEY_ID === "string" ? env.APPLE_IAP_KEY_ID.trim() : "";
  const issuerId = typeof env?.APPLE_IAP_ISSUER_ID === "string" ? env.APPLE_IAP_ISSUER_ID.trim() : "";
  if (!keyPem || !keyId || !issuerId || !VALID_APPLE_TX_ID.test(String(transactionId || ""))) {
    return null;
  }

  const bundleId = env?.APPLE_BUNDLE_ID || "com.huseyindev.framesafe";
  const iat = Math.floor(Date.now() / 1000);
  const jwt = await signEs256Jwt(
    keyPem,
    { alg: "ES256", kid: keyId, typ: "JWT" },
    { iss: issuerId, iat, exp: iat + 900, aud: "appstoreconnect-v1", bid: bundleId }
  );

  const hosts = ["https://api.storekit.itunes.apple.com"];
  if (env?.APPLE_ALLOW_SANDBOX === "true") {
    hosts.push("https://api.storekit-sandbox.itunes.apple.com");
  }
  for (const host of hosts) {
    const res = await fetch(`${host}/inApps/v1/transactions/${encodeURIComponent(transactionId)}`, {
      headers: { Authorization: `Bearer ${jwt}` },
    });
    if (!res.ok) continue;
    const data = await res.json();
    const signedTx = typeof data?.signedTransactionInfo === "string" ? data.signedTransactionInfo : "";
    if (signedTx) {
      return await verifyAppleStoreKitJws(env, signedTx, expectedSku, expectedAppAccountToken);
    }
  }
  return { verified: false };
}

async function revokeAppleSignInToken(env, authorizationCode, refreshToken) {
  const keyPem = typeof env?.APPLE_SIWA_PRIVATE_KEY_PEM === "string" ? env.APPLE_SIWA_PRIVATE_KEY_PEM.trim() : "";
  const keyId = typeof env?.APPLE_SIWA_KEY_ID === "string" ? env.APPLE_SIWA_KEY_ID.trim() : "";
  const teamId = typeof env?.APPLE_TEAM_ID === "string" ? env.APPLE_TEAM_ID.trim() : "";
  if (!keyPem || !keyId || !teamId) return false;
  if (!authorizationCode && !refreshToken) return false;

  const clientId = env?.APPLE_BUNDLE_ID || "com.huseyindev.framesafe";
  const iat = Math.floor(Date.now() / 1000);
  const clientSecret = await signEs256Jwt(
    keyPem,
    { alg: "ES256", kid: keyId, typ: "JWT" },
    { iss: teamId, iat, exp: iat + 300, aud: "https://appleid.apple.com", sub: clientId }
  );

  let tokenToRevoke = refreshToken;
  let tokenTypeHint = "refresh_token";
  if (!tokenToRevoke && authorizationCode) {
    const tokenRes = await fetch("https://appleid.apple.com/auth/token", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: `client_id=${encodeURIComponent(clientId)}&client_secret=${encodeURIComponent(clientSecret)}&code=${encodeURIComponent(authorizationCode)}&grant_type=authorization_code`,
    });
    if (!tokenRes.ok) return false;
    const tokenData = await tokenRes.json();
    tokenToRevoke = tokenData?.refresh_token || tokenData?.access_token || "";
    tokenTypeHint = tokenData?.refresh_token ? "refresh_token" : "access_token";
  }
  if (!tokenToRevoke) return false;

  const revokeRes = await fetch("https://appleid.apple.com/auth/revoke", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `client_id=${encodeURIComponent(clientId)}&client_secret=${encodeURIComponent(clientSecret)}&token=${encodeURIComponent(tokenToRevoke)}&token_type_hint=${encodeURIComponent(tokenTypeHint)}`,
  });
  return revokeRes.ok;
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
  const reqIcon =
    typeof body.appIcon === "string" && VALID_APP_ICONS.has(body.appIcon.trim().toUpperCase())
      ? body.appIcon.trim().toUpperCase()
      : "DEFAULT";
  const platform =
    typeof body.platform === "string" && body.platform.trim().toLowerCase() === "ios"
      ? "ios"
      : "android";
  const purchaseToken = typeof body.purchaseToken === "string" ? body.purchaseToken.trim() : "";
  const appleTransactionJws =
    typeof body.appleTransactionJws === "string" ? body.appleTransactionJws.trim() : "";
  const appleTransactionId =
    typeof body.appleTransactionId === "string" ? body.appleTransactionId.trim() : "";
  const appleAppAccountToken =
    typeof body.appleAppAccountToken === "string" ? body.appleAppAccountToken.trim().slice(0, 64) : "";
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
    "SELECT display_name, tier, active_sku, elite_theme, app_icon, saved_modes_json, custom_games_json, welcome_sent_at, purchase_verified, purchase_token_hash, expiry_time_ms, founder_tester FROM user_accounts WHERE account_key = ?1"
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
  let receiptMaterialForHash = purchaseToken;
  if (platform === "ios") {
    if (reqTier !== "FREE" && (appleTransactionJws || appleTransactionId)) {
      try {
        const apiResult = appleTransactionId
          ? await verifyAppleViaServerApi(env, appleTransactionId, reqSku, appleAppAccountToken)
          : null;
        if (apiResult !== null) {
          verifiedPurchase = apiResult;
          receiptMaterialForHash = appleTransactionId;
        } else if (appleTransactionJws) {
          verifiedPurchase = await verifyAppleStoreKitJws(env, appleTransactionJws, reqSku, appleAppAccountToken);
          receiptMaterialForHash = appleTransactionJws;
        }
      } catch {
        verifiedPurchase = { verified: false };
      }
    }
  } else if (reqTier !== "FREE" && purchaseToken && hasServiceAccount) {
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
    persistedSku = verifiedPurchase.sku || reqSku;
    persistedTokenHash = await sha256Hex(receiptMaterialForHash);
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

  const rawPersistedIcon =
    persistedTier === "FREE"
      ? "DEFAULT"
      : reqIcon !== "DEFAULT"
        ? reqIcon
        : existing?.app_icon && VALID_APP_ICONS.has(existing.app_icon) && existing.app_icon !== "DEFAULT"
          ? existing.app_icon
          : "DEFAULT";
  const persistedAppIcon =
    rawPersistedIcon === "BEAST_CRIMSON" && persistedTier !== "BEAST_PRO"
      ? "ELITE_GOLD"
      : rawPersistedIcon;

  const finalDisplayName = displayName || existing?.display_name || email.split("@")[0].slice(0, 32);
  const finalSavedModes = savedModesJson !== "{}" ? savedModesJson : existing?.saved_modes_json || "{}";
  const finalCustomGames = customGamesJson !== "[]" ? customGamesJson : existing?.custom_games_json || "[]";
  const prevWelcome = Number(existing?.welcome_sent_at) || 0;
  const welcomeSentAt =
    persistedTier !== "FREE" ? (prevWelcome > 0 ? prevWelcome : nowMs) : prevWelcome;

  await env.DB.prepare(
    "INSERT INTO user_accounts (account_key, email_masked, display_name, tier, active_sku, elite_theme, app_icon, saved_modes_json, custom_games_json, welcome_sent_at, purchase_verified, purchase_token_hash, expiry_time_ms, founder_tester, updated_at) " +
      "VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15) " +
      "ON CONFLICT(account_key) DO UPDATE SET " +
      "display_name = excluded.display_name, tier = excluded.tier, active_sku = excluded.active_sku, " +
      "elite_theme = excluded.elite_theme, app_icon = excluded.app_icon, saved_modes_json = excluded.saved_modes_json, " +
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
      persistedAppIcon,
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

  const candidateIcon =
    responseTier === "FREE"
      ? "DEFAULT"
      : reqIcon !== "DEFAULT"
        ? reqIcon
        : persistedAppIcon !== "DEFAULT"
          ? persistedAppIcon
          : existing?.app_icon && VALID_APP_ICONS.has(existing.app_icon)
            ? existing.app_icon
            : "DEFAULT";
  const responseAppIcon =
    candidateIcon === "BEAST_CRIMSON" && responseTier !== "BEAST_PRO"
      ? "ELITE_GOLD"
      : candidateIcon;

  return jsonResponse(
    {
      status: "synced",
      tier: responseTier,
      activeSku: responseSku,
      eliteTheme: responseTheme,
      appIcon: responseAppIcon,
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
  const parsed = await readBoundedJson(request, MAX_DELETE_BODY_BYTES);
  if (parsed.error) {
    return jsonResponse({ error: parsed.error }, parsed.status);
  }
  const body = parsed.data;
  const email = typeof body?.email === "string" ? body.email.trim().toLowerCase() : "";
  const tokenHash = typeof body?.tokenHash === "string" ? body.tokenHash.trim().toLowerCase() : "";
  const appleAuthorizationCode =
    typeof body?.appleAuthorizationCode === "string" ? body.appleAuthorizationCode.trim().slice(0, 1024) : "";
  const appleRefreshToken =
    typeof body?.appleRefreshToken === "string" ? body.appleRefreshToken.trim().slice(0, 1024) : "";
  if (!VALID_EMAIL.test(email) || !VALID_VOTER_HASH.test(tokenHash)) {
    return jsonResponse({ error: "Invalid account deletion payload" }, 400);
  }

  const allowed = await checkHourlyRateLimit(
    env,
    ctx,
    request,
    "framesafe-acct-del-v1",
    20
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
  const existingRow = await env.DB.prepare(
    "SELECT display_name, tier, active_sku FROM user_accounts WHERE account_key = ?1"
  )
    .bind(accountKey)
    .first();

  let appleTokenRevoked = false;
  if (existingRow && (appleAuthorizationCode || appleRefreshToken)) {
    try {
      appleTokenRevoked = await revokeAppleSignInToken(env, appleAuthorizationCode, appleRefreshToken);
    } catch {
      appleTokenRevoked = false;
    }
  }

  await env.DB.prepare("DELETE FROM user_accounts WHERE account_key = ?1")
    .bind(accountKey)
    .run();

  return jsonResponse({ status: "deleted", appleTokenRevoked }, 200, { "Cache-Control": "no-store" });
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
      } else if (request.method === "DELETE" && url.pathname === "/v1/votes") {
        response = await handleDeleteVotes(request, url, env, ctx);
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
