# FpsPal — Kuzey Yıldızı Metrikleri, Oyuncu Alışkanlık Döngüsü ve Deney (`EXP-xx`) Defteri

> **Sahibi:** `data-science` + `gamer-cockpit-ux` + `edge-cloud-finops`  
> **İlham:** Duolingo Markov Büyüme Modeli (`NURR / CURR / RURR`), Discord/Razer Cortex günlük oyun başlatıcı alışkanlığı ve RevenueCat *State of Subscription Apps (Utilities)* benchmarkları.

---

## 1. Şirket Kuzey Yıldızı (North Star) ve Koruyucu (Guardrail) Metrikleri

Bir mobil oyuncu günde ortalama **8–15 kez** oyuna girer. FpsPal'ın başarısı "bir kere açılıp ayar okunan rehber" olmaktan çıkıp **"her oyun girişinden önce 1 saniyede dokunulan termal & mod kokpiti"** olmasına bağlıdır:

| Strateji Sütunu | Ana Metrik (Primary KPI) | Hedef Benchmark | Koruyucu Metrik (Guardrail) |
| :--- | :--- | :--- | :--- |
| **1. Gerçek Konfor (`Deliver Smoothness`)** | **TCSF** (*Thermally Comfortable Session Fraction*: Topluluk oylamasında `Bende Stabil` oranı) | **≥ %78** `STABLE` oyu | `≥ %40` `HEATED` alan profillerde otomatik termal uyarı + katalog OTA kalibrasyonu |
| **2. Günlük 10x Giriş (`Own Every Launch`)** | **GLTF** (*Game Launches Through FpsPal*: Aktif oyuncu başına günlük FpsPal/Widget üzerinden oyun başlatma) & **CURR** | Aktif kullanıcıda **günde ≥ 3.5 başlatma**; **D1 ≥ %42**, **D7 ≥ %24** | Oyun başlatma gecikmesi (**< 1.2 sn**, oyun öncesi zorunlu tam ekran reklam **= %0**), arka plan boşta pil tüketimi (**%0.0**) |
| **3. Yaşayan Topluluk (`Zero-Friction Loop`)** | **Uygulama İçi Geri Bildirim & Oy Katılım Oranı** | GitHub linkine kıyasla **20x+ geri bildirim tamamlama** | Spam/kötüye kullanım oranı (saatlik IP-hash hız sınırı ile korunur) |
| **4. Win-Win Gelir (`Fair Monetization`)** | **Pro / Sezonluk Kokpit Dönüşümü & Doğrulanmış Ekipman Tıklaması** | Açık yayında MAU dönüşümü **%3.5–%6.0** + bağlamsal soğutucu/ekipman geliri | Mağaza puanı (**≥ 4.8 ★**) ve `%0` anti-cheat/ban şikayeti |

---

## 2. Mobil Oyuncu Markov Yaşam Döngüsü (`New → Current → At-Risk → Lapsed → Resurrected`)

1. **`New` (Gün 0 — İlk 60 Saniye):** Oyuncu uygulamayı indirir, kayıt duvarı görmeden saniyesinde kendi işlemcisini (`Exynos 9820` / `Snapdragon` / `Helio`), canlı sıcaklığını ve yüklü oyununu (`Hazır`) görür; 1 dokunuşla oyunu başlatıp üst bildirimdeki **Canlı Mod Kokpitini** keşfeder ve **Ana Ekran Widget'ını** eklemeye davet edilir.
2. **`Current` (Her Gün Widget / Hızlı Güverteden Oyuna Giren):** Ana ekranındaki FpsPal Widget'ından sıcaklığa göz atıp (`32°C · Serin`) tek dokunuşla oyuna giren çekirdek oyuncu.
3. **`At-Risk` (Uygulamayı Kurmuş Ama Oyunları Doğrudan İkondan Açan):** Uygulama açılışında 1 dokunuşlu **"Ana Ekrana Hızlı Başlatıcı Widget Ekle"** kartıyla sürtünmesi sıfırlanır.
4. **`Lapsed` / `Resurrected` (Yeni Sezon / Büyük Oyun Güncellemesi Dönüşü):** PUBG / MLBB / CoDM yeni sezon güncellemelerinde sessiz OTA katalog güncellemesi (`profiles_v1.json`) ile yeni grafik/FPS menü ayarlarını hazır bulur.

---

## 3. Aktif Ürün Hipotezleri & Deney Kuyruğu (`Experiment Backlog`)

| Kod | Hipotez | Sorumlu Birimler | Ölçülecek Metrik | Durum |
| :--- | :--- | :--- | :--- | :--- |
| **EXP-01** | GitHub Issues tarayıcı linkini kaldırıp uygulama içi **5 saniyelik üyeliksiz `🚩 Öneri / Hata / Eksik Oyun Gönder` çekmecesi (`POST /v1/feedback`)** sunmak, oyuncu geri bildirim ve eksik oyun talebi akışını 20 katına çıkarır ve 1 yıldızlı mağaza yorumlarını uygulama içinde çözer. | `edge-backend-eng`, `gamer-cockpit-ux`, `anti-cheat-legal` | Gönderilen geri bildirim sayısı / MAU & mağaza şikayet azalması | **Sprint `v0.3.0`** |
| **EXP-02** | FpsPal üzerinden oyun başlatıldığında üst bildirim çekmecesinde **Canlı Oyun Kokpiti Bildirimi** (*Aktif Oyun + Canlı `°C` + `Serin / Dengeli / Maks` tek dokunuş mod geçişi + `Bitir`*) göstermek, oyuncuya FpsPal'ın oyun boyunca yanında olduğu hissini verir (%0 overlay ban riskiyle) ve tekrar FpsPal üzerinden oyun başlatma (`GLTF`) oranını yükseltir. | `platform-engineering`, `gamer-cockpit-ux` | Bildirim içi mod değiştirme oranı & oyun başlatan kullanıcıların ertesi gün `GLTF` tekrarı | **Sprint `v0.3.0`** |
| **EXP-03** | Ana ekrana **OLED `4×2` Hızlı Oyun Başlatıcı Widget'ı** (*canlı sıcaklık rozeti + doğrudan son oyun başlatma + "Hangi Oyunu Oynayacaksın?" hızlı seçim ekranı*) koymak ve uygulama içinden tek dokunuşla (`requestPinAppWidget`) ekletmek, widget kuran oyuncularda `D7 CURR` tutundurmasını 2x+ artırır. | `gamer-cockpit-ux`, `platform-engineering` | Widget sabitleme oranı, widget üzerinden oyun başlatma payı (`widget_launch_share`) & D7 tutundurma | **Sprint `v0.3.0`** |
| **EXP-04** | Ana ekranda (ve widget tıklamasında) yüklü oyunlar için profil detayına girmeden de **1-Dokunuş `▶ Hemen Başlat` + Son Seçilen Mod Rozeti** bulunan **"Hızlı Oyun Başlatma Güvertesi"** sunmak, zaten reçeteyi uygulamış oyuncunun günlük 10 girişindeki tıklama sayısını `3 → 1`'e düşürür. | `gamer-cockpit-ux` | Uygulama açılışından oyuna geçiş süresi (`time_to_game_launch < 1.5s`) & günlük `GLTF` | **Sprint `v0.3.0`** |
| **EXP-05** | Oyun oturumu bittiğinde (*Oyun Süresi + Başlangıç vs. Bitiş `°C` Termal Özeti + Tek Dokunuş `Bende Stabil / Isındı`*) sunmak hem topluluk veri tabanını hızla doldurur hem de gelecekteki **FpsPal Pro (Termal Seans Geçmişi & Otomatik Profil)** değer algısını kanıtlar. | `hardware-thermal-science`, `data-science`, `edge-cloud-finops` | Oturum sonu oy verme oranı & Pro özellik talep oranı | Planlandı (`v0.4.0`) |
| **EXP-06** | Yalnızca telefonu gerçekten `≥ 40°C` ısınan veya `HEATED` oyu veren kullanıcılara rahatsız etmeyen **"Test Edilmiş Telefon Soğutucu & Termal Çözüm Rehberi"** (Affiliate) göstermek, zorunlu reklam olmadan yüksek dönüşümlü Win-Win donanım komisyonu üretir. | `edge-cloud-finops`, `hardware-thermal-science` | Termal uyarı → ekipman rehberi CTR & sipariş dönüşümü (mağaza puanı koruyuculu) | Planlandı (`Açık Yayın Sonrası`) |

## v0.4.0 Maç Sonu Termal Karnesi Hedefleri (2026-12-19)
- **Karne → Topluluk Oyu Dönüşümü:** ≥ %35 (yerel TCSF görünürlüğü + topluluk veritabanı büyümesi).
- **Karne → OLED Paylaşım Oranı:** ≥ %3 (₺0 organik WhatsApp/Discord/X kurulum çarkı).
