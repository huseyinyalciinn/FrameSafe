# Durum Defteri — MobileGameOptimizer (STATE)

> Son güncelleme: 2026-12-15 18:10 (Europe/Istanbul)

## Mevcut Aşama
- **Durum:** **P2 (`v0.2.0`) Canlı Topluluk Profil Oylaması (Cloudflare Workers + D1 + Edge Cache) & İmzalı Release AAB (R8 Full Mode, `2.76 MB`) Tamamlandı!** (Sırada: P2 Lansman & Play Store Mağaza Hazırlığı)
- **Çalışma Adı:** **FrameSafe** *(Alternatif: PlayFit)*
- **Paket Kimliği:** `com.huseyindev.framesafe`
- **GitHub Deposu:** `https://github.com/huseyinyalciinn/FrameSafe`
- **Sosyal & Büyüme Merkezi:** `C:\Users\husey\.gemini\antigravity\scratch\HuseyinDevHQ\projects\mobile-game-optimizer.md`
- **Teknoloji Yığını:** **Native Android — Kotlin 2.1 + Jetpack Compose (Material 3, `minSdk = 26`, `targetSdk = 36`, AGP `8.8.0`)**
- **Hedef Platform:** Sadece Android (MVP `v0.1.0`)

## Netleşen Çekirdek Kararlar & Kurulan Altyapı
1. **Android Proje İskeleti:** `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties` + üretilmiş `gradlew.bat` / `gradlew` / `gradle-wrapper.jar` (Gradle `8.11.1`), `app/build.gradle.kts` (`androidResources.localeFilters`, `bundle.language.enableSplit = false`, katı `lint` bloğu), `app/proguard-rules.pro`.
2. **İzin & Lokalizasyon Yapısı:** `AndroidManifest.xml` içinde `QUERY_ALL_PACKAGES` olmadan 10 oyun (+2 varyant) için `<queries>` tanımı; `res/xml/locales_config.xml` + `values/strings.xml` (EN, 104 anahtar) ve `values-tr/strings.xml` (TR, 104 anahtar, %100 eşlik ve `formatted="false"` uyumu doğrulandı).
3. **Veri Modelleri & Tarayıcı Modülü:** `ProfileCatalogModels.kt`, `CatalogJsonParser.kt`, `HardwareSnapshot.kt` (üretici büyük harf normalizasyonu dahil), `HardwareParsers.kt` (`CpuInfoParser`, `SocNormalizer`, `ThermalMapper`), `EglGpuProbe.kt` (dengeli `eglInitialize`/`eglTerminate` korumalı), `AndroidHardwareScanner.kt`, `InstalledGamesChecker.kt` ve 4 JVM birim test dosyası.
4. **Profil Veri Seti & Çözümleyici Motoru:** `app/src/main/assets/profiles_v1.json` (`v2026.12.15.1` — 62 popüler SoC [`Exynos 9820` & `990` dahil], 10 cihaz override kalibrasyonu, 10 MVP oyun × 5 Tier × 3 konfor modu = 150 benzersiz TR/EN profil), 3 katmanlı saf Kotlin `ProfileResolver` ve 2 JVM birim test dosyası.
5. **Offline-First + CDN Güncelleyici & Tercihler:** `CatalogVersionComparator.kt`, `CatalogUpdateClient.kt` (`CatalogRepository` — 24 saatlik throttle, HTTPS zorunluluğu, SHA-256 & şema doğrulama), `AndroidCatalogStorage.kt` (`FileCatalogLocalStore`, `HttpUrlConnectionCatalogClient`), `UserPreferencesRepository.kt` (DataStore: dil, son kontrol zamanı, `RecipeChecklistCodec`, DND oturum bayrağı) ve 3 yeni JVM birim test dosyası (`CatalogVersionComparatorTest`, `CatalogUpdaterTest`, `RecipeChecklistCodecTest`).
6. **Compose UI & Sistem Akışı:** OLED koyu tema (`Theme.kt`), `DndController.kt`, `SystemShortcuts.kt` (gerçek GitHub Issues geri bildirim bağlantısı), `MainViewModel.kt`, `FrameSafeRoot.kt` (`LocalContext` + `LocalConfiguration` anlık dil eşitlemesi), `GamesScreen.kt`, `GameProfileScreen.kt` (3 konfor modu seçici, ilerleme çubuklu ayar reçetesi checklist'i, canlı Ön Kontrol, isteğe bağlı DND + oyun dönüşü kapatma bandı, Oyunu Başlat / Play Store CTA), `DeviceHealthScreen.kt`, `SettingsScreen.kt` (anlık TR/EN/Sistem dil geçişi).
7. **Gerçek Android Cihaz Smoke Testi & GitHub CI (`2026-12-15`):**
   - **Test Cihazı:** Samsung Galaxy S10+ (`SM-G975F`, `beyond2`, Android 12 / API 31, `Exynos 9820`, `Mali-G76`, 8 GB RAM / 7,2 GB kullanılabilir, 60 Hz) — Wireless ADB ile canlı doğrulandı.
   - **Doğrulanan Akışlar:** Donanım/GPU (`EGL14` → `Mali-G76`)/termal (`29,0°C`, `Headroom 0.63 (10s)`) taraması, `<queries>` ile yüklü oyun algılama (`Mobile Legends: Bang Bang`), anlık TR↔EN dil geçişi (XML + JSON + sayı biçimi), Ön Kontrol şarj uyarısı, DND sistem ayarları yönlendirmesi (`ZenAccessSettingsActivity`), oyun başlatma (`com.mobile.legends`) ve temiz `logcat` (0 uygulama hatası/uyarısı).
   - **Düzeltilen Cihaz Bulguları:** `Exynos 9820`/`990` (`TIER_B`) eklendi, `samsung SM-G975F` → `Samsung SM-G975F` ve `7 GB RAM` → `7.2 GB RAM` düzeltildi, `EglGpuProbe` `eglTerminate` koruması, `LocalConfiguration` eşitlemesi ve gerçek GitHub Issues linki işlendi.
   - **Doğrulanan Derleme & Lint:** `testDebugUnitTest assembleDebug lintDebug` → **45/45 birim testi geçti, 0 lint hatası/uyarısı (`No issues found.`)**.
   - **Git & CI:** `v0.1.0` temiz commit ile `https://github.com/huseyinyalciinn/FrameSafe` reposuna gönderildi ve GitHub Actions (`android-ci.yml`) aktif edildi.
8. **P2 (`v0.2.0`) Topluluk Oylaması & İmzalı Release AAB (`2026-12-15`):**
   - **Canlı Backend (Cloudflare Workers + D1):** `framesafe_votes_db` (`d6f8f2e6-4e87-4525-be20-bbf18ac6c40b`) ve `framesafe-api` Worker (`https://framesafe-api.huseyinyalciinn.workers.dev`) yayında (`GET /health`, `GET /v1/catalog/manifest.json`, `GET/POST /v1/votes`; D1 2-satırlık `vote_tallies` primary-key sorgusu + Workers Cache + saatlik IP-hash hız sınırı + observability log & trace açık; kaynak: `backend/framesafe-worker/`).
   - **Android `v0.2.0` Topluluk Oylaması (`0 KB` Ek SDK):** `CommunityVoteModels.kt`, `CommunityVoteRepository.kt` (`HttpURLConnection` + `DataStore` çevrimdışı kuyruk + iyimser güncelleme), `GameProfileScreen.kt` içinde `CommunityFeedbackCard` (`Bende Stabil / Isındı`, `n < 3` iken sahte yüzde göstermeme, `≥ %40` ısınmada topluluk uyarısı) ve 3 yeni JVM test dosyası eklendi (**55/55 birim testi** geçti).
   - **İmzalı Release AAB & R8 Full Mode:** `versionCode = 2`, `versionName = "0.2.0"`, Git-dışı PKCS12 RSA 4096-bit `upload-keystore.jks` + `keystore.properties` (ve CI env-var desteği), sertleştirilmiş `proguard-rules.pro`, `docs/RELEASE_SIGNING.md` ve güncellenmiş `.github/workflows/android-ci.yml`.
   - **Doğrulanan Release Çıktıları:** `app-release.aab` (**`2.76 MB`**, `jarsigner -verify` → `jar verified.`), `app-release.apk` (**`1.16 MB`**, `apksigner` & `aapt2` doğrulandı), `mapping.txt` (`22.39 MB`), `bundletool build-apks` (`3.29 MB`), `lintRelease` (**0 hata, 0 uyarı**).
