# FrameSafe Cloudflare Worker + D1 API

- **Live Base URL:** `https://framesafe-api.huseyinyalciinn.workers.dev`
- **D1 Database:** `framesafe_votes_db` (`d6f8f2e6-4e87-4525-be20-bbf18ac6c40b`)
- **Privacy Guarantee:** Zero user accounts, zero `AD_ID`/`ANDROID_ID`, zero raw IP storage.

## Endpoints

| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/health` | Service health check |
| `GET` | `/v1/catalog/manifest.json` | Edge-cached OTA catalog manifest with SHA-256 |
| `GET` | `/v1/votes?profileId=...&socKey=...&tier=...` | Edge-cached community vote tallies (max 2 D1 primary-key rows per cache miss) |
| `POST` | `/v1/votes` | Deduplicated anonymous vote upsert (`STABLE` / `HEATED`) with hourly IP-hash rate limit |
| `POST` | `/v1/feedback` | Zero-account in-app feedback, game requests, setting tips & bug reports (`user_feedback` D1 table) |
