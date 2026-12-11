import SwiftUI

/// Sleep: bedtime, wake time, wind-down before bed and a calm morning after waking.
/// The morning lock never runs past 11:00 (safety cutoff); "Start my day" works from 06:00.
struct SleepPage: View {
    @EnvironmentObject var state: AppState

    var body: some View {
        PageScroll(title: "Sleep", sub: "Put your phone to bed before you go, and wake up to a quiet morning.") {
            phaseCard
            Card {
                SettingToggle(title: "Sleep mode",
                              sub: "Locks your apps overnight, with a wind-down before bed and a calm morning.",
                              isOn: Binding(get: { state.store.sleepEnabled }, set: { setSleep($0) }))
            }
            if state.store.sleepEnabled {
                timesCard
                lengthsCard
            }
            timeline
            Text("For your safety, the morning lock always ends by \(timeString(minutesOfDay: AppState.safetyCutoff)), even if you never tap Start my day. You can start your day from \(timeString(minutesOfDay: AppState.earliestWake)).")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
        }
    }

    // MARK: Now

    private var phaseCard: some View {
        let phase = state.sleepPhase
        return ZStack(alignment: .topLeading) {
            RoundedRectangle(cornerRadius: 26, style: .continuous)
                .fill(LinearGradient(colors: [Theme.night, Theme.night.opacity(0.7)], startPoint: .top, endPoint: .bottom))
            VStack(alignment: .leading, spacing: 10) {
                Image(systemName: symbol(phase)).font(.system(size: 34)).foregroundStyle(.white)
                Text(title(phase)).font(Theme.title(26)).foregroundStyle(.white)
                Text(detail(phase)).font(Theme.body(15)).foregroundStyle(.white.opacity(0.85))
                switch phase {
                case .morning:
                    Button("Start my day") { state.startMyDay() }
                        .buttonStyle(PrimaryButton(color: Theme.warn, enabled: true))
                case .asleep:
                    Button("I'm up — start my day") { state.startMyDay() }
                        .buttonStyle(PrimaryButton(color: Theme.warn, enabled: state.minuteOfDay >= AppState.earliestWake))
                case .windDown:
                    Button("Skip wind-down tonight (−3 points)") { skipWindDown() }
                        .buttonStyle(GhostButton())
                case .none:
                    EmptyView()
                }
            }
            .padding(22)
        }
    }

    private func symbol(_ p: SleepPhase) -> String {
        switch p {
        case .none: return state.store.sleepEnabled ? "moon.zzz" : "moon"
        case .windDown: return "moon.haze.fill"
        case .asleep: return "bed.double.fill"
        case .morning: return "sunrise.fill"
        }
    }

    private func title(_ p: SleepPhase) -> String {
        switch p {
        case .none: return state.store.sleepEnabled ? "Bedtime at \(timeString(minutesOfDay: state.store.bedtime))" : "Sleep mode is off"
        case .windDown: return "Time to wind down"
        case .asleep: return "Your apps are asleep"
        case .morning: return "Good morning"
        }
    }

    private func detail(_ p: SleepPhase) -> String {
        switch p {
        case .none:
            return state.store.sleepEnabled
                ? "Wind-down starts at \(timeString(minutesOfDay: (state.store.bedtime - state.store.windDown + 1440) % 1440))."
                : "Turn it on to lock your apps overnight."
        case .windDown: return "Your apps lock at \(timeString(minutesOfDay: state.store.bedtime)). Put the phone down a little early."
        case .asleep: return "They wake up at \(timeString(minutesOfDay: state.store.wake))."
        case .morning: return "Take a calm start. Apps open after your morning lock, or when you start your day."
        }
    }

    // MARK: Settings

    private var timesCard: some View {
        Card {
            timeRow("Bedtime", symbol: "moon.fill", value: state.store.bedtime) { v in
                guard !state.store.hardMode else { state.blockedByHardMode(); return }
                state.store.bedtime = v
            }
            Divider()
            timeRow("Wake up", symbol: "alarm.fill", value: state.store.wake) { v in
                guard !state.store.hardMode else { state.blockedByHardMode(); return }
                state.store.wake = max(AppState.earliestWake, min(v, AppState.safetyCutoff))
            }
        }
    }

    private func timeRow(_ label: String, symbol: String, value: Int, set: @escaping (Int) -> Void) -> some View {
        HStack {
            Image(systemName: symbol).foregroundStyle(Theme.night).frame(width: 24)
            Text(label).font(Theme.body(16)).foregroundStyle(Theme.ink)
            Spacer()
            Stepper(timeString(minutesOfDay: value),
                    onIncrement: { set((value + 15) % 1440) },
                    onDecrement: { set((value + 1425) % 1440) })
                .font(Theme.head(16)).monospacedDigit().fixedSize()
        }
        .padding(.vertical, 4)
    }

    private var lengthsCard: some View {
        Card {
            lengthRow("Wind-down before bed", value: state.store.windDown) { v in
                if v < state.store.windDown && state.store.hardMode { state.blockedByHardMode(); return }
                state.store.windDown = v
            }
            Divider()
            lengthRow("Morning lock after waking", value: state.store.morningLock) { v in
                if v < state.store.morningLock && state.store.hardMode { state.blockedByHardMode(); return }
                state.store.morningLock = v
            }
            Text("Each can run from 0 to 240 minutes.").font(Theme.body(12)).foregroundStyle(Theme.muted)
        }
    }

    private func lengthRow(_ label: String, value: Int, set: @escaping (Int) -> Void) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(label).font(Theme.body(16)).foregroundStyle(Theme.ink)
                Text(value == 0 ? "Off" : "\(value) minutes").font(Theme.body(13)).foregroundStyle(Theme.muted)
            }
            Spacer()
            Stepper("", onIncrement: { set(min(240, value + 15)) },
                    onDecrement: { set(max(0, value - 15)) })
                .labelsHidden()
        }
        .padding(.vertical, 4)
    }

    /// A simple 24-hour strip showing wind-down, sleep and morning lock.
    private var timeline: some View {
        Card {
            Text("Your night").font(Theme.head(16)).foregroundStyle(Theme.ink)
            GeometryReader { g in
                let w = g.size.width
                ZStack(alignment: .leading) {
                    Capsule().fill(Theme.cardAlt)
                    if state.store.sleepEnabled {
                        band(from: (state.store.bedtime - state.store.windDown + 1440) % 1440, to: state.store.bedtime, w: w, color: Theme.night.opacity(0.45))
                        band(from: state.store.bedtime, to: state.store.wake, w: w, color: Theme.night)
                        band(from: state.store.wake, to: min(state.store.wake + state.store.morningLock, AppState.safetyCutoff), w: w, color: Theme.warn)
                    }
                    Rectangle().fill(Theme.bad).frame(width: 2, height: 22)
                        .offset(x: w * CGFloat(state.minuteOfDay) / 1440 - 1)
                }
            }
            .frame(height: 22)
            HStack {
                Text("00:00"); Spacer(); Text("06:00"); Spacer(); Text("12:00"); Spacer(); Text("18:00"); Spacer(); Text("24:00")
            }
            .font(Theme.body(10)).foregroundStyle(Theme.muted)
            HStack(spacing: 12) {
                legend(Theme.night.opacity(0.45), "Wind-down")
                legend(Theme.night, "Asleep")
                legend(Theme.warn, "Morning")
                legend(Theme.bad, "Now")
            }
        }
    }

    @ViewBuilder
    private func band(from a: Int, to b: Int, w: CGFloat, color: Color) -> some View {
        if a == b {
            EmptyView()
        } else if a < b {
            Capsule().fill(color).frame(width: w * CGFloat(b - a) / 1440, height: 22).offset(x: w * CGFloat(a) / 1440)
        } else {
            Capsule().fill(color).frame(width: w * CGFloat(1440 - a) / 1440, height: 22).offset(x: w * CGFloat(a) / 1440)
            Capsule().fill(color).frame(width: w * CGFloat(b) / 1440, height: 22)
        }
    }

    private func legend(_ c: Color, _ t: String) -> some View {
        HStack(spacing: 4) {
            Circle().fill(c).frame(width: 8, height: 8)
            Text(t).font(Theme.body(11)).foregroundStyle(Theme.muted)
        }
    }

    // MARK: Actions

    private func setSleep(_ on: Bool) {
        if !on && state.store.hardMode { state.blockedByHardMode(); return }
        state.store.sleepEnabled = on
        if on { state.note("Sleep mode on", "Bedtime \(timeString(minutesOfDay: state.store.bedtime)), wake \(timeString(minutesOfDay: state.store.wake)).") }
    }

    private func skipWindDown() {
        if state.store.hardMode { state.blockedByHardMode(); return }
        state.store.windDownSkippedDay = state.store.dayKey
        state.deduct("Skipped wind-down", 3)
    }
}
