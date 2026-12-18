# EAÜ 8 Boyutlu Araştırma & Mimari Karar — `v0.4.0` Maç Sonu Termal Seans Karnesi & `FpsPal Pro` Temeli

> **Tarih:** 2026-12-19 · **Sürüm:** `v0.4.0` (`versionCode 6`) · **Sorumlu Birimler:** `exec-ceo-office`, `hardware-thermal-science`, `gamer-cockpit-ux`, `platform-engineering`, `edge-cloud-finops`, `anti-cheat-legal`
> **Maliyet:** `$0` sunucu / `$0` ek SDK (%100 cihaz içi ölçüm, geçmiş ve paylaşım kartı)

---

## 1. EAÜ 8 Boyutlu Analiz (S1–S8)

### S1 — Oyuncuda Hangi Gerçek Sorunu Çözer?
- Oyuncu FpsPal üzerinden oyuna giriyor ve `Serin / Dengeli / Maks FPS` modunu kullanıyor, ancak maç bittiğinde **"Bu ayar gerçekten telefonumu serin tuttu mu, kaç derece ısındı?"** sorusuna somut bir kanıt göremiyor.
- Bildirim çekmecesinden `Bitir`e bastığında veya oyundan geri döndüğünde, seans sessizce kapanıyor; ne kişisel termal hafıza oluşuyor ne de oyuncuyu tek dokunuşla `"Bende Stabil / Isındı"` oyu vermeye veya arkadaş grubunda (WhatsApp/Discord/X) paylaşmaya teşvik eden tatmin edici bir "maç sonu anı" yaşanıyor.

### S2 — Küresel Rakipler & OEM Çözümleri Ne Yapıyor?
- **Samsung Game Booster / Gaming Hub:** Muhafazakâr termal eşik yönetimiyle hızlı soğuma sağlar ve Performance Monitor üzerinden durum noktaları gösterir; ancak maç sonrası saklanan, oyun bazlı ortalama sıcaklık farkı çıkaran veya paylaşılabilir OLED karne üreten bir akışı yoktur.
- **Xiaomi Game Turbo / HyperOS Game Space:** Agresif tepe FPS odaklıdır (+2°C–+3°C ek ısınma eğilimi) ve oyun içi kayan pencere (overlay) kullanır; ancak üçüncü parti uygulamalarda `SYSTEM_ALERT_WINDOW` overlay anti-cheat riski taşır ve maç sonu sade özet kartı sunmaz.
- **FpsPal Farkı:** %0 overlay, %0 anti-cheat riski, %0 sunucu maliyetiyle **oyun içi pil sıcaklığı değişimini** (`Başlangıç °C → Bitiş °C`, `Δ°C`, süre, mod, termal karar: `Serin kaldı / Ilık / Isındı`) hem anında maç karnesine hem 7/90 günlük cihaz içi geçmişe hem de 1080×1350 OLED paylaşılabilir görsele dönüştürür.

### S3 — 2026 Güncel En Doğru Native Android (`minSdk 26 / targetSdk 36`) Yöntemi
- **Yaşam Döngüsü Tabanlı Dönüş Algılama:** Arka plan servisi veya `UsageStatsManager` izni istemeden, `ON_STOP` zaman damgası (`backgroundedAtMs`) + `ON_RESUME` (`reconcileOnResume`) ile aktif oyun oturumu ≥3 dk sürmüş ve uygulama ≥45 sn arka planda kalmışsa kullanıcıya nazikçe *"Maç bitti mi?"* banner'ı gösterilir.
- **60 sn Minimum & 6 Saat Bayat Seans Koruması:** Yanlışlıkla aç-kapa yapılan `<60 sn` seanslar ve unutulup `>6 saat` açık kalan seanslar karne/geçmiş kirliliği yaratmaması için elenir (`SessionReportLogic`).
- **Güvenli Görsel Paylaşımı (`FileProvider` + `ClipData`):** `Canvas` ile `1080×1350` `ARGB_8888` OLED PNG `cacheDir/shared/` içine yazılır (`FileProvider`, `FLAG_GRANT_READ_URI_PERMISSION`, Android 10+ önizleme için zorunlu `ClipData.newRawUri`). `Uri.fromFile` asla kullanılmaz.
- **Bildirimden Kapatmada Karne Bildirimi:** Kullanıcı bildirimden `Bitir`e bastığında `GameSessionActionReceiver` seansı cihaz içi `SharedPrefsSessionHistoryStore`'a yazar ve 30 dk otomatik kapanan sessiz *"Maç karnen hazır"* bildirimi gösterir; dokunulunca doğrudan Games sekmesindeki karneyi açar.

### S4 — Açık Kaynak Referanslar & Sıfır-SDK Prensibi
- AndroidX `core-ktx 1.15.0` içindeki yerleşik `FileProvider` ve standart `android.graphics.Canvas` / `Bitmap` kullanılır.
- Sıfır ek kütüphane (`0 KB` ek bağımlılık) sayesinde Release AAB boyutu `<3,5 MiB` bütçesinin altında kalır.

### S5 — Otomasyon & Test Edilebilirlik
- Tüm iş kuralları (`SessionReportLogic`, `SessionHistoryLogic`, `ProPolicy`) Android bağımlılığı olmayan saf Kotlin sınıfları olarak tasarlanır ve deterministik JVM birim testleriyle (`SessionReportLogicTest`, `SessionHistoryLogicTest`, `ProEntitlementTest`, `MainViewModelTest`) doğrulanır.
- 5 dil (`en`, `tr`, `id`, `pt-BR`, `es`) string eşliği `node tools/check_strings_xml.mjs`, 11 dil mağaza notları `node tools/check_store_metadata.mjs` ile otomatik denetlenir.

### S6 — Ölçülebilir Büyüme, Tutundurma ve Gelir Hedefleri (Rakamla)
- **Karne → Topluluk Oyu Dönüşümü:** Maç karnesini gören oturumlarda 1-dokunuş `"Bende Stabil / Isındı"` oy oranı **≥ %35** (topluluk veritabanını hızla büyütür ve **TCSF** metriğini yerel olarak görünür kılar).
- **Organik Viral Paylaşım:** Karne görüntülemelerinin **≥ %3**'ünde `"Kartı Paylaş"` kullanımı → WhatsApp/Discord/X üzerinden `$0` organik kurulum akışı (`play.google.com/store/apps/details?id=com.huseyindev.framesafe` altbilgisiyle).
- **Win-Win `FpsPal Pro` Temeli (`MUHASEBE.md` uyumu):** `EntitlementProvider` + `ProPolicy` (Ücretsiz: son 7 gün geçmiş · Pro: 90 gün geçmiş + ısınma grafiği) kod seviyesinde hazır hale getirilir; **Billing SDK ve fiyatlandırma `docs/PRO_DECISION_GATE.md` + `K6` mali müşavir onayı sonrasına** bırakılır. Hedef: **Şubat 2027 B0 (≥ 300 TL net gelir)** ve **Mayıs 2027 birim başabaş (≥ 1.350 TL/ay)**.

### S7 — Kırmızı Çizgiler & Gizlilik / Play Store Uyumu
- **%100 Cihaz İçi:** Seans geçmişi (`fpspal_session_history`, son 200 seans) yalnızca cihazda saklanır; sunucuya tek bayt gönderilmez.
- **Kullanıcı Başlatımlı Paylaşım:** Paylaşım kartı yalnızca kullanıcı `"Kartı Paylaş"` butonuna bastığında sistem paylaşım menüsüyle paylaşılır (Google Play Data Safety kullanıcı-başlatımlı paylaşım istisnası); **Play Console Veri Güvenliği formunda yeni bir veri türü gerektirmez**.
- **Sıfır Ban & Sıfır Sahte Vaat:** Kartta ölçümün pil sıcaklığı sensöründen yapıldığı ve verilerin cihazda kaldığı açıkça yazar.

### S8 — Seçenekler & Kazanan Karar
1. **Seçenek 1 (Reddedildi):** `UsageStatsManager` ile oyundan çıkışı otomatik algılama → Hassas sistem izni gerektirir, kullanıcı sürtünmesi ve Play inceleme riski yüksek.
2. **Seçenek 2 (Reddedildi):** Bulut tabanlı maç geçmişi → Üyelik duvarı ve D1 yazma maliyeti doğurur.
3. **Seçenek 3 (KAZANAN):** Sıfır ek izinli yaşam döngüsü (`ON_STOP`/`ON_RESUME`) dönüş önerisi + bildirim `Bitir` aksiyonu + `SharedPrefsSessionHistoryStore` (son 200 seans) + `Canvas` OLED paylaşım kartı (`FileProvider`) + `FreeTierEntitlementProvider` Pro kancası.
