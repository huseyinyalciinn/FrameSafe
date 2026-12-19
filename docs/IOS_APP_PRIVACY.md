# FpsPal — Apple App Store Connect "App Privacy (Nutrition Labels)" Cevap Anahtarı (`v1.0.0`)

> **Tarih:** 2026-12-19 · **Kaynak doğrulama:** `ios/FpsPalApp/PrivacyInfo.xcprivacy`, `ios/FpsPalWidgets/PrivacyInfo.xcprivacy`, `ios/Packages/FpsPalCore/`, `backend/framesafe-worker/worker.js`

## 1. Genel Beyan
- **Do you or your third-party partners collect data from this app?** → **Yes** *(yalnızca kullanıcının isteğe bağlı olarak gönderdiği oylar, geri bildirimler, Apple ile Giriş ve StoreKit 2 satın alımları için; hiçbir reklam SDK'sı veya izleme yoktur).*
- **Data Used to Track You (`NSPrivacyTracking`):** **None (`false`)** — IDFA / ATT penceresi yok.

## 2. Veri Türleri Tablosu (App Store Connect Formu)
| Veri Türü | Linked to User | Used for Tracking | Purpose | Kaynak |
| :--- | :-: | :-: | :--- | :--- |
| **Contact Info → Email Address** | ✅ *(yalnızca isteğe bağlı Sign in with Apple kullanılırsa)* | ❌ | App Functionality | `AccountSyncClient` (`POST /v1/account/sync`, maskelenmiş/hash'li) |
| **Purchases → Purchase History** | ✅ *(yalnızca isteğe bağlı Elit Pro alınırsa)* | ❌ | App Functionality | `StoreKitManager` + `worker.js` StoreKit 2 JWS doğrulama |
| **User Content → Other User Content** | ❌ | ❌ | App Functionality | `FeedbackClient` (`POST /v1/feedback` — isteğe bağlı) |
| **Usage Data → Other Usage Data** | ❌ | ❌ | App Functionality | `CommunityVoteClient` (`POST /v1/votes` — anonim oy) |

## 3. Required Reason API Beyanları (`PrivacyInfo.xcprivacy` — Hem `FpsPalApp` Hem `FpsPalWidgets`)
- `NSPrivacyAccessedAPICategoryUserDefaults` → **`CA92.1`**
- `NSPrivacyAccessedAPICategoryDiskSpace` → **`E174.1`**, **`85F4.1`**
- `NSPrivacyAccessedAPICategoryFileTimestamp` → **`C617.1`**

## 4. Hesap & Veri Silme (`Guideline 5.1.1(v)`)
- **Uygulama İçi:** *Ayarlar → Hesabımı ve Bulut Verilerimi Sil* (`DELETE /v1/account` + Apple `/auth/revoke`).
- **Web Destek:** `https://huseyinyalciinn.github.io/FrameSafe/support/` ve `huseyinyalciinn@gmail.com`.
