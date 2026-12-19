#!/usr/bin/env node
// Synchronizes Apple Silicon SoC entries, Apple device overrides, and live-verified
// iOS App Store IDs / URL schemes into the unified profiles_v1.json catalog and
// mirrors the exact byte-for-byte file into ios/Packages/FpsPalCore.
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { createHash } from "node:crypto";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const androidCatalogPath = join(root, "app", "src", "main", "assets", "profiles_v1.json");
const iosCatalogPath = join(
  root,
  "ios",
  "Packages",
  "FpsPalCore",
  "Sources",
  "FpsPalCore",
  "Resources",
  "profiles_v1.json"
);

const IOS_GAME_META = {
  pubg_mobile: {
    iosAppStoreId: "1330123889",
    iosRegionalAppStoreIds: ["1526436837"],
    iosUrlSchemes: ["pubgmobile"],
  },
  cod_mobile: {
    iosAppStoreId: "1287282214",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["codm"],
  },
  mobile_legends: {
    iosAppStoreId: "1160056295",
    iosRegionalAppStoreIds: ["6741568655"],
    iosUrlSchemes: ["mobilelegends"],
  },
  genshin_impact: {
    iosAppStoreId: "1517783697",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["genshinimpact"],
  },
  brawl_stars: {
    iosAppStoreId: "1229016807",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["brawlstars"],
  },
  wild_rift: {
    iosAppStoreId: "1480616990",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["wildrift"],
  },
  efootball: {
    iosAppStoreId: "1117270703",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["efootball"],
  },
  free_fire: {
    iosAppStoreId: "1300146617",
    iosRegionalAppStoreIds: ["1480516829"],
    iosUrlSchemes: ["freefire", "freefiremax"],
  },
  roblox: {
    iosAppStoreId: "431946152",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["roblox", "robloxmobile"],
  },
  fc_mobile: {
    iosAppStoreId: "1094930513",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["fcmobile", "fifamobile"],
  },
  honor_of_kings: {
    iosAppStoreId: "1619254071",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["honorofkings"],
  },
  wuthering_waves: {
    iosAppStoreId: "6475033368",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["wutheringwaves"],
  },
  standoff_2: {
    iosAppStoreId: "1359706682",
    iosRegionalAppStoreIds: [],
    iosUrlSchemes: ["standoff2"],
  },
};

const APPLE_SOC_ENTRIES = [
  {
    id: "apple_m4",
    displayName: "Apple M4",
    socModels: ["Apple M4", "iPad16,3", "iPad16,4", "iPad16,5", "iPad16,6", "iPad16,8", "iPad16,9", "iPad16,10", "iPad16,11"],
    gpuPatterns: ["Apple M4 GPU", "Apple M4"],
    tier: "TIER_S",
  },
  {
    id: "apple_m3",
    displayName: "Apple M3",
    socModels: ["Apple M3", "iPad15,3", "iPad15,4", "iPad15,5", "iPad15,6"],
    gpuPatterns: ["Apple M3 GPU", "Apple M3"],
    tier: "TIER_S",
  },
  {
    id: "apple_m2",
    displayName: "Apple M2",
    socModels: ["Apple M2", "iPad14,3", "iPad14,4", "iPad14,5", "iPad14,6", "iPad14,8", "iPad14,9", "iPad14,10", "iPad14,11"],
    gpuPatterns: ["Apple M2 GPU", "Apple M2"],
    tier: "TIER_S",
  },
  {
    id: "apple_m1",
    displayName: "Apple M1",
    socModels: ["Apple M1", "iPad13,4", "iPad13,5", "iPad13,6", "iPad13,7", "iPad13,8", "iPad13,9", "iPad13,10", "iPad13,11", "iPad13,16", "iPad13,17"],
    gpuPatterns: ["Apple M1 GPU", "Apple M1"],
    tier: "TIER_S",
  },
  {
    id: "apple_a19_family",
    displayName: "Apple A19 / Pro",
    socModels: ["Apple A19 Pro", "Apple A19", "iPhone18,1", "iPhone18,2", "iPhone18,3", "iPhone18,4", "iPhone18,5"],
    gpuPatterns: ["Apple A19 Pro GPU", "Apple A19 GPU"],
    tier: "TIER_S",
  },
  {
    id: "apple_a18_pro",
    displayName: "Apple A18 Pro",
    socModels: ["Apple A18 Pro", "A18 Pro", "iPhone17,1", "iPhone17,2"],
    gpuPatterns: ["Apple A18 Pro GPU", "Apple A18 Pro"],
    tier: "TIER_S",
  },
  {
    id: "apple_a18",
    displayName: "Apple A18",
    socModels: ["Apple A18", "iPhone17,3", "iPhone17,4", "iPhone17,5"],
    gpuPatterns: ["Apple A18 GPU", "Apple A18"],
    tier: "TIER_S",
  },
  {
    id: "apple_a17_pro",
    displayName: "Apple A17 Pro",
    socModels: ["Apple A17 Pro", "A17 Pro", "iPhone16,1", "iPhone16,2", "iPad16,1", "iPad16,2"],
    gpuPatterns: ["Apple A17 Pro GPU", "Apple A17 Pro"],
    tier: "TIER_S",
  },
  {
    id: "apple_a16_bionic",
    displayName: "Apple A16 Bionic",
    socModels: ["Apple A16 Bionic", "A16 Bionic", "iPhone15,2", "iPhone15,3", "iPhone15,4", "iPhone15,5", "iPad15,7", "iPad15,8"],
    gpuPatterns: ["Apple A16 GPU", "Apple A16"],
    tier: "TIER_S",
  },
  {
    id: "apple_a15_bionic",
    displayName: "Apple A15 Bionic",
    socModels: ["Apple A15 Bionic", "A15 Bionic", "iPhone14,2", "iPhone14,3", "iPhone14,4", "iPhone14,5", "iPhone14,6", "iPhone14,7", "iPhone14,8", "iPad14,1", "iPad14,2"],
    gpuPatterns: ["Apple A15 GPU", "Apple A15"],
    tier: "TIER_A",
  },
  {
    id: "apple_a14_bionic",
    displayName: "Apple A14 Bionic",
    socModels: ["Apple A14 Bionic", "A14 Bionic", "iPhone13,1", "iPhone13,2", "iPhone13,3", "iPhone13,4", "iPad13,1", "iPad13,2", "iPad13,18", "iPad13,19"],
    gpuPatterns: ["Apple A14 GPU", "Apple A14"],
    tier: "TIER_A",
  },
  {
    id: "apple_a13_bionic",
    displayName: "Apple A13 Bionic",
    socModels: ["Apple A13 Bionic", "A13 Bionic", "iPhone12,1", "iPhone12,3", "iPhone12,5", "iPhone12,8", "iPad12,1", "iPad12,2"],
    gpuPatterns: ["Apple A13 GPU", "Apple A13"],
    tier: "TIER_B",
  },
  {
    id: "apple_a12z_a12x",
    displayName: "Apple A12X / A12Z Bionic",
    socModels: ["Apple A12Z Bionic", "Apple A12X Bionic", "iPad8,1", "iPad8,2", "iPad8,3", "iPad8,4", "iPad8,5", "iPad8,6", "iPad8,7", "iPad8,8", "iPad8,9", "iPad8,10", "iPad8,11", "iPad8,12"],
    gpuPatterns: ["Apple A12Z GPU", "Apple A12X GPU"],
    tier: "TIER_A",
  },
  {
    id: "apple_a12_bionic",
    displayName: "Apple A12 Bionic",
    socModels: ["Apple A12 Bionic", "A12 Bionic", "iPhone11,2", "iPhone11,4", "iPhone11,6", "iPhone11,8", "iPad11,1", "iPad11,2", "iPad11,3", "iPad11,4", "iPad11,6", "iPad11,7"],
    gpuPatterns: ["Apple A12 GPU", "Apple A12"],
    tier: "TIER_B",
  },
];

const APPLE_DEVICE_OVERRIDES = [
  {
    manufacturer: "apple",
    modelPatterns: ["iPhone14,2", "iPhone14,3"],
    forcedTier: "TIER_S",
    thermalNote: {
      tr: "iPhone 13 Pro serisi 5 çekirdekli GPU ve 120 Hz ProMotion ile yüksek FPS'i taşır; uzun maçlarda Dengeli mod ekran kararmasını önler.",
      en: "iPhone 13 Pro series pairs a 5-core GPU with 120 Hz ProMotion; Balanced mode helps prevent screen dimming in long matches.",
      i18n: {
        id: "Seri iPhone 13 Pro memadukan GPU 5-core dan ProMotion 120 Hz; mode Seimbang membantu mencegah layar meredup saat match panjang.",
        "pt-BR": "A linha iPhone 13 Pro combina GPU de 5 núcleos e ProMotion 120 Hz; o modo Equilibrado evita redução de brilho em partidas longas.",
        es: "La serie iPhone 13 Pro combina GPU de 5 núcleos y ProMotion 120 Hz; el modo Equilibrado evita que baje el brillo en partidas largas.",
      },
    },
  },
  {
    manufacturer: "apple",
    modelPatterns: ["iPhone16,1"],
    forcedTier: "TIER_S",
    thermalNote: {
      tr: "iPhone 15 Pro kompakt titanyum gövdede 120 FPS verir; uzun maçlarda kılıfı çıkarmak ekran parlaklığını korur.",
      en: "iPhone 15 Pro delivers 120 FPS in a compact titanium chassis; removing thick cases helps preserve display brightness in long matches.",
      i18n: {
        id: "iPhone 15 Pro mampu 120 FPS di bodi titanium ringkas; melepas casing tebal membantu menjaga kecerahan layar saat match panjang.",
        "pt-BR": "O iPhone 15 Pro entrega 120 FPS em corpo compacto de titânio; remover capas grossas ajuda a manter o brilho da tela em partidas longas.",
        es: "El iPhone 15 Pro ofrece 120 FPS en un chasis compacto de titanio; quitar fundas gruesas ayuda a mantener el brillo en partidas largas.",
      },
    },
  },
  {
    manufacturer: "apple",
    modelPatterns: ["iPhone15,4", "iPhone15,5"],
    forcedTier: "TIER_A",
    thermalNote: {
      tr: "iPhone 15 / 15 Plus 60 Hz paneliyle A16 Bionic üzerinde sabit 60 FPS'te serin ve kararlı çalışır.",
      en: "iPhone 15 / 15 Plus pairs A16 Bionic with a 60 Hz panel for cool, locked 60 FPS gameplay.",
      i18n: {
        id: "iPhone 15 / 15 Plus memadukan A16 Bionic dan layar 60 Hz untuk gameplay 60 FPS stabil dan tetap sejuk.",
        "pt-BR": "O iPhone 15 / 15 Plus combina A16 Bionic e tela de 60 Hz para jogar a 60 FPS travados e mais frio.",
        es: "El iPhone 15 / 15 Plus combina A16 Bionic y pantalla de 60 Hz para jugar a 60 FPS estables y más fresco.",
      },
    },
  },
  {
    manufacturer: "apple",
    modelPatterns: ["iPhone14,6"],
    forcedTier: "TIER_B",
    thermalNote: {
      tr: "iPhone SE (3. nesil) kompakt kasası ve 4 GB RAM'i nedeniyle uzun seanslarda Serin & Pil modunda en kararlı akıcılığı sunar.",
      en: "iPhone SE (3rd gen) has a compact chassis and 4 GB RAM; Cool & Battery mode gives the steadiest frame pacing in long sessions.",
      i18n: {
        id: "iPhone SE (gen ke-3) memiliki bodi ringkas dan RAM 4 GB; mode Sejuk & Hemat Baterai memberi stabilitas FPS terbaik untuk sesi panjang.",
        "pt-BR": "O iPhone SE (3ª geração) tem corpo compacto e 4 GB de RAM; o modo Frio e Bateria garante a melhor estabilidade em sessões longas.",
        es: "El iPhone SE (3.ª gen.) tiene chasis compacto y 4 GB de RAM; el modo Fresco y Batería ofrece la mayor estabilidad en sesiones largas.",
      },
    },
  },
];

const catalog = JSON.parse(readFileSync(androidCatalogPath, "utf8"));
catalog.catalogVersion = "2026.12.19.2";

for (const game of catalog.games) {
  const meta = IOS_GAME_META[game.id];
  if (!meta) {
    throw new Error(`Missing IOS_GAME_META for game id: ${game.id}`);
  }
  game.iosAppStoreId = meta.iosAppStoreId;
  game.iosRegionalAppStoreIds = meta.iosRegionalAppStoreIds;
  game.iosUrlSchemes = meta.iosUrlSchemes;
}

const existingSocIds = new Set(catalog.socCatalog.map((s) => s.id));
for (const entry of APPLE_SOC_ENTRIES) {
  if (!existingSocIds.has(entry.id)) {
    catalog.socCatalog.push(entry);
  } else {
    const idx = catalog.socCatalog.findIndex((s) => s.id === entry.id);
    catalog.socCatalog[idx] = entry;
  }
}

catalog.deviceOverrides = catalog.deviceOverrides.filter(
  (o) => String(o.manufacturer || "").toLowerCase() !== "apple"
);
catalog.deviceOverrides.push(...APPLE_DEVICE_OVERRIDES);

const serialized = JSON.stringify(catalog);
writeFileSync(androidCatalogPath, serialized, "utf8");
mkdirSync(dirname(iosCatalogPath), { recursive: true });
writeFileSync(iosCatalogPath, serialized, "utf8");

const sha256 = createHash("sha256").update(Buffer.from(serialized, "utf8")).digest("hex");
console.log(
  JSON.stringify(
    {
      catalogVersion: catalog.catalogVersion,
      games: catalog.games.length,
      socCatalog: catalog.socCatalog.length,
      deviceOverrides: catalog.deviceOverrides.length,
      bytes: Buffer.byteLength(serialized, "utf8"),
      sha256,
    },
    null,
    2
  )
);
