# PayVani — UPI Payment Announcer & Soundbox
## Single-Phase Build Script (analysis → spec → implementation)

> Working brand: **PayVani** ("Vani" = voice). One string resource (`app_name`) changes it.
> Package: `com.vortex.upipaymentannouncer` · Kotlin + Jetpack Compose + Material 3 · minSdk 26 · targetSdk 37 (Android 17)
>
> **Status:** v1.1 (build 2) is implemented. Developer and AI-tool guide: [`AGENTS.md`](../AGENTS.md). Change log: [`README.md`](../README.md#changelog).

---

## 0. Positioning

**"The free soundbox that never goes silent — and never auto-debits you."**

The two biggest pain points in this category are:

1. **Silent failures.** The app stops announcing in the background.
2. **₹1-trial UPI AutoPay subscriptions**, which turn into surprise ₹199–₹1,499 debits.

None of the top-5 apps answers both. PayVani answers them with:

- a reliability engine plus self-diagnosis;
- 100% on-device processing with **no INTERNET permission at all**;
- a **free Store** of themes, chimes, voices and styles instead of paywalls (everything free for now).

---

## 1. Reference app analysis (`com.trackmyphones.upipaymentannouncer` v3.18)

Captured on a Realme RMX5313 (Android 16, 720×1600). The APK was decoded with aapt2 and dexdump.

| Area | Finding |
|---|---|
| Stack | Native Kotlin + Compose, Firebase (Analytics, FCM, Crashlytics, Remote Config), AdMob, WorkManager |
| Core service | `NotificationMonitor` (NotificationListenerService) and the platform TTS engine |
| Permissions | POST_NOTIFICATIONS, FOREGROUND_SERVICE(_MEDIA_PLAYBACK), REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, WAKE_LOCK, INTERNET, AD_ID |
| Home | Title, the status line "ready to announce", a recent-payments list, and a bottom row of 5 coloured circles: History · Analytics · Share · Settings · Help |
| History | Today / This Week / This Month cards (₹ + count) and an "All payments" list. Favourites and notes per payment |
| Analytics | Amount and count cards per day, week and month; distribution by app and by sender; "Received by hour" chart |
| Settings | Read payment info, Announce payments, Daily summary, Missed-alert prompt, Battery optimisation, Max volume, Include sender, Short announcement, Shop name, TTS settings link, Language (English plus one regional: hi, kn, te, ta, bn, gu, mr, ml, pa, or, as, ur), App selection (Paytm, PhonePe, GPay, BHIM, Navi), Reset |
| Parsing | Regexes such as `^(.+?)\s+(?:has\s+)?sent\s+you\s+₹\s*([\d,]+…)` plus 10 regional GPay formats ("ne aapko", "Aapko … se", "theke", "nundi" …) |
| Phrases | e.g. "50 rupees received from Rahul", "50 रुपये Rahul से मिले" |
| Monetisation | Banner ads, and an interstitial on almost every back press. In testing these kept hijacking navigation |
| Weaknesses | Plain UI, ad overload, no themes, no QR, no widget, no daily target, no spoken totals, no self-diagnosis, no CSV export, only 5 apps |

## 2. Market summary (Play Store, Dec 2026)

| App | Installs | Rating | Model |
|---|---|---|---|
| AlertPay (Khatabook) | 1Cr+ | 4.4 | ₹1 trial → ₹199/mo AutoPay |
| Soundbox – UPI Mobile Alerts | 10M+ | 4.3 | ₹1 trial → ₹299–1,499 AutoPay |
| AlertBox | 50L+ | 4.4 | ₹1 trial → ₹299–399/mo |
| UPI Payment Announcer (reference) | 10L+ | 4.4 | Ads only |
| Aawaaz, AudioPay, Announce Pay, AlertOne, UPI Alert … | 1K–1L | 4.2–4.7 | Freemium / IAP |

**Top complaints across the category:**

- stops announcing in the background (OEM battery killers);
- late or duplicate announcements;
- amounts ≥ ₹1,000 mis-parsed (comma and lakh formats);
- missing apps (BharatPe, CRED, super.money, Amazon Pay);
- low volume;
- ad overload;
- privacy fear;
- AutoPay trial abuse.

**Unfilled gaps:**

- a free *and* reliable app;
- self-diagnosis of a silent state;
- spoken daily totals;
- spoof guard (verified source packages);
- per-app templates;
- delight features (themes and sounds).

**Policy guardrails:**

- Show a prominent disclosure before notification access.
- Use a package allowlist and never store non-payment notifications.
- No SMS permission.
- No Accessibility API.
- The listener is system-bound, so it needs no keep-alive service. The one exception is the optional **always-on soundbox** (a `mediaPlayback` foreground service), which Android 17 requires before audio can play from the background (see §3.5). It is declared in the Play Console with a video.
- Write UPI app names as plain text, with no logos, plus a "not affiliated" disclaimer.
- Financial-features declaration: "no financial features", because the app processes no payments.

---

## 3. Feature specification (all shipped in this single phase)

### 3.1 App shell

| # | Feature | Notes |
|---|---|---|
| S1 | **App icon** | Adaptive vector: soundbox speaker with a ₹ glyph and sound waves on a saffron→magenta gradient, plus a monochrome layer for themed icons. A 512 px Play icon PNG is in `docs/store/` |
| S2 | **Splash** | Android 12 SplashScreen API (brand background and icon), then an animated Compose splash: pulsing rings, logo and tagline (~1.4 s) |
| S3 | **Onboarding — no skip button** | 4 pages: Hear every payment → Works with 15+ UPI apps → 100% private, offline → Make it yours (themes, chimes and voices, all free). "Next" only; the last page is "Get started" |
| S4 | **Permission setup** | Prominent disclosure. (1) Notification access, required: Continue stays disabled until it is granted. (2) Post-notification permission (opens app notification settings if permanently denied). (3) Battery optimisation. (4) Language + test announcement. Finishing setup starts always-on mode where needed |
| S5 | **Bottom bar** | Home · History · Insights · Store · Settings |

### 3.2 Core engine

| # | Feature |
|---|---|
| E1 | `PaymentListenerService` (NotificationListenerService) with a package allowlist of 18 apps, user-selectable per app |
| E2 | `PaymentParser`: credit-only keywords, rejection of debit/request/cashback/offer text, Indian number formats (1,00,000.50), lakh-safe parsing, sender extraction in English, Hinglish and regional GPay formats |
| E3 | Dedup: same notification key, or same amount + source within 45 s |
| E4 | `Announcer`: TTS queue, audio focus with ducking, optional max-volume boost with restore, repeat ×1–3, speed and pitch, language with fallback |
| E5 | `ChimePlayer`: synthesised chimes (no audio assets): Soundbox Beep, Ka-Ching, Coin Drop, Temple Bell, Digital Ding, Tabla Tap, Silent |
| E6 | 12 announcement languages: English, Hinglish, Hindi, Marathi, Gujarati, Bengali, Tamil, Telugu, Kannada, Malayalam, Punjabi, Odia |
| E7 | Announcement styles: Classic, Short, Detailed (with app name), Shopkeeper (adds "Thank you, visit again") |
| E8 | Rules: minimum amount, big-amount special alert, quiet hours, "say today's total after each payment" |
| E9 | Reliability: `requestRebind` on app open, a listener heartbeat timestamp, and a Health Check screen with one-tap fixes (OEM autostart guide for Xiaomi, Oppo, Realme, Vivo, Samsung) |
| E10 | Always-on soundbox (`SoundboxService`, mediaPlayback FGS). Default on for Android 17+, optional below. Ongoing notification with today's total and Mute/Unmute. "Tap to turn on" notification after reboot or update |
| E11 | Robust pipeline: listener work on a worker thread; persistent dedupe (same app + amount + `Notification.when`); notifications older than 10 min saved silently; TTS self-heal |

### 3.3 Screens

| Screen | Content |
|---|---|
| **Home** | Gradient hero card: today's total (animated count-up), count, and a daily-target progress ring. Live "Listening" status pill, red with a "Fix" button if broken. Quick actions: Speak Today's Total · Test Alert · Shop QR · Health Check. Recent payments |
| **History** | Search, filter chips (All, Today, Week, Month, Favourites), grouped by day with day totals. Detail sheet with replay voice, favourite, note and delete. Export CSV (share sheet) |
| **Insights** | Period selector. KPI tiles (total, count, average, highest). 7-day bar chart, hour-of-day chart, donut by app, top senders. All drawn on Canvas with no chart library |
| **Store** | "Everything is free" banner. Tabs for Themes · Chimes · Voices · Styles. Preview, then tap to apply |
| **Settings** | Announcements, voice, rules, apps, appearance (theme and light/dark/system), reliability, data (export, reset), about (Terms, Privacy, Share, Rate, version) |
| **Legal** | Terms and Privacy open a new screen with a WebView that renders `assets/legal/*.html`, themed at runtime by injecting the current theme's colours into CSS variables |
| **Shop QR** | UPI ID + shop name, optional amount. Generates a `upi://pay` QR (ZXing core) and offers a full-screen customer-facing mode |
| **Health Check** | Checklist of notification access, listener connected, background audio (always-on), announcements, battery, app notifications, media volume, TTS language, and the last heartbeat. Each item has a Fix action |

### 3.4 Extras beyond the reference app

- Home-screen **widget** (today's total, count, last payment, listening state).
- **Quick Settings tile** to toggle announcements.
- **Daily summary** notification at a chosen time (AlarmManager; rescheduled on boot).
- **Daily target**, with a spoken celebration when it is reached.
- **Store catalogue** (all free for now; no coins, no paywall):

  | Item type | Count |
  |---|---|
  | Themes | 10 |
  | Chimes | 8 (including Silent) |
  | Voice presets | 5 |
  | Styles | 4 |

### 3.5 Android 17 (API 37) compatibility

| Change | Handling |
|---|---|
| Background audio hardening: playback, focus and volume are silenced for background apps without a while-in-use FGS | Always-on soundbox, started only while the UI is visible or from a notification tap (E10) |
| Large screens ignore orientation/resizability opt-outs | Content centred at a 720 dp max width; no orientation lock |
| Predictive back | `enableOnBackInvokedCallback="true"` + Compose `BackHandler` |
| RemoteViews memory limit | Widget is bitmap-free |

Full details: `AGENTS.md` §6.

### 3.6 Non-functional

- Network: no INTERNET permission. All data lives in local SQLite. One-tap reset.
- Notifications that are not payments are never stored.
- No ads in v1. A Play Billing "PayVani Pro" is a future option, never UPI AutoPay.

---

## 4. Architecture

```
app/src/main/java/com/vortex/upipaymentannouncer/
├── PayVaniApp.kt               Application: init repos, channels, alarms
├── MainActivity.kt             splash API + Compose host
├── data/
│   ├── Payment.kt              model (amount in paise)
│   ├── PaymentDb.kt            SQLiteOpenHelper
│   ├── PaymentRepository.kt    StateFlow cache + queries + CSV
│   ├── SettingsRepository.kt   SharedPreferences → StateFlow<AppSettings>
│   └── Catalog.kt              themes / chimes / voices / styles
├── engine/
│   ├── UpiApps.kt              supported packages
│   ├── PaymentParser.kt        pure Kotlin, unit-tested
│   ├── Phrases.kt              12-language templates
│   ├── Announcer.kt            TTS + audio focus + volume
│   └── ChimePlayer.kt          AudioTrack synthesis
├── service/
│   ├── SoundboxService.kt      always-on mediaPlayback FGS + Mute action receiver
│   ├── PaymentListenerService.kt
│   ├── PaymentProcessor.kt     parse → dedup → store → announce → widget
│   ├── Alarms.kt               DailySummaryReceiver + BootReceiver
│   ├── Notifications.kt / Health.kt
│   ├── AnnounceTileService.kt
│   └── TodayWidgetProvider.kt
├── util/                       Permissions, Formatters, OemHelper, QrGen
└── ui/
    ├── theme/                  dynamic AppTheme from catalog
    ├── components/             cards, rings, charts, chips
    ├── nav/                    routes + NavHost
    └── screens/                splash, onboarding, permissions, home,
                                history, insights, store, settings,
                                legal, qr, health
assets/legal/terms.html, privacy.html   (CSS vars themed at runtime)
```

**Dependencies:**

| Group | Libraries |
|---|---|
| Compose | BOM, material3, material-icons-extended 1.7.8 |
| Navigation and lifecycle | navigation-compose 2.10.2, lifecycle-runtime-compose |
| Platform | core-splashscreen 1.2.0 |
| QR | zxing core 3.5.4 |

No KSP or kapt.

## 5. Build & verify

```bash
./gradlew :app:testDebugUnitTest      # parser tests (23)
./gradlew :app:lintDebug              # 0 errors
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To verify on the device:

1. Splash → onboarding with no skip → permissions → home.
2. Run a test announcement.
3. Post a fake payment through Settings → Data → **Add a demo payment** (or Home → "Try a demo payment").
4. Switch the theme, then open Terms and Privacy to confirm they are themed.

## 6. Play Store checklist

- Data safety: no data collected or shared.
- Prominent disclosure screen (S4).
- Financial features: none.
- Disclaimer: "PayVani is not affiliated with NPCI, Google Pay, PhonePe, Paytm or any bank".
- Screenshots should use the in-app sample data.
- Foreground service declaration: `mediaPlayback` ("announces received payment amounts aloud while the app is in the background"), with a short video.

## 7. Change log

See [`README.md` → Changelog](../README.md#changelog). v1.1 fixed the "permission opens 2–3 screens" bug (no `FLAG_ACTIVITY_NEW_TASK`) and added Android 17 support.
