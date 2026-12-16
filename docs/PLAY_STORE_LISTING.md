# FrameSafe — Play Store Mağaza Listeleme Paketi (`v0.2.0`)

> **Tarih:** 2026-12-16 · **Paket:** `com.huseyindev.framesafe` · **versionCode:** `3` (`0.2.1`) · **Durum:** Taslak hazır, Hüseyin Bey onayı bekliyor
> **Kopyala-yapıştır metinleri:** `fastlane/metadata/android/{en-US,tr-TR}/` (`title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/2.txt`) — ileride `fastlane supply` veya Play Developer API ile otomatik yüklenebilir yapı.
> **Bağlı dokümanlar:** [`DATA_SAFETY.md`](DATA_SAFETY.md) · [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) · Lansman kiti: `HuseyinDevHQ/docs/framesafe_lansman_duyuru_kiti.md`

---

## 1. EAÜ 8 Boyutlu Ön Araştırma Özeti (Karar Kapısı)

| # | Soru | Cevap |
| :-: | :--- | :--- |
| S1 | Sorun ne? | Oyuncu mağazada "booster" çöplüğü görüyor; güvenilir, ban riski taşımayan, cihazına özel ayar rehberi arıyor. Listeleme 3 saniyede "dosyalara dokunmaz + telefonuna özel + dürüst" mesajını vermeli. |
| S2 | Rakipler? | GFX Tool / Game Booster / "FPS Booster" uygulamaları: başlıkta *Booster, 90 FPS Unlock, Lag Fix* gibi yanıltıcı vaatler, yorumlarda "hiçbir işe yaramadı", "ban yedim", "reklam dolu" şikayetleri. Samsung Game Booster / Game Dashboard sistem içi ama oyuna özel ayar reçetesi vermiyor. **Farkımız:** ayar reçetesi + dürüstlük + sıfır reklam. |
| S3 | Doğru yöntem? | Google Play Metadata politikası: başlık ≤30, kısa açıklama ≤80, uzun açıklama ≤4000 karakter; başlık/ikon/geliştirici adında *best, #1, top, free, new, sale*, emoji, tamamı büyük harf yasak; anahtar kelime yığını ve bağlamsız uygulama/oyun listesi yasak; üçüncü taraf markalar ilişki ima etmeden kullanılmalı. |
| S4 | Kaynaklar? | Play Console Yardım (Metadata, Data safety, User Data politikası), fastlane `supply` metadata yapısı (açık kaynak, MIT), Play Console "Store listing experiments" (ücretsiz A/B testi). |
| S5 | Otomasyon? | Metinler `fastlane/metadata/android/` formatında; Play hesabı açılınca servis hesabı + `fastlane supply` veya Play Developer API ile Hüseyin Bey elle kopyalamadan yüklenebilir. Ekran görüntüleri Wireless ADB `adb exec-out screencap -p` ile otomatik alınabilir. |
| S6 | Değer/Gelir? | Dürüst ve tutarlı listeleme = düşük kaldırma (uninstall) oranı + yüksek puan → Play sıralaması. Kısa açıklamada "No root" ve "telefonuna özel" vurgusu dönüşüm (store listing conversion) hedefidir. Ölçüm: Play Console mağaza ziyaretçisi → yükleme oranı. |
| S7 | Kırmızı çizgiler? | "Boost / Booster / RAM temizleyici / FPS artır / ban garantisi / %100" yok. Listelemede "ban" kelimesi kullanılmıyor (anti-cheat/hile çağrışımıyla incelemeye takılmamak için) — bunun yerine "oyun dosyalarına, OBB'ye ve belleğe dokunmaz" denir. Data Safety beyanı koddaki gerçek davranışla birebir aynı. |
| S8 | Karar matrisi? | Aşağıda başlık seçenekleri. |

### Başlık Seçenekleri (S8)

| Seçenek | EN / TR | Artı | Eksi |
| :--- | :--- | :--- | :--- |
| **A (Tavsiye)** | `FrameSafe: Game Settings Guide` (30) / `FrameSafe: Oyun Ayar Rehberi` (28) | En çok aranan niyetle birebir ("game settings", "oyun ayarları"); dürüst, "rehber" olduğunu söylüyor. | EN tam 30 karakter sınırında. |
| B | `FrameSafe: Game Optimizer` / `FrameSafe: Oyun Optimizasyonu` | "optimizer" aranma hacmi yüksek. | Booster kategorisine benzetilir, sistem müdahalesi beklentisi → hayal kırıklığı & düşük puan riski. |
| C | `FrameSafe` (yalnız marka) | En temiz. | Sıfır keşfedilebilirlik; marka henüz tanınmıyor. |

---

## 2. Ana Mağaza Bilgileri (Play Console → Ana mağaza girişi)

| Alan | EN (`en-US`, varsayılan) | TR (`tr-TR`) |
| :--- | :--- | :--- |
| Uygulama adı (≤30) | `FrameSafe: Game Settings Guide` (30) | `FrameSafe: Oyun Ayar Rehberi` (28) |
| Kısa açıklama (≤80) | `In-game settings matched to your phone. Cooler, steadier play. No root needed.` (78) | `Telefonuna özel oyun içi ayar rehberi. Daha serin, daha stabil oyun. Root yok.` (78) |
| Uzun açıklama (≤4000) | [`full_description.txt`](../fastlane/metadata/android/en-US/full_description.txt) (~2.670) | [`full_description.txt`](../fastlane/metadata/android/tr-TR/full_description.txt) (~2.800) |
| Sürüm notları (≤500) | [`changelogs/2.txt`](../fastlane/metadata/android/en-US/changelogs/2.txt) | [`changelogs/2.txt`](../fastlane/metadata/android/tr-TR/changelogs/2.txt) |

> [!NOTE]
> Varsayılan dil olarak **`en-US`** önerilir (global keşif); `tr-TR` çeviri olarak eklenir. Türkiye'deki kullanıcılar otomatik olarak TR metni görür.

### Uygulama Ayrıntıları
| Alan | Değer |
| :--- | :--- |
| Uygulama / Oyun | **Uygulama** |
| Kategori | **Araçlar (Tools)** *(alternatif: Kişiselleştirme değil — "Araçlar" niyetle en uyumlu)* |
| Etiketler (Tags) | Game settings / Device information / Utilities — Console'da listeden en yakın 3–5 etiket |
| Ücretli / Ücretsiz | Ücretsiz *(bu yalnızca Console ayarı; başlıkta "free" yazılmaz)* |
| Reklam içeriyor mu? | **Hayır** |
| İletişim e-postası | `huseyinyalciinn@gmail.com` |
| Web sitesi | `https://github.com/huseyinyalciinn/FrameSafe` |
| Gizlilik politikası URL'si | `https://github.com/huseyinyalciinn/FrameSafe/blob/master/docs/PRIVACY_POLICY.md` *(repo herkese açık olmalı; ileride GitHub Pages)* |

---

## 3. SEO — Yasaklı Kelimesiz Anahtar Kelime Stratejisi

Google Play'de ayrı bir "keywords" alanı yoktur; sıralama **başlık > kısa açıklama > uzun açıklama** ağırlığıyla doğal metinden okunur. Kural: her ana terim uzun açıklamada **2–4 kez doğal cümle içinde**, asla virgüllü liste halinde değil.

| Öncelik | EN hedef terimler | TR hedef terimler | Yerleşim |
| :-: | :--- | :--- | :--- |
| 1 | game settings, in-game settings | oyun ayarları, oyun içi ayar | Başlık + kısa + uzun |
| 2 | overheating, cooler, temperature | ısınma, serin, sıcaklık | Kısa + uzun |
| 3 | smooth, stable FPS, frame drops | akıcı, stabil FPS, kare düşüşü | Kısa + uzun |
| 4 | battery, battery drain | pil, pil tüketimi | Uzun |
| 5 | chipset, GPU, RAM, refresh rate | işlemci, GPU, RAM, yenileme hızı | Uzun |
| 6 | no root, safe | root yok, güvenli | Kısa + uzun |

### Kullanılmayan (Yasaklı / Riskli) Kelimeler
| Kelime | Neden |
| :--- | :--- |
| best, #1, top, free, new, sale, emoji, TAMAMI BÜYÜK | Play Metadata politikası (başlık/ikon/geliştirici adı) |
| boost, booster, RAM cleaner, speed up, hızlandırıcı, temizleyici | Yanıltıcı iddia + projenin "sahte RAM boost yok" kırmızı çizgisi |
| GFX, unlock 90/120 FPS, lag fix, kasma bitti | Oyun dosyası müdahalesi çağrışımı / doğrulanamayan vaat |
| ban, anti-cheat, hile | Hile aracı çağrışımıyla manuel inceleme riski (topluluk gönderilerinde dikkatli kullanılabilir) |
| garanti, %100, guarantee | Doğrulanamaz mutlak iddia |
| Oyun adlarının başlıkta/ikonda kullanımı | Üçüncü taraf marka / taklit politikası |

> [!WARNING]
> Uzun açıklamadaki desteklenen oyunlar tek bir bağlamlı cümle + "bağlantılı değildir" feragatnamesiyle verildi. İnceleme bunu yine de "marka kullanımı" sayıp reddederse geri dönüş planı: cümleyi türlerle değiştir ("battle royale, MOBA, açık dünya RPG, spor ve arena oyunları") ve oyun listesini uygulama içinde tut.

---

## 4. Grafik Varlıklar Planı

| Varlık | Spesifikasyon | Durum / Kaynak |
| :--- | :--- | :--- |
| Uygulama simgesi | 512×512 PNG (32-bit), ≤1 MB | Mevcut adaptive launcher ikonundan dışa aktarılacak |
| Öne çıkan grafik | 1024×500 JPG/PNG (zorunlu) | Hazırlanacak: OLED koyu zemin + "Telefonuna özel ayar. Dosyalara dokunmadan." sloganı; **oyun logosu/karakter görseli yok** |
| Telefon ekran görüntüleri | 2–8 adet, 9:16, en az 1080×1920 (öne çıkma için ≥4 adet) | Galaxy S10+ Wireless ADB ile alınacak (TR ve EN ayrı set) |

### Ekran Görüntüsü Sırası (her biri üstte kısa başlık bandı)
1. **Oyunlarım** — "Telefonunu tanır, oyunlarını bulur" / "Knows your phone, finds your games"
2. **Ayar Reçetesi + Konfor Modu** — "Oyunun kendi menüsünde adım adım" / "Step by step in the game's own menu"
3. **Neden bu ayar?** satırları yakın plan — "Her ayarın bir nedeni var" / "Every setting explained"
4. **Oyun Öncesi Kontrol** — "Maça girmeden sıcaklığı kontrol et" / "Check heat before the match"
5. **Topluluk Deneyimi kartı** — "Aynı işlemcili oyuncular ne diyor?" / "What players with your chip say"
6. **Cihaz Sağlığı** — "Gerçek donanım, gerçek sıcaklık" / "Real hardware, real temperature"
7. **Ayarlar / Şeffaflık** — "Reklam yok. Dosyalara dokunmaz." / "No ads. No game file access."

> [!IMPORTANT]
> Ekran görüntülerinde yalnızca FrameSafe arayüzü yer almalı; oyunların kendi ekranları, logoları veya karakter görselleri kullanılmamalı (telif/taklit politikası). Bildirim çubuğunda kişisel bildirim görünmemeli (`adb shell settings put global sysui_demo_allowed 1` demo modu önerilir).

---

## 5. Diğer Play Console Beyanları

| Bölüm | Cevap |
| :--- | :--- |
| Uygulama erişimi | Tüm işlevler kısıtlamasız (giriş yok) |
| Reklamlar | Hayır |
| İçerik derecelendirmesi (IARC) | Kategori: *Yardımcı program / Üretkenlik / İletişim / Diğer*. Şiddet, cinsellik, kumar, kullanıcı etkileşimi (sohbet) yok → beklenen: **PEGI 3 / Herkes** |
| Hedef kitle ve içerik | **13+** yaş grupları (13–15, 16–17, 18+). 13 yaş altı seçilmez → Aileler politikası kapsamı dışı |
| Haber uygulaması | Hayır |
| COVID-19 / Sağlık / Finans / Devlet | Hayır |
| Veri güvenliği | Bkz. [`DATA_SAFETY.md`](DATA_SAFETY.md) |
| Reklam kimliği (AD_ID) | Kullanılmıyor (manifestte yok) |
| Hassas izinler | Yok. `ACCESS_NOTIFICATION_POLICY` normal izin; `QUERY_ALL_PACKAGES` yok |

---

## 6. Yayına Çıkış Kontrol Listesi

- [x] TR/EN başlık, kısa/uzun açıklama, sürüm notu (limit ve yasaklı kelime taraması geçti)
- [x] Data Safety form cevapları ([`DATA_SAFETY.md`](DATA_SAFETY.md))
- [x] Gizlilik politikası metni EN + TR ([`PRIVACY_POLICY.md`](PRIVACY_POLICY.md))
- [ ] **Uygulama içi gizlilik politikası bağlantısı** (User Data politikası: politika hem Console'da hem uygulama içinde olmalı) → `SettingsScreen`'e link
- [x] *(v0.2.1)* Ayarlar'a uygulama içi Gizlilik Politikası bağlantısı eklendi
- [x] *(v0.2.1)* Oy kartındaki "Kişisel veri toplanmaz / Zero personal data collected" ifadesini Data Safety ile tutarlı hale getir (öneri: "Anonim · Üyeliksiz · Kimlik ve konum yok" / "Anonymous · No account · No name, email or location")
- [ ] Repo herkese açık mı ve `docs/PRIVACY_POLICY.md` linki tarayıcıda giriş yapmadan açılıyor mu doğrula
- [ ] 512 px ikon, 1024×500 öne çıkan grafik, 7 ekran görüntüsü (TR + EN)
- [ ] **Google Play geliştirici hesabı (~\$25 tek seferlik) — Hüseyin Bey onayı gerekli**
- [ ] Kapalı test: 13 Kasım 2023 sonrası açılan kişisel hesaplarda **en az 12 test kullanıcısı × kesintisiz 14 gün** şartı (hedef 15–20 kişi tampon)
- [ ] 14 gün sonunda Console'dan "Üretime erişim başvurusu" anketini doldur
