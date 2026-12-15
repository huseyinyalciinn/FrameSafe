# Geliştirme & Araştırma Defteri — MobileGameOptimizer (RESEARCH & DEV)

## İncelenecek Teknik & Ürün Başlıkları
1. **Cihaz & SoC Algılama (Android):** `Build.MANUFACTURER`, `Build.MODEL`, `Build.SOC_MODEL` (Android 12+), `ActivityManager.MemoryInfo` (RAM), `Display.Mode` (Hz), `PowerManager.getCurrentThermalStatus()` ile güvenilir donanım profilleme.
2. **SoC Performans Katmanları (Tier Sistemi):** Binlerce telefon modelini tek tek elle girmek yerine işlemci/GPU katmanına (`Tier S / A / B / C / D`) ve RAM + soğutma karakteristiğine göre akıllı ayar profili üretme + popüler modeller için `deviceOverrides` kalibrasyonu.
3. **Oyun İçi Ayar Reçetesi UX:** Kullanıcının seçtiği oyun için adım adım görsel ayar kartı ("Grafik: Akıcı · Kare Hızı: Aşırı · Gölge: Kapalı · Anti-Aliasing: 2x · Parlaklık %70") + tek dokunuşla "Oyun Öncesi Hazırlık" (DND aç, pil/sıcaklık kontrolü, oyunu başlat).
4. **Topluluk Sosyal Kanıtı (`v0.2.0`):** Aynı telefon + aynı oyunda kullanıcıların "Bende akıcı çalıştı / Isındı" geri bildirimiyle profillerin zamanla kendi kendini iyileştirmesi.

## 2026-12-07 — Doğrulanan API ve Şema Notları
- **Headless GPU Sorgusu:** `SurfaceView` olmadan `EGL14` ile `1x1` `EGL_PBUFFER_BIT` yüzeyi açıp `GLES20.glGetString(GLES20.GL_RENDERER)` okumak, Android 8–16 aralığında NDK/C++ derlemesi gerektirmeden Adreno/Mali/PowerVR/Xclipse modelini güvenle verir.
- **3 Katmanlı Çözümleme Sırası:** `deviceOverrides` (özel cihaz istisnaları) → `socCatalog` (Tier S/A/B/C/D) → Runtime kısıtları (RAM < 4.5 GB doku düşürme, Panel Hz FPS tavanı, Sıcaklık ≥ 39°C uyarısı).
- **Detaylı Çıktılar:** `docs/TECH_FEASIBILITY.md` ve `docs/PRD.md`.

## 2026-12-15 — v0.2.0 Topluluk Oylaması & Release AAB Mimari Kararı
- **Seçilen Backend (Cloudflare Workers + D1 + Edge Cache):** Supabase Free'deki 7 gün inaktivite uyku (auto-pause) riski ve Firebase Spark'taki 50B/gün okuma limiti + 4–5 MB SDK/FID yükü nedeniyle Cloudflare Workers + D1 (`framesafe_votes_db`) seçildi; canlı uç nokta `https://framesafe-api.huseyinyalciinn.workers.dev`.
- **Gizlilik Odaklı Tekilleştirme & Dürüst İstatistik:** Kişisel/kalıcı cihaz kimliği olmadan yerel `DataStore` tuzuyla üretilen `SHA-256(localSalt|profileId|socKey)` anahtarı ile `UPSERT` yapılır (`STABLE` ↔ `HEATED` değişiminde çift sayım olmaz); `n < 3` iken yüzde gösterilmez, `n ≥ 5` ve `≥ %40` ısınma bildiriminde topluluk termal uyarısı açılır.
- **Release İmzalama & R8 Doğrulama:** `docs/RELEASE_SIGNING.md` (PKCS12 RSA 4096-bit Upload Keystore, `keystore.properties` + CI Secrets, `mapping.txt` ve `bundletool` split APK doğrulaması).
