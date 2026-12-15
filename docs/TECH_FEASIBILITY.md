# Teknik Fizibilite ve Mimari Karar Raporu — MobileGameOptimizer

> **Tarih:** 2026-12-07  
> **Durum:** Onaylandı (Keşif Soruları Yanıtlandı)  
> **Çalışma Adı:** **FrameSafe** *(Alternatif: PlayFit — Play Store marka aramasına göre finalleştirilecek)*  
> **Hedef Platform:** Sadece Android (`minSdk = 26` / Android 8.0, `targetSdk = 36` / Android 16)

---

## 1. Yönetici Özeti ve Fizibilite Sonucu

**Sonuç: %100 Uygulanabilir ve Mağaza Kurallarıyla Tam Uyumlu.**

Uygulamanın temel değer önerisi — *"Kullanıcının gerçek cihaz donanımını (Marka/Model/SoC/GPU/RAM/Hz) ve anlık termal/pil durumunu okuyarak, seçilen oyun için **ban riski sıfır** olan doğrulanmış oyun içi ayar reçetesi ve oyun öncesi cihaz hazırlığı sunmak"* — resmi Android SDK API'leri ile ek root, ADB veya tehlikeli izin gerektirmeden eksiksiz şekilde gerçekleştirilebilir.

### Kritik "Yapılabilir / Yapılamaz" Sınırı (Dürüstlük İlkesi)

| Yetenek | Android 3. Parti App ile Mümkün mü? | Teknik Gerçek & Mimari Çözüm |
| :--- | :---: | :--- |
| **Marka, Model, Android Sürümü okuma** | Evet | `Build.MANUFACTURER`, `Build.MODEL`, `Build.VERSION.RELEASE` / `SDK_INT` |
| **SoC (İşlemci) Tespiti** | Evet | Android 12+ (`API 31+`): `Build.SOC_MODEL` & `Build.SOC_MANUFACTURER`. Android 8–11: `Build.HARDWARE`, `Build.BOARD`, `/proc/cpuinfo` `Hardware` alanı + yerel SoC eşleştirme tablosu |
| **GPU Modeli Okuma** | Evet | Pure Kotlin ile `EGL14` offscreen `1x1` PBuffer bağlamı üzerinden `GLES20.glGetString(GLES20.GL_RENDERER)` (NDK gerektirmez; örn. `Adreno (TM) 740`, `Mali-G615 MC6`) |
| **RAM ve Ekran Yenileme Hızı (Hz)** | Evet | `ActivityManager.MemoryInfo` (`totalMem`, `availMem`) + `Display.Mode` (`refreshRate`, `supportedModes`) |
| **Pil Sıcaklığı & Termal Durum** | Evet | `Intent.ACTION_BATTERY_CHANGED` (`EXTRA_TEMPERATURE` / 10 = °C, şarj durumu, seviye) + Android 10+ `PowerManager.getCurrentThermalStatus()` ve Android 11+ `getThermalHeadroom()` |
| **Yüklü Oyunları Algılama & Başlatma** | Evet | `<queries>` içinde bilinen oyun paket adları (`PackageManager.getPackageInfo`) + `getLaunchIntentForPackage()`. **`QUERY_ALL_PACKAGES` iznine gerek yok.** |
| **Oyun İçi Rahatsız Etme (DND)** | Evet | `NotificationManager.isNotificationPolicyAccessGranted` üzerinden kullanıcı onaylı DND açma/kapama |
| **Başka oyunun `GameManager.setGameMode()` ayarını zorla değiştirme** | **Hayır** | `MANAGE_GAME_MODE` yalnızca sistem/OEM imzalı (`signature|privileged`) uygulamalara açıktır. 3. parti uygulamalarda `SecurityException` verir. **Çözüm:** Desteklenen cihazlarda kullanıcıyı tek tıkla sistem Oyun Modu / Pil Ayarlarına yönlendirmek. |
| **Oyunların `.ini` / `Android/data` / `obb` dosyalarını düzenleme** | **Hayır (Kırmızı Çizgi)** | Android 11+ Scoped Storage engeller, anti-cheat **hesap banına** yol açar ve Play Store "Device and Network Abuse / Malicious Behavior" nedeniyle reddeder. **Çözüm:** Adım adım görsel **Oyun İçi Ayar Reçetesi**. |
| **Arka plan uygulamalarını zorla kapatıp "RAM Boost" yapma** | **Hayır (Sahte)** | Android LMK (Low Memory Killer) kapatılan servisleri yeniden başlatır; sahte RAM temizleyiciler pil tüketir ve Play Store'da güven kırar. **Çözüm:** Gerçek boş RAM ve ağır bellek baskısı uyarısı gösterip kullanıcıya gereksiz sekmeleri/uygulamaları kapatmayı önermek. |

---

## 2. Teknoloji Yığını Kararı

**Seçilen Yığın: Kotlin + Jetpack Compose (Native Android)**

### Neden Flutter veya React Native Değil?
1. **Doğrudan Donanım & Grafik API Erişimi:** `EGL14` GPU sorgusu, `PowerManager` Termal API, `Display.Mode` ve `NotificationManager` DND kontrolleri doğrudan Kotlin içinde sıfır Platform Channel / Native Bridge maliyetiyle yazılır.
2. **APK/AAB Boyutu ve Soğuk Başlangıç Hızı:** Jetpack Compose + R8 shrink ile **~4–7 MB** boyutunda, saniyeden kısa sürede açılan hafif bir yardımcı araç üretilir.
3. **Play Store API 36 Uyumu:** Android 16 (API 36) uyumluluğu ve Gradle bağımlılık yönetimi üçüncü parti framework eklentilerinin güncellenmesini beklemeden doğrudan takip edilir.

### Önerilen Kütüphane ve Mimari Bileşenler
- **Dil & UI:** Kotlin 2.x, Jetpack Compose (Material 3, Dark-first oyuncu teması)
- **Mimari:** Single-Activity MVVM + Clean Domain (`data`, `domain`, `ui`)
- **Serileştirme & Yerel Veri:** `kotlinx.serialization` (JSON profil şeması), `DataStore (Preferences)` (kullanıcı ayarları, önbellek sürümü, aktif mod)
- **Ağ (v0.1.x Sessiz Güncelleme):** `OkHttp` veya Ktor Client (yalnızca hafif JSON manifest/profil çekmek için; ağır SDK yok)
- **DI:** Hafif manuel AppContainer veya Hilt (MVP'de sıfır ek karmaşıklık için manuel `AppContainer` önerilir)
- **Test:** JUnit 5 / JUnit 4 + Turbine / Coroutines Test (özellikle SoC eşleştirme motoru ve profil çözümleyici için yüksek birim test kapsamı)

---

## 3. Google Play Store Politika ve İzin Denetimi

Google Play'in Ağustos 2026 itibarıyla yürürlükte olan kurallarına göre uyumluluk matrisi:

1. **Hedef API Seviyesi:** `targetSdk = 36` (Android 16) zorunludur. `minSdk = 26` (Android 8.0) seçilerek aktif oyuncu cihazlarının %97+'sı kapsanır.
2. **Paket Görünürlüğü (`QUERY_ALL_PACKAGES` Yasağı Tuzağı):**
   - `QUERY_ALL_PACKAGES` **kullanılmayacaktır**.
   - Bunun yerine `AndroidManifest.xml` içinde `<queries>` bloğu ile desteklenen 10 oyunun (ve güncellenen kataloğun) paket adları açıkça beyan edilir. Bu yöntem Google Play'de ek inceleme/video formu gerektirmez ve red riskini sıfırlar.
3. **Erişilebilirlik (AccessibilityService) ve Overlay (`SYSTEM_ALERT_WINDOW`) Kullanılmayacak:**
   - MVP'de oyun içi yüzer pencere olmadığı için kullanıcıdan korkutucu "ekran üzerinde gösterme" veya "erişilebilirlik" izni istenmez.
4. **DND (`ACCESS_NOTIFICATION_POLICY`):**
   - İsteğe bağlı izin olarak yalnızca kullanıcı "Oyun Öncesi Hazırlık"ta *"Rahatsız Etme modunu otomatik aç"* butonuna bastığında talep edilir.
5. **Marka & Telif Hakları (Metadata Policy):**
   - Uygulama adı ve Play Store açıklamasında PUBG, Genshin vb. oyunların resmi eklentisi olduğu ima edilmez (*"Unofficial optimization companion & settings guide"* netliği korunur).
   - Hiçbir yerde *"120 FPS Unlocker"*, *"GFX Tool"*, *"No Recoil"*, *"Anti-Ban"* gibi Play Store botlarının otomatik işaretlediği yasaklı anahtar kelimeler kullanılmaz.

---

## 4. Cihaz & SoC Eşleştirme Motoru Fizibilitesi

Binlerce Android telefon modelini tek tek veri tabanına girmek yerine **3 Katmanlı Hibrit Çözümleme (Tiered Resolution)** uygulanacaktır:

1. **Katman 1 — Kesin Cihaz Kalibrasyonu (`device_overrides`):**
   - Termal tasarımı veya üretici FPS limiti istisna olan popüler modeller (ör. `Redmi Note 13 Pro 5G`, `Poco X6 Pro`, `Galaxy A55 5G`, `iPhone` hariç Android amiral gemileri) için doğrudan `manufacturer + model` bazlı ince ayar.
2. **Katman 2 — SoC Performans Katmanı (`soc_profiles`):**
   - `Build.SOC_MODEL` (örn. `SM8650`, `SM7435-AB`, `MT6897`, `s5e8845`) veya `GLES20.GL_RENDERER` (örn. `Adreno 750`, `Mali-G615`) normalize edilerek 5 performans katmanına ayrılır:
     - **Tier S (Flagship):** Snapdragon 8 Gen 2/3/Elite, Dimensity 9200/9300/9400
     - **Tier A (Upper-Mid):** Snapdragon 7+ Gen 2/3, 8s Gen 3, Dimensity 8200/8300, Exynos 2400/1480
     - **Tier B (Midrange):** Snapdragon 7s Gen 2, 6 Gen 1, Dimensity 7050/7200, Exynos 1380
     - **Tier C (Budget):** Snapdragon 680/685/4 Gen 2, Helio G99/G88, Dimensity 6100+
     - **Tier D (Entry):** Helio G85/G37, Unisoc T606/T612, 4 GB ve altı RAM
3. **Katman 3 — Dinamik Donanım Çarpanları (Runtime Modifiers):**
   - **RAM < 4.5 GB** ise doku/arka plan uyarısı ve otomatik 1 alt kademe profil önerisi.
   - **Ekran Hz < Hedef FPS** (ör. 60 Hz ekranda 90 FPS önerilmez) ise FPS hedefini panel Hz değerine kilitleme.
   - **Pil Sıcaklığı ≥ 39°C** veya `THERMAL_STATUS >= MODERATE` ise kullanıcıya *"Cihaz şu an sıcak, 'Serin & Uzun Pil' modu önerilir"* uyarısı.

---

## 5. Offline JSON + CDN Güncelleme & v0.2 Topluluk Yolu

- **MVP (v0.1.0):** Uygulama içi `assets/profiles_v1.json` ile %100 internet bağlantısız çalışır. Açılışta (en fazla 24 saatte bir, arka planda) GitHub Raw / Cloudflare Pages / jsDelivr üzerinden hafif `manifest.json` kontrolü yapılır; yeni oyun veya SoC yaması varsa yerel `filesDir` önbelleğine güncellenir (imza/şema doğrulamalı, başarısız olursa sessizce yerel `assets` sürümüne düşer).
- **v0.2.0 Hazırlığı:** JSON şemasındaki her profil benzersiz bir `profile_id` (örn. `pubg_tier_b_balanced_v1`) taşır. Bu sayede v0.2'de Supabase/Firebase ücretsiz katmanına geçildiğinde kullanıcıların *"Bende Stabil / Isındı"* oylamaları doğrudan mevcut `profile_id` + `soc_code` anahtarına bağlanabilir.

---

## 6. Riskler ve Azaltma Planı

| Risk | Olasılık | Etki | Azaltma Stratejisi |
| :--- | :---: | :---: | :--- |
| Eski Android 8–11 cihazlarda `Build.SOC_MODEL` olmaması | Yüksek | Orta | GPU Renderer (`GL_RENDERER`) + `Build.HARDWARE`/`BOARD` + `/proc/cpuinfo` yedek zinciri |
| Oyun güncellemeleriyle menü isimlerinin değişmesi | Orta | Orta | CDN üzerinden uygulama güncellemesi beklemeden JSON reçete güncellemesi |
| Bazı OEM'lerin (MIUI/HyperOS, ColorOS) DND veya arka plan davranışları | Orta | Düşük | DND başarısız olursa açıklayıcı yönlendirme; OEM Game Space ipucu kartı |
| Play Store'da "game booster" spam algısı | Düşük | Yüksek | Reklamsız/sahte "RAM Boost"suz tasarım, temiz UI, yasaklı anahtar kelimelerden kaçınma |
