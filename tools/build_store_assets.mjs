#!/usr/bin/env node
/**
 * FpsPal — Dual-Store Visual Asset Pipeline v2.0 ("Sub-Zero Obsidian Pro")
 *
 * Outclasses GearUP Booster with clean, honest, 0-copyright-risk 3D glassmorphic
 * OLED compositions — zero banned claims, zero untranslated strings, zero fake ms numbers.
 *
 * Generates:
 *  A) Google Play Store -> fastlane/metadata/android/{en-US,tr-TR}/images/
 *     - icon.png              512x512  32-bit RGBA PNG (<= 1 MB, full square, no pre-rounding)
 *     - featureGraphic.png   1024x500  24-bit RGB  PNG (<= 15 MB, center safe zone kept calm)
 *     - phoneScreenshots/01..08.png  1080x1920 (9:16) 24-bit RGB PNG (<= 8 MB)
 *
 *  B) Samsung Galaxy Store -> store_assets/galaxy_store/{en-US,tr-TR}/
 *     - icon_512.png          512x512  32-bit RGBA PNG (<= 1 MB)
 *     - hero_1200x675.jpg    1200x675  JPG (<= 1 MB)
 *     - screenshots/01..08.png       1080x1920 (9:16) 24-bit RGB PNG (<= 8 MB)
 *
 * Zero external npm dependencies: uses local Chrome/Edge headless (safe spawn kill) + ffmpeg/ffprobe.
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
  "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe",
  "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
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

async function renderHtml(html, width, height, outPath, { mode = "rgb24" } = {}) {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "fpspal-v2-"));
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
          setTimeout(() => finish(), 140);
        }
      });
      child.on("exit", () => {
        if (fs.existsSync(rawPng) && fs.statSync(rawPng).size > 1000) finish();
      });
      child.on("error", (e) => finish(e));
      const poll = setInterval(() => {
        if (fs.existsSync(rawPng) && fs.statSync(rawPng).size > 1000) {
          setTimeout(() => finish(), 180);
        }
      }, 220);
      const timer = setTimeout(() => finish(new Error(`Timed out rendering ${outPath}`)), 28000);
    });

    ensureDir(path.dirname(outPath));
    if (mode === "jpg") {
      execFileSync(
        "ffmpeg",
        ["-y", "-loglevel", "error", "-i", rawPng, "-vf", `crop=${width}:${height}:0:0`, "-q:v", "2", outPath],
        { stdio: "pipe", timeout: 20000 }
      );
    } else {
      execFileSync(
        "ffmpeg",
        ["-y", "-loglevel", "error", "-i", rawPng, "-vf", `crop=${width}:${height}:0:0`, "-pix_fmt", mode, outPath],
        { stdio: "pipe", timeout: 20000 }
      );
    }
  } finally {
    try { fs.rmSync(tmpDir, { recursive: true, force: true }); } catch {}
  }
}

const SHARED_LOGO_SVG = (size = 46) => `
<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 108 108">
  <defs>
    <linearGradient id="smGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#38BDF8" />
      <stop offset="55%" stop-color="#3FB950" />
      <stop offset="100%" stop-color="#2EA043" />
    </linearGradient>
    <linearGradient id="smFill" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#0E342A" />
      <stop offset="100%" stop-color="#081C18" />
    </linearGradient>
  </defs>
  <rect width="108" height="108" rx="26" fill="#091322" stroke="rgba(56,189,248,0.45)" stroke-width="2.5" />
  <path d="M54,20 L80,30 V53 C80,69 68.5,81 54,86 C39.5,81 28,69 28,53 V30 Z"
        fill="url(#smFill)" stroke="url(#smGrad)" stroke-width="4.5" stroke-linejoin="round" />
  <path d="M46,41 L68,53 L46,65 Z" fill="url(#smGrad)" />
</svg>`;

function buildIconHtml() {
  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>* { margin: 0; padding: 0; box-sizing: border-box; } html, body { width: 512px; height: 512px; overflow: hidden; background: #050911; }</style>
</head>
<body>
  <svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 108 108">
    <defs>
      <radialGradient id="bgAura" cx="50%" cy="44%" r="58%">
        <stop offset="0%" stop-color="#102C36" />
        <stop offset="52%" stop-color="#091522" />
        <stop offset="100%" stop-color="#05080F" />
      </radialGradient>
      <radialGradient id="cyanBloom" cx="76%" cy="22%" r="48%">
        <stop offset="0%" stop-color="rgba(56,189,248,0.28)" />
        <stop offset="100%" stop-color="rgba(56,189,248,0)" />
      </radialGradient>
      <radialGradient id="emeraldBloom" cx="28%" cy="78%" r="50%">
        <stop offset="0%" stop-color="rgba(63,185,80,0.26)" />
        <stop offset="100%" stop-color="rgba(63,185,80,0)" />
      </radialGradient>
      <linearGradient id="shieldFill" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="#133F32" />
        <stop offset="100%" stop-color="#091F18" />
      </linearGradient>
      <linearGradient id="ringAccent" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="#38BDF8" />
        <stop offset="55%" stop-color="#4EE365" />
        <stop offset="100%" stop-color="#2EA043" />
      </linearGradient>
    </defs>
    <rect width="108" height="108" fill="url(#bgAura)" />
    <rect width="108" height="108" fill="url(#cyanBloom)" />
    <rect width="108" height="108" fill="url(#emeraldBloom)" />
    <circle cx="54" cy="54" r="41" fill="rgba(13,22,34,0.86)" stroke="rgba(56,189,248,0.22)" stroke-width="0.9" />
    <circle cx="54" cy="54" r="35" fill="none" stroke="rgba(63,185,80,0.18)" stroke-width="0.6" stroke-dasharray="3 2.5" />
    <path d="M54,23 L78,32.5 V53 C78,68 67.5,79.5 54,84.5 C40.5,79.5 30,68 30,53 V32.5 Z"
          fill="url(#shieldFill)" stroke="url(#ringAccent)" stroke-width="3.8" stroke-linejoin="round" />
    <path d="M54,29 L72,36 V52.5 C72,64.2 64.2,73.8 54,78 C43.8,73.8 36,64.2 36,52.5 V36 Z"
          fill="none" stroke="rgba(255,255,255,0.09)" stroke-width="0.9" />
    <path d="M47,42 L67,53 L47,64 Z" fill="url(#ringAccent)" />
  </svg>
</body>
</html>`;
}

function baseStyle(w, h) {
  return `
  * { margin: 0; padding: 0; box-sizing: border-box; }
  html, body {
    width: ${w}px; height: ${h}px; overflow: hidden;
    font-family: "Segoe UI", system-ui, -apple-system, BlinkMacSystemFont, sans-serif;
    background: #04070D; color: #F8FAFC;
    -webkit-font-smoothing: antialiased;
  }
  .bg-grid {
    position: absolute; inset: 0;
    background-image:
      linear-gradient(rgba(56,189,248,0.045) 1px, transparent 1px),
      linear-gradient(90deg, rgba(63,185,80,0.038) 1px, transparent 1px);
    background-size: 48px 48px;
    mask-image: radial-gradient(circle at 50% 42%, black 15%, transparent 82%);
    pointer-events: none;
  }
  .orb {
    position: absolute; border-radius: 50%; filter: blur(60px); pointer-events: none;
  }
  .glass {
    background: linear-gradient(155deg, rgba(16,28,46,0.92) 0%, rgba(9,16,28,0.96) 100%);
    border: 1.5px solid rgba(125,211,252,0.32);
    box-shadow: 0 24px 60px rgba(0,0,0,0.72), 0 0 0 1px rgba(63,185,80,0.12) inset;
  }
  .grad-text {
    background: linear-gradient(90deg, #7DD3FC 0%, #4ADE80 100%);
    -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  }
  .phone-shell {
    background: linear-gradient(180deg, #2C394B 0%, #141B25 32%, #0C1119 100%);
    border: 2px solid rgba(148,163,184,0.38);
    box-shadow: 0 36px 90px rgba(0,0,0,0.86), 0 0 60px rgba(56,189,248,0.16), inset 0 1px 0 rgba(255,255,255,0.22);
  }
  .phone-screen {
    overflow: hidden; background: #0B1017;
  }
  .phone-screen img {
    width: 102.4%; height: auto; display: block; object-fit: cover; object-position: left top;
  }
  `;
}

const THERMAL_CURVE_SVG = (labelBefore, labelAfter, caption) => `
<svg viewBox="0 0 340 148" width="100%" height="148" xmlns="http://www.w3.org/2000/svg">
  <defs>
    <linearGradient id="hotLine" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#FB7185" />
      <stop offset="100%" stop-color="#F59E0B" />
    </linearGradient>
    <linearGradient id="coolLine" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#38BDF8" />
      <stop offset="100%" stop-color="#4ADE80" />
    </linearGradient>
    <linearGradient id="coolFill" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="rgba(56,189,248,0.30)" />
      <stop offset="100%" stop-color="rgba(74,222,128,0.0)" />
    </linearGradient>
  </defs>
  <line x1="16" y1="30" x2="324" y2="30" stroke="rgba(255,255,255,0.08)" stroke-dasharray="4 4"/>
  <line x1="16" y1="74" x2="324" y2="74" stroke="rgba(255,255,255,0.08)" stroke-dasharray="4 4"/>
  <line x1="16" y1="118" x2="324" y2="118" stroke="rgba(255,255,255,0.08)" stroke-dasharray="4 4"/>
  <!-- Illustrative jagged heat/drop curve -->
  <path d="M16,110 C55,74 90,94 128,58 C164,34 205,76 244,40 C272,32 296,52 322,44"
        fill="none" stroke="url(#hotLine)" stroke-width="4" stroke-linecap="round"/>
  <circle cx="244" cy="40" r="6" fill="#FB7185" />
  <rect x="200" y="4" width="128" height="24" rx="12" fill="rgba(251,113,133,0.24)" stroke="rgba(251,113,133,0.70)" />
  <text x="264" y="20" text-anchor="middle" fill="#FECDD3" font-size="11.5" font-weight="800">${labelBefore}</text>
  <!-- Illustrative steadier cooler curve -->
  <path d="M16,114 C62,106 108,98 162,92 C218,88 268,85 322,83 L322,126 L16,126 Z" fill="url(#coolFill)" />
  <path d="M16,114 C62,106 108,98 162,92 C218,88 268,85 322,83"
        fill="none" stroke="url(#coolLine)" stroke-width="4.5" stroke-linecap="round"/>
  <circle cx="322" cy="83" r="6.5" fill="#4ADE80" />
  <rect x="194" y="96" width="132" height="24" rx="12" fill="rgba(74,222,128,0.24)" stroke="rgba(74,222,128,0.72)" />
  <text x="260" y="112" text-anchor="middle" fill="#DCFCE7" font-size="11.5" font-weight="800">${labelAfter}</text>
  <text x="18" y="142" fill="#94A3B8" font-size="10.5" font-weight="600">${caption}</text>
</svg>`;

const SVG_IC = {
  target: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="4"/><line x1="12" y1="2" x2="12" y2="5"/><line x1="12" y1="19" x2="12" y2="22"/></svg>`,
  spark: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2l2.4 7.2L22 12l-7.6 2.8L12 22l-2.4-7.2L2 12l7.6-2.8z"/></svg>`,
  bolt: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M13 2L4 14h7l-1 8 9-12h-7z"/></svg>`,
  shield: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M12 2l8 3v6c0 5.5-3.4 9.7-8 11-4.6-1.3-8-5.5-8-11V5l8-3z"/></svg>`,
  crown: `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M3 18h18v2H3v-2zm0-2l2-9 5 4 2-6 2 6 5-4 2 9H3z"/></svg>`,
  game: `<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M6 9h2v2h2v2H8v2H6v-2H4v-2h2V9zm10 1a1.5 1.5 0 110 3 1.5 1.5 0 010-3zm3 2a1.5 1.5 0 110 3 1.5 1.5 0 010-3z"/></svg>`,
  heart: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M3 12h4l3-7 4 14 3-7h4"/></svg>`,
  gear: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><circle cx="12" cy="12" r="3"/><path d="M12 2v3m0 14v3M2 12h3m14 0h3"/></svg>`,
};

function buildMultiGameCockpitMockup(tr) {
  const games = [
    { name: "PUBG Mobile", genre: "Battle Royale", mode: tr ? "Dengeli · 90 FPS Hedefi" : "Balanced · 90 FPS Target", color: "#38BDF8", glyph: SVG_IC.target },
    { name: "Genshin Impact", genre: "Open World RPG", mode: tr ? "Serin · 60 FPS Hedefi" : "Cool · 60 FPS Target", color: "#4ADE80", glyph: SVG_IC.spark },
    { name: "Call of Duty: Mobile", genre: "Tactical FPS", mode: tr ? "Maks Stabil · 90 FPS" : "Max Stable · 90 FPS", color: "#F59E0B", glyph: SVG_IC.bolt },
    { name: "Mobile Legends", genre: "5v5 MOBA", mode: tr ? "Maks Stabil · 60 FPS" : "Max Stable · 60 FPS", color: "#A78BFA", glyph: SVG_IC.shield },
    { name: "Brawl Stars", genre: "Arena Action", mode: tr ? "Maks · 120 FPS Hedefi" : "Max · 120 FPS Target", color: "#FB7185", glyph: SVG_IC.spark },
    { name: "Honor of Kings", genre: "5v5 MOBA", mode: tr ? "Dengeli · 90 FPS Hedefi" : "Balanced · 90 FPS Target", color: "#34D399", glyph: SVG_IC.crown },
  ];
  return `
    <div style="width:100%;height:100%;background:#0B1017;padding:24px 20px;font-family:'Segoe UI',system-ui,sans-serif;color:#E6EDF3;display:flex;flex-direction:column;gap:13px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <div style="display:flex;align-items:center;gap:10px;">
          ${SHARED_LOGO_SVG(36)}
          <div>
            <div style="font-size:22px;font-weight:900;line-height:1.1;">FpsPal</div>
            <div style="font-size:12px;color:#8B949E;font-weight:600;">${tr ? "60 · 90 · 120 FPS Kokpiti · 13 Oyun" : "60 · 90 · 120 FPS Cockpit · 13 Games"}</div>
          </div>
        </div>
        <div style="padding:6px 12px;border-radius:999px;background:rgba(63,185,80,0.16);border:1px solid rgba(63,185,80,0.5);font-size:13px;font-weight:800;color:#7EE787;">
          ● ${tr ? "33,4°C Serin" : "33.4°C Cool"}
        </div>
      </div>

      <div style="background:#161B22;border:1px solid #30363D;border-radius:16px;padding:12px 14px;display:flex;justify-content:space-between;align-items:center;">
        <div>
          <div style="font-size:15px;font-weight:800;">Snapdragon / Exynos / Apple</div>
          <div style="font-size:12px;color:#8B949E;">${tr ? "Otomatik İşlemci · GPU · 120 Hz · Canlı Isı" : "Auto SoC · GPU · 120 Hz · Live Thermal"}</div>
        </div>
        <div style="padding:4px 10px;border-radius:8px;background:rgba(56,189,248,0.15);color:#7DD3FC;font-size:12px;font-weight:800;">90–120 FPS</div>
      </div>

      <div style="display:flex;justify-content:space-between;align-items:center;">
        <div style="font-size:16px;font-weight:800;">${tr ? "Şimdi hangi oyunu oynayacaksın?" : "What are you playing now?"}</div>
        <div style="font-size:13px;font-weight:800;color:#4ADE80;">${tr ? "+ Oyun Ekle" : "+ Add Game"}</div>
      </div>

      <div style="display:flex;flex-direction:column;gap:10px;">
        ${games.map((g) => `
          <div style="background:#161B22;border:1px solid rgba(48,54,61,0.95);border-radius:16px;padding:11px 12px;display:flex;align-items:center;gap:12px;">
            <div style="width:42px;height:42px;border-radius:12px;background:rgba(15,23,42,0.95);border:1.5px solid ${g.color};display:flex;align-items:center;justify-content:center;color:${g.color};flex-shrink:0;">${g.glyph}</div>
            <div style="flex:1;min-width:0;">
              <div style="font-size:16px;font-weight:800;color:#F8FAFC;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${g.name}</div>
              <div style="font-size:12px;font-weight:700;color:${g.color};">${g.mode}</div>
            </div>
            <div style="padding:8px 14px;border-radius:10px;background:#3FB950;color:#041D0B;font-size:13px;font-weight:900;">▶ ${tr ? "Oyna" : "Play"}</div>
          </div>
        `).join("")}
      </div>

      <div style="background:linear-gradient(135deg,rgba(16,42,38,0.92),rgba(13,22,36,0.95));border:1px solid rgba(74,222,128,0.45);border-radius:16px;padding:14px 16px;display:flex;justify-content:space-between;align-items:center;">
        <div>
          <div style="font-size:12px;font-weight:800;color:#7DD3FC;letter-spacing:0.8px;">${tr ? "TAHMİNİ FPS & ISI PENCERESİ" : "ESTIMATED FPS & THERMAL WINDOW"}</div>
          <div style="font-size:18px;font-weight:900;color:#86EFAC;margin-top:2px;">${tr ? "~45 dk 90 FPS Hedef Penceresi" : "~45 min 90 FPS Target Window"}</div>
        </div>
        <div style="padding:8px 14px;border-radius:12px;background:rgba(74,222,128,0.20);border:1px solid rgba(74,222,128,0.65);font-size:20px;font-weight:900;color:#86EFAC;">S+</div>
      </div>

      <div style="margin-top:auto;display:grid;grid-template-columns:repeat(4,1fr);gap:6px;padding-top:10px;border-top:1px solid #21262D;text-align:center;font-size:11px;font-weight:700;color:#8B949E;">
        <div style="color:#4ADE80;display:flex;align-items:center;justify-content:center;gap:4px;">${SVG_IC.game} ${tr ? "Oyunlar" : "Games"}</div>
        <div style="display:flex;align-items:center;justify-content:center;gap:4px;">${SVG_IC.heart} ${tr ? "Sağlık" : "Health"}</div>
        <div style="color:#F5B82E;display:flex;align-items:center;justify-content:center;gap:4px;">${SVG_IC.crown} ${tr ? "Elit" : "Elite"}</div>
        <div style="display:flex;align-items:center;justify-content:center;gap:4px;">${SVG_IC.gear} ${tr ? "Ayarlar" : "Settings"}</div>
      </div>
    </div>
  `;
}

function buildFeatureGraphicHtml(locale, heroImg) {
  const tr = locale === "tr-TR";
  const kicker = tr ? "DONANIMA ÖZEL 60 · 90 · 120 FPS KOKPİTİ" : "HARDWARE-MATCHED 60 · 90 · 120 FPS COCKPIT";
  const h1 = tr
    ? `<span class="grad-text">60–120 FPS</span> Hedefi,<br/>serin akıcılık.`
    : `Target <span class="grad-text">60–120 FPS</span>,<br/>cooler play.`;
  const sub = tr
    ? "PUBG, MLBB, Genshin, CoD Mobile ve 13 oyunda işlemcine özel adım adım FPS ayar reçetesi."
    : "Chipset-matched FPS & thermal guides for PUBG, MLBB, Genshin, CoD Mobile & 13 games.";
  const pills = tr ? ["60 / 90 / 120 FPS", "Dosyaya Dokunmaz", "Reklamsız"] : ["60 / 90 / 120 FPS", "Zero File Edits", "No Ads"];
  const featureGames = [
    { name: "PUBG Mobile", mode: tr ? "Dengeli · 90 FPS" : "Balanced · 90 FPS", color: "#38BDF8", glyph: SVG_IC.target },
    { name: "Mobile Legends", mode: tr ? "Maks Stabil · 60 FPS" : "Max Stable · 60 FPS", color: "#A78BFA", glyph: SVG_IC.shield },
    { name: "Genshin Impact", mode: tr ? "Serin · 60 FPS" : "Cool · 60 FPS", color: "#4ADE80", glyph: SVG_IC.spark },
  ];

  return `<!doctype html><html><head><meta charset="utf-8" /><style>
    ${baseStyle(1024, 500)}
    .stage {
      position: relative; width: 1024px; height: 500px;
      background: linear-gradient(128deg, #050911 0%, #091426 52%, #071A19 100%);
      overflow: hidden;
    }
    .left { position: absolute; left: 52px; top: 44px; width: 510px; z-index: 4; }
    .brand { display: flex; align-items: center; gap: 14px; margin-bottom: 16px; }
    .brand-txt { font-size: 30px; font-weight: 900; letter-spacing: -0.6px; }
    .kicker { font-size: 12px; font-weight: 800; letter-spacing: 1.8px; color: #38BDF8; margin-bottom: 10px; }
    h1 { font-size: 50px; font-weight: 900; line-height: 1.07; letter-spacing: -1.4px; margin-bottom: 14px; }
    .sub { font-size: 16.5px; line-height: 1.42; color: #CBD5E1; margin-bottom: 22px; max-width: 470px; }
    .pills { display: flex; gap: 9px; flex-wrap: wrap; }
    .pill {
      padding: 8px 14px; border-radius: 999px; font-size: 13px; font-weight: 800;
      background: rgba(63,185,80,0.14); border: 1px solid rgba(74,222,128,0.45); color: #86EFAC;
    }
    .phone-wrap {
      position: absolute; right: 42px; top: 22px; width: 356px; height: 456px;
      border-radius: 30px; padding: 8px; z-index: 2;
    }
    .phone-screen { width: 100%; height: 100%; border-radius: 22px; }
  </style></head><body>
    <div class="stage">
      <div class="orb" style="width:380px;height:380px;right:-40px;top:-60px;background:rgba(56,189,248,0.22);"></div>
      <div class="orb" style="width:340px;height:340px;left:-60px;bottom:-90px;background:rgba(63,185,80,0.20);"></div>
      <div class="bg-grid"></div>
      <div class="left">
        <div class="brand">${SHARED_LOGO_SVG(46)}<span class="brand-txt">FpsPal</span></div>
        <div class="kicker">${kicker}</div>
        <h1>${h1}</h1>
        <p class="sub">${sub}</p>
        <div class="pills">${pills.map((p) => `<span class="pill">✓ ${p}</span>`).join("")}</div>
      </div>
      <div class="phone-shell phone-wrap">
        <div class="phone-screen">
          <div style="width:100%;height:100%;background:#0B1017;padding:16px 14px;display:flex;flex-direction:column;gap:10px;color:#E6EDF3;">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <div style="display:flex;align-items:center;gap:8px;">
                ${SHARED_LOGO_SVG(28)}
                <div>
                  <div style="font-size:16px;font-weight:900;line-height:1.1;">FpsPal</div>
                  <div style="font-size:10px;color:#8B949E;font-weight:600;">${tr ? "13 Oyun · 76 İşlemci" : "13 Games · 76 Chips"}</div>
                </div>
              </div>
              <div style="padding:4px 10px;border-radius:999px;background:rgba(63,185,80,0.16);border:1px solid rgba(63,185,80,0.5);font-size:11px;font-weight:800;color:#7EE787;">● ${tr ? "33,4°C" : "33.4°C"}</div>
            </div>
            <div style="background:#161B22;border:1px solid #30363D;border-radius:12px;padding:9px 11px;display:flex;justify-content:space-between;align-items:center;">
              <div>
                <div style="font-size:12px;font-weight:800;">Snapdragon · Exynos · Apple</div>
                <div style="font-size:10px;color:#8B949E;">${tr ? "Canlı Güç · Çekirdek Kümesi · 120 Hz" : "Live Power · CPU Clusters · 120 Hz"}</div>
              </div>
              <div style="padding:3px 8px;border-radius:6px;background:rgba(56,189,248,0.15);color:#7DD3FC;font-size:10.5px;font-weight:800;">90–120 FPS</div>
            </div>
            <div style="display:flex;flex-direction:column;gap:8px;">
              ${featureGames.map((g) => `
                <div style="background:#161B22;border:1px solid #30363D;border-radius:13px;padding:9px 10px;display:flex;align-items:center;gap:10px;">
                  <div style="width:34px;height:34px;border-radius:10px;background:#0F172A;border:1.5px solid ${g.color};display:flex;align-items:center;justify-content:center;color:${g.color};flex-shrink:0;">${g.glyph}</div>
                  <div style="flex:1;min-width:0;">
                    <div style="font-size:13.5px;font-weight:800;color:#F8FAFC;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${g.name}</div>
                    <div style="font-size:10.5px;font-weight:700;color:${g.color};white-space:nowrap;">${g.mode}</div>
                  </div>
                  <div style="padding:6px 10px;border-radius:8px;background:#3FB950;color:#041D0B;font-size:11px;font-weight:900;white-space:nowrap;">▶ ${tr ? "Oyna" : "Play"}</div>
                </div>
              `).join("")}
            </div>
            <div style="margin-top:auto;background:rgba(16,42,38,0.85);border:1px solid rgba(74,222,128,0.45);border-radius:11px;padding:8px 11px;display:flex;justify-content:space-between;align-items:center;">
              <div style="font-size:11.5px;font-weight:800;color:#86EFAC;">${tr ? "✓ ~45 dk Sabit FPS Penceresi" : "✓ ~45 min Steady FPS Window"}</div>
              <div style="font-size:13px;font-weight:900;color:#86EFAC;">S+</div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </body></html>`;
}

function buildGalaxyHeroHtml(locale, img1, img2) {
  const tr = locale === "tr-TR";
  const kicker = tr ? "SAMSUNG GALAXY & ANDROID OYUN KOKPİTİ" : "SAMSUNG GALAXY & ANDROID GAME COCKPIT";
  const h1 = tr
    ? `Aynı Telefon.<br/><span class="grad-text">Daha Serin Oyun.</span>`
    : `Same Phone.<br/><span class="grad-text">Cooler Matches.</span>`;
  const sub = tr
    ? "13 popüler oyunda işlemcine özel adım adım ayar, 4×2 hızlı widget ve üst bildirim kokpiti — reklamsız ve güvenli."
    : "Chipset-matched recipes for 13 games, 4×2 quick-launch widget and notification cockpit — zero ads, zero file edits.";
  const badge1 = tr ? "13 Oyun · 62 İşlemci" : "13 Games · 62 Chips";
  const badge2 = tr ? "5 Dil · Açık Kaynak MIT" : "5 Languages · Open Source";
  const badge3 = tr ? "0 Overlay · 0 Reklam" : "0 Overlays · 0 Ads";

  return `<!doctype html><html><head><meta charset="utf-8" /><style>
    ${baseStyle(1200, 675)}
    .stage {
      position: relative; width: 1200px; height: 675px;
      background: linear-gradient(125deg, #040812 0%, #09172B 55%, #071F1D 100%);
      overflow: hidden;
    }
    .left { position: absolute; left: 68px; top: 82px; width: 530px; z-index: 5; }
    .brand { display: flex; align-items: center; gap: 16px; margin-bottom: 24px; }
    .brand-name { font-size: 38px; font-weight: 900; letter-spacing: -0.8px; }
    .kicker {
      display: inline-block; padding: 7px 14px; border-radius: 999px; margin-bottom: 18px;
      background: rgba(56,189,248,0.14); border: 1px solid rgba(56,189,248,0.42);
      font-size: 13px; font-weight: 800; letter-spacing: 1.8px; color: #7DD3FC;
    }
    h1 { font-size: 62px; font-weight: 900; line-height: 1.07; letter-spacing: -1.6px; margin-bottom: 20px; }
    .sub { font-size: 21px; line-height: 1.45; color: #CBD5E1; margin-bottom: 30px; max-width: 500px; }
    .row { display: flex; gap: 10px; flex-wrap: wrap; }
    .pill {
      padding: 10px 16px; border-radius: 999px; font-size: 14px; font-weight: 800;
      background: rgba(63,185,80,0.15); border: 1px solid rgba(74,222,128,0.48); color: #DCFCE7;
    }
    .p-back {
      position: absolute; right: 240px; top: 100px; width: 290px; height: 610px;
      border-radius: 36px; padding: 10px; transform: rotate(-7deg); opacity: 0.90; z-index: 2;
    }
    .p-front {
      position: absolute; right: 54px; top: 44px; width: 320px; height: 660px;
      border-radius: 40px; padding: 11px; transform: rotate(3deg); z-index: 4;
    }
    .phone-screen { width: 100%; height: 100%; border-radius: 28px; }
    .float-badge {
      position: absolute; right: 328px; bottom: 52px; padding: 12px 18px; border-radius: 16px; z-index: 6;
      font-size: 15px; font-weight: 800; color: #86EFAC;
    }
  </style></head><body>
    <div class="stage">
      <div class="orb" style="width:520px;height:520px;right:-60px;top:-100px;background:rgba(56,189,248,0.25);"></div>
      <div class="orb" style="width:440px;height:440px;left:-80px;bottom:-120px;background:rgba(63,185,80,0.20);"></div>
      <div class="bg-grid"></div>
      <div class="left">
        <div class="brand">${SHARED_LOGO_SVG(56)}<span class="brand-name">FpsPal</span></div>
        <div class="kicker">${kicker}</div>
        <h1>${h1}</h1>
        <p class="sub">${sub}</p>
        <div class="row">
          <span class="pill">✓ ${badge1}</span>
          <span class="pill">✓ ${badge2}</span>
          <span class="pill">✓ ${badge3}</span>
        </div>
      </div>
      <div class="phone-shell p-back"><div class="phone-screen"><img src="${img2}"/></div></div>
      <div class="phone-shell p-front"><div class="phone-screen">${buildMultiGameCockpitMockup(tr)}</div></div>
      <div class="glass float-badge">🌡️ ${tr ? "35,0°C" : "35.0°C"} · ${tr ? "Maça Hazır!" : "Match Ready!"}</div>
    </div>
  </body></html>`;
}

function slideShell({ kicker, title, sub, bodyHtml, theme = "cyan" }) {
  const glowA = theme === "emerald" ? "rgba(63,185,80,0.26)" : theme === "amber" ? "rgba(245,158,11,0.20)" : "rgba(56,189,248,0.26)";
  const glowB = theme === "emerald" ? "rgba(56,189,248,0.20)" : "rgba(63,185,80,0.22)";
  return `<!doctype html><html><head><meta charset="utf-8" /><style>
    ${baseStyle(1080, 1920)}
    .stage {
      position: relative; width: 1080px; height: 1920px;
      background: linear-gradient(180deg, #050B16 0%, #071222 46%, #050911 100%);
      overflow: hidden; display: flex; flex-direction: column; align-items: center;
      padding: 72px 58px 0 58px;
    }
    .header { width: 100%; text-align: center; z-index: 10; margin-bottom: 34px; }
    .kicker {
      display: inline-flex; align-items: center; gap: 10px;
      padding: 11px 26px; border-radius: 999px; margin-bottom: 24px;
      background: rgba(56,189,248,0.13); border: 1.5px solid rgba(56,189,248,0.45);
      color: #7DD3FC; font-size: 22px; font-weight: 800; letter-spacing: 2.2px;
    }
    h1 {
      font-size: 66px; font-weight: 900; line-height: 1.09; letter-spacing: -1.6px;
      margin-bottom: 18px; color: #FFFFFF;
    }
    .sub { font-size: 28px; font-weight: 500; line-height: 1.36; color: #CBD5E1; max-width: 900px; margin: 0 auto; }
    .scene { position: relative; width: 100%; flex: 1; display: flex; justify-content: center; align-items: flex-start; }
  </style></head><body>
    <div class="stage">
      <div class="orb" style="width:760px;height:760px;top:-220px;left:160px;background:${glowA};"></div>
      <div class="orb" style="width:620px;height:620px;bottom:140px;right:-180px;background:${glowB};"></div>
      <div class="bg-grid"></div>
      <div class="header">
        <div class="kicker">${kicker}</div>
        <h1>${title}</h1>
        <p class="sub">${sub}</p>
      </div>
      <div class="scene">${bodyHtml}</div>
    </div>
  </body></html>`;
}

function buildAllSlides(locale, raw) {
  const tr = locale === "tr-TR";

  // SLIDE 1 — MULTI-GAME FPS HERO COCKPIT
  const s1 = slideShell({
    theme: "cyan",
    kicker: tr ? "● 60 · 90 · 120 FPS HEDEFİ · SIFIR REKLAM" : "● TARGET 60 · 90 · 120 FPS · ZERO ADS",
    title: tr ? `Cihazına Özel<br/><span class="grad-text">Yüksek FPS Kokpiti</span>` : `Chip-Matched<br/><span class="grad-text">High-FPS Cockpit</span>`,
    sub: tr ? "PUBG, MLBB, Genshin, CoDM ve 13 oyunda işlemcine uygun en akıcı FPS ayarlarını tek dokunuşla aç." : "Match PUBG, MLBB, Genshin, CoDM & 13 games to your real chip for cooler, steadier FPS.",
    bodyHtml: `
      <div style="position:absolute;top:0;display:flex;gap:24px;align-items:center;z-index:8;margin-top:2px;">
        <div style="text-align:center;padding:12px 24px;border-radius:18px;background:rgba(15,23,42,0.85);border:1px solid rgba(56,189,248,0.45);">
          <div style="font-size:36px;font-weight:900;color:#7DD3FC;">60–120 FPS</div>
          <div style="font-size:17px;color:#94A3B8;font-weight:700;">${tr ? "13 Popüler Oyun Reçetesi" : "13 Popular Game Recipes"}</div>
        </div>
        <div style="text-align:center;padding:12px 24px;border-radius:18px;background:rgba(15,23,42,0.85);border:1px solid rgba(74,222,128,0.45);">
          <div style="font-size:36px;font-weight:900;color:#86EFAC;">${tr ? "76 İşlemci" : "76 Chips"}</div>
          <div style="font-size:17px;color:#94A3B8;font-weight:700;">${tr ? "Android + Apple Silicon" : "Android + Apple Silicon"}</div>
        </div>
      </div>
      <div class="phone-shell" style="width:760px;height:1290px;border-radius:56px 56px 0 0;padding:16px 16px 0 16px;margin-top:138px;">
        <div class="phone-screen" style="width:100%;height:100%;border-radius:42px 42px 0 0;">${buildMultiGameCockpitMockup(tr)}</div>
      </div>
    `,
  });

  // SLIDE 2 — INTERACTIVE CHECKED SETTINGS + HIGH FPS READY (ZERO-OVERLAP TOP BAR)
  const s2 = slideShell({
    theme: "emerald",
    kicker: tr ? "DOKUN · İŞARETLE · YÜKSEK FPS" : "TAP · CHECK OFF · HIGH FPS",
    title: tr ? `Ayarları İşaretle,<br/><span class="grad-text">Yüksek FPS'ye Hazırlan</span>` : `Check Off Settings,<br/><span class="grad-text">Lock In High FPS</span>`,
    sub: tr ? "Önerilen oyun ayarlarına dokunup işaretledikçe canlı FPS hazırlık durumunu anında gör." : "Tick each recommended in-game setting to track your live high-FPS readiness.",
    bodyHtml: `
      <div style="position:absolute;top:0;left:0;right:0;display:flex;gap:16px;justify-content:center;z-index:11;">
        <div class="glass" style="flex:1.25;padding:16px 20px;border-radius:20px;border-color:rgba(74,222,128,0.75);">
          <div style="font-size:22px;font-weight:900;color:#86EFAC;">✓ ${tr ? "Yenileme Hızı → Yüksek (60 FPS)" : "Refresh Rate → High (60 FPS)"}</div>
          <div style="font-size:16px;color:#CBD5E1;margin-top:3px;">${tr ? "Tıklanabilir liste · Hedef FPS hazırlığı" : "Tappable checklist · Target FPS setup"}</div>
        </div>
        <div class="glass" style="flex:0.85;padding:16px 20px;border-radius:20px;border-color:rgba(56,189,248,0.72);">
          <div style="font-size:22px;font-weight:900;color:#7DD3FC;">${tr ? "3 Akıllı Mod" : "3 Smart Modes"}</div>
          <div style="font-size:16px;color:#CBD5E1;margin-top:3px;">${tr ? "Serin · Dengeli · Maks FPS" : "Cool · Balanced · Max FPS"}</div>
        </div>
      </div>
      <div class="phone-shell" style="width:760px;height:1320px;border-radius:56px 56px 0 0;padding:16px 16px 0 16px;margin-top:138px;">
        <div class="phone-screen" style="width:100%;height:100%;border-radius:42px 42px 0 0;"><img src="${raw.s02}"/></div>
      </div>
    `,
  });

  // SLIDE 3 — WHY EVERY SETTING? ZERO-OVERLAP HEADER CALLOUTS
  const s3 = slideShell({
    theme: "cyan",
    kicker: tr ? "ŞEFFAF AYAR MANTIĞI" : "TRANSPARENT SETTINGS",
    title: tr ? `Her Ayarın<br/><span class="grad-text">Açık Bir Nedeni Var</span>` : `Every Setting<br/><span class="grad-text">Clearly Explained</span>`,
    sub: tr ? "Körlemesine kopyala-yapıştır yok: her seçeneğin ısıya ve FPS'ye etkisini gör." : "No blind copying: see how each option affects GPU heat and stability.",
    bodyHtml: `
      <div style="position:absolute;top:0;left:0;right:0;display:flex;gap:16px;justify-content:center;z-index:12;">
        <div class="glass" style="flex:1;padding:16px 20px;border-radius:20px;border-color:rgba(74,222,128,0.65);">
          <div style="font-size:15px;font-weight:800;color:#86EFAC;letter-spacing:1px;">${tr ? "NEDEN KAPALI?" : "WHY DISABLE?"}</div>
          <div style="font-size:24px;font-weight:900;margin:4px 0;">${tr ? "Gölgeler → Kapalı" : "Shadows → Disable"}</div>
          <div style="font-size:16px;color:#CBD5E1;line-height:1.3;">${tr ? "Ani GPU sıçramasını ve kasa ısısını azaltır." : "Prevents sudden GPU spikes in team fights."}</div>
        </div>
        <div class="glass" style="flex:1;padding:16px 20px;border-radius:20px;border-color:rgba(56,189,248,0.65);">
          <div style="font-size:15px;font-weight:800;color:#7DD3FC;letter-spacing:1px;">${tr ? "SICAKLIK ETKİSİ" : "THERMAL IMPACT"}</div>
          <div style="font-size:24px;font-weight:900;margin:4px 0;">${tr ? "HD Modu → Kapalı" : "HD Mode → Off"}</div>
          <div style="font-size:16px;color:#CBD5E1;line-height:1.3;">${tr ? "Uzun maçlarda kare hızını daha düz tutar." : "Keeps frame pacing flatter in long matches."}</div>
        </div>
      </div>
      <div class="phone-shell" style="width:760px;height:1290px;border-radius:56px 56px 0 0;padding:16px 16px 0 16px;margin-top:164px;">
        <div class="phone-screen" style="width:100%;height:100%;border-radius:42px 42px 0 0;"><img src="${raw.s03}"/></div>
      </div>
    `,
  });

  // SLIDE 4 — PRE-MATCH CHECK + COMMUNITY (ZERO-OVERLAP TOP STRIP)
  const s4 = slideShell({
    theme: "amber",
    kicker: tr ? "MAÇ ÖNCESİ KONTROL & TOPLULUK" : "PRE-MATCH & COMMUNITY",
    title: tr ? `Isınmadan Önce<br/><span class="grad-text">Durumu Gör, Oyla</span>` : `Check Heat First,<br/><span class="grad-text">Rate With Peers</span>`,
    sub: tr ? "Canlı pil sıcaklığı, şarj uyarısı, DND ve aynı işlemcili oyuncu oyları." : "Live battery heat, charging alert, DND & anonymous same-chip votes.",
    bodyHtml: `
      <div style="position:absolute;top:0;left:0;right:0;display:flex;gap:14px;justify-content:center;z-index:12;">
        <div class="glass" style="padding:14px 22px;border-radius:20px;border-color:rgba(74,222,128,0.75);text-align:center;">
          <div style="font-size:30px;font-weight:900;color:#86EFAC;">${tr ? "35,0°C" : "35.0°C"}</div>
          <div style="font-size:15px;font-weight:700;color:#CBD5E1;">${tr ? "Serin · Hazır" : "Cool · Ready"}</div>
        </div>
        <div class="glass" style="flex:1;padding:14px 20px;border-radius:20px;border-color:rgba(245,158,11,0.70);display:flex;flex-direction:column;justify-content:center;">
          <div style="font-size:21px;font-weight:900;color:#FCD34D;">⚡ ${tr ? "Şarjda Oynama Uyarısı" : "Charging Heat Alert"}</div>
          <div style="font-size:15px;color:#CBD5E1;margin-top:3px;">${tr ? "Tek dokunuş DND + Bende Stabil / Isındı" : "1-tap DND + Runs Smooth / Ran Hot"}</div>
        </div>
      </div>
      <div class="phone-shell" style="width:760px;height:1310px;border-radius:56px 56px 0 0;padding:16px 16px 0 16px;margin-top:138px;">
        <div class="phone-screen" style="width:100%;height:100%;border-radius:42px 42px 0 0;"><img src="${raw.s04}"/></div>
      </div>
    `,
  });

  // SLIDE 5 — LIVE DEVICE HEALTH & REAL RAM/STORAGE (ZERO-OVERLAP TOP TELEMETRY BAR)
  const s5 = slideShell({
    theme: "emerald",
    kicker: tr ? "GERÇEK DONANIM TARAMASI" : "REAL HARDWARE SCAN",
    title: tr ? `Sahte Skor Yok,<br/><span class="grad-text">Gerçek Veriler Var</span>` : `No Fake Scores,<br/><span class="grad-text">Real Hardware Data</span>`,
    sub: tr ? "240° OLED kadran, canlı güç (W), çekirdek kümesi ve boş RAM tek ekranda." : "240° OLED dial, live power (W), CPU clusters & free RAM at a glance.",
    bodyHtml: `
      <div style="position:absolute;top:0;left:0;right:0;display:flex;gap:14px;justify-content:center;z-index:12;">
        <div class="glass" style="flex:1;padding:14px 16px;border-radius:20px;text-align:center;">
          <div style="font-size:15px;font-weight:800;color:#7DD3FC;">${tr ? "CANLI GÜÇ" : "LIVE POWER"}</div>
          <div style="font-size:26px;font-weight:900;margin-top:2px;">W / mA</div>
        </div>
        <div class="glass" style="flex:1;padding:14px 16px;border-radius:20px;text-align:center;border-color:rgba(74,222,128,0.68);">
          <div style="font-size:15px;font-weight:800;color:#86EFAC;">${tr ? "ÇEKİRDEK" : "CPU CORES"}</div>
          <div style="font-size:26px;font-weight:900;margin-top:2px;">2+2+4 GHz</div>
        </div>
        <div class="glass" style="flex:1;padding:14px 16px;border-radius:20px;text-align:center;border-color:rgba(245,158,11,0.65);">
          <div style="font-size:15px;font-weight:800;color:#FCD34D;">${tr ? "SIFIR ŞOV" : "ZERO BLOAT"}</div>
          <div style="font-size:26px;font-weight:900;margin-top:2px;">${tr ? "Gerçek Veri" : "Real Data"}</div>
        </div>
      </div>
      <div class="phone-shell" style="width:760px;height:1320px;border-radius:56px 56px 0 0;padding:16px 16px 0 16px;margin-top:128px;">
        <div class="phone-screen" style="width:100%;height:100%;border-radius:42px 42px 0 0;"><img src="${raw.s06}"/></div>
      </div>
    `,
  });

  // SLIDE 6 — SIGNATURE 10x DAILY WIDGET & NOTIFICATION COCKPIT (GEARUP DOES NOT HAVE THIS!)
  const s6 = slideShell({
    theme: "cyan",
    kicker: tr ? "SIFIR EKRAN ÜSTÜ OVERLAY" : "ZERO SCREEN OVERLAYS",
    title: tr ? `Ana Ekran Widget'ı &<br/><span class="grad-text">Canlı Bildirim Kokpiti</span>` : `4×2 Home Widget &<br/><span class="grad-text">Notification Cockpit</span>`,
    sub: tr ? "Oyundan çıkmadan üst bildirimden mod değiştir; oyun dosyasına dokunmaz." : "Switch modes mid-match from the shade — zero game file edits.",
    bodyHtml: `
      <div style="width:940px;display:flex;flex-direction:column;gap:54px;margin-top:118px;z-index:10;">
        <!-- Notification Shade Mockup -->
        <div class="glass" style="border-radius:36px;padding:34px 36px;border:2px solid rgba(56,189,248,0.58);box-shadow:0 32px 80px rgba(0,0,0,0.82),0 0 60px rgba(56,189,248,0.18);">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:22px;">
            <div style="display:flex;align-items:center;gap:14px;">
              ${SHARED_LOGO_SVG(42)}
              <div>
                <div style="font-size:26px;font-weight:900;">${tr ? "FpsPal · Aktif Maç Kokpiti" : "FpsPal · Active Match Cockpit"}</div>
                <div style="font-size:20px;color:#94A3B8;font-weight:600;">${tr ? "Sessiz bildirim · Ekran üstü pencere yok" : "Silent notification · No floating overlay"}</div>
              </div>
            </div>
            <div style="padding:10px 20px;border-radius:999px;background:rgba(74,222,128,0.20);border:1px solid rgba(74,222,128,0.60);font-size:24px;font-weight:900;color:#86EFAC;">${tr ? "34,8°C" : "34.8°C"}</div>
          </div>
          <div style="font-size:32px;font-weight:900;margin-bottom:22px;color:#F8FAFC;">${tr ? "Aktif Oyun: Dengeli Akıcı (60 FPS)" : "Active Game: Balanced Smooth (60 FPS)"}</div>
          <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:14px;">
            <div style="text-align:center;padding:18px 10px;border-radius:18px;background:rgba(15,23,42,0.9);border:1px solid rgba(56,189,248,0.4);font-size:22px;font-weight:800;color:#7DD3FC;">❄ ${tr ? "Serin" : "Cool"}</div>
            <div style="text-align:center;padding:18px 10px;border-radius:18px;background:linear-gradient(135deg,#22C55E,#10B981);font-size:22px;font-weight:900;color:#051B11;">⚖ ${tr ? "Dengeli" : "Balanced"}</div>
            <div style="text-align:center;padding:18px 10px;border-radius:18px;background:rgba(15,23,42,0.9);border:1px solid rgba(245,158,11,0.45);font-size:22px;font-weight:800;color:#FCD34D;">⚡ ${tr ? "Maks FPS" : "Max FPS"}</div>
            <div style="text-align:center;padding:18px 10px;border-radius:18px;background:rgba(244,63,94,0.16);border:1px solid rgba(251,113,133,0.45);font-size:22px;font-weight:800;color:#FECDD3;">■ ${tr ? "Bitir" : "End"}</div>
          </div>
        </div>

        <!-- 4x2 Home Screen Widget Mockup -->
        <div class="glass" style="border-radius:42px;padding:38px 40px;border:2px solid rgba(74,222,128,0.52);transform:rotate(-0.8deg);">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:28px;">
            <div style="display:flex;align-items:center;gap:14px;">
              ${SHARED_LOGO_SVG(48)}
              <div>
                <div style="font-size:30px;font-weight:900;">${tr ? "FpsPal 4×2 Hızlı Başlatıcı" : "FpsPal 4×2 Quick Launch"}</div>
                <div style="font-size:21px;color:#86EFAC;font-weight:700;">${tr ? "● Telefon Serin · Maça Hazır" : "● Phone Cool · Ready to Play"}</div>
              </div>
            </div>
            <div style="font-size:44px;font-weight:900;color:#7DD3FC;">${tr ? "35,0°C" : "35.0°C"}</div>
          </div>
          <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:18px;">
            ${[
              { n: "PUBG", m: tr ? "Dengeli" : "Balanced", c: "#38BDF8" },
              { n: "CoDM", m: tr ? "Maks FPS" : "Max FPS", c: "#F59E0B" },
              { n: "MLBB", m: tr ? "Serin" : "Cool", c: "#4ADE80" },
              { n: "+ Ekle", m: tr ? "Oyun" : "Game", c: "#94A3B8" },
            ]
              .map(
                (g, idx) => `<div style="background:rgba(12,20,34,0.92);border:1.5px solid rgba(255,255,255,0.12);border-radius:24px;padding:22px 12px;text-align:center;">
                  <div style="width:74px;height:74px;border-radius:22px;margin:0 auto 14px auto;background:${idx === 3 ? "rgba(148,163,184,0.15)" : "rgba(56,189,248,0.16)"};border:1.5px solid ${g.c};display:flex;align-items:center;justify-content:center;font-size:26px;font-weight:900;color:${g.c};">${idx === 3 ? "+" : "▶"}</div>
                  <div style="font-size:24px;font-weight:900;color:#F8FAFC;">${idx === 3 ? (tr ? "+ Ekle" : "+ Add") : g.n}</div>
                  <div style="font-size:18px;font-weight:700;color:${g.c};margin-top:4px;">${g.m}</div>
                </div>`
              )
              .join("")}
          </div>
        </div>

        <!-- Match Report Strip -->
        <div class="glass" style="border-radius:30px;padding:28px 34px;border:1.5px solid rgba(245,158,11,0.52);display:flex;justify-content:space-between;align-items:center;">
          <div>
            <div style="font-size:22px;font-weight:800;color:#FCD34D;">${tr ? "MAÇ SONU TERMAL KARNE" : "POST-MATCH THERMAL REPORT"}</div>
            <div style="font-size:29px;font-weight:900;margin-top:4px;">${tr ? "Son 200 maç cihazında saklanır" : "Last 200 matches saved on-device"}</div>
          </div>
          <div style="padding:14px 24px;border-radius:18px;background:rgba(245,158,11,0.18);border:1.5px solid rgba(245,158,11,0.62);font-size:23px;font-weight:900;color:#FEF3C7;">${tr ? "📤 Kartı Paylaş" : "📤 Share Card"}</div>
        </div>
      </div>
    `,
  });

  // SLIDE 7 — 3-TIER ELITE CLUB ("ŞU AN BURADASINIZ") + ESPORTS S+ FPS SHARE CARD
  const s7 = slideShell({
    theme: "amber",
    kicker: tr ? "3 KADEMELİ ELİT KULÜP · E-SPOR S+ KART" : "3-TIER ELITE CLUB · ESPORTS S+ CARD",
    title: tr ? `Paketini Seç,<br/><span class="grad-text">S+ FPS Kartını Paylaş</span>` : `Pick Your Tier,<br/><span class="grad-text">Share Your S+ Card</span>`,
    sub: tr ? "Standart, Elit Pro ve Canavar Pro farkını tek tabloda gör; altın & holografik maç kartını paylaş." : "Compare Standard, Elite Pro & Beast Pro at a glance and share your gold or holographic FPS card.",
    bodyHtml: `
      <div class="phone-shell" style="width:760px;height:1360px;border-radius:56px 56px 0 0;padding:16px 16px 0 16px;margin-top:110px;">
        <div class="phone-screen" style="width:100%;height:100%;border-radius:42px 42px 0 0;"><img src="${raw.s07Elite || raw.s07}"/></div>
      </div>
      <div class="glass" style="position:absolute;left:-6px;top:16px;padding:18px 24px;border-radius:22px;border-color:rgba(74,222,128,0.75);z-index:12;">
        <div style="font-size:24px;font-weight:900;color:#86EFAC;">✓ ${tr ? "ŞU AN BURADASINIZ" : "YOU ARE HERE"}</div>
        <div style="font-size:18px;color:#CBD5E1;margin-top:3px;">${tr ? "Aktif paketin net sütun vurgusu" : "Clear active-tier column highlight"}</div>
      </div>
      <div class="glass" style="position:absolute;right:-6px;top:16px;padding:18px 24px;border-radius:22px;border-color:rgba(245,158,11,0.75);z-index:12;">
        <div style="font-size:24px;font-weight:900;color:#FCD34D;">${tr ? "S+ · 60–120 FPS Kartı" : "S+ · 60–120 FPS Card"}</div>
        <div style="font-size:18px;color:#CBD5E1;margin-top:3px;">${tr ? "WhatsApp & Discord'da tek dokunuş" : "1-tap share to WhatsApp & Discord"}</div>
      </div>
    `,
  });

  // SLIDE 8 — 5 LANGUAGES + 13 SUPPORTED GAMES (ZERO COPYRIGHTED GAME ART!)
  const games = [
    "PUBG Mobile", "BGMI", "CoD: Mobile", "Garena CoDM",
    "Mobile Legends", "Genshin Impact", "Brawl Stars", "Wild Rift",
    "Free Fire", "eFootball", "Roblox", "FC Mobile",
    "Honor of Kings", "Wuthering Waves", "Standoff 2",
  ];
  const s8 = slideShell({
    theme: "cyan",
    kicker: tr ? "KÜRESEL OYUNCU TOPLULUĞU" : "GLOBAL GAMER READY",
    title: tr ? `5 Dil · <span class="grad-text">13 Popüler Oyun</span><br/>Açık Kaynak Güvencesi` : `5 Languages · <span class="grad-text">13 Games</span><br/>Open-Source Trust`,
    sub: tr ? "Hem uygulama arayüzü hem tüm ayar reçeteleri 5 dilde eksiksiz hazır." : "Both the app UI and all game recipes ship natively in 5 languages.",
    bodyHtml: `
      <div style="width:940px;display:flex;flex-direction:column;gap:48px;margin-top:110px;z-index:10;">
        <div class="glass" style="border-radius:34px;padding:34px 36px;text-align:center;border-color:rgba(56,189,248,0.52);">
          <div style="font-size:22px;font-weight:800;color:#7DD3FC;letter-spacing:1.8px;margin-bottom:22px;">${tr ? "ANINDA DEĞİŞEN 5 ARAYÜZ & REÇETE DİLİ" : "INSTANT 5-LANGUAGE UI & RECIPES"}</div>
          <div style="display:flex;justify-content:center;gap:14px;flex-wrap:wrap;">
            ${["TR · Türkçe", "EN · English", "ID · Indonesia", "PT-BR · Brasil", "ES · Español"]
              .map((l) => `<span style="padding:16px 26px;border-radius:999px;background:rgba(56,189,248,0.16);border:1.5px solid rgba(125,211,252,0.55);font-size:25px;font-weight:900;color:#E0F2FE;">${l}</span>`)
              .join("")}
          </div>
        </div>

        <div class="glass" style="border-radius:34px;padding:34px 36px;text-align:center;border-color:rgba(74,222,128,0.48);">
          <div style="font-size:22px;font-weight:800;color:#86EFAC;letter-spacing:1.8px;margin-bottom:22px;">${tr ? "DESTEKLENEN OYUNLAR (+ ÖZEL OYUN EKLE)" : "SUPPORTED GAMES (+ ADD YOUR OWN)"}</div>
          <div style="display:flex;justify-content:center;gap:14px;flex-wrap:wrap;">
            ${games
              .map((g) => `<span style="padding:14px 22px;border-radius:18px;background:rgba(15,23,42,0.92);border:1.5px solid rgba(74,222,128,0.36);font-size:24px;font-weight:800;color:#F1F5F9;">${g}</span>`)
              .join("")}
          </div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:24px;">
          <div class="glass" style="border-radius:30px;padding:30px 26px;text-align:center;border-color:rgba(245,158,11,0.55);">
            <div style="font-size:48px;font-weight:900;color:#FCD34D;">${tr ? "~1,5 MB" : "~1.5 MB"}</div>
            <div style="font-size:22px;color:#CBD5E1;font-weight:700;margin-top:8px;">${tr ? "Ultra Hafif Boyut" : "Ultra-Light Download"}</div>
          </div>
          <div class="glass" style="border-radius:30px;padding:30px 26px;text-align:center;border-color:rgba(74,222,128,0.58);">
            <div style="font-size:48px;font-weight:900;color:#86EFAC;">MIT</div>
            <div style="font-size:22px;color:#CBD5E1;font-weight:700;margin-top:8px;">${tr ? "Şeffaf Açık Kaynak" : "Transparent Open Source"}</div>
          </div>
        </div>

        <div style="text-align:center;font-size:20px;color:#64748B;line-height:1.4;padding:0 24px;">
          ${tr ? "FpsPal bağımsız bir araçtır. Oyun yayıncılarının hiçbiriyle bağlantılı değildir." : "FpsPal is an independent tool. Not affiliated with any game publisher."}
        </div>
      </div>
    `,
  });

  return [
    ["01_games.png", s1],
    ["02_recipe_modes.png", s2],
    ["03_why_setting.png", s3],
    ["04_pre_game_check.png", s4],
    ["05_device_health.png", s5],
    ["06_widget_cockpit.png", s6],
    ["07_privacy_trust.png", s7],
    ["08_languages_global.png", s8],
  ];
}

function verifyAsset(filePath, expectedW, expectedH, expectKind, maxBytes) {
  const size = fs.statSync(filePath).size;
  const out = execFileSync(
    "ffprobe",
    ["-v", "error", "-select_streams", "v:0", "-show_entries", "stream=width,height,pix_fmt", "-of", "csv=p=0", filePath],
    { encoding: "utf8" }
  ).trim();
  const [wStr, hStr, pixFmt] = out.split(",");
  const w = Number(wStr);
  const h = Number(hStr);
  let ok = w === expectedW && h === expectedH && size <= maxBytes;
  if (expectKind === "rgba") ok = ok && pixFmt.includes("a");
  if (expectKind === "rgb24") ok = ok && pixFmt === "rgb24";
  const rel = path.relative(ROOT, filePath);
  console.log(`${ok ? "OK  " : "FAIL"} | ${w}x${h} | ${pixFmt.padEnd(8)} | ${(size / 1024).toFixed(1).padStart(7)} KB | ${rel}`);
  if (!ok) {
    throw new Error(`Asset validation failed for ${rel}: ${w}x${h} ${pixFmt} ${size} B`);
  }
}

function buildIosAlternateIconHtml(variant) {
  const palettes = {
    AppIconGold: {
      bg1: "#2A1F06", bg2: "#161004", bg3: "#090702",
      bloomA: "rgba(251,191,36,0.34)", bloomB: "rgba(245,158,11,0.24)",
      shield1: "#3D2B08", shield2: "#1B1203",
      ring1: "#FDE68A", ring2: "#F59E0B", ring3: "#D97706",
    },
    AppIconCyber: {
      bg1: "#072A3A", bg2: "#051926", bg3: "#030B12",
      bloomA: "rgba(56,189,248,0.36)", bloomB: "rgba(45,212,191,0.26)",
      shield1: "#0B3542", shield2: "#061B24",
      ring1: "#7DD3FC", ring2: "#2DD4BF", ring3: "#0EA5E9",
    },
    AppIconBeast: {
      bg1: "#361209", bg2: "#1E0905", bg3: "#0C0302",
      bloomA: "rgba(251,146,60,0.36)", bloomB: "rgba(239,68,68,0.28)",
      shield1: "#45150A", shield2: "#1F0804",
      ring1: "#FDBA74", ring2: "#F97316", ring3: "#DC2626",
    },
  };
  const p = palettes[variant];
  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>* { margin: 0; padding: 0; box-sizing: border-box; } html, body { width: 1024px; height: 1024px; overflow: hidden; background: ${p.bg3}; }</style>
</head>
<body>
  <svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 108 108">
    <defs>
      <radialGradient id="bgAura" cx="50%" cy="44%" r="58%">
        <stop offset="0%" stop-color="${p.bg1}" />
        <stop offset="52%" stop-color="${p.bg2}" />
        <stop offset="100%" stop-color="${p.bg3}" />
      </radialGradient>
      <radialGradient id="bloomA" cx="76%" cy="22%" r="48%">
        <stop offset="0%" stop-color="${p.bloomA}" />
        <stop offset="100%" stop-color="rgba(0,0,0,0)" />
      </radialGradient>
      <radialGradient id="bloomB" cx="28%" cy="78%" r="50%">
        <stop offset="0%" stop-color="${p.bloomB}" />
        <stop offset="100%" stop-color="rgba(0,0,0,0)" />
      </radialGradient>
      <linearGradient id="shieldFill" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="${p.shield1}" />
        <stop offset="100%" stop-color="${p.shield2}" />
      </linearGradient>
      <linearGradient id="ringAccent" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="${p.ring1}" />
        <stop offset="55%" stop-color="${p.ring2}" />
        <stop offset="100%" stop-color="${p.ring3}" />
      </linearGradient>
    </defs>
    <rect width="108" height="108" fill="url(#bgAura)" />
    <rect width="108" height="108" fill="url(#bloomA)" />
    <rect width="108" height="108" fill="url(#bloomB)" />
    <circle cx="54" cy="54" r="41" fill="rgba(13,22,34,0.72)" stroke="${p.bloomA}" stroke-width="0.9" />
    <circle cx="54" cy="54" r="35" fill="none" stroke="${p.bloomB}" stroke-width="0.6" stroke-dasharray="3 2.5" />
    <path d="M54,23 L78,32.5 V53 C78,68 67.5,79.5 54,84.5 C40.5,79.5 30,68 30,53 V32.5 Z"
          fill="url(#shieldFill)" stroke="url(#ringAccent)" stroke-width="3.8" stroke-linejoin="round" />
    <path d="M54,29 L72,36 V52.5 C72,64.2 64.2,73.8 54,78 C43.8,73.8 36,64.2 36,52.5 V36 Z"
          fill="none" stroke="rgba(255,255,255,0.12)" stroke-width="0.9" />
    <path d="M47,42 L67,53 L47,64 Z" fill="url(#ringAccent)" />
  </svg>
</body>
</html>`;
}

async function main() {
  console.log(`Using browser: ${BROWSER} (v2.0 Sub-Zero Obsidian Pro — Play Store + Galaxy Store)`);
  const iconHtml = buildIconHtml();

  for (const locale of ["en-US", "tr-TR"]) {
    const rawDir = path.join(ROOT, "store_assets", "raw_screenshots", locale === "tr-TR" ? "tr" : "en");
    const eliteRawPath = path.join(rawDir, "07_elite_club.png");
    const raw = {
      s01: imgDataUri(path.join(rawDir, "01_games.png")),
      s02: imgDataUri(path.join(rawDir, "02_recipe_modes.png")),
      s03: imgDataUri(path.join(rawDir, "03_why_setting.png")),
      s04: imgDataUri(path.join(rawDir, "04_pre_game_check.png")),
      s06: imgDataUri(path.join(rawDir, "06_device_health.png")),
      s07: imgDataUri(path.join(rawDir, "07_settings.png")),
      s07Elite: fs.existsSync(eliteRawPath) ? imgDataUri(eliteRawPath) : null,
    };

    const playRoot = path.join(ROOT, "fastlane", "metadata", "android", locale, "images");
    const playShots = path.join(playRoot, "phoneScreenshots");
    const galaxyRoot = path.join(ROOT, "store_assets", "galaxy_store", locale);
    const galaxyShots = path.join(galaxyRoot, "screenshots");
    ensureDir(playShots);
    ensureDir(galaxyShots);

    // Clear old 05_community_votes / 06_device_health / 07_settings mismatches if any? Keep exact 01..08 overwrite
    const iconPlay = path.join(playRoot, "icon.png");
    const iconGalaxy = path.join(galaxyRoot, "icon_512.png");
    await renderHtml(iconHtml, 512, 512, iconPlay, { mode: "rgba" });
    fs.copyFileSync(iconPlay, iconGalaxy);
    verifyAsset(iconPlay, 512, 512, "rgba", 1024 * 1024);
    verifyAsset(iconGalaxy, 512, 512, "rgba", 1024 * 1024);

    // Play Store Feature Graphic (1024x500 rgb24)
    const fgOut = path.join(playRoot, "featureGraphic.png");
    await renderHtml(buildFeatureGraphicHtml(locale, raw.s01), 1024, 500, fgOut, { mode: "rgb24" });
    verifyAsset(fgOut, 1024, 500, "rgb24", 15 * 1024 * 1024);

    // Galaxy Store Hero Banner (1200x675 JPG <= 1 MB)
    const heroOut = path.join(galaxyRoot, "hero_1200x675.jpg");
    await renderHtml(buildGalaxyHeroHtml(locale, raw.s01, raw.s02), 1200, 675, heroOut, { mode: "jpg" });
    verifyAsset(heroOut, 1200, 675, "jpg", 1024 * 1024);

    // 8 Unified Play + Galaxy Screenshots (1080x1920 rgb24)
    const slides = buildAllSlides(locale, raw);
    for (const [name, html] of slides) {
      const pOut = path.join(playShots, name);
      const gOut = path.join(galaxyShots, name);
      await renderHtml(html, 1080, 1920, pOut, { mode: "rgb24" });
      fs.copyFileSync(pOut, gOut);
      verifyAsset(pOut, 1080, 1920, "rgb24", 8 * 1024 * 1024);
    }
  }

  // iOS Alternate App Icons (1024x1024 rgb24, zero alpha for App Store Connect compliance)
  for (const variant of ["AppIconGold", "AppIconCyber", "AppIconBeast"]) {
    const setDir = path.join(ROOT, "ios", "FpsPalApp", "Assets.xcassets", `${variant}.appiconset`);
    ensureDir(setDir);
    const pngName = `${variant}-1024.png`;
    const pngPath = path.join(setDir, pngName);
    await renderHtml(buildIosAlternateIconHtml(variant), 1024, 1024, pngPath, { mode: "rgb24" });
    verifyAsset(pngPath, 1024, 1024, "rgb24", 2 * 1024 * 1024);
    const contentsJson = {
      images: [{ filename: pngName, idiom: "universal", platform: "ios", size: "1024x1024" }],
      info: { author: "xcode", version: 1 },
    };
    fs.writeFileSync(path.join(setDir, "Contents.json"), JSON.stringify(contentsJson, null, 2) + "\n", "utf8");
  }

  console.log("\nOK — All v3.0 Play Store (20 assets), Galaxy Store (20 assets) & iOS alternate icons (3 assets) generated and verified.");
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
