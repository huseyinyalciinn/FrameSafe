#!/usr/bin/env node
/**
 * FpsPal — Play Store Asset Pipeline
 *
 * Generates Google Play Console–ready visual assets from:
 *  1) Vector launcher icon geometry -> 512x512 32-bit sRGB PNG (full square, no pre-rounding)
 *  2) Localized Feature Graphics (TR + EN) -> 1024x500 24-bit RGB PNG (no alpha, safe zones respected)
 *  3) 7 TR + 7 EN Framed Phone Screenshots -> 1080x1920 (9:16) 24-bit RGB PNG (no alpha)
 *
 * Outputs directly into fastlane/metadata/android/{en-US,tr-TR}/images/
 * Zero external npm dependencies: uses local Chrome/Edge headless + ffmpeg.
 */

import fs from "node:fs";
import path from "node:path";
import os from "node:os";
import { execFileSync } from "node:child_process";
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

function imgDataUri(absPath) {
  const buf = fs.readFileSync(absPath);
  return `data:image/png;base64,${buf.toString("base64")}`;
}

function renderHtmlToPng(html, width, height, outPath, { stripAlpha = true } = {}) {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "fpspal-store-"));
  const htmlPath = path.join(tmpDir, "render.html");
  const rawPng = path.join(tmpDir, "raw.png");
  const userDataDir = path.join(tmpDir, "profile");

  try {
    fs.writeFileSync(htmlPath, html, "utf8");
    const fileUrl = pathToFileURL(htmlPath).href;

    execFileSync(
      BROWSER,
      [
        "--headless=new",
        "--disable-gpu",
        "--hide-scrollbars",
        "--no-first-run",
        "--no-default-browser-check",
        "--force-device-scale-factor=1",
        `--user-data-dir=${userDataDir}`,
        `--window-size=${width},${height}`,
        `--screenshot=${rawPng}`,
        fileUrl,
      ],
      { stdio: "pipe", timeout: 30000 }
    );

    if (!fs.existsSync(rawPng)) {
      throw new Error(`Headless browser did not produce ${rawPng}`);
    }

    ensureDir(path.dirname(outPath));
    // Use ffmpeg to guarantee exact dimensions and exact pixel format (rgb24 = 24-bit no alpha; rgba = 32-bit for icon)
    const pixFmt = stripAlpha ? "rgb24" : "rgba";
    execFileSync(
      "ffmpeg",
      [
        "-y",
        "-loglevel",
        "error",
        "-i",
        rawPng,
        "-vf",
        `crop=${width}:${height}:0:0`,
        "-pix_fmt",
        pixFmt,
        outPath,
      ],
      { stdio: "pipe", timeout: 20000 }
    );
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
}

function buildIconHtml() {
  // Matches app/src/main/res/drawable/ic_launcher_{background,foreground}.xml
  // Full square 512x512, no pre-rounded corners, no drop shadow, primary shield inside 62% safe circle.
  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>
  * { margin: 0; padding: 0; box-sizing: border-box; }
  html, body { width: 512px; height: 512px; overflow: hidden; background: #0D1117; }
</style>
</head>
<body>
  <svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 108 108">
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
    <!-- Full square OLED background -->
    <rect width="108" height="108" fill="url(#bgGlow)" />
    <!-- Subtle inner ring matching ic_launcher_background.xml -->
    <circle cx="54" cy="54" r="42" fill="#161B22" stroke="#212B27" stroke-width="0.9" />
    <!-- Shield outline matching ic_launcher_foreground.xml (strictly inside 62% safe zone) -->
    <path d="M54,24 L78,33 V53 C78,68 67.5,79.5 54,84 C40.5,79.5 30,68 30,53 V33 Z"
          fill="url(#shieldFill)" stroke="url(#accentGreen)" stroke-width="3.6" stroke-linejoin="round" />
    <!-- Smooth Play / FPS Triangle -->
    <path d="M47,42 L66,53 L47,64 Z" fill="url(#accentGreen)" />
  </svg>
</body>
</html>`;
}

function buildFeatureGraphicHtml(locale, phoneImgDataUri) {
  const copy =
    locale === "tr-TR"
      ? {
          kicker: "DONANIMA ÖZEL OYUN REHBERİ",
          headline: "Telefonuna özel<br/>oyun içi ayarlar.",
          sub: "Daha serin, daha stabil FPS — oyun dosyalarına dokunmadan.",
          pills: ["Root Yok", "Dosyalara Dokunmaz", "Reklamsız"],
        }
      : {
          kicker: "HARDWARE-MATCHED GAME GUIDE",
          headline: "In-game settings<br/>for your phone.",
          sub: "Cooler, steadier FPS — without touching game files.",
          pills: ["No Root", "No File Access", "No Ads"],
        };

  // Safe zone: >= 56px margin on all sides; center 160x160 (432..592, 170..330) kept calm & text-free
  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>
  * { margin: 0; padding: 0; box-sizing: border-box; }
  html, body {
    width: 1024px;
    height: 500px;
    overflow: hidden;
    font-family: "Segoe UI", system-ui, -apple-system, sans-serif;
    background: #080C10;
    color: #F0F6FC;
  }
  .canvas {
    position: relative;
    width: 1024px;
    height: 500px;
    background:
      radial-gradient(circle at 80% 42%, rgba(63, 185, 80, 0.22) 0%, rgba(13, 17, 23, 0) 52%),
      radial-gradient(circle at 18% 82%, rgba(88, 166, 255, 0.14) 0%, rgba(13, 17, 23, 0) 48%),
      linear-gradient(135deg, #090D12 0%, #0D1117 55%, #0A1410 100%);
    overflow: hidden;
  }
  .grid-bg {
    position: absolute;
    inset: 0;
    background-image:
      linear-gradient(rgba(255,255,255,0.025) 1px, transparent 1px),
      linear-gradient(90deg, rgba(255,255,255,0.025) 1px, transparent 1px);
    background-size: 40px 40px;
    mask-image: radial-gradient(circle at 70% 50%, black 20%, transparent 80%);
  }
  .left {
    position: absolute;
    left: 60px;
    top: 58px;
    width: 470px;
    z-index: 2;
  }
  .brand-row {
    display: flex;
    align-items: center;
    gap: 14px;
    margin-bottom: 22px;
  }
  .brand-name {
    font-size: 32px;
    font-weight: 800;
    letter-spacing: -0.5px;
    color: #FFFFFF;
  }
  .kicker {
    font-size: 13px;
    font-weight: 700;
    letter-spacing: 1.8px;
    color: #3FB950;
    margin-bottom: 10px;
  }
  h1 {
    font-size: 46px;
    font-weight: 800;
    line-height: 1.1;
    letter-spacing: -1px;
    color: #F0F6FC;
    margin-bottom: 16px;
  }
  .sub {
    font-size: 19px;
    line-height: 1.4;
    color: #9BA6B2;
    margin-bottom: 24px;
    max-width: 430px;
  }
  .pills {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }
  .pill {
    padding: 8px 14px;
    border-radius: 999px;
    background: rgba(63, 185, 80, 0.12);
    border: 1px solid rgba(63, 185, 80, 0.35);
    color: #7EE787;
    font-size: 14px;
    font-weight: 700;
  }
  .phone-wrap {
    position: absolute;
    right: 64px;
    top: 46px;
    width: 320px;
    height: 520px;
    border-radius: 34px;
    background: #161B22;
    padding: 10px;
    border: 2px solid #30363D;
    box-shadow: 0 24px 64px rgba(0, 0, 0, 0.72), 0 0 0 1px rgba(63, 185, 80, 0.18);
    z-index: 2;
  }
  .phone-screen {
    width: 100%;
    height: 100%;
    border-radius: 25px;
    overflow: hidden;
    background: #0D1117;
  }
  .phone-screen img {
    width: calc(100% + 5px);
    height: auto;
    display: block;
    object-fit: cover;
    object-position: left top;
  }
</style>
</head>
<body>
  <div class="canvas">
    <div class="grid-bg"></div>
    <div class="left">
      <div class="brand-row">
        <svg xmlns="http://www.w3.org/2000/svg" width="46" height="46" viewBox="0 0 108 108">
          <rect width="108" height="108" rx="24" fill="#161B22" stroke="#2D3732" stroke-width="2" />
          <path d="M54,22 L78,31 V52 C78,67 67.5,79 54,84 C40.5,79 30,67 30,52 V31 Z"
                fill="#12331A" stroke="#3FB950" stroke-width="4" stroke-linejoin="round" />
          <path d="M47,41 L66,52 L47,63 Z" fill="#3FB950" />
        </svg>
        <span class="brand-name">FpsPal</span>
      </div>
      <div class="kicker">${copy.kicker}</div>
      <h1>${copy.headline}</h1>
      <p class="sub">${copy.sub}</p>
      <div class="pills">
        ${copy.pills.map((p) => `<span class="pill">${p}</span>`).join("")}
      </div>
    </div>
    <div class="phone-wrap">
      <div class="phone-screen">
        <img src="${phoneImgDataUri}" alt="FpsPal" />
      </div>
    </div>
  </div>
</body>
</html>`;
}

function buildScreenshotHtml({ kicker, headline, sub, accent, imgUri }) {
  // 1080x1920 (9:16), strictly compliant with Google Play <= 2:1 ratio, thumbnail-legible header
  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>
  * { margin: 0; padding: 0; box-sizing: border-box; }
  html, body {
    width: 1080px;
    height: 1920px;
    overflow: hidden;
    font-family: "Segoe UI", system-ui, -apple-system, sans-serif;
    background: #080C10;
    color: #F0F6FC;
  }
  .canvas {
    position: relative;
    width: 1080px;
    height: 1920px;
    background:
      radial-gradient(circle at 50% 8%, ${accent === "blue" ? "rgba(88, 166, 255, 0.20)" : "rgba(63, 185, 80, 0.20)"} 0%, rgba(8, 12, 16, 0) 46%),
      linear-gradient(180deg, #0B1016 0%, #0D1117 50%, #080C10 100%);
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 76px 64px 0 64px;
  }
  .header {
    width: 100%;
    text-align: center;
    margin-bottom: 44px;
    z-index: 2;
  }
  .kicker {
    display: inline-block;
    padding: 10px 22px;
    border-radius: 999px;
    background: ${accent === "blue" ? "rgba(88, 166, 255, 0.14)" : "rgba(63, 185, 80, 0.14)"};
    border: 1px solid ${accent === "blue" ? "rgba(88, 166, 255, 0.35)" : "rgba(63, 185, 80, 0.35)"};
    color: ${accent === "blue" ? "#79C0FF" : "#7EE787"};
    font-size: 22px;
    font-weight: 800;
    letter-spacing: 2px;
    margin-bottom: 24px;
  }
  h1 {
    font-size: 62px;
    font-weight: 800;
    line-height: 1.12;
    letter-spacing: -1.2px;
    color: #FFFFFF;
    margin-bottom: 18px;
  }
  .sub {
    font-size: 29px;
    font-weight: 500;
    line-height: 1.35;
    color: #9BA6B2;
  }
  .phone-frame {
    width: 820px;
    height: 1520px;
    border-radius: 56px 56px 0 0;
    background: linear-gradient(180deg, #242B34 0%, #161B22 100%);
    padding: 18px 18px 0 18px;
    border: 2px solid #363E48;
    border-bottom: none;
    box-shadow:
      0 -12px 60px rgba(0, 0, 0, 0.65),
      0 0 0 1px rgba(255, 255, 255, 0.04);
    overflow: hidden;
    flex-shrink: 0;
  }
  .phone-screen {
    width: 100%;
    height: 100%;
    border-radius: 40px 40px 0 0;
    overflow: hidden;
    background: #0D1117;
  }
  .phone-screen img {
    /* Slight 1.3% horizontal overscan cleanly hides Samsung's 8px right-edge handle */
    width: 101.4%;
    height: auto;
    display: block;
    object-fit: cover;
    object-position: left top;
  }
</style>
</head>
<body>
  <div class="canvas">
    <div class="header">
      <div class="kicker">${kicker}</div>
      <h1>${headline}</h1>
      <p class="sub">${sub}</p>
    </div>
    <div class="phone-frame">
      <div class="phone-screen">
        <img src="${imgUri}" alt="FpsPal Screenshot" />
      </div>
    </div>
  </div>
</body>
</html>`;
}

const SLIDES = {
  "tr-TR": {
    rawDir: path.join(ROOT, "store_assets", "raw_screenshots", "tr"),
    items: [
      {
        file: "01_games.png",
        kicker: "OTOMATİK DONANIM TANIMA",
        headline: "Telefonunu tanır,<br/>oyunlarını bulur",
        sub: "İşlemci, GPU, RAM ve ekran Hz tek bakışta",
        accent: "green",
      },
      {
        file: "02_recipe_modes.png",
        kicker: "3 KONFOR MODU",
        headline: "Oyunun kendi menüsünde<br/>adım adım",
        sub: "Serin Pil, Dengeli Akıcı veya Maksimum Stabil FPS",
        accent: "green",
      },
      {
        file: "03_why_setting.png",
        kicker: "ŞEFFAF AYAR REÇETESİ",
        headline: "Her ayarın<br/>bir nedeni var",
        sub: "Her seçeneğin ısı ve kare hızına etkisi açıkça yazılır",
        accent: "blue",
      },
      {
        file: "04_pre_game_check.png",
        kicker: "OYUN ÖNCESİ KONTROL",
        headline: "Maça girmeden<br/>sıcaklığı kontrol et",
        sub: "Canlı pil sıcaklığı, şarj uyarısı ve isteğe bağlı DND",
        accent: "green",
      },
      {
        file: "05_community_votes.png",
        kicker: "TOPLULUK DENEYİMİ",
        headline: "Aynı işlemcili oyuncular<br/>ne diyor?",
        sub: "Üyeliksiz ve anonim geri bildirimlerle doğrulanmış profiller",
        accent: "blue",
      },
      {
        file: "06_device_health.png",
        kicker: "CANLI CİHAZ SAĞLIĞI",
        headline: "Gerçek donanım,<br/>gerçek sıcaklık",
        sub: "SoC, GPU, termal pay ve dürüst pil/ısı rehberi",
        accent: "green",
      },
      {
        file: "07_settings.png",
        kicker: "GÜVENLİ VE ŞEFFAF",
        headline: "Reklamsız.<br/>Dosyalara dokunmaz.",
        sub: "Root yok, izleme yok, yalnızca şeffaf sistem izinleri",
        accent: "blue",
      },
    ],
  },
  "en-US": {
    rawDir: path.join(ROOT, "store_assets", "raw_screenshots", "en"),
    items: [
      {
        file: "01_games.png",
        kicker: "AUTO HARDWARE DETECTION",
        headline: "Knows your phone,<br/>finds your games",
        sub: "Chipset, GPU, RAM & refresh rate in one tap",
        accent: "green",
      },
      {
        file: "02_recipe_modes.png",
        kicker: "3 COMFORT MODES",
        headline: "Step by step in the<br/>game's own menu",
        sub: "Cool & Battery, Balanced Smooth, or Max Stable FPS",
        accent: "green",
      },
      {
        file: "03_why_setting.png",
        kicker: "EXPLAINED SETTINGS",
        headline: "Every setting<br/>clearly explained",
        sub: "See how each option affects heat and frame stability",
        accent: "blue",
      },
      {
        file: "04_pre_game_check.png",
        kicker: "PRE-FLIGHT CHECK",
        headline: "Check heat before<br/>the match",
        sub: "Live battery temperature, charging alert & optional DND",
        accent: "green",
      },
      {
        file: "05_community_votes.png",
        kicker: "COMMUNITY EXPERIENCE",
        headline: "What players with<br/>your chip say",
        sub: "Anonymous, no-account reports from real devices",
        accent: "blue",
      },
      {
        file: "06_device_health.png",
        kicker: "LIVE DEVICE HEALTH",
        headline: "Real hardware,<br/>real temperature",
        sub: "Chipset, GPU, thermal headroom & honest battery guide",
        accent: "green",
      },
      {
        file: "07_settings.png",
        kicker: "SAFE & TRANSPARENT",
        headline: "No ads.<br/>No game file access.",
        sub: "No root, no tracking, only transparent permissions",
        accent: "blue",
      },
    ],
  },
};

function verifyPng(filePath, expectedW, expectedH, expectAlpha, maxBytes) {
  const size = fs.statSync(filePath).size;
  const out = execFileSync(
    "ffprobe",
    [
      "-v",
      "error",
      "-select_streams",
      "v:0",
      "-show_entries",
      "stream=width,height,pix_fmt",
      "-of",
      "csv=p=0",
      filePath,
    ],
    { encoding: "utf8" }
  ).trim();
  const [wStr, hStr, pixFmt] = out.split(",");
  const w = Number(wStr);
  const h = Number(hStr);
  const hasAlpha = pixFmt.includes("a");
  const ok =
    w === expectedW &&
    h === expectedH &&
    hasAlpha === expectAlpha &&
    size <= maxBytes;

  const rel = path.relative(ROOT, filePath);
  const kb = (size / 1024).toFixed(1);
  console.log(
    `${ok ? "OK  " : "FAIL"} | ${w}x${h} | ${pixFmt.padEnd(5)} | ${kb.padStart(6)} KB | ${rel}`
  );
  if (!ok) {
    throw new Error(
      `Validation failed for ${rel}: got ${w}x${h} ${pixFmt} (${size} bytes)`
    );
  }
}

function main() {
  console.log(`Using browser: ${BROWSER}`);
  const iconHtml = buildIconHtml();

  for (const locale of ["en-US", "tr-TR"]) {
    const imgRoot = path.join(ROOT, "fastlane", "metadata", "android", locale, "images");
    const shotsDir = path.join(imgRoot, "phoneScreenshots");
    ensureDir(shotsDir);

    // 1. 512x512 App Icon (32-bit RGBA PNG, <= 1 MB)
    const iconOut = path.join(imgRoot, "icon.png");
    renderHtmlToPng(iconHtml, 512, 512, iconOut, { stripAlpha: false });
    verifyPng(iconOut, 512, 512, true, 1024 * 1024);

    // 2. 1024x500 Feature Graphic (24-bit RGB PNG, no alpha, <= 15 MB)
    const cfg = SLIDES[locale];
    const heroRaw = path.join(cfg.rawDir, "01_games.png");
    const fgHtml = buildFeatureGraphicHtml(locale, imgDataUri(heroRaw));
    const fgOut = path.join(imgRoot, "featureGraphic.png");
    renderHtmlToPng(fgHtml, 1024, 500, fgOut, { stripAlpha: true });
    verifyPng(fgOut, 1024, 500, false, 15 * 1024 * 1024);

    // 3. 7 Framed Phone Screenshots (1080x1920, 9:16, 24-bit RGB PNG, <= 8 MB)
    for (const item of cfg.items) {
      const rawPath = path.join(cfg.rawDir, item.file);
      const html = buildScreenshotHtml({
        kicker: item.kicker,
        headline: item.headline,
        sub: item.sub,
        accent: item.accent,
        imgUri: imgDataUri(rawPath),
      });
      const outPath = path.join(shotsDir, item.file);
      renderHtmlToPng(html, 1080, 1920, outPath, { stripAlpha: true });
      verifyPng(outPath, 1080, 1920, false, 8 * 1024 * 1024);
    }
  }

  console.log("\nAll 18 Play Store visual assets generated and verified successfully.");
}

main();
