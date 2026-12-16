# FrameSafe — Google Play Data Safety (Veri Güvenliği) Form Cevapları (`v0.2.0`)

> **Tarih:** 2026-12-16 · **Kaynak doğrulama:** `CommunityVoteRepository.kt`, `CommunityVoteModels.kt` (`DeviceVoteBucketer`), `AndroidCatalogStorage.kt`, `backend/framesafe-worker/worker.js`, `AndroidManifest.xml`
> **İlke:** Beyan, koddaki gerçek davranışla birebir aynı olmalı. Şüpheli durumda **daha fazla beyan** tercih edilir (eksik beyan = kaldırma riski; fazla beyan = risk yok).

> [!IMPORTANT]
> PRD'deki MVP notu *"No data collected"* **artık geçerli değil.** `v0.2.0` topluluk oylaması, cihazdan çıkan ve sunucuda saklanan veri üretir (oy + takma adlı oy anahtarı). Google, takma adlı (pseudonymous) ve hash'lenmiş tanımlayıcıları "anonim" saymaz; bu yüzden beyan edilmelidir.

---

## 1. Cihazdan Çıkan Veri Akışlarının Envanteri

| Akış | Ne gönderiliyor? | Nereye? | Saklama | Kişiye bağlanabilir mi? |
| :--- | :--- | :--- | :--- | :--- |
| **Oy gönderme** (`POST /v1/votes`, kullanıcı butona basınca) | `profileId` (ör. `pubg_tier_b_balanced_v1`), `socKey` (ör. `exynos_9820`), `tier`, `vote` (`STABLE`/`HEATED`), `voterHash`, `appVersion` | Cloudflare Workers + D1 (`framesafe-api.huseyinyalciinn.workers.dev`) | `profile_votes` tablosunda profil katalogda kaldıkça; `vote_tallies` toplam sayaçlar | Hayır. Ad, e-posta, hesap, `ANDROID_ID`, `AD_ID`, konum yok |
| `voterHash` | `SHA-256(yerelRastgeleTuz \| profileId \| socKey)` — her profil için farklı, profiller arası ilişkilendirilemez | Aynı | Oy kaydıyla birlikte | Takma adlı (yalnızca çift oyu önlemek için). Uygulama verisi silinince tuz yenilenir |
| **IP adresi (hız sınırı)** | Ham IP saklanmaz; `SHA-256(IP:saat:sabit)` kovası | D1 `rate_limits` | En fazla ~3 saat, sonra otomatik silinir | Pratikte hayır; saatlik tuzlu hash |
| **Oy özeti okuma** (`GET /v1/votes`) | `profileId`, `socKey`, `tier` sorgu parametreleri | Worker (edge cache) | Saklanmaz | Hayır |
| **Katalog manifest/JSON** (günde en fazla 1) | Standart HTTPS isteği, gövde yok | Worker manifest + `raw.githubusercontent.com` | Uygulama saklamaz (sağlayıcıların standart altyapı logları hariç) | Hayır |
| **Worker gözlemlenebilirlik logları** | `method`, `path`, `status`, `durationMs` | Cloudflare Workers Logs | Cloudflare saklama süresi | Hayır (IP/gövde loglanmıyor) |

**Cihazda kalan (beyan gerekmez):** donanım taraması (marka, model, SoC, GPU, RAM, Hz), pil sıcaklığı/termal durum, yüklü desteklenen oyun kontrolü, kontrol listesi ilerlemesi, dil, DND bayrağı, çevrimdışı oy kuyruğu. Hiçbiri sunucuya gönderilmez (yalnızca normalize `socKey` oy ile gider).

---

## 2. Play Console Form Cevapları (Adım Adım)

### Bölüm A — Veri toplama ve güvenlik
| Soru | Cevap |
| :--- | :--- |
| Uygulamanız gerekli kullanıcı veri türlerinden herhangi birini topluyor veya paylaşıyor mu? | **Evet** |
| Toplanan tüm kullanıcı verileri aktarım sırasında şifreleniyor mu? | **Evet** (istemci `https://` dışını reddeder) |
| Kullanıcıların verilerinin silinmesini istemesi için bir yol sağlıyor musunuz? | **`v0.2.0`: Hayır** — hesap olmadığı için bir oyu kişiyle eşleştiremeyiz (bkz. Not 2). "Oylarımı geri çek" özelliği yayınlanınca **Evet** olarak güncellenecek |

### Bölüm B — Veri türleri

| Kategori → Veri türü | Toplanıyor | Paylaşılıyor | Geçici (ephemeral) mi? | Zorunlu / İsteğe bağlı | Amaç |
| :--- | :-: | :-: | :-: | :--- | :--- |
| **Uygulama etkinliği → Diğer işlemler** *(Other actions — "Runs Smooth / Ran Hot" oyu, ilgili profil ve işlemci sınıfı)* | ✅ | ❌ | Hayır | **İsteğe bağlı** (yalnızca kullanıcı oy verirse) | Uygulama işlevselliği |
| **Cihaz veya diğer kimlikler** *(Device or other IDs — takma adlı `voterHash` + saatlik hash'lenmiş IP kovası)* | ✅ | ❌ | Hayır | **İsteğe bağlı** | Uygulama işlevselliği, Sahtekarlığı önleme / güvenlik / uygunluk |

Diğer tüm kategoriler (**Konum, Kişisel bilgiler, Finansal bilgiler, Sağlık ve fitness, Mesajlar, Fotoğraflar ve videolar, Ses dosyaları, Dosyalar ve dokümanlar, Takvim, Kişiler, Web'de gezinme, Uygulama bilgileri ve performansı [çökme/teşhis]**) → **Toplanmıyor**.

> [!NOTE]
> **Neden "Paylaşılıyor = Hayır"?** Cloudflare, verileri yalnızca bizim adımıza işleyen hizmet sağlayıcıdır (service provider). Google tanımına göre hizmet sağlayıcıya aktarım "paylaşım" sayılmaz.

### Bölüm C — Mağazada görünecek özet (beklenen)
- **Veri paylaşımı:** Üçüncü taraflarla veri paylaşılmaz
- **Toplanan veriler:** Uygulama etkinliği, Cihaz veya diğer kimlikler
- **Güvenlik:** Veriler aktarım sırasında şifrelenir

---

## 3. Notlar ve Karar Gerekçeleri

1. **Neden "Cihaz veya diğer kimlikler" beyan ediliyor?** `voterHash` yerel rastgele tuzdan türetilse de aynı kurulum + aynı profil için sabittir; Google bunu takma adlı tanımlayıcı sayar. Saatlik IP hash'i de güvenlik amaçlı saklanır (RAM'de anlık işlenmediği için "ephemeral" istisnasına girmez). Beyan etmemek ileride "yanıltıcı Data Safety" ihlali riskidir.
2. **Silme isteği:** Hesap olmadığı için bir oyu kişiyle eşleştiremeyiz; e-postayla gelen bir isteği doğrulayıp doğru kaydı bulmamız mümkün değil. Bu nedenle "Evet" demek yanıltıcı olur. Politikada dürüst yol anlatılır: uygulama verisini silmek veya uygulamayı kaldırmak yerel tuzu yok eder, eski oylar hiçbir cihaza bağlanamaz hale gelir ve yalnızca toplam sayaçlarda kalır. **Önerilen ürün iyileştirmesi (P3):** Ayarlar'a "Oylarımı geri çek" butonu + Worker'da `DELETE /v1/votes` (aynı `voterHash` ile). Yayınlanınca bu soru **Evet** yapılır ve mağazada "Veri silme isteği gönderebilirsiniz" rozeti görünür.
3. **Hesap silme zorunluluğu (Account deletion):** Uygulamada hesap oluşturma olmadığı için **geçerli değil**.
4. **Bağımsız güvenlik incelemesi (MASA):** Yapılmadı → işaretlenmez.
5. **Çocuklar:** Hedef kitle 13+; Aileler politikası kapsamı dışı.
6. **Tutarlılık zorunluluğu:** ✅ *`v0.2.1` (2026-12-16) ile uygulandı* — `community_vote_privacy_note` artık *"Anonim · Üyeliksiz · Kimlik ve konum yok"* / *"Anonymous · No account · No name, email or location"*; Ayarlar ekranına Gizlilik Politikası bağlantısı eklendi (User Data politikası: uygulama içinden erişilebilir olmalı).
7. **Gelecek sürümlerde yeniden değerlendirme tetikleyicileri:** Crash raporlama (Crashlytics vb.), analitik SDK, hesap/bulut senkronu, reklam veya yeni bir backend alanı eklendiğinde bu dosya ve Console beyanı **aynı PR'da** güncellenmeli.
