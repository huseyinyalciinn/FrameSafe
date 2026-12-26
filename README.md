# FpsPal — Hardware-Aware In-Game Settings & Thermal Cockpit for Android (`v0.8.0`) & iOS/iPadOS (`v1.0.0`)

[Live Website (6 Languages)](https://huseyinyalciinn.github.io/FrameSafe/) · [Privacy Policy](https://huseyinyalciinn.github.io/FrameSafe/privacy/) · [PC Companion (`/beast/`)](https://huseyinyalciinn.github.io/FrameSafe/beast/) · [License (MIT Core)](LICENSE) · [Trademark](TRADEMARK.md)

**FpsPal** reads your Android phone's real hardware (chipset / SoC, GPU, RAM, display refresh rate, and live battery temperature) and gives you a step-by-step checklist of which options to pick inside your game's own settings menu — so long matches stay cooler, smoother, and steadier without touching game files.

---

## Join the Google Play Closed Test (2 Quick Steps · `~1.6 MB`)

1. **Step 1 — Join the Google Group first** (use the same Gmail account open in Google Play Store):  
   https://groups.google.com/g/framesafe-testers/about
2. **Step 2 — Become a tester & install from Google Play:**  
   https://play.google.com/apps/testing/com.huseyindev.framesafe

> **Tip:** If Google Play says *"Item not found"*, tap your profile photo in the top-right corner of Google Play Store and switch to the Gmail account you used in Step 1.

---

![FpsPal Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

| Game Dock & Profiles | 3 Comfort Modes & Checklist | Device Health & Thermal View |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01_games.png" alt="FpsPal Games Screen" width="240" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02_recipe_modes.png" alt="FpsPal Comfort Modes" width="240" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06_device_health.png" alt="FpsPal Device Health" width="240" /> |

---

## What FpsPal Does

- **Live Hardware & Thermal Telemetry:** Reads brand, model, chipset (SoC), GPU (`EGL14`), RAM, display refresh rate, live battery temperature (240° OLED arc gauge), real-time `W/mA` power draw, and CPU core-cluster clocks with zero invasive permissions.
- **76 Chipsets (62 Android + 14 Apple Silicon) & 3 Comfort Modes:** Maps Snapdragon, Dimensity, Helio, Exynos, Tensor, Kirin, Unisoc, and Apple A12–A19 / M1–M4 chipsets (`S`–`D` tiers) to **Cool & Battery**, **Balanced Smooth**, or **Max Stable FPS** recipes using each game's own menu names.
- **13 Popular Games + Custom Game Picker:** Covers PUBG Mobile (`BGMI`, `VNG`), Call of Duty: Mobile (`Garena`, `VNG`), Mobile Legends: Bang Bang, Honor of Kings, Wuthering Waves, Standoff 2, Genshin Impact, Brawl Stars, League of Legends: Wild Rift, eFootball, Free Fire, Roblox, and EA SPORTS FC Mobile — plus any installed game via Android's `ACTION_PICK_ACTIVITY`.
- **Daily Match Cockpit:** Includes a pre-game heat & charging check, a `4×2` home-screen live temperature & quick-launch widget, a top-drawer mode-switching notification (zero screen overlays), and post-match thermal report cards with shareable OLED summaries.
- **Community Votes & 5-Second Feedback:** Anonymous per-chipset `"Runs Smooth / Ran Hot"` votes and in-app feedback without leaving the app.
- **5 UI Languages:** English, Türkçe, Bahasa Indonesia, Português (Brasil), and Español. Starts instantly without mandatory sign-up (optional Google sync available).

## What FpsPal Does NOT Do (Honest by Design)

- Never modifies game files, OBB data, or game memory.
- No root, no screen overlays, no ads, no trackers, and no advertising ID.
- Cannot raise physical hardware limits — it helps you pick settings that reduce overheating, sudden frame drops, and rapid battery drain.

---

## Build & Verify From Source

```bash
# Site, localization, typography, store metadata, legal & Worker tests (Node.js 22+)
node tools/check_strings_xml.mjs
node tools/check_ui_typography_budgets.mjs
node tools/check_store_metadata.mjs
node tools/check_ios_metadata.mjs
node tools/build_site.mjs --check
node tools/check_site.mjs
node tools/check_kvkk_6502.mjs
node --test backend/framesafe-worker/test/worker.test.mjs

# Android unit tests, release lint & C1 Play isolation gate (JDK 17 + Android SDK 36)
./gradlew testDebugUnitTest testReleaseUnitTest lintDebug lintRelease verifyPlayReleaseC1Isolation -PallowClosedTestPreview=false
```

---

## 🇹🇷 Türkçe Özet & Google Play Kapalı Test Katılımı

**FpsPal**, telefonunuzun işlemcisini (SoC), GPU'sunu, RAM'ini, ekran yenileme hızını ve anlık pil sıcaklığını okuyarak popüler mobil oyunlarda oyunun **kendi ayar menüsünde** hangi grafik ve FPS seçeneklerini seçmeniz gerektiğini adım adım gösteren, reklamsız ve açık kaynaklı bir Android rehberidir. Oyun dosyalarına, OBB'ye veya belleğe asla dokunmaz; root ve ekran üstü overlay gerektirmez.

**Google Play Kapalı Testine 2 Adımda Katılın (`~1.6 MB`):**
1. **Google Grubuna Katılın** *(Play Store'da açık olan Gmail hesabınızla "Gruba katıl" deyin)*: https://groups.google.com/g/framesafe-testers/about
2. **Test Kullanıcısı Olun ve Google Play'den İndirin:** https://play.google.com/apps/testing/com.huseyindev.framesafe

> **Not:** Google Play *"Öğe bulunamadı"* derse, Play Store sağ üstteki profil fotoğrafından 1. adımda gruba katıldığınız Gmail hesabını seçmeniz yeterlidir.

---

## Author & License

Developed by **Hüseyin Yalçın** — [Website](https://yalcinailesi.org.tr/huseyinyalcin/) · [GitHub](https://github.com/huseyinyalciinn) · [X (@Huseyinyallcin)](https://x.com/Huseyinyallcin)

Core source code is licensed under the [MIT License](LICENSE). The **FpsPal** brand name and visual assets are governed by [TRADEMARK.md](TRADEMARK.md). *(Internal repository and package identifier retain the original working slug `FrameSafe` / `com.huseyindev.framesafe`.)*
