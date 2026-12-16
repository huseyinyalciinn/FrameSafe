# Ürün Gereksinim Dokümanı (PRD) — FrameSafe (PlayFit)

> **Sürüm:** `v1.0` (MVP `v0.1.0` kapsamı)  
> **Tarih:** 2026-12-07  
> **Durum:** Onaylı Kapsam  
> **Platform & Yığın:** Android (Kotlin + Jetpack Compose, `minSdk 26` / `targetSdk 36`)  
> **İş & Güvenlik İlkeleri:** %100 Ban Riski Sıfır · Play Store Tam Uyumlu · Reklamsız & Ücretsiz Çekirdek · Sıfır Sahte "RAM Boost"

---

## 1. Ürün Özeti ve Problem Tanımı

### Problem
Android ekosisteminde binlerce farklı telefon modeli ve onlarca farklı SoC/GPU kombinasyonu vardır. Oyuncular yeni bir oyun yüklediklerinde veya telefon değiştirdiklerinde aynı sorularla boğuşur:
1. *"Benim telefonum (ör. Redmi Note 13 Pro, Galaxy A55, Poco X6) bu oyunda ısınmadan ve FPS düşmeden hangi ayarlarda oynanır?"*
2. İnternetteki ayarların çoğu yanlıştır ya da **"GFX Tool"** gibi oyun dosyalarına müdahale eden, **hesap banı riski** ve reklam/kötü amaçlı yazılım barındıran araçlardır.
3. Oyuncular oyuna girmeden önce cihazın o an **zaten sıcak olduğunu**, arka planda RAM'in dolu olduğunu veya bildirimlerin açık olduğunu fark etmeden maça girer ve ilk 10 dakikada termal kısılma (thermal throttling) yaşar.

### Çözüm
**FrameSafe (PlayFit)**, kullanıcının telefonunun gerçek donanım kimliğini (Marka, Model, SoC, GPU, RAM, Ekran Hz, Android sürümü) ve anlık sağlık durumunu (pil sıcaklığı, termal durum, boş RAM) okuyarak:
- Oyuna ve donanıma özel **3 Konfor Modu** altında doğrulanmış **Oyun İçi Ayar Reçetesi** sunar,
- Oyun öncesi tek ekranda **Ön Kontrol + Rahatsız Etme (DND) + Oyunu Başlat** akışı sağlar,
- Hiçbir oyun dosyasına, belleğine veya sistem imzalı API'sine müdahale etmeden **%100 güvenli ve ban risksiz** çalışır.

---

## 2. Hedef Kitle (Personas)

1. **Orta Segment Rekabetçi Oyuncu ("Dengeli & Stabil Arayan"):** 60–120 Hz orta segment (Snapdragon 6/7 serisi, Dimensity 7000/8000, Exynos 1380/1480) cihazda PUBG Mobile, Mobile Legends veya COD Mobile oynarken 15. dakikadan sonra kasma/ısınma yaşamak istemeyen oyuncu.
2. **Bütçe Dostu Cihaz Kullanıcısı ("Serin & Uzun Pil Arayan"):** Giriş/alt-orta seviye cihazda (Helio G85/G99, Snapdragon 680, 4–6 GB RAM) pilini tüketmeden, telefonunu yakmadan oynanabilir en akıcı ayarı arayan oyuncu.
3. **Amiral Gemisi Oyuncusu ("Maksimum Stabil FPS"):** Güçlü cihazında gereksiz yüksek gölge/parlaklık yüzünden termal kısılmaya düşmeden sabit 90/120 FPS almak isteyen oyuncu.

---

## 3. Uygulama Akışı ve Ekranlar (MVP `v0.1.0`)

Uygulama gereksiz karmaşadan arındırılmış **3 ana sekme + 1 detay ekranından** oluşur:

### Ekran 1 — Ana Sayfa / Oyunlarım (`GamesScreen`)
- **Üst Donanım Özeti Şeridi (Compact Device Chip):** *"Poco X6 Pro · Dimensity 8300-Ultra · 12 GB RAM · 120 Hz · 33°C (Serin)"*
- **Yüklü Oyunlar Bölümü:** Cihazda kurulu olduğu tespit edilen destekli oyunlar en üstte *"Optimizasyona Hazır"* rozetiyle listelenir.
- **Katalogdaki Diğer Oyunlar:** Yüklü olmayan destekli oyunlar altta soluk kartlar halinde görüntülenir (kullanıcı başka cihaz veya bilgi amaçlı da inceleyebilir).
- **Sessiz Güncelleme Durum Göstergesi:** Son profil veritabanı sürümü ve güncelleme durumu (Ayarlar veya küçük alt bilgi).

### Ekran 2 — Oyun Optimizasyon Detayı (`GameProfileScreen`)
Kullanıcı bir oyuna tıkladığında açılan ana çalışma ekranıdır:
1. **Oyun Başlığı & Uyumluluk Özeti:** Cihazın bu oyundaki tahmini konfor sınıfı (ör. *"Bu cihazda 60 FPS Dengeli çok rahat çalışır"* veya *"4 GB RAM nedeniyle Düşük Doku önerilir"*).
2. **3 Konfor Modu Seçici (Segmented Control):**
   - **Serin & Uzun Pil** *(Cool & Battery)* — Düşük ısı, maksimum pil süresi, sabit 30/40/60 FPS hedefi.
   - **Dengeli Akıcı** *(Balanced Smooth — Varsayılan)* — Görüntü kalitesi + akıcılık + ılımlı sıcaklık dengesi.
   - **Maksimum Stabil FPS** *(Max Stable FPS)* — Donanımın termal kısılmaya girmeden sürdürebileceği en yüksek sabit kare hızı.
3. **Adım Adım Görsel Oyun İçi Ayar Reçetesi:**
   - Oyunun gerçek menü başlıklarıyla birebir eşleşen kartlar (ör. PUBG Mobile: *Grafikler → Akıcı*, *Kare Hızı → Aşırı*, *Stil → Klasik*, *Düzgünleştirme → Kapat*, *Otomatik Grafikleri Ayarla → Etkin*).
   - Her ayarın altında 1 satırlık **"Neden bu ayar?"** açıklaması (ör. *"Gölgeleri kapatmak GPU ısısını ~3–4°C düşürür ve drop'ları azaltır"*).
   - Her ayar satırının yanında kullanıcının oyunda uyguladıkça işaretleyebileceği küçük onay kutusu (Checklist UX).
4. **Oyun Öncesi Ön Kontrol (Pre-Flight Check) & Başlat Butonu:**
   - **Canlı Kontroller:** Pil Sıcaklığı (ör. `34.2°C · Uygun` veya `41.5°C · Yüksek! 5 dk dinlendir`), Termal Durum (`PowerManager`), Pil Seviyesi & Şarj Uyarısı (*"Şarjda oynamak ısıyı artırır"*), Boş RAM göstergesi, Ekran Parlaklığı önerisi (`%65–75`).
   - **Tek Tık DND (Rahatsız Etme) Anahtarı:** İzin verilmişse oyuna girmeden önce DND'yi açar; oyun bitip uygulamaya dönülünce kapatma seçeneği sunar.
   - **Birincil CTA:** **"Oyunu Başlat"** (`getLaunchIntentForPackage`). Oyun yüklü değilse *"Play Store'da Gör"* seçeneği.

### Ekran 3 — Cihaz Sağlığı & Donanım Kartı (`DeviceHealthScreen`)
- **Tam Donanım Kimliği:** Marka, Model, Kod Adı (`Build.DEVICE`), SoC (`Build.SOC_MODEL` / eşlenen ticari isim), GPU (`GL_RENDERER`), Toplam & Kullanılabilir RAM, Ekran Çözünürlüğü & Desteklenen Hz Modları, Android Sürümü.
- **Canlı Termal & Pil Monitörü:** Pil sıcaklığı (°C), `ThermalStatus` etiketi, voltaj/şarj durumu, mevcut ekran Hz'i.
- **Termal & Konfor Rehberi (Dürüst İpuçları):** Kılıf çıkarma, şarjda oynamama, arka plan ağır uygulamalarını kapatma, sistem Oyun Modu / Game Dashboard kısayolu.

### Ekran 4 — Ayarlar & Hakkında (`SettingsScreen`)
- **Dil Seçimi:** Türkçe / İngilizce (anlık uygulama içi geçiş + sistem dili varsayılanı).
- **Profil Veritabanı:** Yerel sürüm numarası, *"Güncellemeleri Şimdi Denetle"* butonu (GitHub/CDN üzerinden).
- **Güvenlik & Şeffaflık Taahhüdü:** *"Neden oyun dosyalarına dokunmuyoruz?"* ve izinlerin açık listesi.
- **v0.2 Geri Bildirim Hazırlığı:** Profil bazlı e-posta/GitHub Issue ile hatalı ayar bildirme linki.

---

## 4. Fonksiyonel Gereksinimler (MVP `v0.1.0`)

| ID | Gereksinim | Detay ve Kabul Kriteri |
| :--- | :--- | :--- |
| **FR-1** | **Donanım Tarayıcı** | Marka, model, SoC, GPU (`EGL14`/`GL_RENDERER`), toplam/boş RAM, ekran Hz ve Android sürümünü izin istemeden 500 ms altında okur. Android 12 altı cihazlarda `/proc/cpuinfo` + `GL_RENDERER` yedeklemesi ile SoC eşleşmesi yapar. |
| **FR-2** | **Termal & Pil Ön Kontrolü** | `ACTION_BATTERY_CHANGED` ile pil sıcaklığını (°C) ve şarj durumunu, Android 10+ cihazlarda `PowerManager.getCurrentThermalStatus()` durumunu canlı gösterir. Sıcaklık ≥ 39°C veya durum ≥ `MODERATE` ise sarı/kırmızı uyarı verir. |
| **FR-3** | **3 Katmanlı Profil Çözümleyici** | Sırasıyla (1) Cihaz bazlı override (`manufacturer+model`), (2) SoC Tier (`S/A/B/C/D`), (3) Çalışma zamanı kısıtları (RAM < 4.5 GB ise doku düşürme, Panel Hz < Hedef FPS ise Hz tavanına sabitleme) kurallarını uygulayarak deterministik sonuç döner. |
| **FR-4** | **3 Konfor Modu & Ayar Reçetesi** | Seçilen oyun + cihaz için **Serin & Uzun Pil**, **Dengeli Akıcı** ve **Maksimum Stabil FPS** profillerini oyunun kendi menü terimleriyle (TR & EN) gösterir; her ayar için gerekçe metni içerir. |
| **FR-5** | **Yüklü Oyun Algılama & Başlatma** | `<queries>` içinde tanımlı destekli oyun paketlerinin cihazda kurulu olup olmadığını `PackageManager` ile kontrol eder (`QUERY_ALL_PACKAGES` kullanmaz) ve tek tıkla oyunu başlatır. |
| **FR-6** | **İsteğe Bağlı DND Kontrolü** | Kullanıcı DND özelliğini etkinleştirmek isterse `ACCESS_NOTIFICATION_POLICY` ayar ekranına yönlendirir; onay sonrası oyun öncesi DND açıp/kapatabilir. Reddedilirse uygulama sorunsuz çalışmaya devam eder. |
| **FR-7** | **Offline JSON + Sessiz CDN Güncellemesi** | Uygulama `assets/profiles_v1.json` ile ilk açılıştan itibaren tamamen çevrimdışı çalışır. Wi-Fi/internet varsa en fazla 24 saatte bir `manifest.json` sürümünü kontrol edip daha yeni şema-uyumlu JSON varsa yerel önbelleği günceller. |

---

## 5. Veri Modeli & JSON Şeması (`profiles_v1.json`)

Her profil kaydı `v0.2.0` topluluk oylamasıyla uyumlu olacak şekilde benzersiz `profileId` taşır:

```json
{
  "schemaVersion": 1,
  "catalogVersion": "2026.12.07.1",
  "games": [
    {
      "id": "pubg_mobile",
      "packageNames": ["com.tencent.ig"],
      "title": "PUBG Mobile",
      "genre": "Battle Royale",
      "profilesByTier": {
        "TIER_S": {
          "cool_battery": {
            "profileId": "pubg_tier_s_cool_v1",
            "targetFps": 60,
            "summary": { "tr": "Uzun maçlarda minimum ısınma", "en": "Minimal heat in long matches" },
            "settings": [
              {
                "key": "graphics",
                "label": { "tr": "Grafikler", "en": "Graphics" },
                "value": { "tr": "Akıcı", "en": "Smooth" },
                "reason": { "tr": "GPU yükünü düşük tutar, görüş netliği sağlar.", "en": "Keeps GPU load low with clear visibility." }
              },
              {
                "key": "frame_rate",
                "label": { "tr": "Kare Hızı", "en": "Frame Rate" },
                "value": { "tr": "Aşırı (60 FPS)", "en": "Extreme (60 FPS)" },
                "reason": { "tr": "90/120 FPS yerine 60 FPS sabitlemek pili %30+ korur.", "en": "Capping at 60 FPS saves 30%+ battery vs 90/120 FPS." }
              }
            ],
            "tips": {
              "tr": ["Ekran parlaklığını %70 seviyesinde tutun.", "Şarjda oynamaktan kaçının."],
              "en": ["Keep brightness around 70%.", "Avoid playing while charging."]
            }
          }
        }
      }
    }
  ],
  "socCatalog": [
    {
      "id": "sd_8_gen_3",
      "displayName": "Snapdragon 8 Gen 3",
      "socModels": ["SM8650", "SM8650-AB"],
      "gpuPatterns": ["Adreno (TM) 750"],
      "tier": "TIER_S"
    }
  ],
  "deviceOverrides": [
    {
      "manufacturer": "xiaomi",
      "modelPatterns": ["2311DRK48G", "POCO X6 Pro"],
      "forcedTier": "TIER_A",
      "thermalNote": {
        "tr": "Yoğun yükte kasa ısınabilir; uzun seanslarda Dengeli mod önerilir.",
        "en": "Chassis warms under sustained load; Balanced mode recommended for long sessions."
      }
    }
  ]
}
```

---

## 6. MVP Oyun Kataloğu (İlk 10 Oyun)

| # | Oyun Adı | Birincil Paket Adı (`<queries>`) | Tür | Kritik Ayar Odağı |
| :-: | :--- | :--- | :--- | :--- |
| 1 | **PUBG Mobile** | `com.tencent.ig` | Battle Royale | Grafik, Kare Hızı, Düzgünleştirme, Gölge |
| 2 | **Call of Duty: Mobile** | `com.activision.callofduty.shooter` | FPS | Grafik Kalitesi, Kare Hızı, Derinlik Alanı, Bloom |
| 3 | **Mobile Legends: Bang Bang** | `com.mobile.legends` | MOBA | Kare Hızı, Grafik, HD Modu, Anahat/Gölge |
| 4 | **Genshin Impact** | `com.miHoYo.GenshinImpact` *(+ `com.cognosphere.genshin`)* | Açık Dünya RPG | İşleme Çözünürlüğü, Gölge, Efektler, FPS (30/45/60) |
| 5 | **Brawl Stars** | `com.supercell.brawlstars` | Arena | Pil Tasarrufu / 60–120 Hz Panel Uyumu, Isı Kontrolü |
| 6 | **League of Legends: Wild Rift** | `com.riotgames.league.wildrift` | MOBA | Kare Hızı, Çözünürlük, Efektler, Karakter Anahattı |
| 7 | **eFootball** | `jp.konami.pesam` | Spor | Grafik (Düşük/Standart/Yüksek), Kare Hızı (30/60) |
| 8 | **Free Fire** *(+ MAX)* | `com.dts.freefireth` *(+ `com.dts.freefiremax`)* | Battle Royale | Grafik, Yüksek FPS, Gölge |
| 9 | **Roblox** | `com.roblox.client` | Platform / Sandbox | Manuel Grafik Modu + Seviye Çubuğu (1–10), Isı Limiti |
| 10 | **EA SPORTS FC Mobile** | `com.ea.gp.fifamobile` | Spor | Çözünürlük, Kare Hızı, Kalabalık, Gölgeler |

---

## 7. Fonksiyonel Olmayan Gereksinimler

- **Performans & Boyut:** Soğuk başlangıç < 1.0 sn, APK/AAB boyutu < 10 MB (hedef 5–7 MB), sıfır arka plan pil tüketen servis.
- **Gizlilik & Sıfır Veri Toplama (MVP):** MVP'de hiçbir kullanıcı kimliği, reklam kimliği (AD_ID) veya yüklü tüm uygulama listesi dışarı gönderilmez. Play Store Data Safety beyanı *"No data collected"* olarak tutulabilir (yalnızca pasif CDN JSON indirmesi yapılır). **Güncelleme (2026-12-16, `v0.2.0`):** Topluluk oylaması ile bu beyan değişti → bkz. `docs/DATA_SAFETY.md` (Uygulama etkinliği + takma adlı kimlik, isteğe bağlı, paylaşılmıyor).
- **Lokalizasyon:** Tüm UI ve profil reçeteleri ilk günden **Türkçe (`tr`)** ve **İngilizce (`en`)** tam destekli olmalıdır.
- **Erişilebilirlik & Tasarım:** Koyu tema öncelikli (OLED dostu koyu zemin), yüksek kontrastlı okunabilir tipografi, büyük dokunma hedefleri (`≥ 48dp`).

---

## 8. Yol Haritası

| Faz | Sürüm | Kapsam |
| :--- | :--- | :--- |
| **Faz 1 (MVP)** | `v0.1.0` | Kotlin + Compose iskeleti, Donanım/Termal tarayıcı, 5 Katmanlı SoC eşleştirici, 10 oyun × 3 mod JSON reçeteleri, Ön Kontrol + DND + Başlatıcı, TR/EN, Offline + CDN sessiz güncelleme. |
| **Faz 2 (Topluluk)** | `v0.2.0` | Supabase/Firebase ücretsiz katmanı ile anonim *"Bende Akıcı / Isındı"* profil oylaması ve topluluk güven skoru; ek popüler oyunlar (Wuthering Waves, Honor of Kings, Standoff 2). |
| **Faz 3 (Büyüme)** | `v0.3.0+` | İsteğe bağlı bulut senkronizasyonu / özel cihaz profili paylaşımı; kullanıcı talebine göre iOS rehber sürümü değerlendirmesi. |

---

## 9. Başarı Metrikleri (MVP Kabul Kriterleri)

1. **Teknik Doğruluk:** Test edilen cihazlarda Marka, Model, GPU (`GL_RENDERER`), RAM ve Pil Sıcaklığının %100 doğru okunması; bilinen 50+ popüler SoC'nin doğru Tier'a eşleşmesi.
2. **Politika Uyum Testi:** Merged Manifest içinde `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, `WRITE_EXTERNAL_STORAGE` veya yasaklı izinlerin bulunmaması; `targetSdk = 36` ile Play Console ön inceleme (Pre-launch report) temiz çıkışı.
3. **Kullanıcı Akışı Hızı:** Kullanıcının uygulamayı açıp oyununu seçmesi, ayar reçetesini görmesi ve oyunu başlatması **≤ 3 dokunuş**.
