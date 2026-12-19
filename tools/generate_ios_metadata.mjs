#!/usr/bin/env node
// Generates 10-locale Apple App Store Connect metadata under fastlane/metadata/ios/
import { mkdirSync, writeFileSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const outRoot = join(root, "fastlane", "metadata", "ios");
mkdirSync(outRoot, { recursive: true });

writeFileSync(join(outRoot, "privacy_url.txt"), "https://huseyinyalciinn.github.io/FrameSafe/privacy/\n", "utf8");
writeFileSync(join(outRoot, "support_url.txt"), "https://huseyinyalciinn.github.io/FrameSafe/support/\n", "utf8");
writeFileSync(join(outRoot, "marketing_url.txt"), "https://huseyinyalciinn.github.io/FrameSafe/\n", "utf8");

const LEGAL_FOOTER =
  "\n\nPrivacy Policy: https://huseyinyalciinn.github.io/FrameSafe/privacy/\n" +
  "Terms of Use (EULA): https://huseyinyalciinn.github.io/FrameSafe/terms/\n" +
  "FpsPal is an independent companion guide and is not affiliated with or endorsed by any game publisher.";

const LOCALES = {
  "en-US": {
    name: "FpsPal: Game Settings Guide",
    subtitle: "Thermal & 120Hz Game Settings",
    keywords: "fps,thermal,graphics,120hz,display,gaming,settings,frame,rate,battery,heat,widget,dock,cockpit",
    promotional_text: "Hardware-matched graphics recipes, Dynamic Island match cockpit, and ProMotion readiness X-Ray with zero ads.",
    description:
      "FpsPal detects your device's real chip, Metal GPU, memory, 60Hz or 120Hz ProMotion display, and official thermal state to recommend comfortable in-game graphics and frame-rate recipes.\n\n" +
      "NATIVE GAMING COCKPIT\n" +
      "- Automatic chip & ProMotion refresh rate matching across 13 popular competitive titles.\n" +
      "- Dynamic Island & Lock Screen Live Activity: switch between Cool & Battery, Balanced Smooth, and Max Stable FPS without leaving your match.\n" +
      "- Home Screen & Lock Screen Game Dock Widgets showing live thermal readiness.\n" +
      "- Gaming Readiness X-Ray: alerts you when Low Power Mode silently caps 120Hz displays to 60Hz or when low free storage risks shader stutters.\n" +
      "- On-device Match Thermal & Battery History chart with shareable OLED match cards.\n\n" +
      "HONEST & PRIVATE\n" +
      "- Zero ads, zero tracking, zero game file modification.\n" +
      "- Optional FpsPal Elite Pro unlocks 90-day thermal history, 3 OLED themes, Gold share cards, and unlimited pinned games. Subscriptions auto-renew unless canceled at least 24 hours before period end." +
      LEGAL_FOOTER,
    release_notes: "Initial release for iOS & iPadOS with 13 supported games, Dynamic Island match cockpit, Home/Lock Screen widgets, and 5 UI languages.",
  },
  "tr-TR": {
    name: "FpsPal: Oyun Ayar Rehberi",
    subtitle: "Termal & 120Hz Oyun Ayarları",
    keywords: "fps,termal,grafik,120hz,oyun,ayar,pil,isinma,widget,kokpit,kare,hizi,rehber,akici",
    promotional_text: "Cihazının çipine özel oyun ayar reçeteleri, Dinamik Ada kokpiti ve sıfır reklamlı oyun hazırlık röntgeni.",
    description:
      "FpsPal cihazının gerçek çipini, Metal GPU'sunu, belleğini, 60Hz veya 120Hz ProMotion ekranını ve resmi termal durumunu okuyarak uzun maçlarda daha serin ve stabil oynaman için oyun içi ayar reçeteleri sunar.\n\n" +
      "YEREL OYUNCU KOKPİTİ\n" +
      "- 13 popüler rekabetçi oyun için 3 konfor modu: Serin & Uzun Pil, Dengeli Akıcı ve Maks Stabil FPS.\n" +
      "- Dinamik Ada ve Kilit Ekranı Canlı Etkinliği ile oyundan çıkmadan mod değiştir.\n" +
      "- Ana Ekran ve Kilit Ekranı Hızlı Oyun Widget'ları.\n" +
      "- Oyun Hazırlık Röntgeni: 120Hz ekranı 60Hz'e kilitleyen Düşük Güç Modu ve düşük boş depolama uyarıları.\n" +
      "- Cihaz içi Maç Termal & Pil Karnesi ve paylaşılabilir OLED maç kartları.\n\n" +
      "DÜRÜST & GİZLİLİK ODAKLI\n" +
      "- Sıfır reklam, sıfır izleme, oyun dosyalarına sıfır müdahale.\n" +
      "- İsteğe bağlı FpsPal Elit Pro: 90 günlük grafik, 3 OLED tema ve sınırsız sabit oyun. Abonelikler dönem bitiminden en az 24 saat önce iptal edilmezse otomatik yenilenir." +
      LEGAL_FOOTER,
    release_notes: "13 oyun, Dinamik Ada kokpiti, Ana/Kilit Ekranı widget'ları ve 5 arayüz diliyle ilk sürüm.",
  },
  id: {
    name: "FpsPal: Panduan Setting Game",
    subtitle: "Setting Termal & 120Hz Game",
    keywords: "fps,termal,grafis,120hz,game,setting,baterai,panas,widget,kokpit,panduan,lancar",
    promotional_text: "Resep setting grafis sesuai chip perangkat, kokpit Dynamic Island, dan cek kesiapan game tanpa iklan.",
    description:
      "FpsPal membaca chip, Metal GPU, memori, layar 60Hz atau 120Hz ProMotion, dan status termal resmi perangkatmu untuk memberikan resep pengaturan dalam game yang lebih sejuk dan stabil.\n\n" +
      "- 13 game populer dengan 3 mode kenyamanan: Sejuk & Hemat Baterai, Seimbang Lancar, FPS Stabil Maks.\n" +
      "- Dynamic Island & Widget Layar Utama untuk cek kesiapan termal dan ganti mode cepat.\n" +
      "- Cek Kesiapan Game: peringatan Mode Daya Rendah (60Hz) dan ruang penyimpanan rendah.\n" +
      "- Riwayat termal & baterai pasca-match di perangkat.\n" +
      "- Tanpa iklan, tanpa pelacakan, tanpa menyentuh file game. FpsPal Elit Pro opsional diperpanjang otomatis kecuali dibatalkan 24 jam sebelumnya." +
      LEGAL_FOOTER,
    release_notes: "Rilis perdana dengan 13 game, kokpit Dynamic Island, widget layar utama, dan 5 bahasa aplikasi.",
  },
  "pt-BR": {
    name: "FpsPal: Ajustes para Jogos",
    subtitle: "Ajustes Térmicos e 120Hz",
    keywords: "fps,termico,graficos,120hz,jogos,ajustes,bateria,calor,widget,painel,fluido,guia",
    promotional_text: "Receitas de gráficos sob medida para o chip do aparelho, Dynamic Island e raio-x de prontidão sem anúncios.",
    description:
      "O FpsPal lê o chip real, Metal GPU, memória, tela de 60Hz ou 120Hz ProMotion e estado térmico oficial para sugerir ajustes no jogo que mantêm partidas longas mais frias e estáveis.\n\n" +
      "- 13 jogos populares com 3 modos: Frio & Bateria, Equilibrado Fluido e FPS Estável Máx.\n" +
      "- Dynamic Island e Widgets na Tela Inicial para acompanhar o estado térmico.\n" +
      "- Raio-X de Prontidão: avisa sobre Modo Pouca Energia (limite de 60Hz) e pouco espaço livre.\n" +
      "- Histórico térmico e de bateria salvo no aparelho com cartão compartilhável.\n" +
      "- Sem anúncios, sem rastreamento, sem mexer nos arquivos do jogo. O FpsPal Elite Pro opcional renova automaticamente salvo cancelamento 24 horas antes." +
      LEGAL_FOOTER,
    release_notes: "Lançamento inicial com 13 jogos, Dynamic Island, widgets e interface em 5 idiomas.",
  },
  "es-MX": {
    name: "FpsPal: Ajustes para Juegos",
    subtitle: "Ajustes Térmicos y 120Hz",
    keywords: "fps,termico,graficos,120hz,juegos,ajustes,bateria,calor,widget,panel,fluido,guia",
    promotional_text: "Recetas de gráficos según tu chip, panel Dynamic Island y chequeo de juego sin anuncios.",
    description:
      "FpsPal detecta el chip, GPU Metal, memoria, pantalla de 60Hz o 120Hz ProMotion y estado térmico oficial para recomendar ajustes dentro del juego más frescos y estables.\n\n" +
      "- 13 juegos populares con 3 modos: Fresco y Batería, Equilibrado Fluido y FPS Estables Máx.\n" +
      "- Dynamic Island y Widgets de Pantalla de Inicio.\n" +
      "- Chequeo de Juego: alerta cuando Ahorrar batería limita 120Hz a 60Hz o falta espacio libre.\n" +
      "- Historial térmico y de batería local con tarjetas compartibles.\n" +
      "- Sin anuncios, sin rastreo, sin tocar archivos del juego. FpsPal Elite Pro opcional se renueva automáticamente salvo cancelación 24 horas antes." +
      LEGAL_FOOTER,
    release_notes: "Lanzamiento inicial con 13 juegos, Dynamic Island, widgets e interfaz en 5 idiomas.",
  },
  hi: {
    name: "FpsPal: गेम सेटिंग्स गाइड",
    subtitle: "थर्मल और 120Hz गेम सेटिंग्स",
    keywords: "fps,thermal,graphics,120hz,gaming,settings,battery,heat,widget,guide,smooth,frame",
    promotional_text: "डिवाइस चिप के अनुसार गेम ग्राफ़िक्स रेसिपी, Dynamic Island कॉकपिट और बिना विज्ञापन के गेम रेडीनेस चेक।",
    description:
      "FpsPal आपके डिवाइस के चिप, Metal GPU, मेमोरी, 60Hz या 120Hz ProMotion डिस्प्ले और आधिकारिक थर्मल स्थिति के आधार पर गेम के अंदर सही ग्राफ़िक्स और FPS सेटिंग्स सुझाता है।\n\n" +
      "- 13 लोकप्रिय गेम्स और 3 कम्फर्ट मोड: Cool & Battery, Balanced Smooth, Max Stable FPS।\n" +
      "- Dynamic Island और होम स्क्रीन विजेट।\n" +
      "- लो पावर मोड (60Hz सीमा) और कम स्टोरेज की चेतावनी।\n" +
      "- कोई विज्ञापन नहीं, कोई ट्रैकिंग नहीं, गेम फ़ाइलों में कोई बदलाव नहीं। वैकल्पिक FpsPal Elite Pro अवधि समाप्त होने से 24 घंटे पहले रद्द न करने पर स्वतः नवीनीकृत होता है।" +
      LEGAL_FOOTER,
    release_notes: "13 गेम्स, Dynamic Island कॉकपिट और विजेट के साथ पहला संस्करण।",
  },
  vi: {
    name: "FpsPal: Cài Đặt Đồ Họa Game",
    subtitle: "Cài Đặt Nhiệt & 120Hz Game",
    keywords: "fps,nhiet,dohoa,120hz,game,caidat,pin,nong,widget,huongdan,khunghinh,on",
    promotional_text: "Gợi ý cài đặt đồ họa theo chip thật, bảng điều khiển Dynamic Island và kiểm tra sẵn sàng không quảng cáo.",
    description:
      "FpsPal nhận diện chip, Metal GPU, bộ nhớ, màn hình 60Hz hoặc 120Hz ProMotion và trạng thái nhiệt chính thức để đề xuất cài đặt trong game mát và ổn định hơn.\n\n" +
      "- 13 tựa game phổ biến với 3 chế độ thoải mái.\n" +
      "- Dynamic Island và Widget Màn Hình Chính.\n" +
      "- Cảnh báo Chế độ Nguồn điện Thấp (giới hạn 60Hz) và bộ nhớ trống thấp.\n" +
      "- Không quảng cáo, không theo dõi, không can thiệp tệp game. Gói FpsPal Elite Pro tùy chọn tự động gia hạn trừ khi hủy trước 24 giờ." +
      LEGAL_FOOTER,
    release_notes: "Phiên bản đầu tiên với 13 game, Dynamic Island và widget màn hình chính.",
  },
  th: {
    name: "FpsPal: คู่มือตั้งค่าเกม",
    subtitle: "ตั้งค่าความร้อนและ 120Hz",
    keywords: "fps,thermal,graphics,120hz,gaming,settings,battery,heat,widget,guide,frame,smooth",
    promotional_text: "สูตรตั้งค่ากราฟิกตามชิปจริง ค็อกพิต Dynamic Island และตรวจความพร้อมก่อนเล่นแบบไม่มีโฆษณา",
    description:
      "FpsPal ตรวจสอบชิป, Metal GPU, หน่วยความจำ, หน้าจอ 60Hz หรือ 120Hz ProMotion และสถานะความร้อนอย่างเป็นทางการเพื่อแนะนำการตั้งค่าในเกมที่เย็นและลื่นไหลกว่า\n\n" +
      "- รองรับ 13 เกมยอดนิยมพร้อมโหมดความสบาย 3 แบบ\n" +
      "- Dynamic Island และวิดเจ็ตหน้าจอโฮม\n" +
      "- แจ้งเตือนโหมดประหยัดพลังงาน (ล็อก 60Hz) และพื้นที่เก็บข้อมูลเหลือน้อย\n" +
      "- ไม่มีโฆษณา ไม่มีการติดตาม ไม่แก้ไขไฟล์เกม แพ็กเกจ FpsPal Elite Pro ต่ออายุอัตโนมัติหากไม่ยกเลิกล่วงหน้า 24 ชั่วโมง" +
      LEGAL_FOOTER,
    release_notes: "เวอร์ชันแรกพร้อม 13 เกม, Dynamic Island และวิดเจ็ตหน้าจอโฮม",
  },
  "ar-SA": {
    name: "FpsPal: دليل إعدادات الألعاب",
    subtitle: "إعدادات الحرارة و120Hz",
    keywords: "fps,thermal,graphics,120hz,gaming,settings,battery,heat,widget,guide,frame,smooth",
    promotional_text: "وصفات إعدادات رسوميات مخصصة لمعالج جهازك، ولوحة Dynamic Island وفحص الجاهزية بدون إعلانات.",
    description:
      "يقرأ FpsPal المعالج الحقيقي ورسوميات Metal والذاكرة وشاشة 60Hz أو 120Hz ProMotion وحالة الحرارة الرسمية ليقترح إعدادات داخل اللعبة تحافظ على البرودة والاستقرار.\n\n" +
      "- 13 لعبة شهيرة مع 3 أوضاع للراحة.\n" +
      "- Dynamic Island وودجت الشاشة الرئيسية.\n" +
      "- تنبيه وضع الطاقة المنخفضة (تقييد 60Hz) وانخفاض المساحة التخزينية.\n" +
      "- بدون إعلانات، بدون تتبع، ولا يعدل ملفات الألعاب. يتجدد اشتراك FpsPal Elite Pro الاختياري تلقائياً ما لم يُلغَ قبل 24 ساعة." +
      LEGAL_FOOTER,
    release_notes: "الإصدار الأول مع 13 لعبة ولوحة Dynamic Island وودجت الشاشة الرئيسية.",
  },
  ru: {
    name: "FpsPal: Настройки графики игр",
    subtitle: "Термо-профили и 120 Гц",
    keywords: "fps,thermal,graphics,120hz,gaming,settings,battery,heat,widget,guide,frame,smooth",
    promotional_text: "Рецепты настроек графики под ваш чип, кокпит Dynamic Island и проверка готовности без рекламы.",
    description:
      "FpsPal определяет реальный чип, Metal GPU, память, экран 60 Гц или 120 Гц ProMotion и официальный тепловой статус, чтобы рекомендовать комфортные игровые настройки.\n\n" +
      "- 13 популярных игр и 3 режима комфорта.\n" +
      "- Dynamic Island и виджеты экрана «Домой».\n" +
      "- Предупреждения о режиме энергосбережения (ограничение 60 Гц) и нехватке памяти.\n" +
      "- Без рекламы, без трекинга, без вмешательства в файлы игр. Подписка FpsPal Elite Pro продлевается автоматически, если не отменена за 24 часа." +
      LEGAL_FOOTER,
    release_notes: "Первый релиз: 13 игр, Dynamic Island, виджеты и 5 языков интерфейса.",
  },
};

for (const [locale, data] of Object.entries(LOCALES)) {
  const dir = join(outRoot, locale);
  mkdirSync(dir, { recursive: true });
  for (const [key, value] of Object.entries(data)) {
    writeFileSync(join(dir, `${key}.txt`), `${value}\n`, "utf8");
  }
}

console.log(`Generated ${Object.keys(LOCALES).length} iOS App Store metadata locales under fastlane/metadata/ios/`);
