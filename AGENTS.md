# Sizzle Stack - Repository AGENTS.md

All workspace rules in [../../AGENTS.md](../../AGENTS.md) and [../AGENTS.md](../AGENTS.md) apply here.

## Identity & Architecture
- **Title:** Sizzle Stack (original 16-bit arcade diner BurgerTime spiritual successor; zero Data East / BurgerTime trademarks or copied stage maps)
- **Package ID:** `com.happypuppy.sizzlestack` (`cicd/apps.json` alias: `sizzlestack`)
- **Modules:**
  - `:core` (`java-library` + Kotlin JVM 11, zero `android.*` imports, future `:ios` ready)
    - `sim/`: **Pure Kotlin ONLY** (zero `com.badlogic.gdx.*` or `android.*` imports)
    - `ui/`: Option A HUD, modals, virtual controls, startup splash controller
    - `render/`: Allocation-free `SpriteBatch` + `ShapeRenderer` renderer and texture holder
    - `audio/`: Cooldown-throttled SFX, toggleable BGM, haptics
  - `:app` (Android JVM 17, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, zero `INTERNET` permission)

## Build & Verify
```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
```
- Target `-s emulator-5564` (`Pixel_10`, `emu64a16k`); use `-read-only` on parallel ports if `5564` is busy.
- Verify `lib/arm64-v8a/*.so` 16 KB ELF alignment via `llvm-objdump -p` and `BUNDLE-METADATA/com.android.tools/r8.json` `< 15%` `noOptimizationPercentage` and `noShrinkingPercentage`.
- Re-enable `GL_BLEND` after `SpriteBatch.end()` before blended `ShapeRenderer` draws; dispose every GPU/audio asset in `dispose()`.

## Agent Execution
Follow [../AGENTS.md](../AGENTS.md) (`games/AGENTS.md`) Section 6 for subagents, Rex panes, one-at-a-time prompting, and UI icon-over-text rules.
