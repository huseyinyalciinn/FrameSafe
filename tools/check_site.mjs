#!/usr/bin/env node
// Lints the generated GitHub Pages site in site/ (no network, no dependencies).
// Checks per page: <html lang>, single <h1>, <title> <= 60, meta description
// 50-160, self canonical, complete + reciprocal hreflang (incl. x-default),
// valid MobileApplication JSON-LD (price "0", no aggregateRating), no external
// scripts/trackers, internal links resolve, banned marketing words absent.
// Also: sitemap.xml well-formed + matches hreflang, robots.txt points to it.
// Usage: node tools/check_site.mjs   (exit code 1 on any error)
import { readFileSync, existsSync, statSync } from "node:fs";
import { join, dirname, posix } from "node:path";
import { fileURLToPath } from "node:url";
import { SITE_URL, LOCALES, getGuideEntries } from "./build_site.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const site = join(root, "site");
let errors = 0;
const fail = (m) => { errors++; console.error(`  ✗ ${m}`); };
const read = (p) => readFileSync(join(site, p), "utf8");
const attr = (tag, name) => (tag.match(new RegExp(`\\s${name}="([^"]*)"`)) || [])[1];
const urlToFile = (url) => {
  if (!url.startsWith(SITE_URL)) return null;
  const p = url.slice(SITE_URL.length).split(/[?#]/)[0];
  return p === "" || p.endsWith("/") ? p + "index.html" : p;
};

const BANNED = ["booster", "boost", "lag fix", "gfx", "unlock 90", "unlock 120", "cheat", "hack", "guarantee",
  "garanti", "hile", "%100", "100%", "best", "#1", "terbaik", "melhor", "mejor", "dijamin", "garantido", "garantizado", "बूस्टर", "गारंटी"];
const textOf = (html) => html.replace(/<script[\s\S]*?<\/script>/g, " ").replace(/<[^>]+>/g, " ").replace(/&amp;/g, "&");
const hasWord = (text, w) => {
  const t = text.toLowerCase().split("free fire").join(" ");
  if (!/^[\p{Script=Latin}0-9#% ]+$/u.test(w)) return t.includes(w);
  const e = w.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  return new RegExp(`(?<![\\p{L}\\p{N}])${e}(?![\\p{L}\\p{N}])`, "u").test(t);
};

const expectedAlt = new Map(LOCALES.map((l) => [l.hreflang, SITE_URL + l.path]));
expectedAlt.set("x-default", SITE_URL);
const guides = getGuideEntries();
const pages = [...LOCALES.map((l) => ({ file: l.path + "index.html", url: SITE_URL + l.path, lang: l.hreflang, landing: true })),
  { file: "privacy/index.html", url: SITE_URL + "privacy/", lang: "en", landing: false },
  { file: "terms/index.html", url: SITE_URL + "terms/", lang: "en", landing: false },
  { file: "support/index.html", url: SITE_URL + "support/", lang: "en", landing: false },
  { file: "beast/index.html", url: SITE_URL + "beast/", lang: "en", landing: false },
  { file: "guides/index.html", url: SITE_URL + "guides/", lang: "en", landing: false },
  ...guides.map((g) => ({ file: g.path + "index.html", url: SITE_URL + g.path, lang: "en", landing: false }))];

console.log(`Site lint — ${pages.length} pages under ${SITE_URL}`);
for (const pg of pages) {
  if (!existsSync(join(site, pg.file))) { fail(`${pg.file} missing`); continue; }
  const html = read(pg.file);
  const where = pg.file;
  if (!html.startsWith("<!doctype html>")) fail(`${where}: missing <!doctype html>`);
  const htmlLang = (html.match(/<html lang="([^"]+)"/) || [])[1];
  if (htmlLang !== pg.lang) fail(`${where}: <html lang="${htmlLang}"> expected "${pg.lang}"`);
  if (!/<meta charset="utf-8">/.test(html)) fail(`${where}: missing charset`);
  if (!/<meta name="viewport"/.test(html)) fail(`${where}: missing viewport`);
  const title = (html.match(/<title>([^<]*)<\/title>/) || [])[1] || "";
  if (!title || [...title].length > 60) fail(`${where}: title length ${[...title].length} (1-60)`);
  const desc = (html.match(/<meta name="description" content="([^"]*)">/) || [])[1] || "";
  const dl = [...desc.replace(/&#39;|&quot;|&amp;/g, "x")].length;
  if (dl < 50 || dl > 160) fail(`${where}: meta description length ${dl} (50-160)`);
  const h1s = html.match(/<h1[\s>]/g) || [];
  if (h1s.length !== 1) fail(`${where}: ${h1s.length} <h1> elements`);
  const canon = [...html.matchAll(/<link rel="canonical" href="([^"]+)">/g)].map((m) => m[1]);
  if (canon.length !== 1 || canon[0] !== pg.url) fail(`${where}: canonical ${canon.join(",")} expected ${pg.url}`);
  if (/<script\b[^>]*\bsrc=/i.test(html)) fail(`${where}: external <script src> found`);
  if (/<script(?![^>]*(?:type="application\/ld\+json"|id="hy-winter-snow" data-winter-theme="subzero-oled"))[^>]*>/.test(html)) fail(`${where}: unexpected <script> found`);
  if (/googletagmanager|google-analytics|facebook\.net|fonts\.googleapis/.test(html)) fail(`${where}: third-party tracker/font`);
  if (/<img(?![^>]*\salt=)/.test(html)) fail(`${where}: <img> without alt`);

  // hreflang
  const alts = [...html.matchAll(/<link rel="alternate" hreflang="([^"]+)" href="([^"]+)">/g)].map((m) => [m[1], m[2]]);
  if (pg.landing) {
    const got = new Map(alts);
    if (got.size !== alts.length) fail(`${where}: duplicate hreflang entries`);
    for (const [hl, href] of expectedAlt) if (got.get(hl) !== href) fail(`${where}: hreflang ${hl} -> ${got.get(hl)} expected ${href}`);
    for (const [hl] of got) if (!expectedAlt.has(hl)) fail(`${where}: unexpected hreflang ${hl}`);
    if (got.get(pg.lang) !== pg.url) fail(`${where}: missing self-referencing hreflang`);
    for (const [, href] of alts) { const f = urlToFile(href); if (!f || !existsSync(join(site, f))) fail(`${where}: hreflang target ${href} has no page`); }

    // JSON-LD
    const blocks = [...html.matchAll(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/g)];
    if (blocks.length !== 1) fail(`${where}: expected 1 JSON-LD block, found ${blocks.length}`);
    for (const b of blocks) {
      let d;
      try { d = JSON.parse(b[1]); } catch (e) { fail(`${where}: JSON-LD parse error ${e.message}`); continue; }
      if (d["@context"] !== "https://schema.org") fail(`${where}: JSON-LD @context`);
      if (d["@type"] !== "MobileApplication") fail(`${where}: JSON-LD @type ${d["@type"]}`);
      for (const k of ["name", "operatingSystem", "applicationCategory", "offers", "description", "url", "inLanguage"]) if (!d[k]) fail(`${where}: JSON-LD missing ${k}`);
      if (d.offers?.["@type"] !== "Offer" || d.offers?.price !== "0" || !d.offers?.priceCurrency) fail(`${where}: JSON-LD offers must be Offer price "0" + currency`);
      if ("aggregateRating" in d || "review" in d) fail(`${where}: JSON-LD must not contain ratings/reviews before real Play ratings exist`);
      if (d.url !== pg.url) fail(`${where}: JSON-LD url ${d.url} != ${pg.url}`);
      if (d.inLanguage !== pg.lang) fail(`${where}: JSON-LD inLanguage ${d.inLanguage} != ${pg.lang}`);
      if (d.installUrl && !d.installUrl.startsWith("https://play.google.com/store/apps/details?id=com.huseyindev.framesafe")) fail(`${where}: JSON-LD installUrl`);
    }
  }

  // internal links + assets
  for (const m of html.matchAll(/\s(?:href|src)="([^"]+)"/g)) {
    const href = m[1].replace(/&amp;/g, "&");
    if (/^(https?:|mailto:|#)/.test(href)) {
      if (href.startsWith(SITE_URL)) { const f = urlToFile(href); if (!existsSync(join(site, f))) fail(`${where}: broken link ${href}`); }
      if (href.startsWith("http:")) fail(`${where}: insecure link ${href}`);
      continue;
    }
    let target = posix.normalize(posix.join(posix.dirname(pg.file), href.split(/[?#]/)[0]));
    if (target === "." || href.endsWith("/")) target = posix.join(target === "." ? "" : target, "index.html");
    if (!existsSync(join(site, target)) || statSync(join(site, target)).isDirectory()) fail(`${where}: broken relative link ${href} -> ${target}`);
  }
  // in-page anchors
  for (const m of html.matchAll(/href="#([^"]+)"/g)) {
    const id = decodeURIComponent(m[1]);
    if (!html.includes(`id="${id}"`)) fail(`${where}: missing anchor #${id}`);
  }

  if (pg.landing) {
    const text = textOf(html);
    for (const w of BANNED) if (hasWord(text, w)) fail(`${where}: banned word "${w}"`);
    if (text.includes("FrameSafe")) fail(`${where}: old working name FrameSafe in visible text`);
  }
  console.log(`  ✓ ${where.padEnd(20)} lang=${htmlLang} title=${[...title].length} desc=${dl} hreflang=${alts.length}`);
}

// sitemap.xml
if (!existsSync(join(site, "sitemap.xml"))) fail("sitemap.xml missing");
else {
  const xml = read("sitemap.xml");
  if (!xml.startsWith('<?xml version="1.0" encoding="UTF-8"?>')) fail("sitemap.xml: missing XML declaration");
  // minimal well-formedness: balanced tags
  const stack = [];
  for (const m of xml.replace(/<\?xml[^>]*\?>/, "").matchAll(/<(\/?)([\w:]+)[^>]*?(\/?)>/g)) {
    if (m[3]) continue;
    if (!m[1]) stack.push(m[2]);
    else if (stack.pop() !== m[2]) { fail(`sitemap.xml: unbalanced </${m[2]}>`); break; }
  }
  if (stack.length) fail(`sitemap.xml: unclosed <${stack.join(",")}>`);
  if (!xml.includes('xmlns:xhtml="http://www.w3.org/1999/xhtml"')) fail("sitemap.xml: missing xhtml namespace");
  const locs = [...xml.matchAll(/<loc>([^<]+)<\/loc>/g)].map((m) => m[1]);
  for (const pg of pages) if (!locs.includes(pg.url)) fail(`sitemap.xml: missing <loc> ${pg.url}`);
  for (const loc of locs) { const f = urlToFile(loc); if (!f || !existsSync(join(site, f))) fail(`sitemap.xml: <loc> ${loc} has no page`); }
  for (const block of xml.split("<url>").slice(1)) {
    const loc = (block.match(/<loc>([^<]+)<\/loc>/) || [])[1];
    const alts = new Map([...block.matchAll(/hreflang="([^"]+)" href="([^"]+)"/g)].map((m) => [m[1], m[2]]));
    if (!pages.find((p) => p.url === loc)?.landing) continue;
    for (const [hl, href] of expectedAlt) if (alts.get(hl) !== href) fail(`sitemap.xml: ${loc} alternate ${hl} -> ${alts.get(hl)}`);
  }
  console.log(`  ✓ sitemap.xml          ${locs.length} urls`);
}
const robots = existsSync(join(site, "robots.txt")) ? read("robots.txt") : "";
if (!robots.includes(`Sitemap: ${SITE_URL}sitemap.xml`)) fail("robots.txt must reference sitemap.xml");
if (/Disallow:\s*\/\s*$/m.test(robots)) fail("robots.txt blocks the whole site");
for (const f of ["404.html", ".nojekyll", "styles.css", "favicon.svg"]) if (!existsSync(join(site, f))) fail(`${f} missing`);

if (errors) { console.error(`\n${errors} error(s).`); process.exit(1); }
console.log("\nOK — site passes all SEO / hreflang / JSON-LD / link checks.");
