#!/usr/bin/env node
// Strict 6502 m.52, 5651, KVKK m.10/m.11, and 5-language Android/iOS billing
// disclosure verifier for FpsPal (replaces weak single-keyword "privacy" checks).
// Usage: node tools/check_kvkk_6502.mjs
import { readFileSync, existsSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
let errors = 0;
const fail = (code, msg) => {
  errors++;
  console.error(`  ✗ [${code}] ${msg}`);
};
const pass = (code, msg) => console.log(`  ✓ [${code}] ${msg}`);

// 1. Android 5-language 6502 m.52 auto-renewal + cancellation + lifetime disclosure
const ANDROID_BILLING_RULES = [
  { dir: "values", must: [/auto-renew/i, /cancel/i, /Subscriptions/i, /one-time/i] },
  { dir: "values-tr", must: [/otomatik yenilenir/i, /iptal/i, /Abonelikler/i, /tek seferliktir,\s*yenilenmez/i] },
  { dir: "values-in", must: [/diperpanjang otomatis/i, /dibatalkan/i, /Langganan/i, /sekali bayar/i] },
  { dir: "values-pt-rBR", must: [/renovam automaticamente/i, /cancelamento/i, /Assinaturas/i, /compra única/i] },
  { dir: "values-es", must: [/renuevan automáticamente/i, /cancelación/i, /Suscripciones/i, /pago único/i] },
];

let androidOk = true;
for (const r of ANDROID_BILLING_RULES) {
  const p = join(root, "app", "src", "main", "res", r.dir, "strings.xml");
  if (!existsSync(p)) {
    fail("FPSPAL_6502_PLAY_AUTO_RENEW", `Missing ${r.dir}/strings.xml`);
    androidOk = false;
    continue;
  }
  const xml = readFileSync(p, "utf8");
  const m = xml.match(/<string name="elite_play_billing_note">([\s\S]*?)<\/string>/);
  const note = m ? m[1] : "";
  for (const re of r.must) {
    if (!re.test(note)) {
      fail("FPSPAL_6502_PLAY_AUTO_RENEW", `${r.dir}/strings.xml elite_play_billing_note failed ${re}`);
      androidOk = false;
    }
  }
}
if (androidOk) {
  pass("FPSPAL_6502_PLAY_AUTO_RENEW", "5 Android locales disclose Play auto-renewal, cancellation path, and non-renewing Lifetime.");
}

// 2. iOS SwiftUI EliteClubView + 5-language IosStrings.swift
const swiftViewPath = join(root, "ios", "FpsPalApp", "EliteClubView.swift");
const iosStringsPath = join(root, "ios", "Packages", "FpsPalCore", "Sources", "FpsPalCore", "IosStrings.swift");
const swiftView = existsSync(swiftViewPath) ? readFileSync(swiftViewPath, "utf8") : "";
const iosStrings = existsSync(iosStringsPath) ? readFileSync(iosStringsPath, "utf8") : "";
let iosOk = true;

if (/Auto-renewable via Apple App Store|One-time purchase|Monthly Elite Pro|3-Month Season Pass|Lifetime Elite Pro|lang == "tr"/.test(swiftView)) {
  fail("FPSPAL_IOS_PAYWALL_L10N", "Hardcoded English/TR-only billing or planTitle string found in EliteClubView.swift");
  iosOk = false;
}
for (const reqKey of ["elite_plan_sub_note", "elite_plan_lifetime_note", "elite_plan_monthly", "elite_plan_season3m", "elite_plan_lifetime"]) {
  if (!swiftView.includes(`"${reqKey}"`)) {
    fail("FPSPAL_IOS_PAYWALL_L10N", `EliteClubView.swift does not reference L10n key ${reqKey}`);
    iosOk = false;
  }
}
for (const key of ["elite_plan_sub_note", "elite_plan_lifetime_note", "elite_legal_note", "elite_plan_monthly", "elite_plan_season3m", "elite_plan_lifetime"]) {
  const occurrences = (iosStrings.match(new RegExp(`"${key}"\\s*:`, "g")) || []).length;
  if (occurrences !== 5) {
    fail("FPSPAL_IOS_PAYWALL_L10N", `IosStrings.swift key "${key}" found ${occurrences} times (expected 5 locales)`);
    iosOk = false;
  }
}
if (iosOk) {
  pass("FPSPAL_IOS_PAYWALL_L10N", "EliteClubView.swift and IosStrings.swift localized across all 5 languages.");
}

// 3. site/terms/index.html: EN + TR + Google Play + Apple + 6502 m.52 + 5651 developer name
const termsPath = join(root, "site", "terms", "index.html");
const termsHtml = existsSync(termsPath) ? readFileSync(termsPath, "utf8") : "";
const TERMS_CHECKS = [
  [/Google Play/i, "Google Play subscription terms"],
  [/Apple Standard EULA|stdeula/i, "Apple Standard EULA link"],
  [/lang="tr"/, "Turkish language section (lang=\"tr\")"],
  [/6502[\s\S]{0,80}(?:Art\.\s*52|m\.\s*52|52\.\s*madde)/i, "Law No. 6502 Art. 52 (Subscription Contracts) reference"],
  [/5651/, "Law No. 5651 provider identification reference"],
  [/Hüseyin Yalçın/, "Developer full legal name (Hüseyin Yalçın)"],
  [/otomatik olarak yenilenir/i, "Turkish auto-renewal clause"],
  [/tek seferlik satın alımdır/i, "Turkish non-renewing Lifetime clause"],
];
let termsOk = Boolean(termsHtml);
if (!termsHtml) fail("FPSPAL_TERMS_TR_AND_PLAY", "site/terms/index.html missing");
for (const [re, label] of TERMS_CHECKS) {
  if (!re.test(termsHtml)) {
    fail("FPSPAL_TERMS_TR_AND_PLAY", `site/terms/index.html missing ${label}`);
    termsOk = false;
  }
}
if (termsOk) {
  pass("FPSPAL_TERMS_TR_AND_PLAY", "site/terms/index.html covers EN+TR, Google Play, Apple EULA, 6502 m.52, and 5651 identification.");
}

// 4. docs/PRIVACY_POLICY.md + site/privacy/index.html: TR iOS/Apple parity + KVKK m.10/m.11
const privMdPath = join(root, "docs", "PRIVACY_POLICY.md");
const privHtmlPath = join(root, "site", "privacy", "index.html");
const privMd = existsSync(privMdPath) ? readFileSync(privMdPath, "utf8") : "";
const privHtml = existsSync(privHtmlPath) ? readFileSync(privHtmlPath, "utf8") : "";
const trSplit = privMd.split("## Türkçe")[1] || "";

const TR_PARITY_CHECKS = [
  [/iOS ve iPadOS/, "Turkish iOS/iPadOS platform scope"],
  [/Apple StoreKit 2/, "Turkish Apple StoreKit 2 billing disclosure"],
  [/Apple ile Giriş/, "Turkish Sign in with Apple disclosure"],
  [/\/auth\/revoke/, "Turkish Apple token revocation disclosure"],
  [/Apple Inc\./, "Turkish Apple Inc. service provider entry"],
];
let parityOk = Boolean(trSplit);
if (!trSplit) fail("FPSPAL_PRIVACY_TR_IOS_PARITY", "docs/PRIVACY_POLICY.md missing ## Türkçe section");
for (const [re, label] of TR_PARITY_CHECKS) {
  if (!re.test(trSplit)) {
    fail("FPSPAL_PRIVACY_TR_IOS_PARITY", `Turkish Privacy Policy missing ${label}`);
    parityOk = false;
  }
}
if (parityOk) {
  pass("FPSPAL_PRIVACY_TR_IOS_PARITY", "Turkish Privacy Policy has full Android + iOS/Apple parity.");
}

const KVKK_CHECKS = [
  [/6698 Sayılı KVKK Kapsamında Aydınlatma Metni/i, "KVKK Art. 10 heading"],
  [/Veri Sorumlusu[\s\S]{0,120}Hüseyin Yalçın/i, "KVKK Data Controller identification"],
  [/KVKK m\.\s*5\/2-c/i, "KVKK Art. 5/2-c contract legal basis"],
  [/KVKK m\.\s*5\/2-f/i, "KVKK Art. 5/2-f legitimate interest legal basis"],
  [/KVKK m\.\s*9/i, "KVKK Art. 9 cross-border transfer disclosure"],
  [/KVKK m\.\s*11/i, "KVKK Art. 11 data subject rights"],
  [/30 gün içinde/i, "KVKK 30-day response commitment"],
];
let kvkkOk = true;
for (const [re, label] of KVKK_CHECKS) {
  if (!re.test(trSplit)) {
    fail("FPSPAL_KVKK_M10_M11", `docs/PRIVACY_POLICY.md missing ${label}`);
    kvkkOk = false;
  }
  if (!re.test(privHtml)) {
    fail("FPSPAL_KVKK_M10_M11", `site/privacy/index.html out of sync: missing ${label}`);
    kvkkOk = false;
  }
}
if (kvkkOk) {
  pass("FPSPAL_KVKK_M10_M11", "KVKK Art. 10 & Art. 11 statutory disclosure verified in docs/PRIVACY_POLICY.md and site/privacy/index.html.");
}

// 5. Link hygiene & platform-matched SEO guide CTAs
if (/href="mailto:[^"]*\."/.test(privHtml) || /href="mailto:[^"]*\."/.test(termsHtml)) {
  fail("FPSPAL_SITE_HYGIENE", "Broken mailto: link with trailing period found in site/privacy/ or site/terms/");
} else {
  const appleGuidePath = join(root, "site", "guides", "apple-a18-pro-pubg-mobile", "index.html");
  const androidGuidePath = join(root, "site", "guides", "helio-g99-pubg-mobile", "index.html");
  const appleGuide = existsSync(appleGuidePath) ? readFileSync(appleGuidePath, "utf8") : "";
  const androidGuide = existsSync(androidGuidePath) ? readFileSync(androidGuidePath, "utf8") : "";
  if (!/iOS App Store/i.test(appleGuide) || /Try FpsPal on Your Android Phone/i.test(appleGuide)) {
    fail("FPSPAL_SITE_HYGIENE", "Apple Silicon SEO guide contains mismatched Android primary CTA");
  } else if (!/Google Play/i.test(androidGuide)) {
    fail("FPSPAL_SITE_HYGIENE", "Android SEO guide missing Google Play CTA");
  } else {
    pass("FPSPAL_SITE_HYGIENE", "Zero trailing-dot mailto links and platform-matched Android vs Apple Silicon SEO guide CTAs.");
  }
}

// 6. Paywall legal links & Play Billing obfuscatedAccountId account-binding
const paywallKtPath = join(root, "app", "src", "main", "kotlin", "com", "huseyindev", "framesafe", "ui", "components", "EliteUpgradeAndCelebration.kt");
const rootKtPath = join(root, "app", "src", "main", "kotlin", "com", "huseyindev", "framesafe", "ui", "FrameSafeRoot.kt");
const paywallKt = existsSync(paywallKtPath) ? readFileSync(paywallKtPath, "utf8") : "";
const rootKt = existsSync(rootKtPath) ? readFileSync(rootKtPath, "utf8") : "";
let paywallOk = true;
for (const key of ["settings_privacy_action", "settings_terms_action", "elite_manage_play_subs_action"]) {
  if (!paywallKt.includes(key)) {
    fail("FPSPAL_PAYWALL_AND_ACCOUNT_BINDING", `EliteUpgradeAndCelebration.kt missing ${key}`);
    paywallOk = false;
  }
}
if (!swiftView.includes(".manageSubscriptionsSheet")) {
  fail("FPSPAL_PAYWALL_AND_ACCOUNT_BINDING", "EliteClubView.swift missing .manageSubscriptionsSheet");
  paywallOk = false;
}
if (!/launchPurchase\([\s\S]{0,220}obfuscatedAccountId/.test(rootKt)) {
  fail("FPSPAL_PAYWALL_AND_ACCOUNT_BINDING", "FrameSafeRoot.kt does not pass obfuscatedAccountId into launchPurchase(...)");
  paywallOk = false;
}
if (paywallOk) {
  pass("FPSPAL_PAYWALL_AND_ACCOUNT_BINDING", "Android & iOS paywalls expose legal/manage-subscriptions links and Play Billing binds obfuscatedAccountId.");
}

if (errors) {
  console.error(`\n${errors} KVKK / 6502 / 5651 compliance check error(s).`);
  process.exit(1);
}
console.log("\nOK — All 6 strict 6502 / 5651 / KVKK / iOS-Android billing checks passed.");
