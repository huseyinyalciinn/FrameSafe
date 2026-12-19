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
const TIER_RANK = { FREE: 0, PRO: 1, BEAST_PRO: 2 };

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
        "updated_at INTEGER NOT NULL" +
        ") WITHOUT ROWID"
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
  catalogVersion: "2026.12.16.1",
  profilesUrl:
    "https://raw.githubusercontent.com/huseyinyalciinn/FrameSafe/master/app/src/main/assets/profiles_v1.json",
  sha256: "8503af333f875539b04dbc2b605ac1a3a0fedee5d062135c79b0e95bb606fb3f",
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
    !VALID_ELITE_THEMES.has(reqTheme)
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
    "SELECT display_name, tier, active_sku, elite_theme, saved_modes_json, custom_games_json, welcome_sent_at FROM user_accounts WHERE account_key = ?1"
  )
    .bind(accountKey)
    .first();

  const nowMs = Date.now();
  const prevTier = existing?.tier && VALID_MEMBERSHIP_TIERS.has(existing.tier) ? existing.tier : "FREE";
  const finalTier =
    !explicitDowngrade && TIER_RANK[prevTier] > TIER_RANK[reqTier] ? prevTier : reqTier;
  const finalSku =
    finalTier === "FREE" ? "" : reqSku || existing?.active_sku || "";
  const finalTheme =
    finalTier === "FREE"
      ? "CLASSIC"
      : reqTheme !== "CLASSIC"
        ? reqTheme
        : existing?.elite_theme && existing.elite_theme !== "CLASSIC"
          ? existing.elite_theme
          : finalTier === "BEAST_PRO"
            ? "BEAST_CRIMSON"
            : "ELITE_GOLD";
  const finalDisplayName = displayName || existing?.display_name || email.split("@")[0].slice(0, 32);
  const finalSavedModes = savedModesJson !== "{}" ? savedModesJson : existing?.saved_modes_json || "{}";
  const finalCustomGames = customGamesJson !== "[]" ? customGamesJson : existing?.custom_games_json || "[]";
  const prevWelcome = Number(existing?.welcome_sent_at) || 0;
  const welcomeSentAt =
    finalTier !== "FREE" ? (prevWelcome > 0 ? prevWelcome : nowMs) : prevWelcome;

  await env.DB.prepare(
    "INSERT INTO user_accounts (account_key, email_masked, display_name, tier, active_sku, elite_theme, saved_modes_json, custom_games_json, welcome_sent_at, updated_at) " +
      "VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10) " +
      "ON CONFLICT(account_key) DO UPDATE SET " +
      "display_name = excluded.display_name, tier = excluded.tier, active_sku = excluded.active_sku, " +
      "elite_theme = excluded.elite_theme, saved_modes_json = excluded.saved_modes_json, " +
      "custom_games_json = excluded.custom_games_json, welcome_sent_at = excluded.welcome_sent_at, updated_at = excluded.updated_at"
  )
    .bind(
      accountKey,
      maskEmail(email),
      finalDisplayName,
      finalTier,
      finalSku,
      finalTheme,
      finalSavedModes,
      finalCustomGames,
      welcomeSentAt,
      nowMs
    )
    .run();

  const welcomeReceiptId =
    welcomeSentAt > 0 ? `ELITE-${accountKey.slice(0, 8).toUpperCase()}` : null;

  return jsonResponse(
    {
      status: "synced",
      tier: finalTier,
      activeSku: finalSku,
      eliteTheme: finalTheme,
      displayName: finalDisplayName,
      savedModesJson: finalSavedModes,
      customGamesJson: finalCustomGames,
      welcomeReceiptId,
      welcomeSentAt,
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
          version: "0.5.0",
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
