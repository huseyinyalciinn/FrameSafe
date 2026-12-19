# FpsPal — Google Play Koruma (`protect-with-play`), Play Integrity API & Faturalandırma Güvenliği Rehberi

> **Uygulama:** `FpsPal: Game Settings Guide` (`com.huseyindev.framesafe` · App ID `4973562237731217320`)  
> **Tarih:** 2026-12-19 · **Kaynak:** `HuseyinDevHQ` Platform Araştırması & Canlı Play Console Denetimi

## 1. Canlı Play Console Koruma Durumu (`Yüksek koruma`)
- **Otomatik koruma (`1/1` Etkin):** Play üzerinden dağıtılan AAB'ler resmi olmayan/modlu APK yeniden dağıtımına karşı korunur. *(Kural: İleride GitHub'da ayrı FOSS APK yayınlanırsa paket kimliğinde `.foss` soneki kullanılmalıdır.)*
- **Play Integrity API (`Default Gemini Project` · `617159147253` · `10.000 istek/gün` ücretsiz):** `Uygulama lisanslama`, `Uygulama bütünlüğü` ve `Cihaz bütünlüğü` aktif.
- **Mağaza girişi cihaz kontrolleri (`6/7` — BİLİNÇLİ KAPALI):** Bootloader kilidi açık, Shizuku veya Custom ROM kullanan POCO/Xiaomi/Samsung oyuncu kitlesi (`Canavar Modu Pro` hedef kitlesi) mağazada gizlenmesin ve kapalı test cihazları elenmesin diye **kapalı tutulur**.
- **Google Play Faturalandırma koruması (`0/4`):** Play Console Satıcı/Ödeme Profili (`K1`) bağlandığında 4/4 (`Sahtekarlık izleme`, `Hediye kartı koruması`, `Konum adres sahteciliği`, `Teklif kullanım sınırları`) açılacaktır.

## 2. Mühendislik Uygulama Planı (`v0.5.x` / `FpsPal Pro` & `framesafe-api`)
1. **`StandardIntegrityManager` (Warm-up):** Uygulama açılışında değil, yalnızca ilk `POST /v1/votes`, `POST /v1/feedback` veya `FpsPal Pro` satın alma doğrulamasından önce arka planda token hazırlanır (sıfır başlangıç gecikmesi, `< 3,5 MiB` AAB bütçesi korunur).
2. **Sunucu Tarafı Doğrulama (`backend/framesafe-worker/worker.js`):** İstemci kararına tek başına güvenilmez; Cloudflare Worker token'ı Google Play Integrity REST API ile çözüp `PLAY_RECOGNIZED` doğrulamasını yapar. İnternet yoksa mevcut çevrimdışı kuyruk (*graceful fallback*) çalışmaya devam eder.
3. **Billing Güvenliği (`FpsPal Pro` / `Beast Mode Pro`):** `BillingFlowParams.Builder.setObfuscatedAccountId(...)` + `Voided Purchases API` ile iade suistimali engellenir.
