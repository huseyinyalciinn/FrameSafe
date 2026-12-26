import test from "node:test";
import assert from "node:assert/strict";
import worker from "../worker.js";

class MockD1Database {
  constructor() {
    this.tables = {
      profile_votes: new Map(), // key: `${profile_id}::${soc_key}::${voter_hash}`
      vote_tallies: new Map(), // key: `${profile_id}::${bucket_key}`
      rate_limits: new Map(), // key: `${ip_bucket}::${window_hour}`
      user_feedback: new Map(), // key: feedback_id
      user_accounts: new Map(), // key: account_key
    };
    this.ddlCount = 0;
    this.tallyQueryCount = 0;
  }

  prepare(sql) {
    const db = this;
    const bound = [];
    const stmt = {
      bind(...args) {
        bound.push(...args);
        return stmt;
      },
      async first() {
        return db._exec(sql, bound, "first");
      },
      async all() {
        return db._exec(sql, bound, "all");
      },
      async run() {
        return db._exec(sql, bound, "run");
      },
      _sql: sql,
      _args: bound,
    };
    return stmt;
  }

  async batch(statements) {
    const results = [];
    for (const s of statements) {
      results.push(await this._exec(s._sql, s._args, "run"));
    }
    return results;
  }

  _exec(sql, args, mode) {
    const normalized = sql.replace(/\s+/g, " ").trim();

    if (
      normalized.startsWith("CREATE TABLE IF NOT EXISTS user_feedback") ||
      normalized.startsWith("CREATE TABLE IF NOT EXISTS user_accounts") ||
      normalized.startsWith("ALTER TABLE user_accounts ADD COLUMN")
    ) {
      this.ddlCount += 1;
      return { success: true };
    }

    if (
      normalized.startsWith(
        "UPDATE user_accounts SET tier = 'FREE', active_sku = '', elite_theme = 'CLASSIC'"
      )
    ) {
      for (const [k, row] of this.tables.user_accounts.entries()) {
        if (Number(row.purchase_verified || 0) === 0 && row.tier !== "FREE") {
          this.tables.user_accounts.set(k, {
            ...row,
            tier: "FREE",
            active_sku: "",
            elite_theme: "CLASSIC",
            app_icon: "DEFAULT",
          });
        }
      }
      return { success: true };
    }

    if (normalized.startsWith("INSERT INTO rate_limits")) {
      const [ipBucket, windowHour] = args;
      const key = `${ipBucket}::${windowHour}`;
      const prev = this.tables.rate_limits.get(key) || 0;
      const next = prev + 1;
      this.tables.rate_limits.set(key, next);
      return mode === "first" ? { hit_count: next } : { success: true };
    }

    if (normalized.startsWith("DELETE FROM rate_limits WHERE window_hour <")) {
      const [cutoff] = args;
      for (const key of this.tables.rate_limits.keys()) {
        const hour = Number(key.split("::").pop());
        if (hour < cutoff) {
          this.tables.rate_limits.delete(key);
        }
      }
      return { success: true };
    }

    if (
      normalized.startsWith(
        "SELECT bucket_key, stable_count, heated_count FROM vote_tallies"
      )
    ) {
      this.tallyQueryCount += 1;
      const [profileId, socBucket, tierBucket] = args;
      const results = [];
      for (const bucketKey of [socBucket, tierBucket]) {
        const row = this.tables.vote_tallies.get(`${profileId}::${bucketKey}`);
        if (row) results.push({ ...row });
      }
      return { results };
    }

    if (normalized.startsWith("SELECT vote FROM profile_votes")) {
      const [profileId, socKey, voterHash] = args;
      const row = this.tables.profile_votes.get(
        `${profileId}::${socKey}::${voterHash}`
      );
      return row ? { vote: row.vote } : null;
    }

    if (normalized.startsWith("SELECT vote, tier FROM profile_votes")) {
      const [profileId, socKey, voterHash] = args;
      const row = this.tables.profile_votes.get(
        `${profileId}::${socKey}::${voterHash}`
      );
      return row ? { vote: row.vote, tier: row.tier } : null;
    }

    if (normalized.startsWith("DELETE FROM profile_votes WHERE profile_id =")) {
      const [profileId, socKey, voterHash] = args;
      const key = `${profileId}::${socKey}::${voterHash}`;
      const existed = this.tables.profile_votes.delete(key);
      return { success: true, meta: { changes: existed ? 1 : 0 } };
    }

    if (normalized.startsWith("UPDATE vote_tallies SET stable_count = MAX(0,")) {
      const [stableDelta, heatedDelta, updatedAt, profileId, bucketKey] = args;
      const key = `${profileId}::${bucketKey}`;
      const cur = this.tables.vote_tallies.get(key);
      if (cur) {
        cur.stable_count = Math.max(0, cur.stable_count + Number(stableDelta));
        cur.heated_count = Math.max(0, cur.heated_count + Number(heatedDelta));
        cur.updated_at = updatedAt;
        this.tables.vote_tallies.set(key, cur);
      }
      return { success: true };
    }

    if (normalized.startsWith("INSERT INTO profile_votes")) {
      const [profileId, socKey, tier, voterHash, vote, appVersion, updatedAt] =
        args;
      this.tables.profile_votes.set(`${profileId}::${socKey}::${voterHash}`, {
        profile_id: profileId,
        soc_key: socKey,
        tier,
        voter_hash: voterHash,
        vote,
        app_version: appVersion,
        updated_at: updatedAt,
      });
      return { success: true };
    }

    if (normalized.startsWith("UPDATE profile_votes SET vote =")) {
      const [vote, tier, appVersion, updatedAt, profileId, socKey, voterHash] =
        args;
      const key = `${profileId}::${socKey}::${voterHash}`;
      const existing = this.tables.profile_votes.get(key);
      if (existing) {
        this.tables.profile_votes.set(key, {
          ...existing,
          vote,
          tier,
          app_version: appVersion,
          updated_at: updatedAt,
        });
      }
      return { success: true };
    }

    if (
      normalized.startsWith("INSERT INTO vote_tallies") &&
      normalized.includes("excluded.stable_count")
    ) {
      const [profileId, bucketKey, stableInc, heatedInc, updatedAt] = args;
      const key = `${profileId}::${bucketKey}`;
      const cur = this.tables.vote_tallies.get(key) || {
        profile_id: profileId,
        bucket_key: bucketKey,
        stable_count: 0,
        heated_count: 0,
        updated_at: updatedAt,
      };
      cur.stable_count += Number(stableInc);
      cur.heated_count += Number(heatedInc);
      cur.updated_at = updatedAt;
      this.tables.vote_tallies.set(key, cur);
      return { success: true };
    }

    if (
      normalized.startsWith("INSERT INTO vote_tallies") &&
      normalized.includes("MAX(0,")
    ) {
      const [profileId, bucketKey, stableDelta, heatedDelta, updatedAt] = args;
      const key = `${profileId}::${bucketKey}`;
      const cur = this.tables.vote_tallies.get(key) || {
        profile_id: profileId,
        bucket_key: bucketKey,
        stable_count: 0,
        heated_count: 0,
        updated_at: updatedAt,
      };
      cur.stable_count = Math.max(0, cur.stable_count + Number(stableDelta));
      cur.heated_count = Math.max(0, cur.heated_count + Number(heatedDelta));
      cur.updated_at = updatedAt;
      this.tables.vote_tallies.set(key, cur);
      return { success: true };
    }

    if (normalized.startsWith("INSERT INTO user_feedback")) {
      const [
        feedbackId,
        category,
        message,
        gameId,
        socKey,
        tier,
        deviceModel,
        appVersion,
        locale,
        createdAt,
      ] = args;
      this.tables.user_feedback.set(feedbackId, {
        feedback_id: feedbackId,
        category,
        message,
        game_id: gameId,
        soc_key: socKey,
        tier,
        device_model: deviceModel,
        app_version: appVersion,
        locale,
        created_at: createdAt,
      });
      return { success: true };
    }

    if (normalized.startsWith("SELECT display_name, tier, active_sku")) {
      const [accountKey] = args;
      return this.tables.user_accounts.get(accountKey) || null;
    }

    if (normalized.startsWith("INSERT INTO user_accounts")) {
      const [
        accountKey,
        emailMasked,
        displayName,
        tier,
        activeSku,
        eliteTheme,
        appIcon,
        savedModesJson,
        customGamesJson,
        welcomeSentAt,
        purchaseVerified,
        purchaseTokenHash,
        expiryTimeMs,
        founderTester,
        updatedAt,
      ] = args;
      this.tables.user_accounts.set(accountKey, {
        account_key: accountKey,
        email_masked: emailMasked,
        display_name: displayName,
        tier,
        active_sku: activeSku,
        elite_theme: eliteTheme,
        app_icon: appIcon,
        saved_modes_json: savedModesJson,
        custom_games_json: customGamesJson,
        welcome_sent_at: welcomeSentAt,
        purchase_verified: purchaseVerified,
        purchase_token_hash: purchaseTokenHash,
        expiry_time_ms: expiryTimeMs,
        founder_tester: founderTester,
        updated_at: updatedAt,
      });
      return { success: true };
    }

    if (normalized.startsWith("DELETE FROM user_accounts WHERE account_key =")) {
      const [accountKey] = args;
      this.tables.user_accounts.delete(accountKey);
      return { success: true };
    }

    throw new Error(`Unhandled SQL in MockD1Database: ${normalized}`);
  }
}

class MockEdgeCache {
  constructor() {
    this.entries = new Map();
  }

  async match(req) {
    const key = typeof req === "string" ? req : req.url;
    const hit = this.entries.get(key);
    return hit ? hit.clone() : undefined;
  }

  async put(req, res) {
    const key = typeof req === "string" ? req : req.url;
    this.entries.set(key, res.clone());
  }

  async delete(req) {
    const key = typeof req === "string" ? req : req.url;
    return this.entries.delete(key);
  }
}

function installGlobalCaches() {
  const cache = new MockEdgeCache();
  globalThis.caches = { default: cache };
  return cache;
}

function createExecContext() {
  const pending = [];
  return {
    waitUntil(promise) {
      pending.push(Promise.resolve(promise));
    },
    async flush() {
      await Promise.all(pending.splice(0, pending.length));
    },
  };
}

function validVoterHash(seed = "a") {
  return seed.repeat(64).slice(0, 64);
}

test("GET /health and GET /v1/catalog/manifest.json return expected metadata", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();

  const healthRes = await worker.fetch(
    new Request("https://api.example.test/health"),
    { DB: db },
    ctx
  );
  assert.equal(healthRes.status, 200);
  assert.equal(healthRes.headers.get("X-Content-Type-Options"), "nosniff");
  const healthJson = await healthRes.json();
  assert.deepEqual(healthJson, {
    status: "ok",
    service: "framesafe-api",
    version: "0.5.1",
  });

  const manifestRes = await worker.fetch(
    new Request("https://api.example.test/v1/catalog/manifest.json"),
    { DB: db },
    ctx
  );
  assert.equal(manifestRes.status, 200);
  const manifest = await manifestRes.json();
  assert.equal(manifest.schemaVersion, 1);
  assert.ok(manifest.catalogVersion.length > 0);
  assert.match(manifest.profilesUrl, /^https:\/\//);
  assert.match(manifest.sha256, /^[0-9a-f]{64}$/);

  const notFound = await worker.fetch(
    new Request("https://api.example.test/unknown"),
    { DB: db },
    ctx
  );
  assert.equal(notFound.status, 404);
});

test("GET /v1/votes validates parameters and uses Workers Cache on repeat reads", async () => {
  const cache = installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();

  const badRes = await worker.fetch(
    new Request(
      "https://api.example.test/v1/votes?profileId=X!&socKey=sd8&tier=TIER_S"
    ),
    { DB: db },
    ctx
  );
  assert.equal(badRes.status, 400);

  const url =
    "https://api.example.test/v1/votes?profileId=pubg_tier_b_balanced_v1&socKey=exynos_9820&tier=TIER_B";
  const firstRes = await worker.fetch(new Request(url), { DB: db }, ctx);
  assert.equal(firstRes.status, 200);
  await ctx.flush();
  assert.equal(db.tallyQueryCount, 1);
  assert.equal(cache.entries.size, 1);

  const firstBody = await firstRes.json();
  assert.deepEqual(firstBody, {
    profileId: "pubg_tier_b_balanced_v1",
    socKey: "exynos_9820",
    tier: "TIER_B",
    socStable: 0,
    socHeated: 0,
    tierStable: 0,
    tierHeated: 0,
  });

  // Second request should be served from cache without hitting D1 again
  const secondRes = await worker.fetch(new Request(url), { DB: db }, ctx);
  assert.equal(secondRes.status, 200);
  assert.equal(db.tallyQueryCount, 1);
});

test("POST /v1/votes validates payload, deduplicates voters, supports vote switching, and invalidates cache", async () => {
  const cache = installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();

  const getUrl =
    "https://api.example.test/v1/votes?profileId=pubg_tier_b_balanced_v1&socKey=exynos_9820&tier=TIER_B";
  await worker.fetch(new Request(getUrl), { DB: db }, ctx);
  await ctx.flush();
  assert.equal(cache.entries.size, 1);

  // Invalid voterHash -> 400
  const invalidVote = await worker.fetch(
    new Request("https://api.example.test/v1/votes", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "1.2.3.4" },
      body: JSON.stringify({
        profileId: "pubg_tier_b_balanced_v1",
        socKey: "exynos_9820",
        tier: "TIER_B",
        vote: "STABLE",
        voterHash: "too-short",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(invalidVote.status, 400);

  // Oversized body -> 413
  const oversized = await worker.fetch(
    new Request("https://api.example.test/v1/votes", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "1.2.3.4" },
      body: JSON.stringify({ padding: "x".repeat(2500) }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(oversized.status, 413);

  const hash1 = validVoterHash("a");
  const voteReq = (vote, voterHash = hash1, ip = "1.2.3.4") =>
    new Request("https://api.example.test/v1/votes", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": ip },
      body: JSON.stringify({
        profileId: "pubg_tier_b_balanced_v1",
        socKey: "exynos_9820",
        tier: "TIER_B",
        vote,
        voterHash,
        appVersion: "0.3.0",
      }),
    });

  // 1st vote: STABLE
  const res1 = await worker.fetch(voteReq("STABLE"), { DB: db }, ctx);
  assert.equal(res1.status, 200);
  await ctx.flush();
  assert.equal(cache.entries.size, 0); // cache invalidated on vote change
  const body1 = await res1.json();
  assert.equal(body1.socStable, 1);
  assert.equal(body1.socHeated, 0);
  assert.equal(body1.tierStable, 1);

  // Duplicate identical vote from same voterHash does NOT double-count
  const resDup = await worker.fetch(voteReq("STABLE"), { DB: db }, ctx);
  assert.equal(resDup.status, 200);
  const bodyDup = await resDup.json();
  assert.equal(bodyDup.socStable, 1);
  assert.equal(bodyDup.socHeated, 0);

  // Switch vote from STABLE -> HEATED
  const resSwitch = await worker.fetch(voteReq("HEATED"), { DB: db }, ctx);
  assert.equal(resSwitch.status, 200);
  const bodySwitch = await resSwitch.json();
  assert.equal(bodySwitch.socStable, 0);
  assert.equal(bodySwitch.socHeated, 1);
  assert.equal(bodySwitch.tierStable, 0);
  assert.equal(bodySwitch.tierHeated, 1);
});

test("POST /v1/votes enforces hourly rate limit of 30 writes per IP", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();

  for (let i = 0; i < 30; i++) {
    const hash = i.toString(16).padStart(64, "0");
    const res = await worker.fetch(
      new Request("https://api.example.test/v1/votes", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "9.9.9.9" },
        body: JSON.stringify({
          profileId: "pubg_tier_b_balanced_v1",
          socKey: "exynos_9820",
          tier: "TIER_B",
          vote: "STABLE",
          voterHash: hash,
        }),
      }),
      { DB: db },
      ctx
    );
    assert.equal(res.status, 200, `Request ${i + 1} should succeed`);
  }

  const blocked = await worker.fetch(
    new Request("https://api.example.test/v1/votes", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "9.9.9.9" },
      body: JSON.stringify({
        profileId: "pubg_tier_b_balanced_v1",
        socKey: "exynos_9820",
        tier: "TIER_B",
        vote: "STABLE",
        voterHash: validVoterHash("f"),
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(blocked.status, 429);
  assert.equal(blocked.headers.get("Retry-After"), "3600");
});

test("POST /v1/feedback validates fields, stores feedback, and enforces rate limit of 12/hr", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();

  // Invalid JSON body -> 400
  const malformedJson = await worker.fetch(
    new Request("https://api.example.test/v1/feedback", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "5.5.5.5" },
      body: "{not-valid-json",
    }),
    { DB: db },
    ctx
  );
  assert.equal(malformedJson.status, 400);

  // Oversized feedback payload (>4096 bytes) -> 413
  const tooBigFeedback = await worker.fetch(
    new Request("https://api.example.test/v1/feedback", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "5.5.5.5" },
      body: JSON.stringify({ category: "IDEA", message: "a".repeat(4500) }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(tooBigFeedback.status, 413);

  // Too short message -> 400
  const shortRes = await worker.fetch(
    new Request("https://api.example.test/v1/feedback", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "5.5.5.5" },
      body: JSON.stringify({
        category: "BUG",
        message: "hi",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(shortRes.status, 400);

  // Invalid category -> 400
  const badCat = await worker.fetch(
    new Request("https://api.example.test/v1/feedback", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "5.5.5.5" },
      body: JSON.stringify({
        category: "SPAM",
        message: "Valid length message",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(badCat.status, 400);

  // Valid feedback
  const okRes = await worker.fetch(
    new Request("https://api.example.test/v1/feedback", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "5.5.5.5" },
      body: JSON.stringify({
        category: "game_request",
        message: "Please add Honor of Kings!\u0000",
        gameId: "honor_of_kings",
        socKey: "exynos_9820",
        tier: "TIER_B",
        deviceModel: "Samsung SM-G975F <script>",
        appVersion: "0.3.0",
        locale: "tr",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(okRes.status, 201);
  const okBody = await okRes.json();
  assert.equal(okBody.status, "accepted");
  assert.ok(okBody.feedbackId);

  const saved = db.tables.user_feedback.get(okBody.feedbackId);
  assert.ok(saved);
  assert.equal(saved.category, "GAME_REQUEST");
  assert.equal(saved.message, "Please add Honor of Kings!");
  assert.equal(saved.device_model, "Samsung SM-G975F script");

  // 11 more requests (total 12) succeed; 13th hits 429
  for (let i = 1; i < 12; i++) {
    const res = await worker.fetch(
      new Request("https://api.example.test/v1/feedback", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "5.5.5.5" },
        body: JSON.stringify({
          category: "IDEA",
          message: `Feedback entry number ${i}`,
        }),
      }),
      { DB: db },
      ctx
    );
    assert.equal(res.status, 201);
  }

  const limited = await worker.fetch(
    new Request("https://api.example.test/v1/feedback", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "5.5.5.5" },
      body: JSON.stringify({
        category: "IDEA",
        message: "13th request should be rate limited",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(limited.status, 429);
  assert.equal(limited.headers.get("Retry-After"), "3600");
});

test("POST /v1/account/sync persists tier + welcome receipt and DELETE /v1/account deletes it", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = validVoterHash("c");

  const syncRes = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "7.7.7.7" },
      body: JSON.stringify({
        email: "gamer@gmail.com",
        tokenHash,
        displayName: "Huseyin",
        tier: "BEAST_PRO",
        activeSku: "fpspal_beast_pro_lifetime",
        eliteTheme: "BEAST_CRIMSON",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(syncRes.status, 200);
  const body = await syncRes.json();
  assert.equal(body.status, "synced");
  assert.equal(body.tier, "BEAST_PRO");
  assert.equal(body.eliteTheme, "BEAST_CRIMSON");
  assert.equal(body.purchaseVerified, false);
  assert.equal(body.previewMode, true);
  assert.match(body.welcomeReceiptId, /^ELITE-[0-9A-F]{8}$/);
  assert.equal(db.tables.user_accounts.size, 1);
  // Critical P4.5 invariant: D1 must NEVER persist unverified PRO/BEAST_PRO
  const storedRow = [...db.tables.user_accounts.values()][0];
  assert.equal(storedRow.tier, "FREE");
  assert.equal(storedRow.purchase_verified, 0);

  const delRes = await worker.fetch(
    new Request("https://api.example.test/v1/account", {
      method: "DELETE",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "7.7.7.7" },
      body: JSON.stringify({ email: "gamer@gmail.com", tokenHash }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(delRes.status, 200);
  assert.equal(db.tables.user_accounts.size, 0);
});

test("POST /v1/account/sync in STRICT_BILLING_ENFORCEMENT rejects unverified paid tiers", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = validVoterHash("d");

  const res = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "8.8.8.8" },
      body: JSON.stringify({
        email: "strict@gmail.com",
        tokenHash,
        displayName: "StrictUser",
        tier: "BEAST_PRO",
        activeSku: "fpspal_beast_pro_lifetime",
        eliteTheme: "BEAST_CRIMSON",
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true" },
    ctx
  );
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.equal(body.tier, "FREE");
  assert.equal(body.eliteTheme, "CLASSIC");
  assert.equal(body.purchaseVerified, false);
  assert.equal(body.previewMode, false);
});

test("POST /v1/account/sync verifies Google Play inapp & subs tokens via RS256 Service Account", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = validVoterHash("e");

  const keyPair = await crypto.subtle.generateKey(
    {
      name: "RSASSA-PKCS1-v1_5",
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: "SHA-256",
    },
    true,
    ["sign", "verify"]
  );
  const pkcs8 = await crypto.subtle.exportKey("pkcs8", keyPair.privateKey);
  const pemBody = Buffer.from(pkcs8)
    .toString("base64")
    .match(/.{1,64}/g)
    .join("\n");
  const serviceAccountJson = JSON.stringify({
    client_email: "play-verifier@fpspal.iam.gserviceaccount.com",
    private_key: `-----BEGIN PRIVATE KEY-----\n${pemBody}\n-----END PRIVATE KEY-----`,
  });

  const origFetch = globalThis.fetch;
  let mockProductState = 0;
  globalThis.fetch = async (url) => {
    const u = String(url);
    if (u.startsWith("https://oauth2.googleapis.com/token")) {
      return new Response(
        JSON.stringify({ access_token: "mock_google_token", expires_in: 3600 }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u.includes("/purchases/products/fpspal_beast_pro_lifetime/tokens/")) {
      return new Response(
        JSON.stringify({
          purchaseState: mockProductState,
          obfuscatedExternalAccountId: tokenHash,
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    if (u.includes("/purchases/subscriptionsv2/tokens/")) {
      return new Response(
        JSON.stringify({
          subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
          externalAccountIdentifiers: { obfuscatedExternalAccountId: tokenHash },
          lineItems: [
            {
              productId: "fpspal_pro_season_3m",
              expiryTime: new Date(Date.now() + 86_400_000).toISOString(),
            },
          ],
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }
    return new Response("not found", { status: 404 });
  };

  try {
    // 1. Valid inapp lifetime purchase -> verified BEAST_PRO persisted in D1
    const okRes = await worker.fetch(
      new Request("https://api.example.test/v1/account/sync", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "6.6.6.6" },
        body: JSON.stringify({
          email: "paid@gmail.com",
          tokenHash,
          displayName: "PaidPlayer",
          tier: "BEAST_PRO",
          activeSku: "fpspal_beast_pro_lifetime",
          eliteTheme: "BEAST_CRIMSON",
          purchaseToken: "valid_play_purchase_token_1234567890",
        }),
      }),
      { DB: db, GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: serviceAccountJson },
      ctx
    );
    assert.equal(okRes.status, 200);
    const okBody = await okRes.json();
    assert.equal(okBody.tier, "BEAST_PRO");
    assert.equal(okBody.purchaseVerified, true);
    const storedPaid = [...db.tables.user_accounts.values()][0];
    assert.equal(storedPaid.tier, "BEAST_PRO");
    assert.equal(storedPaid.purchase_verified, 1);

    // 2. Valid subs purchase on second account -> verified PRO persisted with expiry
    const subRes = await worker.fetch(
      new Request("https://api.example.test/v1/account/sync", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "6.6.6.6" },
        body: JSON.stringify({
          email: "sub@gmail.com",
          tokenHash,
          tier: "PRO",
          activeSku: "fpspal_pro_season_3m",
          eliteTheme: "ELITE_GOLD",
          purchaseToken: "valid_sub_purchase_token_1234567890",
        }),
      }),
      { DB: db, GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: serviceAccountJson },
      ctx
    );
    assert.equal(subRes.status, 200);
    const subBody = await subRes.json();
    assert.equal(subBody.tier, "PRO");
    assert.equal(subBody.purchaseVerified, true);

    // 3. Canceled purchaseState (1) on third account -> stays FREE
    mockProductState = 1;
    const canceledRes = await worker.fetch(
      new Request("https://api.example.test/v1/account/sync", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "6.6.6.6" },
        body: JSON.stringify({
          email: "refunded@gmail.com",
          tokenHash,
          tier: "BEAST_PRO",
          activeSku: "fpspal_beast_pro_lifetime",
          eliteTheme: "BEAST_CRIMSON",
          purchaseToken: "canceled_play_purchase_token_123456",
        }),
      }),
      { DB: db, GOOGLE_PLAY_SERVICE_ACCOUNT_JSON: serviceAccountJson },
      ctx
    );
    assert.equal(canceledRes.status, 200);
    const canceledBody = await canceledRes.json();
    assert.equal(canceledBody.tier, "FREE");
    assert.equal(canceledBody.purchaseVerified, false);
  } finally {
    globalThis.fetch = origFetch;
  }
});

test("POST /v1/account/sync preserves FOUNDER_TESTER_LIFETIME Pro across strictMode while blocking post-launch spoofing", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = validVoterHash("f");

  // 1. Closed-test user connects Gmail before strictMode is enabled -> tagged founder_tester = 1
  const closedRes = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "9.9.9.9" },
      body: JSON.stringify({
        email: "founder@gmail.com",
        tokenHash,
        displayName: "FounderTester",
        tier: "FREE",
        eliteTheme: "CLASSIC",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(closedRes.status, 200);
  const closedBody = await closedRes.json();
  assert.equal(closedBody.founderTester, true);

  // 2. Production strictMode turns on -> founder tester receives lifetime PRO without Play receipt
  const prodFounderRes = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "9.9.9.9" },
      body: JSON.stringify({
        email: "founder@gmail.com",
        tokenHash,
        displayName: "FounderTester",
        tier: "FREE",
        eliteTheme: "ELITE_GOLD",
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true" },
    ctx
  );
  assert.equal(prodFounderRes.status, 200);
  const prodFounderBody = await prodFounderRes.json();
  assert.equal(prodFounderBody.tier, "PRO");
  assert.equal(prodFounderBody.activeSku, "FOUNDER_TESTER_LIFETIME");
  assert.equal(prodFounderBody.founderTester, true);
  assert.equal(prodFounderBody.purchaseVerified, false);

  // 3. Brand-new post-launch user under strictMode cannot spoof PRO or BEAST_PRO
  const lateRes = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "9.9.9.9" },
      body: JSON.stringify({
        email: "latecomer@gmail.com",
        tokenHash,
        tier: "BEAST_PRO",
        activeSku: "fpspal_beast_pro_lifetime",
        eliteTheme: "BEAST_CRIMSON",
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true" },
    ctx
  );
  assert.equal(lateRes.status, 200);
  const lateBody = await lateRes.json();
  assert.equal(lateBody.tier, "FREE");
  assert.equal(lateBody.founderTester, false);
  assert.equal(lateBody.purchaseVerified, false);
});

// --- iOS StoreKit 2 JWS (P-384 Root -> P-256 Inter -> P-256 Leaf) & Sign in with Apple /auth/revoke Tests ---

function derLen(n) {
  if (n < 0x80) return Uint8Array.from([n]);
  if (n < 0x100) return Uint8Array.from([0x81, n]);
  return Uint8Array.from([0x82, (n >> 8) & 0xff, n & 0xff]);
}

function derWrap(tag, ...parts) {
  const total = parts.reduce((acc, p) => acc + p.length, 0);
  const lenBytes = derLen(total);
  const out = new Uint8Array(1 + lenBytes.length + total);
  out[0] = tag;
  out.set(lenBytes, 1);
  let pos = 1 + lenBytes.length;
  for (const p of parts) {
    out.set(p, pos);
    pos += p.length;
  }
  return out;
}

function derInt(bytes) {
  let s = bytes;
  while (s.length > 1 && s[0] === 0 && (s[1] & 0x80) === 0) s = s.subarray(1);
  if (s[0] & 0x80) {
    const padded = new Uint8Array(s.length + 1);
    padded[0] = 0;
    padded.set(s, 1);
    s = padded;
  }
  return derWrap(0x02, s);
}

function p1363ToDerEcdsa(sigBytes) {
  const half = sigBytes.length / 2;
  return derWrap(0x30, derInt(sigBytes.subarray(0, half)), derInt(sigBytes.subarray(half)));
}

async function buildMockX509Cert(subjectPublicKey, issuerPrivateKey, issuerHash) {
  const spki = new Uint8Array(await crypto.subtle.exportKey("spki", subjectPublicKey));
  const version = derWrap(0xa0, derWrap(0x02, Uint8Array.from([2])));
  const serial = derWrap(0x02, Uint8Array.from([1]));
  const alg = derWrap(0x30, derWrap(0x06, Uint8Array.from([0x2a, 0x86, 0x48, 0xce, 0x3d, 0x04, 0x03, 0x02])));
  const name = derWrap(0x30);
  const validity = derWrap(0x30);
  const tbs = derWrap(0x30, version, serial, alg, name, validity, name, spki);
  const sigP1363 = new Uint8Array(
    await crypto.subtle.sign({ name: "ECDSA", hash: issuerHash }, issuerPrivateKey, tbs)
  );
  const sigDer = p1363ToDerEcdsa(sigP1363);
  const bitString = new Uint8Array(1 + sigDer.length);
  bitString[0] = 0;
  bitString.set(sigDer, 1);
  return derWrap(0x30, tbs, alg, derWrap(0x03, bitString));
}

function b64Url(buf) {
  return Buffer.from(buf).toString("base64").replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function buildSignedAppleJwsChain(payloadObj) {
  const rootKp = await crypto.subtle.generateKey({ name: "ECDSA", namedCurve: "P-384" }, true, ["sign", "verify"]);
  const interKp = await crypto.subtle.generateKey({ name: "ECDSA", namedCurve: "P-256" }, true, ["sign", "verify"]);
  const leafKp = await crypto.subtle.generateKey({ name: "ECDSA", namedCurve: "P-256" }, true, ["sign", "verify"]);

  const rootDer = await buildMockX509Cert(rootKp.publicKey, rootKp.privateKey, "SHA-384");
  const interDer = await buildMockX509Cert(interKp.publicKey, rootKp.privateKey, "SHA-384");
  const leafDer = await buildMockX509Cert(leafKp.publicKey, interKp.privateKey, "SHA-256");

  const headerB64 = b64Url(
    JSON.stringify({
      alg: "ES256",
      x5c: [
        Buffer.from(leafDer).toString("base64"),
        Buffer.from(interDer).toString("base64"),
        Buffer.from(rootDer).toString("base64"),
      ],
    })
  );
  const payloadB64 = b64Url(JSON.stringify(payloadObj));
  const signingInput = `${headerB64}.${payloadB64}`;
  const sig = await crypto.subtle.sign(
    { name: "ECDSA", hash: "SHA-256" },
    leafKp.privateKey,
    new TextEncoder().encode(signingInput)
  );
  const rootDigest = await crypto.subtle.digest("SHA-256", rootDer);
  const rootSha256 = Buffer.from(rootDigest).toString("hex");
  return { jws: `${signingInput}.${b64Url(sig)}`, rootSha256 };
}

test("POST /v1/account/sync verifies iOS StoreKit 2 ES256 JWS x5c chain (P-384 root -> P-256 leaf)", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = validVoterHash("1");

  const { jws, rootSha256 } = await buildSignedAppleJwsChain({
    bundleId: "com.huseyindev.framesafe",
    productId: "fpspal_pro_season_3m",
    environment: "Production",
    expiresDate: Date.now() + 86_400_000 * 90,
    appAccountToken: "11111111-1111-4111-a111-111111111111",
  });

  const res = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.0.0.1" },
      body: JSON.stringify({
        platform: "ios",
        email: "iosgamer@privaterelay.appleid.com",
        tokenHash,
        displayName: "iOS Player",
        tier: "PRO",
        activeSku: "fpspal_pro_season_3m",
        eliteTheme: "ELITE_GOLD",
        appleTransactionJws: jws,
        appleAppAccountToken: "11111111-1111-4111-a111-111111111111",
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true", APPLE_TRUSTED_ROOT_SHA256: rootSha256 },
    ctx
  );
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.equal(body.tier, "PRO");
  assert.equal(body.purchaseVerified, true);
  assert.equal(body.activeSku, "fpspal_pro_season_3m");
});

test("POST /v1/account/sync rejects untrusted root or revoked iOS JWS in strict mode", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = validVoterHash("2");

  const { jws: revokedJws, rootSha256 } = await buildSignedAppleJwsChain({
    bundleId: "com.huseyindev.framesafe",
    productId: "fpspal_pro_lifetime",
    environment: "Production",
    revocationDate: Date.now() - 1000,
  });

  const revokedRes = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.0.0.2" },
      body: JSON.stringify({
        platform: "ios",
        email: "refund@appleid.fpspal.app",
        tokenHash,
        tier: "PRO",
        activeSku: "fpspal_pro_lifetime",
        appleTransactionJws: revokedJws,
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true", APPLE_TRUSTED_ROOT_SHA256: rootSha256 },
    ctx
  );
  const revokedBody = await revokedRes.json();
  assert.equal(revokedBody.tier, "FREE");
  assert.equal(revokedBody.purchaseVerified, false);

  // Untrusted root (default Apple Root CA - G3 won't match mock root)
  const untrustedRes = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.0.0.2" },
      body: JSON.stringify({
        platform: "ios",
        email: "spoof@appleid.fpspal.app",
        tokenHash,
        tier: "PRO",
        activeSku: "fpspal_pro_lifetime",
        appleTransactionJws: revokedJws,
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true" },
    ctx
  );
  const untrustedBody = await untrustedRes.json();
  assert.equal(untrustedBody.tier, "FREE");
  assert.equal(untrustedBody.purchaseVerified, false);
});

test("DELETE /v1/account revokes Sign in with Apple token via /auth/token + /auth/revoke and deletes D1 row", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = validVoterHash("3");

  const kp = await crypto.subtle.generateKey({ name: "ECDSA", namedCurve: "P-256" }, true, ["sign", "verify"]);
  const pkcs8 = await crypto.subtle.exportKey("pkcs8", kp.privateKey);
  const pemBody = Buffer.from(pkcs8).toString("base64").match(/.{1,64}/g).join("\n");
  const pem = `-----BEGIN PRIVATE KEY-----\n${pemBody}\n-----END PRIVATE KEY-----`;

  const origFetch = globalThis.fetch;
  const calledUrls = [];
  globalThis.fetch = async (url) => {
    const u = String(url);
    calledUrls.push(u);
    if (u === "https://appleid.apple.com/auth/token") {
      return new Response(JSON.stringify({ refresh_token: "apple_ref_tok_123" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    }
    if (u === "https://appleid.apple.com/auth/revoke") {
      return new Response("", { status: 200 });
    }
    return new Response("not found", { status: 404 });
  };

  try {
    await worker.fetch(
      new Request("https://api.example.test/v1/account/sync", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.0.0.3" },
        body: JSON.stringify({
          platform: "ios",
          email: "del@appleid.fpspal.app",
          tokenHash,
          tier: "FREE",
        }),
      }),
      { DB: db },
      ctx
    );
    assert.equal(db.tables.user_accounts.size, 1);

    const delRes = await worker.fetch(
      new Request("https://api.example.test/v1/account", {
        method: "DELETE",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": "10.0.0.3" },
        body: JSON.stringify({
          email: "del@appleid.fpspal.app",
          tokenHash,
          appleAuthorizationCode: "c1234567890abcdef",
        }),
      }),
      {
        DB: db,
        APPLE_SIWA_PRIVATE_KEY_PEM: pem,
        APPLE_SIWA_KEY_ID: "KEY1234567",
        APPLE_TEAM_ID: "TEAM123456",
      },
      ctx
    );
    assert.equal(delRes.status, 200);
    const delBody = await delRes.json();
    assert.equal(delBody.status, "deleted");
    assert.equal(delBody.appleTokenRevoked, true);
    assert.equal(db.tables.user_accounts.size, 0);
    assert.deepEqual(calledUrls, [
      "https://appleid.apple.com/auth/token",
      "https://appleid.apple.com/auth/revoke",
    ]);
  } finally {
    globalThis.fetch = origFetch;
  }
});

test("DELETE /v1/votes atomically decrements tallies using stored tier and is idempotent", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const voterHash = "a".repeat(64);

  const postRes = await worker.fetch(
    new Request("https://api.example.test/v1/votes", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.41" },
      body: JSON.stringify({
        profileId: "pubg_mobile_tier_b_balanced",
        socKey: "exynos_9820",
        tier: "TIER_B",
        vote: "STABLE",
        voterHash,
        appVersion: "0.6.0",
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(postRes.status, 200);
  await ctx.flush();

  // Delete passing a mismatched tier to prove stored tier is used
  const delRes1 = await worker.fetch(
    new Request("https://api.example.test/v1/votes", {
      method: "DELETE",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.41" },
      body: JSON.stringify({
        entries: [
          {
            profileId: "pubg_mobile_tier_b_balanced",
            socKey: "exynos_9820",
            tier: "TIER_A",
            voterHash,
          },
        ],
      }),
    }),
    { DB: db },
    ctx
  );
  assert.equal(delRes1.status, 200);
  const delBody1 = await delRes1.json();
  assert.equal(delBody1.deletedCount, 1);
  await ctx.flush();

  const getRes = await worker.fetch(
    new Request("https://api.example.test/v1/votes?profileId=pubg_mobile_tier_b_balanced&socKey=exynos_9820&tier=TIER_B"),
    { DB: db },
    ctx
  );
  const tally = await getRes.json();
  assert.equal(tally.socStable, 0);
  assert.equal(tally.tierStable, 0);

  // Repeating DELETE must be idempotent (0 deleted)
  const delRes2 = await worker.fetch(
    new Request("https://api.example.test/v1/votes", {
      method: "DELETE",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.41" },
      body: JSON.stringify({
        entries: [
          {
            profileId: "pubg_mobile_tier_b_balanced",
            socKey: "exynos_9820",
            tier: "TIER_B",
            voterHash,
          },
        ],
      }),
    }),
    { DB: db },
    ctx
  );
  const delBody2 = await delRes2.json();
  assert.equal(delBody2.deletedCount, 0);
});

test("POST /v1/account/sync persists appIcon in D1, restores on 2nd device, and coerces PRO tier", async () => {
  installGlobalCaches();
  const db = new MockD1Database();
  const ctx = createExecContext();
  const tokenHash = "b".repeat(64);
  const email = "icon@fpspal.app";

  // Seed a verified PRO account in D1
  const res1 = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.51" },
      body: JSON.stringify({
        email,
        tokenHash,
        tier: "FREE",
        eliteTheme: "CLASSIC",
        appIcon: "DEFAULT",
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true" },
    ctx
  );
  assert.equal(res1.status, 200);
  const [accountKey, seeded] = [...db.tables.user_accounts.entries()][0];
  db.tables.user_accounts.set(accountKey, {
    ...seeded,
    tier: "PRO",
    active_sku: "fpspal_pro_season_3m",
    purchase_verified: 1,
    expiry_time_ms: 0,
  });

  // Device 1 sets BEAST_CRIMSON on a PRO account -> coerced to ELITE_GOLD and persisted in D1
  const res2 = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.51" },
      body: JSON.stringify({
        email,
        tokenHash,
        tier: "PRO",
        activeSku: "fpspal_pro_season_3m",
        eliteTheme: "ELITE_GOLD",
        appIcon: "BEAST_CRIMSON",
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true" },
    ctx
  );
  const body2 = await res2.json();
  assert.equal(body2.appIcon, "ELITE_GOLD");
  assert.equal(db.tables.user_accounts.get(accountKey).app_icon, "ELITE_GOLD");

  // Device 2 logs in with default appIcon -> restores ELITE_GOLD from D1
  const res3 = await worker.fetch(
    new Request("https://api.example.test/v1/account/sync", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "198.51.100.51" },
      body: JSON.stringify({
        email,
        tokenHash,
        tier: "PRO",
        activeSku: "fpspal_pro_season_3m",
        eliteTheme: "CLASSIC",
        appIcon: "DEFAULT",
      }),
    }),
    { DB: db, STRICT_BILLING_ENFORCEMENT: "true" },
    ctx
  );
  const body3 = await res3.json();
  assert.equal(body3.appIcon, "ELITE_GOLD");
});
