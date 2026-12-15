-- FrameSafe Community Profile Voting Schema (Cloudflare D1 / SQLite)
-- Zero PII: stores only anonymous per-install SHA-256 vote tokens and coarse SoC/Tier tallies.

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
