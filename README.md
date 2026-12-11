# CalmFeed (iOS, SwiftUI)

CalmFeed is our own native iPhone rebuild of the *behaviour* of Social Lite v3.1.5 (an app that calms social media).
It uses its own name, wording and colours, and copies no logos, photos or long text from the original.
It replaces the earlier Rust/egui prototype in `app/src` (kept only because files can't be deleted here; don't use it).

## Build

Needs Xcode 15+ and iOS 17.

```sh
cd CalmFeed
xcodebuild -project CalmFeed.xcodeproj -scheme CalmFeed \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build
```

You can also open `CalmFeed.xcodeproj` in Xcode and press Run. Every `.swift` file in `CalmFeed/CalmFeed/` is compiled automatically.

## Launch flags (Scheme → Arguments)

| Flag | Effect |
|---|---|
| `--fresh` | Start with empty saved data (first run) |
| `--skip-setup` | Mark setup as finished and go straight to the main app |
| `--tour` | Skip setup and start the five-stop tour of the main app |
| `--step N` | Open the setup flow at step N |
| `--tab home\|feeds\|limits\|sleep\|you` | Open the main app on that tab |
| `--open settings\|inbox` | Open the You tab with that sheet showing |

## What's in it

- **Setup flow:** the story pages and three numbered "evidence" pages (you can skip them), three swipeable quote cards (our own words), who it's for (me, family or a child with a parent code), goals, hours a day, time lost, "with that time you could…" (a mountain climb, laps in orbit, a painted chapel ceiling, cycling to the Moon, each worked out from your hours), the apps to calm, the features, sleep times, connecting Screen Time, a 3-step practice of Apple's app picker, a practice step for moving the real apps off the home screen, Hard Mode, a signed contract with a hold-to-commit button, plans with a free option, "Building your setup…", then a first try. The picker and home-screen steps are practice copies only: nothing on the real phone changes.
- **Tour after setup:** a five-stop spotlight over the bottom bar (Home, Feeds, Limits, Sleep, You) with Next / Skip tour, then a "try an app" card on Home. The original has a post-setup tutorial (named in its assets), but its screens are unknown; this tour and its wording are ours (`HomeTutorial.swift`).
- **Home Screen widgets (preview only):** the setup's widget step now shows a pretend Home Screen with three widgets you can tap: a locked-in ring, an ad-blocker count (filters on across your apps), and a wide Downtime widget (your bedtime and wind-down, or "Locked until…" while downtime runs). "Show me how" walks through four steps to add the one you picked. Settings has the same widgets in a "Home Screen widgets" card. These are drawn inside the app; there is **no real WidgetKit extension**. The original's assets name ad-blocker and downtime widgets, but their designs are ours (`OnboardingWidgets.swift`).
- **Look (Settings):** pick Automatic, Light or Dark appearance, and one of three app-tile styles (Colour, Light, Modern) with a live preview of your apps. The original ships light and dark wallpapers and three icon styles per platform (asset names only); our three tile designs are our own, they change tiles inside CalmFeed only, and both choices are saved on the phone (`LookSettings.swift`).
- **Home:** the Locked In score ring, a shield switch, App jail, today's numbers and shortcuts.
- **Feeds:** calm feeds for 8 platforms. Each has toggles (ads, suggested posts, AI posts, comments, stories, Explore, messages only, greyscale), and Reels and Shorts are always removed.
- **Limits:**
  - Focus sessions of 15–120 minutes.
  - Post Mode. Under Hard Mode you get 2 breaks a day of 5 minutes each, and they reset at midnight.
  - Daily limits. To raise one you type a sentence and wait 60 seconds, and Hard Mode stops you raising them at all.
  - Downtime.
- **Sleep:**
  - wake time (06:00–11:00);
  - wind-down and morning lock (30 minutes each by default, up to 240);
  - a 24-hour timeline.
- **You:** a weekly recap, 12 badges, invite friends, Family (up to 5 children, each with codes, blocked apps and a greyscale switch) and an inbox of notes.
- **Settings:** Hard Mode (slide to turn on, hold 10 s to turn off), Screen Time, a timer on screen, display, notifications, account, set up again, turn off (hold 5 s) and erase data.

Everything is saved on the device (UserDefaults, as JSON).

## What is simulated (it can't work in a local build)

- **Social logins and real feeds:** the feeds show placeholder posts.
- **Screen Time blocking:** "Connect" only flips a switch, and blocked apps show our own shield screen inside CalmFeed.
- **Purchases and Restore:** these show an alert, and "Pro" is a local switch.
- **Invites and child phones:** "Simulate a friend joining" and "Simulate their phone connecting" stand in for the backend.
- Notifications are settings only. Nothing is scheduled.

## Values from the original vs. our own choices

Taken from the original's strings and code:

- the 42-minute goal example and 15–120 minute focus sessions;
- Hard Mode with 2 × 5-minute Post Modes that reset at midnight;
- 30-minute wind-down and morning lock (up to 240), wake at 08:00, earliest wake 06:00 and an 11:00 safety cutoff;
- 12 badges, starting with "First Step";
- the 28-day milestone.

Our own guesses, not checked against the running original:

- the 22:00 bedtime default;
- the 5 s contract hold, the 10 s Hard Mode turn-off hold and the 5 s turn-off hold;
- the point costs (−3, −5, −10, −20);
- the exact order of the setup screens;
- the colours and layout details.
