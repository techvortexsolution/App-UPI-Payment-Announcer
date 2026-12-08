# PayVani — UPI Payment Announcer & Soundbox

**PayVani** ("Vani" means voice) turns any Android phone into a free UPI soundbox. When a customer pays you on Google Pay, PhonePe, Paytm, BHIM or 14 other UPI apps, PayVani speaks the amount aloud, in one of 12 Indian languages.

- **100% offline:** the app has no INTERNET permission, so payment data never leaves the phone.
- **Free:** no ads, no coins, no ₹1-trial UPI AutoPay.
- **Reliable:** a Health check finds silent failures and offers one-tap fixes. An always-on mode keeps announcements working on Android 17+.
- **Yours:** 10 themes, 8 chimes, 5 voices and 4 announcement styles, all free.

| Area | Value |
|---|---|
| Package | `com.vortex.upipaymentannouncer` |
| Version | 1.1 (build 2) |
| Android | min 8.0 (API 26), target Android 17 (API 37) |
| Stack | Kotlin · Jetpack Compose · Material 3 |

## Features

| Area | What you get |
|---|---|
| Announcing | Notification-listener based detection with an allow-list of 18 UPI apps. Smart parser for Indian number formats (₹1,00,000.50). Rejects debits, requests and cashback. De-duplication. Chime + TTS, repeat ×1–3, volume boost, speed, quiet hours, minimum amount, big-payment alert, "say today's total" |
| Home | Today's collection with count-up, daily-target ring, live status, quick actions (speak total, test, Shop QR, Health check), recent payments |
| History | Search, filters (Today / Week / Month / Favourites), day groups, notes, favourites, replay voice, delete, CSV export |
| Insights | KPIs, 7-day bars, hour-of-day chart, app donut, top senders (Canvas, no chart library) |
| Store | Themes, chimes, voices and styles. Preview, then tap to apply. Everything free |
| Settings | Theme and dark mode, announcement options, voice and sound, smart rules, daily summary, permissions and reliability (incl. **Always-on soundbox**), data, Privacy Policy, Terms & Conditions, Help, version |
| Extras | Home-screen widget, Quick Settings mute tile, daily summary notification, Shop UPI QR (full-screen customer mode), themed legal pages (HTML in `assets/legal/`) |

## Build

```bash
./gradlew :app:testDebugUnitTest   # parser unit tests
./gradlew :app:lintDebug           # 0 errors expected
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

You need Android Studio (or the command-line SDK) with SDK platform 37 and JDK 17+.

## Project layout

```
app/src/main/java/com/vortex/upipaymentannouncer/
  data/      models, SQLite, settings, catalog (themes/chimes/voices/styles)
  engine/    UPI app list, payment parser, phrases (12 languages), TTS announcer, chime synth
  service/   notification listener, processor, always-on soundbox service, widget, tile, alarms, notifications
  ui/        theme, shared components, navigation, screens
  util/      permissions & system screens, OEM autostart, QR, share, money, dates
app/src/main/assets/legal/   terms.html, privacy.html (themed at runtime)
app/src/test/                PaymentParserTest (23 cases)
docs/BUILD_SCRIPT.md         product spec, market analysis, change log
docs/store/                  Play Store icon (512 px)
```

## Docs

| File | For |
|---|---|
| [AGENTS.md](AGENTS.md) | **Developers and AI coding tools:** architecture, rules, pitfalls, how to add apps/languages/themes/settings/screens, Android 17 notes, test checklist |
| [CLAUDE.md](CLAUDE.md) | Short pointer + top rules for Claude Code |
| [docs/BUILD_SCRIPT.md](docs/BUILD_SCRIPT.md) | Product spec and change log |

## Before publishing

- Set `SUPPORT_EMAIL` in `ui/screens/SettingsScreen.kt`; the Contact row appears automatically.
- Set up release signing and bump `versionCode` / `versionName` in `app/build.gradle.kts`.
- Play Console:
  - Data safety: no data collected or shared.
  - Financial features: none.
  - Foreground service type **mediaPlayback**: declare it with a short video of a payment being announced while the app is in the background.
  - Explain notification-listener use (the prominent disclosure is on the Setup screen).
- Keep the disclaimer: *PayVani is not affiliated with NPCI, Google Pay, PhonePe, Paytm or any bank.*

## Changelog

### 1.1 (build 2): polish + Android 17
- **Fixed: opening a permission screen showed 2–3 screens.**
  - System screens opened with `FLAG_ACTIVITY_NEW_TASK` and landed on top of the Settings app's old back stack.
  - They now open inside PayVani's task, so one Back returns to PayVani. Double-taps are ignored.
- **Android 17 (API 37):** always-on soundbox (mediaPlayback foreground service), so announcements aren't silenced by background-audio hardening. It comes with:
  - a "tap to turn on" notification after reboot or update;
  - a Health check row;
  - a Home banner;
  - a Settings toggle with Mute/Unmute in its notification.
- **Android 17 large screens and predictive back:** content is centred at a readable max width, and predictive back is enabled.
- **Reliability**
  - Listener work moved off the main thread.
  - Persistent duplicate check catches re-posted notifications after a restart.
  - Notifications older than 10 minutes are saved but not announced.
  - The TTS engine re-initialises itself if it dies.
  - The payment cache loads synchronously on first use, so totals are correct right after a cold start.
- **Navigation:** a double-tap on Back no longer blanks the app, and screens can't be stacked twice.
- **UI**
  - Status-bar icons follow the app theme (fixes invisible icons on Midnight and Carbon).
  - Store tab labels no longer wrap.
  - The Home "Last payment" line shows the time and ellipsizes the name.
  - The speed slider saves on release.
  - Onboarding Back goes to the previous page.
  - Returning users get a shorter splash.
- **Shop QR:** keyboard-aware layout; full-screen mode keeps the screen on and Back closes it; amount input is validated; the UPI ID is saved on exit.
- **Notifications permission:** if it was permanently denied, "Allow" now opens the app's notification settings.
- **Legal pages:** links open outside the app; the WebView is cleaned up.
- **CSV export:** guarded against spreadsheet formula injection.
- **Crash fix:** the Quick Settings tile no longer crashes Android 8–9 (`Tile.subtitle` is API 29+).

### 1.0 (build 1)
- First complete build: onboarding, setup, Home / History / Insights / Store / Settings, widget, tile, QR, Health check, themed legal pages, 12 languages. The Store is all free.
