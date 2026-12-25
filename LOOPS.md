# SpotLight Loop Log (`LOOPS.md`)

| Commit | Summary | Gate & Review |
| :--- | :--- | :--- |
| `029c22a` | Initial Android Compose build, 6 skins, 3 layouts, Spotlight icon, Opus fixes (`16/16` tests) | `gate: pass` \| `review: skipped (patched all Opus 5.5 findings and verified 16/16 tests, installing debug APK for phone smoke test)` |
| `40d3200` | Fix BUG-001 DecorView blur NPE after setContent (`16/16` tests) | `gate: pass` \| `review: done` (Claude Opus 5.5 PASS WITH FIXES, 0 blockers) |
| `c81223f` | Fix pill/orb alignment, add Default assistant button & Currency/World Clock/Calendar answers (`18/18` tests) | `gate: pass` \| `review: not required` |
| `7087ced` | Add home-only swipe gesture, live FX, fixed time/currency, torch/timers/contacts/colors/notes/clipboard (`19/19` tests) | `gate: pass` \| `review: not required` |
| `27d8564` | Fix bare/flexible timer & alarm presets, local quick notes, clipboard URL/phone-only default off, and HyperOS home-only swipe strip (`19/19` tests) | `gate: pass` \| `review: not required` |
| `cc59c64` | Keep overlay warm at 120Hz, cache apps & AGSL brushes, add GPU enter/exit spring, strip HyperOS launch transition (`19/19` tests) | `gate: pass` \| `review: not required` |
| `8e3cdee` | Remove Accessibility home-gesture service and Settings toggle for clean dock launch (`19/19` tests) | `gate: pass` \| `review: not required` |
| `4e4b5ee` | Auto-open single strong app match with 220ms debounce and Auto-open Settings toggle (`21/21` tests) | `gate: pass` \| `review: not required` |
| `0922024` | Enable R8 release minification, resource shrinking, and local keystore signing (`21/21` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `9d74d0f` | v0.1.1: largeHeap & RAM caches, two-phase app loader, fluid open transition, VoiceFlow-inspired Aurora grain skin (`21/21` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `a66c314` | v0.1.2: Warm Espresso Dot-Grid Blender 5.3 Cycles 3D default skin, 3D orbs/bar/emblem/backdrop, AGSL bevels, 3D press/open motion (`23/23` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `c0ee799` | v0.1.3: Revert Espresso 3D theme back to v0.1.1 Aurora liquid-glass style, keep 45fab27 icon (`23/23` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `c7bc610` | v0.1.4: Fix translucent launch animation, expand world time (California/50 US states/120+ nations/IANA), remove usage access & recommendations (`23/23` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `fa44445` | v0.1.5: NoDisplay trampoline & zero-anim overlay, 1x1 instant widget, iOS-style rubber-band overscroll (`24/24` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `fdae140` | v0.1.6: True WindowManager overlay service (TYPE_APPLICATION_OVERLAY), 1x1 & 4x1 instant widgets, remove NoDisplay white flash (`24/24` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `68b56dc` | v0.1.7: Solid opaque dark Aurora backdrop (#090C14) for clean native HyperOS 4 dock launch, remove SYSTEM_ALERT_WINDOW (`24/24` tests, signed release APK) | `gate: pass` \| `review: not required` |
| `fbc37c4` | Phase 2–4 UX & engine upgrade: 3-tier skins, 3-cloud obsidian Aurora shader, persistent search bar, frecency/acronym/typo search, smart cards & sticky settings (`34/34` tests, `0` Kotlin warnings, `lintVitalRelease` clean, signed release APK `2,046,155` B / `1.95 MiB`) | `gate: pass` \| `review: done (swarm QA + release verifier)` |
| `6b04c86` | v0.1.8: 10/10 polish release — 3-cloud obsidian Aurora shader, 3-tier skins & Glacier fix, ambient clock, persistent search slot, frecency/acronym/typo search, smart tools & sticky settings (`34/34` tests, `lintVitalRelease` clean, signed release APK `2,046,155` B / `1.951 MiB`) | `gate: pass` \| `review: done (swarm QA + release verifier)` |
| `60223dd` | v0.1.9: Fix standalone Google App launch (idle + query) and native Google Lens launch via googleapp://lens?lens_data=KAw (`34/34` tests, `lintVitalRelease` clean, signed release APK `2,047,127` B / `1.952 MiB`) | `gate: pass` \| `review: done (live emulator-5554 Google/Lens/Song/Voice verification)` |
