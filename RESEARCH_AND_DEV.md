# Geliştirme & Araştırma Defteri — MobileGameOptimizer (RESEARCH & DEV)

## İncelenecek Teknik & Ürün Başlıkları
1. **Cihaz & SoC Algılama (Android):** `Build.MANUFACTURER`, `Build.MODEL`, `Build.SOC_MODEL` (Android 12+), `ActivityManager.MemoryInfo` (RAM), `Display.Mode` (Hz), `PowerManager.getCurrentThermalStatus()` ile güvenilir donanım profilleme.
2. **SoC Performans Katmanları (Tier Sistemi):** Binlerce telefon modelini tek tek elle girmek yerine işlemci/GPU katmanına (`Tier S / A / B / C / Entry`) ve RAM + soğutma karakteristiğine göre akıllı ayar profili üretme + popüler 100+ model için özel kalibrasyon.
3. **Oyun İçi Ayar Reçetesi UX:** Kullanıcının seçtiği oyun için adım adım görsel ayar kartı ("Grafik: Akıcı · Kare Hızı: Aşırı · Gölge: Kapalı · Anti-Aliasing: 2x · Parlaklık %70") + tek dokunuşla "Oyun Öncesi Hazırlık" (DND aç, pil/sıcaklık kontrolü, oyunu başlat).
4. **Topluluk Sosyal Kanıtı:** Aynı telefon + aynı oyunda kullanıcıların "Bende akıcı çalıştı / Isındı" geri bildirimiyle profillerin zamanla kendi kendini iyileştirmesi.
