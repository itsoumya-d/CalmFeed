# CalmFeed (Native iOS SwiftUI + Android Kotlin Jetpack Compose)

CalmFeed is a native mobile app that calms social media—available in both **Swift (SwiftUI)** for iOS and **Kotlin (Jetpack Compose)** for Android.
It uses its own name, wording, neutral app tiles, and colours, and copies no logos, photos, or long text from any third party.

## Project layout

- `CalmFeed/` — Native iOS app written in **Swift / SwiftUI** (Xcode 15+, iOS 17+).
- `CalmFeedAndroid/` — Native Android app written in **Kotlin / Jetpack Compose** (Android Studio, AGP 8.7, Kotlin 2.1, minSdk 26, targetSdk 35).

## Build

### iOS (Swift / SwiftUI)

Needs Xcode 15+ and iOS 17.

```sh
cd CalmFeed
xcodebuild -project CalmFeed.xcodeproj -scheme CalmFeed \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build
```

You can also open `CalmFeed/CalmFeed.xcodeproj` in Xcode and press Run. Every `.swift` file in `CalmFeed/CalmFeed/` is compiled automatically.

### Android (Kotlin / Jetpack Compose)

Open `CalmFeedAndroid/` in Android Studio (or run Gradle with JDK 17+):

```sh
cd CalmFeedAndroid
gradle assembleDebug
gradle testDebugUnitTest
```

## Launch flags

### iOS (Scheme → Arguments)

| Flag | Effect |
|---|---|
| `--fresh` | Start with empty saved data (first run) |
| `--skip-setup` | Mark setup as finished and go straight to the main app |
| `--tour` | Skip setup and start the five-stop tour of the main app |
| `--step N` | Open the setup flow at step N |
| `--tab home\|feeds\|limits\|sleep\|you` | Open the main app on that tab |
| `--open settings\|inbox` | Open the You tab with that sheet showing |

### Android (Intent Extras)

Pass equivalent extras via `adb shell am start -n app.craftanything.calmfeed/.MainActivity`:
- `--ez fresh true`
- `--ez skip_setup true`
- `--ez tour true`
- `--ei step N`
- `--es tab home|feeds|limits|sleep|you`
- `--es open settings|inbox`

## What's in both apps

- **33-step Setup flow:** story pages, three evidence cards, swipeable quote cards, audience selector (me, family, or child with 6-character parent code), goals, daily hours & age calculator, lifetime cost & 52×80 life-in-weeks dot grid, "with that time you could…" scale comparisons, app selection, feature comparison, sleep schedule, simulated system permission, 3-step picker practice, home-screen removal practice, Hard Mode slide-to-confirm, signed commitment contract with 5-second two-finger hold pad, reviews, plans with free option, Home Screen widget showcase, setup builder, and first-try preview.
- **Five-stop post-setup tour:** spotlight cutout over the bottom bar (Home, Feeds, Limits, Sleep, You) with Next / Skip tour, followed by the try-an-app card on Home.
- **Home Screen widgets (preview only):** interactive mock Home Screen with Locked-in ring, Ad blocker, and wide Downtime widgets plus a 4-step walkthrough.
- **Look (Settings):** Automatic, Light, or Dark appearance and three app-tile styles (Colour, Light, Modern) with live previews.
- **Home:** Locked-in score ring, 42-minute daily goal bar, 7-day bar chart, shield switch, interactive app grid with long-press menu, App jail, and today's slips.
- **Feeds:** clean feeds for 8 platforms with per-platform toggles (ads, suggested posts, AI posts, comments, stories, Explore, messages only, greyscale) and always-removed short videos (Reels/Shorts/Spotlight).
- **Limits:** 15–120 minute Focus sessions, Post Mode (2 × 5-minute breaks/day in Hard Mode, resetting at midnight), daily limits with a typed-sentence + 60-second wait gate to raise/remove, and Downtime.
- **Sleep:** bedtime, wake time (06:00–11:00 safety cutoff), wind-down and morning lock (0–240 minutes), and a 24-hour timeline strip.
- **You & Settings:** weekly recap, 12 badges, friend invites, Family controls (up to 5 children), Inbox, Hard Mode (slide to enable, 10-second two-finger hold to disable), and turn-off hold (5 seconds).

## Swift optimizations applied

- **Background debounced JSON persistence** in `AppState` with shared `JSONEncoder`/`JSONDecoder` and immediate `scenePhase` foreground/background flush so typing and slider drags never stall the main thread.
- **Adaptive clock ticking** so `@Published var now` only triggers 1-second SwiftUI redraws when a live countdown or clean feed is active, cutting idle CPU and battery drain.
- **Zero-CPU idle `HoldPad` & structured `.task` in `BuildingPage`**, eliminating continuous 20Hz `Timer.publish` leaks and uncancelled async callbacks.
- **Batched 3-path Canvas rendering** in `LifeWeeksPage` (3 draw calls instead of 4,160 per frame) and cached `DateFormatter`s (`ThemeDateFormatters`) replacing per-render allocations in `YouPage`.
- **UI/UX bug fixes:** separated nested `Button`-in-`Button` on `FeedsPage`, fixed `InboxSheet` newest-first ordering, and fixed multi-stroke separation on `ContractPage`.
