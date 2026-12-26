#!/usr/bin/env node
// FpsPal static site generator for GitHub Pages ($0 hosting).
// Single source of truth -> site/: 6 localized landing pages with reciprocal
// hreflang + canonical, MobileApplication JSON-LD, /privacy/, sitemap.xml,
// robots.txt, 404.html. No external fonts, scripts, cookies or analytics.
// Usage: node tools/build_site.mjs          (writes site/)
//        node tools/build_site.mjs --check  (fails if site/ is out of date)
import { mkdirSync, writeFileSync, readFileSync, existsSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const outDir = join(root, "site");

// Change this single line if the GitHub repo is renamed or a custom domain is added.
export const SITE_URL = "https://huseyinyalciinn.github.io/FrameSafe/";
const BRAND = "FpsPal";
const PACKAGE_ID = "com.huseyindev.framesafe";
const VERSION = "0.6.0";
const LAST_MOD = "2026-12-26";
const PLAY_LIVE = false; // flip to true once the public production listing is open to everyone
const PLAY_CLOSED_TEST = true; // Google Play Closed Test (Alpha) is live
const TEST_GROUP_URL = "https://groups.google.com/g/framesafe-testers/about";
const TEST_OPTIN_URL = `https://play.google.com/apps/testing/${PACKAGE_ID}`;
const PLAY_URL = `https://play.google.com/store/apps/details?id=${PACKAGE_ID}&utm_source=web&utm_medium=landing&utm_campaign=seo`;
const GITHUB_URL = "https://github.com/huseyinyalciinn/FrameSafe";
const CONTACT = "huseyinyalciinn@gmail.com";

const GAMES =
  "PUBG Mobile / BGMI, Call of Duty: Mobile (Garena, VNG), Mobile Legends: Bang Bang, Honor of Kings, Wuthering Waves, Standoff 2, Free Fire, Genshin Impact, Brawl Stars, League of Legends: Wild Rift, eFootball, Roblox, EA SPORTS FC Mobile";

export const LOCALES = [
  {
    code: "en", hreflang: "en", path: "", ogLocale: "en_US", label: "English",
    title: `${BRAND}: Game Settings Guide for Android`,
    description: "FpsPal reads your phone's chipset, GPU, RAM and temperature and shows which in-game settings keep long matches smoother and cooler. No root, no ads.",
    h1: "In-game settings matched to your phone",
    lead: "FpsPal reads your real hardware and tells you which options to pick in your game's own settings menu, so long matches stay smoother, cooler and steadier. It never touches game files.",
    ctaSoon: "Coming soon to Google Play", ctaPlay: "Get it on Google Play", ctaSource: "View on GitHub",
    ctaTestGroup: "1) Join Google Test Group", ctaTestPlay: "2) Join Closed Test on Google Play",
    testHint: "Google Play closed test is live: join the Google Group in step 1 first so Play unlocks step 2.",
    howTitle: "How it works",
    how: [
      "Detects brand, model, chipset (SoC), GPU, RAM, refresh rate and Android version. No special permission.",
      "Matches your chipset to a performance class and picks a settings recipe for your game.",
      "Choose a comfort mode: Cool & Battery, Balanced Smooth or Max Stable FPS, then follow the step-by-step checklist.",
    ],
    safeTitle: "Safe and transparent",
    safe: [
      "Never modifies game files, OBB data or game memory. No root, no mods.",
      "No ads, no trackers, no advertising ID; start right away with no sign-up required.",
      "Checks only whether supported games are installed. It does not scan your app list.",
      "Works offline. The settings database refreshes at most once a day.",
    ],
    honestTitle: "Honest by design",
    honest: "FpsPal cannot raise your phone's hardware limits. It helps you pick settings that avoid overheating, sudden frame drops and fast battery drain.",
    gamesTitle: "Supported games",
    gamesNote: "New games and devices arrive through database updates.",
    langNote: "App interface: English, Turkish, Indonesian, Portuguese (Brazil) and Spanish.",
    privacy: "Privacy Policy", terms: "Terms of Use", support: "Support", guides: "Chipset Guides", contact: "Contact",
    disclaimer: "FpsPal is an independent tool and is not affiliated with, endorsed by or sponsored by any game publisher. All game names and trademarks belong to their respective owners.",
    langMenu: "Language",
  },
  {
    code: "tr", hreflang: "tr", path: "tr/", ogLocale: "tr_TR", label: "Türkçe",
    title: `${BRAND}: Android Oyun Ayar Rehberi`,
    description: "FpsPal telefonunun işlemcisini, GPU'sunu, RAM'ini ve sıcaklığını okur; uzun maçları daha akıcı ve serin tutan oyun içi ayarları gösterir. Root yok, reklam yok.",
    h1: "Telefonuna özel oyun içi ayarlar",
    lead: "FpsPal gerçek donanımını okur ve oyunun kendi ayar menüsünde hangi seçenekleri seçmen gerektiğini gösterir; uzun maçlar daha akıcı, daha serin ve daha stabil geçer. Oyun dosyalarına asla dokunmaz.",
    ctaSoon: "Yakında Google Play'de", ctaPlay: "Google Play'den edinin", ctaSource: "GitHub'da incele",
    ctaTestGroup: "1) Google Test Grubuna Katıl", ctaTestPlay: "2) Google Play Kapalı Testine Katıl",
    testHint: "Google Play kapalı testi açık: Play indirme sayfasının açılması için önce 1. adımdan Google Grubuna katılın.",
    howTitle: "Nasıl çalışır?",
    how: [
      "Marka, model, işlemci (SoC), GPU, RAM, yenileme hızı ve Android sürümünü tanır. Özel izin gerekmez.",
      "İşlemcini bir performans sınıfıyla eşleştirir ve oyunun için ayar reçetesi seçer.",
      "Konfor modunu seç: Serin & Uzun Pil, Dengeli Akıcı veya Maksimum Stabil FPS; ardından adım adım kontrol listesini izle.",
    ],
    safeTitle: "Güvenli ve şeffaf",
    safe: [
      "Oyun dosyalarını, OBB verisini veya oyun belleğini asla değiştirmez. Root yok, mod yok.",
      "Reklam yok, takip aracı yok, reklam kimliği yok; üyelik zorunlu olmadan hemen başlar.",
      "Yalnızca desteklenen oyunların yüklü olup olmadığına bakar; uygulama listeni taramaz.",
      "Çevrimdışı çalışır. Ayar veritabanı günde en fazla bir kez yenilenir.",
    ],
    honestTitle: "Dürüst tasarım",
    honest: "FpsPal telefonunun donanım sınırlarını yükseltemez. Isınmayı, ani kare düşüşlerini ve hızlı pil tüketimini önleyen ayarları seçmene yardım eder.",
    gamesTitle: "Desteklenen oyunlar",
    gamesNote: "Yeni oyunlar ve cihazlar veritabanı güncellemeleriyle eklenir.",
    langNote: "Uygulama arayüzü: Türkçe, İngilizce, Endonezce, Portekizce (Brezilya) ve İspanyolca.",
    privacy: "Gizlilik Politikası", terms: "Kullanım Koşulları", support: "Destek", guides: "İşlemci Rehberleri", contact: "İletişim",
    disclaimer: "FpsPal bağımsız bir araçtır; hiçbir oyun yayıncısıyla bağlantılı değildir, onlar tarafından onaylanmamış veya desteklenmemiştir. Tüm oyun adları ve ticari markalar sahiplerine aittir.",
    langMenu: "Dil",
  },
  {
    code: "id", hreflang: "id", path: "id/", ogLocale: "id_ID", label: "Bahasa Indonesia",
    title: `${BRAND}: Panduan Setting Game Android`,
    description: "FpsPal membaca chipset, GPU, RAM dan suhu HP kamu, lalu menunjukkan setting grafik game agar match panjang lebih lancar dan adem. Tanpa root, tanpa iklan.",
    h1: "Setting game yang pas untuk HP kamu",
    lead: "FpsPal membaca spesifikasi asli HP kamu dan menunjukkan opsi yang sebaiknya dipilih di menu setting game itu sendiri, supaya match panjang lebih lancar, lebih adem dan FPS lebih stabil. FpsPal tidak pernah menyentuh file game.",
    ctaSoon: "Segera hadir di Google Play", ctaPlay: "Dapatkan di Google Play", ctaSource: "Lihat di GitHub",
    ctaTestGroup: "1) Gabung Grup Tes Google", ctaTestPlay: "2) Ikut Tes Tertutup Google Play",
    testHint: "Tes tertutup Google Play sudah aktif: gabung Grup Google di langkah 1 dulu agar tautan langkah 2 terbuka.",
    howTitle: "Cara kerjanya",
    how: [
      "Mengenali merek, model, chipset (SoC), GPU, RAM, refresh rate dan versi Android. Tanpa izin khusus.",
      "Mencocokkan chipset kamu dengan kelas performa dan memilih resep setting untuk game kamu.",
      "Pilih mode: Adem & Hemat Baterai, Seimbang Lancar atau FPS Stabil Maksimal, lalu ikuti checklist langkah demi langkah.",
    ],
    safeTitle: "Aman dan transparan",
    safe: [
      "Tidak pernah mengubah file game, data OBB atau memori game. Tanpa root, tanpa mod.",
      "Tanpa iklan, tanpa pelacak, tanpa ID iklan; langsung pakai tanpa wajib daftar akun.",
      "Hanya mengecek apakah game yang didukung terpasang. Tidak memindai daftar aplikasi kamu.",
      "Bisa offline. Database setting diperbarui paling banyak sekali sehari.",
    ],
    honestTitle: "Jujur sejak awal",
    honest: "FpsPal tidak bisa melampaui batas hardware HP kamu. FpsPal membantu memilih setting yang mengurangi HP cepat panas, frame drop mendadak dan baterai cepat habis.",
    gamesTitle: "Game yang didukung",
    gamesNote: "Game dan perangkat baru ditambahkan lewat pembaruan database.",
    langNote: "Tampilan aplikasi tersedia dalam bahasa Indonesia, Inggris, Turki, Portugis (Brasil) dan Spanyol.",
    privacy: "Kebijakan Privasi", terms: "Ketentuan Penggunaan", support: "Dukungan", guides: "Panduan Chipset", contact: "Kontak",
    disclaimer: "FpsPal adalah alat independen dan tidak berafiliasi dengan, didukung atau disponsori oleh penerbit game mana pun. Semua nama game dan merek dagang adalah milik pemiliknya masing-masing.",
    langMenu: "Bahasa",
  },
  {
    code: "pt-BR", hreflang: "pt-BR", path: "pt-br/", ogLocale: "pt_BR", label: "Português (Brasil)",
    title: `${BRAND}: Ajustes para Jogos no Android`,
    description: "O FpsPal lê o chipset, a GPU, a RAM e a temperatura do seu celular e mostra ajustes do jogo para partidas mais fluidas e frias. Sem root, sem anúncios.",
    h1: "Ajustes do jogo certos para o seu celular",
    lead: "O FpsPal lê o hardware real do seu celular e mostra quais opções escolher no próprio menu de configurações do jogo, para partidas longas mais fluidas, mais frias e estáveis. Ele nunca mexe nos arquivos do jogo.",
    ctaSoon: "Em breve no Google Play", ctaPlay: "Disponível no Google Play", ctaSource: "Ver no GitHub",
    ctaTestGroup: "1) Entrar no Grupo de Teste", ctaTestPlay: "2) Participar do Teste no Google Play",
    testHint: "O teste fechado no Google Play está ativo: entre primeiro no Grupo do Google no passo 1 para liberar o passo 2.",
    howTitle: "Como funciona",
    how: [
      "Identifica marca, modelo, chipset (SoC), GPU, RAM, taxa de atualização e versão do Android. Sem permissões especiais.",
      "Associa seu chipset a uma classe de desempenho e escolhe uma receita de ajustes para o seu jogo.",
      "Escolha um modo: Frio e Economia de Bateria, Equilibrado e Fluido ou FPS Estável Máximo, e siga o checklist passo a passo.",
    ],
    safeTitle: "Seguro e transparente",
    safe: [
      "Nunca altera arquivos do jogo, dados OBB ou a memória do jogo. Sem root, sem mods.",
      "Sem anúncios, sem rastreadores, sem ID de publicidade; comece na hora sem cadastro obrigatório.",
      "Só verifica se os jogos suportados estão instalados. Não vasculha sua lista de apps.",
      "Funciona offline. O banco de ajustes é atualizado no máximo uma vez por dia.",
    ],
    honestTitle: "Honesto por princípio",
    honest: "O FpsPal não ultrapassa os limites do hardware do seu celular. Ele ajuda você a escolher ajustes que evitam o celular esquentando, quedas bruscas de quadros e bateria acabando rápido.",
    gamesTitle: "Jogos suportados",
    gamesNote: "Novos jogos e aparelhos chegam por atualizações do banco de dados.",
    langNote: "Interface do app disponível em português (Brasil), inglês, turco, indonésio e espanhol.",
    privacy: "Política de Privacidade", terms: "Termos de Uso", support: "Suporte", guides: "Guias por Chipset", contact: "Contato",
    disclaimer: "O FpsPal é uma ferramenta independente e não é afiliado, endossado ou patrocinado por nenhuma publicadora de jogos. Todos os nomes de jogos e marcas pertencem aos seus respectivos donos.",
    langMenu: "Idioma",
  },
  {
    code: "es-419", hreflang: "es-419", path: "es/", ogLocale: "es_LA", label: "Español (Latinoamérica)",
    title: `${BRAND}: Ajustes para Juegos en Android`,
    description: "FpsPal lee el chipset, la GPU, la RAM y la temperatura de tu celular y te muestra ajustes del juego para partidas más fluidas y frescas. Sin root, sin anuncios.",
    h1: "Ajustes del juego pensados para tu celular",
    lead: "FpsPal lee el hardware real de tu celular y te muestra qué opciones elegir en el propio menú de ajustes del juego, para que las partidas largas sean más fluidas, más frescas y estables. Nunca toca los archivos del juego.",
    ctaSoon: "Muy pronto en Google Play", ctaPlay: "Disponible en Google Play", ctaSource: "Ver en GitHub",
    ctaTestGroup: "1) Unirse al Grupo de Prueba", ctaTestPlay: "2) Unirse a la Prueba en Google Play",
    testHint: "La prueba cerrada en Google Play está activa: únete primero al Grupo de Google en el paso 1 para desbloquear el paso 2.",
    howTitle: "Cómo funciona",
    how: [
      "Detecta marca, modelo, chipset (SoC), GPU, RAM, tasa de refresco y versión de Android. Sin permisos especiales.",
      "Asocia tu chipset con una clase de rendimiento y elige una receta de ajustes para tu juego.",
      "Elige un modo: Fresco y Ahorro de Batería, Equilibrado y Fluido o FPS Estables al Máximo, y sigue la lista paso a paso.",
    ],
    safeTitle: "Seguro y transparente",
    safe: [
      "Nunca modifica archivos del juego, datos OBB ni la memoria del juego. Sin root, sin mods.",
      "Sin anuncios, sin rastreadores, sin ID de publicidad; empieza al instante sin registro obligatorio.",
      "Solo verifica si los juegos compatibles están instalados. No revisa tu lista de apps.",
      "Funciona sin conexión. La base de ajustes se actualiza como máximo una vez al día.",
    ],
    honestTitle: "Honesto desde el diseño",
    honest: "FpsPal no puede superar los límites del hardware de tu celular. Te ayuda a elegir ajustes que evitan el calentamiento, las caídas bruscas de cuadros y el consumo rápido de batería.",
    gamesTitle: "Juegos compatibles",
    gamesNote: "Nuevos juegos y dispositivos llegan con las actualizaciones de la base de datos.",
    langNote: "Interfaz de la app disponible en español, inglés, turco, indonesio y portugués (Brasil).",
    privacy: "Política de Privacidad", terms: "Términos de Uso", support: "Soporte", guides: "Guías por Chipset", contact: "Contacto",
    disclaimer: "FpsPal es una herramienta independiente y no está afiliada, respaldada ni patrocinada por ninguna editora de juegos. Todos los nombres de juegos y marcas pertenecen a sus respectivos dueños.",
    langMenu: "Idioma",
  },
  {
    code: "hi", hreflang: "hi", path: "hi/", ogLocale: "hi_IN", label: "हिन्दी",
    title: `${BRAND}: Android गेम सेटिंग्स गाइड`,
    description: "FpsPal आपके फ़ोन का चिपसेट, GPU, RAM और तापमान पढ़कर बताता है कि कौन-सी गेम सेटिंग्स लंबे मैच को स्मूथ और कम गर्म रखती हैं। न रूट, न विज्ञापन।",
    h1: "आपके फ़ोन के हिसाब से गेम सेटिंग्स",
    lead: "FpsPal आपके फ़ोन का असली हार्डवेयर पढ़ता है और बताता है कि गेम के अपने सेटिंग्स मेनू में कौन-से विकल्प चुनें, ताकि लंबे मैच ज़्यादा स्मूथ, कम गर्म और स्थिर रहें। यह गेम फ़ाइलों को कभी नहीं छूता।",
    ctaSoon: "जल्द ही Google Play पर", ctaPlay: "Google Play पर पाएँ", ctaSource: "GitHub पर देखें",
    ctaTestGroup: "1) Google टेस्ट ग्रुप से जुड़ें", ctaTestPlay: "2) Google Play क्लोज़्ड टेस्ट में शामिल हों",
    testHint: "Google Play क्लोज़्ड टेस्ट चालू है: चरण 2 का डाउनलोड लिंक खोलने के लिए पहले चरण 1 में Google ग्रुप से जुड़ें।",
    howTitle: "यह कैसे काम करता है",
    how: [
      "ब्रांड, मॉडल, चिपसेट (SoC), GPU, RAM, रिफ़्रेश रेट और Android वर्ज़न पहचानता है। किसी ख़ास अनुमति की ज़रूरत नहीं।",
      "आपके चिपसेट को परफ़ॉर्मेंस क्लास से मिलाकर आपके गेम के लिए सेटिंग्स की रेसिपी चुनता है।",
      "मोड चुनें: Cool & Battery, Balanced Smooth या Max Stable FPS, फिर स्टेप-बाय-स्टेप चेकलिस्ट फ़ॉलो करें।",
    ],
    safeTitle: "सुरक्षित और पारदर्शी",
    safe: [
      "गेम फ़ाइलें, OBB डेटा या गेम मेमोरी कभी नहीं बदलता। न रूट, न मॉड।",
      "कोई विज्ञापन नहीं, कोई ट्रैकर नहीं, कोई विज्ञापन ID नहीं; बिना साइन-अप के तुरंत शुरू करें।",
      "सिर्फ़ यह देखता है कि सपोर्टेड गेम इंस्टॉल हैं या नहीं। आपकी ऐप लिस्ट स्कैन नहीं करता।",
      "ऑफ़लाइन काम करता है। सेटिंग्स डेटाबेस दिन में ज़्यादा से ज़्यादा एक बार अपडेट होता है।",
    ],
    honestTitle: "ईमानदार डिज़ाइन",
    honest: "FpsPal आपके फ़ोन के हार्डवेयर की सीमा नहीं बढ़ा सकता। यह ऐसी सेटिंग्स चुनने में मदद करता है जिनसे फ़ोन गर्म होना, अचानक फ़्रेम ड्रॉप और बैटरी जल्दी ख़त्म होना कम हो।",
    gamesTitle: "सपोर्टेड गेम",
    gamesNote: "नए गेम और डिवाइस डेटाबेस अपडेट से जुड़ते रहते हैं।",
    langNote: "ऐप इंटरफ़ेस: अंग्रेज़ी, तुर्की, इंडोनेशियाई, पुर्तगाली (ब्राज़ील) और स्पैनिश। हिंदी सपोर्ट पर काम चल रहा है।",
    privacy: "प्राइवेसी पॉलिसी", terms: "उपयोग की शर्तें", support: "सहायता", guides: "चिपसेट गाइड", contact: "संपर्क",
    disclaimer: "FpsPal एक स्वतंत्र टूल है और किसी भी गेम पब्लिशर से जुड़ा, समर्थित या प्रायोजित नहीं है। सभी गेम नाम और ट्रेडमार्क उनके संबंधित मालिकों के हैं।",
    langMenu: "भाषा",
  },
];

const esc = (s) => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
const abs = (path) => SITE_URL + path;
const rel = (fromPath, toPath) => "../".repeat(fromPath.split("/").filter(Boolean).length) + toPath;

function hreflangLinks() {
  const lines = LOCALES.map((l) => `  <link rel="alternate" hreflang="${l.hreflang}" href="${abs(l.path)}">`);
  lines.push(`  <link rel="alternate" hreflang="x-default" href="${abs("")}">`);
  return lines.join("\n");
}

function jsonLd(l) {
  const data = {
    "@context": "https://schema.org",
    "@type": "MobileApplication",
    name: BRAND,
    alternateName: "FpsPal: Game Settings Guide",
    description: l.description,
    url: abs(l.path),
    inLanguage: l.hreflang,
    operatingSystem: "Android 8.0+, iOS 17.0+",
    applicationCategory: "UtilitiesApplication",
    softwareVersion: VERSION,
    installUrl: PLAY_URL,
    offers: { "@type": "Offer", price: "0", priceCurrency: "USD" },
    author: { "@type": "Person", name: "Hüseyin Yalçın", url: GITHUB_URL },
    sameAs: [GITHUB_URL],
    // Intentionally no aggregateRating until real Google Play ratings exist.
  };
  return JSON.stringify(data, null, 2).replace(/</g, "\\u003c");
}

function langSwitcher(current) {
  const items = LOCALES.map((l) =>
    l.code === current.code
      ? `<li><span aria-current="page" lang="${l.hreflang}">${esc(l.label)}</span></li>`
      : `<li><a href="${rel(current.path, l.path) || "./"}" hreflang="${l.hreflang}" lang="${l.hreflang}">${esc(l.label)}</a></li>`
  );
  return `<nav class="langs" aria-label="${esc(current.langMenu)}"><ul>${items.join("")}</ul></nav>`;
}

function head({ lang, title, description, canonical, path, ogLocale, extra = "" }) {
  return `<!doctype html>
<html lang="${lang}">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>${esc(title)}</title>
  <meta name="description" content="${esc(description)}">
  <meta name="color-scheme" content="dark">
  <meta name="theme-color" content="#0b1020">
  <meta name="google-site-verification" content="uX0Yg_FGhD3CAl4svyT2iXmnlMo_6WMLDb3nl75JrFA">
  <link rel="canonical" href="${canonical}">
${extra}
  <meta property="og:type" content="website">
  <meta property="og:site_name" content="${BRAND}">
  <meta property="og:title" content="${esc(title)}">
  <meta property="og:description" content="${esc(description)}">
  <meta property="og:url" content="${canonical}">
  <meta property="og:locale" content="${ogLocale}">
  <meta name="twitter:card" content="summary">
  <link rel="icon" href="${rel(path, "favicon.svg")}" type="image/svg+xml">
  <link rel="stylesheet" href="${rel(path, "styles.css")}">
</head>`;
}

function footer(l, path) {
  return `<footer>
    <p><a href="${rel(path, "privacy/")}">${esc(l.privacy)}</a> · <a href="${rel(path, "terms/")}">${esc(l.terms || "Terms of Use")}</a> · <a href="${rel(path, "support/")}">${esc(l.support || "Support")}</a> · <a href="${rel(path, "guides/")}">${esc(l.guides || "Chipset Guides")}</a> · ${esc(l.contact)}: <a href="mailto:${CONTACT}">${CONTACT}</a> · <a href="${GITHUB_URL}" rel="noopener">GitHub</a></p>
    <p class="small">${esc(l.disclaimer)}</p>
    <p class="small">© 2026 Hüseyin Yalçın · ${BRAND} v${VERSION}</p>
  </footer>`;
}

function winterSnowScript() {
  return `<script id="hy-winter-snow" data-winter-theme="subzero-oled">(function(g){"use strict";var K="hy_winter_snow",T={far:"rgba(56,189,248,0.28)",mid:"rgba(56,189,248,0.56)",near:"rgba(226,232,240,0.68)",core:"rgba(240,249,255,0.92)",btnBg:"rgba(7,11,18,0.85)",btnBorder:"rgba(56,189,248,0.42)",btnText:"#bae6fd"},I={tr:{label:"Kış",on:"Kış kar yağışı efektini kapat",off:"Kış kar yağışı efektini aç"},en:{label:"Winter",on:"Disable winter snowfall effect",off:"Enable winter snowfall effect"},id:{label:"Salju",on:"Nonaktifkan efek salju",off:"Aktifkan efek salju"},pt:{label:"Inverno",on:"Desativar efeito de neve",off:"Ativar efeito de neve"},es:{label:"Invierno",on:"Desactivar efecto de nieve",off:"Activar efecto de nieve"},hi:{label:"शीतकाल",on:"बर्फ़बारी प्रभाव बंद करें",off:"बर्फ़बारी प्रभाव चालू करें"}};function lp(){var r=(document.documentElement.lang||navigator.language||"en").slice(0,2).toLowerCase();return I[r]||I.en}function isW(){try{var p=new URLSearchParams(g.location.search||"");if(p.get("winter")==="1")return true;if(p.get("winter")==="0")return false}catch(_){}var m=new Date().getMonth();return m===11||m===0||m===1}function rP(){try{return g.localStorage.getItem(K)}catch(_){return null}}function wP(v){try{g.localStorage.setItem(K,v)}catch(_){}}if(!isW()){g.HuseyinWinterSnow={active:false,reason:"out-of-season"};return}var rm=g.matchMedia?g.matchMedia("(prefers-reduced-motion: reduce)"):{matches:false},en=rP()!=="off",raf=null,w=0,h=0,fl=[],cv=null,cx=null,bt=null;function css(){if(document.getElementById("hy-winter-snow-style"))return;var s=document.createElement("style");s.id="hy-winter-snow-style";s.textContent=".hy-winter-canvas{position:fixed;inset:0;width:100%;height:100%;pointer-events:none;z-index:45;contain:strict;transition:opacity .3s ease}.hy-winter-canvas.is-off{opacity:0;visibility:hidden}.hy-winter-toggle{display:inline-flex;align-items:center;gap:6px;padding:6px 12px;border-radius:999px;font:600 13px/1.2 system-ui,-apple-system,'Segoe UI',sans-serif;cursor:pointer;backdrop-filter:blur(10px);-webkit-backdrop-filter:blur(10px);transition:transform .15s ease,opacity .2s ease;box-shadow:0 4px 14px rgba(0,0,0,.22)}.hy-winter-toggle:hover{transform:translateY(-1px)}.hy-winter-toggle:focus-visible{outline:2px solid #38bdf8;outline-offset:2px}.hy-winter-toggle.is-floating{position:fixed;left:16px;bottom:16px;z-index:46}.hy-winter-toggle[aria-pressed='false']{opacity:.68}";document.head.appendChild(s)}function uB(){if(!bt)return;var pk=lp();bt.setAttribute("aria-pressed",en?"true":"false");bt.setAttribute("aria-label",en?pk.on:pk.off);bt.setAttribute("title",en?pk.on:pk.off);var sp=bt.querySelectorAll("span")[1];if(sp)sp.textContent=pk.label;if(cv)cv.classList.toggle("is-off",!en)}function ps(){return !en||document.hidden||Boolean(document.querySelector("dialog[open]"))}function mk(f,ry){var r=Math.random(),l=r<0.45?0:(r<0.82?1:2);f.l=l;f.x=Math.random()*w;f.y=ry?Math.random()*h:-12;f.r=l===0?(0.9+Math.random()*0.8):(l===1?(1.8+Math.random()*1.4):(3.0+Math.random()*2.0));f.vy=l===0?(0.28+Math.random()*0.25):(l===1?(0.48+Math.random()*0.40):(0.72+Math.random()*0.45));f.vx=(Math.random()-0.5)*0.35;f.ph=Math.random()*6.283;f.sw=0.20+Math.random()*0.35;f.a=Math.random()*3.1416;f.sp=(Math.random()-0.5)*0.012;return f}function rs(){if(!cv||!cx)return;w=g.innerWidth||1280;h=g.innerHeight||720;var d=Math.min(g.devicePixelRatio||1,2);cv.width=Math.floor(w*d);cv.height=Math.floor(h*d);cx.setTransform(d,0,0,d,0,0);var c=w<768?42:68;while(fl.length<c)fl.push(mk({},true));if(fl.length>c)fl.length=c;if(rm.matches&&en)dr(0,false)}function cr(x,y,r,a){cx.save();cx.translate(x,y);cx.rotate(a);cx.strokeStyle=T.near;cx.lineWidth=Math.max(0.9,r*0.24);cx.lineCap="round";cx.beginPath();for(var i=0;i<3;i++){var q=(i*Math.PI)/3,dx=Math.cos(q)*r,dy=Math.sin(q)*r;cx.moveTo(-dx,-dy);cx.lineTo(dx,dy)}cx.stroke();cx.beginPath();cx.arc(0,0,r*0.32,0,6.2832);cx.fillStyle=T.core;cx.fill();cx.restore()}function dr(ts,adv){if(!cx)return;cx.clearRect(0,0,w,h);for(var i=0;i<fl.length;i++){var f=fl[i];if(adv){f.y+=f.vy;f.x+=Math.sin(ts*0.0008+f.ph)*f.sw+f.vx;f.a+=f.sp;if(f.y>h+14||f.x<-16||f.x>w+16)mk(f,false)}if(f.l===2){cr(f.x,f.y,f.r,f.a)}else{cx.beginPath();cx.arc(f.x,f.y,f.r,0,6.2832);cx.fillStyle=f.l===0?T.far:T.mid;cx.fill()}}}function lpF(ts){if(ps()||rm.matches){raf=null;return}dr(ts,true);raf=g.requestAnimationFrame(lpF)}function sy(){if(raf){g.cancelAnimationFrame(raf);raf=null}if(!en){if(cx)cx.clearRect(0,0,w,h);return}if(rm.matches){dr(0,false);return}if(!ps())raf=g.requestAnimationFrame(lpF)}function sE(n){en=Boolean(n);wP(en?"on":"off");uB();sy()}function mt(){css();cv=document.createElement("canvas");cv.className="hy-winter-canvas";cv.setAttribute("aria-hidden","true");document.body.appendChild(cv);cx=cv.getContext("2d");bt=document.createElement("button");bt.type="button";bt.className="hy-winter-toggle is-floating";bt.innerHTML='<span aria-hidden="true" style="display:inline-flex;align-items:center"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 2v20M2 12h20M4.9 4.9l14.2 14.2M19.1 4.9 4.9 19.1"/></svg></span><span></span>';bt.style.background=T.btnBg;bt.style.border="1px solid "+T.btnBorder;bt.style.color=T.btnText;bt.addEventListener("click",function(){sE(!en)});document.body.appendChild(bt);rs();uB();sy();g.addEventListener("resize",rs,{passive:true});document.addEventListener("visibilitychange",sy);if(rm&&rm.addEventListener)rm.addEventListener("change",sy)}if(document.readyState==="loading"){document.addEventListener("DOMContentLoaded",mt,{once:true})}else{mt()}g.HuseyinWinterSnow={active:true,getTheme:function(){return"subzero-oled"},isEnabled:function(){return en},setEnabled:sE,sync:sy}})(window);</script>`;
}

function landing(l) {
  const cta = PLAY_LIVE
    ? `<a class="btn primary" href="${esc(PLAY_URL)}" rel="noopener">${esc(l.ctaPlay)}</a>`
    : PLAY_CLOSED_TEST
      ? `<a class="btn primary" href="${esc(TEST_GROUP_URL)}" rel="noopener">${esc(l.ctaTestGroup)}</a> <a class="btn primary" href="${esc(TEST_OPTIN_URL)}" rel="noopener">${esc(l.ctaTestPlay)}</a>`
      : `<span class="btn primary disabled" aria-disabled="true">${esc(l.ctaSoon)}</span>`;
  const hint = !PLAY_LIVE && PLAY_CLOSED_TEST && l.testHint
    ? `\n      <p class="small">${esc(l.testHint)}</p>`
    : "";
  return `${head({
    lang: l.hreflang, title: l.title, description: l.description, canonical: abs(l.path), path: l.path, ogLocale: l.ogLocale,
    extra: hreflangLinks() + `\n  <script type="application/ld+json">\n${jsonLd(l)}\n  </script>`,
  })}
<body>
  <header class="top">
    <span class="logo" aria-hidden="true">◆</span> <span class="brand">${BRAND}</span>
    ${langSwitcher(l)}
  </header>
  <main>
    <section class="hero">
      <h1>${esc(l.h1)}</h1>
      <p class="lead">${esc(l.lead)}</p>
      <p class="ctas">${cta} <a class="btn" href="${GITHUB_URL}" rel="noopener">${esc(l.ctaSource)}</a></p>${hint}
    </section>
    <section>
      <h2>${esc(l.howTitle)}</h2>
      <ol>${l.how.map((x) => `<li>${esc(x)}</li>`).join("")}</ol>
    </section>
    <section>
      <h2>${esc(l.safeTitle)}</h2>
      <ul class="checks">${l.safe.map((x) => `<li>${esc(x)}</li>`).join("")}</ul>
    </section>
    <section>
      <h2>${esc(l.honestTitle)}</h2>
      <p>${esc(l.honest)}</p>
    </section>
    <section>
      <h2>${esc(l.gamesTitle)}</h2>
      <p>${esc(GAMES)}.</p>
      <p class="small">${esc(l.gamesNote)} ${esc(l.langNote)}</p>
    </section>
  </main>
  ${footer(l, l.path)}
  ${winterSnowScript()}
</body>
</html>
`;
}

// --- /privacy/ : rendered from docs/PRIVACY_POLICY.md (single source) ---
function mdInline(s) {
  return esc(s)
    .replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>")
    .replace(/`([^`]+)`/g, "<code>$1</code>")
    .replace(/\[([^\]]+)\]\((#[^)]+)\)/g, '<a href="$2">$1</a>')
    .replace(/(^|[\s(])(https:\/\/[^\s<)]+)/g, '$1<a href="$2" rel="noopener">$2</a>')
    .replace(/([\w.+-]+@[\w-]+(?:\.[\w-]+)+)/g, '<a href="mailto:$1">$1</a>');
}
function slug(s) {
  return s.toLowerCase().replace(/[^\p{L}\p{N}\s-]/gu, "").trim().replace(/\s+/g, "-");
}
function mdToHtml(md) {
  const out = [];
  let list = false;
  const closeList = () => { if (list) { out.push("</ul>"); list = false; } };
  for (const raw of md.split(/\r?\n/)) {
    const line = raw.trimEnd();
    let m;
    if ((m = line.match(/^(#{1,3}) (.+)$/))) {
      closeList();
      const level = m[1].length;
      const id = level === 2 ? ` id="${slug(m[2])}"` : "";
      const lang = level === 2 && m[2] === "Türkçe" ? ' lang="tr"' : "";
      out.push(`<h${level}${id}${lang}>${mdInline(m[2])}</h${level}>`);
    } else if ((m = line.match(/^- (.+)$/))) {
      if (!list) { out.push("<ul>"); list = true; }
      out.push(`<li>${mdInline(m[1])}</li>`);
    } else if (line === "---") {
      closeList(); out.push("<hr>");
    } else if (line === "") {
      closeList();
    } else {
      closeList(); out.push(`<p>${mdInline(line)}</p>`);
    }
  }
  closeList();
  return out.join("\n");
}

function privacyPage() {
  const md = readFileSync(join(root, "docs", "PRIVACY_POLICY.md"), "utf8");
  const path = "privacy/";
  const en = LOCALES[0];
  // Mark the Turkish half with lang="tr" for screen readers and search engines.
  let body = mdToHtml(md);
  const trStart = body.indexOf('<h2 id="türkçe"');
  if (trStart >= 0) body = body.slice(0, trStart) + '<div lang="tr">\n' + body.slice(trStart) + "\n</div>";
  return `${head({
    lang: "en", title: `${BRAND} Privacy Policy / Gizlilik Politikası`,
    description: "FpsPal privacy policy: no account, no ads, no advertising ID, no tracking. What stays on your device, what optional community votes send, and why.",
    canonical: abs(path), path, ogLocale: "en_US",
  })}
<body>
  <header class="top">
    <a class="brand" href="../">${BRAND}</a>
  </header>
  <main class="doc">
${body}
  </main>
  ${footer(en, path)}
</body>
</html>
`;
}

function notFound() {
  // 404.html is served from any depth, so it must use absolute URLs.
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Page not found · ${BRAND}</title>
  <meta name="robots" content="noindex">
  <link rel="stylesheet" href="${SITE_URL}styles.css">
</head>
<body>
  <main class="hero">
    <h1>404</h1>
    <p class="lead">This page does not exist.</p>
    <p class="ctas"><a class="btn primary" href="${SITE_URL}">${BRAND}</a> <a class="btn" href="${SITE_URL}privacy/">Privacy Policy</a></p>
  </main>
</body>
</html>
`;
}

const GUIDE_SOC_IDS = [
  // Flagship & Upper-Mid Android (Tier S / A)
  "sd_8_elite", "sd_8_gen_3", "sd_8_gen_2", "sd_7_plus_gen_3", "dimensity_9300", "exynos_2400",
  "sd_870", "dimensity_8300_ultra",
  // High-Search-Volume Mid-Range & Budget Android (Tier B / C / D)
  "sd_778g", "sd_695", "dimensity_7050", "exynos_1380", "exynos_9820",
  "helio_g99", "sd_685", "sd_680", "dimensity_6080", "exynos_1280", "helio_g88",
  // High-Volume iPhone / Apple Silicon (iOS v1.0.0)
  "apple_a18_pro", "apple_a17_pro", "apple_a16_bionic", "apple_a15_bionic",
];
const GUIDE_GAME_IDS = [
  "pubg_mobile", "cod_mobile", "mobile_legends", "genshin_impact", "free_fire",
  "brawl_stars", "wild_rift", "efootball", "roblox", "fc_mobile",
  "honor_of_kings", "wuthering_waves", "standoff_2",
];

function loadCatalog() {
  return JSON.parse(readFileSync(join(root, "app", "src", "main", "assets", "profiles_v1.json"), "utf8"));
}

export function getGuideEntries() {
  const cat = loadCatalog();
  const socMap = new Map(cat.socCatalog.map((s) => [s.id, s]));
  const gameMap = new Map(cat.games.map((g) => [g.id, g]));
  const entries = [];
  for (const socId of GUIDE_SOC_IDS) {
    const soc = socMap.get(socId);
    if (!soc) continue;
    for (const gameId of GUIDE_GAME_IDS) {
      const game = gameMap.get(gameId);
      if (!game) continue;
      const tierProfiles = game.profilesByTier?.[soc.tier];
      if (!tierProfiles) continue;
      const slug = `${socId.replace(/_/g, "-")}-${gameId.replace(/_/g, "-")}`;
      entries.push({ soc, game, tierProfiles, slug, path: `guides/${slug}/` });
    }
  }
  return entries;
}

function guideConversionCta(allGuidesHref, isApple = false) {
  if (isApple) {
    const androidLink = PLAY_LIVE
      ? ` <a class="btn" href="${esc(PLAY_URL)}" rel="noopener">${BRAND} for Android (Google Play)</a>`
      : PLAY_CLOSED_TEST
        ? ` <a class="btn" href="${esc(TEST_GROUP_URL)}" rel="noopener">Also on Android? Join Closed Test</a>`
        : "";
    return `    <section>
      <h2>${BRAND} for iPhone &amp; iPad (iOS App Store — Coming Soon)</h2>
      <p>Native SwiftUI iPhone and iPad app with Dynamic Island live mode switching, Lock Screen game dock widgets, and post-match thermal charts is in final App Store preparation. Zero ads, zero tracking, zero game file edits.</p>
      <p class="ctas">${allGuidesHref ? `<a class="btn primary" href="${allGuidesHref}">All Chipset Guides</a>` : ""}${androidLink}</p>
    </section>`;
  }
  if (PLAY_LIVE) {
    return `    <section>
      <h2>Auto-detect your chip &amp; track match heat in ${BRAND}</h2>
      <p>Get hardware-matched settings automatically on your phone, switch comfort modes from your notification shade, and view post-match thermal cards. Zero ads, zero game file edits.</p>
      <p class="ctas"><a class="btn primary" href="${esc(PLAY_URL)}" rel="noopener">Get ${BRAND} on Google Play</a>${allGuidesHref ? ` <a class="btn" href="${allGuidesHref}">All Chipset Guides</a>` : ""}</p>
    </section>`;
  }
  if (PLAY_CLOSED_TEST) {
    return `    <section>
      <h2>Try ${BRAND} on Your Android Phone (Google Play Closed Test)</h2>
      <p>Auto-detect your exact chipset, switch comfort modes from your notification bar during matches, and check post-match temperature cards. Zero ads, zero root, zero game file edits.</p>
      <p class="ctas"><a class="btn primary" href="${esc(TEST_GROUP_URL)}" rel="noopener">1) Join Google Test Group</a> <a class="btn primary" href="${esc(TEST_OPTIN_URL)}" rel="noopener">2) Download on Google Play</a>${allGuidesHref ? ` <a class="btn" href="${allGuidesHref}">All Chipset Guides</a>` : ""}</p>
      <p class="small">Google Play closed test is live: join the Google Group in step 1 first so Google Play unlocks the step 2 download page.</p>
    </section>`;
  }
  return allGuidesHref ? `    <p class="ctas"><a class="btn primary" href="${allGuidesHref}">All Chipset Guides</a></p>` : "";
}

function guideIndexPage(entries) {
  const title = `Game Settings Guides by Chipset · ${BRAND}`;
  const desc = `Browse ${entries.length} verified Android and iPhone in-game settings guides by chipset and game for smoother, cooler matches. No root, no file edits, no ads.`;
  const items = entries
    .map((e) => `      <li><a href="${SITE_URL}${e.path}">${esc(e.soc.displayName)} — ${esc(e.game.title)}</a> <span class="small">(${esc(e.soc.tier)})</span></li>`)
    .join("\n");
  return `${head({
    lang: "en", title, description: desc, canonical: abs("guides/"), path: "guides/", ogLocale: "en_US",
  })}
<body>
  <header class="top">
    <a class="brand" href="../"><span class="logo" aria-hidden="true">◈</span> ${BRAND}</a>
    <nav class="langs" aria-label="Navigation"><ul><li><a href="../">Home</a></li><li><a href="../tr/">Türkçe</a></li><li><a href="../privacy/">Privacy</a></li><li><a href="../terms/">Terms</a></li></ul></nav>
  </header>
  <main class="doc">
    <h1>Mobile Game Settings Guides by Chipset</h1>
    <p class="lead">${esc(desc)}</p>
${guideConversionCta("")}
    <section>
      <h2>All ${entries.length} Chipset &amp; Game Guides</h2>
      <ul>
${items}
      </ul>
    </section>
  </main>
  <footer>
    <p><a href="../">${BRAND}</a> · <a href="../privacy/">Privacy Policy</a> · <a href="../terms/">Terms of Use</a> · <a href="../support/">Support</a></p>
  </footer>
</body>
</html>
`;
}

function buildGuideTitle(gameTitle, socDisplayName) {
  const shortSoc = socDisplayName.split(" / ")[0].replace(/^MediaTek /, "");
  const shortGame = gameTitle.replace("League of Legends: ", "").replace(": Bang Bang", "").replace("EA SPORTS ", "");
  const candidates = [
    `${gameTitle} Settings for ${socDisplayName} · ${BRAND}`,
    `${gameTitle} Settings for ${shortSoc} · ${BRAND}`,
    `${gameTitle} on ${shortSoc} · ${BRAND}`,
    `${shortGame} Settings for ${shortSoc} · ${BRAND}`,
    `${shortGame} on ${shortSoc} · ${BRAND}`,
  ];
  return candidates.find((c) => [...c].length <= 60) || candidates[candidates.length - 1].slice(0, 60);
}

function buildGuideDescription(gameTitle, socDisplayName, tier) {
  const shortSoc = socDisplayName.split(" / ")[0];
  const full = `Safe in-game graphics and FPS settings for ${gameTitle} on ${socDisplayName} (${tier}). Cool, Balanced and Max Stable presets. No root, no ads.`;
  if ([...full].length <= 160) return full;
  const compact = `Safe in-game graphics and FPS settings for ${gameTitle} on ${shortSoc} (${tier}). Cool, Balanced and Max Stable presets. No root, no ads.`;
  if ([...compact].length <= 160) return compact;
  return `In-game graphics and FPS settings for ${gameTitle} on ${shortSoc} (${tier}). Cool, Balanced and Max Stable presets. No root, no ads.`;
}

function guideDetailPage(entry) {
  const { soc, game, tierProfiles, path } = entry;
  const title = buildGuideTitle(game.title, soc.displayName);
  const desc = buildGuideDescription(game.title, soc.displayName, soc.tier);
  const isApple = soc.id.startsWith("apple_");
  const platformNote = isApple ? "iPhone & iPad" : "Android";
  const modes = [
    ["cool_battery", "Cool & Battery"],
    ["balanced", "Balanced Smooth"],
    ["max_stable", "Max Stable FPS"],
  ];
  const sections = modes
    .filter(([k]) => tierProfiles[k])
    .map(([k, label]) => {
      const p = tierProfiles[k];
      const rows = (p.settings || [])
        .map((s) => `      <li><strong>${esc(s.label?.en || s.key)}:</strong> ${esc(s.value?.en || "")}</li>`)
        .join("\n");
      return `    <section>
      <h2>${esc(label)} (Target ${esc(String(p.targetFps || 60))} FPS)</h2>
      <p>${esc(p.summary?.en || "")}</p>
      <ul class="checks">
${rows}
      </ul>
    </section>`;
    })
    .join("\n");
  return `${head({
    lang: "en", title, description: desc, canonical: abs(path), path, ogLocale: "en_US",
  })}
<body>
  <header class="top">
    <a class="brand" href="../../"><span class="logo" aria-hidden="true">◈</span> ${BRAND}</a>
    <nav class="langs" aria-label="Navigation"><ul><li><a href="../">All Guides</a></li><li><a href="../../">Home</a></li><li><a href="../../privacy/">Privacy</a></li><li><a href="../../terms/">Terms</a></li></ul></nav>
  </header>
  <main class="doc">
    <h1>${esc(game.title)} Settings for ${esc(soc.displayName)}</h1>
    <p class="lead">Platform: ${esc(platformNote)} · Hardware class: <code>${esc(soc.tier)}</code>. Apply these options directly inside ${esc(game.title)}'s own settings menu. ${BRAND} never edits game files or OBB data.</p>
${sections}
${guideConversionCta("../", isApple)}
  </main>
  <footer>
    <p><a href="../../">${BRAND}</a> · <a href="../">Guides</a> · <a href="../../privacy/">Privacy Policy</a> · <a href="../../terms/">Terms of Use</a></p>
  </footer>
</body>
</html>
`;
}

function beastCompanionPage() {
  const path = "beast/";
  const title = `PC Companion Maintenance CLI · ${BRAND}`;
  const desc = `Open-source multi-OEM ADB maintenance companion for Android gamers: native ARM64 ART speed compile, TRIM storage care, and reversible settings.`;
  return `${head({
    lang: "en",
    title,
    description: desc,
    canonical: abs(path),
    path,
    ogLocale: "en_US",
  })}
<body>
  <header class="top">
    <a class="brand" href="../"><span class="logo" aria-hidden="true">◆</span> ${BRAND}</a>
    <nav class="langs" aria-label="Navigation"><ul><li><a href="../">Home</a></li><li><a href="../guides/">Guides</a></li><li><a href="../privacy/">Privacy Policy</a></li></ul></nav>
  </header>
  <main class="doc">
    <h1>FpsPal PC Companion (Multi-OEM ADB CLI)</h1>
    <p class="lead">${esc(desc)}</p>
    <p class="ctas">
      <a class="btn primary" href="fpspal-beast.ps1" download>Download Windows PowerShell CLI</a>
      <a class="btn" href="fpspal-beast.sh" download>Download macOS / Linux Bash CLI</a>
    </p>
    <section>
      <h2>What it does (and never touches)</h2>
      <ul class="checks">
        <li>Runs official Android ART <code>cmd package compile -m speed -f</code> per package (never via stdin pipe, never <code>--compile-layouts</code> on Android 12+).</li>
        <li>Reclaims stale caches and trims UFS/eMMC flash via <code>pm trim-caches 999G</code> and <code>sm fstrim</code>.</li>
        <li>Enables Android 12+ Cached Apps Freezer (dual-key <code>device_config</code> + <code>Settings.Global</code>) and sets <code>0.5x</code> system animations (reversible via Rollback).</li>
        <li>Protects low-RAM devices (&lt; 5,200 MB physical RAM), Secure Folder (User 150), Deep-Sleeping apps, active Wi-Fi Hotspot sessions, and One UI 6/7 (SDK 34+) SDHM thermal guards.</li>
        <li>Never touches game files (<code>Android/data</code>, <code>obb</code>), never weakens Play Protect verification, never runs <code>am kill-all</code>, and saves a local JSON snapshot for 1-command rollback.</li>
      </ul>
    </section>
    <section>
      <h2>Quick Start (Windows PowerShell)</h2>
      <p>1. Enable <strong>USB Debugging</strong> on your Android phone and connect via USB.</p>
      <p>2. Preview changes safely with <code>-DryRun</code> before applying:</p>
      <p><code>.\\fpspal-beast.ps1 -Mode Inspect</code></p>
      <p><code>.\\fpspal-beast.ps1 -Mode Full -DryRun</code></p>
      <p><code>.\\fpspal-beast.ps1 -Mode Full</code></p>
      <p><code>.\\fpspal-beast.ps1 -Mode Rollback</code></p>
    </section>
    <section>
      <h2>Quick Start (macOS / Linux Bash)</h2>
      <p><code>chmod +x fpspal-beast.sh</code></p>
      <p><code>./fpspal-beast.sh --mode inspect</code></p>
      <p><code>./fpspal-beast.sh --mode full --dry-run</code></p>
      <p><code>./fpspal-beast.sh --mode full</code></p>
      <p><code>./fpspal-beast.sh --mode rollback</code></p>
    </section>
  </main>
  ${footer(LOCALES[0], path)}
  ${winterSnowScript()}
</body>
</html>
`;
}

const BEAST_PS1 = `<#
.SYNOPSIS
    FpsPal PC Companion — Multi-OEM Android Deep Maintenance & Reversible ADB CLI.
.DESCRIPTION
    Open-source, auditable desktop companion for Android gamers.
    Zero root, zero game file edits, zero Play Protect weakening, zero am kill-all.
    Supports Inspect, Full, QuickRefresh, and Rollback modes with -DryRun preview.
#>
param(
    [ValidateSet("Inspect", "Full", "QuickRefresh", "Rollback")]
    [string]$Mode = "Inspect",
    [string]$Serial = "",
    [string]$AdbPath = "",
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

function Resolve-AdbExecutable {
    param([string]$ExplicitPath)
    if (-not [string]::IsNullOrWhiteSpace($ExplicitPath) -and (Test-Path $ExplicitPath)) { return $ExplicitPath }
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $sdkDefault = Join-Path $env:LOCALAPPDATA "Android\\Sdk\\platform-tools\\adb.exe"
    if (Test-Path $sdkDefault) { return $sdkDefault }
    throw "ADB not found. Install Android Platform-Tools and add adb to PATH or pass -AdbPath."
}

$Adb = Resolve-AdbExecutable -ExplicitPath $AdbPath
if ([string]::IsNullOrWhiteSpace($Serial)) {
    $lines = & $Adb devices
    foreach ($line in $lines) {
        if ($line -match "^(\\S+)\\s+device$") { $Serial = $Matches[1]; break }
    }
}
if ([string]::IsNullOrWhiteSpace($Serial)) {
    throw "No authorized ADB device found. Enable USB Debugging and accept the RSA prompt."
}

function Invoke-Adb {
    param([string[]]$ArgsList)
    if ($DryRun) {
        Write-Host "[DRY-RUN] adb -s $Serial $($ArgsList -join ' ')"
        return ""
    }
    return (& $Adb -s $Serial @ArgsList 2>&1 | Out-String).Trim()
}

function Read-Adb {
    param([string[]]$ArgsList)
    return (& $Adb -s $Serial @ArgsList 2>&1 | Out-String).Trim()
}

$Mfg = (Read-Adb @("shell", "getprop", "ro.product.manufacturer")).ToLowerInvariant()
$Model = Read-Adb @("shell", "getprop", "ro.product.model")
$Sdk = [int](Read-Adb @("shell", "getprop", "ro.build.version.sdk"))
$MemInfo = Read-Adb @("shell", "cat", "/proc/meminfo")
$MemTotalKb = 0L
if ($MemInfo -match "MemTotal:\\s+(\\d+)\\s+kB") { $MemTotalKb = [long]$Matches[1] }
$MemTotalMb = [int]($MemTotalKb / 1024)
$SafeModel = ($Model -replace "[^A-Za-z0-9_-]", "_")
$SnapshotPath = Join-Path (Get-Location) "fpspal-rollback-$SafeModel.json"

Write-Host "Device: $Mfg $Model | Android SDK $Sdk | Physical RAM: $MemTotalMb MB | Mode: $Mode"

if ($Mode -eq "Inspect") {
    Write-Host "--- Memory & Swap ---"
    $MemInfo -split "\`n" | Where-Object { $_ -match "^(MemTotal|MemAvailable|SwapTotal|SwapFree):" } | ForEach-Object { Write-Host $_ }
    Write-Host "--- /data Storage ---"
    Write-Host (Read-Adb @("shell", "df", "-h", "/data"))
    Write-Host "--- Global Settings ---"
    Write-Host ("cached_apps_freezer = " + (Read-Adb @("shell", "settings", "get", "global", "cached_apps_freezer")))
    Write-Host ("window_animation_scale = " + (Read-Adb @("shell", "settings", "get", "global", "window_animation_scale")))
    exit 0
}

if ($Mode -eq "Rollback") {
    if (-not (Test-Path $SnapshotPath)) { throw "Rollback snapshot not found: $SnapshotPath" }
    $snap = Get-Content $SnapshotPath -Raw | ConvertFrom-Json
    foreach ($s in $snap.settings) {
        if ([string]::IsNullOrWhiteSpace($s.prev) -or $s.prev -eq "null") {
            Invoke-Adb @("shell", "settings", "delete", $s.ns, $s.key) | Out-Null
        } else {
            Invoke-Adb @("shell", "settings", "put", $s.ns, $s.key, $s.prev) | Out-Null
        }
    }
    if ($Sdk -ge 31) {
        Invoke-Adb @("shell", "cmd", "device_config", "delete", "activity_manager_native_boot", "use_freezer") | Out-Null
    }
    Write-Host "Rollback complete."
    exit 0
}

if ($Mode -eq "QuickRefresh") {
    Invoke-Adb @("shell", "pm", "trim-caches", "999G") | Out-Null
    Invoke-Adb @("shell", "sm", "fstrim") | Out-Null
    Write-Host "QuickRefresh complete (cache trim + fstrim)."
    exit 0
}

# Full Mode: capture pre-change snapshot first
$captured = @()
foreach ($k in @("cached_apps_freezer", "window_animation_scale", "transition_animation_scale", "animator_duration_scale")) {
    $prev = Read-Adb @("shell", "settings", "get", "global", $k)
    $captured += [pscustomobject]@{ ns = "global"; key = $k; prev = $prev }
}
if ($Mfg -eq "samsung" -and $MemTotalMb -ge 5200) {
    $prevVram = Read-Adb @("shell", "settings", "get", "global", "ram_expand_size")
    $captured += [pscustomobject]@{ ns = "global"; key = "ram_expand_size"; prev = $prevVram }
} elseif ($Mfg -match "oppo|realme|oneplus" -and $MemTotalMb -ge 5200) {
    $prevOplus = Read-Adb @("shell", "settings", "get", "global", "oplus_customize_ram_expand_size")
    $captured += [pscustomobject]@{ ns = "global"; key = "oplus_customize_ram_expand_size"; prev = $prevOplus }
}
if (-not $DryRun -and -not (Test-Path $SnapshotPath)) {
    [pscustomobject]@{ model = $Model; sdk = $Sdk; settings = $captured } | ConvertTo-Json -Depth 4 | Set-Content -Encoding UTF8 $SnapshotPath
    Write-Host "Saved rollback snapshot: $SnapshotPath"
}

# 1. Storage care (zero verifier_timeout weakening, zero am kill-all)
Invoke-Adb @("shell", "pm", "trim-caches", "999G") | Out-Null
Invoke-Adb @("shell", "sm", "fstrim") | Out-Null

# 2. Android 12+ dual-key Cached Apps Freezer
if ($Sdk -ge 31) {
    Invoke-Adb @("shell", "cmd", "device_config", "put", "activity_manager_native_boot", "use_freezer", "true") | Out-Null
    Invoke-Adb @("shell", "settings", "put", "global", "cached_apps_freezer", "enabled") | Out-Null
}

# 3. 0.5x UI animation scales
foreach ($k in @("window_animation_scale", "transition_animation_scale", "animator_duration_scale")) {
    Invoke-Adb @("shell", "settings", "put", "global", $k, "0.5") | Out-Null
}

# 4. RAM-tier adaptive Virtual RAM handling (>= 5200 MB physical RAM only)
if ($MemTotalMb -ge 5200) {
    if ($Mfg -eq "samsung") {
        Invoke-Adb @("shell", "settings", "put", "global", "ram_expand_size", "0") | Out-Null
        Write-Host "Samsung RAM Plus set to 0 (restart phone when convenient; skipped auto-reboot to protect hotspot)."
    } elseif ($Mfg -match "xiaomi|redmi|poco") {
        Write-Host "Xiaomi/HyperOS detected: disable Memory Extension in Settings > Additional settings > Memory extension."
    } elseif ($Mfg -match "oppo|realme|oneplus") {
        Invoke-Adb @("shell", "settings", "put", "global", "oplus_customize_ram_expand_size", "0") | Out-Null
    }
} else {
    Write-Host "Low-RAM guard active ($MemTotalMb MB < 5200 MB): Virtual RAM preserved."
}

# 5. Per-package native ARM64 (-m speed) compilation (no stdin pipe, no --compile-layouts on SDK 31+)
$targets = @("com.android.vending", "com.google.android.packageinstaller", "com.android.systemui", "com.android.settings")
foreach ($pkg in $targets) {
    Invoke-Adb @("shell", "cmd", "package", "compile", "-m", "speed", "-f", $pkg) | Out-Null
}

Write-Host "FpsPal PC Companion Full maintenance finished."
`;

const BEAST_SH = `#!/usr/bin/env bash
# FpsPal PC Companion — Multi-OEM Android Deep Maintenance & Reversible ADB CLI.
# Open-source, zero root, zero game file edits, zero Play Protect weakening.
set -euo pipefail

MODE="inspect"
DRY_RUN=0
SERIAL=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode) MODE="$2"; shift 2 ;;
    --serial) SERIAL="$2"; shift 2 ;;
    --dry-run) DRY_RUN=1; shift ;;
    *) echo "Unknown argument: $1" >&2; exit 1 ;;
  esac
done

command -v adb >/dev/null 2>&1 || { echo "ADB not found in PATH." >&2; exit 1; }
if [[ -z "$SERIAL" ]]; then
  SERIAL="$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')"
fi
[[ -n "$SERIAL" ]] || { echo "No authorized ADB device found." >&2; exit 1; }

run_adb() {
  if [[ "$DRY_RUN" -eq 1 ]]; then
    echo "[DRY-RUN] adb -s $SERIAL $*"
  else
    adb -s "$SERIAL" "$@"
  fi
}

MFG="$(adb -s "$SERIAL" shell getprop ro.product.manufacturer | tr -d '\\r' | tr '[:upper:]' '[:lower:]')"
MODEL="$(adb -s "$SERIAL" shell getprop ro.product.model | tr -d '\\r')"
SDK="$(adb -s "$SERIAL" shell getprop ro.build.version.sdk | tr -d '\\r')"
MEM_KB="$(adb -s "$SERIAL" shell awk '/^MemTotal:/ {print $2}' /proc/meminfo | tr -d '\\r')"
MEM_MB="$((MEM_KB / 1024))"
SNAP="fpspal-rollback-\${MODEL//[^A-Za-z0-9_-]/_}.env"

echo "Device: $MFG $MODEL | Android SDK $SDK | Physical RAM: \${MEM_MB} MB | Mode: $MODE"

case "$MODE" in
  inspect)
    adb -s "$SERIAL" shell grep -E '^(MemTotal|MemAvailable|SwapTotal|SwapFree):' /proc/meminfo
    adb -s "$SERIAL" shell df -h /data
    ;;
  quick)
    run_adb shell pm trim-caches 999G
    run_adb shell sm fstrim
    echo "QuickRefresh complete."
    ;;
  rollback)
    [[ -f "$SNAP" ]] || { echo "Rollback file not found: $SNAP" >&2; exit 1; }
    while IFS='=' read -r k v; do
      [[ -z "$k" ]] && continue
      if [[ -z "$v" || "$v" == "null" ]]; then
        run_adb shell settings delete global "$k"
      else
        run_adb shell settings put global "$k" "$v"
      fi
    done < "$SNAP"
    if [[ "$SDK" -ge 31 ]]; then
      run_adb shell cmd device_config delete activity_manager_native_boot use_freezer
    fi
    echo "Rollback complete."
    ;;
  full)
    if [[ "$DRY_RUN" -eq 0 && ! -f "$SNAP" ]]; then
      : > "$SNAP"
      for k in cached_apps_freezer window_animation_scale transition_animation_scale animator_duration_scale; do
        v="$(adb -s "$SERIAL" shell settings get global "$k" | tr -d '\\r')"
        echo "$k=$v" >> "$SNAP"
      done
      if [[ "$MFG" == "samsung" && "$MEM_MB" -ge 5200 ]]; then
        v="$(adb -s "$SERIAL" shell settings get global ram_expand_size | tr -d '\\r')"
        echo "ram_expand_size=$v" >> "$SNAP"
      elif [[ "$MFG" =~ oppo|realme|oneplus && "$MEM_MB" -ge 5200 ]]; then
        v="$(adb -s "$SERIAL" shell settings get global oplus_customize_ram_expand_size | tr -d '\\r')"
        echo "oplus_customize_ram_expand_size=$v" >> "$SNAP"
      fi
      echo "Saved rollback snapshot: $SNAP"
    fi
    run_adb shell pm trim-caches 999G
    run_adb shell sm fstrim
    if [[ "$SDK" -ge 31 ]]; then
      run_adb shell cmd device_config put activity_manager_native_boot use_freezer true
      run_adb shell settings put global cached_apps_freezer enabled
    fi
    for k in window_animation_scale transition_animation_scale animator_duration_scale; do
      run_adb shell settings put global "$k" 0.5
    done
    if [[ "$MEM_MB" -ge 5200 ]]; then
      if [[ "$MFG" == "samsung" ]]; then
        run_adb shell settings put global ram_expand_size 0
      elif [[ "$MFG" =~ oppo|realme|oneplus ]]; then
        run_adb shell settings put global oplus_customize_ram_expand_size 0
      fi
    fi
    for pkg in com.android.vending com.google.android.packageinstaller com.android.systemui com.android.settings; do
      run_adb shell cmd package compile -m speed -f "$pkg"
    done
    echo "FpsPal PC Companion Full maintenance finished."
    ;;
  *)
    echo "Unsupported mode: $MODE (use inspect|full|quick|rollback)" >&2
    exit 1
    ;;
esac
`;

function sitemap(entries) {
  const alternates = LOCALES.map((l) => `    <xhtml:link rel="alternate" hreflang="${l.hreflang}" href="${abs(l.path)}"/>`)
    .concat(`    <xhtml:link rel="alternate" hreflang="x-default" href="${abs("")}"/>`).join("\n");
  const urls = LOCALES.map((l) => `  <url>\n    <loc>${abs(l.path)}</loc>\n    <lastmod>${LAST_MOD}</lastmod>\n${alternates}\n  </url>`);
  urls.push(`  <url>\n    <loc>${abs("privacy/")}</loc>\n    <lastmod>${LAST_MOD}</lastmod>\n  </url>`);
  urls.push(`  <url>\n    <loc>${abs("terms/")}</loc>\n    <lastmod>${LAST_MOD}</lastmod>\n  </url>`);
  urls.push(`  <url>\n    <loc>${abs("support/")}</loc>\n    <lastmod>${LAST_MOD}</lastmod>\n  </url>`);
  urls.push(`  <url>\n    <loc>${abs("beast/")}</loc>\n    <lastmod>${LAST_MOD}</lastmod>\n  </url>`);
  urls.push(`  <url>\n    <loc>${abs("guides/")}</loc>\n    <lastmod>${LAST_MOD}</lastmod>\n  </url>`);
  for (const e of entries) {
    urls.push(`  <url>\n    <loc>${abs(e.path)}</loc>\n    <lastmod>${LAST_MOD}</lastmod>\n  </url>`);
  }
  return `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">
${urls.join("\n")}
</urlset>
`;
}

const CSS = `:root{--bg:#0b1020;--card:#141b31;--text:#e8ecf7;--muted:#a7b0c8;--accent:#4fd1c5;--line:#26304d}
*{box-sizing:border-box}
html{-webkit-text-size-adjust:100%}
body{margin:0;background:var(--bg);color:var(--text);font:16px/1.6 system-ui,-apple-system,"Segoe UI",Roboto,"Noto Sans","Noto Sans Devanagari",sans-serif}
a{color:var(--accent)}
.top{display:flex;flex-wrap:wrap;align-items:center;gap:.5rem 1rem;max-width:56rem;margin:0 auto;padding:1rem 1.25rem}
.brand{font-weight:700;font-size:1.25rem;color:var(--text);text-decoration:none}
.logo{color:var(--accent)}
.langs{margin-left:auto}
.langs ul{display:flex;flex-wrap:wrap;gap:.25rem .75rem;list-style:none;margin:0;padding:0;font-size:.9rem}
.langs span[aria-current]{color:var(--muted)}
main{max-width:56rem;margin:0 auto;padding:0 1.25rem 2rem}
.hero{padding:2.5rem 0 1rem}
h1{font-size:clamp(1.8rem,5vw,2.6rem);line-height:1.2;margin:0 0 1rem}
h2{font-size:1.3rem;margin:2rem 0 .75rem}
.lead{font-size:1.15rem;color:var(--muted);max-width:44rem}
section{border-top:1px solid var(--line)}
.hero{border-top:0}
.ctas{display:flex;flex-wrap:wrap;gap:.75rem;margin-top:1.5rem}
.btn{display:inline-block;padding:.7rem 1.2rem;border:1px solid var(--line);border-radius:.75rem;color:var(--text);text-decoration:none;background:var(--card)}
.btn.primary{background:var(--accent);color:#06201d;border-color:var(--accent);font-weight:600}
.btn.disabled{opacity:.75;cursor:default}
.checks{list-style:none;padding:0}
.checks li{padding-left:1.6rem;position:relative;margin:.4rem 0}
.checks li::before{content:"✓";position:absolute;left:0;color:var(--accent);font-weight:700}
.doc h1{font-size:1.8rem}
.doc h2{border-top:1px solid var(--line);padding-top:1.5rem}
.doc h3{font-size:1.05rem;margin:1.5rem 0 .5rem}
code{background:var(--card);padding:.1rem .35rem;border-radius:.3rem;font-size:.9em}
hr{border:0;border-top:1px solid var(--line);margin:2rem 0}
footer{max-width:56rem;margin:0 auto;padding:1.5rem 1.25rem 3rem;border-top:1px solid var(--line);color:var(--muted)}
.small{font-size:.85rem;color:var(--muted)}
a:focus-visible,.btn:focus-visible{outline:2px solid var(--accent);outline-offset:2px}
`;

const FAVICON = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64"><rect width="64" height="64" rx="14" fill="#0b1020"/><path d="M32 10 52 32 32 54 12 32Z" fill="#4fd1c5"/></svg>
`;

function termsPage() {
  const url = abs("terms/");
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <title>FpsPal Terms of Use (EULA)</title>
  <meta name="description" content="Terms of Use and End User License Agreement (EULA) for FpsPal on Android and iOS, including Google Play and Apple App Store subscriptions.">
  <link rel="canonical" href="${url}">
  <link rel="icon" href="../favicon.svg" type="image/svg+xml">
  <link rel="stylesheet" href="../styles.css">
</head>
<body>
  <header class="top"><a class="brand" href="../"><span class="logo" aria-hidden="true">◆</span> FpsPal</a></header>
  <main class="doc">
    <h1>FpsPal Terms of Use (EULA) / Kullanım Koşulları</h1>
    <p><a href="#english">English</a> · <a href="#turkce">Türkçe</a></p>

    <h2 id="english">English — Terms of Use &amp; Subscription Terms</h2>
    <p><strong>Effective date:</strong> 20 December 2026 · <strong>Provider &amp; Developer:</strong> Hüseyin Yalçın (<a href="mailto:${CONTACT}">${CONTACT}</a>)</p>
    <p>FpsPal is an independent companion settings guide and quick-launch cockpit for mobile games on Android, iOS, and iPadOS. It does not modify game files, OBB archives, game memory, or system partitions, and is not affiliated with any game publisher.</p>
    <h3>Optional Subscriptions &amp; One-Time Purchases (Google Play &amp; Apple App Store)</h3>
    <ul>
      <li><strong>Core Free Features:</strong> Hardware-matched settings recipes, home-screen quick-launch widget, and live session mode switching are available without mandatory sign-up or ads.</li>
      <li><strong>Google Play Store (Android):</strong> Optional FpsPal Elite Pro and Beast Mode Pro Monthly and 3-Month Season subscriptions are billed through Google Play Billing and renew automatically at the end of each billing period unless canceled before period end in <strong>Google Play → Payments &amp; subscriptions → Subscriptions</strong>.</li>
      <li><strong>Apple App Store (iOS &amp; iPadOS):</strong> Optional FpsPal Elite Pro subscriptions are governed by Apple's Standard End User License Agreement (<a href="https://www.apple.com/legal/internet-services/itunes/dev/stdeula/" rel="noopener">Apple Standard EULA</a>) and renew automatically unless canceled at least 24 hours before the end of the current billing period in <strong>Apple ID Account Settings → Subscriptions</strong>.</li>
      <li><strong>3-Day Free Trial (Eligible Subscriptions):</strong> Eligible new subscribers may receive a 3-day free trial on recurring subscription plans. If you cancel before the 3-day trial ends in Google Play or Apple ID Subscription settings, you will not be charged; otherwise the selected subscription renews automatically at its stated price.</li>
      <li><strong>Lifetime Plans:</strong> Lifetime Unlock plans on Google Play and Apple App Store are one-time purchases and do not renew automatically.</li>
      <li><strong>Refunds &amp; Statutory Consumer Rights:</strong> Billing, cancellation, and refund requests are processed directly by Google Play or Apple App Store under their respective store rules, without prejudice to mandatory statutory consumer rights (including Turkish Consumer Protection Law No. 6502 Art. 52 on Subscription Contracts and Distance Contracts Regulation).</li>
    </ul>
    <p>Contact &amp; Legal Inquiries: Hüseyin Yalçın — <a href="mailto:${CONTACT}">${CONTACT}</a> · <a href="../privacy/">Privacy Policy</a> · <a href="../support/">Support</a></p>

    <hr>

    <div lang="tr">
      <h2 id="turkce">Türkçe — Kullanım Koşulları ve Abonelik Sözleşmesi (6502 m. 52 &amp; 5651 Künye)</h2>
      <p><strong>Yürürlük tarihi:</strong> 20 Aralık 2026 · <strong>Hizmet Sağlayıcı / Geliştirici:</strong> Hüseyin Yalçın (<a href="mailto:${CONTACT}">${CONTACT}</a>)</p>
      <p>FpsPal; Android, iOS ve iPadOS cihazlarda donanıma uygun oyun içi ayar reçetesi, ana ekran widget'ı ve bildirim/Dinamik Ada mod kokpiti sunan bağımsız bir yardımcı uygulamadır. Oyun dosyalarına, OBB paketlerine, oyun belleğine veya sistem bölümlerine müdahale etmez ve hiçbir oyun yayıncısıyla bağlantılı değildir.</p>
      <h3>İsteğe Bağlı Abonelikler ve Tek Seferlik Satın Alımlar (6502 Sayılı Kanun m. 52 Bilgilendirmesi)</h3>
      <ul>
        <li><strong>Ücretsiz Temel Özellikler:</strong> İşlemciye özel ayar reçeteleri, hızlı oyun başlatma widget'ı ve mod kokpiti zorunlu üyelik veya reklam olmadan ücretsiz sunulur.</li>
        <li><strong>Google Play Store (Android):</strong> İsteğe bağlı FpsPal Elit Pro ve Canavar Modu Pro Aylık ve 3 Aylık Sezonluk abonelikleri Google Play Faturalandırma sistemi üzerinden tahsil edilir; ilgili fatura dönemi sona ermeden önce <strong>Google Play → Ödemeler ve abonelikler → Abonelikler</strong> menüsünden iptal edilmediği sürece dönem sonunda güncel paket bedeli üzerinden otomatik olarak yenilenir.</li>
        <li><strong>Apple App Store (iOS ve iPadOS):</strong> İsteğe bağlı FpsPal Elit Pro abonelikleri Apple Standart Son Kullanıcı Lisans Sözleşmesi'ne (<a href="https://www.apple.com/legal/internet-services/itunes/dev/stdeula/" rel="noopener">Apple Standard EULA</a>) tabidir ve mevcut dönem bitiminden en az 24 saat önce <strong>Apple Kimliği Hesap Ayarları → Abonelikler</strong> bölümünden iptal edilmezse otomatik olarak yenilenir.</li>
        <li><strong>3 Günlük Ücretsiz Deneme (Uygun Abonelikler):</strong> Uygun yeni abonelere yinelenen abonelik planlarında ilk 3 gün ücretsiz deneme sunulabilir. Deneme süresi bitmeden Google Play veya Apple Kimliği Abonelikler ayarlarından iptal ederseniz hiçbir ücret alınmaz; iptal edilmezse seçilen dönem tutarından otomatik olarak yenilenir.</li>
        <li><strong>Ömür Boyu (Lifetime) Paketler:</strong> Ömür Boyu paketler tek seferlik satın alımdır; abonelik değildir ve otomatik yenilenmez.</li>
        <li><strong>İptal, Cayma ve İade (6502 m. 52 &amp; Mesafeli Sözleşmeler):</strong> Aboneliğinizi dilediğiniz an herhangi bir taahhüt veya cezai şart olmaksızın ilgili uygulama mağazası ayarlarından iptal edebilirsiniz; iptal işlemi mevcut fatura döneminin sonunda yürürlüğe girer. Ödeme ve iade işlemleri 6502 sayılı Tüketicinin Korunması Hakkında Kanun'un 52. maddesi (Abonelik Sözleşmeleri) ve Mesafeli Sözleşmeler Yönetmeliği kapsamındaki yasal haklarınız saklı kalmak kaydıyla ilgili mağaza (Google Play / Apple App Store) üzerinden yürütülür.</li>
      </ul>
      <p><strong>İletişim ve Künye (5651 &amp; KVKK):</strong> Hüseyin Yalçın — <a href="mailto:${CONTACT}">${CONTACT}</a> · <a href="../privacy/">Gizlilik Politikası ve KVKK Aydınlatma Metni</a> · <a href="../support/">Destek ve Hesap Silme</a></p>
    </div>
  </main>
  <footer><p class="small">© 2026 Hüseyin Yalçın · FpsPal</p></footer>
</body>
</html>
`;
}

function supportPage() {
  const url = abs("support/");
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <title>FpsPal Support &amp; Account Help</title>
  <meta name="description" content="Official FpsPal support page for iOS, iPadOS, and Android: in-app feedback, Restore Purchases, and cloud account deletion.">
  <link rel="canonical" href="${url}">
  <link rel="icon" href="../favicon.svg" type="image/svg+xml">
  <link rel="stylesheet" href="../styles.css">
</head>
<body>
  <header class="top"><a class="brand" href="../"><span class="logo" aria-hidden="true">◆</span> FpsPal</a></header>
  <main class="doc">
    <h1>FpsPal Support</h1>
    <p>Need help with FpsPal on iPhone, iPad, or Android? Reach us directly at <a href="mailto:${CONTACT}">${CONTACT}</a> or use the in-app Quick Feedback sheet.</p>
    <h2>Account &amp; Cloud Data Deletion</h2>
    <p>You can permanently delete your optional cloud sync record inside the app via <strong>Settings → Delete Account &amp; Cloud Data</strong> (which also revokes Sign in with Apple tokens), or by emailing <a href="mailto:${CONTACT}">${CONTACT}</a>.</p>
    <h2>Restore Purchases</h2>
    <p>Open <strong>Elite Club → Restore Purchases</strong> to restore any active App Store or Google Play purchase.</p>
    <p><a href="../privacy/">Privacy Policy</a> · <a href="../terms/">Terms of Use (EULA)</a></p>
  </main>
  <footer><p class="small">© 2026 FpsPal</p></footer>
</body>
</html>
`;
}

export function buildFiles() {
  const entries = getGuideEntries();
  const files = {};
  for (const l of LOCALES) files[join(l.path, "index.html")] = landing(l);
  files["privacy/index.html"] = privacyPage();
  files["terms/index.html"] = termsPage();
  files["support/index.html"] = supportPage();
  files["beast/index.html"] = beastCompanionPage();
  files["beast/fpspal-beast.ps1"] = BEAST_PS1;
  files["beast/fpspal-beast.sh"] = BEAST_SH;
  files["guides/index.html"] = guideIndexPage(entries);
  for (const e of entries) files[join(e.path, "index.html")] = guideDetailPage(e);
  files["404.html"] = notFound();
  files["sitemap.xml"] = sitemap(entries);
  files["robots.txt"] = `User-agent: *\nAllow: /\n\nSitemap: ${abs("sitemap.xml")}\n`;
  files["styles.css"] = CSS;
  files["favicon.svg"] = FAVICON;
  files[".nojekyll"] = "";
  return files;
}

if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
  const check = process.argv.includes("--check");
  let stale = 0;
  for (const [file, content] of Object.entries(buildFiles())) {
    const p = join(outDir, file);
    if (check) {
      if (!existsSync(p) || readFileSync(p, "utf8").replace(/\r\n/g, "\n") !== content.replace(/\r\n/g, "\n")) { console.error(`stale: site/${file}`); stale++; }
    } else {
      mkdirSync(dirname(p), { recursive: true });
      writeFileSync(p, content);
      console.log(`wrote site/${file.replace(/\\/g, "/")}`);
    }
  }
  if (check && stale) { console.error("site/ is out of date: run node tools/build_site.mjs"); process.exit(1); }
  if (check) console.log("site/ is up to date.");
}
