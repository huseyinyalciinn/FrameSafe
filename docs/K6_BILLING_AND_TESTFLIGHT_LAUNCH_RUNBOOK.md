# FpsPal — `K6` Canlı Google Play Billing & Apple TestFlight 5 Dakikalık Aktivasyon Rehberi

> **Amaç:** `~4 Ocak 2027` günü `12/12 × 14 gün` kapalı test dolduğunda ve `K2` (`GVK 20/B` `0002` istisna IBAN'ı + mali müşavir kamu/akademik statü onayı) tamamlandığında, sıfır hata ile canlı gelire ve Apple TestFlight'a geçiş adımları.
> **Güvenlik:** Bu dosya hiçbir gizli anahtar, `.json` veya `.p8` içeriği barındırmaz.

---

## 1. Google Play Canlı Ödeme & `vc10` Üretim Aktivasyonu (5 Adım)

1. **Play Ödeme Hesabı IBAN Değişimi (`K1 → K2`):**
   - Google Play Console → *Ayarlar → Ödeme profili (`8865-2402-4347`)* içinde `TR••...0001` şahsi hesabını `0002` GVK 20/B istisna IBAN'ı ile değiştir ve `₺10.000` koruma eşiğini normale çek.
2. **Google Play Developer API Servis Hesabı (`GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`):**
   - Google Cloud Console'da *Google Play Android Developer API*'yi etkinleştir, servis hesabı JSON anahtarı oluştur ve Play Console → *Kullanıcılar ve izinler* ekranından bu servis hesabına **`FpsPal`** için *Mali verileri görüntüle / Siparişleri ve abonelikleri yönet* izni ver.
3. **Cloudflare Worker Üretim Kilidi (`STRICT_BILLING_ENFORCEMENT=true`):**
   ```powershell
   cd C:\Users\husey\.gemini\antigravity\scratch\MobileGameOptimizer\backend\framesafe-worker
   npx wrangler secret put GOOGLE_PLAY_SERVICE_ACCOUNT_JSON
   npx wrangler deploy --var STRICT_BILLING_ENFORCEMENT:true
   ```
   - *Not:* Kapalı test döneminde Gmail bağlayan tüm `user_accounts` kayıtları D1'de `founder_tester = 1` olduğu için açık yayında otomatik **`FOUNDER_TESTER_LIFETIME`** olarak ücretsiz Pro kalmaya devam eder.
4. **5 Taslak SKU'yu Tek Tıkla Etkinleştir (`Play Console → Para kazanın`):**
   - Abonelikler (**her birinde İlk 3 Gün Ücretsiz Deneme — `P3D` teklifi etkin**): `fpspal_pro_monthly` (`49,99 TL/ay`), `fpspal_pro_season_3m` (`119,99 TL/3 ay`), `fpspal_beast_pro_season_3m` (`149,99 TL/3 ay`)
   - Tek Seferlik Ürünler (denemesiz, yenilenmez): `fpspal_pro_lifetime` (`249,99 TL`), `fpspal_beast_pro_lifetime` (`349,99 TL`)
5. **Üretim AAB Yüklemesi:**
   - İmzalı `release_upload/FpsPal-0.6.0-vc10.aab` (`-PallowClosedTestPreview=false`, `ALLOW_CLOSED_TEST_PREVIEW = false`, `jar verified.`, `C1` PASSED) paketini *Üretim* kanalına yükle ve `docs/PRODUCTION_ACCESS_KIT.md` yanıtlarıyla başvuruyu gönder.

---

## 2. Apple Developer & iOS TestFlight (`v1.0.0`) Aktivasyonu

1. iPhone/iPad **Apple Developer** uygulamasından güncel Türkiye yerel yıllık ücretini teyit edip kaydı tamamla (`Team ID` not al).
2. App Store Connect → *Users and Access → Integrations → App Store Connect API* üzerinden bir **App Manager** `.p8` anahtarı oluştur (`Key ID` + `Issuer ID` + `.p8` dosyasının base64 çıktısı).
3. GitHub `huseyinyalciinn/FrameSafe` → *Settings → Secrets and variables → Actions* altına şu 4 sırrı ekle:
   - `ASC_KEY_ID`
   - `ASC_ISSUER_ID`
   - `ASC_KEY_P8_BASE64`
   - `APPLE_TEAM_ID`
4. `Actions → iOS CI → Run workflow` tetiklendiğinde `macos-15` runner'ı `FpsPal.xcarchive` derleyip `xcodebuild -exportArchive` (`destination = upload`) ile doğrudan TestFlight'a yükler.
