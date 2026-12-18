# FpsPal — 12×14 Kapalı Testten Google Play Üretim Erişimine Geçiş Kiti (`Production Access Kit`)

> **Hazırlayan Birimler:** `qa-release-ops` + `localization-aso` + `anti-cheat-legal` + `product-intelligence`  
> **Tarih:** 2026-12-18 · **Hedef Kanal:** `Kapalı test - Alpha` (`0.2.2 (4)` canlı → `0.3.0 (5)` & `0.3.1 (6)` güncellemeleri)  
> **Play Politikası Referansı:** [Google Play App Testing Requirements (12 Testers × 14 Continuous Days)](https://support.google.com/googleplay/android-developer/answer/14151465)

---

## 1. Güncel Kapalı Test Durumu ve 15–20 Tester Tampon Stratejisi

- **Canlı Test Grubu:** `framesafe-testers@googlegroups.com` ([Google Groups](https://groups.google.com/g/framesafe-testers))
- **Katılım Bağlantıları:**
  - Web: `https://play.google.com/apps/testing/com.huseyindev.framesafe`
  - Android: `https://play.google.com/store/apps/details?id=com.huseyindev.framesafe`
- **Google Şartı:** En az **12 gerçek tester**ın kesintisiz **14 gün** boyunca opt-in kalması + inceleme sırasında gerçek kullanım ve geri bildirim/güncelleme sinyali görülmesi.
- **Neden 15–20 Tester Hedefleniyor? (`5–8 Kişilik Güvenlik Tamponu`):**
  - 12 kişide durulursa tek bir testerın erken çıkış/silme yapması 14 gün sayacını riske atar.
  - **Hedef Havuz Dağılımı (15–20 gerçek fiziksel Android cihaz):**
    1. **Yakın Çevre & YDS Ortak Havuzu (8–10 cihaz):** Günlük gerçek oyun açılışı yapabilen yakın çevre ve YDS test havuzundaki farklı Android sürümleri (Android 10–16).
    2. **Türkiye Teknoloji Toplulukları (4–5 cihaz):** Technopat Sosyal ve DonanımHaber ilgili konu/duyuru (`HuseyinDevHQ/docs/framesafe_lansman_duyuru_kiti.md` §0).
    3. **Global Test Değişimi (3–5 cihaz):** `r/AndroidClosedTesting` ve `TestersCommunity` (ekran görüntüsü kanıtlı karşılıklı test; 14 gün kaldırma yapmama taahhüdü).
- **Sıfır Emülatör / Sıfır Bot / Sıfır Teşvik Kuralı:**
  - Emülatör, aynı Wi-Fi/IP kümesinden çoklu sanal cihaz veya sahte hesap kesinlikle kullanılmaz.
  - Hiçbir testera *"5 yıldız ver"* veya ödül karşılığı puan teklif edilmez; istenen tek şey uygulamayı açıp oyun başlatma, widget/bildirim ve ayar reçetesi akışlarını gerçekten deneyip gördüğü aksaklığı uygulama içinden yazmasıdır.

---

## 2. 14 Günlük Kapalı Test Güncelleme Takvimi (Engagement Sinyali)

Google Play'in *"Testers were not engaged with your app"* reddini önlemek için kapalı test boyunca 2 anlamlı sürüm güncellemesi planlanır:

### Aşama A — Gün 1 (`v0.2.2` / `versionCode 4`) — Canlı Başlangıç (17 Ara 2026)
- 12+ gerçek cihazda kurulum, donanım/SoC/GPU taraması, 10 oyun reçetesi, TR/EN/ID/PT-BR/ES arayüz ve topluluk oylaması doğrulaması.

### Aşama B — Gün 4–5 Güncellemesi (`v0.3.0` / `versionCode 5`)
> [!IMPORTANT]
> **`v0.3.0 (5)` Play Console'a Yüklenmeden Önce Zorunlu Ön Koşullar (Kurucu K2):**
> 1. `backend/framesafe-worker/worker.js` (`POST /v1/feedback` + `user_feedback` tablosu) Cloudflare'a deploy edilmelidir (`wrangler deploy`).
> 2. Play Console → **Veri Güvenliği** formuna `docs/DATA_SAFETY.md` uyumlu olarak **"Kullanıcı tarafından oluşturulan diğer içerikler"** ve **"Teşhis"** işaretlenmelidir.

**Gün 4–5 Sürüm Notları (`What's new` — `fastlane/.../changelogs/5.txt` ile hizalı):**
- **4×2 Hızlı Başlatıcı Ana Ekran Widget'ı:** Canlı cihaz sıcaklığı ve en son oynanan oyunlara tek dokunuşla giriş (`goAsync()` arka plan yükleme iyileştirmesiyle).
- **Aktif Oyun Bildirim Kokpiti:** Ekran üstü overlay kullanmadan bildirim çubuğundan anlık `Serin / Dengeli / Maks FPS` geçişi ve otomatik DND geri yüklemesi.
- **GitHub'sız 5-Saniye Uygulama İçi Geri Bildirim:** Oyun isteği, ayar önerisi veya hata bildirimini doğrudan uygulama içinden gönderme.

### Aşama C — Gün 10 Güncellemesi (`v0.3.1` / `versionCode 6` — Planlanan Kalite & Geri Bildirim Yaması)
**Gün 10 Sürüm Notları Taslağı (TR & EN):**
- **EN:**
  - *Closed-test feedback fixes: updated Android 48dp touch targets across Quick-Launch Deck & Profile controls, fixed widget sync ordering after mode/launch updates, and moved widget rendering off the UI thread.*
  - *Full 5-language recipe parity: all 150 game setting recipes and thermal adjustments now display cleanly in English, Turkish, Indonesian, Portuguese (Brazil), and Spanish.*
  - *Post-Session Thermal Summary (`EXP-05`) & Bayesian sample smoothing: see session temperature change (`°C`) after playing and rate stability in 1 tap.*
  - *Release bundle further slimmed under `3.0 MiB` (`app-release.aab`) with zero Android Lint warnings.*
- **TR:**
  - *Kapalı test geri bildirim düzeltmeleri: Hızlı Başlatıcı ve profil ekranlarında ≥48dp dokunma alanı uyumu, mod/oturum yazımı sonrası widget senkron sıralaması ve arka plan widget çizimi iyileştirildi.*
  - *5 dilli tam reçete eşliği: 150 oyun ayarı reçetesi ve termal uyarılar artık İngilizce, Türkçe, Endonezce, Brezilya Portekizcesi ve İspanyolca dillerinde tam sunulur.*
  - *Oturum Sonu Termal Özet (`EXP-05`) & Bayesçi güven skoru: oyun sonrası sıcaklık değişimini (`°C`) tek kartta görüp 1 dokunuşla oy verin.*

---

## 3. Google Play "Üretime Erişim Başvurusu" (Production Access) Anket Taslağı

14. gün tamamlandığında Hüseyin Bey (**K3**) tarafından Play Console → **Üretime erişim başvurusu** formuna yapıştırılacak dürüst, teknik gerçeklere dayalı taslak cevaplar:

### Soru Grubu 1 — Kapalı Test Hakkında (`About your closed test`)

1. **Test kullanıcılarını nasıl buldunuz / gruba aldınız?** *(How did you recruit testers for your closed test?)*
   > *EN Draft:* We recruited testers through a dedicated opt-in Google Group (`framesafe-testers@googlegroups.com`) shared across three channels of real mobile gamers: (1) direct peers and family members using diverse mid-range and entry Android devices, (2) Turkish tech and mobile gaming communities (Technopat Sosyal, DonanımHaber), and (3) Android developer closed-testing communities (`r/AndroidClosedTesting`). We targeted 15–20 real physical devices (above the 12-tester minimum) across Samsung Exynos/Snapdragon, Xiaomi/Redmi/POCO MediaTek/Snapdragon, and Pixel hardware running Android 10–16, without emulators or incentivized review requests.

2. **Test kullanıcılarının uygulamanızla etkileşimi nasıldı ve geri bildirimleri nasıl topladınız?** *(How engaged were your testers and how did you collect feedback?)*
   > *EN Draft:* Testers installed the app on physical devices, ran live hardware/SoC and battery thermal scans, checked in-game setting recipes across installed games (such as PUBG Mobile, Mobile Legends, Call of Duty Mobile, and Brawl Stars), tested the 4×2 quick-launch widget and notification comfort-mode switcher during real play sessions, and submitted stability votes (`Runs Smooth` / `Ran Hot`) plus written suggestions. Feedback was collected through two direct channels: (a) the in-app 5-second feedback drawer (`POST /v1/feedback` storing game requests, recipe adjustments, and bug notes without requiring GitHub or login) and (b) threaded messages and device screenshots inside our tester group/community posts.

### Soru Grubu 2 — Üretime Hazırlık Hakkında (`About your app's readiness for production`)

3. **Kapalı test sırasında geri bildirimlere dayanarak uygulamada hangi değişiklikleri yaptınız?** *(What changes did you make to your app based on closed-test feedback?)*
   > *EN Draft:* Based on device testing and usability audits during closed testing, we shipped concrete fixes across UI accessibility, responsiveness, localization, and reliability:
   > 1. **Accessibility & Touch Targets:** Enlarged compact interactive elements in `GamesScreen` (widget promo close button from `28dp` to `48dp`, header and cockpit action targets to `≥ 48dp`), `GameProfileScreen` (`44dp → 48dp`), and `widget_fpspal_quick_launch.xml` (`10sp/9sp → ≥ 11sp`, removed `NestedWeights`).
   > 2. **Widget Reliability & Zero-Jank Background Rendering:** Fixed a race condition where widget updates could read stale mode/session preferences before DataStore persistence finished, invalidated cached catalog games on OTA updates, and moved widget JSON parsing and app icon bitmap loading onto `Dispatchers.IO` via `goAsync()`.
   > 3. **5-Language Recipe Completeness:** Added full Indonesian (`id`), Portuguese Brazil (`pt-BR`), and Spanish (`es`) support inside `LocalizedText` / `LocalizedStringList` for all 150 game recipes and runtime thermal adjustments (previously recipes fell back to English/Turkish while the shell UI had 5 languages).
   > 4. **Post-Session Thermal Feedback Loop (`EXP-05`) & Honest Cold-Start Scoring:** Added a compact post-session thermal summary card showing duration and battery `°C` delta with 1-tap `Runs Smooth` / `Ran Hot` voting, and Bayesian prior blending in `CommunityConfidenceEvaluator` when exact-SoC sample counts are under 5.
   > 5. **Size & Lint Hygiene:** Eliminated all Android Lint warnings (`11 → 0`) and trimmed `app-release.aab` cleanly under `3.0 MiB` (`2.96 MiB`) while preserving offline-first operation.

4. **Uygulamanızın üretime hazır olduğunu nasıl doğruladınız?** *(How did you verify that your app is ready for production?)*
   > *EN Draft:* Every release candidate passes automated JVM unit test suites (testing catalog validation against AndroidManifest `<queries>`, hardware SoC classification, backward-compatible JSON serialization, widget/session synchronization, feedback/voting offline queues, and Worker API endpoints), strict zero-warning Android Debug & Release Lint, store metadata/string-parity checks across 5 UI languages and 11 store listings, and physical-device release APK verification on real hardware (`SM-G975F`) including screen-recorded flow inspection, Airplane Mode testing, and clean `logcat`.

---

## 4. Üretim Başvurusu Öncesi Son Kontrol Listesi (Gün 14 Kapısı)

- [ ] Google Play Console'da aktif opt-in tester sayısı kesintisiz **≥ 12** (hedef **15–20**) ve **14 tam gün** dolmuş.
- [ ] `v0.3.0 (5)` ve tercihen `v0.3.1 (6)` kapalı testte yayında ve testçiler güncellemiş.
- [ ] `worker.js` canlıda (`GET /health`, `POST /v1/feedback`, `POST /v1/votes` HTTP 200/201 doğrulandı).
- [ ] Play Console **Data Safety** formu `docs/DATA_SAFETY.md` ile birebir eşleşiyor.
- [ ] `node tools/check_store_metadata.mjs`, `check_strings_xml.mjs`, `check_site.mjs` ve `./gradlew testDebugUnitTest testReleaseUnitTest lintDebug lintRelease bundleRelease` tamamen yeşil.
