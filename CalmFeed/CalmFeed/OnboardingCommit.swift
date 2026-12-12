import SwiftUI
import StoreKit
import UIKit

// MARK: - Sleep

struct SleepSetupPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void

    var body: some View {
        OBPage {
            OBTitle(text: "Protect your sleep.", sub: "Feeds lock before bed and stay calm for a while after you wake.")
            Toggle("Use Sleep Mode", isOn: $state.store.sleepEnabled)
                .font(Theme.head(17)).tint(Theme.accent)
                .padding(14).background(RoundedRectangle(cornerRadius: 16).fill(Theme.card))
            if state.store.sleepEnabled {
                Card {
                    timeRow("Bedtime", "moon.fill", $state.store.bedtime, 18 * 60...26 * 60)
                    Divider()
                    timeRow("Wake up", "sun.max.fill", $state.store.wake, AppState.earliestWake...AppState.safetyCutoff)
                }
                Card {
                    minutesRow("Wind-down before bed", $state.store.windDown, 0...240)
                    Divider()
                    minutesRow("Morning calm after waking", $state.store.morningLock, 0...240)
                    Text("Morning calm never runs past \(timeString(minutesOfDay: AppState.safetyCutoff)). You can tap \"Start my day\" from \(timeString(minutesOfDay: AppState.earliestWake)).")
                        .font(Theme.body(13)).foregroundStyle(Theme.muted)
                }
            }
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }

    private func timeRow(_ t: String, _ s: String, _ v: Binding<Int>, _ r: ClosedRange<Int>) -> some View {
        HStack {
            Label(t, systemImage: s).font(Theme.head(16))
            Spacer()
            Button { v.wrappedValue = max(r.lowerBound, v.wrappedValue - 15) } label: { Image(systemName: "minus.circle.fill") }
            Text(timeString(minutesOfDay: v.wrappedValue % 1440)).font(Theme.head(17)).frame(minWidth: 86)
            Button { v.wrappedValue = min(r.upperBound, v.wrappedValue + 15) } label: { Image(systemName: "plus.circle.fill") }
        }
        .font(.system(size: 24)).foregroundStyle(Theme.ink)
    }

    private func minutesRow(_ t: String, _ v: Binding<Int>, _ r: ClosedRange<Int>) -> some View {
        Stepper(value: v, in: r, step: 15) {
            VStack(alignment: .leading) {
                Text(t).font(Theme.body(15))
                Text("\(v.wrappedValue) min").font(Theme.head(17))
            }
        }
    }
}

// MARK: - Reminders & Permissions

struct ScreenTimePage: View {
    @EnvironmentObject var state: AppState
    @Environment(\.openURL) private var openURL
    let next: () -> Void
    @State private var requesting = false
    @State private var permissionDenied = false

    var body: some View {
        OBPage {
            OBTitle(text: "Enable gentle reminders.",
                    sub: "CalmFeed sends local alerts for wind-down, focus timers, and Post Mode cutoffs. Your data never leaves your phone.")
            Image(systemName: state.store.screenTimeConnected ? "checkmark.shield.fill" : "bell.badge.fill")
                .font(.system(size: 86))
                .foregroundStyle(state.store.screenTimeConnected ? Theme.good : Theme.accent)
                .frame(maxWidth: .infinity).padding(.vertical, 18)
            Card {
                Label("On-device only", systemImage: "lock.shield.fill")
                    .font(Theme.head(15))
                Text("Reminders are scheduled directly on your iPhone. For system-level app locks, you can also pair CalmFeed with Apple Screen Time in iOS Settings.")
                    .font(Theme.body(14)).foregroundStyle(Theme.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            if permissionDenied {
                Button("Open iOS Settings") {
                    if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
                }
                .buttonStyle(GhostButton())
            }
        } footer: {
            if state.store.screenTimeConnected {
                Button("Continue", action: next).buttonStyle(PrimaryButton(color: Theme.good))
            } else {
                Button(requesting ? "Requesting…" : "Allow notifications") {
                    requesting = true
                    Task {
                        let granted = await NotificationService.shared.requestAuthorization()
                        requesting = false
                        if granted {
                            state.store.screenTimeConnected = true
                            NotificationService.shared.syncSchedules(for: state.store)
                        } else {
                            permissionDenied = true
                        }
                    }
                }
                .buttonStyle(PrimaryButton(enabled: !requesting))
                .disabled(requesting)
                Button("Continue without notifications", action: next).buttonStyle(GhostButton())
            }
        }
    }
}

// MARK: - Hard Mode

struct HardModePage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var body: some View {
        OBPage {
            OBTitle(text: "Want Hard Mode?", sub: "For when willpower isn't enough. You can turn it off later in Settings.")
            Card {
                rule("lock.fill", "Settings can't be loosened while it's on")
                rule("timer", "Post Mode: \(AppState.hardModeBreaks) breaks a day, \(AppState.hardModeBreakMinutes) minutes each")
                rule("arrow.counterclockwise", "Breaks reset at midnight")
                rule("xmark.octagon.fill", "Focus and downtime can't be ended early")
            }
            if state.store.hardMode {
                Label("Hard Mode is on", systemImage: "checkmark.seal.fill")
                    .font(Theme.head(18)).foregroundStyle(Theme.bad)
            } else {
                SlideToConfirm(label: "Slide to turn on Hard Mode") { state.store.hardMode = true }
            }
        } footer: {
            Button(state.store.hardMode ? "Continue" : "Not now", action: next)
                .buttonStyle(PrimaryButton(color: state.store.hardMode ? Theme.accent : Theme.muted))
        }
    }
    private func rule(_ s: String, _ t: String) -> some View {
        Label(t, systemImage: s).font(Theme.body(15))
    }
}

// MARK: - Contract

struct ContractPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var lines: [[CGPoint]] = []
    @State private var isDrawing = false
    @State private var held = false

    var body: some View {
        OBPage {
            OBTitle(text: "Make it a promise.")
            Card {
                Text("I, the person holding this phone, commit to:").font(Theme.head(16))
                promise("Using my apps on purpose, not by habit")
                promise("Keeping the shield on")
                promise("Giving my time to \(state.store.primaryGoal)")
                Divider()
                Text("Without this, I risk:").font(Theme.head(15))
                promise("Losing hours I'll never get back", bad: true)
                promise("Worse sleep and a shorter attention span", bad: true)
            }
            SectionLabel(text: "Sign here")
            ZStack {
                RoundedRectangle(cornerRadius: 16).fill(Theme.card)
                Canvas { ctx, _ in
                    for l in lines where l.count > 1 {
                        var p = Path(); p.addLines(l)
                        ctx.stroke(p, with: .color(Theme.ink), style: StrokeStyle(lineWidth: 3, lineCap: .round, lineJoin: .round))
                    }
                }
                if lines.isEmpty {
                    Text("Draw your signature").font(Theme.body(15)).foregroundStyle(Theme.muted)
                }
            }
            .frame(height: 140)
            .gesture(DragGesture(minimumDistance: 0)
                .onChanged { v in
                    if !isDrawing || lines.isEmpty {
                        isDrawing = true
                        lines.append([v.location])
                    } else {
                        lines[lines.count - 1].append(v.location)
                    }
                }
                .onEnded { _ in
                    isDrawing = false
                    state.store.signatureDone = !lines.isEmpty
                })
            if !lines.isEmpty {
                Button("Clear signature") { lines = []; isDrawing = false; state.store.signatureDone = false; held = false }
                    .buttonStyle(GhostButton())
            }
            if state.store.signatureDone {
                HoldPad(seconds: 5, title: "Hold for 5 seconds to commit") { held = true }
                    .frame(maxWidth: .infinity)
            }
        } footer: {
            Button("I commit", action: next)
                .buttonStyle(PrimaryButton(enabled: held)).disabled(!held)
        }
    }

    private func promise(_ t: String, bad: Bool = false) -> some View {
        Label(t, systemImage: bad ? "exclamationmark.triangle.fill" : "checkmark.circle.fill")
            .font(Theme.body(15))
            .foregroundStyle(bad ? Theme.warn : Theme.good)
    }
}

// MARK: - Why CalmFeed sticks & StoreKit 2 Pro Paywall

struct ReviewsPage: View {
    let next: () -> Void
    private let pillars: [(String, String, String)] = [
        ("hand.raised.fill", "Intentional friction",
         "Raising a daily limit requires typing a commitment sentence and waiting \(AppState.raiseWaitSeconds) seconds, giving impulse time to pass."),
        ("rectangle.stack.fill", "Clean feeds, zero short-form traps",
         "Open the people and messages you came for inside CalmFeed's filtered web view, with short-video shelves hidden and a live session clock."),
        ("lock.shield.fill", "Private on your device",
         "Your schedules, limits, badges, and sleep rules are stored locally on your phone with no tracking servers or ad profiles.")
    ]

    var body: some View {
        OBPage {
            OBTitle(text: "Built to actually stick.",
                    sub: "Designed around calm defaults and honest friction rather than willpower alone.")
            ForEach(pillars, id: \.1) { symbol, title, detail in
                Card {
                    HStack(spacing: 12) {
                        Image(systemName: symbol)
                            .font(.system(size: 20, weight: .semibold))
                            .foregroundStyle(.white)
                            .frame(width: 40, height: 40)
                            .background(Circle().fill(Theme.accent))
                        Text(title).font(Theme.head(17)).foregroundStyle(Theme.ink)
                    }
                    Text(detail).font(Theme.body(15)).foregroundStyle(Theme.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }
}

struct PaywallPage: View {
    @EnvironmentObject var state: AppState
    @EnvironmentObject var storeKit: StoreKitManager
    let next: () -> Void
    var isModal: Bool = false

    @State private var yearly = true
    @State private var legalDoc: LegalDoc? = nil
    @State private var showOfferCode = false
    @State private var restoreBanner: String? = nil

    private var selectedProduct: Product? {
        yearly ? (storeKit.yearlyProduct ?? storeKit.products.first)
               : (storeKit.monthlyProduct ?? storeKit.products.last)
    }

    var body: some View {
        OBPage {
            OBTitle(text: "CalmFeed Pro",
                    sub: "Support CalmFeed and unlock every pro feature with an optional subscription, or continue on the Free plan.")
            Card {
                feature("All 8 clean-feed browsers & custom filters")
                feature("Hard Mode and full Sleep Mode schedules")
                feature("Family profiles for up to 5 children")
                feature("Weekly recaps and all 12 milestone badges")
            }

            if storeKit.isLoading && storeKit.products.isEmpty {
                HStack(spacing: 10) {
                    ProgressView()
                    Text("Loading App Store plans…").font(Theme.body(14)).foregroundStyle(Theme.muted)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 16)
            } else if !storeKit.products.isEmpty {
                if let y = storeKit.yearlyProduct {
                    plan(true, y.displayName.isEmpty ? "Yearly" : y.displayName,
                         "\(y.displayPrice) / year", "Best value")
                }
                if let m = storeKit.monthlyProduct {
                    plan(false, m.displayName.isEmpty ? "Monthly" : m.displayName,
                         "\(m.displayPrice) / month", nil)
                }
            } else {
                Card {
                    Label("App Store plans unavailable right now", systemImage: "wifi.exclamationmark")
                        .font(Theme.head(15)).foregroundStyle(Theme.ink)
                    Text(storeKit.statusMessage ?? "You can use CalmFeed on the Free plan now and upgrade anytime in Settings once connected to the App Store.")
                        .font(Theme.body(13)).foregroundStyle(Theme.muted)
                        .fixedSize(horizontal: false, vertical: true)
                    Button("Retry loading plans") {
                        Task { await storeKit.loadProducts() }
                    }
                    .font(Theme.head(14)).foregroundStyle(Theme.accent)
                }
            }

            if let msg = restoreBanner ?? storeKit.statusMessage, !storeKit.products.isEmpty {
                Text(msg).font(Theme.body(13)).foregroundStyle(Theme.accent)
            }

            Text("Payment is charged to your Apple Account at confirmation of purchase. Subscriptions renew automatically unless canceled at least 24 hours before the end of the current period. Manage or cancel anytime in Apple Account Settings.")
                .font(Theme.body(11)).foregroundStyle(Theme.muted)
                .fixedSize(horizontal: false, vertical: true)

            HStack(spacing: 14) {
                Button("Restore purchases") {
                    Task {
                        let msg = await storeKit.restorePurchases()
                        state.syncProEntitlement(storeKit.isPro)
                        restoreBanner = msg
                        if storeKit.isPro { next() }
                    }
                }
                Button("Redeem code") { showOfferCode = true }
                Spacer()
                Button("Terms") { legalDoc = .terms }
                Button("Privacy") { legalDoc = .privacy }
            }
            .font(Theme.body(12)).foregroundStyle(Theme.accent)
        } footer: {
            if let product = selectedProduct {
                Button(storeKit.isPurchasing ? "Processing…" : "Subscribe · \(product.displayPrice)") {
                    Task {
                        let ok = await storeKit.purchase(product)
                        state.syncProEntitlement(storeKit.isPro)
                        if ok { next() }
                    }
                }
                .buttonStyle(PrimaryButton(enabled: !storeKit.isPurchasing))
                .disabled(storeKit.isPurchasing)
            }
            Button(isModal ? "Keep using Free plan" : "Continue with Free plan", action: next)
                .buttonStyle(selectedProduct == nil ? AnyButtonStyle(PrimaryButton()) : AnyButtonStyle(GhostButton()))
        }
        .task {
            if storeKit.products.isEmpty {
                await storeKit.loadProducts()
            }
        }
        .offerCodeRedemption(isPresented: $showOfferCode) { _ in
            Task {
                await storeKit.refreshEntitlements()
                state.syncProEntitlement(storeKit.isPro)
            }
        }
        .sheet(item: $legalDoc) { doc in LegalDocumentSheet(doc: doc) }
    }

    private func feature(_ t: String) -> some View {
        Label(t, systemImage: "checkmark").font(Theme.body(15))
    }

    private func plan(_ y: Bool, _ t: String, _ price: String, _ tag: String?) -> some View {
        let on = yearly == y
        return Button { yearly = y } label: {
            HStack {
                Image(systemName: on ? "largecircle.fill.circle" : "circle").foregroundStyle(Theme.accent)
                VStack(alignment: .leading) {
                    Text(t).font(Theme.head(17))
                    Text(price).font(Theme.body(14)).foregroundStyle(Theme.muted)
                }
                Spacer()
                if let tag { Pill(text: tag, color: Theme.good) }
            }
            .padding(16)
            .background(RoundedRectangle(cornerRadius: 18).fill(Theme.card))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(on ? Theme.accent : .clear, lineWidth: 2))
        }
        .foregroundStyle(Theme.ink)
    }
}

/// Type-erased ButtonStyle helper for clean conditional button styling.
private struct AnyButtonStyle: ButtonStyle {
    private let makeBodyClosure: (Configuration) -> AnyView
    init<S: ButtonStyle>(_ style: S) {
        self.makeBodyClosure = { AnyView(style.makeBody(configuration: $0)) }
    }
    func makeBody(configuration: Configuration) -> some View {
        makeBodyClosure(configuration)
    }
}

// MARK: - Building, try it

struct BuildingPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var progress = 0.0
    private let tasks = ["Shielding your apps", "Applying feed filters", "Setting your limits", "Preparing your sleep plan"]

    var body: some View {
        VStack(spacing: 28) {
            Spacer()
            ZStack {
                Circle().stroke(.white.opacity(0.15), lineWidth: 16)
                Circle().trim(from: 0, to: progress)
                    .stroke(Theme.calmGradient, style: StrokeStyle(lineWidth: 16, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                Text("\(Int(progress * 100))%").font(Theme.title(40))
            }
            .frame(width: 190, height: 190)
            Text("Building your setup…").font(Theme.title(26))
            VStack(alignment: .leading, spacing: 12) {
                ForEach(Array(tasks.enumerated()), id: \.offset) { i, t in
                    let done = progress >= Double(i + 1) / Double(tasks.count)
                    Label(t, systemImage: done ? "checkmark.circle.fill" : "circle.dotted")
                        .font(Theme.body(17)).opacity(done ? 1 : 0.5)
                }
            }
            Spacer()
        }
        .foregroundStyle(.white)
        .frame(maxWidth: .infinity)
        .task {
            while !Task.isCancelled && progress < 1 {
                try? await Task.sleep(nanoseconds: 50_000_000)
                guard !Task.isCancelled else { return }
                progress = min(1, progress + 0.015)
            }
            guard !Task.isCancelled else { return }
            try? await Task.sleep(nanoseconds: 600_000_000)
            guard !Task.isCancelled else { return }
            next()
        }
    }
}

struct TryItPage: View {
    @EnvironmentObject var state: AppState
    let done: () -> Void
    @State private var opened: Platform?
    @State private var pulse = false

    var body: some View {
        let first = state.store.selectedApps.first ?? .instagram
        VStack(spacing: 24) {
            Spacer()
            Text(opened == nil ? "Tap \(first.name) to try it out" : "That's your clean \(first.name).")
                .font(Theme.title(28)).multilineTextAlignment(.center)
            if opened == nil {
                Button { withAnimation(.spring) { opened = first } } label: {
                    AppBadge(platform: first, size: 110)
                        .scaleEffect(pulse ? 1.07 : 1)
                        .shadow(color: first.tint.opacity(0.5), radius: pulse ? 24 : 8)
                }
                .onAppear { withAnimation(.easeInOut(duration: 0.9).repeatForever()) { pulse = true } }
                Text("CalmFeed opens a calmer, filtered feed inside the app with a live timer.")
                    .font(Theme.body(15)).foregroundStyle(Theme.muted).multilineTextAlignment(.center)
            } else {
                VStack(alignment: .leading, spacing: 12) {
                    Label("No \(first.shortForm)", systemImage: "xmark.circle.fill")
                    Label("No suggested posts", systemImage: "xmark.circle.fill")
                    Label("No ads", systemImage: "xmark.circle.fill")
                    Label("Friends and messages stay", systemImage: "checkmark.circle.fill").foregroundStyle(Theme.good)
                }
                .font(Theme.head(18))
                Card {
                    Label("Swipe left or right on Home", systemImage: "hand.draw.fill").font(Theme.head(16))
                    Text("Switch quickly between Home, Feeds, Limits, Sleep, and You.").font(Theme.body(14)).foregroundStyle(Theme.muted)
                }
            }
            Spacer()
            if opened != nil {
                Button("Go to Home", action: done).buttonStyle(PrimaryButton())
            }
        }
        .padding(24)
        .foregroundStyle(Theme.ink)
    }
}
