# FpsPal — 12×14 Kapalı Testten Google Play Üretim Erişimine Geçiş Kiti (`Production Access Kit` v2.0)

> **Hazırlayan Birimler:** `qa-release-ops` + `localization-aso` + `anti-cheat-legal` + `product-intelligence`
> **Güncelleme Tarihi:** 2026-12-26 · **Canlı Kapalı Test Kanalı:** `Kapalı test - Alpha` (`9 (0.5.1 / vc9)` canlı → `10 (0.6.0 / vc10)` Üretim Adayı `-PallowClosedTestPreview=false` hazır)
> **Play Politikası Referansı:** [Google Play App Testing Requirements (12 Testers × 14 Continuous Days)](https://support.google.com/googleplay/android-developer/answer/14151465)

---

## 1. Güncel Kapalı Test Durumu (26 Aralık 2026 Canlı Doğrulama)

- **Canlı Test Grubu:** `framesafe-testers@googlegroups.com` ([Google Groups](https://groups.google.com/g/framesafe-testers) — **`32` üye**, `0` bekleyen üye/mesaj)
- **Katılım Bağlantıları:**
  - Web: `https://play.google.com/apps/testing/com.huseyindev.framesafe`
  - Android: `https://play.google.com/store/apps/details?id=com.huseyindev.framesafe`
- **Canlı Play Console Sayacı (`4973562237731217320`):** **`12 test kullanıcısı kesintisiz olarak 4 gündür kayıtlı`** (Üretime Erişim başvurusu: ~**`4–5 Ocak 2027`**).
- **Topluluk Kanalları:** Technopat Sosyal `#4220346` (`64+` görüntüleme, moderasyon onaylı), DonanımHaber `#164496395` (`69+` tıklama), yakın çevre ve ortak Android test havuzu.
- **Sıfır Emülatör / Sıfır Teşvik Kuralı:** Tüm kurulumlar gerçek fiziksel Android cihazlarda yapılmıştır; puan veya 5 yıldız karşılığı teşvik sunulmamıştır.

---

## 2. Kapalı Test Boyunca Yayınlanan Sürümler (Engagement Sinyali)

1. **`v0.2.2 (vc4)` — 17 Aralık 2026:** İlk kapalı test yayını (10 oyun, 5 UI dili, 11 mağaza dili, donanım/termal tarama ve anonim topluluk oylaması).
2. **`v0.5.0 (vc8)` — 19 Aralık 2026:** `4×2` Hızlı Başlatıcı Ana Ekran Widget'ı, overlay'siz üst bildirim mod kokpiti, uygulama içi 5 sn geri bildirim (`POST /v1/feedback`), maç sonu termal karne + `1080×1350` paylaşım kartı, `C1` Play Store izolasyonu (`play` vs `beastHelper`), isteğe bağlı Google Mail bulut eşitleme ve Google Play Billing `8.3.0`.
3. **`v0.5.1 (vc9)` — 19 Aralık 2026 (Canlı Kapalı Test):** Katalog **13 oyuna / 195 5-dilli profile / 76 işlemciye** çıkarıldı (`Honor of Kings`, `Wuthering Waves`, `Standoff 2`), isteğe bağlı sıcaklık/tester bildirimleri ve `FOUNDER_TESTER_LIFETIME` koruması eklendi.
4. **`v0.6.0 (vc10)` — Üretim Adayı (`release_upload/FpsPal-0.6.0-vc10.aab`, `-PallowClosedTestPreview=false`):** Etkileşimli 3 adımlı kokpit rehberi, 4 sekmeli `Elit Kulüp`, dinamik ana ekran uygulama logoları, `4×2` widget OLED temaları, sunucudan gerçek topluluk oyu geri çekme (`DELETE /v1/votes`), `°C/°F` & dokunsal titreşim, vektör ikon standardı ve 5 SKU üretim ödeme kilidi.

---

## 3. Google Play "Üretime Erişim Başvurusu" (Production Access) Anket Taslağı (`~4 Ocak 2027`)

### Soru Grubu 1 — Kapalı Test Hakkında (`About your closed test`)

1. **How did you recruit testers for your closed test?**
   > We recruited real mobile gamers through a dedicated opt-in Google Group (`framesafe-testers@googlegroups.com`, 32 members) shared across three organic channels: (1) peers and family members using diverse Android devices, (2) Turkish tech and gaming forums (Technopat Sosyal thread #4220346 and DonanımHaber thread #164496395), and (3) Android closed-testing communities. Over 12 real physical devices (Samsung Exynos/Snapdragon, Xiaomi/Redmi/POCO MediaTek/Snapdragon, and Pixel devices on Android 10–16) stayed continuously opted in for 14+ days without emulators or incentivized reviews.

2. **How engaged were your testers and how did you collect feedback?**
   > Testers installed FpsPal from Google Play, ran live chipset/GPU/battery thermal scans, applied in-game settings recipes across 13 supported games (including PUBG Mobile, Mobile Legends, Call of Duty Mobile, Brawl Stars, Honor of Kings, Wuthering Waves, and Standoff 2), tested the 4×2 quick-launch home widget and notification comfort-mode switcher during matches, and submitted stability votes (`Runs Smooth` / `Ran Hot`) and written feedback. We collected feedback via our built-in 5-second feedback sheet (`POST /v1/feedback`, requiring no login or GitHub) and direct tester threads in Google Groups and community forums.

### Soru Grubu 2 — Üretime Hazırlık Hakkında (`About your app's readiness for production`)

3. **What changes did you make to your app based on closed-test feedback?**
   > Throughout closed testing (`vc4` → `vc8` → `vc9` → `vc10`), we shipped targeted usability, reliability, localization, and compliance improvements:
   > 1. **Interactive Onboarding & Craft:** Added a skippable 3-step visual cockpit guide (`? Guide`) and an expandable 3-step "How to apply" helper inside every game profile so first-time players immediately understand how to apply recipes inside each game's Graphics menu.
   > 2. **Expanded Multi-Game & 5-Language Parity:** Expanded the offline-first catalog to 13 games (195 profiles across 76 chipsets) with complete 5-language UI and recipe parity (`en`, `tr`, `id`, `pt-BR`, `es`), plus `°C/°F` and haptic toggles.
   > 3. **Widget & Notification Reliability:** Moved 4×2 widget rendering and app-icon bitmap loading off the main thread (`goAsync()` + `Dispatchers.IO`), fixed preference-sync ordering, and verified zero-overlay status-bar mode switching.
   > 4. **Self-Service Privacy & Billing Compliance:** Added real server-side community vote withdrawal (`DELETE /v1/votes`), cloud account deletion (`DELETE /v1/account`), Google Play Billing `8.3.0` with server-side RS256 receipt verification, and strict `C1` Play-safe flavor isolation (`0` privileged system strings, `< 4.0 MiB` AAB).
   > 5. **Accessibility & Lint Hygiene:** Enlarged interactive touch targets to `≥ 48dp`, replaced emoji prefixes with crisp vector icons, and achieved `0` Android Debug/Release Lint warnings.

4. **How did you verify that your app is ready for production?**
   > Every release candidate passes automated JVM unit test suites across both flavors (`testDebugUnitTest`, `testReleaseUnitTest`), strict zero-warning Android Debug & Release Lint (`lintDebug`, `lintRelease`), automated binary `C1` Play isolation audit (`verifyPlayReleaseC1Isolation` confirming `< 4.0 MiB` AAB and `0` forbidden tokens), 5-language string parity (`356/356`), 11-locale store metadata & KVKK/6502 legal linters, Cloudflare Worker API unit tests (`14/14`), GitHub Actions CI (`Android CI`, `iOS macos-15 CI`, `Pages`), and physical-device `.mp4` screen-recorded QA on real Samsung Galaxy hardware (`SM-G975F`) with `0` crashes or ANRs in `logcat`.

---

## 4. Gün 14 Üretim Başvurusu Son Kontrol Listesi (`~4–5 Ocak 2027`)

- [ ] Play Console Kontrol Paneli'nde `12/12` kesintisiz `14` gün tamamlandı ve **`Üretime başvur`** aktif.
- [ ] `K2` mali müşavir & `0002` GVK 20/B IBAN değişimi tamamlandı (`docs/K6_BILLING_AND_TESTFLIGHT_LAUNCH_RUNBOOK.md`).
- [ ] Cloudflare Worker'a `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` + `STRICT_BILLING_ENFORCEMENT=true` tanımlandı (`FOUNDER_TESTER_LIFETIME` korunur).
- [ ] Play Console'daki 5 taslak SKU (`fpspal_pro_monthly`, `fpspal_pro_season_3m`, `fpspal_pro_lifetime`, `fpspal_beast_pro_season_3m`, `fpspal_beast_pro_lifetime`) tek tıkla **`Etkinleştir`** yapıldı.
- [ ] İmzalı `release_upload/FpsPal-0.6.0-vc10.aab` (`-PallowClosedTestPreview=false`, `jar verified.`, `C1` PASSED) Üretim kanalına yüklendi.
