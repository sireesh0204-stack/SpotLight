# AGENTS.md - SpotLight

> **Recommended model:** Single `Gemini 4 Neon (High)` default; fresh `Gemini 4 Hydrogen (Med)` chat for tiny edits; `Orchestrator (Neon)` only for 15+ step sweeps.

Follow `D:\PortfolioHub\AGENTS.md`, `D:\PortfolioHub\AI_WORKING_AGREEMENT.md`, and `D:\PortfolioHub\DEPLOYER.md` (plus `D:\PortfolioHub\WORKFLOW.md` for risky changes, reviews, or deploys).

## Project rules
- Stack: Kotlin + Jetpack Compose (Android 12+, minSdk 31, targetSdk 35)
- Read `BUGS.md` and `LOOPS.md` if present; create `BUGS.md` on the first real regression and `LOOPS.md` on the first release/review (1 short line per commit).
- Visual changes follow `harness/docs/UI_HARNESS.md` (tokens -> wireframe -> motion -> stateless UI -> gates).

## Project commands
Mirror these into `hub.registry.json` so `hub.bat status` can resume this project.

- Build: `.\gradlew.bat assembleDebug`
- Test: `.\gradlew.bat testDebugUnitTest`
- Run / device: `adb install -r app\build\outputs\apk\debug\app-debug.apk` (ask before installing on shared hardware per `DEPLOYER.md`)
