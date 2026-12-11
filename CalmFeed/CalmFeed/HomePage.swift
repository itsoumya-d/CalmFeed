import SwiftUI

/// Home: the locked-in ring, today's goal, the week, the shield, your apps and App jail.
struct HomePage: View {
    @EnvironmentObject var state: AppState
    let goTo: (MainTab) -> Void

    var body: some View {
        PageScroll(title: greeting, sub: "Stay locked in. Your feeds are calm.",
                   trailingSymbol: "tray.full.fill", trailingAction: { goTo(.you) }) {
            if let reason = state.globalLockReason { LockBanner(reason: reason) }
            if state.postModeActive { PostModeCard() }
            if state.store.tutorialStep == HomeTour.tryStep { TutorialCard() }
            ScoreCard()
            WeekCard()
            ShieldCard()
            AppsGrid()
            JailCard()
            SlipsCard()
        }
    }

    private var greeting: String {
        let h = Calendar.current.component(.hour, from: state.now)
        if h < 12 { return "Good morning" }
        if h < 18 { return "Good afternoon" }
        return "Good evening"
    }
}

/// First-run hint, as the original ends setup with "tap an app to try it out".
private struct TutorialCard: View {
    @EnvironmentObject var state: AppState
    var body: some View {
        let first = state.store.selectedApps.first ?? .instagram
        HStack(spacing: 12) {
            Image(systemName: "hand.tap.fill").font(.system(size: 26)).foregroundStyle(.white)
            VStack(alignment: .leading, spacing: 2) {
                Text("Tap \(first.name) to try it out").font(Theme.head(16))
                Text("See what happens when a blocked app opens.").font(Theme.body(13)).opacity(0.8)
            }
            .foregroundStyle(.white)
            Spacer()
            Button { state.store.tutorialStep = 0 } label: {
                Image(systemName: "xmark").font(.system(size: 13, weight: .bold)).foregroundStyle(.white.opacity(0.8))
            }
        }
        .padding(16)
        .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Theme.calmGradient))
    }
}

private struct PostModeCard: View {
    @EnvironmentObject var state: AppState
    var body: some View {
        Card {
            HStack {
                if let p = state.store.postModeApp { AppBadge(platform: p, size: 40) }
                VStack(alignment: .leading, spacing: 2) {
                    Text("Post Mode").font(Theme.head(17)).foregroundStyle(Theme.ink)
                    Text("\(state.store.postModeApp?.name ?? "App") locks again in \(state.postModeLeft.mmss)")
                        .font(Theme.body(14)).foregroundStyle(Theme.muted).monospacedDigit()
                }
                Spacer()
                Button("Lock now") { state.endPostMode() }
                    .font(Theme.head(14)).foregroundStyle(Theme.accent)
            }
        }
    }
}

/// The big "locked in" ring: 100% minus today's slips.
private struct ScoreCard: View {
    @EnvironmentObject var state: AppState
    var body: some View {
        let pct = state.lockedInPercent
        let color = pct >= 90 ? Theme.good : (pct >= 60 ? Theme.warn : Theme.bad)
        let used = state.usedTodayMinutes
        let goal = AppState.dailyGoalMinutes
        Card(padding: 20) {
            HStack(spacing: 20) {
                ZStack {
                    Circle().stroke(color.opacity(0.15), lineWidth: 16)
                    Circle().trim(from: 0, to: CGFloat(pct) / 100)
                        .stroke(color, style: StrokeStyle(lineWidth: 16, lineCap: .round))
                        .rotationEffect(.degrees(-90))
                        .animation(.spring, value: pct)
                    VStack(spacing: 0) {
                        Text("\(pct)%").font(Theme.title(34)).foregroundStyle(Theme.ink)
                        Text("LOCKED IN").font(Theme.caps(10)).foregroundStyle(Theme.muted)
                    }
                }
                .frame(width: 138, height: 138)
                VStack(alignment: .leading, spacing: 10) {
                    stat(value: "\(used) min", label: "in feeds today")
                    stat(value: "\(state.reclaimedMinutes) min", label: "taken back since setup")
                    stat(value: "\(state.lockedDays)", label: state.lockedDays == 1 ? "locked-in day" : "locked-in days")
                }
                Spacer(minLength: 0)
            }
            Divider().padding(.vertical, 4)
            HStack {
                Text("Daily goal").font(Theme.head(15)).foregroundStyle(Theme.ink)
                Spacer()
                Text("\(used) / \(goal) min").font(Theme.body(14)).foregroundStyle(Theme.muted).monospacedDigit()
            }
            ProgressBar(value: Double(used) / Double(goal), color: used > goal ? Theme.bad : Theme.good)
            Text(used > goal ? "Over today's goal. Tomorrow is a fresh start." : "Stay under \(goal) minutes of feeds to keep your day.")
                .font(Theme.body(13)).foregroundStyle(Theme.muted)
        }
    }

    private func stat(value: String, label: String) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(value).font(Theme.head(20)).foregroundStyle(Theme.ink)
            Text(label).font(Theme.body(12)).foregroundStyle(Theme.muted)
        }
    }
}

/// Last seven days as bars (no bar where there's no data yet).
private struct WeekCard: View {
    @EnvironmentObject var state: AppState
    var body: some View {
        Card {
            HStack {
                SectionLabel(text: "This week")
                Spacer()
                if let y = state.yesterday {
                    Text("Yesterday \(y.score)%").font(Theme.body(13)).foregroundStyle(Theme.muted)
                }
            }
            HStack(alignment: .bottom, spacing: 10) {
                ForEach(Array(state.last7.enumerated()), id: \.offset) { i, r in
                    VStack(spacing: 6) {
                        ZStack(alignment: .bottom) {
                            Capsule().fill(Theme.cardAlt).frame(height: 90)
                            if r.score >= 0 {
                                Capsule().fill(r.score >= 90 ? Theme.good : (r.score >= 60 ? Theme.warn : Theme.bad))
                                    .frame(height: max(8, 90 * CGFloat(r.score) / 100))
                            }
                        }
                        .frame(maxWidth: .infinity)
                        Text(dayLetter(i)).font(Theme.caps(11))
                            .foregroundStyle(i == 6 ? Theme.accent : Theme.muted)
                    }
                }
            }
            Text("Bars show how locked in you stayed. Green means 90% or more.")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
        }
    }

    private func dayLetter(_ i: Int) -> String {
        let d = Calendar.current.date(byAdding: .day, value: i - 6, to: state.now) ?? state.now
        return String(d.formatted(.dateTime.weekday(.narrow)))
    }
}

/// One switch for all blocked apps. Turning it off costs points and starts the "still unblocked" nags.
private struct ShieldCard: View {
    @EnvironmentObject var state: AppState
    var body: some View {
        let on = state.store.shieldOn
        Card {
            HStack(spacing: 14) {
                ZStack {
                    Circle().fill((on ? Theme.good : Theme.bad).opacity(0.15)).frame(width: 52, height: 52)
                    Image(systemName: on ? "shield.lefthalf.filled" : "shield.slash")
                        .font(.system(size: 24, weight: .bold)).foregroundStyle(on ? Theme.good : Theme.bad)
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text(on ? "Apps are blocked" : "Apps are unblocked").font(Theme.head(17)).foregroundStyle(Theme.ink)
                    Text(on ? "Use the clean feeds in CalmFeed instead." : sinceText)
                        .font(Theme.body(13)).foregroundStyle(Theme.muted)
                }
                Spacer()
                Toggle("", isOn: Binding(get: { state.store.shieldOn }, set: { state.setShield($0) }))
                    .labelsHidden().tint(Theme.good)
            }
            if state.store.hardMode {
                Pill(text: "HARD MODE ON", color: Theme.bad)
            }
        }
    }

    private var sinceText: String {
        guard let s = state.store.unblockedSince else { return "Turn the shield back on any time." }
        let mins = Int(state.now.timeIntervalSince(s) / 60)
        return mins < 60 ? "Unblocked for \(mins) min" : "Unblocked for \(mins / 60) h \(mins % 60) min"
    }
}

/// Your apps. Tapping one acts like opening the real app: blocked apps show the shield.
private struct AppsGrid: View {
    @EnvironmentObject var state: AppState
    private let cols = Array(repeating: GridItem(.flexible(), spacing: 12), count: 4)

    var body: some View {
        let apps = state.store.selectedApps.isEmpty ? Platform.allCases : state.store.selectedApps
        Card {
            SectionLabel(text: "Your apps")
            LazyVGrid(columns: cols, spacing: 16) {
                ForEach(apps) { p in tile(p) }
            }
            Text("Tap an app to open it. Blocked apps show the shield; the clean feed is always one tap away.")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
        }
    }

    private func tile(_ p: Platform) -> some View {
        let shielded = state.isShielded(p)
        let jailed = state.store.jailed.contains(p)
        return Button {
            if state.store.tutorialStep == HomeTour.tryStep { state.store.tutorialStep = 0 }
            if shielded { state.shieldedApp = p } else { state.activeFeed = p }
        } label: {
            VStack(spacing: 6) {
                ZStack(alignment: .topTrailing) {
                    AppBadge(platform: p, size: 56, dimmed: shielded)
                    if shielded {
                        Image(systemName: jailed ? "lock.square.fill" : "lock.circle.fill")
                            .font(.system(size: 18)).foregroundStyle(.white, jailed ? Theme.bad : Theme.ink)
                            .offset(x: 6, y: -6)
                    }
                }
                Text(caption(p)).font(Theme.body(11)).foregroundStyle(Theme.muted).lineLimit(1).monospacedDigit()
            }
        }
        .buttonStyle(.plain)
        .contextMenu {
            Button { state.activeFeed = p } label: { Label("Open clean feed", systemImage: "list.bullet.rectangle") }
                .disabled(state.feedBlocked(p))
            Button { state.toggleJail(p) } label: {
                Label(jailed ? "Let out of jail" : "Put in App jail", systemImage: "lock.square")
            }
        }
    }

    private func caption(_ p: Platform) -> String {
        if let left = state.leftSeconds(p) { return "\(left / 60) min left" }
        return p.name
    }
}

/// App jail: apps locked all day, even the clean feed and Post Mode.
private struct JailCard: View {
    @EnvironmentObject var state: AppState
    var body: some View {
        Card {
            HStack {
                Image(systemName: "lock.square.stack.fill").foregroundStyle(Theme.bad)
                Text("App jail").font(Theme.head(17)).foregroundStyle(Theme.ink)
                Spacer()
                Menu {
                    ForEach(Platform.allCases.filter { !state.store.jailed.contains($0) }) { p in
                        Button(p.name) { state.toggleJail(p) }
                    }
                } label: {
                    Label("Add", systemImage: "plus").font(Theme.head(14))
                }
            }
            Text("Jailed apps stay locked: no clean feed, no Post Mode. Letting one out costs 3 points.")
                .font(Theme.body(13)).foregroundStyle(Theme.muted)
            if state.store.jailed.isEmpty {
                Text("Nothing in jail.").font(Theme.body(14)).foregroundStyle(Theme.muted).padding(.vertical, 4)
            } else {
                ForEach(state.store.jailed) { p in
                    HStack {
                        AppBadge(platform: p, size: 34)
                        Text(p.name).font(Theme.body(15)).foregroundStyle(Theme.ink)
                        Spacer()
                        Button("Let out") { state.toggleJail(p) }
                            .font(Theme.head(13)).foregroundStyle(Theme.bad)
                    }
                }
            }
        }
    }
}

/// Today's slips: every action that lowered the score.
private struct SlipsCard: View {
    @EnvironmentObject var state: AppState
    var body: some View {
        Card {
            HStack {
                SectionLabel(text: "Today's slips")
                Spacer()
                Text("−\(state.pointsLost)").font(Theme.head(15)).foregroundStyle(state.pointsLost == 0 ? Theme.good : Theme.bad)
            }
            if state.store.deductions.isEmpty {
                Text("No slips today. Fully locked in.").font(Theme.body(14)).foregroundStyle(Theme.muted)
            } else {
                ForEach(state.store.deductions.prefix(12)) { d in
                    HStack {
                        VStack(alignment: .leading, spacing: 1) {
                            Text(d.reason).font(Theme.body(14)).foregroundStyle(Theme.ink)
                            Text(d.at.shortTime).font(Theme.body(11)).foregroundStyle(Theme.muted)
                        }
                        Spacer()
                        Text("−\(d.points)%").font(Theme.head(14)).foregroundStyle(Theme.bad)
                    }
                }
            }
        }
    }
}
