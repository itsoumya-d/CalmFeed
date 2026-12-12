import SwiftUI
import UserNotifications
import UIKit

/// Settings: Hard Mode, system permissions, display, notifications, subscriptions, legal, and reset controls.
struct SettingsPage: View {
    @EnvironmentObject var state: AppState
    @EnvironmentObject var storeKit: StoreKitManager
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @State private var confirmReset = false
    @State private var confirmSetup = false
    @State private var showHardOff = false
    @State private var showDeactivate = false
    @State private var showPaywall = false
    @State private var legalDoc: LegalDoc? = nil
    @State private var notifStatus: UNAuthorizationStatus = .notDetermined

    private var appVersion: String {
        let v = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0"
        let b = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "1"
        return "v\(v) (\(b))"
    }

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
                    legalCard
                    dangerCard
                    Text("CalmFeed \(appVersion) · Your schedules and limits stay on this device.")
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
            .task { notifStatus = await NotificationService.shared.authorizationStatus() }
            .confirmationDialog("Erase everything?", isPresented: $confirmReset, titleVisibility: .visible) {
                Button("Erase all data", role: .destructive) {
                    Task { await CleanFeedWebStore.clearAllSessions() }
                    state.clearAll()
                    dismiss()
                }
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
            .sheet(isPresented: $showPaywall) {
                NavigationStack {
                    PaywallPage(next: { showPaywall = false }, isModal: true)
                        .environmentObject(state)
                        .environmentObject(storeKit)
                        .toolbar {
                            ToolbarItem(placement: .cancellationAction) {
                                Button("Close") { showPaywall = false }
                            }
                        }
                }
            }
            .sheet(item: $legalDoc) { doc in
                LegalDocumentSheet(doc: doc)
            }
            .modifier(StateAlert())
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
                    Text("iOS Settings & Screen Time").font(Theme.body(16)).foregroundStyle(Theme.ink)
                    Text("Pair CalmFeed with iOS Screen Time & App Limits in System Settings.")
                        .font(Theme.body(12)).foregroundStyle(Theme.muted)
                }
                Spacer()
                Button("Open") {
                    if let url = URL(string: UIApplication.openSettingsURLString) {
                        openURL(url)
                    }
                }
                .font(Theme.head(15))
            }
            SettingToggle(title: "Shield my apps", sub: "Show the CalmFeed shield before opening protected platforms.",
                          isOn: Binding(get: { state.store.shieldOn }, set: { state.setShield($0) }))
            SettingToggle(title: "Timer on screen", sub: "Show a small clock while you browse clean feeds.",
                          isOn: $state.store.timerOverlay)
        }
    }

    // MARK: Display

    private var displayCard: some View {
        Card {
            SectionLabel(text: "DISPLAY")
            SettingToggle(title: "Larger text", sub: "Bigger posts and captions in feeds.", isOn: $state.store.largerText)
            SettingToggle(title: "Swipe between apps", sub: "Swipe left and right to switch tabs.", isOn: $state.store.swipeMode)
        }
    }

    // MARK: Notifications

    private var notifyCard: some View {
        Card {
            SectionLabel(text: "REMINDERS")
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Device notifications").font(Theme.body(16)).foregroundStyle(Theme.ink)
                    Text(notifLabel).font(Theme.body(12))
                        .foregroundStyle(notifAuthorized ? Theme.good : Theme.warn)
                }
                Spacer()
                if !notifAuthorized {
                    Button(notifStatus == .denied ? "Settings" : "Enable") {
                        if notifStatus == .denied {
                            if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
                        } else {
                            Task {
                                let granted = await NotificationService.shared.requestAuthorization()
                                notifStatus = await NotificationService.shared.authorizationStatus()
                                if granted {
                                    state.store.screenTimeConnected = true
                                    NotificationService.shared.syncSchedules(for: state.store)
                                }
                            }
                        }
                    }
                    .font(Theme.head(15))
                }
            }
            Divider()
            SettingToggle(title: "Gentle nudges", sub: "A reminder when your shield has been off for a while.", isOn: $state.store.notifyNags)
            SettingToggle(title: "Weekly recap", sub: "Your week in one card, every Sunday.", isOn: $state.store.notifyRecap)
            SettingToggle(title: "Bedtime reminder", sub: "A heads-up when wind-down starts.", isOn: $state.store.notifyBedtime)
        }
    }

    private var notifAuthorized: Bool {
        notifStatus == .authorized || notifStatus == .provisional
    }

    private var notifLabel: String {
        switch notifStatus {
        case .authorized, .provisional: return "Enabled for sleep, focus & nudges"
        case .denied: return "Off in iOS Settings"
        default: return "Not enabled yet"
        }
    }

    // MARK: Account

    private var accountCard: some View {
        Card {
            SectionLabel(text: "SUBSCRIPTION & SUPPORT")
            row("Plan", value: state.store.isPro ? "CalmFeed Pro" : "Free") {
                if state.store.isPro {
                    Task { await storeKit.openManageSubscriptions() }
                } else {
                    showPaywall = true
                }
            }
            if state.store.isPro {
                row("Manage subscription", value: nil) {
                    Task { await storeKit.openManageSubscriptions() }
                }
            }
            row("Restore purchases", value: nil) {
                Task {
                    let msg = await storeKit.restorePurchases()
                    state.syncProEntitlement(storeKit.isPro)
                    state.alert = AlertItem(title: "Restore purchases", message: msg)
                }
            }
            row("Questions and answers", value: nil) {
                state.alert = AlertItem(title: "How CalmFeed works",
                                        message: "CalmFeed opens your feeds in a distraction-free browser with short-form video filters, daily allowances, sleep wind-downs, focus timers, and Hard Mode.")
            }
            row("Send feedback", value: nil) {
                if let url = URL(string: "mailto:support@calmfeed.app?subject=CalmFeed%20iOS%20Feedback") {
                    openURL(url) { accepted in
                        if !accepted {
                            state.alert = AlertItem(title: "Contact support",
                                                    message: "Email us anytime at support@calmfeed.app.")
                        }
                    }
                }
            }
            row("Sign out of feeds", value: nil) {
                Task {
                    await CleanFeedWebStore.clearAllSessions()
                    state.alert = AlertItem(title: "Signed out of feeds",
                                            message: "All cookies and web sessions in CalmFeed's browser have been cleared.")
                }
            }
        }
    }

    // MARK: Legal

    private var legalCard: some View {
        Card {
            SectionLabel(text: "LEGAL & PRIVACY")
            row("Privacy Policy", value: nil) { legalDoc = .privacy }
            row("Terms of Service", value: nil) { legalDoc = .terms }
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
