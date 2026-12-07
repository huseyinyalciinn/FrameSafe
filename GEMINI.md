# MobileGameOptimizer — Cihaz & Oyun Bazlı Mobil Optimizasyon Uygulaması

Bu çalışma alanı yalnızca **Mobil Oyun Optimizasyon Uygulaması**nın teknik fizibilitesi, cihaz/oyun profil veritabanı, kaynak kodu, testleri ve mağaza (Google Play / App Store) paketleme süreçleri için kullanılır.

> **Sorumluluk Ayrımı:** Sosyal medya duyuruları, büyüme, oyuncu topluluğu pazarlaması ve hesap takibi **`C:\Users\husey\.gemini\antigravity\scratch\HuseyinDevHQ`** üzerinden yürütülür. Önemli sürüm ve kilometre taşları `HuseyinDevHQ\projects\mobile-game-optimizer.md` kartına işlenir.

## 1. Ürün Vizyonu ve Kırmızı Çizgiler
- **Çekirdek Değer:** Kullanıcının telefonunun **marka, model, işlemci (SoC), GPU, RAM ve Android/OS sürümünü** otomatik okuyarak oynadığı oyuna göre (FPS, sıcaklık, pil, akıcılık dengesi) en konforlu ayar profilini sunmak.
- **%100 Güvenlik & Sıfır Ban Kuralı (Kırmızı Çizgi):**
  - Hiçbir oyunun `Android/data`, `obb`, bellek (RAM) veya `.ini`/binary dosyalarına root'suz/izinsiz müdahale edilmez, hile/anti-cheat tetikleyecek yama yapılmaz.
  - Yalnızca **tamamen meşru yöntemler** kullanılır: (1) Cihaz+Oyun için doğrulanmış oyun içi ayar reçetesi (grafik, FPS, anti-aliasing, gölge, yenileme hızı), (2) Resmi Android Game Mode / Game Dashboard / pil / ekran yenileme / arka plan bildirim/DND kısayolları, (3) Gerçek zamanlı termal/pil/RAM sağlık kontrolü ve topluluk onaylı profil puanlaması.
- **Dürüstlük İlkesi:** PulseWin11 felsefesiyle "sahte RAM boost / mucizevi +100 FPS" yalanı asla kullanılmaz; gerçek donanım sınırları içinde en akıcı ve en az ısınan konforlu deneyim sunulur.
- **Bütçe Kuralı:** Önce ücretsiz ve açık kaynak araçlar; ücretli servis veya Google Play (~\$25 tek seferlik) için önce Hüseyin'den onay alınır.

## 2. Üç Kalıcı Defter
1. **`STATE.md`:** Seçilen teknoloji, cihaz tespit modülü, oyun profil şeması ve mevcut aşama.
2. **`EXPERIENCE.md`:** Android sürüm kısıtları (Android 11–16 scoped storage, GameManager API), cihaz/SoC eşleştirme dersleri ve Play Store politika notları.
3. **`RESEARCH_AND_DEV.md`:** Android Game Mode API dokümanları, popüler mobil oyunların ayar matrisleri, SoC performans katmanları (Snapdragon / Dimensity / Exynos / Tensor / Apple A-serisi) ve topluluk profil doğrulama modelleri.

## 3. Model & Çaba (Effort) Optimizasyonu
- **Flash · Düşük:** Oyun/cihaz JSON veri ekleme, metin/çeviri düzenleme, durum güncelleme.
- **Standart · Orta:** Cihaz bilgi okuma modülü, profil eşleştirme motoru, UI ekranları, testler.
- **Pro · Yüksek:** İlk ürün keşfi (`/grill-me`), Android/iOS teknik fizibilite + mağaza politika denetimi, veritabanı & profil öneri mimarisi.

## 4. Zorunlu İş-Sonu Devir (Handoff) Protokolü
Her görev bittiğinde:
1. `STATE.md`, `BACKLOG.md` (ve yeni ders varsa `EXPERIENCE.md` / `RESEARCH_AND_DEV.md`) dosyalarını güncelle.
2. Kısaca ne yaptığını özetle.
3. En sonda sıradaki iş için **Önerilen Model & Çaba** + **Yeni Sohbette Yapıştırılacak Komut** bloğunu ver.
