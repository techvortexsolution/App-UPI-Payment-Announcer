# CLAUDE.md

Read **[AGENTS.md](AGENTS.md)** first: it holds the architecture, the how-tos and the list of bugs that must not come back.
Product spec and history are in [docs/BUILD_SCRIPT.md](docs/BUILD_SCRIPT.md).

## Rules that matter most

- `SettingRow(...) { … }` — the trailing lambda is **onClick**. Keep `onClick` as the last parameter. Pass composable slots as `trailing = { }`.
- Open system screens, share sheets and the Play Store only through `Permissions.start(...)`: no `FLAG_ACTIVITY_NEW_TASK` from an Activity, and it is debounced.
- Navigate with `go()` / `back()` in `ui/nav/AppNav.kt`, never `nav.navigate` or `popBackStack` directly from screens.
- Money is `Long` paise. Format with `Money.format`.
- No INTERNET permission, no analytics or ads SDKs, no paywall. Everything is free and offline.
- Start `SoundboxService` (always-on mode, needed for Android 17 background audio) only while the UI is visible.
- `minSdk` 26: guard newer APIs. `./gradlew :app:lintDebug` must have 0 errors.

## Commands

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
