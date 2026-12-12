# CalmFeed (Native iOS SwiftUI + Android Kotlin Jetpack Compose)

CalmFeed is a native mobile app that calms social media—built natively in **Swift (SwiftUI)** for iOS and **Kotlin (Jetpack Compose)** for Android.
All schedules, daily limits, sleep boundaries, family setup, and Locked-In scores stay strictly on-device with zero tracking SDKs or ad networks.

## Project Layout

- `CalmFeed/` — Native iOS app in **Swift / SwiftUI** (Xcode 15+, iOS 17+, StoreKit 2, `WKWebView`, `UserNotifications`, `PrivacyInfo.xcprivacy`, 1024×1024 RGB `AppIcon`).
- `CalmFeed/CalmFeedTests/` — XCTest unit tests for core state and compliance invariants.
- `CalmFeedAndroid/` — Native Android app in **Kotlin / Jetpack Compose** (AGP 8.7, Kotlin 2.1, minSdk 26, targetSdk 35, Google Play Billing v7, Android `WebView`, `NotificationManager`, `CalmFeedWidgetProvider`, adaptive launcher icons, backup & data extraction rules).

## Build & Test

### iOS (Swift / SwiftUI)

Requires Xcode 15+ and iOS 17+:

```sh
cd CalmFeed
xcodebuild -project CalmFeed.xcodeproj -scheme CalmFeed \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build
```

Open `CalmFeed/CalmFeed.xcodeproj` in Xcode to run on Simulator or a signed iOS device.

### Android (Kotlin / Jetpack Compose)

Open `CalmFeedAndroid/` in Android Studio (JDK 17+):

```sh
cd CalmFeedAndroid
gradle assembleDebug
gradle testDebugUnitTest
gradle bundleRelease
```

## Debug Launch Flags (`DEBUG` builds only)

All test launch arguments/intent extras are gated behind `#if DEBUG` (iOS) and `BuildConfig.DEBUG` (Android) and are automatically disabled in Release builds.

- **iOS (Scheme → Arguments):** `--fresh`, `--skip-setup`, `--tour`, `--step N`, `--tab home|feeds|limits|sleep|you`, `--open settings|inbox`
- **Android (`adb shell am start -n app.craftanything.calmfeed/.MainActivity`):** `--ez fresh true`, `--ez skip_setup true`, `--ez tour true`, `--ei step N`, `--es tab home|feeds|limits|sleep|you`, `--es open settings|inbox`

## Core Capabilities (iOS & Android)

- **Clean Feeds (`WKWebView` / Android `WebView` + Offline Calm Reader):** HTTPS-only allowlisted clean web feeds for 8 platforms with customizable distraction filters (short videos always filtered, plus ads, stories, comments, Explore, messages-only, and greyscale), plus one-tap toggle to offline Calm Reader and Settings → *Sign out of feeds* cookie/session wipe.
- **Limits, Focus, Post Mode & Sleep:** 15–120 minute Focus sessions, Post Mode (capped at 2 × 5-minute breaks/day in Hard Mode, resetting at midnight), daily limits with a typed-sentence + 60-second wait gate to raise/remove, Downtime, and Sleep Mode (bedtime, wind-down, wake time, morning calm with 11:00 AM safety cutoff).
- **Hard Mode & Commitment Friction:** Slide-to-enable Hard Mode, 10-second two-finger hold to disable Hard Mode, 5-second two-finger hold to deactivate CalmFeed, and signed commitment contract during onboarding.
- **Subscriptions:** Real **StoreKit 2** (iOS) and **Google Play Billing v7** (Android) subscriptions with Restore Purchases, Manage Subscriptions, and full auto-renewal disclosures.
  - Yearly product ID: `calmfeed_pro_yearly`
  - Monthly product ID: `calmfeed_pro_monthly`
- **Notifications, Legal & Widgets:** Real native notification permissions (`UNUserNotificationCenter` / `POST_NOTIFICATIONS`), tappable on-device Privacy Policy & Terms of Service sheets on Splash, Paywall, and Settings, plus a native Android Home Screen `AppWidgetProvider` (`CalmFeedWidgetProvider`).

## Store Submission Checklist

### Apple App Store Connect
1. Set your **Development Team** and unique **Bundle Identifier** in `CalmFeed.xcodeproj`.
2. Create an auto-renewable subscription group in App Store Connect with product IDs `calmfeed_pro_yearly` and `calmfeed_pro_monthly` (matching `StoreKitManager.productIDs` in `StoreServices.swift`).
3. Add a hosted Privacy Policy URL matching the in-app Privacy Policy and fill out App Privacy (**Data Not Collected**).
4. Archive and upload via Xcode Organizer; `PrivacyInfo.xcprivacy`, `ITSAppUsesNonExemptEncryption = NO`, and the non-alpha 1024×1024 `AppIcon` are already configured.

### Google Play Console
1. Configure a release signing keystore (`signingConfigs.release`) and unique `applicationId` in `CalmFeedAndroid/app/build.gradle.kts`.
2. Create matching subscriptions `calmfeed_pro_yearly` and `calmfeed_pro_monthly` in Google Play Console → Monetize → Subscriptions.
3. Host your Privacy Policy URL and complete the **Data Safety** declaration (on-device storage only; no personal data collected or shared; billing handled by Google Play).
4. In **App Content → Permissions**, note that `PACKAGE_USAGE_STATS` is optional and shown only after an explicit in-app prominent disclosure (or remove the `PACKAGE_USAGE_STATS` permission line from `AndroidManifest.xml` if you prefer not to request optional Usage Access review).
5. Build the signed Android App Bundle (`gradle bundleRelease`) and upload to Play Console.
