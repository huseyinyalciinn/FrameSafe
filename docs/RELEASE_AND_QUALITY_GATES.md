# FpsPal — Sürüm Treni (`Release Train`), 4'lü Kalite Kapısı (DoD) ve Mağaza/Anti-Cheat Kalkanı

> **Sahibi:** `qa-release-ops` + `anti-cheat-legal` + `edge-cloud-finops`  
> **Kural:** Hiçbir özellik aşağıdaki 4 kalite kapısından (`Quality Gates`) ve gerçek cihaz saha doğrulamasından geçmeden "Tamamlandı" sayılamaz.

---

## 1. Her Sprint İçin Zorunlu "Definition of Done" (DoD — 4 Kapı)

### Kapı 1 — Mühendislik, Çevrimdışı Sağlamlık & Boyut Bütçesi (`platform-engineering` + `edge-cloud-finops`)
- [ ] **%100 Yeşil Test & Sıfır Lint:** `./gradlew testDebugUnitTest testReleaseUnitTest lintDebug lintRelease` **0 hata ve 0 uyarı** ile geçer.
- [ ] **Uçak Modu (Offline-First) Garantisi:** Oyun başlatma, reçete görüntüleme, DND kontrolü, Ana Ekran Widget'ı ve Canlı Bildirim Kokpiti internet kapalıyken %100 çalışır; topluluk oyları ve uygulama içi geri bildirimler çevrimdışı kuyrukta (`DataStore`) saklanıp bağlantı gelince gönderilir.
- [ ] **Ultra-Hafif Boyut & Pil Bütçesi:** Sıfır şişkin 3. parti SDK; imzalı R8 Full Mode `app-release.aab` boyutu **`< 3,5 MiB`** (hedef **`< 3,0 MiB`**) kalır; aktif oyun oturumu yokken arka planda çalışan servis/wakelock **`0`**'dır.

### Kapı 2 — %100 Sıfır-Ban & Anti-Cheat Güvenliği (`anti-cheat-legal`)
- [ ] **Sıfır Oyun Müdahalesi:** Hiçbir oyunun `Android/data`, `obb`, bellek veya yapılandırma dosyasına dokunulmaz.
- [ ] **Sıfır Ekran Üstü Kayan Pencere (`No SYSTEM_ALERT_WINDOW`):** Anti-cheat sistemlerinin (Tencent ACE, Ricochet, Riot Vanguard Mobile) hile katmanı sanabileceği ekran üstü çizim izni **asla istenmez**; oyun içi mod geçişi %100 resmi Android `NotificationManager` bildirim aksiyonlarıyla yapılır.
- [ ] **Sıfır `QUERY_ALL_PACKAGES`:** Yalnızca `AndroidManifest.xml` `<queries>` içindeki hedefli oyun paketleri sorgulanır (`BundledCatalogValidationTest` ile katalog↔manifest birebir eşitliği zorunludur).

### Kapı 3 — Oyuncu Kokpiti UX, 5/11 Dil Eşliği & 1-Saniye Netliği (`gamer-cockpit-ux` + `localization-aso`)
- [ ] **1-Saniye Oyuna Giriş:** Widget'tan veya Hızlı Başlatma Güvertesinden zaten yüklü bir oyunu başlatmak tek dokunuşla ve sıfır reklam/bekleme ekranıyla gerçekleşir.
- [ ] **Tam Dil Eşliği:** `node tools/check_strings_xml.mjs` (5 uygulama içi dil: `en`, `tr`, `in`, `pt-rBR`, `es` birebir anahtar ve `%` yer tutucu uyumu) + `node tools/check_store_metadata.mjs` (11 mağaza dili yasaklı kelime & karakter sınırı) + `node tools/check_site.mjs` sıfır hatayla geçer.
- [ ] **Küçük Ekran & OLED Kontrastı:** `320dp–360dp` dar ekranlarda ve koyu/açık sistem temalı telefonlarda bildirim, widget ve alt çekmecelerde metin taşması veya görünmez ikon yoktur.

### Kapı 4 — Google Play Politika, Data Safety Senkronu & Gerçek Cihaz `.mp4` Video QA (`anti-cheat-legal` + `qa-release-ops`)
- [ ] **Aynı-PR Data Safety & Gizlilik Kuralı:** Cloudflare Worker'a yeni bir alan gönderildiğinde `docs/DATA_SAFETY.md`, `docs/PRIVACY_POLICY.md` ve `site/privacy/` aynı sprintte güncellenir; Play Console'a yeni AAB yüklenmeden önce Console Data Safety formu eşleştirilir.
- [ ] **Nazik İzin Kuralı (Android 13+ `POST_NOTIFICATIONS` & DND):** Bildirim veya DND izni uygulama ilk açılışında zorla istenmez; yalnızca oyuncu gerçekten oyun başlatırken / DND açarken bağlamsal olarak istenir ve reddedilse bile oyun başlatma **asla engellenmez**.
- [ ] **Gerçek Telefon (`SM-G975F`) Canlı `.mp4` Video Doğrulaması:** Yeni sürüm gerçek telefona kurulur, `adb shell screenrecord` ile kaydedilen `.mp4` video `read_file` üzerinden bizzat izlenerek animasyon, widget, bildirim çekmecesi mod geçişi ve `logcat` temizliği (`0` çökme) doğrulanır.

---

## 2. FpsPal Sürüm Treni (`Release Train`) Takvimi

| Tren / Sürüm | Odak & Kapsam | Çıkış Durumu |
| :--- | :--- | :--- |
| **Tren 1: `v0.1.0` (`versionCode 1`)** | Native Kotlin + Compose iskeleti, 62 SoC + `EGL14` GPU + Termal tarayıcı, 10 oyun × 150 TR/EN profil, Ön Kontrol & DND, Galaxy S10+ smoke testi | ✅ Tamamlandı *(15 Ara 2026)* |
| **Tren 2: `v0.2.0–0.2.2` (`versionCode 2..4`)** | `FpsPal` global markası, Cloudflare Workers + D1 topluluk oylaması (`0 KB` ek SDK), 11 mağaza dili + 5 uygulama içi UI dili, bölgesel oyun paketleri (`BGMI/Garena/VNG`), GitHub Pages, 18 Play görseli ve **Google Play Kapalı Test (`Alpha`) Yayını** | ✅ Yayında *(17 Ara 2026 — 12×14 kapalı test sürecinde)* |
| **Tren 3: `v0.3.0` (`versionCode 5`)** | **10x Günlük Oyun Giriş Kokpiti & Sıfır Sürtünmeli Topluluk:** Canlı rakip saha analizi (`.mp4` video teardown), **Ana Ekran `4×2` Hızlı Oyun Başlatıcı Widget'ı** + **"Hangi Oyunu Oynayacaksın?" Hızlı Güverte**, **Üst Bildirim Çekmecesi Canlı Oyun & Mod Geçiş Kokpiti**, **GitHub'sız 5-Saniye Uygulama İçi `🚩 Öneri / Hata / Eksik Oyun Gönder` (`POST /v1/feedback`)** ve **Win-Win Gelir Sistemi Mimarisi** | 🚧 Aktif Sprint *(18 Ara 2026)* |
| **Tren 4: `v0.4.0` (`versionCode 6+`)** | **Oturum Sonu Termal Özet & Win-Win FpsPal Pro Altyapısı:** Başlangıç vs. bitiş `°C` oturum raporu, kişisel oyun/sıcaklık geçmişi grafiği, çok dilli OTA katalog (`LocalizedText` Map şeması) ve 14 gün kapalı test sonrası **Google Play Açık Üretim Yayını** | 📋 Planlandı |
