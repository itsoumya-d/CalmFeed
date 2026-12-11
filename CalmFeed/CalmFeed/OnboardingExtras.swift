import SwiftUI

// Extra first-run screens. The original's asset catalog names quote cards, a "could have done"
// screen, a 3-step Screen Time picker walkthrough and a "remove the original apps" step (fnd_6).
// All wording here is CalmFeed's own.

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
            Text("Rough figures worked out by CalmFeed, just to show the scale.")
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

// MARK: - 3-step Screen Time picker walkthrough (simulated picker)

struct PickerGuidePage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var open = false
    @State private var ticked: Set<Platform> = []
    @State private var done = false

    private var stage: Int { done ? 3 : (!open ? 0 : (ticked.isSuperset(of: state.store.selectedApps) ? 2 : 1)) }

    var body: some View {
        OBPage {
            OBTitle(text: "Pick the apps to lock.", sub: "Apple shows its own list. Here's how to fill it in, in three taps.")
            coach
            picker
            Text("Practice copy of Apple's picker. A real phone shows the system one.")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
        } footer: {
            Button(done ? "Continue" : "Finish the three steps", action: next)
                .buttonStyle(PrimaryButton(color: Theme.good, enabled: done)).disabled(!done)
            if !done { Button("Skip the practice", action: next).buttonStyle(GhostButton()) }
        }
        .animation(.easeInOut(duration: 0.25), value: stage)
    }

    private var coach: some View {
        let steps = ["Open the Social group", "Tick each app you chose", "Tap Done"]
        return HStack(spacing: 8) {
            ForEach(0..<3, id: \.self) { i in
                VStack(spacing: 6) {
                    ZStack {
                        Circle().fill(i < stage ? Theme.good : (i == stage ? Theme.accent : Theme.cardAlt))
                        if i < stage { Image(systemName: "checkmark").font(.system(size: 13, weight: .heavy)) }
                        else { Text("\(i + 1)").font(Theme.caps(13)) }
                    }
                    .foregroundStyle(i <= stage ? .white : Theme.muted)
                    .frame(width: 28, height: 28)
                    Text(steps[i]).font(Theme.body(12)).multilineTextAlignment(.center)
                        .foregroundStyle(i == stage ? Theme.ink : Theme.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity)
            }
        }
    }

    private var picker: some View {
        VStack(spacing: 0) {
            HStack {
                Text("Cancel").foregroundStyle(Theme.muted)
                Spacer()
                Text("Choose Activities").font(Theme.head(16))
                Spacer()
                Button("Done") { if stage == 2 { done = true } }
                    .font(Theme.head(16))
                    .foregroundStyle(stage == 2 ? Theme.accent : Theme.muted)
                    .padding(6)
                    .background(Capsule().stroke(Theme.accent, lineWidth: stage == 2 ? 2 : 0))
            }
            .padding(14)
            Divider()
            row("square.grid.2x2.fill", "All Apps & Categories", .gray, hint: false)
            Button { open.toggle() } label: {
                HStack {
                    Image(systemName: "bubble.left.and.bubble.right.fill").foregroundStyle(.white)
                        .frame(width: 30, height: 30)
                        .background(RoundedRectangle(cornerRadius: 7).fill(Color.blue.gradient))
                    Text("Social").font(Theme.body(16)).foregroundStyle(Theme.ink)
                    Spacer()
                    Image(systemName: open ? "chevron.down" : "chevron.right").foregroundStyle(Theme.muted)
                }
                .padding(.horizontal, 14).padding(.vertical, 10)
                .background(stage == 0 ? Theme.accent.opacity(0.12) : .clear)
            }
            if open {
                ForEach(Platform.allCases) { p in appRow(p) }
            }
            row("gamecontroller.fill", "Games", .purple, hint: false)
            row("tv.fill", "Entertainment", .orange, hint: false)
        }
        .background(RoundedRectangle(cornerRadius: 20).fill(Theme.card))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(Theme.ink.opacity(0.08)))
    }

    private func appRow(_ p: Platform) -> some View {
        let on = ticked.contains(p)
        let wanted = state.store.selectedApps.contains(p)
        return Button {
            guard !done else { return }
            if on { ticked.remove(p) } else { ticked.insert(p) }
        } label: {
            HStack(spacing: 12) {
                Image(systemName: on ? "checkmark.circle.fill" : "circle")
                    .font(.system(size: 20)).foregroundStyle(on ? Theme.accent : Theme.muted)
                AppBadge(platform: p, size: 28)
                Text(p.name).font(Theme.body(15)).foregroundStyle(Theme.ink)
                Spacer()
                if wanted && !on { Pill(text: "TICK", color: Theme.accent) }
            }
            .padding(.leading, 30).padding(.trailing, 14).padding(.vertical, 7)
        }
    }

    private func row(_ s: String, _ t: String, _ c: Color, hint: Bool) -> some View {
        HStack {
            Image(systemName: s).foregroundStyle(.white).frame(width: 30, height: 30)
                .background(RoundedRectangle(cornerRadius: 7).fill(c.gradient))
            Text(t).font(Theme.body(16)).foregroundStyle(Theme.muted)
            Spacer()
            Image(systemName: "chevron.right").foregroundStyle(Theme.muted.opacity(0.5))
        }
        .padding(.horizontal, 14).padding(.vertical, 10)
    }
}

// MARK: - Take the original apps off the home screen

struct RemoveAppsPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var removed: Set<Platform> = []
    @State private var wiggle = false

    var body: some View {
        let apps = state.store.selectedApps
        let left = apps.filter { !removed.contains($0) }
        OBPage {
            OBTitle(text: "Move the real apps out of sight.",
                    sub: "Out of sight is out of thumb. Keep them installed, just off your home screen. You'll use the clean versions in CalmFeed.")
            VStack(alignment: .leading, spacing: 10) {
                tip("hand.tap.fill", "Press and hold an app icon")
                tip("minus.circle.fill", "Choose Remove App, then Remove from Home Screen")
                tip("square.stack.3d.up.fill", "It stays in your App Library, locked by CalmFeed")
            }
            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 18) {
                ForEach(apps) { p in
                    let gone = removed.contains(p)
                    Button { withAnimation(.spring(response: 0.35)) { _ = removed.insert(p) } } label: {
                        VStack(spacing: 6) {
                            ZStack(alignment: .topLeading) {
                                AppBadge(platform: p, size: 58)
                                if !gone {
                                    Image(systemName: "minus.circle.fill").font(.system(size: 20))
                                        .foregroundStyle(.white, Color.gray).offset(x: -6, y: -6)
                                }
                            }
                            .rotationEffect(.degrees(gone ? 0 : (wiggle ? 2.5 : -2.5)))
                            Text(p.name).font(Theme.body(11)).foregroundStyle(Theme.ink).lineLimit(1)
                        }
                        .opacity(gone ? 0.12 : 1).scaleEffect(gone ? 0.6 : 1)
                    }
                    .disabled(gone)
                }
            }
            .padding(18)
            .background(RoundedRectangle(cornerRadius: 26).fill(Theme.calmGradient).opacity(0.25))
            Text(left.isEmpty ? "Home screen cleared." : "Tap each icon to practise removing it. (Simulated: your real home screen isn't changed.)")
                .font(Theme.body(13)).foregroundStyle(left.isEmpty ? Theme.good : Theme.muted)
        } footer: {
            Button(left.isEmpty ? "Done" : "Practise on \(left.count) more", action: next)
                .buttonStyle(PrimaryButton(color: Theme.good, enabled: left.isEmpty)).disabled(!left.isEmpty)
            if !left.isEmpty { Button("I'll do it later", action: next).buttonStyle(GhostButton()) }
        }
        .onAppear {
            withAnimation(.easeInOut(duration: 0.14).repeatForever(autoreverses: true)) { wiggle = true }
        }
    }

    private func tip(_ s: String, _ t: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: s).foregroundStyle(Theme.accent).frame(width: 26)
            Text(t).font(Theme.body(15))
        }
    }
}
