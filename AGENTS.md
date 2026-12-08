# AGENTS.md — PayVani (UPI Payment Announcer)

This is the single source of truth for **AI coding tools and new developers**. Read it before changing code.
(`CLAUDE.md` points here. Product spec and history: `docs/BUILD_SCRIPT.md`. Overview: `README.md`.)

---

## 1. What the app does

PayVani turns an Android phone into a **UPI soundbox**:

1. A `NotificationListenerService` sees notifications from an allow-list of UPI apps.
2. A pure-Kotlin parser extracts "money received" events.
3. The event is stored in SQLite and spoken aloud with TextToSpeech, after an optional synthesised chime.

| Property | Value |
|---|---|
| Package | `com.vortex.upipaymentannouncer` (brand name "PayVani" lives in `strings.xml` → `app_name`) |
| Network | **No INTERNET permission.** Everything stays on the device. Never add networking, analytics, ads or crash SDKs without an explicit product decision. |
| Price | **Everything is free.** No coins, no IAP, no paywall. The Store only switches themes, chimes, voices and styles. |
| SDK levels | minSdk **26**, targetSdk / compileSdk **37** (Android 17) |
| Toolchain | Kotlin 2.2 (built into AGP 9.4), Jetpack Compose (BOM 2026.02), Material 3, Gradle 9.6 |
| Not used | Hilt, Room, KSP, kapt, WorkManager. Keep it that way unless asked. |

## 2. Build, test, run

```bash
./gradlew :app:testDebugUnitTest      # PaymentParser unit tests (pure JVM, fast)
./gradlew :app:assembleDebug          # APK → app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:lintDebug              # must report 0 errors (it caught a real API-29 crash once)
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.vortex.upipaymentannouncer/.MainActivity
```

Testing without real money: Settings → Data → **Add a demo payment** (or Home → "Try a demo payment", or Health check → "Run end-to-end test"). This sends a fake notification from the package `payvani.demo` through the *whole* pipeline.

Testing Android 17 audio hardening on a 17 device: `adb shell cmd audio set-enable-hardening enable|throw|disable`.

## 3. Architecture (manual DI, no frameworks)

```
PayVaniApp (Application) ── AppGraph (process singletons, PayVaniApp.graph)
   ├─ settings : SettingsRepository   SharedPreferences "payvani_settings" → StateFlow<AppSettings>
   ├─ payments : PaymentRepository    SQLite (PaymentDb) + in-memory StateFlow<List<Payment>>
   ├─ announcer: Announcer            TTS + ChimePlayer, one worker thread "payvani-voice"
   └─ processor: PaymentProcessor     parse → dedupe → store → announce → refresh widget/notification

PaymentListenerService (system-bound) ──worker thread "payvani-listener"──► processor.onNotification()
SoundboxService (mediaPlayback FGS)   "always-on" mode: lets audio play in background on Android 17+
AnnounceTileService (Quick Settings)  mute toggle
TodayWidgetProvider (RemoteViews)     today's total widget
Alarms / DailySummaryReceiver / BootReceiver   daily summary (inexact alarm), reschedule after reboot/update
MainActivity → AppRoot (ui/nav/AppNav.kt) → NavHost: splash → onboarding → setup → main (5 tabs) + detail screens
```

### Source map (`app/src/main/java/com/vortex/upipaymentannouncer/`)

| Path | Responsibility |
|---|---|
| `PayVaniApp.kt` | Builds `AppGraph`, creates notification channels, schedules the daily summary |
| `MainActivity.kt` | Splash API, edge-to-edge, `onResume`: rebind listener, `SoundboxService.sync`, refresh widget |
| `data/Payment.kt` | Model. **Amounts are `Long` paise.** Never use Double for money |
| `data/PaymentDb.kt` | `SQLiteOpenHelper`, table `payments`. `onUpgrade` is a no-op, so bump the version with a migration if the schema changes |
| `data/PaymentRepository.kt` | Lazy synchronous first load (`ensureLoaded`), `add` (sync, used by the listener), `isDuplicate`, CSV export with formula-injection guard |
| `data/SettingsRepository.kt` | `AppSettings` data class + load/save. `NEEDS_ALWAYS_ON` = `SDK_INT >= 37` |
| `data/Catalog.kt` | Themes (10), chimes (8), voices (5), styles (4). No prices |
| `engine/UpiApps.kt` | Package allow-list (18 apps) + `DEMO_PKG` |
| `engine/PaymentParser.kt` | Pure Kotlin. Credit keywords, reject list (debit/request/cashback/offer), Indian number formats, sender extraction. **Unit-tested** |
| `engine/Phrases.kt` | 12 languages, spoken templates, lakh/crore words |
| `engine/Announcer.kt` | Audio focus → optional volume boost → chime → TTS × repeat → restore. Self-heals a dead TTS engine |
| `engine/ChimePlayer.kt` | PCM synthesis with `AudioTrack` (no audio assets) |
| `service/PaymentProcessor.kt` | Business rules: disabled apps, dedupe (45 s memory + persistent), quiet hours, min amount, stale (>10 min) = save silently, big-amount alert, daily target |
| `service/PaymentListenerService.kt` | Copies notification fields on the callback, then processes on a worker thread |
| `service/SoundboxService.kt` | Always-on foreground service + `SoundboxActionReceiver` (Mute/Unmute action) |
| `service/Notifications.kt` | Channels: daily summary, daily target, soundbox status. "Tap to resume" notification after reboot |
| `service/Health.kt` | Listener heartbeat (`connected` StateFlow, last-event timestamps) |
| `util/Permissions.kt` | Permission checks + **the only way to open system screens** (`start`) + `findActivity()` |
| `util/OemHelper.kt` | Autostart screens for Xiaomi, Oppo/Realme/OnePlus, Vivo, Samsung, Huawei |
| `util/QrGen.kt`, `util/Share.kt`, `util/Money.kt`, `util/Dates.kt` | Helpers |
| `ui/theme/Theme.kt` | `PayVaniTheme(themeId, darkMode)`, `LocalBrand`, system-bar icon colour, `SystemBarIcons()` |
| `ui/components/Components.kt` | Shared composables: cards, `SettingRow`, `SettingSwitch`, `SettingSlider`, charts |
| `ui/nav/AppNav.kt` | Routes, guarded `go()`/`back()`, max content width |
| `ui/screens/*` | One file per screen |
| `assets/legal/terms.html`, `privacy.html` | Legal pages themed at runtime with `{{TOKENS}}` |

## 4. Rules and pitfalls — read before editing

These are bugs that actually shipped once. Don't reintroduce them.

1. **`SettingRow(...) { }` — the trailing lambda is `onClick`.**
   - `onClick` is deliberately the *last* parameter. Earlier, the last parameter was a `@Composable` slot, so `SettingRow(...) { share() }` ran `share()` during composition. Opening the Settings tab then fired the share sheet, Play Store and system settings.
   - Never add a parameter after `onClick`.
   - For a composable trailing slot, use the named `trailing = { }` argument.
2. **Open system screens only through `Permissions.start(ctx, primary, fallback)`.**
   - Never use `FLAG_ACTIVITY_NEW_TASK` from an Activity. NEW_TASK put the Settings page into the Settings app's existing task, so users had to press Back through 2–3 stale Settings screens. `start()` launches from the Activity (found with `Context.findActivity()`) and debounces double-taps for 1.2 s.
   - This also applies to share sheets (`Share`), the Play Store, mailto and OEM autostart screens.
3. **Navigation goes through `go()` / `back()` in `AppNav.kt`.**
   - Both ignore taps while a transition runs, i.e. when the current entry is not RESUMED. A double-tap on Back once popped `main` and left a blank screen.
   - Flow navigation (splash → onboarding → setup → main) passes `force = true`.
4. **Money is `Long` paise end to end.** Format only with `Money.format`.
5. **Never do blocking work on the main thread in the listener.**
   - `onNotificationPosted` copies the fields it needs, then hands off to the `payvani-listener` executor.
   - `PaymentProcessor.onNotification` is `@Synchronized`.
6. **Do not store or log non-payment notifications.**
   - Unknown packages return immediately.
   - `rawText` is truncated to 300 chars and only kept for parsed payments.
7. **Always-on / Android 17 background audio** (see §6). Start `SoundboxService` only while the UI is visible: `MainActivity.onResume`, a user toggle, or a notification tap. Never start it from a receiver or the listener.
8. **Theme colours.**
   - Use `MaterialTheme.colorScheme.*` and `LocalBrand.current` (`gradient`, `success`, `warning`, `danger`, `star`). Never hard-code purple.
   - If a component looks default-purple, the theme is missing a role. `secondaryContainer` was the culprit once.
   - Full-bleed screens with their own background (splash, white QR) call `SystemBarIcons(darkIcons = …)`.
9. **Text in fixed-width places:** use `maxLines = 1` together with `overflow = TextOverflow.Ellipsis`. Without the overflow it silently clips, as happened to the Home "Last:" line. Tab labels need `softWrap = false`.
10. **Sliders:** `SettingSlider` keeps local state and saves in `onValueChangeFinished`. Don't write prefs on every drag frame.
11. **API guards:** `minSdk` is 26. Wrap newer APIs with `Build.VERSION.SDK_INT` checks. `Tile.subtitle` (API 29) crashed Android 8–9 until lint caught it. Run `lintDebug`.
12. **Legal WebView:** JavaScript, file access and content access stay disabled. Links open outside through `Permissions.start`. The view is destroyed in `onRelease`.
13. **No skip button on onboarding** (product requirement). Back goes to the previous page.
14. **Play policy wording:**
    - Show UPI app names as plain text only, with no logos.
    - Keep the "not affiliated with NPCI / Google Pay / PhonePe / Paytm / any bank" line.
    - Keep the prominent disclosure on the Setup screen before notification access.

## 5. How to…

### Add a UPI app
1. Add `UpiApp(pkg, name, short, color)` to `engine/UpiApps.kt`.
2. Add `<package android:name="…"/>` to `<queries>` in `AndroidManifest.xml`. This is only needed for the "Installed" badge in Payment apps.
3. If its notification wording is new, extend `PaymentParser` (CREDIT / REJECT lists or sender regexes) and **add a unit test** in `app/src/test/.../PaymentParserTest.kt`.

### Add an announcement language
1. Add a `Lang(...)` entry in `engine/Phrases.kt`: code, label, native name, `Locale`, and all templates. Placeholders: `{amt}`, `{from}`, `{app}`, `{n}`.
2. If the language has its own number words, extend `spokenAmount`. Otherwise digits are spoken by the TTS locale.
3. The language appears automatically in Setup and in Settings → Language.

### Add a theme / chime / voice / style
- **Theme:** add a `ThemeSpec` in `data/Catalog.kt` (`primary`, `secondary`, `tertiary`, `gradient`, `forceDark`). The Store, Settings picker, legal pages and widget accent pick it up.
- **Chime:** add a `ChimeSpec` in `Catalog.kt` and a matching `"id" -> Buf(ms).apply { tone(...) }` branch in `ChimePlayer.build`.
- **Voice:** add a `VoiceSpec(id, name, rate, pitch, description)`.
- **Style:** add a `StyleSpec` and handle the id in `Phrases.payment(...)`.
- If you change the totals, update the hard-coded "10 themes · 8 chimes" text on `OnboardingScreen` page 4. `StoreScreen.FreeBanner` computes its counts from `Catalog`.

### Add a setting
1. Add the field with its default to `AppSettings`, then add a line to `load()` **and** to `save()` in `SettingsRepository`.
2. Read it with `settings.current` (non-UI) or `g.settings.state.collectAsStateWithLifecycle()` (UI).
3. Write it with `g.settings.update { it.copy(...) }`.
4. Add the UI in `SettingsScreen.kt` with `SettingRow` / `SettingSwitch` / `SettingSlider`. Remember rule 1.

### Add a screen
1. Create `ui/screens/FooScreen.kt` with `@Composable fun FooScreen(onBack: () -> Unit)`. Use `PvTopBar(title, onBack)`.
2. Add a route in `Routes` and a `composable(...)` in `AppRoot`, wired to `::back`.
3. Navigate with `go(Routes.FOO)`.

### Change the legal pages
- Edit `app/src/main/assets/legal/*.html`.
- Available tokens: `{{BG}} {{SURFACE}} {{TEXT}} {{MUTED}} {{PRIMARY}} {{PRIMARY_SOFT}} {{OUTLINE}} {{G1}} {{G2}} {{SCHEME}} {{APP_NAME}} {{VERSION}}`.
- No JavaScript (it is disabled).

### Fill in support e-mail
Set `SUPPORT_EMAIL` in `ui/screens/SettingsScreen.kt`. The "Contact support" row stays hidden while it is blank.

## 6. Android 17 (API 37) compatibility — what was done and why

| Android 17 change | Effect on PayVani | What we do |
|---|---|---|
| **Background audio hardening** (all apps on Android 17; stricter when targeting 37). A non-visible app may only play audio, request audio focus or change volume if it runs a foreground service. Apps targeting 37 also need that service to have *while-in-use* capability. Otherwise playback is silenced, `requestAudioFocus` returns FAILED, and volume calls are ignored, all without an error. | Payment announcements happen while the app is in the background, so they would go silent. | **Always-on soundbox** (`SoundboxService`, `foregroundServiceType="mediaPlayback"`, permissions `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK`). On by default on API 37+, optional below. Started only from the foreground (MainActivity.onResume, setup completion, Settings/Health/Home toggles) so it gets while-in-use. After a reboot or update, `BootReceiver` posts a "Tap to turn on" notification whose `PendingIntent.getForegroundService` starts it with WIU, because a mediaPlayback FGS can't start from BOOT_COMPLETED. Health check shows a "Background audio" row; Home shows a banner on 17+ if it is off. |
| Large screens: apps targeting 37 can't opt out of resizability or orientation on sw ≥ 600 dp. | We never locked orientation, but content stretched on tablets. | `AppRoot` centres content at `MAX_CONTENT_WIDTH` (720 dp). Screens use scrolling layouts. |
| RemoteViews memory limit for target 37 (bitmap budget). | The widget uses no bitmaps. | Nothing needed. Keep the widget bitmap-free or within `6 × w × h` bytes. |
| Predictive back. | — | `android:enableOnBackInvokedCallback="true"`. Compose `BackHandler` is used for in-screen back (tabs → Home, onboarding pages, full-screen QR). |
| Edge-to-edge (enforced since 15/16). | — | `enableEdgeToEdge()`, insets padding everywhere, bar-icon colour follows the app theme. |
| Static-final reflection, ECH, local-network permission, SMS OTP delay, keystore limits. | Not used. | Nothing. |

**Play Console:**
- Declare the `mediaPlayback` foreground service type with a short video: the app speaks payment amounts aloud while in the background.
- Data safety: no data collected or shared.
- Financial features: none (the app processes no payments).

## 7. Testing checklist (manual)

1. Fresh install: splash → 4 onboarding pages (no skip; Back goes to the previous page) → Setup (Continue stays disabled until notification access is on) → Home.
2. Settings → Notification access → system page opens **once**; one Back returns to PayVani. Repeat with the Settings app already open in Recents.
3. Settings → Always-on soundbox ON → status notification appears. `adb shell dumpsys activity services com.vortex.upipaymentannouncer` shows `isForeground=true types=0x00000002`. Its Mute action toggles announcements.
4. Demo payment → chime + voice; Home total, widget and status notification update.
5. Switch to Midnight or Carbon (always-dark) on a light-mode phone → status-bar icons stay visible.
6. Terms / Privacy open themed; links open outside the app.
7. Shop QR → enter a UPI ID → "Show to customer" → screen stays on; Back closes full screen first.
8. `./gradlew :app:testDebugUnitTest :app:lintDebug` → green.

## 8. Conventions

- Kotlin, 4-space indent, trailing commas, no wildcard imports.
- Short, purposeful KDoc on classes and non-obvious functions: explain **why**, not what.
- UI strings are inline English in Compose for now (only `app_name` and service labels live in `strings.xml`). If you localise the UI, move them to resources in one pass.
- Keep files focused. One screen per file in `ui/screens/`. Shared pieces go in `Components.kt`.
- Don't add libraries casually. The app has a deliberately small dependency set (see `gradle/libs.versions.toml`).
