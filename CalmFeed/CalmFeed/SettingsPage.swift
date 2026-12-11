import SwiftUI

/// Settings: Hard Mode, Screen Time, display, notifications, account and the turn-off hold.
struct SettingsPage: View {
    @EnvironmentObject var state: AppState
    @Environment(\.dismiss) private var dismiss
    @State private var confirmReset = false
    @State private var confirmSetup = false
    @State private var showHardOff = false
    @State private var showDeactivate = false

    var body: some View {
        NavigationStack {
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 16) {
                    protectionCard
                    displayCard
                    LookSettingsCard()
                    WidgetsSettingsCard()
                    notifyCard
                    accountCard
                    dangerCard
                    Text("CalmFeed preview · sign-in, Screen Time blocking and purchases are simulated on this phone only.")
                        .font(Theme.body(11)).foregroundStyle(Theme.muted)
                        .frame(maxWidth: .infinity)
                        .multilineTextAlignment(.center)
                }
                .padding(16)
                .padding(.bottom, 40)
            }
            .background(Theme.background.ignoresSafeArea())
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
            .confirmationDialog("Erase everything?", isPresented: $confirmReset, titleVisibility: .visible) {
                Button("Erase all data", role: .destructive) { state.clearAll(); dismiss() }
            } message: { Text("Your setup, limits, history and badges will be removed from this phone.") }
            .confirmationDialog("Set up again?", isPresented: $confirmSetup, titleVisibility: .visible) {
                Button("Start setup") { state.setUpAgain(); dismiss() }
            } message: { Text("You'll go through the first-run steps again. Your history stays.") }
            .sheet(isPresented: $showHardOff) {
                HoldSheet(title: "Turn off Hard Mode",
                          message: "Hard Mode is there for the moments you'd give in. Hold for 10 seconds if you really mean it.",
                          seconds: 10, color: Theme.warn) {
                    state.store.hardMode = false
                    state.deduct("Turned off Hard Mode", 10)
                    showHardOff = false
                }
                .presentationDetents([.medium])
            }
            .sheet(isPresented: $showDeactivate) {
                HoldSheet(title: "Turn CalmFeed off",
                          message: "This lifts every block, sleep schedule and focus session. Hold for 5 seconds to confirm.",
                          seconds: 5, color: Theme.bad) {
                    state.deactivate()
                    showDeactivate = false
                }
                .presentationDetents([.medium])
            }
        }
    }

    // MARK: Protection

    private var protectionCard: some View {
        Card {
            SectionLabel(text: "PROTECTION")
            HStack(spacing: 12) {
                Image(systemName: "lock.shield.fill").font(.system(size: 26))
                    .foregroundStyle(state.store.hardMode ? Theme.bad : Theme.muted)
                VStack(alignment: .leading, spacing: 2) {
                    Text("Hard Mode").font(Theme.head(17)).foregroundStyle(Theme.ink)
                    Text(state.store.hardMode
                         ? "On · \(AppState.hardModeBreaks) Post Mode breaks a day, \(AppState.hardModeBreakMinutes) min each. Limits and sleep can't be loosened."
                         : "Stops you from loosening limits, skipping sleep or taking extra breaks.")
                        .font(Theme.body(13)).foregroundStyle(Theme.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            if state.store.hardMode {
                Button("Turn off Hard Mode…") { showHardOff = true }
                    .buttonStyle(GhostButton())
            } else {
                SlideToConfirm(label: "Slide to turn on Hard Mode", color: Theme.bad) {
                    state.store.hardMode = true
                    state.note("Hard Mode is on", "Breaks are capped at \(AppState.hardModeBreaks) a day. You've got this.")
                }
                .frame(height: 58)
            }
            Divider()
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Screen Time").font(Theme.body(16)).foregroundStyle(Theme.ink)
                    Text(state.store.screenTimeConnected ? "Connected (simulated)" : "Not connected")
                        .font(Theme.body(13))
                        .foregroundStyle(state.store.screenTimeConnected ? Theme.good : Theme.warn)
                }
                Spacer()
                Button(state.store.screenTimeConnected ? "Disconnect" : "Connect") {
                    if state.store.screenTimeConnected && state.store.hardMode {
                        state.blockedByHardMode()
                    } else {
                        state.store.screenTimeConnected.toggle()
                    }
                }
                .font(Theme.head(15))
            }
            SettingToggle(title: "Shield my apps", sub: "Open blocked apps only through CalmFeed's calm feed.",
                          isOn: Binding(get: { state.store.shieldOn }, set: { state.setShield($0) }))
            SettingToggle(title: "Timer on screen", sub: "Show a small clock while you scroll.",
                          isOn: $state.store.timerOverlay)
        }
    }

    // MARK: Display

    private var displayCard: some View {
        Card {
            SectionLabel(text: "DISPLAY")
            SettingToggle(title: "Larger text", sub: "Bigger posts and captions in feeds.", isOn: $state.store.largerText)
            SettingToggle(title: "Swipe between apps", sub: "Swipe left and right to switch feeds.", isOn: $state.store.swipeMode)
        }
    }

    // MARK: Notifications

    private var notifyCard: some View {
        Card {
            SectionLabel(text: "REMINDERS")
            SettingToggle(title: "Gentle nudges", sub: "A note when you've been unblocked for a while.", isOn: $state.store.notifyNags)
            SettingToggle(title: "Weekly recap", sub: "Your week in one card, every Sunday.", isOn: $state.store.notifyRecap)
            SettingToggle(title: "Bedtime reminder", sub: "A heads-up when wind-down starts.", isOn: $state.store.notifyBedtime)
            Text("Reminders appear in your CalmFeed inbox in this preview.")
                .font(Theme.body(11)).foregroundStyle(Theme.muted)
        }
    }

    // MARK: Account

    private var accountCard: some View {
        Card {
            SectionLabel(text: "ACCOUNT")
            row("Plan", value: state.store.isPro ? "Plus (simulated)" : "Free") {
                state.store.isPro.toggle()
                state.alert = AlertItem(title: state.store.isPro ? "Plus turned on" : "Back to Free",
                                        message: "Purchases are simulated here. No money changes hands.")
            }
            row("Restore purchases", value: nil) {
                state.alert = AlertItem(title: "Nothing to restore", message: "Purchases are simulated in this preview.")
            }
            row("Questions and answers", value: nil) {
                state.alert = AlertItem(title: "Quick answers",
                                        message: "CalmFeed shows your feeds without ads, suggested posts or short videos. Limits, sleep and focus lock the apps you pick. Hard Mode stops you from loosening them in a weak moment.")
            }
            row("Send feedback", value: nil) {
                state.alert = AlertItem(title: "Thanks!", message: "Feedback would open an email here. It's not sent in this preview.")
            }
            row("Sign out of feeds", value: nil) {
                state.alert = AlertItem(title: "Signed out", message: "Feed logins are simulated, so there was nothing real to sign out of.")
            }
        }
    }

    private func row(_ title: String, value: String?, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack {
                Text(title).font(Theme.body(16)).foregroundStyle(Theme.ink)
                Spacer()
                if let value { Text(value).font(Theme.body(15)).foregroundStyle(Theme.muted) }
                Image(systemName: "chevron.right").font(.system(size: 13, weight: .semibold)).foregroundStyle(Theme.muted)
            }
            .padding(.vertical, 6)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    // MARK: Danger zone

    private var dangerCard: some View {
        Card {
            SectionLabel(text: "START OVER")
            Button("Set up CalmFeed again") { confirmSetup = true }
                .buttonStyle(GhostButton())
            Button {
                if state.store.hardMode { state.blockedByHardMode() } else { showDeactivate = true }
            } label: {
                Text("Turn CalmFeed off").frame(maxWidth: .infinity)
            }
            .buttonStyle(PrimaryButton(color: Theme.bad, enabled: true))
            Button("Erase all data", role: .destructive) { confirmReset = true }
                .font(Theme.body(14))
                .frame(maxWidth: .infinity)
        }
    }
}

/// A small sheet with a two-finger hold pad, used to confirm turning things off.
struct HoldSheet: View {
    let title: String
    let message: String
    let seconds: Double
    var color: Color = Theme.bad
    let onDone: () -> Void

    var body: some View {
        VStack(spacing: 18) {
            Text(title).font(Theme.title(24)).foregroundStyle(Theme.ink)
            Text(message).font(Theme.body(15)).foregroundStyle(Theme.muted)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
            HoldPad(seconds: seconds, title: "Hold with two fingers", color: color, onDone: onDone)
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Theme.background.ignoresSafeArea())
    }
}
