# Canlı Cihaz (`.mp4` Video) & Chrome Rakip Saha Analizi, "Olayın Ruhu" ve Herkesin Mutlu Olduğu Win-Win Sistem Mimarisi (`v0.3.0`)

> **Hazırlayan Birimler:** `product-intelligence` + `gamer-cockpit-ux` + `edge-cloud-finops` + `anti-cheat-legal` + `qa-release-ops`  
> **Tarih:** 18 Aralık 2026 · **Canlı Test Cihazı:** Samsung Galaxy S10+ (`SM-G975F`, Android 12 / One UI 4.1, USB ADB + `.mp4` ekran videosu analizi) + Google Chrome (`chrome-devtools`)

---

## 1. İndirilen ve Canlı Videoyla (`.mp4`) İncelenen 4 Rakibin Saha Bulguları

Kurucu Hüseyin Bey'in *"Bu işlemi yapan başka uygulamalar varsa bul, indir, kontrol et, olayın ruhunu öğren ve bizimki için çok daha üstün Win-Win sistemini kur"* direktifi doğrultusunda, hem telefondaki yerleşik OEM sistemi hem de Google Play'in en çok indirilen rakipleri **bizzat incelenmiş, `com.g19mobile.gamebooster` (50 Mn+ indirme) gerçek telefona Play Store'dan indirilip çalıştırılmış, `.mp4` ekran videoları kare kare izlenmiş** ve inceleme bitiminde telefondan tertemiz kaldırılmıştır:

| Rakip Sistem | Ölçek & Puan | Neyi Doğru Yapıyor? ("Olayın Ruhu") | Canlı `.mp4` Videoda Yakalanan Zayıflıklar & Oyuncuyu Çıldırtan Hatalar | **FpsPal'ın Üstün Çözümü (`v0.3.0+`)** |
| :--- | :--- | :--- | :--- | :--- |
| **1. Game Mode: Launcher & HUD** (`com.g19mobile.gamebooster` — G19 Mobile, eski *Game Booster 4x Faster*) | **50 Mn+** indirme · **3,9 ★** (374B yorum) | • Koyu OLED zümrüt-yeşil oyuncu kokpiti hissi.<br>• En üstte anlık `BATTERY 35°C` göstergesiyle oyuncuya *"telefonun kontrol altında"* güveni veriyor.<br>• Maç sonu **Oturum Termal/Süre Raporu** ve **Oyun Başlatıcı Widget** fikri günlük kullanımı tetikliyor. | **1) Yüklü Oyunu Bile Bulamadı!** Canlı `.mp4` videoda telefondaki `Mobile Legends`'ı algılayamayıp `MY GAMES` alanını bomboş (`+ Add Game`) bıraktı.<br>**2) Sıfır Türkçe UI:** Türkçe telefonda tüm ekran İngilizce (`term of use` yazım hatalı).<br>**3) Kafa Karıştıran Karmaşa & Reklam:** Oyunlardan önce 10 karmaşık buton, evde hızlı Wi-Fi'da sahte `PING 605 ms` paniği ve ekranın alt %25'ini kaplayan dev `AD` reklam kutusu.<br>**4) Ağır İzin & Gizlilik:** `SYSTEM_ALERT_WINDOW` (ekran üstü çizim) istiyor ve **Konum** verisini 3. taraflarla paylaşıyor! | • Hedefli `<queries>` ile `Mobile Legends`, `PUBG/BGMI`, `CoDM Garena/VNG` **0. saniyede otomatik algılanır**.<br>• **5 dilde (%100 doğal Türkçe dahil)** pürüzsüz arayüz.<br>• **1-Saniye Hızlı Oyun Güvertesi** en üstte, **gerçek oyun ikonuyla** ve **1 dokunuşla `▶ Oyna`** butonuyla açılır.<br>• **Sıfır Konum / Sıfır Ekran Üstü Overlay / Sıfır Reklam Kutusu!** |
| **2. Oyun Modu: Game Booster PRO** (`com.zappcues.gamingmode` — ZipoApps) | **10 Mn+** indirme · **4,3 ★** (**55.866 adet 1★ yorum!**) | • *"Ayarları otomatik uygula, bildirimleri yönet, oyunları widget ile aç"* değer önermesi tam oyuncunun günlük alışkanlığına hitap ediyor. | • **Tam Oyuna Girerken Zorunlu Video Reklam:** 55 bin adet 1 yıldızın ana sebebi, takım arkadaşları lobide beklerken oyuncuya zorla reklam izletmesi.<br>• **İlkel Hata Bildirimi:** Sorun yaşayan oyuncuya *"bize e-postayla telefon modelini ve Android sürümünü yaz"* diyorlar! | • **"Oyna" tuşunda ASLA reklam veya bekleme yok (`<1 sn` doğrudan oyuna uçuş).**<br>• **5 Saniyelik Uygulama İçi `🚩 Öneri / Hata / Oyun İste` Çekmecesi:** Üyeliksiz, e-postasız, GitHub'sız; işlemci ve sürüm bilgisini otomatik ekleyip tek tuşla Cloudflare D1'e gönderir! |
| **3. Samsung Gaming Hub / Game Launcher** (`com.samsung.android.game.gamehome` — OEM) | Samsung cihazlarda yerleşik | • Canlı `.mp4` videoda en alttaki **gerçek oyun ikonlu yüzen Hızlı Oyun Dock'u** kas hafızasına çok iyi hitap ediyor (oyuncu yazıyı okumadan ikondan 0.1 sn'de oyununu seçiyor). | • **%90 Kumar/Slot Tarzı Anlık Oyun Reklamı:** 3 saniye siyah ekranda bekletip ekranın tamamını *"SPIN +500 / Wild West Match"* reklamlarıyla dolduruyor.<br>• Telefon şarjda `%70` iken ne sıcaklık (`°C`) gösteriyor, ne şarjda ısınma uyarısı veriyor, ne de oyun içi grafik reçetesi sunuyor! | • Samsung'un en sevilen **Gerçek Oyun İkonlu Hızlı Başlatma Dock'unu** alıp hem **Ana Ekran `4×2` Widget'ımıza** hem **Hızlı Başlatma Güvertemize** koyuyoruz; üstüne **canlı `°C` termal hazırlık + 62 işlemcili oyun içi ayar reçetesi + Üst Bildirim Mod Geçiş Kokpiti** ekliyoruz! |
| **4. Razer Cortex Games** (`com.razer.cortex` — Razer Inc.) | **5 Mn+** indirme · **4,5 ★** | • Oyuncunun her gün uygulama üzerinden oyuna girmesini **oyuncu kimliği, seans takibi ve donanım ekosistemi** ile ödüllendiriyor. | • Zorunlu `Razer ID` üyelik duvarı ve kişisel veri paylaşımı; düşük/orta segment telefonlar için gerçek oyun içi grafik reçetesi yok. | • **Sıfır Üyelik Duvarı:** İlk saniyede açılır, oyuncu alışkanlığı zorlamayla değil **hız + konfor + canlı bildirim kontrolüyle** kazanılır. |

---

## 2. "Olayın Ruhu": Bir Oyuncu Neden Günde 10 Kez FpsPal Üzerinden Oyuna Girer?

Araştırma ve canlı `.mp4` video analizi çok net bir gerçeği kanıtladı:
> **Oyuncular "mucizevi +100 FPS" yalanı için kalmıyor; oyuncular "Dağınık oyunlarımı tek bir şık oyuncu kokpitinden, telefonumun sıcaklığını görerek, bildirimleri tek tuşla susturup 1 saniyede açayım ve oyun sırasında yukarıdan modumu yöneteyim" konforu için her gün geri geliyor!**

Bu ruhu FpsPal'da **3 Yüzeyli Günlük Alışkanlık Çarkı (`10x Daily Launch Flywheel`)** olarak kuruyoruz:

```mermaid
flowchart LR
    W["1. Ana Ekran 4x2 Widget\n(Canlı °C + Gerçek Oyun İkonları\n+ 'Oyun Seç & Başlat')"] -->|"1 Dokunuş (<1 sn)"| Q["2. Hızlı Başlatma Güvertesi\n('Hangi Oyunu Oynayacaksın?'\n▶ Oyna veya Reçete Aç)"]
    W -->|"Doğrudan Oyun İkonu"| G["🎮 Oyun Açılır\n(Sıfır Reklam / Sıfır Bekleme)"]
    Q -->|"▶ Hemen Başlat"| G
    G -->|"Otomatik Devreye Girer"| N["3. Üst Bildirim Canlı Kokpit\n(Oyun · Canlı °C · Aktif Mod\nSerin / Dengeli / Maks / Bitir)"]
    N -->|"Maç Sonu Dönüş / Bitir"| F["4. Topluluk & Geri Bildirim\n(DND Kapat · Stabil/Isındı Oyu\n🚩 5 Sn Uygulama İçi Öneri)"]
```

### A. Yüzey 1 — Ana Ekran `4×2` Hızlı Oyun Widget'ı (`FpsPal Game Dock`)
- Oyuncunun telefonunu her açtığında gözünün önünde duran şık OLED kokpit kartı:
  - **Üst Satır:** `FpsPal` rozeti + Canlı Cihaz Sıcaklığı ve Durumu (`31,5°C · Serin / Hazır` veya `40,2°C · Sıcak`) + Yenile butonu.
  - **Orta/Alt Güverte:** Yüklü oyunların **gerçek uygulama ikonlarıyla** (en son oynananlar en önde, 3 hızlı slot!) **1-Dokunuş Doğrudan Başlat** tuşları + **`🎮 Oyun Seç`** ana butonu!
  - Oyuncu widget'taki `Mobile Legends` ikonuna basarsa **hiçbir ara ekranda beklemeden** FpsPal Canlı Bildirim Kokpiti kurulur ve oyun saniyesinde açılır! `Oyun Seç` alanına basarsa doğrudan FpsPal'ın **"Hangi Oyunu Oynayacaksın?" Hızlı Başlatma Sayfası** açılır!
  - Uygulama içindeki `Oyunlar` ekranında ayrıca **"Ana Ekrana Hızlı Başlatıcı Widget Ekle"** (`AppWidgetManager.requestPinAppWidget`) tek dokunuş kısayolu yer alır.

### B. Yüzey 2 — Üst Bildirim Çekmecesi Canlı Oyun Kokpiti (`Active Session Cockpit Notification`)
- Ekran üstüne anti-cheat ban riski taşıyan kayan pencere (`SYSTEM_ALERT_WINDOW`) çizmek yerine **%100 resmi Android Bildirim Çekmecesi** kullanılır:
  - FpsPal'dan (uygulama içinden veya widget'tan) oyun başlatıldığı anda üst durum çubuğunda FpsPal kokpit ikonu belirir.
  - Oyuncu maç ortasında bildirim çubuğunu aşağı çektiğinde:
    - **Başlık:** `Mobile Legends · Dengeli Akıcı (60 FPS)`
    - **Canlı Durum Satırı:** `Pil: 34,0°C (Serin) · DND Açık — Mod değiştirmek için dokunun`
    - **3 Tek-Dokunuş Aksiyon Butonu (Android'in 3 buton standardına birebir uyumlu dinamik geçiş):**
      - Aktif mod `Dengeli` ise → **`[ Serin & Pil ]`** · **`[ Maks FPS ]`** · **`[ Bitir ]`**
      - Oyuncu **`[ Serin & Pil ]`** tuşuna bastığı anda oyun kapanmadan bildirim `< 50 ms` içinde yerinde güncellenir (`Aktif: Serin & Uzun Pil`), yeni hedef FPS gösterilir, tercih o oyun için kaydedilir ve butonlar otomatik **`[ Dengeli ]`** · **`[ Maks FPS ]`** · **`[ Bitir ]`** olur!
      - Bildirimin kendisine dokunulursa FpsPal doğrudan o oyunun yeni seçilen moddaki ayar reçetesini açar.
      - **`[ Bitir ]`** tuşuna basıldığında oturum bildirimi kapanır (ve FpsPal tarafından açılmış DND varsa otomatik normale döndürülür!).
  - **Sıfır Pil Tüketimi Kuralı:** Sürekli çalışan `ForegroundService` veya `WakeLock` kullanılmaz; sıfır arka plan pil tüketimiyle `BroadcastReceiver` + `NotificationManager` üzerinden anlık çalışır.

### C. Yüzey 3 — GitHub'sız, Üyeliksiz, 5 Saniyelik Uygulama İçi `🚩 Öneri / Hata / Oyun İste` Sistemi
- GitHub linki **tamamen kaldırılmıştır**.
- Kullanıcı 3 noktadan tek dokunuşla geri bildirim çekmecesini açabilir:
  1. **Ana `Oyunlar` Ekranı** ("Oynadığın oyun listede yok mu? / Öneri Gönder" kartı & üst ikon),
  2. **`Oyun Detay (Reçete)` Ekranı** üst çubuğundaki **`🚩` (Ayar/Hata Bildir)** butonu (o oyunun adını otomatik doldurur!),
  3. **`Ayarlar` Ekranı** ("Öneri, Oyun İsteği veya Hata Gönder" kartı).
- **Sıfır Sürtünme Deneyimi:**
  - 4 hazır tek dokunuş kategorisi: **`🎮 Oyun İsteği`** · **`⚙ Ayar Önerisi`** · **`🐞 Hata Bildirimi`** · **`💡 Genel Fikir`**
  - Kısa metin kutusu (10–1000 karakter) + şeffaf bilgi notu (*"Üyelik gerekmez · Cihaz sınıfı ve işlemci kodu (`exynos_9820`) sorunu çözebilmemiz için otomatik eklenir"*).
  - **Tek tuşla `Gönder`** → Cloudflare Worker `POST /v1/feedback` → D1 `user_feedback` tablosuna kaydedilir (internet yoksa çevrimdışı kuyruğa alınır ve bağlantı gelince otomatik gönderilir!).

---

## 3. Herkesin Mutlu Olduğu 4 Katmanlı "Win-Win" Gelir ve Büyüme Sistemi

Hüseyin Bey'in *"Kullanıcı için en kullanışlı, en verimli, benim için de en güzel para getiren, herkesin mutlu olduğu win-win sistemini kuracaksın; reklam işine sonra bakarız"* vizyonu doğrultusunda rakiplerin düştüğü "reklam çöplüğü / 1 yıldız tuzağına" düşmeyen **Win-Win Ekonomi Mimarisi**:

### Neden "Oyna Tuşunda Zorunlu Reklam" Yanlış, "Günlük Kokpit + Pro + Termal Ekipman" Çok Daha Kârlıdır?
- Rakipler (`ZipoApps`, `G19`) oyuncu "Oyna" tuşuna bastığında tam ekran reklam gösterip kullanıcı başına birkaç kuruş kazanmaya çalışıyor; karşılığında **55.000+ adet 1 yıldız yorum**, yüksek silinme (`uninstall`) ve düşük mağaza dönüşümü alıyor.
- Biz **oyun başlatmayı, widget'ı, canlı mod bildirimini ve temel ayar reçetelerini %100 reklamsız ve yıldırım hızında** tuttuğumuzda oyuncu uygulamayı silmez; telefonunun ana ekranına koyup **günde 10 kez, ayda 300 kez** kullanır! Ayda 300 kez açılan güvenilir bir oyuncu kokpiti şu **4 temiz gelir motorunu** besler:

| Gelir Katmanı | Kullanıcı Ne Kazanır? (Oyuncu Mutluluğu) | Hüseyin Bey Ne Kazanır? (Kurucu Geliri & Marj) | Devreye Alınma Fazı |
| :--- | :--- | :--- | :--- |
| **1. `FpsPal Pro` (Akıllı Termal Koç & Seans Geçmişi)** | • **Otomatik Seans Termal Karnesi:** *"42 dk PUBG oynadın: 31°C → 39,5°C, kısılma olmadı"* geçmişi ve 30/90 günlük ısınma grafiği.<br>• **Oyun Başına Otomatik Kişisel Kural & Sınırsız Özel Oyun Dock'u** (10 katalog oyunu dışındaki tüm oyunlarını da widget'a ekleyebilme).<br>• **Özel AMOLED Kokpit Widget Temaları** (*Cyber Emerald, Esports Gold, Stealth Black*) & E-Spor Turnuva Reçeteleri. | • `%100` cihaz içi çalıştığı için **sunucu maliyeti `$0`**, Google Play küçük işletme komisyonu sonrası **`%85` net kâr marjı**!<br>• Aylık mikro abonelik + 3 Aylık Oyun Sezonu Paketi + (abonelik sevmeyen oyuncular için) **Tek Seferlik Ömür Boyu Pro** seçeneğiyle maksimum dönüşüm. | **Faz 4 (`v0.4.0+`)** — 14 günlük kapalı test tamamlanıp açık yayına geçildiğinde Google Play Billing ile açılır. |
| **2. Bağlamsal "Termal Çözüm & Doğrulanmış Soğutucu" Ortaklığı (Affiliate)** | • Yalnızca telefonu gerçekten **`≥ 40°C` ısınan** veya **`Isındı`** oyu veren oyuncuya, spam yapmadan fiziksel çözüm sunar: *"Ayarlar ısıyı azalttı ama kasa 41°C; 6–8°C ek düşüş için test edilmiş manyetik/klipsli telefon soğutucularına göz at"*. | • Banner reklamın `0.001$` kazancı yerine, gerçekten telefonu ısınan yüksek niyetli oyuncudan **sipariş başına `%5–%12` donanım satış komisyonu** (Amazon Global / Trendyol / Hepsiburada / AliExpress). | **Faz 4 (`Açık Yayın Büyüme`)** — `HuseyinDevHQ` ortaklık linkleriyle bağlanır. |
| **3. %100 İsteğe Bağlı "24 Saat Pro Seans Raporu Aç" (Opt-In Rewarded)** | • Para ödemek istemeyen ücretsiz oyuncu, maç sonu detaylı Pro Termal Eğrisini merak ettiğinde **yalnızca kendi tıklarsa** 1 ödüllü video izleyip 24 saat Pro raporu açar. **Oyun başlatırken asla zorunlu reklam çıkmaz!** | • Ücretsiz kitleden (özellikle Hindistan, Endonezya, Brezilya, Türkiye gibi yüksek hacimli pazarlarda) mağaza puanını (`≥4.8★`) hiç düşürmeden yüksek eCPM'li ödüllü video geliri. | **Faz 5 (İsteğe Bağlı)** — Yalnızca açık yayında organik kitle büyüdüğünde ve Data Safety güncellenerek Hüseyin Bey onayıyla açılır. |
| **4. Programatik SoC × Oyun Web SEO Fabrikası (`$0 CAC`)** | • Google'da *"Redmi Note 13 Pro / Helio G99 PUBG ısınma ayarları"* arayan oyuncu doğrudan bizim temiz rehber sayfamızdan cevabı ve Play Store linkini bulur. | • Reklama tek kuruş harcamadan (`$0 CAC`) her gün dünyanın dört bir yanından yüksek niyetli organik oyuncu indirimi. | **Altyapısı Hazır (`site/`)** — Katalog büyüdükçe otomatik ölçeklenir. |
