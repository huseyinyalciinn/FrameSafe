# FpsPal — Google Play Data Safety (Veri Güvenliği) Form Cevapları (`v0.5.0`)

> **Tarih:** 2026-12-18 · **Kaynak doğrulama:** `CommunityVoteRepository.kt`, `FeedbackRepository.kt`, `AndroidCatalogStorage.kt`, `GameSessionNotificationController.kt`, `backend/framesafe-worker/worker.js`, `AndroidManifest.xml`
> **İlke:** Beyan, koddaki gerçek davranışla birebir aynı olmalı. Şüpheli durumda **daha fazla beyan** tercih edilir (eksik beyan = kaldırma riski; fazla beyan = risk yok).

> [!IMPORTANT]
> **Play Console `versionCode 5` (`0.3.0`) Yükleme Öncesi Hatırlatma:** `v0.3.0` sürümüyle GitHub yönlendirmesi kaldırılıp isteğe bağlı uygulama içi geri bildirim (`POST /v1/feedback`) eklendiği için, `versionCode 5` AAB Play Console'a yüklenmeden önce Play Console → **Uygulama içeriği → Veri güvenliği** formunda aşağıdaki iki isteğe bağlı satır da işaretlenmelidir:
> 1. **Uygulama etkinliği → Kullanıcı tarafından oluşturulan diğer içerikler** *(İsteğe bağlı uygulama içi öneri / oyun isteği metni)*
> 2. **Uygulama bilgileri ve performansı → Teşhis** *(İsteğe bağlı hata/ayar bildirimine otomatik eklenen cihaz modeli ve işlemci sınıfı)*

---

## 1. Cihazdan Çıkan Veri Akışlarının Envanteri

| Akış | Ne gönderiliyor? | Nereye? | Saklama | Kişiye bağlanabilir mi? |
| :--- | :--- | :--- | :--- | :--- |
| **Oy gönderme & geri çekme** (`POST /v1/votes`, `DELETE /v1/votes`, kullanıcı butona basınca) | `profileId`, `socKey` (ör. `exynos_9820`), `tier`, `vote` (`STABLE`/`HEATED`), `voterHash`, `appVersion` | Cloudflare Workers + D1 (`framesafe-api.huseyinyalciinn.workers.dev`) | `profile_votes` tablosunda profil katalogda kaldıkça veya kullanıcı **Ayarlar → Topluluk Oylarımı Geri Çek** ile silene kadar; `vote_tallies` toplam sayaçlar | Hayır. Ad, e-posta, hesap, `ANDROID_ID`, `AD_ID`, konum yok |
| **Uygulama içi geri bildirim** (`POST /v1/feedback`, yalnızca kullanıcı yazıp "Gönder"e basınca) | `category` (`GAME_REQUEST`, `RECIPE_TUNE`, `BUG`, `IDEA`), kullanıcının yazdığı `message` (≤1000 kr), isteğe bağlı `gameId`, `socKey`, `tier`, `deviceModel` (ör. `Samsung SM-G975F`), `appVersion`, `locale` | Cloudflare Workers + D1 (`user_feedback` tablosu) | Ürün iyileştirme/triyaj süresince | Hayır (kullanıcı metin içine kendi isteğiyle bilgi yazmadığı sürece ad, e-posta, hesap veya cihaz kimliği istenmez ve toplanmaz) |
| `voterHash` | `SHA-256(yerelRastgeleTuz \| profileId \| socKey)` — her profil için farklı, profiller arası ilişkilendirilemez | D1 `profile_votes` | Oy kaydıyla birlikte | Takma adlı (yalnızca çift oyu önlemek için). Geri bildirimlerde `voterHash` bile gönderilmez |
| **IP adresi (hız sınırı)** | Ham IP saklanmaz; `SHA-256(IP:saat:sabit)` kovası | D1 `rate_limits` | En fazla ~3 saat, sonra otomatik silinir | Pratikte hayır; saatlik tuzlu hash |
| **Oy özeti okuma** (`GET /v1/votes`) | `profileId`, `socKey`, `tier` sorgu parametreleri | Worker (edge cache) | Saklanmaz | Hayır |
| **İsteğe bağlı Google Hesabı senkronizasyonu** (`POST /v1/account/sync`, yalnızca kullanıcı Google Mail bağlarsa) | `accountKey` (tuzlu SHA-256), maskelenmiş e-posta (`hu***@gmail.com`), görünen ad, seçili Elit tema, uygulama ikonu (`appIcon`), kayıtlı oyun modları (`savedModesJson`), özel oyun kısayolları (`customGamesJson`) ve üyelik kademesi | Cloudflare Workers + D1 (`user_accounts`) | Kullanıcı uygulama içinden silene kadar | İsteğe bağlı; kullanıcı Ayarlar → "Hesabımı ve Bulut Verilerimi Sil" (`DELETE /v1/account`) ile anında silebilir |
| **Google Play faturalandırma** (`PlayBillingManager`, yalnızca kullanıcı Pro/Canavar paketi alırsa) | Google Play SKU & satın alma doğrulama jetonu (`purchaseToken`, yalnızca sunucu tarafı Google Play Developer API doğrulaması için HTTPS üzerinden iletilir; ham jeton saklanmaz, yalnızca SHA-256 özeti tutulur; ödeme kartı FpsPal tarafından asla görülmez) | Google LLC (Google Play Billing v8) & Cloudflare Workers (`framesafe-api`) | Google Play politikasına göre / kullanıcı hesabını silene kadar | Google Play hesabına bağlı |
| **Katalog manifest/JSON** (günde en fazla 1) | Standart HTTPS isteği, gövde yok | Worker manifest + `raw.githubusercontent.com` | Uygulama saklamaz | Hayır |

**Cihazda kalan (sunucuya gönderilmez):** GPU, RAM, ekran Hz, canlı pil sıcaklığı/termal durum, yüklü desteklenen oyun listesi, kontrol listesi ilerlemesi, dil, oyun başına seçili konfor modu, son oynanan oyun sırası, aktif oyun bildirimi ve Ana Ekran Widget durumu, DND bayrağı, çevrimdışı kuyruklar, **maç karnesi geçmişi (son 200 seans, yalnızca cihazda saklanır)**. Paylaşılabilir maç karnesi görseli yalnızca kullanıcı "Kartı Paylaş" butonuna bastığında Android sistem paylaşım menüsüyle paylaşılır (Google Play kullanıcı-başlatımlı paylaşım istisnası); bu nedenle `v0.4.0` sürümünde Play Console Veri Güvenliği formunda ek veri türü gerekmez.

---

## 2. Play Console Form Cevapları (`v0.5.0` Tam Tablo)

### Bölüm A — Veri toplama ve güvenlik
| Soru | Cevap |
| :--- | :--- |
| Uygulamanız gerekli kullanıcı veri türlerinden herhangi birini topluyor veya paylaşıyor mu? | **Evet** |
| Toplanan tüm kullanıcı verileri aktarım sırasında şifreleniyor mu? | **Evet** (istemci `https://` dışını reddeder) |
| Kullanıcıların verilerinin silinmesini istemesi için bir yol sağlıyor musunuz? | **`Evet`** (uygulama içi Ayarlar → "Hesabımı ve Bulut Verilerimi Sil" `DELETE /v1/account` + `https://huseyinyalciinn.github.io/FrameSafe/privacy/` üzerindeki e-posta silme talebi) |

### Bölüm B — Veri türleri

| Kategori → Veri türü | Toplanıyor | Paylaşılıyor | Geçici mi? | Zorunlu / İsteğe bağlı | Amaç |
| :--- | :-: | :-: | :-: | :--- | :--- |
| **Uygulama etkinliği → Diğer işlemler** *("Bende Stabil / Isındı" oyu, ilgili profil ve işlemci sınıfı)* | ✅ | ❌ | Hayır | **İsteğe bağlı** | Uygulama işlevselliği |
| **Uygulama etkinliği → Kullanıcı tarafından oluşturulan diğer içerikler** *(Uygulama içi öneri / oyun isteği / geri bildirim metni)* | ✅ | ❌ | Hayır | **İsteğe bağlı** (yalnızca kullanıcı geri bildirim gönderirse) | Uygulama işlevselliği |
| **Uygulama bilgileri ve performansı → Teşhis** *(Geri bildirime otomatik eklenen genel cihaz modeli `SM-G975F`, işlemci sınıfı ve uygulama sürümü)* | ✅ | ❌ | Hayır | **İsteğe bağlı** (yalnızca kullanıcı geri bildirim gönderirse) | Uygulama işlevselliği, Analiz |
| **Cihaz veya diğer kimlikler** *(Takma adlı `voterHash` + saatlik hash'lenmiş IP hız sınırı kovası)* | ✅ | ❌ | Hayır | **İsteğe bağlı** | Uygulama işlevselliği, Sahtekarlığı önleme / güvenlik / uygunluk |
| **Kişisel bilgiler → E-posta adresi & Ad** *(Yalnızca kullanıcı isteğe bağlı olarak "Google Mail ile Bağlan" seçtiğinde; bulut senkronizasyonu ve VIP üyelik makbuzu için, hash'li hesap anahtarıyla korunur)* | ✅ | ❌ | Hayır | **İsteğe bağlı** | Hesap yönetimi, Uygulama işlevselliği |
| **Finansal bilgiler → Satın alma geçmişi** *(Yalnızca kullanıcı isteğe bağlı olarak Google Play Store üzerinden FpsPal Pro veya Canavar Modu yükseltmesi yaptığında — ödeme kartı bilgisi asla FpsPal tarafından görülmez, yalnızca Google Play tarafından işlenir)* | ✅ | ❌ | Hayır | **İsteğe bağlı** | Uygulama işlevselliği, Hesap yönetimi |

> **Hesap & Veri Silme (`v0.5.0`):** Kullanıcılar uygulama içinde **Ayarlar → Hesabımı ve Bulut Verilerimi Sil** (`DELETE /v1/account`) butonuyla veya `huseyinyalciinn@gmail.com` üzerinden bağlı Google hesap kayıtlarını anında silebilir (**Play Console "Veri silme yolu sağlıyor musunuz?" → `Evet`**).

Diğer tüm kategoriler (**Konum, Sağlık ve fitness, Mesajlar, Fotoğraflar ve videolar, Ses dosyaları, Dosyalar ve dokümanlar, Takvim, Kişiler, Web'de gezinme, Çökme günlükleri**) → **Toplanmıyor**.
