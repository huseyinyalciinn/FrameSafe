# Geliştirme & Araştırma Defteri — MobileGameOptimizer (RESEARCH & DEV)

## İncelenecek Teknik & Ürün Başlıkları
1. **Cihaz & SoC Algılama (Android):** `Build.MANUFACTURER`, `Build.MODEL`, `Build.SOC_MODEL` (Android 12+), `ActivityManager.MemoryInfo` (RAM), `Display.Mode` (Hz), `PowerManager.getCurrentThermalStatus()` ile güvenilir donanım profilleme.
2. **SoC Performans Katmanları (Tier Sistemi):** Binlerce telefon modelini tek tek elle girmek yerine işlemci/GPU katmanına (`Tier S / A / B / C / D`) ve RAM + soğutma karakteristiğine göre akıllı ayar profili üretme + popüler modeller için `deviceOverrides` kalibrasyonu.
3. **Oyun İçi Ayar Reçetesi UX:** Kullanıcının seçtiği oyun için adım adım görsel ayar kartı ("Grafik: Akıcı · Kare Hızı: Aşırı · Gölge: Kapalı · Anti-Aliasing: 2x · Parlaklık %70") + tek dokunuşla "Oyun Öncesi Hazırlık" (DND aç, pil/sıcaklık kontrolü, oyunu başlat).
4. **Topluluk Sosyal Kanıtı (`v0.2.0`):** Aynı telefon + aynı oyunda kullanıcıların "Bende akıcı çalıştı / Isındı" geri bildirimiyle profillerin zamanla kendi kendini iyileştirmesi.

## 2026-12-07 — Doğrulanan API ve Şema Notları
- **Headless GPU Sorgusu:** `SurfaceView` olmadan `EGL14` ile `1x1` `EGL_PBUFFER_BIT` yüzeyi açıp `GLES20.glGetString(GLES20.GL_RENDERER)` okumak, Android 8–16 aralığında NDK/C++ derlemesi gerektirmeden Adreno/Mali/PowerVR/Xclipse modelini güvenle verir.
- **3 Katmanlı Çözümleme Sırası:** `deviceOverrides` (özel cihaz istisnaları) → `socCatalog` (Tier S/A/B/C/D) → Runtime kısıtları (RAM < 4.5 GB doku düşürme, Panel Hz FPS tavanı, Sıcaklık ≥ 39°C uyarısı).
- **Detaylı Çıktılar:** `docs/TECH_FEASIBILITY.md` ve `docs/PRD.md`.

## 2026-12-15 — v0.2.0 Topluluk Oylaması & Release AAB Mimari Kararı
- **Seçilen Backend (Cloudflare Workers + D1 + Edge Cache):** Supabase Free'deki 7 gün inaktivite uyku (auto-pause) riski ve Firebase Spark'taki 50B/gün okuma limiti + 4–5 MB SDK/FID yükü nedeniyle Cloudflare Workers + D1 (`framesafe_votes_db`) seçildi; canlı uç nokta `https://framesafe-api.huseyinyalciinn.workers.dev`.
- **Gizlilik Odaklı Tekilleştirme & Dürüst İstatistik:** Kişisel/kalıcı cihaz kimliği olmadan yerel `DataStore` tuzuyla üretilen `SHA-256(localSalt|profileId|socKey)` anahtarı ile `UPSERT` yapılır (`STABLE` ↔ `HEATED` değişiminde çift sayım olmaz); `n < 3` iken yüzde gösterilmez, `n ≥ 5` ve `≥ %40` ısınma bildiriminde topluluk termal uyarısı açılır.
- **Release İmzalama & R8 Doğrulama:** `docs/RELEASE_SIGNING.md` (PKCS12 RSA 4096-bit Upload Keystore, `keystore.properties` + CI Secrets, `mapping.txt` ve `bundletool` split APK doğrulaması).

## 2026-12-16 — Play Store Listeleme, Data Safety & Lansman Araştırması
- **Play Metadata Kuralları:** Başlık ≤30, kısa açıklama ≤80, uzun açıklama ≤4000, sürüm notu ≤500 karakter. Başlık/ikon/geliştirici adında *best, #1, top, free, new, sale, download*, emoji, tekrarlı noktalama ve TAMAMI BÜYÜK yasak; uzun açıklamada bağlamsız anahtar kelime/uygulama listesi "keyword spam" sayılır. Play'de ayrı keyword alanı yok: ağırlık başlık > kısa > uzun açıklama.
- **Seçilen Başlık:** `FrameSafe: Game Settings Guide` / `FrameSafe: Oyun Ayar Rehberi` — "optimizer/booster" yerine "settings guide": aranma niyetiyle örtüşür, sistem müdahalesi beklentisi yaratmaz (düşük uninstall/1 yıldız riski).
- **Data Safety Tanımları:** Google takma adlı (pseudonymous) ve hash'lenmiş tanımlayıcıları anonim saymaz → beyan zorunlu. "Ephemeral" istisnası yalnızca RAM'de anlık işlenip saklanmayan veri içindir (D1'e yazılan saatlik IP hash'i bu istisnaya girmez). Hizmet sağlayıcıya (Cloudflare) aktarım "paylaşım" sayılmaz. Hesap oluşturma yoksa hesap silme zorunluluğu yok.
- **Gizlilik Politikası Konumu:** User Data politikası gereği hem Console alanında hem uygulama içinde olmalı; herkese açık, giriş gerektirmeyen, PDF olmayan URL (GitHub `blob` sayfası yeterli, ileride GitHub Pages).
- **Kapalı Test Şartı:** 13 Kasım 2023 sonrası kişisel hesaplar → **12 tester × kesintisiz 14 gün** (Aralık 2024'te 20'den 12'ye indi); testerlar opt-in linkinden katılıp yüklemeli, sayaç 12'nin altına düşerse süre bozulabilir; Google etkileşimi de değerlendirir. Ücretli tester servisleri yapay etkileşim nedeniyle red riski taşır.
- **Otomasyon Yolu:** `fastlane/metadata/android/<locale>/` yapısı → Play hesabı açılınca servis hesabı + `fastlane supply` (MIT) veya Play Developer API ile metin/görsel yükleme elle kopyalamadan yapılabilir; Play Console "Store listing experiments" ücretsiz A/B testi.

---

## 2026-12-16 — P2.5 Global Ürün Kimliği: İsim + ASO/SEO + Pazar & Dil Dalgası EAÜ 8 Boyutlu Ön Araştırması

> **Durum:** Karar Kapısı (`Decision Gate`) — Hüseyin Bey onayı bekleniyor. Onay alınmadan ürün adı, `strings.xml`, `fastlane/` veya repo adı değiştirilmez.

### 1. EAÜ 8 Boyut Özeti
- **S1 — Olay & Problem:** Gelişmekte olan sıcak iklimli Android pazarlarında (%84–%94 Android payı; Xiaomi/Redmi, Poco, Realme, Infinix, Tecno, Samsung A/M serisi) oyuncular termal kısılma (throttling) ve kare düşüşü yaşıyor. Arama motorlarında ve Play Store'da sahte "90 FPS Booster / Lag Fix" çöplüğü arasında güvenilir, ban riski taşımayan rehber arayan oyuncunun markayı **kolay yazması**, **Google + Play aramasında ilk sırada bulması** ve **kendi yerel dilinde "oyun ayar rehberi" niyetiyle eşleşmesi** gerekiyor.
- **S2 — Rakipler & Pazar Boşluğu:**
  1. *GFX Tool / Game Booster 4x Faster türevleri:* Başlıkta *Booster, Lag Fix, 90/120 FPS Unlock*; yorumlarda ban, çalışmama ve tam ekran reklam şikayeti.
  2. *OEM Araçları (Samsung Game Booster, Xiaomi Game Turbo):* Cihaz üreticisine kilitli; oyunun kendi grafik/gölge/AA menüsü için reçete vermiyor.
  3. *Donanım/FPS İzleyiciler (DevCheck, FPS Meter):* Sadece ölçüm yapıyor, cihaza göre ayar önermiyor.
  - **Boşluk:** Sıfır reklamlı, dosyalara dokunmayan, işlemciye özel ve topluluk onaylı global **"Game Settings Guide" (Oyun Ayar Rehberi)** referans markası.
- **S3 — 2026 Güncel Profesyonel Yöntem:**
  - `applicationId` (`com.huseyindev.framesafe`) kullanıcıya görünmez; değiştirilmesine gerek yoktur (paket yapısı, R8 kuralları ve imzalı keystore korunur).
  - Görünür marka kimliği **`<Kısa Marka>: <Yerel Anahtar Kelime>` (≤30 karakter)** kalıbıyla kurgulanır.
  - Lokalizasyon iki aşamalı yürütülür: **Dalga 1** yalnızca `fastlane/metadata/android/<locale>/` mağaza listeleme çevirileri (%15–%50 mağaza dönüşüm artışı + hangi ülkenin organik trafik getirdiğini sıfır APK şişmesiyle doğrulama) → **Dalga 2** dönüşümü kanıtlanan dillerde uygulama içi `strings.xml` + geriye uyumlu çok dilli `profiles_v1.json` + bölgesel oyun paket kimlikleri (`<queries>`).
- **S4 — Kaynaklar, Veri Tabanları & Açık Kaynak Araçlar:**
  - Marka/Mağaza: USPTO TSDR, EUIPO eSearch Plus / TMview, TÜRKPATENT Marka Araştırma, Google Play Web & SERP.
  - ASO/Otomasyon: `fastlane supply` (MIT, resmi Play locale kodları), Google Play Console *Custom Store Listings* (50'ye kadar ülke/niyet bazlı özel mağaza sayfası, ücretsiz) ve *Store Listing Experiments* (ücretsiz A/B testi).
  - Web SEO: GitHub Pages ($0 statik barındırma), Google Search `MobileApplication` (`SoftwareApplication` alt tipi) JSON-LD yapısal verisi, karşılıklı `hreflang` + `sitemap.xml`, Google Rich Results Test & Search Console.
- **S5 — Hüseyin Bey'i Uğraştırmadan Otomasyon:**
  1. Tek komutla `fastlane` dizinlerindeki tüm dillerde **karakter sınırı (30/80/4000) + yasaklı kelime (`boost`, `lag fix`, `ban`, `free`, `#1`, `GFX`) CI denetimi**.
  2. GitHub Actions ile `profiles_v1.json` (62 SoC × 10 oyun) verisinden GitHub Pages üzerinde statik **"İşlemci/Telefon × Oyun Ayar Rehberi"** SEO sayfalarının otomatik üretilmesi (her katalog güncellemesinde sıfır manuel çabayla uzun kuyruk Google aramalarını yakalama).
  3. Play Console API bağlandığında tüm dil metinlerinin tek komutla yüklenmesi.
- **S6 — Ölçülebilir Değer & Gelir Etkisi:**
  - Kısa, çakışmasız marka adı → reklam videolarını (5 sn / 10 sn) izleyip Google veya Play'de ismi aratan kullanıcının %100 oranında doğrudan bizim sayfaya düşmesi (marka kaçışı = %0).
  - Yerel dilde mağaza başlığı + kısa açıklama → gelişmekte olan 7 ana bölgede organik arama indeksi ve mağaza sayfası yükleme dönüşümünde (CVR) %15–%50 artış, ücretli reklamlarda daha düşük CPI.
- **S7 — Seçim Kriterleri & Kırmızı Çizgiler:**
  - İsimde ve başlıkta *Booster, Lag Fix, FPS Boost, Unlock 90 FPS, RAM Cleaner, ban, %100, best, free* **kesinlikle yasak**.
  - Her dilde kolay yazım (sessiz harf tuzağı minimum), ≤7–9 harf (30 karakterlik başlıkta yerel anahtar kelimeye 19–22 karakter alan bırakma), Play Store'da sıfır uygulama çakışması, Nice Sınıf 9/41/42 oyun/mobil yazılım marka çakışmasızlığı ve ücretsiz GitHub Pages + uygun fiyatlı `.app`/`.com` alan adı yolu.

---

### 2. İsim Adayları: Mağaza, Google SERP, Marka (USPTO / EUIPO / TÜRKPATENT) ve Domain Taraması

#### Elenen Ön Adaylar (Tarama Bulgusu ile)
- **`PlayFit`** (`STATE.md` eski alternatifi): Play Store'da 3+ aktif uygulama (*PLAYFIT IoT Wearables* akıllı saat, *PlayFit* fitness, *Play Fit EVO*) ve Sınıf 9/41/25 global marka tescilleri var → **Elendi**.
- **`FrameFit`**: Play Store'da 4 aktif uygulama (*FrameFit: AI Photo Editor*, *Picture Planner*, *Smart Scope Planner*, *Admetec FrameFit*) + UK marka (`UK00004467521`) → **Elendi**.
- **`CoolFrame`**: USPTO tescilli marka (`COOLFRAMES.COM` #5935954) + `coolframes.app` video aracı → **Elendi**.
- **`Framio` / `FramePal` / `FrameCalm` / `PlayCalm` / `PlayTune` / `SpecFit` / `TuneFPS`**: Sırasıyla Play Store EXIF uygulaması + Adobe `Frame.io`, `framepal.ai` (Premiere Pro eklentisi), Microsoft Store Windows aracı (`Framecalm`), Singapur oyun stüdyosu (`PlayCalm Pte. Ltd.`), müzik çalar uygulamaları + *PLAY TONE* markası, Play/Microsoft Store `SPECFIT` ve `tunefps.com` PC servisi nedeniyle → **Elendi**.

#### Finale Kalan Temiz Adayların Karşılaştırma Tablosu

| Kriter | **Seçenek A: `FpsPal`** *(Tavsiye)* | **Seçenek B: `FrameSafe`** *(Mevcut)* | **Seçenek C: `CoolFPS`** *(Alternatif)* | *(Ek Tarama Notu: `ChipFit`)* |
| :--- | :--- | :--- | :--- | :--- |
| **Harf / Hece & Yazım** | **6 harf** (`FPS` + `Pal`), sıfır sessiz harf; tüm dillerde tek yazım | **9 harf** (`Frame` + `Safe`), İngilizce bilmeyenlerde sessiz `-e` (`framsafe`) riski | **7 harf** (`Cool` + `FPS`), çok basit ve evrensel | **7 harf** (`Chip` + `Fit`), basit yazım |
| **Anlam & Ton** | "FPS Arkadaşın / Rehberin" — samimi, dürüst rehber, sıfır "hile/booster" çağrışımı | "Güvenli Kare Hızı" — güven ve stabilite vurgusu | "Serin Telefon + Akıcı FPS" — doğrudan fayda vurgusu | "İşlemcine Uyan Ayar" — teknik doğruluk yüksek |
| **Play Store Çakışması** | **Sıfır** (`FpsPal` adında uygulama yok) | **Sıfır** (`FrameSafe` adında uygulama yok; en yakın `MySafeFrame`) | **Sıfır** (`CoolFPS` adında uygulama yok) | **Sıfır tam eşleşme** (fakat `ChopFit`, `ChiFit`, `CepFit` fonetik yakın; yazım düzeltme riski) |
| **Google Web SERP** | **%100 Boş** — yayında tek başına 1. sırayı alır | **Kalabalık (4 oyun-dışı marka):** *FrameSAFE®* (ABD inşaat güvenliği), *Protect FrameSafe FR* (membran), *e-con FrameSafe* (kamera), gözlük projesi | Marka olarak boş; ancak Google aramayı bazen `"cool fps [games]"` (nişancı oyunları) olarak bölebilir | Boş; `ChopFit` düzeltmesi çıkabilir |
| **USPTO / EUIPO / TÜRKPATENT** | **Temiz** (3 ofiste de aktif tescil/başvuru kaydı yok) | **TÜRKPATENT/EUIPO yazılım temiz**; **USPTO `#98763630`** mıknatıslı gözlük (Sınıf 9 optik alt kırılımı) + ABD inşaat *FrameSAFE®* | **Temiz** (3 ofiste de aktif tescil/başvuru kaydı yok) | **Temiz** (3 ofiste de aktif tescil yok) |
| **Alan Adı (`.app` / `.com`)** | `fpspal.app` ve `fpspal.com` üzerinde aktif site yok (boş/uygun) | `framesafe.app` ve `framesafe.com` üzerinde aktif site yok (`github.io/FrameSafe` hazır) | `coolfps.app` ve `coolfps.com` üzerinde aktif site yok | `chipfit.app` boş; `chipfit.com` aftermarket portföyünde listelenmiş |
| **30 Kr Başlık Payı** | **`FpsPal: ` = 8 kr → 22 kr boş alan** (11 dilin tamamında tam kalıp sığar) | **`FrameSafe: ` = 11 kr → 19 kr boş alan** (ID ve AR'de kelime kısaltma gerekir) | **`CoolFPS: ` = 9 kr → 21 kr boş alan** (11 dilde rahat sığar) | **`ChipFit: ` = 9 kr → 21 kr boş alan** (fakat genç oyuncuda "oyun" çağrışımı zayıf) |
| **Geçiş Maliyeti** | ~45 dk metin/UI etiketi güncellemesi (`applicationId` değişmez) | **0 dk** (tüm kod, AAB ve TR/EN metinler hazır) | ~45 dk metin/UI etiketi güncellemesi (`applicationId` değişmez) | ~45 dk güncelleme |

---

### 3. `<Marka>: <Anahtar Kelime>` Başlık Kalıbı (11 Dil × ≤30 Karakter Doğrulaması)

Kırmızı çizgiye %100 uyumlu (*Booster, Lag Fix, FPS Boost, ban* içermeyen), yerel oyuncuların gerçek arama niyetine dayalı başlık matrisi:

| Pazar / Fastlane Kodu | `FpsPal` (≤30 kr) | `FrameSafe` (≤30 kr) | `CoolFPS` (≤30 kr) | Anahtar Yerel Terimler (Kısa/Uzun Açıklama) |
| :--- | :--- | :--- | :--- | :--- |
| **Global / ABD (`en-US`)** | `FpsPal: Game Settings Guide` (27) | `FrameSafe: Game Settings Guide` (30) | `CoolFPS: Game Settings Guide` (28) | in-game settings, overheating, stable FPS, no root |
| **Türkiye (`tr-TR`)** | `FpsPal: Oyun Ayar Rehberi` (25) | `FrameSafe: Oyun Ayar Rehberi` (28) | `CoolFPS: Oyun Ayar Rehberi` (26) | oyun içi ayar, ısınma, stabil FPS, root yok |
| **Endonezya (`id`)** | `FpsPal: Panduan Setting Game` (28) | `FrameSafe: Setelan Grafik Game` (30) | `CoolFPS: Panduan Setting Game` (29) | setting grafik game, hp cepat panas, FPS stabil, tanpa root |
| **Brezilya (`pt-BR`)** | `FpsPal: Guia Ajustes de Jogos` (29) | `FrameSafe: Ajustes para Jogos` (29) | `CoolFPS: Ajustes para Jogos` (27) | configurações gráficas, celular esquentando, FPS estável, sem root |
| **LATAM (`es-419`)** | `FpsPal: Guía Ajustes de Juegos` (30) | `FrameSafe: Ajustes de Juegos` (28) | `CoolFPS: Ajustes para Juegos` (28) | ajustes gráficos, calentamiento, FPS estables, sin root |
| **Hindistan (`hi-IN`)** | `FpsPal: गेम सेटिंग्स गाइड` (25) | `FrameSafe: गेम सेटिंग्स गाइड` (28) | `CoolFPS: गेम सेटिंग्स गाइड` (26) | गेम ग्राफ़िक्स सेटिंग्स, फ़ोन गर्म होना (phone heating), स्थिर FPS |
| **Filipinler (`fil`)** | `FpsPal: Gabay sa Game Settings` (30) | `FrameSafe: Game Settings Gabay` (30) | `CoolFPS: Game Settings Gabay` (28) | tamang settings ng laro, umiinit na phone, stable FPS, walang root |
| **Vietnam (`vi`)** | `FpsPal: Cài Đặt Đồ Họa Game` (27) | `FrameSafe: Cài Đặt Đồ Họa Game` (30) | `CoolFPS: Cài Đặt Đồ Họa Game` (28) | hướng dẫn cài đặt game, giảm nóng máy, FPS ổn định, không cần root |
| **Tayland (`th`)** | `FpsPal: คู่มือตั้งค่าเกม` (24) | `FrameSafe: คู่มือตั้งค่าเกม` (27) | `CoolFPS: คู่มือตั้งค่าเกม` (25) | ตั้งค่ากราฟิกเกม, ลดเครื่องร้อน, เฟรมเรตนิ่ง, ไม่ต้องรูท |
| **MENA (`ar`)** | `FpsPal: دليل إعدادات الألعاب` (28) | `FrameSafe: إعدادات الألعاب` (26) | `CoolFPS: دليل إعدادات الألعاب` (29) | إعدادات رسوميات الألعاب, حرارة الهاتف, استقرار الفريمات, بدون روت |
| **Rusya / BDT (`ru-RU`)** | `FpsPal: Настройки графики игр` (29) | `FrameSafe: Настройки для игр` (28) | `CoolFPS: Настройки графики игр` (30) | настройки графики в играх, нагрев телефона, стабильный FPS, без рут |

> **Hindistan Ek Notu (`en-IN`):** Hintli oyuncuların büyük bölümü Play Store'da İngilizce arama yaptığı için Play Console *Custom Store Listing* veya `en-IN` çevirisiyle Hindistan'a özel açıklamada (marka ihlali yapmadan feragatnameli) orta/giriş seviye işlemci ve sıcak hava vurgusu öne çıkarılır.

---

### 4. Öncelikli Pazarlar, Bölgesel Paket Kimliği (`<queries>`) Bulgusu ve Dil Dalgası Sırası

#### A. Pazar Öncelik Sırası ve Kritik Teknik Bulgular
1. **Dalga 1A — Çekirdek Hacim + Termal İhtiyaç Pazarları:**
   - **Endonezya (`id`, ~%90 Android, 140M+ oyuncu):** MLBB, Free Fire ve PUBG kalesi; tropikal iklim + `Helio G85/G99` ve `SD 680/685` yoğunluğu nedeniyle "telefon ısınması" en yakıcı sorun.
   - **Hindistan (`en-IN` + `hi-IN`, ~%94 Android, 400M+ oyuncu):** Dünyanın #1 mobil oyun indirme hacmi. **Kritik Teknik Bulgu:** Hindistan'da PUBG Mobile global paketi (`com.tencent.ig`) yerine **BGMI (`com.pubg.imobile`)** kullanılır; aynı ayar menüsüne sahiptir.
   - **Brezilya (`pt-BR`, ~%84 Android, 90M+ oyuncu) & İspanyolca LATAM (`es-419`, 18+ ülke):** Yüksek iPhone vergileri nedeniyle orta segment Android (Motorola, Samsung A, Xiaomi) hakimiyeti; Free Fire, Brawl Stars, Roblox, EA FC, CoDM çok güçlü ve Hindistan'a kıyasla reklam/Pro dönüşüm geliri daha dengeli.
2. **Dalga 1B — Yüksek Etkileşimli İkinci Kuşak:**
   - **Filipinler (`fil` + `en`, ~%90 Android):** MLBB ve CoDM kalesi. **Kritik Teknik Bulgu:** Filipinler, Endonezya ve Tayland'da CoDM, **Garena (`com.garena.game.codm`)** paketiyle çalışır!
   - **Vietnam (`vi`, ~%87 Android) & Tayland (`th`, ~%89 Android):** **Kritik Teknik Bulgu:** Vietnam'da yerel yayıncı yasası gereği PUBG Mobile `com.vng.pubgmobile`, CoDM `com.vng.codmvn`, Wild Rift `com.riotgames.league.wildriftvn` paket adlarını kullanır.
   - **MENA (`ar`, ~%75–85 Android):** Mısır/Kuzey Afrika dev indirme hacmi + Körfez (KSA/BAE) çok yüksek ARPU. Mağaza listelemesi hemen açılabilir; uygulama içi UI ise RTL (sağdan sola) testinden sonra açılmalıdır.
   - **Rusya & BDT (`ru-RU`, ~%86 Android):** Xiaomi/Tecno/Infinix payı çok yüksek. **2025–2026 Play Kısıtı:** Google Play Rusya'da **ücretsiz uygulamaların indirilmesine ve güncellenmesine açıktır**, ancak Rusya içi ücretli satış/abonelik (Play Billing) ve Google Ads kapalıdır → yalnızca **ücretsiz organik ASO büyüme pazarı** olarak konumlandırılmalıdır.

#### B. Üç Aşamalı Dil Dalgası ve Çok Dilli `profiles_v1.json` Şeması
1. **Dalga 1 — Yalnızca Mağaza Listelemesi (`fastlane/metadata/android/`):**
   - `id`, `pt-BR`, `es-419`, `hi-IN` (+ `en-IN`), ardından `fil`, `vi`, `th`, `ar`, `ru-RU`.
   - **Maliyet & Risk:** `0 KB` APK artışı, sıfır kod değişikliği. Uygulama içi henüz TR/EN olduğu için yerel uzun açıklamanın sonuna 1 satırlık dürüst bilgilendirme eklenir (*"Uygulama içi arayüz şu an İngilizce/Türkçedir; yerel dil desteği yakında eklenecektir"* — yanıltıcı beklenti kaynaklı 1 yıldız yorumları önler).
2. **Dalga 2 — Bölgesel Oyun Paketleri (`<queries>`) + Uygulama İçi UI (`strings.xml`):**
   - `AndroidManifest.xml` `<queries>` ve `profiles_v1.json` `packageNames` listesine `com.pubg.imobile` (BGMI), `com.garena.game.codm` (Garena CoDM), `com.vng.pubgmobile`, `com.vng.codmvn`, `com.riotgames.league.wildriftvn` eklenir (`QUERY_ALL_PACKAGES` hâlâ gerekmez!).
   - Play Console mağaza dönüşüm verisinde öne çıkan ilk 3–4 Latin alfabesi dilde (`values-in`/`values-id`, `values-pt-rBR`, `values-es`, `values-vi`) 107 anahtarlık `strings.xml` eklenir (~5 KB/dil).
   - *Not:* Android kaynak sisteminde Endonezce eski `in` ve modern `id` koduyla eşleşebildiği için `res/values-in/` (AGP uyumluluğu) + `locales_config.xml` içinde `id` eşleşmesi birim testiyle doğrulanacaktır.
3. **Dalga 3 — Çok Dilli Katalog Şeması (`profiles_v1.json`) & RTL (`ar`):**
   - **Geriye %100 Uyumlu `LocalizedText` Mimarisi:** Mevcut `data class LocalizedText(val tr: String, val en: String)` yapısı, özel `KSerializer` ile `Map<String, String>` tabanlı yapıya geçirilir (`{"tr": "...", "en": "...", "id": "...", "pt-BR": "...", "es": "..."}`). Mevcut `v0.2.1` istemcilerinde `Json { ignoreUnknownKeys = true }` açık olduğu için Cloudflare Worker'dan yeni diller eklendiğinde eski uygulama sürümleri çökmeden `en`/`tr` okumaya devam eder! Çözümleme zinciri: `tam eşleşme ("pt-br") → kök dil ("pt") → "en" → "tr"`.
   - **Oyuncu Jargonu Kuralı:** `setting.label` ve `setting.value` alanları asla kör makine çevirisiyle yazılmaz; oyunun o dildeki **gerçek oyun içi menü karşılığı** (veya yerel oyuncular İngilizce menü kullanıyorsa `"Halus (Smooth)"` çift gösterimi) kullanılır.
   - **RTL (`ar`) Kalite Kapısı:** `AndroidManifest.xml`'de `android:supportsRtl="true"` zaten aktif; uygulama içi Arapça açılmadan önce Compose ikonlarında `Icons.AutoMirrored` kontrolü ve `39.0°C` / `60 FPS` / `7.2 GB RAM` gibi teknik çiplerin LTR (`\u200E` veya `CompositionLocal` yön koruması) bozulmazlığı Galaxy S10+ üzerinde doğrulanır.

---

### 5. GitHub Pages Landing Sayfası & Teknik SEO Planı (`$0` Altyapı)

1. **URL & Barındırma Yapısı:**
   - Başlangıç ($0): `https://huseyinyalciinn.github.io/<Marka>/` (veya repo adı korunursa `/FrameSafe/`).
   - Kalıcı Gizlilik Politikası URL'si: `.../privacy/` (Play Console ve uygulama içi `SettingsScreen` linki ham GitHub `blob/master` yerine bu temiz, hızlı HTML sayfasına taşınır).
   - İsteğe bağlı (Hüseyin Bey bütçe onayıyla ~$12–14/yıl): `<marka>.app` (Google HSTS güvenli uygulama uzantısı) veya `<marka>.com`.
2. **Çok Dilli Dizin & Karşılıklı `hreflang`:**
   - Kök `/` (`en` + `x-default`), `/tr/`, `/id/`, `/pt-br/`, `/es/`, `/hi/`, `/fil/`, `/vi/`, `/th/`, `/ar/` (`<html lang="ar" dir="rtl">`), `/ru/`.
   - Her sayfanın `<head>` etiketinde kendi tam URL'sine `rel="canonical"` ve tüm dil varyantlarına + `x-default`'a tam nitelikli (`https://...`) karşılıklı `rel="alternate" hreflang="..."` bağlantıları bulunur.
3. **`schema.org` Yapısal Veri (`MobileApplication` JSON-LD):**
   - Her dil sayfasında o sayfanın diliyle eşleşen JSON-LD:
     - `@type`: `"MobileApplication"` (`SoftwareApplication` alt tipi)
     - `operatingSystem`: `"Android 8.0+"`
     - `applicationCategory`: `"UtilitiesApplication"`
     - `offers`: `{ "@type": "Offer", "price": "0", "priceCurrency": "USD" }` *(Google Zengin Sonuçlar için ücretsiz uygulamada `price: "0"` zorunludur)*
     - `installUrl`: UTM'li Google Play bağlantısı (`utm_source=web&utm_medium=landing&utm_campaign=seo`)
     - **Kırmızı Çizgi:** Gerçek Play Store puanları oluşmadan `aggregateRating` alanı **eklenmez** (sahte yıldız işaretlemesi Google manuel spam cezası sebebidir).
4. **`sitemap.xml`, `robots.txt` & Programatik SEO Otomasyonu:**
   - Tüm dil sayfalarını ve `xhtml:link` dil eşleşmelerini içeren `sitemap.xml` + `robots.txt` yayınlanıp Google Search Console'a kaydedilir; yayın öncesi Google *Rich Results Test* ile sıfır hata doğrulanır.
   - Faz 2 SEO Çarpanı: `profiles_v1.json`'daki SoC katmanlarından otomatik statik donanım rehber sayfaları üretilerek *"Snapdragon 685 / Helio G99 overheating game settings"* gibi uzun kuyruk Google aramaları organik olarak Play Store sayfasına yönlendirilir.

---

## 2026-12-16 — P2.5 Karar Kaydı: `FpsPal` + Dalga 1A + GitHub Pages (Uygulandı)
- **Kilitlenen karar:** Marka `FpsPal` (Seçenek A). Paket kimliği `com.huseyindev.framesafe` değişmez (Play'de paket kimliği kalıcıdır; görünen ad serbestçe değişebilir).
- **Başlık sapması:** Araştırma matrisindeki `pt-BR` "Guia Ajustes de Jogos" ve `es-419` "Guía Ajustes de Juegos" edat eksik (yerel kullanıcıya makine çevirisi gibi görünür). Doğal ve aynı anahtar kelimeli `Ajustes para Jogos/Juegos` seçildi; "guia/guía" uzun açıklama ve web başlığında kullanılıyor. İleride Play "Store listing experiments" ile A/B test edilebilir.
- **Bölgesel paketler:** Katalogda ayrı oyun olarak değil, aynı oyunun `packageNames` listesine eklendi (aynı ayar menüsü → aynı reçete; 150 profil sayısı korunur). Global paket ilk sırada: hiçbiri yüklü değilse Play Store yedek linki global sürüme gider.
- **JSON-LD notu:** `MobileApplication` işaretlemesi geçerli, ancak Google'ın yazılım uygulaması zengin sonucu genelde `aggregateRating`/`review` ister; gerçek Play puanları oluşmadan bu alan **eklenmez** (sahte işaretleme cezası). Bugünkü değer: marka varlığı (entity) + hreflang ile doğru dil sayfası.
- **Site mimarisi:** Tek kaynak üretici (`tools/build_site.mjs`) + CI'da `--check` (elle düzenlenen HTML ile kaynak arasında sapma olmaz); gizlilik sayfası `docs/PRIVACY_POLICY.md`'den üretilir → tek metin, iki çıktı.

## 2026-12-16 — Play Store Görsel Paketi (EAÜ 8 Boyutlu Araştırma & Spesifikasyonlar)
- **Google Play 2026 Teknik Limitleri:**
  - **Uygulama İkonu:** `512×512 px`, **32-bit RGBA PNG**, tam kare (önceden yuvarlatma/gölge yasak — Play maskeyi otomatik uygular), ≤ `1 MB`, ana sembol merkezi **%61–66 güvenli daire** içinde (`ic_launcher` ile birebir hizalı).
  - **Öne Çıkan Grafik:** `1024×500 px`, **24-bit RGB PNG (alpha yasak)**, ≤ `15 MB`, kenarlardan ≥ `50 px` güvenli alan ve merkez `(512, 250)` etrafında `160×160 px` video play butonu boşluğu.
  - **Telefon Ekran Görüntüleri:** `1080×1920 px` (`9:16`, ≤ `2:1` sınırı; ham `1080×2280` `2.11:1` olduğu için doğrudan yüklenmemeli), **24-bit RGB PNG (alpha yasak)**, ≤ `8 MB`, üstte thumbnail'de okunan 4–6 kelimelik yüksek kontrast başlık + gerçek UI.
- **Kazanan $0 Otomasyon Mimarisi:** `tools/build_store_assets.mjs` (`Node.js + HTML/CSS/SVG + Chrome/Edge headless + ffmpeg/ffprobe`) → doğrudan `fastlane/metadata/android/{en-US,tr-TR}/images/` yapısına 18 doğrulanmış PNG üretir ve gelecek dil dalgaları (Dalga 1A/1B) için tek sözlükten saniyeler içinde çoğaltılabilir.

---

## 2026-12-18 — v0.3.0 Canlı Rakip `.mp4` Saha Analizi, 10x Günlük Oyun Giriş Çarkı & Win-Win Gelir Sistemi
- **Tam Rapor:** `docs/COMPETITOR_TEARDOWN_AND_WIN_WIN_SYSTEM.md`.
- **İncelenen 4 Rakip (Chrome + Galaxy S10+ Play Store İndirme & `.mp4` Video Analizi):**
  1. **`Game Mode: Launcher & HUD` (`com.g19mobile.gamebooster`, 50 Mn+ indirme, `3.9★`):** Telefona bizzat indirilip `.mp4` videosu izlendi. Koyu OLED + canlı `35°C` kokpit hissi ve oturum raporu fikri güçlü; ancak yüklü `Mobile Legends`'ı bile bulamaması (`+ Add Game`), Türkçe arayüz sunmaması, oyun öncesi 10 karmaşık buton + alt %25 reklam alanı ve `Konum` verisini 3. taraflarla paylaşması büyük zayıflık.
  2. **`Oyun Modu: Game Booster PRO` (`com.zappcues.gamingmode`, 10 Mn+ indirme, `4.3★`, `55.866` adet 1★ yorum):** Widget ve bildirim yönetimiyle büyüyor fakat tam oyuna girerken zorunlu video reklam izletmesi ve destek için kullanıcıya elle e-posta yazdırması on binlerce 1 yıldız üretiyor.
  3. **`Samsung Gaming Hub` (`com.samsung.android.game.gamehome`, OEM):** Alt kısımdaki gerçek oyun ikonlu hızlı dock kas hafızası için mükemmel; fakat ekranın %90'ı slot/anlık oyun reklamlarıyla dolu, sıcaklık (`°C`) göstermiyor ve oyun içi ayar bilmiyor.
  4. **`Razer Cortex Games` (`com.razer.cortex`, 5 Mn+ indirme, `4.5★`):** Sadakat/ödül döngüsü iyi ama zorunlu `Razer ID` üyelik duvarı ve kişisel veri paylaşımı istiyor.
- **Kilitlenen FpsPal `v0.3.0` 3 Yüzeyli Günlük Alışkanlık Üçgeni (`GLTF` Kuzey Yıldızı):**
  1. **Ana Ekran `4×2` Hızlı Oyun Widget'ı (`FpsPalQuickLaunchWidgetProvider`):** Canlı cihaz sıcaklığı (`°C`) + yüklü oyunların gerçek uygulama ikonlarıyla (en son oynanan en önde) 1-dokunuş doğrudan başlatma + `Oyun Seç` hızlı güverte butonu + uygulama içi tek dokunuş `Widget Ekle` (`requestPinAppWidget`).
  2. **Üst Bildirim Çekmecesi Canlı Oyun Kokpiti (`GameSessionNotificationController`):** Anti-cheat tetikleyen ekran üstü overlay (`SYSTEM_ALERT_WINDOW`) kullanmadan, oyun açıldığı anda bildirim çekmecesinin en üstünde sessizce beliren `Oyun · Mod (FPS) · Sıcaklık · DND` kartı ve oyundan çıkmadan anlık 3 aksiyon butonu (`[Diğer Mod 1] · [Diğer Mod 2] · [Bitir]`).
  3. **GitHub'sız 5-Saniye Uygulama İçi Geri Bildirim (`POST /v1/feedback` → Cloudflare D1 `user_feedback`):** Üyeliksiz, e-postasız, çevrimdışı kuyruk destekli `Oyun İsteği / Ayar Önerisi / Hata / Fikir` çekmecesi (`FeedbackBottomSheet`).
- **4 Katmanlı Win-Win Gelir Mimarisi:** Oyuna girerken ("Oyna" tuşunda) **asla** zorunlu reklam koymadan günlük 10x kullanım alışkanlığı kazanmak → (1) **FpsPal Pro / Sezonluk & Ömür Boyu Kokpit** (*otomatik maç sonu başlangıç→bitiş `°C` termal karnesi, 30/90 günlük ısınma geçmişi, sınırsız özel oyun dock'u, AMOLED widget temaları* — `$0` sunucu maliyeti, `%85` net marj), (2) Yalnızca `≥40°C` ısınan cihazlarda bağlamsal **Doğrulanmış Telefon Soğutucu Affiliate Ortaklığı**, (3) İleride yalnızca kullanıcının kendi tıkladığı **Opt-in 24 Saat Pro Rapor Açma**, (4) `$0 CAC` Programatik SoC × Oyun Web SEO hunisi.

## 2026-12-19 — v0.4.0 Maç Sonu Termal Seans Karnesi & Özel Oyun Ekleme EAÜ
- **Tam Raporlar:** `docs/EAU_V040_SESSION_REPORT.md` (8 boyutlu analiz, Samsung Game Booster vs Xiaomi Game Turbo kıyaslaması, `FileProvider` + `ClipData` paylaşım standardı, S6 hedefleri: karne→oy ≥%35, paylaşım ≥%3) ve `docs/EAU_CUSTOM_GAME_DOCK.md` (`ACTION_PICK_ACTIVITY` vs `MAIN/LAUNCHER` `<queries>` Karar Kapısı — kodlama yok).

## 2026-12-26 — TechRadar Mod A Instagram Kaydedilenler (`@huseyinyallcin0`) Ürün & Büyüme Dersleri
1. **Zorunlu Reklam Tepkisi & Uçtan Uca Adım QA Kanıtı — `@dev.mahmut` (`Sanayi Tostçusu`, `DgQLEZnA31u`):**
   - **Kaynak:** https://www.instagram.com/p/DgQLEZnA31u/ (`inbox/RAPOR-MOD-A-2026-12-26.md`).
   - **Saha Bulgusu:** Yorumlarda onlarca Türk oyuncu *"9. günde kare tost yapılmıyor / takılıyor"* (orta/uzun oturumda kırılan temel akış hatası) ve *"reklamları kökten sil"* tepkisi veriyor.
   - **FpsPal Ürün & QA Çıkarımı:**
     - **%0 Reklam SDK Duruşunun TR Kanıtı:** Zorunlu video reklamlar Türk mobil oyuncularında anında 1★ ve silme sebebi; FpsPal'ın *"oyuna girerken sıfır reklam, basamaklı saf Pro"* modeli doğrudan bu rahatsızlığı tersine çeviren marka kalkanıdır.
     - **Uçtan Uca İleri-Gün QA Kapısı:** Sadece ilk açılış ekranını değil, tekrarlı kullanım akışlarını (ardışık oyun başlatma, widget + bildirim geçişi, çok günlü seans geçmişi, `Elit Kulüp` kilidi, oy geri çekme) `.mp4` video ve birim testleriyle doğrulamaya devam etmeliyiz ki "9. günde takılan kritik akış" riski sıfır kalsın.
2. **Sıfır Bütçeli Komik Kısa Video Viralleşmesi — `@ataritacom` & `@akmanlogs` (`Peak / AggroCrab`, `Dd3cStdFJKm`):**
   - **Kaynak:** https://www.instagram.com/p/Dd3cStdFJKm/ (`inbox/RAPOR-MOD-A-2026-12-26.md`).
   - **Saha Bulgusu:** Reklam bütçesi harcamadan, oyuncuların kendi yaşadığı absürt/komik anlara dayalı kısa videolarla yüksek organik viralleşme (`Peak / AggroCrab` vakası).
   - **FpsPal Lansman & Büyüme Çıkarımı:** Erken ücretli reklam yasağı (`Dg714QqhCXQ`: `500 TL → 6 TL`) aktifken **organik lansman Shorts/Reels/TikTok kurgularında** (`$0` bütçe) kuru özellik listesi yerine oyuncuların gerçekte güldüğü/dertleştiği kısa skeçler üretilmelidir (ör. *"Son çatışmada telefon 43°C olunca 12 FPS slayt gösterisi → üst bildirimden tek dokunuşla Serin moda geçiş → soğuk telefon + akıcı zafer"*, *"200 MB 'RAM Booster' reklamı izlerken maça geç kalmak vs 1,5 MB reklamsız FpsPal widget'ı"*). *(Not: Hüseyin Yalçın üslubuyla doğal, abartısız ve yapay jargon/sahte FPS vaadi olmadan.)*
