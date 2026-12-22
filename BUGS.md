# SpotLight Bug Log (`BUGS.md`)

## BUG-001 — Crash on launch: `DecorView.setBackgroundBlurRadius` NPE
- **Status:** Fixed (pending review + device re-verify)
- **Symptom:** App launched and immediately exited on `4HGITSDAUC6HBU5X` (`model:2606FRT34I`) with:
  `java.lang.NullPointerException: Attempt to invoke virtual method 'void com.android.internal.policy.DecorView.setBackgroundBlurRadius(int)' on a null object reference` at `PhoneWindow.setBackgroundBlurRadius(PhoneWindow.java:1690)` called from `SpotlightActivity.onCreate(SpotlightActivity.kt:42)`.
- **Root cause:** `window.setBackgroundBlurRadius(...)` was called before `setContent { ... }` installed `PhoneWindow.mDecor`.
- **Fix:** Moved `window.addFlags(FLAG_BLUR_BEHIND)`, `window.setBackgroundBlurRadius(...)`, and `blurBehindRadius` to run **after** `setContent { ... }` (explicitly touching `window.decorView` first), guarded with `try/catch` falling back to `crossWindowBlurEnabled = false`.
- **Must-not-break invariant:** Never call `window.setBackgroundBlurRadius(...)` before `setContent { ... }` / `window.decorView` is installed; always fall back to `crossWindowBlurEnabled = false` on failure.
