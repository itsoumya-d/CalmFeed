import SwiftUI

/// Limits: daily minutes per app, Post Mode, Focus sessions and Downtime.
struct LimitsPage: View {
    @EnvironmentObject var state: AppState
    @State private var editing: Platform? = nil
    @State private var focusPick: Double = 30
    @State private var downtimeEnd = 18 * 60
    @State private var postPick: Platform = .instagram

    var body: some View {
        PageScroll(title: "Limits", sub: "Set a budget for each app. Raising one takes a moment on purpose.") {
            if let reason = state.globalLockReason { LockBanner(reason: reason) }
            focusCard
            postModeCard
            SectionLabel(text: "DAILY LIMITS")
            Card {
                ForEach(state.store.selectedApps.isEmpty ? Platform.allCases : state.store.selectedApps) { p in
                    limitRow(p)
                    if p != (state.store.selectedApps.last ?? Platform.allCases.last!) { Divider() }
                }
            }
            Text("Limits reset at midnight. Lowering a limit is instant. Raising or removing one asks you to type a sentence and wait \(AppState.raiseWaitSeconds) seconds, and costs points.")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
            downtimeCard
        }
        .sheet(item: $editing) { p in LimitEditor(platform: p).environmentObject(state) }
    }

    private func limitRow(_ p: Platform) -> some View {
        let used = state.usedSeconds(p)
        let lim = state.limit(p)
        return Button { editing = p } label: {
            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 12) {
                    AppBadge(platform: p, size: 38)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(p.name).font(Theme.head(16)).foregroundStyle(Theme.ink)
                        Text(lim.map { "\(used / 60) of \($0) min used" } ?? "\(used / 60) min used · no limit")
                            .font(Theme.body(13)).foregroundStyle(Theme.muted)
                    }
                    Spacer()
                    if let left = state.leftSeconds(p), left == 0 {
                        Pill(text: "TIME'S UP", color: Theme.bad)
                    } else if let lim {
                        Text("\(lim)m").font(Theme.head(16)).foregroundStyle(Theme.accent)
                    } else {
                        Text("Set").font(Theme.head(15)).foregroundStyle(Theme.accent)
                    }
                    Image(systemName: "chevron.right").font(.system(size: 13, weight: .semibold)).foregroundStyle(Theme.muted)
                }
                if let lim, lim > 0 {
                    ProgressBar(value: min(1, Double(used) / Double(lim * 60)),
                                color: used >= lim * 60 ? Theme.bad : Theme.accent, height: 6)
                }
            }
            .padding(.vertical, 6)
        }
        .buttonStyle(.plain)
    }

    // MARK: Focus

    private var focusCard: some View {
        Card {
            HStack {
                Image(systemName: "scope").foregroundStyle(Theme.accent)
                Text("Focus").font(Theme.head(19)).foregroundStyle(Theme.ink)
                Spacer()
                if state.focusActive { Pill(text: "ON", color: Theme.good) }
            }
            if state.focusActive, let until = state.store.focusUntil, let start = state.store.focusStart {
                let total = until.timeIntervalSince(start)
                let left = max(0, Int(until.timeIntervalSince(state.now)))
                Text(left.mmss).font(Theme.title(44)).monospacedDigit().foregroundStyle(Theme.ink)
                ProgressBar(value: total > 0 ? 1 - Double(left) / total : 1, color: Theme.good, height: 8)
                Text("Every app is locked until \(until.shortTime). Stay with it.")
                    .font(Theme.body(14)).foregroundStyle(Theme.muted)
                Button("End early (−5 points)") { state.endFocusEarly() }
                    .buttonStyle(GhostButton())
            } else {
                Text("Lock every app for a set time so you can get something done.")
                    .font(Theme.body(14)).foregroundStyle(Theme.muted)
                HStack {
                    Text("\(Int(focusPick)) min").font(Theme.title(30)).monospacedDigit().foregroundStyle(Theme.ink)
                    Spacer()
                    Text("15 – 120").font(Theme.body(12)).foregroundStyle(Theme.muted)
                }
                Slider(value: $focusPick, in: 15...120, step: 5).tint(Theme.accent)
                HStack(spacing: 8) {
                    ForEach([25, 45, 60, 90], id: \.self) { m in
                        Button("\(m)") { focusPick = Double(m) }
                            .font(Theme.head(13))
                            .padding(.horizontal, 12).padding(.vertical, 6)
                            .background(Capsule().fill(Int(focusPick) == m ? Theme.accent.opacity(0.18) : Theme.cardAlt))
                            .foregroundStyle(Theme.ink)
                    }
                }
                Button("Start focus") { state.startFocus(Int(focusPick)) }
                    .buttonStyle(PrimaryButton(color: Theme.accent, enabled: true))
            }
        }
        .onAppear { focusPick = Double(state.store.focusMinutes) }
    }

    // MARK: Post Mode

    private var postModeCard: some View {
        Card {
            HStack {
                Image(systemName: "square.and.pencil").foregroundStyle(Theme.warn)
                Text("Post Mode").font(Theme.head(19)).foregroundStyle(Theme.ink)
                Spacer()
                if state.store.hardMode {
                    Pill(text: "\(state.postModesLeft) of \(AppState.hardModeBreaks) left", color: Theme.warn)
                }
            }
            if state.postModeActive, let app = state.store.postModeApp {
                HStack(spacing: 12) {
                    AppBadge(platform: app, size: 40)
                    VStack(alignment: .leading) {
                        Text("\(app.name) is open").font(Theme.head(16)).foregroundStyle(Theme.ink)
                        Text("\(state.postModeLeft.mmss) left, then it locks again")
                            .font(Theme.body(13)).monospacedDigit().foregroundStyle(Theme.muted)
                    }
                    Spacer()
                }
                Button("Lock it now") { state.endPostMode() }
                    .buttonStyle(PrimaryButton(color: Theme.ink, enabled: true))
            } else {
                Text(state.store.hardMode
                     ? "Need to post or reply? Open the full app for \(AppState.hardModeBreakMinutes) minutes. Hard Mode gives you \(AppState.hardModeBreaks) a day; they reset at midnight."
                     : "Need to post or reply? Open the full app for 10 minutes, then it locks itself again.")
                    .font(Theme.body(14)).foregroundStyle(Theme.muted)
                Picker("App", selection: $postPick) {
                    ForEach(Platform.allCases) { p in Text(p.name).tag(p) }
                }
                .pickerStyle(.menu).tint(Theme.accent)
                Button("Start Post Mode") { state.startPostMode(postPick, minutes: 10) }
                    .buttonStyle(PrimaryButton(color: Theme.warn, enabled: !(state.store.hardMode && state.postModesLeft == 0)))
                    .disabled(state.store.hardMode && state.postModesLeft == 0)
            }
        }
    }

    // MARK: Downtime

    private var downtimeCard: some View {
        Card {
            HStack {
                Image(systemName: "hourglass").foregroundStyle(Theme.night)
                Text("Downtime").font(Theme.head(19)).foregroundStyle(Theme.ink)
                Spacer()
                if state.downtimeActive { Pill(text: "ON", color: Theme.night) }
            }
            if state.downtimeActive, let until = state.store.downtimeUntil {
                Text("Everything is locked until \(until.shortTime).")
                    .font(Theme.body(15)).foregroundStyle(Theme.ink)
                Button("End downtime (−3 points)") { state.endDowntime() }
                    .buttonStyle(GhostButton())
            } else {
                Text("Lock every app from now until a time you choose.")
                    .font(Theme.body(14)).foregroundStyle(Theme.muted)
                HStack {
                    Text("Until").font(Theme.body(15)).foregroundStyle(Theme.ink)
                    Spacer()
                    Stepper(timeString(minutesOfDay: downtimeEnd),
                            onIncrement: { downtimeEnd = (downtimeEnd + 15) % 1440 },
                            onDecrement: { downtimeEnd = (downtimeEnd + 1425) % 1440 })
                        .font(Theme.head(15)).fixedSize()
                }
                Button("Start downtime") { state.startDowntime(until: downtimeEnd) }
                    .buttonStyle(PrimaryButton(color: Theme.night, enabled: true))
            }
        }
        .onAppear {
            let next = (state.minuteOfDay / 15 + 4) * 15
            downtimeEnd = next % 1440
        }
    }
}

// MARK: - Limit editor (lower freely; raising needs a typed sentence and a wait)

struct LimitEditor: View {
    @EnvironmentObject var state: AppState
    @Environment(\.dismiss) private var dismiss
    let platform: Platform
    @State private var minutes: Double = 30
    @State private var noLimit = false
    @State private var typed = ""
    @State private var waitStarted: Date? = nil

    private var current: Int? { state.limit(platform) }
    private var newValue: Int? { noLimit ? nil : Int(minutes) }
    private var isLoosening: Bool {
        guard let c = current else { return false }
        guard let n = newValue else { return true }
        return n > c
    }
    private var sentenceOK: Bool {
        typed.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() == AppState.raiseSentence.lowercased()
    }
    private var waitLeft: Int {
        guard let s = waitStarted else { return AppState.raiseWaitSeconds }
        return max(0, AppState.raiseWaitSeconds - Int(state.now.timeIntervalSince(s)))
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    HStack(spacing: 12) {
                        AppBadge(platform: platform, size: 48)
                        VStack(alignment: .leading) {
                            Text(platform.name).font(Theme.head(20)).foregroundStyle(Theme.ink)
                            Text("Used today: \(state.usedSeconds(platform) / 60) min")
                                .font(Theme.body(14)).foregroundStyle(Theme.muted)
                        }
                    }
                    Card {
                        Toggle("No daily limit", isOn: $noLimit).font(Theme.body(16)).tint(Theme.accent)
                        if !noLimit {
                            Text("\(Int(minutes)) minutes a day").font(Theme.title(30)).monospacedDigit().foregroundStyle(Theme.ink)
                            Slider(value: $minutes, in: 5...180, step: 5).tint(Theme.accent)
                        }
                    }
                    if isLoosening { loosenGate }
                    Button(isLoosening ? "Raise limit" : "Save") { save() }
                        .buttonStyle(PrimaryButton(color: isLoosening ? Theme.bad : Theme.accent, enabled: canSave))
                        .disabled(!canSave)
                }
                .padding(20)
            }
            .background(Theme.background.ignoresSafeArea())
            .navigationTitle("Daily limit")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } } }
        }
        .onAppear {
            if let c = current { minutes = Double(c) } else { minutes = 30; noLimit = false }
            state.beginLiveTick()
        }
        .onDisappear {
            state.endLiveTick()
        }
    }

    private var loosenGate: some View {
        Card {
            Label("Raising a limit", systemImage: "exclamationmark.triangle.fill")
                .font(Theme.head(16)).foregroundStyle(Theme.bad)
            if state.store.hardMode {
                Text("Hard Mode is on, so limits can't be raised. Turn it off in Settings first.")
                    .font(Theme.body(14)).foregroundStyle(Theme.muted)
            } else {
                Text("Type this sentence exactly:").font(Theme.body(14)).foregroundStyle(Theme.muted)
                Text("“\(AppState.raiseSentence)”").font(Theme.head(15)).foregroundStyle(Theme.ink)
                TextField("Type it here", text: $typed, axis: .vertical)
                    .textInputAutocapitalization(.sentences).autocorrectionDisabled()
                    .padding(12)
                    .background(RoundedRectangle(cornerRadius: 12).fill(Theme.cardAlt))
                    .onChange(of: sentenceOK) { _, ok in if ok && waitStarted == nil { waitStarted = state.now } }
                if sentenceOK {
                    HStack {
                        Image(systemName: waitLeft == 0 ? "checkmark.circle.fill" : "clock")
                            .foregroundStyle(waitLeft == 0 ? Theme.good : Theme.warn)
                        Text(waitLeft == 0 ? "Okay. You can raise it now." : "Wait \(waitLeft) seconds… still want to?")
                            .font(Theme.body(14)).monospacedDigit().foregroundStyle(Theme.ink)
                    }
                    ProgressBar(value: 1 - Double(waitLeft) / Double(AppState.raiseWaitSeconds), color: Theme.warn, height: 6)
                }
                Text(newValue == nil ? "Removing the limit costs 10 points." : "Raising the limit costs 5 points.")
                    .font(Theme.body(12)).foregroundStyle(Theme.muted)
            }
        }
    }

    private var canSave: Bool {
        if !isLoosening { return true }
        return !state.store.hardMode && sentenceOK && waitStarted != nil && waitLeft == 0
    }

    private func save() {
        if isLoosening && state.store.hardMode { state.blockedByHardMode(); return }
        state.setLimit(platform, minutes: newValue)
        dismiss()
    }
}
