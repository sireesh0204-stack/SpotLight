<p align="center">
  <img src="assets/logo/aszsd_monogram.svg" alt="ASZSD Monogram" width="300" />
</p>

# SpotLight

> **Location**: `D:\PortfolioHub\SpotLight`
> **Stack**: Android App
> **Harness**: `harness/` (junction to Shared UI & Motion Harness)

---

## What this is

macOS-Spotlight-inspired instant Android search overlay built with Kotlin, Jetpack Compose, Android 12+ live 35% backdrop blur (`FLAG_BLUR_BEHIND`), and Android 13+ AGSL liquid-glass specular sheen. Launches straight into the soft keyboard via `ACTION_ASSIST` (Default Digital Assistant), launcher shortcut, or Quick Settings tile. Features zero-latency fuzzy app search, off-home frequent apps, lazy on-demand Files & Media search, offline Smart Inline Answers (currency ref, tip/bill split, math, units, world time), customizable AI/Search providers, 3 layouts (`Titanium Island`, `Thumb Deck`, `Top Classic`), and 6 hardware glass skins (`Titanium`, `Graphite`, `Bronze`, `Glacier`, `Forest`, `Sapphire`).

Design canvas: [SpotLight - Android Instant Search (Stitch)](https://stitch.google.com/projects/11799264549459257821)

## Build / test / run

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
# Ask before installing on a shared device per D:\PortfolioHub\DEPLOYER.md:
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Resume from another session

```powershell
D:\PortfolioHub\hub.bat status          # every project, live state + next action
D:\PortfolioHub\hub.bat post -Days 14   # what changed, for the LinkedIn post
```

The agent contract is `AGENTS.md`; task-to-skill routes live in `SKILLS.md` (add `BUGS.md` / `LOOPS.md` when regressions or releases start).
