# FpsPal Privacy Policy / Gizlilik Politikası

**Effective date / Yürürlük tarihi:** 20 December 2026 / 20 Aralık 2026 (`Android v0.5.1` & `iOS v1.0.0` KVKK & 6502 update)
**App / Uygulama:** FpsPal (formerly "FrameSafe" / eski adıyla "FrameSafe"; `com.huseyindev.framesafe`), version 0.2.0 and later
**Developer / Geliştirici:** Hüseyin Yalçın — huseyinyalciinn@gmail.com

[English](#english) · [Türkçe](#türkçe)

---

## English

FpsPal is an independent Android, iOS, and iPadOS app and quick-launch game cockpit that suggests hardware-matched in-game graphics and frame-rate settings for your device. This policy explains what data the app uses, what leaves your device and why. In short: **no mandatory account, no ads, no advertising ID, no tracking, no selling of data.**

### 1. Data that stays on your device
The following is read or stored only on your phone and is never sent to us automatically:
- Device hardware details: brand, model, device code name, chipset (SoC), GPU name, total and available RAM, screen resolution and refresh rate, and operating system version (Android or iOS/iPadOS).
- Battery temperature or system thermal state, battery level, and charging state (including readings shown in the optional home/lock screen widget, Android notification bar, or iOS Dynamic Island / Live Activity).
- Whether the supported games are installed and the order in which you launch them through FpsPal. FpsPal checks only the specific games it supports; it does not read your full app list.
- Your preferences: language, checklist progress, per-game comfort mode, Do Not Disturb session flag, last update check time, and votes or feedback waiting to be sent while offline.
- Post-match thermal report history (up to the last 200 sessions, stored solely on your device). Shareable match report images are generated on-device and only shared when you explicitly tap "Share card" via your device's system share sheet.
- A random value ("local salt") created on first use, used only to build the per-profile vote key described below.

These preferences may be included in your operating system's standard encrypted device backup (to your own Google or Apple iCloud account) if you have device backups enabled.

### 2. Data that leaves your device

**a) Community votes (optional).** Only when you tap "Runs Smooth" or "Ran Hot", the app sends:
- the settings profile identifier (game + performance class + comfort mode code),
- a normalized chipset name (for example `exynos_9820`) and its performance class,
- your vote (stable or heated) and the app version,
- a vote key: a one-way SHA-256 hash of the local salt combined with that profile and chipset. It is different for every profile, cannot be linked across profiles, and contains no name, email, phone number, Android ID or advertising ID.

**b) In-app suggestions & bug reports (optional).** Only when you write a message in the in-app feedback sheet and tap "Send", the app sends:
- the selected category (game request, setting tip, bug report or idea) and the message you wrote,
- optional technical context so you do not have to type it manually: the related game ID (if opened from a game page), general device model name (for example `Samsung SM-G975F`), normalized chipset name, performance tier, app version and UI language code.
No account, name or email address is requested. Please avoid typing personal contact details inside the message box unless you specifically want us to see them.

**c) Abuse protection.** To limit spam on votes and feedback, our server converts your IP address into an hourly salted hash and counts write requests. The raw IP address is not stored. These counters are deleted automatically after about three hours.

**d) Settings database updates.** At most once a day the app downloads a small catalog file over HTTPS. No personal data is included in these requests. As with any internet request, the hosting providers receive your IP address to deliver the file.

**e) Optional Google / Apple Account cloud sync & Store purchases (`Android v0.5.0+` & `iOS v1.0.0+`).** If you choose to connect your Google account (Android) or Sign in with Apple (iOS/iPadOS) inside FpsPal, we store a masked email reference, your chosen display name, membership tier, Elite theme and app icon choice, saved per-game comfort modes, and custom game dock shortcuts on Cloudflare D1 so your settings stay safe across devices. Optional Pro upgrades are processed exclusively by Google Play Billing (Android) or Apple StoreKit 2 (iOS/iPadOS); purchase verification tokens/JWS are transmitted over HTTPS solely for server-side receipt verification (raw tokens are never stored—only a one-way SHA-256 hash is kept). FpsPal never sees your payment card details. You can permanently delete your cloud account record (including Sign in with Apple token revocation via Apple `/auth/revoke`) at any time inside **Settings → Delete Account & Cloud Data** or by emailing huseyinyalciinn@gmail.com.

### 3. Service providers
- **Cloudflare, Inc.** (Workers and D1) hosts the voting, feedback, and optional Google / Apple account sync API and processes data on our behalf.
- **Google LLC (Google Play Billing)** processes optional Pro / Beast Mode purchases securely on Android; FpsPal never sees your payment card details.
- **Apple Inc. (App Store / StoreKit 2 & Sign in with Apple)** processes optional Elite Pro purchases and Apple ID authentication on iOS and iPadOS; FpsPal never sees your payment card details.
- **GitHub, Inc.** hosts the public settings catalog file and static website.
These providers may keep standard technical logs under their own privacy policies. We do not share or sell data to any other third party, and we do not use data for advertising or profiling.

### 4. Permissions & Platform Capabilities
- `INTERNET`, `ACCESS_NETWORK_STATE` (and iOS HTTPS networking): catalog updates, optional community voting, optional in-app feedback, and optional Google / Apple account sync.
- `com.android.vending.BILLING` (Android) & Apple StoreKit 2 (iOS/iPadOS): optional Pro / Beast Mode upgrades via Google Play Store or Apple App Store.
- `POST_NOTIFICATIONS` (Android 13+) & iOS `ActivityKit` Live Activities / Dynamic Island: optional active-session cockpit while playing a game launched via FpsPal so you can switch between comfort modes quickly.
- `ACCESS_NOTIFICATION_POLICY` (Android): only if you choose to use the Do Not Disturb switch; on iOS, Gaming Focus pairing uses Apple Shortcuts with no special permission.
- Targeted package / URL-scheme visibility for the supported games only (no `QUERY_ALL_PACKAGES`). No location, camera, microphone, contacts, storage or screen-overlay (`SYSTEM_ALERT_WINDOW`) permissions.

FpsPal never reads, modifies or injects anything into game files, OBB data or game memory.

### 5. Security
All network traffic uses HTTPS; the app refuses non-HTTPS connections for voting, feedback and catalog updates. Server inputs are validated and size-limited.

### 6. Your choices and deletion
- Voting and sending feedback are completely optional. If you never vote or send feedback, nothing except catalog update requests leaves your device.
- Clearing FpsPal's app data or uninstalling the app deletes the local salt and all local data.
- If you voted on any settings profiles, you can withdraw and delete your anonymous community votes from our server and your device at any time inside **Settings → Withdraw My Community Votes** (`DELETE /v1/votes`).
- If you connected an optional Google account or Apple ID, you can permanently delete your cloud account record (including Sign in with Apple token revocation) at any time inside **Settings → Delete Account & Cloud Data** (`DELETE /v1/account`) or by emailing huseyinyalciinn@gmail.com. Anonymous votes and feedback entries are not linked to your account.

### 7. Children
FpsPal is not directed to children under 13 and does not knowingly collect personal information from them.

### 8. Changes
If this policy changes, the new version will be published at this address with a new effective date, and significant changes will be mentioned in the app's release notes.

### 9. Contact & Data Controller
Hüseyin Yalçın (Data Controller / Veri Sorumlusu) — huseyinyalciinn@gmail.com — https://github.com/huseyinyalciinn/FrameSafe

For users in Türkiye, statutory disclosure and data subject rights under Turkish Personal Data Protection Law No. 6698 (KVKK Art. 10 and Art. 11) are detailed in Section 10 of the Turkish text below and apply equally in English upon request to huseyinyalciinn@gmail.com.

---

## Türkçe

FpsPal, telefonunun veya tabletinin donanımına uygun oyun içi grafik ve kare hızı ayarlarını öneren ve oyunlara tek dokunuşla girmene yardımcı olan bağımsız bir Android, iOS ve iPadOS uygulaması ve hızlı oyun başlatma kokpitidir. Bu politika, uygulamanın hangi verileri kullandığını, hangilerinin cihazından çıktığını ve nedenini açıklar. Kısaca: **zorunlu hesap yok, reklam yok, reklam kimliği yok, takip yok, veri satışı yok.**

### 1. Cihazında kalan veriler
Aşağıdakiler yalnızca telefonunda okunur veya saklanır, kendiliğinden bize gönderilmez:
- Donanım bilgileri: marka, model, cihaz kod adı, işlemci (SoC), GPU adı, toplam ve kullanılabilir RAM, ekran çözünürlüğü ve yenileme hızı, işletim sistemi sürümü (Android veya iOS/iPadOS).
- Pil sıcaklığı veya sistem termal durumu, pil seviyesi ve şarj durumu (ana/kilit ekranı widget'ı, Android aktif oyun bildirim çubuğu veya iOS Dinamik Ada / Canlı Etkinlik alanında gösterilen veriler dahil).
- Desteklenen oyunların yüklü olup olmadığı ve FpsPal üzerinden son oynama sıran. FpsPal yalnızca desteklediği belirli oyunları kontrol eder; tüm uygulama listeni okumaz.
- Tercihlerin: dil, kontrol listesi ilerlemesi, oyun başına seçili konfor modu, Rahatsız Etme oturum bayrağı, son güncelleme kontrol zamanı ve çevrimdışıyken gönderilmeyi bekleyen oylar/geri bildirimler.
- Maç sonu termal karne geçmişi (son 200 seansa kadar, yalnızca cihazında saklanır). Paylaşılabilir maç karnesi görselleri cihazda üretilir ve yalnızca sen "Kartı Paylaş" butonuna bastığında cihazının sistem paylaşım menüsüyle paylaşılır.
- İlk kullanımda oluşturulan ve yalnızca aşağıdaki oy anahtarını üretmek için kullanılan rastgele bir değer ("yerel tuz").

Yedekleme açıksa bu tercihler işletim sisteminin standart, şifreli cihaz yedeğine (kendi Google veya Apple iCloud hesabına) dahil edilebilir.

### 2. Cihazından çıkan veriler

**a) Topluluk oyları (isteğe bağlı).** Yalnızca "Bende Stabil" veya "Isındı" butonuna bastığında uygulama şunları gönderir:
- ayar profili kimliği (oyun + performans sınıfı + konfor modu kodu),
- normalize edilmiş işlemci adı (ör. `exynos_9820`) ve performans sınıfı,
- oyun (stabil veya ısındı) ve uygulama sürümü,
- oy anahtarı: yerel tuzun o profil ve işlemciyle birleştirilip tek yönlü SHA-256 ile hash'lenmiş hali. Her profil için farklıdır, profiller arasında ilişkilendirilemez; ad, e-posta, telefon numarası, Android kimliği veya reklam kimliği içermez.

**b) Uygulama içi öneri, oyun isteği ve hata bildirimleri (isteğe bağlı).** Yalnızca uygulama içi geri bildirim penceresine mesaj yazıp "Gönder" butonuna bastığında uygulama şunları gönderir:
- seçtiğin kategori (oyun isteği, ayar önerisi, hata bildirimi veya fikir) ve yazdığın mesaj,
- elle yazmak zorunda kalmaman için otomatik eklenen teknik bağlam: ilgili oyun kimliği (oyun sayfasından açıldıysa), genel cihaz model adı (ör. `Samsung SM-G975F`), normalize işlemci kodu, performans sınıfı, uygulama sürümü ve arayüz dil kodu.
Üyelik, ad veya e-posta adresi istenmez. Lütfen özellikle paylaşmak istemediğin sürece mesaj kutusuna kişisel iletişim bilgisi yazma.

**c) Kötüye kullanım koruması.** Oylama ve geri bildirimde spam'i sınırlamak için sunucumuz IP adresini saatlik, tuzlu bir hash'e dönüştürür ve yazma isteklerini sayar. Ham IP adresi saklanmaz. Bu sayaçlar yaklaşık üç saat sonra otomatik silinir.

**d) Ayar veritabanı güncellemeleri.** Uygulama günde en fazla bir kez HTTPS üzerinden küçük bir katalog dosyası indirir. Bu isteklerde kişisel veri bulunmaz. Her internet isteğinde olduğu gibi, dosyayı iletmek için barındırma sağlayıcıları IP adresini görür.

**e) İsteğe bağlı Google / Apple Hesabı bulut eşitlemesi & Mağaza satın alımları (`Android v0.5.0+` & `iOS v1.0.0+`).** FpsPal içinde Google hesabını (Android) veya Apple ile Giriş / Sign in with Apple hesabını (iOS/iPadOS) bağlamayı seçersen; maskelenmiş e-posta kaydın, görünen oyuncu adın, Elit/Canavar üyelik durumun, tema ve uygulama ikonu tercihlerin ile kayıtlı oyun modların/özel oyun kısayolların cihazlar arası yedekleme için Cloudflare D1 üzerinde saklanır. İsteğe bağlı Pro / Canavar Modu yükseltmeleri yalnızca Google Play Billing (Android) veya Apple StoreKit 2 (iOS/iPadOS) tarafından işlenir; eşitleme sırasında satın alma doğrulama jetonu (`purchaseToken` veya imzalı JWS) yalnızca sunucu tarafında makbuz doğrulaması yapmak üzere HTTPS üzerinden iletilir (ham jeton asla saklanmaz, yalnızca tek yönlü SHA-256 özeti tutulur). Ödeme kartı bilgilerin asla FpsPal'e iletilmez. İstediğin zaman **Ayarlar → Hesabımı ve Bulut Verilerimi Sil** butonundan (Apple `/auth/revoke` jeton iptali dahil) veya huseyinyalciinn@gmail.com adresinden bulut hesap kaydını kalıcı olarak silebilirsin.

### 3. Hizmet sağlayıcılar
- **Cloudflare, Inc.** (Workers ve D1) oylama, geri bildirim ve isteğe bağlı Google / Apple hesabı eşitleme API'sini barındırır ve veriyi bizim adımıza işler.
- **Google LLC (Google Play Faturalandırma)** Android üzerinde isteğe bağlı Pro / Canavar Modu satın alımlarını güvenli şekilde işler; FpsPal ödeme kartı bilgilerini asla görmez.
- **Apple Inc. (App Store / StoreKit 2 ve Apple ile Giriş)** iOS ve iPadOS üzerinde isteğe bağlı Elit Pro satın alımlarını ve Apple Kimliği doğrulamasını işler; FpsPal ödeme kartı bilgilerini asla görmez.
- **GitHub, Inc.** herkese açık ayar katalog dosyasını ve statik bilgilendirme sitesini barındırır.
Bu sağlayıcılar kendi gizlilik politikaları kapsamında standart teknik loglar tutabilir. Verileri başka hiçbir üçüncü tarafla paylaşmayız veya satmayız; reklam ya da profilleme için kullanmayız.

### 4. İzinler ve Platform Yetenekleri
- `INTERNET`, `ACCESS_NETWORK_STATE` (ve iOS HTTPS ağ erişimi): katalog güncellemeleri, isteğe bağlı oylama, isteğe bağlı uygulama içi geri bildirim ve isteğe bağlı Google / Apple hesabı eşitlemesi.
- `com.android.vending.BILLING` (Android) ve Apple StoreKit 2 (iOS/iPadOS): Google Play Store veya Apple App Store üzerinden isteğe bağlı Pro / Canavar Modu yükseltmeleri.
- `POST_NOTIFICATIONS` (Android 13+) ve iOS `ActivityKit` Canlı Etkinlik / Dinamik Ada: FpsPal üzerinden oyun açtığında aktif modu görmek ve hızlıca mod değiştirebilmek için isteğe bağlı kokpit alanı.
- `ACCESS_NOTIFICATION_POLICY` (Android): yalnızca Rahatsız Etme anahtarını kullanmayı seçersen; iOS üzerinde Oyun Odak Modu eşleştirmesi ek izin istemeden Apple Kestirmeler üzerinden çalışır.
- Yalnızca desteklenen oyunlar için hedefli paket / URL şeması görünürlüğü (`QUERY_ALL_PACKAGES` yok). Konum, kamera, mikrofon, kişiler, depolama veya ekran üstü çizim (`SYSTEM_ALERT_WINDOW`) izni yok.

FpsPal oyun dosyalarını, OBB verisini veya oyun belleğini asla okumaz, değiştirmez veya bunlara bir şey enjekte etmez.

### 5. Güvenlik
Tüm ağ trafiği HTTPS kullanır; uygulama oylama, geri bildirim ve katalog güncellemelerinde HTTPS olmayan bağlantıları reddeder. Sunucu girdileri doğrulanır ve boyut sınırlıdır.

### 6. Seçimlerin ve silme
- Oy vermek ve geri bildirim göndermek tamamen isteğe bağlıdır. Bunları kullanmazsan katalog güncelleme istekleri dışında cihazından hiçbir şey çıkmaz.
- FpsPal'in uygulama verilerini temizlemek veya uygulamayı kaldırmak yerel tuzu ve tüm yerel verileri siler.
- Profil oylaması yaptıysan, anonim topluluk oylarını istediğin zaman **Ayarlar → Topluluk Oylarımı Geri Çek** (`DELETE /v1/votes`) butonundan hem sunucudan hem cihazından kalıcı olarak silebilirsin.
- İsteğe bağlı Google hesabını veya Apple Kimliğini bağladıysan **Ayarlar → Hesabımı ve Bulut Verilerimi Sil** (`DELETE /v1/account`, Apple `/auth/revoke` iptali dahil) butonundan veya huseyinyalciinn@gmail.com adresinden bulut hesap kaydını istediğin zaman kalıcı olarak silebilirsin. Anonim oylar ve geri bildirimler hesabınla ilişkilendirilmez.

### 7. Çocuklar
FpsPal 13 yaş altındaki çocuklara yönelik değildir ve onlardan bilerek kişisel bilgi toplamaz.

### 8. Değişiklikler
Bu politika değişirse yeni sürüm bu adreste yeni yürürlük tarihiyle yayınlanır; önemli değişiklikler uygulamanın sürüm notlarında belirtilir.

### 9. İletişim ve Veri Sorumlusu
Hüseyin Yalçın (Veri Sorumlusu) — huseyinyalciinn@gmail.com — https://github.com/huseyinyalciinn/FrameSafe

### 10. 6698 Sayılı KVKK Kapsamında Aydınlatma Metni (Madde 10 ve Madde 11)
6698 sayılı Kişisel Verilerin Korunması Kanunu ("KVKK") uyarınca **Veri Sorumlusu** sıfatıyla **Hüseyin Yalçın** (`huseyinyalciinn@gmail.com`) tarafından kişisel verileriniz aşağıda açıklanan çerçevede işlenmektedir:
- **İşlenen Veriler, Amaç ve Hukuki Sebep (KVKK m. 5):** FpsPal zorunlu üyelik olmadan çalışır. Yalnızca kendi tercihinizle kullandığınızda; (i) anonimleştirilmiş topluluk oyu ve uygulama içi geri bildirim kayıtları ürün kalitesini iyileştirmek ve kötüye kullanımı önlemek amacıyla temel hak ve özgürlüklerinize zarar vermemek kaydıyla meşru menfaat hukuki sebebine (`KVKK m. 5/2-f`), (ii) isteğe bağlı Google veya Apple bulut hesap eşitlemesi ile Pro / Canavar Modu makbuz doğrulama kayıtları (maskeli e-posta referansı, görünen ad, üyelik kademesi, tek yönlü jeton özeti) abonelik/hizmet sözleşmesinin kurulması ve ifası (`KVKK m. 5/2-c`) ile açık tercihinize dayanarak elektronik ortamda otomatik yollarla işlenir.
- **Yurt Dışına Veri Aktarımı (KVKK m. 9):** Bulut eşitleme, oylama/geri bildirim API altyapısı ve mağaza ödeme doğrulaması yalnızca talep ettiğiniz hizmetin teknik olarak sunulabilmesi amacıyla yurt dışında yerleşik hizmet sağlayıcılarına (**Cloudflare, Inc.**, **Google LLC**, **Apple Inc.** ve statik katalog barındırması için **GitHub, Inc.**) HTTPS şifrelemesiyle aktarılır; reklam ağlarına veya veri aracılarına hiçbir aktarım yapılmaz.
- **Saklama Süresi ve İmha:** Anti-spam amaçlı saatlik IP özet sayaçları yaklaşık 3 saat sonunda otomatik silinir. İsteğe bağlı bulut hesap kaydınız hesabınız aktif kaldığı sürece saklanır; uygulama içinden **Ayarlar → Hesabımı ve Bulut Verilerimi Sil** butonuna bastığınız anda veya e-posta talebiniz üzerine derhal ve kalıcı olarak silinir.
- **İlgili Kişinin Hakları (KVKK m. 11):** KVKK'nın 11. maddesi uyarınca kişisel verilerinizin işlenip işlenmediğini öğrenme, işlenmişse bilgi talep etme, işlenme amacını ve amacına uygun kullanılıp kullanılmadığını öğrenme, yurt içinde veya yurt dışında aktarıldığı üçüncü kişileri bilme, eksik veya yanlış işlenmişse düzeltilmesini isteme, KVKK m. 7 çerçevesinde silinmesini veya yok edilmesini isteme, otomatik sistemler vasıtasıyla analiz edilmesi suretiyle aleyhinize bir sonucun ortaya çıkmasına itiraz etme ve kanuna aykırı işleme nedeniyle zararın giderilmesini talep etme haklarına sahipsiniz. Başvurularınızı doğrudan uygulama içi silme aracıyla veya **huseyinyalciinn@gmail.com** adresine iletebilirsiniz; talepleriniz en geç 30 gün içinde ücretsiz sonuçlandırılır.
