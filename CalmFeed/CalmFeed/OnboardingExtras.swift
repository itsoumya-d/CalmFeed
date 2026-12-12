import SwiftUI

// First-run reflection, feed filter setup, and Home Screen declutter checklist.

// MARK: - Quote cards

struct QuotesPage: View {
    let next: () -> Void
    @State private var index = 0

    private let quotes: [(String, String)] = [
        ("You can't get back the time. You can decide where the next hour goes.", "clock.arrow.circlepath"),
        ("A feed with no bottom is not a place you finish. It's a place you leave.", "arrow.down.to.line"),
        ("The people you follow are worth keeping. The endless stream between them is not.", "person.2.fill")
    ]

    var body: some View {
        OBPage(dark: true) {
            Text("WORTH REMEMBERING").font(Theme.caps(13)).kerning(2).opacity(0.6)
            TabView(selection: $index) {
                ForEach(quotes.indices, id: \.self) { i in
                    card(quotes[i].0, quotes[i].1).tag(i).padding(.horizontal, 4)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .frame(height: 340)
            HStack(spacing: 6) {
                ForEach(quotes.indices, id: \.self) { i in
                    Capsule().fill(.white.opacity(i == index ? 1 : 0.25))
                        .frame(width: i == index ? 22 : 8, height: 8)
                }
            }
            .frame(maxWidth: .infinity)
            .animation(.spring(response: 0.3), value: index)
        } footer: {
            if index < quotes.count - 1 {
                Button("Next") { withAnimation { index += 1 } }
                    .buttonStyle(PrimaryButton(color: .white.opacity(0.18)))
                Button("Skip", action: next).buttonStyle(GhostButton())
            } else {
                Button("Continue", action: next).buttonStyle(PrimaryButton())
            }
        }
    }

    private func card(_ text: String, _ symbol: String) -> some View {
        VStack(alignment: .leading, spacing: 18) {
            Image(systemName: symbol).font(.system(size: 34, weight: .semibold)).opacity(0.85)
            Text(text).font(Theme.title(27)).fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 0)
            Text("— CalmFeed").font(Theme.body(14)).opacity(0.5)
        }
        .padding(26)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(RoundedRectangle(cornerRadius: 28, style: .continuous).fill(.white.opacity(0.09)))
    }
}

// MARK: - What those hours could have been

struct CouldHaveDonePage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var appear = false

    var body: some View {
        let years = max(0, 80 - state.store.age)
        let hours = state.store.hoursPerDay * 365 * Double(years)
        OBPage {
            OBTitle(text: "With that time, you could…",
                    sub: "At \(fmt(state.store.hoursPerDay)) hours a day, the rest of your life holds about \(Int(hours).formatted()) hours of scrolling.")
            feat("mountain.2.fill", Theme.accent, "Climb the world's highest mountain",
                 times(hours / 1_000), "A full expedition is roughly 1,000 waking hours.", 0)
            feat("globe.americas.fill", Theme.good, "Circle the Earth in orbit",
                 times(hours * 60 / 92), "A space station lap takes about 92 minutes.", 1)
            feat("paintpalette.fill", Theme.warn, "Paint a famous chapel ceiling",
                 times(hours / 8_000), "It took one painter about four years of work.", 2)
            feat("bicycle", Theme.bad, "Cycle to the Moon",
                 times(hours / 19_220), "384,400 km at an easy 20 km an hour.", 3)
            Text("Illustrative estimates calculated from your daily hours.")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
        } footer: {
            Button("I want that time back", action: next).buttonStyle(PrimaryButton())
        }
        .onAppear { withAnimation(.spring(response: 0.6)) { appear = true } }
    }

    private func feat(_ symbol: String, _ tint: Color, _ title: String, _ count: String, _ note: String, _ i: Int) -> some View {
        HStack(spacing: 14) {
            Image(systemName: symbol).font(.system(size: 24, weight: .semibold)).foregroundStyle(.white)
                .frame(width: 52, height: 52)
                .background(RoundedRectangle(cornerRadius: 15, style: .continuous).fill(tint.gradient))
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(Theme.head(16))
                Text(note).font(Theme.body(13)).foregroundStyle(Theme.muted)
            }
            Spacer(minLength: 4)
            Text(count).font(Theme.title(22)).foregroundStyle(tint).monospacedDigit()
        }
        .padding(14)
        .background(RoundedRectangle(cornerRadius: 20).fill(Theme.card))
        .offset(x: appear ? 0 : 40).opacity(appear ? 1 : 0)
        .animation(.spring(response: 0.55).delay(Double(i) * 0.12), value: appear)
    }

    private func times(_ v: Double) -> String {
        if v >= 10 { return "\(Int(v).formatted())×" }
        return String(format: "%.1f×", v)
    }
    private func fmt(_ h: Double) -> String { h == h.rounded() ? "\(Int(h))" : String(format: "%.1f", h) }
}

// MARK: - Clean-feed default filters setup

struct PickerGuidePage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var selectedApp: Platform? = nil

    private var apps: [Platform] {
        state.store.selectedApps.isEmpty ? [.instagram, .tiktok, .youtube] : state.store.selectedApps
    }

    private var currentApp: Platform {
        if let s = selectedApp, apps.contains(s) { return s }
        return apps.first ?? .instagram
    }

    var body: some View {
        let p = currentApp
        OBPage {
            OBTitle(text: "Tune your clean feeds.",
                    sub: "Short videos are always hidden. Choose what else CalmFeed should filter for each app you picked.")
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 10) {
                    ForEach(apps) { app in
                        let on = app == p
                        Button { withAnimation(.snappy) { selectedApp = app } } label: {
                            HStack(spacing: 8) {
                                AppBadge(platform: app, size: 26)
                                Text(app.name).font(Theme.head(14))
                            }
                            .padding(.horizontal, 12).padding(.vertical, 8)
                            .background(Capsule().fill(on ? Theme.accent : Theme.card))
                            .foregroundStyle(on ? .white : Theme.ink)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            Card {
                HStack(spacing: 10) {
                    Image(systemName: "lock.fill").foregroundStyle(Theme.good)
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Hide \(p.shortForm)").font(Theme.head(15)).foregroundStyle(Theme.ink)
                        Text("Always active inside CalmFeed.").font(Theme.body(12)).foregroundStyle(Theme.muted)
                    }
                    Spacer()
                    Pill(text: "ALWAYS ON", color: Theme.good)
                }
                Divider()
                ForEach(p.toggles) { t in
                    SettingToggle(title: t.title, sub: t.detail,
                                  isOn: Binding(get: { state.isOn(p, t) },
                                                set: { state.setToggle(p, t, $0) }))
                }
            }
        } footer: {
            Button("Save filters & continue", action: next).buttonStyle(PrimaryButton())
        }
    }
}

// MARK: - Home Screen declutter checklist

struct RemoveAppsPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var checked: Set<Platform> = []

    var body: some View {
        let apps = state.store.selectedApps.isEmpty ? [.instagram, .tiktok, .youtube] : state.store.selectedApps
        let left = apps.filter { !checked.contains($0) }
        OBPage {
            OBTitle(text: "Clear your Home Screen.",
                    sub: "Out of sight breaks the reflex tap. Move these apps to your App Library and open them through CalmFeed instead.")
            VStack(alignment: .leading, spacing: 10) {
                tip("hand.tap.fill", "Touch and hold an app icon on your iPhone Home Screen")
                tip("minus.circle.fill", "Tap Remove App, then Remove from Home Screen")
                tip("square.stack.3d.up.fill", "Check off each app below once you've moved it")
            }
            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 18) {
                ForEach(apps) { p in
                    let done = checked.contains(p)
                    Button {
                        withAnimation(.spring(response: 0.35)) {
                            if done { checked.remove(p) } else { checked.insert(p) }
                        }
                    } label: {
                        VStack(spacing: 6) {
                            ZStack(alignment: .topTrailing) {
                                AppBadge(platform: p, size: 58, dimmed: done)
                                if done {
                                    Image(systemName: "checkmark.circle.fill").font(.system(size: 20))
                                        .foregroundStyle(.white, Theme.good).offset(x: 6, y: -6)
                                }
                            }
                            Text(p.name).font(Theme.body(11)).foregroundStyle(Theme.ink).lineLimit(1)
                        }
                        .opacity(done ? 0.55 : 1)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(18)
            .background(RoundedRectangle(cornerRadius: 26).fill(Theme.card))
            Text(left.isEmpty ? "All selected apps checked off." : "Tap each icon as you move it off your Home Screen.")
                .font(Theme.body(13)).foregroundStyle(left.isEmpty ? Theme.good : Theme.muted)
        } footer: {
            Button(left.isEmpty ? "Continue" : "Continue (\(checked.count)/\(apps.count) moved)", action: next)
                .buttonStyle(PrimaryButton(color: left.isEmpty ? Theme.good : Theme.accent))
            if !left.isEmpty { Button("I'll organize later", action: next).buttonStyle(GhostButton()) }
        }
    }

    private func tip(_ s: String, _ t: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: s).foregroundStyle(Theme.accent).frame(width: 26)
            Text(t).font(Theme.body(15))
        }
    }
}
