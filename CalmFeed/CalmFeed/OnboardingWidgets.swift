import SwiftUI

// Live At-a-Glance Dashboard Cards showing Locked-In Ring, Active Filters, and Downtime status.

enum WidgetKind: Int, CaseIterable, Identifiable {
    case ring, filters, downtime
    var id: Int { rawValue }

    var title: String {
        switch self {
        case .ring: return "Locked-in ring"
        case .filters: return "Feed filters"
        case .downtime: return "Downtime"
        }
    }

    var blurb: String {
        switch self {
        case .ring: return "Today's locked-in score at a glance before you open any feed."
        case .filters: return "Tracks how many distraction filters are active across your selected platforms."
        case .downtime: return "Shows your next bedtime wind-down or active whole-phone downtime lock."
        }
    }

    var isWide: Bool { self == .downtime }
}

/// Live summary values read directly from the user's AppState.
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
        let filters = apps.reduce(0) { sum, p in
            sum + 1 + p.toggles.filter { $0 != .greyscale && isOn(p, $0) }.count
        }
        var f = WidgetFacts(percent: lockedInPercent, filters: filters, apps: apps.count,
                            downtimeOn: false, downtimeLine: "Not scheduled",
                            downtimeSub: "Lock every app until a time you pick.")
        if downtimeActive, let until = store.downtimeUntil {
            f.downtimeOn = true
            f.downtimeLine = "Locked until \(until.shortTime)"
            f.downtimeSub = "Ends automatically. No early exits in Hard Mode."
        } else if store.sleepEnabled {
            let windStart = (store.bedtime - store.windDown + 1440) % 1440
            f.downtimeLine = "Bedtime \(timeString(minutesOfDay: store.bedtime))"
            f.downtimeSub = "Wind-down starts at \(timeString(minutesOfDay: windStart))."
        }
        return f
    }
}

/// Compact live status card used in onboarding and Settings.
struct GlanceCardTile: View {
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
        .shadow(color: .black.opacity(0.14), radius: 10, y: 4)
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
                Text("SHORT VIDEO OFF").font(Theme.caps(8)).foregroundStyle(Theme.good)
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
                Text(facts.downtimeOn ? "EVERY APP LOCKED" : "SCHEDULED")
                    .font(Theme.caps(9)).foregroundStyle(Theme.accent)
                    .padding(.horizontal, 8).padding(.vertical, 4)
                    .background(Capsule().fill(Theme.accent.opacity(0.14)))
            }
            Spacer(minLength: 0)
        }
    }
}

/// Interactive board of live CalmFeed status cards.
struct GlanceCardsBoard: View {
    let facts: WidgetFacts
    @Binding var pick: WidgetKind

    var body: some View {
        VStack(spacing: GlanceCardTile.gap) {
            HStack(spacing: GlanceCardTile.gap) { tile(.ring); tile(.filters) }
            tile(.downtime)
        }
        .padding(.vertical, 22)
        .frame(maxWidth: .infinity)
        .background(RoundedRectangle(cornerRadius: 34, style: .continuous).fill(Theme.storyGradient))
    }

    private func tile(_ k: WidgetKind) -> some View {
        GlanceCardTile(kind: k, facts: facts)
            .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous)
                .stroke(Theme.accent, lineWidth: pick == k ? 3 : 0))
            .scaleEffect(pick == k ? 1.03 : 1)
            .onTapGesture { withAnimation(.spring(duration: 0.3)) { pick = k } }
            .accessibilityAddTraits(.isButton)
            .accessibilityLabel("\(k.title) card")
    }
}

/// Onboarding overview of CalmFeed's live status cards.
struct WidgetShowcasePage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var finishLabel = "Continue"
    @State private var pick: WidgetKind = .ring

    var body: some View {
        OBPage {
            VStack(alignment: .leading, spacing: 18) {
                OBTitle(text: "Your day at a glance.",
                        sub: "Tap any card to see how CalmFeed tracks your focus, active filters, and downtime in real time.")
                GlanceCardsBoard(facts: state.widgetFacts, pick: $pick)
                Card {
                    HStack {
                        Text(pick.title).font(Theme.head(18)).foregroundStyle(Theme.ink)
                        Spacer()
                        Text("LIVE").font(Theme.caps(10)).foregroundStyle(Theme.good)
                    }
                    Text(pick.blurb).font(Theme.body(14)).foregroundStyle(Theme.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        } footer: {
            Button(finishLabel, action: next).buttonStyle(PrimaryButton())
        }
    }
}

/// Settings card showing live at-a-glance status cards.
struct WidgetsSettingsCard: View {
    @EnvironmentObject var state: AppState

    var body: some View {
        Card {
            SectionLabel(text: "LIVE STATUS CARDS")
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: GlanceCardTile.gap) {
                    ForEach(WidgetKind.allCases) { k in GlanceCardTile(kind: k, facts: state.widgetFacts) }
                }
                .padding(.vertical, 12).padding(.horizontal, 4)
            }
        }
    }
}
