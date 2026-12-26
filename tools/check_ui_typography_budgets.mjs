#!/usr/bin/env node
/**
 * FpsPal — Deterministic UI Typography & Single-Word Overflow Guard (Poka-Yoke Gate)
 *
 * Scans all 5 in-app strings.xml locales (en, tr, id, pt-BR, es) and verifies that
 * every constrained UI slot (bottom nav tabs, segmented sub-tabs, comfort mode pills,
 * 3-column comparison headers & matrix cells, icon studio labels, checklist action chips,
 * DND toggle, and live telemetry mini-tiles) fits safely at 320dp width & 1.15x fontScale
 * without mid-word character breaks (e.g. "Canava\nr", "BURADASI\nNIZ", "Sıfı\nrla").
 *
 * Usage: node tools/check_ui_typography_budgets.mjs
 */
import { readFileSync, readdirSync, existsSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const resDir = join(root, "app", "src", "main", "res");

// Budget rules: maxChars for the full rendered string (with realistic placeholder expansion)
// and maxSingleWord for any unbroken token inside a constrained pill/cell.
const SLOT_BUDGETS = [
  // Active tier badge inside 3-column comparison header
  { key: "elite_active_col_pill", maxChars: 10, maxSingleWord: 10, slot: "3-col active pill" },
  // 3-column comparison headers (~95dp each)
  { key: "elite_col_standard", maxChars: 14, maxSingleWord: 12, slot: "3-col tier header" },
  { key: "elite_col_pro", maxChars: 14, maxSingleWord: 12, slot: "3-col tier header" },
  { key: "elite_col_beast", maxChars: 14, maxSingleWord: 12, slot: "3-col tier header" },
  // 3-column comparison matrix value cells (~95dp each)
  { key: "elite_compare_val_basic", maxChars: 14, maxSingleWord: 12, slot: "3-col matrix cell" },
  { key: "elite_compare_val_3modes", maxChars: 14, maxSingleWord: 12, slot: "3-col matrix cell" },
  { key: "elite_compare_val_3modes_xray", maxChars: 16, maxSingleWord: 12, slot: "3-col matrix cell" },
  { key: "elite_compare_val_7d", maxChars: 10, maxSingleWord: 10, slot: "3-col matrix cell" },
  { key: "elite_compare_val_90d_coach", maxChars: 16, maxSingleWord: 12, slot: "3-col matrix cell" },
  { key: "elite_compare_val_beast_plus", maxChars: 16, maxSingleWord: 12, slot: "3-col matrix cell" },
  { key: "elite_compare_val_gold_card", maxChars: 14, maxSingleWord: 12, slot: "3-col matrix cell" },
  { key: "elite_compare_val_holo_card", maxChars: 14, maxSingleWord: 12, slot: "3-col matrix cell" },
  // App Icon Studio labels (2x2 grid)
  { key: "icon_label_classic", maxChars: 14, maxSingleWord: 12, slot: "2x2 icon studio" },
  { key: "icon_label_gold", maxChars: 14, maxSingleWord: 12, slot: "2x2 icon studio" },
  { key: "icon_label_cyber", maxChars: 14, maxSingleWord: 12, slot: "2x2 icon studio" },
  { key: "icon_label_beast", maxChars: 14, maxSingleWord: 12, slot: "2x2 icon studio" },
  // Segmented sub-tabs (2 or 3 tabs across 320dp)
  { key: "profile_tab_settings_format", maxChars: 16, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "profile_tab_preflight", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "profile_tab_community", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "elite_tab_plans", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "elite_tab_my_vip", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "elite_tab_card", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "elite_tab_studio", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "health_tab_live", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "health_tab_specs", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  { key: "health_tab_history", maxChars: 14, maxSingleWord: 12, slot: "segmented sub-tab" },
  // Comfort mode & DND pills
  { key: "mode_short_cool", maxChars: 12, maxSingleWord: 12, slot: "mode selector pill" },
  { key: "mode_short_balanced", maxChars: 14, maxSingleWord: 12, slot: "mode selector pill" },
  { key: "mode_short_max", maxChars: 14, maxSingleWord: 12, slot: "mode selector pill" },
  { key: "profile_dnd_short_on", maxChars: 12, maxSingleWord: 10, slot: "bottom bar DND" },
  { key: "profile_dnd_short_off", maxChars: 8, maxSingleWord: 8, slot: "bottom bar DND" },
  // Checklist action chips
  { key: "profile_checklist_mark_all", maxChars: 18, maxSingleWord: 12, slot: "checklist action chip" },
  { key: "profile_checklist_reset", maxChars: 12, maxSingleWord: 12, slot: "checklist action chip" },
  // Live telemetry 3-tile row
  { key: "health_tile_power", maxChars: 14, maxSingleWord: 12, slot: "live telemetry tile" },
  { key: "health_tile_display_fps", maxChars: 14, maxSingleWord: 12, slot: "live telemetry tile" },
  { key: "health_tile_cpu", maxChars: 14, maxSingleWord: 12, slot: "live telemetry tile" },
  { key: "health_cores_format", maxChars: 14, maxSingleWord: 12, slot: "live telemetry tile" },
  // Bottom navigation bar
  { key: "nav_games", maxChars: 14, maxSingleWord: 12, slot: "bottom nav item" },
  { key: "nav_device_health", maxChars: 16, maxSingleWord: 12, slot: "bottom nav item" },
  { key: "nav_elite_club", maxChars: 14, maxSingleWord: 12, slot: "bottom nav item" },
  { key: "nav_settings", maxChars: 14, maxSingleWord: 12, slot: "bottom nav item" },
];

function parseStrings(filePath) {
  const xml = readFileSync(filePath, "utf8");
  const map = new Map();
  const re = /<string\s+([^>]+)>([\s\S]*?)<\/string>/g;
  for (const m of xml.matchAll(re)) {
    const name = (m[1].match(/name="([^"]+)"/) || [])[1];
    if (name) {
      map.set(name, m[2].replace(/\\'/g, "'").replace(/&amp;/g, "&").trim());
    }
  }
  return map;
}

function expandSample(str) {
  return str
    .replace(/%1\$d/g, "12")
    .replace(/%2\$d/g, "5")
    .replace(/%1\$s/g, "Sample");
}

const dirs = readdirSync(resDir)
  .filter((d) => (d === "values" || d.startsWith("values-")) && existsSync(join(resDir, d, "strings.xml")))
  .sort();

let failures = 0;
console.log(`UI Typography Budget Guard — checking ${SLOT_BUDGETS.length} constrained keys across ${dirs.length} locales...`);

for (const dir of dirs) {
  const strings = parseStrings(join(resDir, dir, "strings.xml"));
  let dirFailures = 0;
  for (const rule of SLOT_BUDGETS) {
    const raw = strings.get(rule.key);
    if (raw === undefined) {
      console.error(`  ✗ [${dir}] missing key "${rule.key}"`);
      failures++;
      dirFailures++;
      continue;
    }
    const sample = expandSample(raw);
    if (sample.length > rule.maxChars) {
      console.error(
        `  ✗ [${dir}] "${rule.key}" (${rule.slot}) = "${sample}" (${sample.length} chars > max ${rule.maxChars})`
      );
      failures++;
      dirFailures++;
    }
    const longestWord = sample
      .split(/\s+/)
      .reduce((max, w) => (w.length > max.length ? w : max), "");
    if (longestWord.length > rule.maxSingleWord) {
      console.error(
        `  ✗ [${dir}] "${rule.key}" (${rule.slot}) has unbroken word "${longestWord}" (${longestWord.length} chars > max ${rule.maxSingleWord})`
      );
      failures++;
      dirFailures++;
    }
  }
  if (dirFailures === 0) {
    console.log(`  ✓ ${dir.padEnd(14)} ${SLOT_BUDGETS.length}/${SLOT_BUDGETS.length} constrained slots within zero-wrap budget`);
  }
}

if (failures > 0) {
  console.error(`\nFAILED: ${failures} typography overflow risk(s) detected.`);
  process.exit(1);
}
console.log("\nOK — 0 typography/mid-word wrap risks across all 5 languages.");
