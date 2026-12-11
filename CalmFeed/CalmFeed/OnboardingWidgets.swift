import SwiftUI

// Home Screen widget explainer.
// The original's asset names (fnd_6) show an ad-blocker widget and a downtime widget offered
// during setup. These are our own drawings in SwiftUI: a preview inside the app, not a real
// WidgetKit extension. Layout, wording and the ring widget are our choices.

enum WidgetKind: Int, CaseIterable, Identifiable {
    case ring, filters, downtime
    var id: Int { rawValue }

    var title: String {
        switch self {
        case .ring: return "Locked-in ring"
        case .filters: return "Ad blocker"
        case .downtime: return "Downtime"
        }
    }

    var blurb: String {
        switch self {
        case .ring: return "Today's locked-in score, right where you'd normally tap an app."
        case .filters: return "How many filters are cleaning your feeds. Ads and short videos stay gone."
        case .downtime: return "Your next bedtime, or how long every app stays locked."
        }
    }

    var isWide: Bool { self == .downtime }
}

/// What the mock widgets show, read from the saved state.
struct WidgetFacts {
    var percent: Int
    var filters: Int
    var apps: Int
    var downtimeOn: Bool
    var downtimeLine: String
    var downtimeSub: String
}

extension AppState {
    var widgetFacts: WidgetFacts {
        let apps = store.selectedApps.isEmpty ? Platform.allCases : store.selectedApps
        // One always-on short-video filter per app, plus every switch that is on (greyscale is a look, not a filter).
        let filters = apps.reduce(0) { sum, p in
            sum + 1 + p.toggles.filter { $0 != .greyscale && isOn(p, $0) }.count
        }
        var f = WidgetFacts(percent: lockedInPercent, filters: filters, apps: apps.count,
                            downtimeOn: false, downtimeLine: "Not scheduled",
                            downtimeSub: "Lock every app until a time you pick.")
        if downtimeActive, let until = store.downtimeUntil {
            f.downtimeOn = true
            f.downtimeLine = "Locked until \(until.shortTime)"
            f.downtimeSub = "Ends on its own. No early exits in Hard Mode."
        } else if store.sleepEnabled {
            let windStart = (store.bedtime - store.windDown + 1440) % 1440
            f.downtimeLine = "Bedtime \(timeString(minutesOfDay: store.bedtime))"
            f.downtimeSub = "Wind-down starts at \(timeString(minutesOfDay: windStart))."
        }
        return f
    }
}

/// One mock widget, sized like a small (square) or medium (wide) Home Screen widget.
struct MockWidget: View {
    let kind: WidgetKind
    let facts: WidgetFacts

    static let small: CGFloat = 136
    static let gap: CGFloat = 14

    var body: some View {
        Group {
            switch kind {
            case .ring: ring
            case .filters: filters
            case .downtime: downtime
            }
        }
        .padding(13)
        .frame(width: kind.isWide ? Self.small * 2 + Self.gap : Self.small, height: Self.small, alignment: .topLeading)
        .background(RoundedRectangle(cornerRadius: 24, style: .continuous).fill(Theme.card))
        .shadow(color: .black.opacity(0.18), radius: 10, y: 4)
    }

    private var ring: some View {
        VStack(spacing: 6) {
            HStack {
                Image(systemName: "shield.lefthalf.filled").foregroundStyle(Theme.accent)
                Spacer()
                Text("TODAY").font(Theme.caps(10)).foregroundStyle(Theme.muted)
            }
            ZStack {
                Circle().stroke(Theme.cardAlt, lineWidth: 9)
                Circle().trim(from: 0, to: CGFloat(facts.percent) / 100)
                    .stroke(Theme.calmGradient, style: StrokeStyle(lineWidth: 9, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                Text("\(facts.percent)%").font(Theme.head(17)).foregroundStyle(Theme.ink)
            }
            .frame(width: 68, height: 68)
            Text("locked in").font(Theme.body(11)).foregroundStyle(Theme.muted)
        }
    }

    private var filters: some View {
        VStack(alignment: .leading, spacing: 3) {
            HStack {
                Image(systemName: "eye.slash.fill").font(.system(size: 18)).foregroundStyle(Theme.good)
                Spacer()
                Text("FEEDS").font(Theme.caps(10)).foregroundStyle(Theme.muted)
            }
            Spacer(minLength: 0)
            Text("\(facts.filters)").font(Theme.title(34)).foregroundStyle(Theme.ink)
            Text("filters on in \(facts.apps) \(facts.apps == 1 ? "app" : "apps")")
                .font(Theme.body(11)).foregroundStyle(Theme.muted).lineLimit(2)
            HStack(spacing: 4) {
                Circle().fill(Theme.good).frame(width: 6, height: 6)
                Text("ADS OFF").font(Theme.caps(9)).foregroundStyle(Theme.good)
            }
        }
    }

    private var downtime: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 16, style: .continuous).fill(Theme.night)
                Image(systemName: facts.downtimeOn ? "lock.fill" : "moon.stars.fill")
                    .font(.system(size: 30)).foregroundStyle(.white)
            }
            .frame(width: 74)
            VStack(alignment: .leading, spacing: 5) {
                Text("DOWNTIME").font(Theme.caps(10)).foregroundStyle(Theme.muted)
                Text(facts.downtimeLine).font(Theme.head(17)).foregroundStyle(Theme.ink)
                    .lineLimit(2).minimumScaleFactor(0.8)
                Text(facts.downtimeSub).font(Theme.body(11)).foregroundStyle(Theme.muted).lineLimit(2)
                Spacer(minLength: 0)
                Text(facts.downtimeOn ? "EVERY APP LOCKED" : "TAP TO START")
                    .font(Theme.caps(9)).foregroundStyle(Theme.accent)
                    .padding(.horizontal, 8).padding(.vertical, 4)
                    .background(Capsule().fill(Theme.accent.opacity(0.14)))
            }
            Spacer(minLength: 0)
        }
    }
}

/// A pretend Home Screen with the three widgets and a row of blank app icons.
struct MockHomeScreen: View {
    let facts: WidgetFacts
    @Binding var pick: WidgetKind

    var body: some View {
        VStack(spacing: MockWidget.gap) {
            HStack(spacing: MockWidget.gap) { tile(.ring); tile(.filters) }
            tile(.downtime)
            HStack(spacing: 22) {
                ForEach(0..<4, id: \.self) { _ in
                    RoundedRectangle(cornerRadius: 13, style: .continuous)
                        .fill(.white.opacity(0.2)).frame(width: 52, height: 52)
                }
            }
            .padding(.top, 4)
        }
        .padding(.vertical, 22)
        .frame(maxWidth: .infinity)
        .background(RoundedRectangle(cornerRadius: 34, style: .continuous).fill(Theme.storyGradient))
    }

    private func tile(_ k: WidgetKind) -> some View {
        MockWidget(kind: k, facts: facts)
            .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous)
                .stroke(Theme.accent, lineWidth: pick == k ? 3 : 0))
            .scaleEffect(pick == k ? 1.03 : 1)
            .onTapGesture { withAnimation(.spring(duration: 0.3)) { pick = k } }
            .accessibilityAddTraits(.isButton)
            .accessibilityLabel("\(k.title) widget")
    }
}

/// Setup step: show the widgets, then walk through adding one.
struct WidgetShowcasePage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var finishLabel = "Done"
    @State private var pick: WidgetKind = .filters
    @State private var step = -1   // -1: the widgets; 0...3: how to add one

    private var steps: [(String, String)] {
        [("hand.tap.fill", "Touch and hold an empty spot on your Home Screen until the icons jiggle."),
         ("plus.circle.fill", "Tap Edit, then Add Widget."),
         ("magnifyingglass", "Search for CalmFeed."),
         ("square.grid.2x2.fill", "Swipe to the \(pick.title) widget and tap Add Widget.")]
    }

    var body: some View {
        OBPage {
            if step < 0 { showcase } else { howTo }
        } footer: {
            if step < 0 {
                Button("Show me how") { withAnimation { step = 0 } }.buttonStyle(PrimaryButton())
                Button("Maybe later", action: next).buttonStyle(GhostButton())
            } else {
                Button(step < steps.count - 1 ? "Next step" : finishLabel) {
                    if step < steps.count - 1 { withAnimation { step += 1 } } else { next() }
                }
                .buttonStyle(PrimaryButton())
                Button("Back to the widgets") { withAnimation { step = -1 } }.buttonStyle(GhostButton())
            }
        }
    }

    private var showcase: some View {
        VStack(alignment: .leading, spacing: 18) {
            OBTitle(text: "Keep it on your Home Screen.",
                    sub: "A glance before you open anything. Tap a widget to see what it does.")
            MockHomeScreen(facts: state.widgetFacts, pick: $pick)
            Card {
                HStack {
                    Text(pick.title).font(Theme.head(18)).foregroundStyle(Theme.ink)
                    Spacer()
                    Text(pick.isWide ? "MEDIUM" : "SMALL").font(Theme.caps(10)).foregroundStyle(Theme.muted)
                }
                Text(pick.blurb).font(Theme.body(14)).foregroundStyle(Theme.muted)
            }
            Text("Preview: these widgets are drawn inside CalmFeed. A real widget extension isn't part of this rebuild.")
                .font(Theme.body(11)).foregroundStyle(Theme.muted)
        }
    }

    private var howTo: some View {
        VStack(alignment: .leading, spacing: 18) {
            OBTitle(text: "Add the \(pick.title) widget.", sub: "Four quick steps on your Home Screen.")
            HStack(spacing: 6) {
                ForEach(0..<steps.count, id: \.self) { i in
                    Capsule().fill(i <= step ? Theme.accent : Theme.cardAlt).frame(height: 5)
                }
            }
            Text("STEP \(step + 1) OF \(steps.count)").font(Theme.caps(13)).foregroundStyle(Theme.accent)
            Group {
                if step == steps.count - 1 {
                    MockWidget(kind: pick, facts: state.widgetFacts)
                } else {
                    Image(systemName: steps[step].0).font(.system(size: 76)).foregroundStyle(Theme.accent)
                }
            }
            .frame(maxWidth: .infinity, minHeight: 150)
            .id(step).transition(.scale.combined(with: .opacity))
            Text(steps[step].1).font(Theme.head(20)).foregroundStyle(Theme.ink)
                .frame(maxWidth: .infinity).multilineTextAlignment(.center)
        }
    }
}

/// Settings card: the same widgets, with a way back into the how-to.
struct WidgetsSettingsCard: View {
    @EnvironmentObject var state: AppState
    @State private var showHow = false

    var body: some View {
        Card {
            SectionLabel(text: "HOME SCREEN WIDGETS")
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: MockWidget.gap) {
                    ForEach(WidgetKind.allCases) { k in MockWidget(kind: k, facts: state.widgetFacts) }
                }
                .padding(.vertical, 12).padding(.horizontal, 4)
            }
            Button("How to add a widget") { showHow = true }.buttonStyle(GhostButton())
        }
        .sheet(isPresented: $showHow) {
            WidgetShowcasePage(next: { showHow = false }, finishLabel: "Close")
                .environmentObject(state)
        }
    }
}
