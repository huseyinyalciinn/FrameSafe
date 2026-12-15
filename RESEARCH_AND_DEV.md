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
