#!/usr/bin/env node
/**
 * FpsPal — Apple App Store 24-bit RGB Visual Asset Pipeline
 *
 * Generates App Store Connect–ready visual assets (strictly pix_fmt=rgb24, ZERO alpha):
 *  1) 1024x1024 App Icon -> fastlane/metadata/ios/icon_1024.png AND ios/FpsPalApp/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png
 *  2) 7 EN + 7 TR 6.9" iPhone Screenshots (1320x2868, rgb24)
 *  3) 7 EN + 7 TR 13" iPad Pro Screenshots (2064x2752, rgb24)
 *
 * Zero external npm dependencies: uses local Chrome/Edge headless + ffmpeg.
 */
import fs from "node:fs";
import path from "node:path";
import os from "node:os";
import { execFileSync, spawn } from "node:child_process";
import { fileURLToPath, pathToFileURL } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, "..");

const BROWSER_CANDIDATES = [
  "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
  "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe",
  "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
  "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe",
];

function findBrowser() {
  for (const p of BROWSER_CANDIDATES) {
    if (fs.existsSync(p)) return p;
  }
  throw new Error("No Chromium/Edge browser found for headless rendering.");
}

const BROWSER = findBrowser();

function ensureDir(dir) {
  fs.mkdirSync(dir, { recursive: true });
}

async function renderHtmlToRgb24Png(html, width, height, outPath) {
  if (!process.argv.includes("--force") && fs.existsSync(outPath)) {
    return;
  }
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "fpspal-ios-asset-"));
  const htmlPath = path.join(tmpDir, "render.html");
  const rawPng = path.join(tmpDir, "raw.png");
  const userDataDir = path.join(tmpDir, "profile");

  try {
    fs.writeFileSync(htmlPath, html, "utf8");
    const fileUrl = pathToFileURL(htmlPath).href;
    await new Promise((resolve, reject) => {
      const child = spawn(
        BROWSER,
        [
          "--headless=new",
          "--disable-gpu",
          "--disable-extensions",
          "--disable-background-networking",
          "--hide-scrollbars",
          "--no-first-run",
          "--no-default-browser-check",
          "--force-device-scale-factor=1",
          `--user-data-dir=${userDataDir}`,
          `--window-size=${width},${height}`,
          `--screenshot=${rawPng}`,
          fileUrl,
        ],
        { stdio: ["ignore", "ignore", "pipe"] }
      );
      let done = false;
      const finish = (err) => {
        if (done) return;
        done = true;
        clearInterval(poll);
        clearTimeout(timer);
        try { child.kill(); } catch {}
        if (err) reject(err);
        else resolve();
      };
      child.stderr.on("data", (chunk) => {
        if (String(chunk).includes("bytes written to file")) {
          setTimeout(() => finish(), 150);
        }
      });
      child.on("exit", () => {
        if (fs.existsSync(rawPng) && fs.statSync(rawPng).size > 1000) finish();
      });
      child.on("error", (e) => finish(e));
      const poll = setInterval(() => {
        if (fs.existsSync(rawPng) && fs.statSync(rawPng).size > 1000) {
          setTimeout(() => finish(), 200);
        }
      }, 250);
      const timer = setTimeout(() => finish(new Error(`Timed out rendering ${outPath}`)), 25000);
    });
    ensureDir(path.dirname(outPath));
    execFileSync(
      "ffmpeg",
      [
        "-y",
        "-loglevel",
        "error",
        "-i",
        rawPng,
        "-vf",
        `scale=${width}:${height}:flags=lanczos`,
        "-pix_fmt",
        "rgb24",
        outPath,
      ],
      { stdio: "pipe", timeout: 20000 }
    );
  } finally {
    try { fs.rmSync(tmpDir, { recursive: true, force: true }); } catch {}
  }
}

function buildAppIcon1024Html() {
  return `<!doctype html>
<html>
<head><meta charset="utf-8" /><style>*{margin:0;padding:0;box-sizing:border-box}html,body{width:1024px;height:1024px;overflow:hidden;background:#0D1117}</style></head>
<body>
  <svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 108 108">
    <defs>
      <radialGradient id="bgGlow" cx="50%" cy="45%" r="55%">
        <stop offset="0%" stop-color="#1A2622" />
        <stop offset="65%" stop-color="#131920" />
        <stop offset="100%" stop-color="#0D1117" />
      </radialGradient>
      <linearGradient id="shieldFill" x1="0%" y1="0%" x2="0%" y2="100%">
        <stop offset="0%" stop-color="#174422" />
        <stop offset="100%" stop-color="#0E2915" />
      </linearGradient>
      <linearGradient id="accentGreen" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="#4EE365" />
        <stop offset="100%" stop-color="#2EA043" />
      </linearGradient>
    </defs>
    <rect width="108" height="108" fill="url(#bgGlow)" />
    <circle cx="54" cy="54" r="42" fill="#161B22" stroke="#212B27" stroke-width="0.9" />
    <path d="M54,24 L78,33 V53 C78,68 67.5,79.5 54,84 C40.5,79.5 30,68 30,53 V33 Z"
          fill="url(#shieldFill)" stroke="url(#accentGreen)" stroke-width="3.6" stroke-linejoin="round" />
    <path d="M47,42 L66,53 L47,64 Z" fill="url(#accentGreen)" />
  </svg>
</body>
</html>`;
}

const SLIDES = {
  "en-US": [
    { file: "01_games.png", kicker: "APPLE SILICON MATCHED", title: "In-Game Settings for Your iPhone", sub: "Automatic A12–A18 Pro & M1–M4 detection with 120Hz ProMotion awareness.", badge: "A18 Pro · 120Hz · Cool / Ready", cards: ["PUBG Mobile · 90 FPS Balanced", "Call of Duty: Mobile · 90 FPS", "Genshin Impact · 60 FPS Cool", "Mobile Legends · 120 FPS Max"] },
    { file: "02_dynamic_island.png", kicker: "DYNAMIC ISLAND COCKPIT", title: "Switch Comfort Modes Mid-Match", sub: "Live Activity lets you switch Cool, Balanced, or Max FPS without leaving your game.", badge: "Dynamic Island · Live Activity", cards: ["Active Match: PUBG Mobile (90 FPS)", "Cool · Balanced · Max FPS", "1-Tap End & Match Thermal Report", "Zero screen overlays · 0% risk"] },
    { file: "03_recipe_checklist.png", kicker: "STEP-BY-STEP RECIPE", title: "Apply Settings in 20 Seconds", sub: "Clear graphics, frame-rate, shadows, and anti-aliasing checklist with reasons.", badge: "5 / 5 Applied · Balanced Smooth", cards: ["Graphics: Smooth", "Frame Rate: Extreme+ (90 FPS)", "Anti-Aliasing: 2x", "Shadows: Disable"] },
    { file: "04_readiness_xray.png", kicker: "GAMING READINESS X-RAY", title: "Catch Hidden 60Hz Caps Early", sub: "Detects Low Power Mode ProMotion caps, charging heat, and low free storage.", badge: "Official iOS Telemetry Only", cards: ["Low Power Mode: Off (120Hz Active)", "Free Storage: 64.2 GB Ready", "Thermal State: Nominal / Cool", "Memory: 8.0 GB RAM"] },
    { file: "05_charts_share.png", kicker: "MATCH THERMAL KARNE", title: "Track & Share Every Match", sub: "Swift Charts thermal and battery history with 1080×1350 OLED match cards.", badge: "On-Device History · ShareLink", cards: ["PUBG Mobile · 22 min · Cool", "Genshin Impact · 28 min · Cool", "Battery Drop: -7% avg", "Export OLED Match Card"] },
    { file: "06_elite_themes.png", kicker: "ZERO ADS · ELITE PRO", title: "Luxury OLED Cockpit Themes", sub: "Optional StoreKit 2 Elite Pro unlocks 90-day charts, 3 OLED skins & unlimited pins.", badge: "No Ads · No Tracking", cards: ["24K Champion Gold", "Crimson Fire", "Cyber Emerald", "Restore Purchases anytime"] },
    { file: "07_privacy_sync.png", kicker: "PRIVATE BY DESIGN", title: "5 Languages & Sign in with Apple", sub: "Instant EN, TR, ID, PT-BR, ES switcher and optional Apple cloud sync with 1-tap delete.", badge: "Sign in with Apple · Private", cards: ["Instant 5-Language Switcher", "Offline-First OTA Catalog", "Sign in with Apple Cloud Sync", "1-Tap Account & Data Deletion"] },
  ],
  "tr-TR": [
    { file: "01_games.png", kicker: "APPLE SILICON UYUMLU", title: "iPhone'una Özel Oyun Ayarları", sub: "Otomatik A12–A18 Pro & M1–M4 çip tespiti ve 120Hz ProMotion uyumu.", badge: "A18 Pro · 120Hz · Serin / Hazır", cards: ["PUBG Mobile · 90 FPS Dengeli", "Call of Duty: Mobile · 90 FPS", "Genshin Impact · 60 FPS Serin", "Mobile Legends · 120 FPS Maks"] },
    { file: "02_dynamic_island.png", kicker: "DİNAMİK ADA KOKPİTİ", title: "Oyundan Çıkmadan Mod Değiştir", sub: "Canlı Etkinlik ile Serin, Dengeli veya Maks FPS arasında anında geçiş yap.", badge: "Dynamic Island · Canlı Kokpit", cards: ["Aktif Maç: PUBG Mobile (90 FPS)", "Serin · Dengeli · Maks FPS", "Tek Dokunuşla Bitir & Karne", "Sıfır ekran üstü müdahale"] },
    { file: "03_recipe_checklist.png", kicker: "ADIM ADIM REÇETE", title: "20 Saniyede Ayarlarını Uygula", sub: "Grafik, kare hızı, gölge ve kenar yumuşatma için gerekçeli kontrol listesi.", badge: "5 / 5 Uygulandı · Dengeli Akıcı", cards: ["Grafikler: Akıcı", "Kare Hızı: Aşırı+ (90 FPS)", "Düzgünleştirme: 2x", "Gölgeler: Kapalı"] },
    { file: "04_readiness_xray.png", kicker: "OYUN HAZIRLIK RÖNTGENİ", title: "Gizli 60Hz Kilidini Yakala", sub: "Düşük Güç Modu 60Hz kısıtını, şarj ısınmasını ve düşük depolamayı anında uyarır.", badge: "Yalnızca Resmi iOS Sensörleri", cards: ["Düşük Güç Modu: Kapalı (120Hz)", "Boş Depolama: 64.2 GB Hazır", "Termal Durum: Serin / Normal", "Bellek: 8.0 GB RAM"] },
    { file: "05_charts_share.png", kicker: "MAÇ TERMAL KARNESİ", title: "Her Maçı Takip Et ve Paylaş", sub: "Swift Charts termal ve pil geçmişi ile 1080×1350 OLED paylaşım kartları.", badge: "Cihaz İçi Geçmiş · ShareLink", cards: ["PUBG Mobile · 22 dk · Serin", "Genshin Impact · 28 dk · Serin", "Pil Tüketimi: Ort. -%7", "OLED Maç Kartını Paylaş"] },
    { file: "06_elite_themes.png", kicker: "REKLAMSIZ · ELİT PRO", title: "Lüks OLED Kokpit Temaları", sub: "İsteğe bağlı Elit Pro ile 90 günlük grafik, 3 OLED tema ve sınırsız sabit oyun.", badge: "Reklamsız · İzleme Yok", cards: ["24K Şampiyon Altını", "Kızıl Ateş", "Siber Neon", "Satın Alımları Geri Yükle"] },
    { file: "07_privacy_sync.png", kicker: "GİZLİLİK ODAKLI", title: "5 Dil & Apple ile Giriş", sub: "Anlık TR, EN, ID, PT-BR, ES dil geçişi ve tek dokunuşla hesap silme.", badge: "Sign in with Apple · Güvenli", cards: ["Anlık 5 Dil Seçici", "Çevrimdışı OTA Katalog", "Apple ile Bulut Eşitleme", "Tek Dokunuşla Hesap Silme"] },
  ],
};

function buildSlideHtml(slide, width, height, isIpad, locale) {
  const scale = isIpad ? 1.15 : 1.0;
  const isTr = locale === "tr-TR";
  const ctaText = isTr ? "▶ Dinamik Ada ile Başlat" : "▶ Launch with Dynamic Island";
  const footerRight = isTr ? "Reklamsız · İzleme Yok" : "No Ads · No Tracking";
  const tabs = isTr
    ? ["Oyunlar", "Sağlık", "Elit", "Ayarlar"]
    : ["Games", "Health", "Elite", "Settings"];
  const metrics = isTr
    ? ["Apple A18 Pro", "120 Hz ProMotion", "Termal: Serin"]
    : ["Apple A18 Pro", "120 Hz ProMotion", "Thermal: Cool"];
  const cardRows = slide.cards
    .map(
      (c) => `<div style="background:#121820;border:1px solid #263140;border-radius:22px;padding:${Math.round(34 * scale)}px ${Math.round(36 * scale)}px;display:flex;justify-content:space-between;align-items:center;font-size:${Math.round(34 * scale)}px;font-weight:700;color:#F0F6FC;">
        <span>${c}</span>
        <span style="color:#3FB950;font-size:${Math.round(36 * scale)}px;">●</span>
      </div>`
    )
    .join("");
  const metricPills = metrics
    .map(
      (m) => `<div style="flex:1;background:#111720;border:1px solid #243040;border-radius:16px;padding:${Math.round(20 * scale)}px;text-align:center;font-size:${Math.round(26 * scale)}px;font-weight:700;color:#D0D7DE;">${m}</div>`
    )
    .join("");
  const tabHtml = tabs
    .map(
      (t, idx) => `<div style="flex:1;text-align:center;font-size:${Math.round(26 * scale)}px;font-weight:700;color:${idx === 0 ? "#3FB950" : "#6E7681"};">${t}</div>`
    )
    .join("");

  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>
  * { margin:0; padding:0; box-sizing:border-box; }
  html, body {
    width:${width}px; height:${height}px; overflow:hidden;
    font-family:"Segoe UI", -apple-system, BlinkMacSystemFont, sans-serif;
    background: radial-gradient(circle at 80% 15%, rgba(63,185,80,0.22), transparent 50%),
                linear-gradient(160deg, #070B10 0%, #0D1117 60%, #08130E 100%);
    color:#F0F6FC;
  }
  .wrap { padding:${Math.round(100 * scale)}px ${Math.round(86 * scale)}px; height:100%; display:flex; flex-direction:column; gap:${Math.round(36 * scale)}px; }
  .kicker { color:#3FB950; font-size:${Math.round(32 * scale)}px; font-weight:800; letter-spacing:3px; }
  h1 { font-size:${Math.round(76 * scale)}px; font-weight:900; line-height:1.08; letter-spacing:-1.5px; }
  .sub { font-size:${Math.round(36 * scale)}px; line-height:1.35; color:#9BA6B2; max-width:${isIpad ? "1500px" : "1080px"}; }
  .device {
    flex:1; background:#090D12; border:4px solid #2D3748; border-radius:${isIpad ? 56 : 74}px;
    padding:${Math.round(42 * scale)}px; display:flex; flex-direction:column; gap:${Math.round(26 * scale)}px;
    box-shadow: 0 36px 90px rgba(0,0,0,0.6);
  }
  .island {
    align-self:center; width:${isIpad ? 260 : 340}px; height:${isIpad ? 24 : 56}px;
    background:#000; border-radius:999px; border:1px solid #1F2937;
    display:flex; align-items:center; justify-content:space-between; padding:0 24px;
    font-size:22px; font-weight:700; color:#3FB950;
  }
  .badge {
    align-self:flex-start; background:rgba(63,185,80,0.16); border:1px solid rgba(63,185,80,0.45);
    color:#7EE787; font-size:${Math.round(30 * scale)}px; font-weight:800;
    padding:14px 26px; border-radius:999px;
  }
  .metrics { display:flex; gap:16px; }
  .cards { display:flex; flex-direction:column; gap:${Math.round(22 * scale)}px; }
  .cta {
    background:linear-gradient(90deg, #2EA043, #3FB950); color:#05140A;
    font-size:${Math.round(34 * scale)}px; font-weight:900; text-align:center;
    padding:${Math.round(28 * scale)}px; border-radius:22px; margin-top:auto;
  }
  .tabbar {
    display:flex; border-top:1px solid #1F2937; padding-top:${Math.round(24 * scale)}px;
  }
  .footer { display:flex; justify-content:space-between; align-items:center; color:#6E7681; font-size:${Math.round(24 * scale)}px; font-weight:600; }
</style>
</head>
<body>
  <div class="wrap">
    <div class="kicker">${slide.kicker}</div>
    <h1>${slide.title}</h1>
    <div class="sub">${slide.sub}</div>
    <div class="device">
      <div class="island">${isIpad ? "" : "<span>FpsPal</span><span>90 FPS</span>"}</div>
      <div class="badge">${slide.badge}</div>
      <div class="metrics">${metricPills}</div>
      <div class="cards">${cardRows}</div>
      <div class="cta">${ctaText}</div>
      <div class="tabbar">${tabHtml}</div>
      <div class="footer"><span>FpsPal · Native SwiftUI</span><span>${footerRight}</span></div>
    </div>
  </div>
</body>
</html>`;
}

// 1. 1024x1024 rgb24 App Icon
const iconMetaOut = path.join(ROOT, "fastlane", "metadata", "ios", "icon_1024.png");
const iconXcassetsOut = path.join(
  ROOT,
  "ios",
  "FpsPalApp",
  "Assets.xcassets",
  "AppIcon.appiconset",
  "AppIcon-1024.png"
);
await renderHtmlToRgb24Png(buildAppIcon1024Html(), 1024, 1024, iconMetaOut);
ensureDir(path.dirname(iconXcassetsOut));
fs.copyFileSync(iconMetaOut, iconXcassetsOut);
console.log("Generated 1024x1024 rgb24 App Icon (fastlane + Assets.xcassets)");

// 2. 7 EN + 7 TR 6.9" iPhone (1320x2868) & 13" iPad Pro (2064x2752)
for (const [locale, slides] of Object.entries(SLIDES)) {
  for (const slide of slides) {
    const iphoneOut = path.join(ROOT, "fastlane", "metadata", "ios", locale, "screenshots", "iphone69", slide.file);
    await renderHtmlToRgb24Png(buildSlideHtml(slide, 1320, 2868, false, locale), 1320, 2868, iphoneOut);

    const ipadOut = path.join(ROOT, "fastlane", "metadata", "ios", locale, "screenshots", "ipad13", slide.file);
    await renderHtmlToRgb24Png(buildSlideHtml(slide, 2064, 2752, true, locale), 2064, 2752, ipadOut);
  }
  console.log(`Generated 7 iPhone 6.9" (1320x2868) + 7 iPad 13" (2064x2752) rgb24 screenshots for ${locale}`);
}
