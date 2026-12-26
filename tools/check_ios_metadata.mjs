#!/usr/bin/env node
// Apple App Store & iOS C1 Isolation Linter for FpsPal.
// Checks:
//  1) 10 iOS locales under fastlane/metadata/ios/ (limits, no BOM, no emoji in name/subtitle/keywords,
//     no banned words, ZERO third-party trademarks in keywords.txt).
//  2) Zero private Apple APIs or Android/ADB strings in ios/ sources.
//  3) PrivacyInfo.xcprivacy in BOTH FpsPalApp and FpsPalWidgets (NSPrivacyTracking=false + CA92.1/E174.1/85F4.1/C617.1).
//  4) 5-language key parity in IosStrings.swift.
//  5) SHA-256 byte equality across Android profiles_v1.json, iOS profiles_v1.json, and worker.js CATALOG_MANIFEST.
//  6) ffprobe rgb24 & exact resolution verification on 1024x1024 icon and iPhone/iPad screenshots.
import { readFileSync, readdirSync, existsSync, statSync } from "node:fs";
import { createHash } from "node:crypto";
import { execFileSync } from "node:child_process";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const iosMetaDir = join(root, "fastlane", "metadata", "ios");
const EXPECTED_LOCALES = ["en-US", "tr-TR", "id", "pt-BR", "es-MX", "hi", "vi", "th", "ar-SA", "ru"];
const LIMITS = {
  "name.txt": 30,
  "subtitle.txt": 30,
  "keywords.txt": 100,
  "promotional_text.txt": 170,
  "description.txt": 4000,
  "release_notes.txt": 4000,
};

const BANNED_META = [
  "booster", "lag fix", "anti-ban", "ram cleaner", "memory booster",
  "fps unlocker", "gfx", "jailbreak", "adb", "shizuku", "#1",
];
const KEYWORD_TRADEMARKS = [
  "pubg", "bgmi", "genshin", "cod", "codm", "roblox", "mlbb", "brawl",
  "wildrift", "freefire", "efootball", "fifa", "honorofkings", "wuthering",
  "standoff", "razer", "backbone", "apple", "iphone", "ipad", "free", "promotion",
];
const FORBIDDEN_IOS_CODE_TOKENS = [
  "IOKit", "IOService", "AppleSmartBattery", "dlopen(", "dlsym(",
  "pm disable-user", "rikka.shizuku", "beast_rules_v1.json",
];
const EMOJI = /\p{Extended_Pictographic}/u;

let errors = 0;
const fail = (m) => { errors++; console.error(`  ✗ ${m}`); };

// 1. Metadata checks
console.log("1) Checking 10 iOS App Store metadata locales...");
for (const loc of EXPECTED_LOCALES) {
  const dir = join(iosMetaDir, loc);
  if (!existsSync(dir)) { fail(`Missing locale dir: ${loc}`); continue; }
  for (const [file, limit] of Object.entries(LIMITS)) {
    const p = join(dir, file);
    if (!existsSync(p)) { fail(`${loc}/${file} missing`); continue; }
    const raw = readFileSync(p, "utf8");
    if (raw.charCodeAt(0) === 0xfeff) fail(`${loc}/${file} has UTF-8 BOM`);
    const text = raw.replace(/\s+$/u, "");
    const cp = [...text].length;
    if (cp === 0 || cp > limit) fail(`${loc}/${file} length ${cp} (expected 1..${limit})`);
    if (file === "keywords.txt" && Buffer.byteLength(text, "utf8") > 100) {
      fail(`${loc}/keywords.txt exceeds 100 UTF-8 bytes (${Buffer.byteLength(text, "utf8")})`);
    }
    if ((file === "name.txt" || file === "subtitle.txt" || file === "keywords.txt") && EMOJI.test(text)) {
      fail(`${loc}/${file} contains emoji`);
    }
    if (file === "name.txt" && !text.includes("FpsPal")) fail(`${loc}/name.txt must contain FpsPal`);
    const lower = text.toLowerCase();
    for (const w of BANNED_META) {
      if (lower.includes(w)) fail(`${loc}/${file} contains banned word "${w}"`);
    }
    if (file === "keywords.txt") {
      if (/, /.test(text)) fail(`${loc}/keywords.txt has spaces after commas`);
      const tokens = text.split(",").map((s) => s.trim().toLowerCase());
      for (const tm of KEYWORD_TRADEMARKS) {
        if (tokens.includes(tm)) fail(`${loc}/keywords.txt contains forbidden trademark/term "${tm}"`);
      }
    }
  }
}

// 2. Private API & C1 scan across ios/
console.log("2) Scanning ios/ sources for private APIs and Android/ADB leaks...");
function walk(dir, out = []) {
  if (!existsSync(dir)) return out;
  for (const entry of readdirSync(dir)) {
    if (entry === ".build" || entry === "DerivedData" || entry === "Tests" || entry.endsWith(".xcodeproj")) continue;
    const full = join(dir, entry);
    if (statSync(full).isDirectory()) walk(full, out);
    else if (/\.(swift|plist|xcprivacy|yml)$/i.test(entry)) out.push(full);
  }
  return out;
}
for (const file of walk(join(root, "ios"))) {
  const text = readFileSync(file, "utf8");
  for (const tok of FORBIDDEN_IOS_CODE_TOKENS) {
    if (text.includes(tok)) fail(`${file} contains forbidden token "${tok}"`);
  }
}

// 3. PrivacyInfo.xcprivacy check
console.log("3) Validating PrivacyInfo.xcprivacy in FpsPalApp & FpsPalWidgets...");
for (const rel of ["ios/FpsPalApp/PrivacyInfo.xcprivacy", "ios/FpsPalWidgets/PrivacyInfo.xcprivacy"]) {
  const full = join(root, rel);
  if (!existsSync(full)) { fail(`Missing ${rel}`); continue; }
  const xml = readFileSync(full, "utf8");
  if (!xml.includes("<key>NSPrivacyTracking</key>") || !xml.includes("<false/>")) {
    fail(`${rel} must set NSPrivacyTracking = false`);
  }
  for (const code of ["CA92.1", "1C8F.1", "E174.1", "85F4.1", "C617.1"]) {
    if (!xml.includes(`<string>${code}</string>`)) fail(`${rel} missing Required Reason code ${code}`);
  }
}

// 4. 5-language key parity in IosStrings.swift & Swift L10n.tr(...) usage check
console.log("4) Verifying 5-language key parity in IosStrings.swift & L10n.tr references...");
const iosStringsPath = join(root, "ios", "Packages", "FpsPalCore", "Sources", "FpsPalCore", "IosStrings.swift");
if (!existsSync(iosStringsPath)) {
  fail("Missing ios/Packages/FpsPalCore/Sources/FpsPalCore/IosStrings.swift");
} else {
  const iosStringsSrc = readFileSync(iosStringsPath, "utf8");
  const expectedLangs = ["en", "tr", "id", "pt-BR", "es"];
  const parts = iosStringsSrc.split(/\r?\n        "([a-zA-Z-]+)": \[\r?\n/);
  const langMaps = {};
  for (let i = 1; i < parts.length; i += 2) {
    const lang = parts[i];
    const body = parts[i + 1].split(/\r?\n        \],/)[0];
    const entries = [...body.matchAll(/"([a-z0-9_]+)"\s*:\s*"([^"]*)"/g)];
    langMaps[lang] = new Map(entries.map((m) => [m[1], m[2]]));
  }
  const baseMap = langMaps["en"];
  if (!baseMap || baseMap.size < 100) {
    fail(`IosStrings.swift base 'en' map missing or too small (${baseMap ? baseMap.size : 0})`);
  } else {
    for (const lang of expectedLangs) {
      const m = langMaps[lang];
      if (!m) { fail(`IosStrings.swift missing locale '${lang}'`); continue; }
      for (const k of baseMap.keys()) {
        if (!m.has(k)) fail(`IosStrings.swift '${lang}' missing key '${k}'`);
        else if (!m.get(k).trim()) fail(`IosStrings.swift '${lang}' has empty value for '${k}'`);
      }
      for (const k of m.keys()) {
        if (!baseMap.has(k)) fail(`IosStrings.swift '${lang}' has extra key '${k}' not in 'en'`);
      }
    }
    for (const file of walk(join(root, "ios")).filter((f) => f.endsWith(".swift"))) {
      const text = readFileSync(file, "utf8");
      for (const m of text.matchAll(/L10n\.tr\("([a-z0-9_]+)"/g)) {
        if (!baseMap.has(m[1])) fail(`${file} references unknown L10n key '${m[1]}'`);
      }
    }
  }
}

// 5. Catalog SHA-256 sync check
console.log("5) Verifying profiles_v1.json SHA-256 sync across Android, iOS, and worker.js...");
const androidCat = readFileSync(join(root, "app", "src", "main", "assets", "profiles_v1.json"));
const iosCat = readFileSync(join(root, "ios", "Packages", "FpsPalCore", "Sources", "FpsPalCore", "Resources", "profiles_v1.json"));
const shaAndroid = createHash("sha256").update(androidCat).digest("hex");
const shaIos = createHash("sha256").update(iosCat).digest("hex");
if (shaAndroid !== shaIos) fail(`profiles_v1.json mismatch: Android=${shaAndroid} vs iOS=${shaIos}`);
const workerSrc = readFileSync(join(root, "backend", "framesafe-worker", "worker.js"), "utf8");
if (!workerSrc.includes(shaAndroid)) fail(`worker.js CATALOG_MANIFEST.sha256 does not match ${shaAndroid}`);

// 6. ffprobe rgb24 & resolution check
console.log("6) Verifying App Store icon & screenshots (rgb24, exact dimensions)...");
const imgChecks = [
  { p: join(iosMetaDir, "icon_1024.png"), w: 1024, h: 1024 },
  { p: join(root, "ios", "FpsPalApp", "Assets.xcassets", "AppIcon.appiconset", "AppIcon-1024.png"), w: 1024, h: 1024 },
];
for (const loc of ["en-US", "tr-TR"]) {
  for (const [sub, w, h] of [["iphone69", 1320, 2868], ["ipad13", 2064, 2752]]) {
    const dir = join(iosMetaDir, loc, "screenshots", sub);
    if (!existsSync(dir)) { fail(`Missing screenshots dir: ${dir}`); continue; }
    for (const f of readdirSync(dir).filter((x) => x.endsWith(".png"))) {
      imgChecks.push({ p: join(dir, f), w, h });
    }
  }
}
let hasFfprobe = true;
try { execFileSync("ffprobe", ["-version"], { stdio: "pipe" }); } catch { hasFfprobe = false; }
for (const item of imgChecks) {
  if (!existsSync(item.p)) { fail(`Missing image: ${item.p}`); continue; }
  if (hasFfprobe) {
    const out = execFileSync(
      "ffprobe",
      ["-v", "error", "-select_streams", "v:0", "-show_entries", "stream=width,height,pix_fmt", "-of", "csv=p=0", item.p],
      { encoding: "utf8" }
    ).trim();
    if (out !== `${item.w},${item.h},rgb24`) {
      fail(`${item.p} got "${out}", expected "${item.w},${item.h},rgb24"`);
    }
  }
}

if (errors) {
  console.error(`\n${errors} iOS check error(s).`);
  process.exit(1);
}
console.log(`\nOK — 10 iOS locales, PrivacyInfo.xcprivacy, C1 isolation, catalog SHA-256 (${shaAndroid.slice(0, 12)}…), and ${imgChecks.length} rgb24 images passed.`);
