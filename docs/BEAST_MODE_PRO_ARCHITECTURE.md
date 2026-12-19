# FpsPal Canavar Modu (`Beast Mode Pro`) — Cihaza Özel Derin Bakım & Oyun Optimizasyon Mimarisi (`v1.0`)

> **Kurucu Talimatı (Hüseyin Yalçın, 2026-12-19):** *"MobileGameOptimizer (`FpsPal`) projesine Galaxy S10+ üzerinde canlı kanıtlanan tüm derin sistem optimizasyonlarını herkesin telefonuna (marka, model, SoC, RAM, depolama, Android sürümü) göre uyarlanan ayrı bir üst Pro paketi ('Canavar Modu') olarak entegre edelim."*  
> **Referans Kanıtlar:** `tools/beast-mode-reference/s10plus_canavar_bakim.ps1`, `maintenance_report.txt`, `post_reboot_report.txt`, `beast_rules_v1.sample.json`.

---

## 1. Canlı Saha Kanıtı (`Samsung Galaxy S10+ · SM-G975F · Exynos 9820 · 8 GB RAM · Android 12 / One UI 4.1`)

Bu mimari teorik değil, gerçek cihaz üzerinde ölçülüp doğrulanmış sonuçlara dayanır:

| Metrik | Bakım Öncesi | Canavar Modu Final Sonuç | Ölçülen Kazanım |
| :--- | :--- | :--- | :--- |
| **Kullanılabilir RAM (`MemAvailable`)** | `3,20 GB` (`3.204.048 kB` · `3,06 GiB`) | **`4,21 GB`** (`4.212.268 kB` · `4,02 GiB`) | **`+1,01 GB`** (`+0,96 GiB`) ek boş RAM *(15 arka plan uygulaması da kısıtlandı)* |
| **Boş Swap (`SwapFree`)** | `1,31 GB` (`1.310.616 kB`) | **`2,42 GB`** (`2.421.128 kB`) | **`+1,11 GB`** ferahlama |
| **`[kswapd0]` Çekirdek CPU Yükü** | **`%32,2`** (1. sırada) | **`%0`** (listede yok) | Disk takas darboğazı bitti |
| **Boş Depolama (`/data`)** | `178,63 GiB` (`%36`) | **`194,13 GiB`** (`%39`) | **`+15,50 GiB`** net alan |
| **Arka Plan `diskstats` Yazma / `64 MB fsync`** | `5,36 MB/s` (`diskstats` ort.) · `172 MB/s` (`371 ms` `fsync`) | **`148 MB/s`** (`432 ms` `64 MB fsync`) | Önce/sonra aynı ölçüt (`fsync`) kıyaslandığında ikisi de sağlıklı (`diskstats` ayrı bir arka plan ortalamasıdır) |
| **Mobile Legends & Play Store (`Dexopt`)** | `status=extract` / `speed-profile` | **`status=speed`** (%100 native ARM64) | 28/28 paket tam makine kodu |
| **RAM Plus (`persist.sys.zram`)** | `4096` (4 GB `loop0` flash swap) | **`0`** (Kapalı) | Flash aşınması & FPS drop bitti |
| **Android 12 App Freezer** | `device_default` / `false` | **`enabled`** / **`true`** | Arka plan dondurma aktif |
| **OEM Frenler & Bloatware** | GOS *(cleared)* + SmartFPS + McAfee + 20 servis | **Tamamı `disabled-user`** | `%0` veri kaybı · `User 150` korundu *(not: `gos` verisi temizlendiği için `pm enable` verisini geri getirmez)* |

---

## 2. Üç Katmanlı Yürütme Mimarisi (Her Kullanıcı ve Her Telefon İçin)

### Katman 1 — Ücretsiz "Cihaz Darboğaz Röntgeni" (`BeastDiagnosticScanner` · Sıfır ADB / Sıfır Ek İzin)
- Standart Android API'leri ve salt-okunur sistem arayüzleriyle **hiçbir ekstra izin istemeden** çalışır:
  - `/proc/meminfo` (`MemTotal`, `MemAvailable`, `SwapTotal`, `SwapFree` — Android'de `0444` okunabilir) → gerçek RAM baskısı ve takas kullanımını ölçer.
  - `StatFs("/data")` → gerçek boş depolama oranı.
  - `PowerManager.getThermalHeadroom()` + pil sıcaklığı (`°C`).
  - `Settings.Global` salt-okunur okuma: `ram_expand_size` (Samsung), `miui_extm_enable` (Xiaomi), `oplus_customize_ram_expand_size` (OPPO/Realme/OnePlus), `cached_apps_freezer`, `window_animation_scale` / `transition_animation_scale` / `animator_duration_scale`.
- **Dönüşüm Hunisi:** Sahte *"97% çöp bulundu!"* yalanı olmadan gerçek ölçümleri gösterir (*"Cihazında 4 GB sanal disk takası açık ve 2,8 GB takas dolu → Canavar Modu Pro ile cihazına özel 6 derin optimizasyon uygulanabilir"*).

### Katman 2 — Telefon Üzerinden Bilgisayarsız Tek Dokunuş (`Shizuku` / Kablosuz Hata Ayıklama · Android 11–16)
- **`dev.rikka.shizuku:api` & `provider`** (Apache-2.0, R8 sonrası `~45 KB` AAB etkisi, `%0` root; **UYARI:** Google Play `Device and Network Abuse` incelemesi açısından **orta-yüksek risk** taşır — ayrıntılı karar matrisi için `docs/research/BEAST_MODE_EAU_2026-12-19.md` §S8'e bakınız).
- Uygulama içi 3 adımlı görsel *"Kablosuz Hata Ayıklama Eşleştirme Sihirbazı"* (5 dilde).
- Tek dokunuşla çalışan modüller (`BeastShellExecutor`):
  1. **Native ARM64 Oyun & Sistem Derleyici:** `cmd package compile -m speed -f <pkg>` (yüklü oyunlar + Play Store + PackageInstaller + SystemUI + Launcher + Klavye).
  2. **Depolama & Play Store Hızlandırıcı:** `pm trim-caches 999G` + `sm fstrim` *(Not: `verifier_timeout` Play Protect doğrulama süresini kısalttığı için Play Store paketinden **tamamen çıkarıldı**).*
  3. **Sanal Bellek & Freezer Motoru:** `≥ 5.200 MB` fiziksel RAM'de (`6 GB+` gerçek cihazlar) OEM flash-swap kapatma + Android 12+ `cmd device_config put activity_manager_native_boot use_freezer true` & `settings put global cached_apps_freezer enabled`.
  4. **OEM Fren & Telemetri Kalkanı:** Cihazın üreticisine göre doğrulanmış güvenli liste (`beast_rules_v1.json`) üzerinden `pm disable-user --user 0` *(One UI 6/7 `SDK 34+` üzerinde `gos` SDHM uyarısıyla açık onaylı; `devicesecurity` antivirüs açık onaylı; `com.heytap.mcs`, `com.vivo.abe`, `forest`, `bixby.wakeup`, `spage` korumalı listededir)*.
  5. **Oyun Öncesi 10 Saniyelik `QuickGameBoost`:** `pm trim-caches`, `sm fstrim` ve yalnızca `SDK ≤ 33` cihazlarda isteğe bağlı OEM throttler `force-stop` *(soğuk yeniden başlatma sıçraması yaratan kaba `am kill-all` çıkarıldı)*.
  6. **1-Dokunuş Tam `Geri Al (Rollback)` (`BeastRollbackStore`):** Uygulama öncesi her ayarın ve devre dışı bırakılan her paketin orijinal durumu `DataStore` içine JSON snapshot olarak kaydedilir; tek dokunuşla fabrika durumuna dönülür.

### Katman 3 — `FpsPal PC Companion` USB Köprüsü (Android 8–10 ve Masaüstü Kullanıcıları İçin)
- `$0` maliyetle `https://huseyinyalciinn.github.io/FrameSafe/beast/` üzerinden sunulan çoklu-OEM PowerShell/Bash CLI (`tools/beast-mode-reference/s10plus_canavar_bakim.ps1` temelinden türetilir).

---

## 3. Cihaza Göre Akıllı Karar Motoru (`BeastModeRuleEngine` · `beast_rules_v1.json`)

| Boyut | Kural / Davranış | Neden? |
| :--- | :--- | :--- |
| **Fiziksel RAM `≥ 5.200 MB` (`6 GB+` cihazlar)** | OEM disk-destekli Sanal RAM (`ram_expand_size`, `miui_extm_enable`, `oplus_customize_ram_expand_size`) → **`0`** | Aged UFS/eMMC flash swap `[kswapd0]` yükü ve oyun takılması yaratır (GPU/modem ayrımı sonrası 6 GB telefonlar `5.300–5.490 MB` okunduğu için eşik `5.200 MB`). |
| **Fiziksel RAM `≤ 4 GB`** | Sanal RAM kapatılmaz (`2048` / `1` korunur); `use_freezer=true` + arka plan kısıtlamasına odaklanılır | 3–4 GB RAM'li cihazlarda swap kapatmak oyunların OOM ile kapanmasına yol açar. |
| **Samsung (One UI)** | `gos`, `smartfpsadjuster`, `sm.devicesecurity` + 20 telemetri; `sem_enhanced_cpu_responsiveness=1`; `com.samsung.gamedriver.*` | **Dokunulmazlar:** Knox Secure Folder (`User 150`), `watchmanager`, `oneconnect`, `samsungpass`, `gamehome` ve Samsung Derin Uyku (`pm list packages -d`). |
| **Xiaomi / Redmi / POCO** | `miui_extm_enable`, `com.miui.analytics`, `com.miui.msa.global`, `com.miui.daemon`; OTA sonrası `-m speed` | **Dokunulmazlar:** `com.xiaomi.joyose` (HyperOS'ta Game Turbo kare hızını bozabilir), `com.miui.securitycenter`, `com.xiaomi.finddevice`. |
| **OPPO / Realme / OnePlus** | `oplus_customize_ram_expand_size`, `com.heytap.mcs`, `com.oplus.statistics.rom` | **Dokunulmazlar:** `com.oplus.games`, `com.coloros.gamespace`. |
| **Vivo / iQOO & AOSP** | Evrensel çekirdek (`-m speed`, `pm trim-caches`, `sm fstrim`, `use_freezer`, `0.5x` animasyon, `updatable_driver`) | Tüm markalarda `%100` güvenli ve standart Android API'leri. |

### Kritik Saha Mühendisliği Tuzakları (Tekrar Düşülmemesi Gerekenler)
1. **`cmd package compile` Stdin Yutma Hatası:** `cmd package compile` asla tek bir `stdin` pipe döngüsü içinde çalıştırılmamalı; her paket ayrı süreç/çağrı ile derlenmelidir.
2. **Android 12+ `--compile-layouts` Kaldırıldı:** SDK 31+ cihazlarda `Failure` döner; çağrılmamalıdır.
3. **Android 12+ Freezer Çift Anahtar:** Yalnız `settings put global cached_apps_freezer enabled` yetmez; `cmd device_config put activity_manager_native_boot use_freezer true` birlikte yazılmalıdır.
4. **Play Store Güncellemesi Sonrası `speed → speed-profile` Sıfırlanması:** Bir oyun Play Store'dan güncellendiğinde ART durumu `install-dm` (`speed-profile`) olur; FpsPal oyun güncellemesini algılayıp 1 dokunuşla yeniden `-m speed` derlemesi önermelidir.
5. **Aktif Hotspot / Tethering Koruması:** `dns_tether` aktifken asla otomatik yeniden başlatma tetiklenmez; kullanıcıya *"Müsait olduğunda yeniden başlat"* kartı gösterilir.

---

## 4. Ayrı Üst Pro Paketi & FinOps Birim Ekonomisi (`MUHASEBE.md` & `PRO_DECISION_GATE.md`)

- **Ücretsiz Katman:** Oyun başlatıcı, `4×2` Widget, Canlı Bildirim Kokpiti, 5-dilli ayar reçeteleri, `EXP-05` + **Ücretsiz Cihaz Darboğaz Röntgeni (`Katman 1`)** → `%100` ücretsiz ve zorunlu reklamsız.
- **Standart `FpsPal Pro`:** 30/90 günlük termal geçmiş grafiği, özel AMOLED widget temaları, sınırsız özel oyun dock'u (`49,99 TL/ay` · `119,99 TL/sezon` · `249,99 TL/ömür boyu`).
- **Ayrı Üst Paket — `FpsPal Canavar Paketi (Beast Mode Pro)`:** Tüm Standart Pro hakları + Cihaza Özel `BeastModeRuleEngine`, `%100` Native ARM64 `-m speed` Oyun/Sistem Derleyici, Sanal RAM & `fstrim` Play Store Hızlandırıcı, OEM Fren Kaldırıcı, 10 sn `Canavar Hızlı Tazeleme` ve `1-Dokunuş Rollback`:
  - **`fpspal_beast_pro_season_3m`:** TR `149,99 TL / 3 ay` *(Play net `~106,2 TL`)* · Global `$4,99 / 3 ay` *(ABD net `~$4,24 ≈ 217 TL`)*
  - **`fpspal_beast_pro_lifetime`:** TR `349,99 TL` *(Play net `~247,9 TL`)* · Global `$11,99` *(ABD net `~$10,19 ≈ 523 TL`)*
  - **Başabaş Etkisi:** `MUHASEBE.md`'deki `1.350 TL/ay` başabaş hedefini tek başına ayda yalnızca **~6–10 Ömür Boyu veya ~13 Sezonluk Canavar Paketi** satışı karşılar!

---

## 5. Kırmızı Çizgiler: Sıfır Ban, Play Store Politikası & `< 3,5 MiB` AAB
- **%0 Ban Riski:** Hiçbir oyunun `Android/data`, `obb`, `.ini`, shader veya RAM alanına dokunulmaz; `SYSTEM_ALERT_WINDOW` overlay kullanılmaz. `cmd package compile -m speed` Android'in kendi resmi ART `dex2oat` derleyicisidir.
- **Play Store Uyumu:** `QUERY_ALL_PACKAGES` yok; gizli ADB binary'si gömülmez; mağaza metinlerinde yasaklı *"Booster / Lag Fix / +120 FPS"* ifadeleri yerine dürüst *"Canavar Bakım: Cihaza Özel ART Derleme, Bellek & Depolama Optimizasyonu"* dili kullanılır.
- **Gizlilik (`Data Safety`):** Tüm tarama ve Shizuku işlemleri `%100` cihaz içi (`offline-first`) çalışır; sunucuya hiçbir yeni kişisel veri gönderilmez.
- **AAB Bütçesi:** `dev.rikka.shizuku:api` R8 sonrası `~45 KB` ekler; `< 3,5 MiB` Release AAB kapısı rahatlıkla korunur.
