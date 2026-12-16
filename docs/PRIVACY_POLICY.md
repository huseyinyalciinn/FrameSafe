# FpsPal Privacy Policy / Gizlilik Politikası

**Effective date / Yürürlük tarihi:** 16 December 2026 / 16 Aralık 2026 (name update / isim güncellemesi)
**App / Uygulama:** FpsPal (formerly "FrameSafe" / eski adıyla "FrameSafe"; `com.huseyindev.framesafe`), version 0.2.0 and later
**Developer / Geliştirici:** Hüseyin Yalçın — huseyinyalciinn@gmail.com

[English](#english) · [Türkçe](#türkçe)

---

## English

FpsPal is an independent Android app that suggests in-game graphics and frame-rate settings for your phone. This policy explains what data the app uses, what leaves your device and why. In short: **no account, no ads, no advertising ID, no tracking, no selling of data.**

### 1. Data that stays on your device
The following is read or stored only on your phone and is never sent to us:
- Device hardware details: brand, model, device code name, chipset (SoC), GPU name, total and available RAM, screen resolution and refresh rate, Android version.
- Battery temperature, battery level, charging state and thermal status.
- Whether the supported games are installed. FpsPal checks only the specific games it supports; it does not read your full app list.
- Your preferences: language, checklist progress, Do Not Disturb session flag, last update check time and votes waiting to be sent while offline.
- A random value ("local salt") created on first use, used only to build the vote key described below.

These preferences may be included in Android's standard encrypted device backup to your own Google account if you have backups enabled.

### 2. Data that leaves your device

**a) Community votes (optional).** Only when you tap "Runs Smooth" or "Ran Hot", the app sends:
- the settings profile identifier (for example a game + performance class + comfort mode code),
- a normalized chipset name (for example `exynos_9820`) and its performance class,
- your vote (stable or heated) and the app version,
- a vote key: a one-way SHA-256 hash of the local salt combined with that profile and chipset. It is different for every profile, cannot be linked across profiles, and contains no name, email, phone number, Android ID or advertising ID. It exists only so the same install cannot vote twice for the same profile.

Purpose: show other players how a profile performed on the same chipset and improve future recipes. Votes are stored for as long as the profile exists in the catalog; total counts may be kept longer in aggregate form.

**b) Abuse protection.** To limit spam, our server converts your IP address into an hourly salted hash and counts write requests. The raw IP address is not stored. These counters are deleted automatically after about three hours.

**c) Settings database updates.** At most once a day the app downloads a small catalog file over HTTPS. No personal data is included in these requests. As with any internet request, the hosting providers receive your IP address to deliver the file.

### 3. Service providers
- **Cloudflare, Inc.** (Workers and D1) hosts the voting API and processes data on our behalf.
- **GitHub, Inc.** hosts the public settings catalog file.
These providers may keep standard technical logs under their own privacy policies. We do not share or sell data to any other third party, and we do not use data for advertising or profiling.

### 4. Permissions
- `INTERNET`, `ACCESS_NETWORK_STATE`: catalog updates and optional voting.
- `ACCESS_NOTIFICATION_POLICY`: only if you choose to use the Do Not Disturb switch; you grant it in Android settings and can revoke it any time.
- Targeted package visibility for the supported games only (no `QUERY_ALL_PACKAGES`). No location, camera, microphone, contacts, storage or overlay permissions.

FpsPal never reads, modifies or injects anything into game files, OBB data or game memory.

### 5. Security
All network traffic uses HTTPS; the app refuses non-HTTPS connections for voting and catalog updates. Server inputs are validated and size-limited.

### 6. Your choices and deletion
- Voting is optional. If you never vote, nothing except catalog update requests leaves your device.
- Clearing FpsPal's app data or uninstalling the app deletes the local salt and all local data. Your earlier votes can then no longer be linked to your device and remain only as anonymous counts.
- Because there are no accounts, we cannot identify which votes belong to you. You can still contact us with any privacy question at huseyinyalciinn@gmail.com.

### 7. Children
FpsPal is not directed to children under 13 and does not knowingly collect personal information from them.

### 8. Changes
If this policy changes, the new version will be published at this address with a new effective date, and significant changes will be mentioned in the app's release notes.

### 9. Contact
Hüseyin Yalçın — huseyinyalciinn@gmail.com — https://github.com/huseyinyalciinn/FrameSafe

---

## Türkçe

FpsPal, telefonuna uygun oyun içi grafik ve kare hızı ayarlarını öneren bağımsız bir Android uygulamasıdır. Bu politika, uygulamanın hangi verileri kullandığını, hangilerinin cihazından çıktığını ve nedenini açıklar. Kısaca: **hesap yok, reklam yok, reklam kimliği yok, takip yok, veri satışı yok.**

### 1. Cihazında kalan veriler
Aşağıdakiler yalnızca telefonunda okunur veya saklanır, bize asla gönderilmez:
- Donanım bilgileri: marka, model, cihaz kod adı, işlemci (SoC), GPU adı, toplam ve kullanılabilir RAM, ekran çözünürlüğü ve yenileme hızı, Android sürümü.
- Pil sıcaklığı, pil seviyesi, şarj durumu ve termal durum.
- Desteklenen oyunların yüklü olup olmadığı. FpsPal yalnızca desteklediği belirli oyunları kontrol eder; tüm uygulama listeni okumaz.
- Tercihlerin: dil, kontrol listesi ilerlemesi, Rahatsız Etme oturum bayrağı, son güncelleme kontrol zamanı ve çevrimdışıyken gönderilmeyi bekleyen oylar.
- İlk kullanımda oluşturulan ve yalnızca aşağıdaki oy anahtarını üretmek için kullanılan rastgele bir değer ("yerel tuz").

Yedekleme açıksa bu tercihler Android'in standart, şifreli cihaz yedeğine (kendi Google hesabına) dahil edilebilir.

### 2. Cihazından çıkan veriler

**a) Topluluk oyları (isteğe bağlı).** Yalnızca "Bende Stabil" veya "Isındı" butonuna bastığında uygulama şunları gönderir:
- ayar profili kimliği (ör. oyun + performans sınıfı + konfor modu kodu),
- normalize edilmiş işlemci adı (ör. `exynos_9820`) ve performans sınıfı,
- oyun (stabil veya ısındı) ve uygulama sürümü,
- oy anahtarı: yerel tuzun o profil ve işlemciyle birleştirilip tek yönlü SHA-256 ile hash'lenmiş hali. Her profil için farklıdır, profiller arasında ilişkilendirilemez; ad, e-posta, telefon numarası, Android kimliği veya reklam kimliği içermez. Tek amacı aynı kurulumun aynı profile iki kez oy vermesini önlemektir.

Amaç: diğer oyunculara bir profilin aynı işlemcide nasıl çalıştığını göstermek ve sonraki reçeteleri iyileştirmek. Oylar, profil katalogda kaldığı sürece saklanır; toplam sayılar daha uzun süre toplu (aggregate) halde tutulabilir.

**b) Kötüye kullanım koruması.** Spam'i sınırlamak için sunucumuz IP adresini saatlik, tuzlu bir hash'e dönüştürür ve yazma isteklerini sayar. Ham IP adresi saklanmaz. Bu sayaçlar yaklaşık üç saat sonra otomatik silinir.

**c) Ayar veritabanı güncellemeleri.** Uygulama günde en fazla bir kez HTTPS üzerinden küçük bir katalog dosyası indirir. Bu isteklerde kişisel veri bulunmaz. Her internet isteğinde olduğu gibi, dosyayı iletmek için barındırma sağlayıcıları IP adresini görür.

### 3. Hizmet sağlayıcılar
- **Cloudflare, Inc.** (Workers ve D1) oylama API'sini barındırır ve veriyi bizim adımıza işler.
- **GitHub, Inc.** herkese açık ayar katalog dosyasını barındırır.
Bu sağlayıcılar kendi gizlilik politikaları kapsamında standart teknik loglar tutabilir. Verileri başka hiçbir üçüncü tarafla paylaşmayız veya satmayız; reklam ya da profilleme için kullanmayız.

### 4. İzinler
- `INTERNET`, `ACCESS_NETWORK_STATE`: katalog güncellemeleri ve isteğe bağlı oylama.
- `ACCESS_NOTIFICATION_POLICY`: yalnızca Rahatsız Etme anahtarını kullanmayı seçersen; izni Android ayarlarından sen verirsin ve istediğin zaman geri alabilirsin.
- Yalnızca desteklenen oyunlar için hedefli paket görünürlüğü (`QUERY_ALL_PACKAGES` yok). Konum, kamera, mikrofon, kişiler, depolama veya ekran üstü izni yok.

FpsPal oyun dosyalarını, OBB verisini veya oyun belleğini asla okumaz, değiştirmez veya bunlara bir şey enjekte etmez.

### 5. Güvenlik
Tüm ağ trafiği HTTPS kullanır; uygulama oylama ve katalog güncellemelerinde HTTPS olmayan bağlantıları reddeder. Sunucu girdileri doğrulanır ve boyut sınırlıdır.

### 6. Seçimlerin ve silme
- Oylama isteğe bağlıdır. Hiç oy vermezsen katalog güncelleme istekleri dışında cihazından hiçbir şey çıkmaz.
- FpsPal'in uygulama verilerini temizlemek veya uygulamayı kaldırmak yerel tuzu ve tüm yerel verileri siler. Önceki oyların artık cihazına bağlanamaz ve yalnızca anonim sayılar olarak kalır.
- Hesap olmadığı için hangi oyların sana ait olduğunu tespit edemeyiz. Her türlü gizlilik sorusu için huseyinyalciinn@gmail.com adresinden bize ulaşabilirsin.

### 7. Çocuklar
FpsPal 13 yaş altındaki çocuklara yönelik değildir ve onlardan bilerek kişisel bilgi toplamaz.

### 8. Değişiklikler
Bu politika değişirse yeni sürüm bu adreste yeni yürürlük tarihiyle yayınlanır; önemli değişiklikler uygulamanın sürüm notlarında belirtilir.

### 9. İletişim
Hüseyin Yalçın — huseyinyalciinn@gmail.com — https://github.com/huseyinyalciinn/FrameSafe
