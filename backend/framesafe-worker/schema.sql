-- FrameSafe Community Profile Voting & In-App Feedback Schema (Cloudflare D1 / SQLite)
-- Zero PII: stores only anonymous per-install SHA-256 vote tokens, coarse SoC/Tier tallies,
-- and zero-account user feedback / game requests.

CREATE TABLE IF NOT EXISTS profile_votes (
  profile_id TEXT NOT NULL,
  soc_key TEXT NOT NULL,
  tier TEXT NOT NULL,
  voter_hash TEXT NOT NULL,
  vote TEXT NOT NULL CHECK (vote IN ('STABLE', 'HEATED')),
  app_version TEXT NOT NULL DEFAULT '0.2.0',
  updated_at INTEGER NOT NULL,
  PRIMARY KEY (profile_id, soc_key, voter_hash)
) WITHOUT ROWID;

CREATE TABLE IF NOT EXISTS vote_tallies (
  profile_id TEXT NOT NULL,
  bucket_key TEXT NOT NULL,
  stable_count INTEGER NOT NULL DEFAULT 0,
  heated_count INTEGER NOT NULL DEFAULT 0,
  updated_at INTEGER NOT NULL,
  PRIMARY KEY (profile_id, bucket_key)
) WITHOUT ROWID;

CREATE TABLE IF NOT EXISTS rate_limits (
  ip_bucket TEXT NOT NULL,
  window_hour INTEGER NOT NULL,
  hit_count INTEGER NOT NULL DEFAULT 1,
  PRIMARY KEY (ip_bucket, window_hour)
) WITHOUT ROWID;

CREATE TABLE IF NOT EXISTS user_feedback (
  feedback_id TEXT PRIMARY KEY,
  category TEXT NOT NULL CHECK (category IN ('GAME_REQUEST', 'RECIPE_TUNE', 'BUG', 'IDEA')),
  message TEXT NOT NULL,
  game_id TEXT NOT NULL DEFAULT '',
  soc_key TEXT NOT NULL DEFAULT '',
  tier TEXT NOT NULL DEFAULT '',
  device_model TEXT NOT NULL DEFAULT '',
  app_version TEXT NOT NULL DEFAULT '0.3.0',
  locale TEXT NOT NULL DEFAULT 'en',
  created_at INTEGER NOT NULL
) WITHOUT ROWID;

CREATE TABLE IF NOT EXISTS user_accounts (
  account_key TEXT PRIMARY KEY,
  email_masked TEXT NOT NULL,
  display_name TEXT NOT NULL DEFAULT '',
  tier TEXT NOT NULL DEFAULT 'FREE' CHECK (tier IN ('FREE', 'PRO', 'BEAST_PRO')),
  active_sku TEXT NOT NULL DEFAULT '',
  elite_theme TEXT NOT NULL DEFAULT 'CLASSIC',
  saved_modes_json TEXT NOT NULL DEFAULT '{}',
  custom_games_json TEXT NOT NULL DEFAULT '[]',
  welcome_sent_at INTEGER NOT NULL DEFAULT 0,
  purchase_verified INTEGER NOT NULL DEFAULT 0,
  purchase_token_hash TEXT NOT NULL DEFAULT '',
  expiry_time_ms INTEGER NOT NULL DEFAULT 0,
  updated_at INTEGER NOT NULL
) WITHOUT ROWID;
