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

## 1B. Zorunlu "Sıfırdan Yetiştir → 8 Boyutlu Araştır → Karar Ver → Üret" İşletim Sistemi (EAÜ / TRDP — 2026-12-15)
Bu şirkette hiçbir alt ajana/departmana doğrudan *"Hadi şu optimizasyon ekranını kodla"*, *"Hadi maskot/ikon çiz"*, *"Hadi şu oyun profilini ekle"* şeklinde ön araştırmasız emir verilmez (tam protokol: `..\.agents\skills\gorev-oncesi-yetistirme-ve-arastirma\SKILL.md`):
1. **Rol Yetiştirme:** Görevlendirilen alt ajana önce mobil performans/Android Game Mode API dünya standartları, "sahte RAM boost" gibi reddedilecek amatör hatalar ve sıfır-ban güvenlik çıtası öğretilir.
2. **8 Boyutlu Ön Araştırma Soruları (Üretimden Önce Cevaplanacak):** *(1) Bu özellik/ekran/profil olayı nedir ve oyuncuda hangi gerçek ısınma/FPS/pil sorununu çözer? (2) Nasıl araştırılır & Google Play/App Store'daki en iyi 3–5 rakip uygulama bunu nasıl yapıyor, kullanıcılar neyden şikayet ediyor? (3) En doğru güncel Android/iOS/Flutter/Kotlin yöntemi nedir? (4) En iyi siteler, cihaz/SoC benchmark veritabanları, AI platformları ve açık kaynak GitHub repoları nelerdir? (5) Hüseyin Bey'i hiç uğraştırmadan hangi araç/test/veri otomasyonu bağlanabilir? (6) Bu özellik nasıl ölçülebilir kullanıcı tutundurma, organik paylaşım, mağaza puanı ve abonelik/pro geliri getirir? (7) Seçim kriterlerimiz ve kırmızı çizgilerimiz (%100 sıfır ban, AGPL/SSPL yasağı, Play Store uyumu, gizlilik) nelerdir? (8) Artı/eksi analizli 2–3 seçenek ve 1 tavsiye edilen karar nedir?*
3. **Karar Kapısı, Öz-Denetim & Hafıza:** Sorular cevaplanıp karar kilitlenmeden (mimari, tasarım/marka kimliği, gelir modeli veya yeni araç/maliyet kararlarında Hüseyin Bey'e sade dille sunulup onay alınmadan) **üretime geçilmez**. Çıktı dünya standardıyla kıyaslanır; öğrenilenler `RESEARCH_AND_DEV.md` ve `EXPERIENCE.md` defterlerine işlenir. *(Küçük hata/JSON düzeltmelerinde 3 soruluk Mini-Kapı yeterlidir.)*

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
2. **Ürün → HQ Senkronu:** Önemli bir özellik, cihaz/oyun profili desteği veya yayınlanabilir kilometre taşı tamamlandığında `C:\Users\husey\.gemini\antigravity\scratch\HuseyinDevHQ\projects\mobile-game-optimizer.md` içindeki **"Duyurulabilir Yenilikler"** kutusuna tarih + 2–3 satırlık özet not ekle.
3. Kısaca ne yaptığını özetle.
4. En sonda sıradaki iş için **Önerilen Model & Çaba** + **Yeni Sohbette Yapıştırılacak Komut** bloğunu ver.
