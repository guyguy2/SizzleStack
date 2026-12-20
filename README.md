# Sizzle Stack

An original 16-bit arcade diner platformer for Android built with **libGDX 1.14.2 + Kotlin** (`com.happypuppy.sizzlestack`).

Play as **Chef Benny** in the Sunbeam Chrome Diner: dash across steel-teal prep catwalks, climb brass ladders, stomp all 4 segments of stacked burger ingredients to drop them onto serving plates, trigger cascading multi-tier ride-downs, squash rogue diner snacks, and toss Cayenne Spice Puffs when cornered.

## Features
- **8 handcrafted original stages** looping across escalating **Shifts** (`Morning Grill` through `The Grand Stack`).
- **4 distinct enemy archetypes:** Salty Pretzel (chaser), Grumpy Chili (ladder ambusher), Cranky Onion (flanker), and Spicy Mustard (patrol, Stages 4+).
- **4-segment stepping, cascades, direct crushes, and 1-4 enemy ride-down bonus drops.**
- **Dual modes:** `DELUXE` (generous ladder snap, corner-turn assist, combo badges, spawn telegraphs) and `CLASSIC`.
- **Cohesive 16-bit arcade diner art & synthesized normalized audio** (16 SFX + toggleable swing-chiptune BGM).
- **Offline-first & privacy-friendly:** Zero `INTERNET` permission, zero tracking, zero ads.

## Architecture

```text
sizzle-stack/
├── core/                        # Pure Kotlin + libGDX shared module (future :ios ready)
│   ├── src/main/kotlin/.../     # sim/ (pure Kotlin), ui/, render/, audio/
│   └── src/test/kotlin/.../     # JVM unit tests (physics, AI, nav, lifecycle, stages)
├── app/                         # Android host (JVM 17, minSdk 26, targetSdk 36)
│   ├── src/main/assets/         # Sprites, fonts, normalized .wav SFX & BGM
│   ├── src/main/res/values-v35/ # API 35+ edge-to-edge theming
│   └── src/test/java/.../       # R8AndEdgeToEdgeGuardTest
├── scripts/                     # Audio & sprite asset helpers
├── docs/store-assets/           # Play listing copy, icons, active gameplay screenshots
└── screenshots/                 # Verified Pixel_10 captures
```

## Build, Test & Verify

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

Install and launch on `Pixel_10` (`-s emulator-5564`):

```bash
adb -s emulator-5564 install -r app/build/outputs/apk/release/app-release.apk
adb -s emulator-5564 shell am start -W -n com.happypuppy.sizzlestack/.AndroidLauncher
```

Build a release App Bundle (unsigned unless `keystore.properties` or `ANDROID_KEYSTORE_*` env vars are configured):

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:bundleRelease -PversionCode=1 -PversionName=1.0.0
```

## License
Released under the [MIT](LICENSE) License. Copyright (c) 2026 guyguy2.
