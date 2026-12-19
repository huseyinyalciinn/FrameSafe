# EAÜ 8 Boyutlu Ön Araştırma & Karar Kapısı — Katalog Dışı Özel Oyun Ekleme (`Custom Game Dock`)

> **Tarih:** 2026-12-19 · **Durum:** **KİLİTLENDİ — Kurucu Onayı: Seçenek B (`ACTION_PICK_ACTIVITY` — %0 Play Riski) + Genel Termal Konfor Rehberi + Maç Karnesi (`P4-4` sonrası sıradaki sprint)** · **Hedef Sürüm:** `v0.5.1`
> **Sorumlu Birimler:** `exec-ceo-office`, `platform-engineering`, `anti-cheat-legal`, `gamer-cockpit-ux`

---

## 1. Sorun & Oyuncu İhtiyacı (S1)
FpsPal bugün `<queries>` içinde tanımlı **10 ana oyun (+5 bölgesel paket)** için otomatik algılama ve 150 cihaz-özel ayar reçetesi sunar. Ancak oyuncuların telefonunda katalogda henüz olmayan oyunlar da (ör. *Wuthering Waves*, *Honor of Kings*, *Standoff 2*, *Clash Royale*, *Brawl/Racing* oyunları) bulunur. Oyuncu bu oyunları da **4×2 Ana Ekran Widget'ından** tek dokunuşla başlatmak ve **Aktif Oyun Kokpiti + Maç Sonu Termal Karnesi** almak ister.

---

## 2. Teknik Seçenekler & Google Play Politika Analizi (S2–S3–S7)

| Seçenek | Mekanizma | Artıları | Eksileri & Play Politika Riski |
| :--- | :--- | :--- | :--- |
| **Seçenek A — `<queries>` `MAIN + LAUNCHER` + Uygulama İçi Seçici** | Manifest'e `<intent><action MAIN/><category LAUNCHER/></intent>` eklenir; kullanıcı uygulama içindeki listeden oyununu seçer | Tek ekranlı şık OLED oyun seçici; `QUERY_ALL_PACKAGES` izni gerekmez; seçilen oyunun ikonu ve adı okunabilir | Google Play inceleyicileri geniş `MAIN/LAUNCHER` sorgusunu bazen hassas cihaz envanteri açısından sorgulayabilir; uygulama içi seçicide *yalnızca kullanıcının seçtiği* oyunların kaydedildiği ve sunucuya gönderilmediği açıkça belgelenmelidir |
| **Seçenek B — Sistem `ACTION_PICK_ACTIVITY` Seçicisi *(En Güvenli / Tavsiye Edilen)*** | Android sisteminin kendi uygulama seçici penceresi (`Intent.ACTION_PICK_ACTIVITY` + `MAIN/LAUNCHER`) açılır; manifest'e geniş `<queries>` eklenmez | **%0 Play Politika inceleme riski**, sıfır ek manifest sorgusu, sıfır cihaz envanteri okuma; Android yalnızca kullanıcının seçtiği tek uygulamanın paketini geri döndürür | Seçim ekranının görsel tasarımı Android sistemine (Samsung/Xiaomi/AOSP) aittir; FpsPal OLED temasında değildir |
| **Seçenek C — `QUERY_ALL_PACKAGES` İzni *(REDDEDİLDİ)*** | Tüm yüklü paketleri okuma izni | Tüm uygulamaları görür | **Google Play politikasına aykırıdır** (yalnızca ana ekran başlatıcısı, antivirüs, dosya yöneticisi ve tarayıcılar için izin verilir); kesin red/kaldırma riski taşır |

---

## 3. Data Safety, AAB Boyutu & Birim Ekonomisi Etkisi (S6–S7)
- **Data Safety Etkisi:** Kullanıcının dock'a eklediği özel oyun listesi **%100 cihaz içinde** (`SharedPreferences` / `DataStore`) saklanır, sunucuya gönderilmez → Google Play Data Safety formunda "Toplanıyor" sayılmaz.
- **AAB Boyutu Etkisi:** Sıfır ek kütüphane (`+10–15 KB` Kotlin/XML); `<3,5 MiB` bütçesini etkilemez.
- **GLTF & Gelir Etkisi (S6):** Katalog dışı oyunları da FpsPal üzerinden başlatabilen oyuncunun günlük oyun giriş sayısı (**GLTF**) artar; maç karnesi ve 7/90 günlük termal geçmiş her oyunda çalıştığı için `FpsPal Pro` değer önerisi güçlenir.

---

## 4. Öneri & Kurucu Karar Kapısı (Hüseyin Bey'e 3 Soru)

**Teknik Öneri:** Kapalı test → Üretime Erişim geçişi tamamlanana kadar **Seçenek B (`ACTION_PICK_ACTIVITY`)** ile %0 Play politika riskiyle çıkmak; Üretime Erişim sonrası ihtiyaç duyulursa **Seçenek A**'yı değerlendirmek.

1. **Seçim Yöntemi:** %0 Play inceleme riskli sistem seçicisi (**Seçenek B**) mi, yoksa FpsPal OLED temalı uygulama içi liste (**Seçenek A**) mi tercih edilsin?
2. **Özel Oyunlar İçin Ayar Reçetesi:** Katalog dışı eklenen oyunlarda yalnızca **Hızlı Başlat + Bildirim Kokpiti + Maç Karnesi** mi olsun, yoksa genel bir *"Genel Termal Konfor Rehberi (Serin/Dengeli/Maks)"* kartı da gösterilsin mi?
3. **Zamanlama:** Özel Oyun Ekleme `v0.4.1` olarak mı yoksa `v0.5.0` (Canavar Modu) ile birlikte mi planlansın?
