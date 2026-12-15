# İş Listesi — MobileGameOptimizer (BACKLOG)

## P0 — Keşif & Teknik Fizibilite
- [x] **Ürün Keşif Görüşmesi & Hedef Oyunlar** *(2026-12-07)* — 6 soruyla kapsam netleştirildi, `docs/PRD.md` oluşturuldu.
- [x] **Android Teknik Fizibilite & Teknoloji Seçimi** *(2026-12-07)* — Kotlin + Jetpack Compose (`minSdk 26 / targetSdk 36`) seçildi, `docs/TECH_FEASIBILITY.md` oluşturuldu.

## P1 — İlk Çalışan MVP (`v0.1.0`)
- [x] **Android Proje İskeleti & Veri Modelleri** *(2026-12-13)* — Gradle/Compose projesi (`AGP 8.8.0`, `Kotlin 2.1.0`, `Compose BOM 2025.02.00`), `kotlinx.serialization`, TR/EN `strings.xml`, `locales_config.xml` ve `<queries>` manifest kurulumu tamamlandı.
- [x] **Cihaz Donanım & Termal Tarayıcı Modülü** *(2026-12-13)* — Marka, Model, `Build.SOC_MODEL` (+ `/proc/cpuinfo` & `GL_RENDERER` yedeği), `EGL14` GPU okuma, RAM, Ekran Hz, Pil sıcaklığı, `PowerManager` Termal Durum okuyucu ve 4 JVM birim test dosyası oluşturuldu.
- [x] **SoC Tier Eşleştirici & İlk 10 Oyun JSON Veri Seti** *(2026-12-13)* — 60 popüler SoC tanımı (`TIER_S`–`TIER_D`), 10 gerçek cihaz override kalibrasyonu, 10 MVP oyun × 5 Tier × 3 konfor modu (150 benzersiz TR/EN profil) içeren `app/src/main/assets/profiles_v1.json`, 3 katmanlı `ProfileResolver` motoru ve 2 JVM birim test dosyası oluşturuldu.
- [x] **UI Ekranları & Ön Kontrol / DND / Başlatıcı Akışı** *(2026-12-15)* — `GamesScreen`, `GameProfileScreen` (3 konfor modu, adım adım ayar reçetesi checklist'i, canlı Ön Kontrol, isteğe bağlı DND + dönüş bandı, Oyunu Başlat / Play Store CTA), `DeviceHealthScreen`, `SettingsScreen` (anlık TR/EN dil geçişi) + offline-first & 24s CDN sessiz katalog güncelleme istemcisi (`CatalogRepository`) ve 3 JVM birim test dosyası tamamlandı.
- [x] **Ortam Denetimi, Statik Derleme Düzeltmeleri & GitHub Actions CI** *(2026-12-15)* — JDK 17/SDK/Gradle eksikliği doğrulandı; kritik `app/build.gradle.kts` (`test-manifest` → `test.manifest`) hatası, adaptive launcher ikonu, `SystemBarStyle.dark`, `DefaultLocale`/XML lint uyarıları giderildi; `.github/workflows/android-ci.yml`, `.gitignore` ve `docs/WINDOWS_BUILD_SETUP.md` eklendi.
- [x] **Yerel Toolchain Kurulumu & İlk Tam Derleme/Test/Lint Doğrulaması** *(2026-12-15)* — Temurin JDK 17 (`17.0.21`), Android CLI SDK (`platform-tools`, `platforms;android-36`, `build-tools;35.0.0`) ve Gradle `8.11.1` (`gradlew.bat`) kuruldu; `clean testDebugUnitTest assembleDebug lintDebug` **45/45 birim testi, 0 derleme uyarısı, 0 lint hatası/uyarısı** ile geçti ve `app-debug.apk` (16.51 MB) `aapt2` ile doğrulandı.
- [x] **Gerçek Android Cihaz Smoke Testi & İlk Git Commit/Push** *(2026-12-15)* — Samsung Galaxy S10+ (`SM-G975F`, Android 12, `Exynos 9820`, `Mali-G76`) üzerinde Wireless ADB ile tüm akışlar (donanım/GPU/termal tarama, `<queries>` ile `Mobile Legends: Bang Bang` tespiti, anlık TR↔EN geçişi, Ön Kontrol, DND sistem ayarı yönlendirmesi, oyun başlatma ve temiz logcat) doğrulandı; cihaz bulguları (`Exynos 9820`/`990` `TIER_B`, üretici büyük harf, ondalıklı RAM, `EglGpuProbe` & `LocalConfiguration` korumaları, gerçek GitHub Issues linki) düzeltilip `v0.1.0` commit + `huseyinyalciinn/FrameSafe` GitHub push & CI kurulumu tamamlandı.

## P2 — Topluluk Geri Bildirimi & Lansman (`v0.2.0`)
- [ ] Cihaz+oyun profil oylama ("Bende stabil / Isındı") için ücretsiz Supabase/Firebase entegrasyonu ve imzalı Release AAB testi.
- [ ] `HuseyinDevHQ\projects\mobile-game-optimizer.md` kartını güncelleyip oyuncu topluluklarına lansman hazırlığı.
