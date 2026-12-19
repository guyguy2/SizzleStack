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

## Build & Test
```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
```

## License
Released under the [MIT](LICENSE) License. Copyright (c) 2026 guyguy2.
