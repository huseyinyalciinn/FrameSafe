#!/usr/bin/env node
// Google Play store listing linter for fastlane/metadata/android/<locale>/.
// Checks: required files, title<=30 / short<=80 / full<=4000 / changelog<=500
// (both Unicode code points and UTF-16 units), emoji, all-caps title, and
// banned / risky words (Play Metadata policy + FpsPal honesty rules).
// Usage: node tools/check_store_metadata.mjs   (exit code 1 on any error)
import { readFileSync, readdirSync, existsSync, statSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const metaDir = join(root, "fastlane", "metadata", "android");
const BRAND = "FpsPal";
const LIMITS = { "title.txt": 30, "short_description.txt": 80, "full_description.txt": 4000 };
const CHANGELOG_LIMIT = 500;

// Title + short description only (Play policy: no ranking/price/promo claims).
const STRICT = [
  "best", "#1", "top", "free", "new", "sale", "number one",
  "terbaik", "gratis", "baru", "diskon", // id
  "melhor", "grátis", "novo", "promoção", // pt-BR
  "mejor", "nuevo", "oferta", // es-419
  "बेस्ट", "फ्री", "फ़्री", "मुफ्त", "मुफ़्त", "सबसे अच्छा", "नया", "नंबर 1", // hi-IN
  "en iyi", "ücretsiz", "bedava", "yeni", "indirim", // tr
  "pinakamahusay", "pinakamagaling", "libre", "bago", "diskwento", // fil
  "tốt nhất", "số 1", "miễn phí", "mới", "giảm giá", "khuyến mãi", // vi
  "ดีที่สุด", "อันดับ 1", "ฟรี", "ใหม่", "ลดราคา", // th
  "الأفضل", "أفضل", "مجاني", "مجاناً", "مجانا", "جديد", "خصم", "رقم 1", // ar
  "лучший", "лучшее", "бесплатно", "бесплатный", "новый", "скидка", "топ", "№1", // ru-RU
];
// Every listing text (misleading performance / cheat / absolute claims).
const RISKY = [
  "boost", "booster", "ram cleaner", "speed up", "gfx", "lag fix", "anti lag", "no lag",
  "unlock 90", "unlock 120", "ban", "anti-cheat", "anticheat", "cheat", "guarantee", "100%", "%100",
  "hızlandırıcı", "temizleyici", "kasma bitti", "hile", "garanti", // tr
  "tanpa lag", "anti ngelag", "pembersih", "dijamin", // id
  "acelerador", "turbinar", "sem lag", "trapaça", "garantido", "limpador", // pt-BR
  "sin lag", "trampa", "garantizado", "limpiador", // es-419
  "बूस्टर", "बूस्ट", "लैग फ़िक्स", "लैग फिक्स", "चीट", "गारंटी", "हैक", // hi-IN
  "pampabilis", "walang lag", "kontra lag", "pandaraya", "garantisado", // fil
  "tăng tốc", "dọn ram", "hết lag", "không lag", "chống lag", "gian lận", "hack", "cam kết", "đảm bảo", // vi
  "เร่งความเร็ว", "ล้างแรม", "แก้แลค", "ไม่แลค", "โปรโกง", "โกง", "รับประกัน", "การันตี", // th
  "تسريع", "مسرع", "منظف رام", "بدون لاق", "إزالة اللاق", "غش", "هاك", "مضمون", "ضمان", "حظر", // ar
  "ускоритель", "ускорение", "очистка озу", "очистка памяти", "без лагов", "антилаг", "чит", "читы", "взлом", "гарантия", "бан", // ru-RU
];
// Proper names / language names that legitimately contain a strict or risky token.
const ALLOWED_PHRASES = ["free fire", "free fire max", "tây ban nha"];

// Scripts that separate words with whitespace/punctuation (as opposed to Thai or Devanagari).
const usesWordBoundaries = (w) => /^[\p{Script=Latin}\p{Script=Cyrillic}\p{Script=Arabic}\p{M}0-9#%№\- ]+$/u.test(w);
function findWord(text, word) {
  let t = text.toLowerCase();
  for (const p of ALLOWED_PHRASES) t = t.split(p).join(" ");
  if (!usesWordBoundaries(word)) return t.includes(word.toLowerCase());
  const esc = word.toLowerCase().replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  return new RegExp(`(?<![\\p{L}\\p{M}\\p{N}])${esc}(?![\\p{L}\\p{M}\\p{N}])`, "u").test(t);
}
const len = (s) => ({ cp: [...s].length, u16: s.length });
const EMOJI = /\p{Extended_Pictographic}/u;

let errors = 0;
const fail = (m) => { errors++; console.error(`  ✗ ${m}`); };

const locales = readdirSync(metaDir).filter((d) => statSync(join(metaDir, d)).isDirectory()).sort();
console.log(`Store metadata lint — ${locales.length} locales: ${locales.join(", ")}`);
for (const loc of locales) {
  const dir = join(metaDir, loc);
  const rows = [];
  for (const [file, limit] of Object.entries(LIMITS)) {
    const p = join(dir, file);
    if (!existsSync(p)) { fail(`${loc}/${file} missing`); continue; }
    const raw = readFileSync(p, "utf8");
    if (raw.charCodeAt(0) === 0xfeff) fail(`${loc}/${file} has a UTF-8 BOM`);
    const text = raw.replace(/\s+$/u, "");
    const { cp, u16 } = len(text);
    rows.push(`${file.replace(".txt", "")} ${cp}/${limit}`);
    if (cp > limit || u16 > limit) fail(`${loc}/${file} too long: ${cp} chars (${u16} UTF-16) > ${limit}`);
    if (EMOJI.test(text)) fail(`${loc}/${file} contains emoji`);
    if (!text.includes(BRAND) && file !== "short_description.txt") fail(`${loc}/${file} does not mention ${BRAND}`);
    if (text.includes("FrameSafe")) fail(`${loc}/${file} still uses the old working name FrameSafe`);
    const words = file === "full_description.txt" ? RISKY : [...STRICT, ...RISKY];
    for (const w of words) if (findWord(text, w)) fail(`${loc}/${file} contains banned word "${w}"`);
    if (file === "title.txt") {
      const letters = text.replace(BRAND, "").replace(/[^\p{Lu}\p{Ll}]/gu, "");
      if (letters.length > 3 && letters === letters.toUpperCase()) fail(`${loc}/title is ALL CAPS`);
    }
  }
  const clDir = join(dir, "changelogs");
  if (existsSync(clDir)) {
    for (const f of readdirSync(clDir)) {
      const text = readFileSync(join(clDir, f), "utf8").trim();
      const { cp, u16 } = len(text);
      rows.push(`changelog/${f} ${cp}/${CHANGELOG_LIMIT}`);
      if (cp > CHANGELOG_LIMIT || u16 > CHANGELOG_LIMIT) fail(`${loc}/changelogs/${f} too long: ${cp}`);
      for (const w of RISKY) if (findWord(text, w)) fail(`${loc}/changelogs/${f} contains banned word "${w}"`);
    }
  }
  console.log(`  ${loc.padEnd(6)} ${rows.join(" · ")}`);
}
if (errors) { console.error(`\n${errors} error(s).`); process.exit(1); }
console.log("\nOK — all listings within limits, no banned words.");
