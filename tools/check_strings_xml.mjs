#!/usr/bin/env node
// Verifies 100% key, placeholder (%1$s, %1$d, %1$.1f, %%...) and formatted="false"
// parity across app/src/main/res/values*/strings.xml, plus escaped apostrophes.
// Usage: node tools/check_strings_xml.mjs
import { readFileSync, readdirSync, existsSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const resDir = join(root, "app", "src", "main", "res");

function parseStrings(filePath) {
  const xml = readFileSync(filePath, "utf8");
  if (xml.charCodeAt(0) === 0xfeff) throw new Error(`${filePath} has UTF-8 BOM`);
  const map = new Map();
  const re = /<string\s+([^>]+)>([\s\S]*?)<\/string>/g;
  for (const m of xml.matchAll(re)) {
    const attrs = m[1];
    const body = m[2];
    const name = (attrs.match(/name="([^"]+)"/) || [])[1];
    if (!name) throw new Error(`${filePath}: <string> missing name`);
    if (map.has(name)) throw new Error(`${filePath}: duplicate key "${name}"`);
    const formattedFalse = /\bformatted="false"/.test(attrs);
    const stripped = body.replace(/%%/g, "");
    const placeholders = [...stripped.matchAll(/%(\d+\$)?[-#+ 0,(]*\d*(\.\d+)?[a-zA-Z]/g)]
      .map((x) => x[0])
      .sort();
    // Unescaped single quote check (Android aapt2 requires \')
    const unescapedQuote = /(^|[^\\])'/.test(body);
    map.set(name, { body, formattedFalse, placeholders, unescapedQuote });
  }
  return map;
}

const dirs = readdirSync(resDir)
  .filter((d) => (d === "values" || d.startsWith("values-")) && existsSync(join(resDir, d, "strings.xml")))
  .sort();

const base = parseStrings(join(resDir, "values", "strings.xml"));
let errors = 0;
const fail = (msg) => { errors++; console.error(`  ✗ ${msg}`); };

console.log(`Strings XML lint — base values/strings.xml has ${base.size} keys across ${dirs.length} resource dirs: ${dirs.join(", ")}`);
for (const dir of dirs) {
  const cur = parseStrings(join(resDir, dir, "strings.xml"));
  for (const [key, baseEntry] of base) {
    const entry = cur.get(key);
    if (!entry) { fail(`${dir}/strings.xml missing key "${key}"`); continue; }
    if (!entry.body.trim()) fail(`${dir}/strings.xml empty value for "${key}"`);
    if (entry.unescapedQuote) fail(`${dir}/strings.xml unescaped apostrophe in "${key}"`);
    if (baseEntry.formattedFalse !== entry.formattedFalse) {
      fail(`${dir}/strings.xml formatted="false" mismatch on "${key}" (expected ${baseEntry.formattedFalse})`);
    }
    if (!baseEntry.formattedFalse) {
      const a = baseEntry.placeholders.join(",");
      const b = entry.placeholders.join(",");
      if (a !== b) fail(`${dir}/strings.xml placeholder mismatch on "${key}": got [${b}], expected [${a}]`);
    }
  }
  for (const key of cur.keys()) {
    if (!base.has(key)) fail(`${dir}/strings.xml extra key "${key}" not in values/strings.xml`);
  }
  console.log(`  ✓ ${dir.padEnd(14)} ${cur.size}/${base.size} keys`);
}

if (errors) { console.error(`\n${errors} error(s).`); process.exit(1); }
console.log("\nOK — 100% key, placeholder, and attribute parity across all strings.xml files.");
