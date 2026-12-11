import SwiftUI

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

// MARK: - Screen Time (simulated)

struct ScreenTimePage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var asking = false

    var body: some View {
        OBPage {
            OBTitle(text: "Connect Screen Time.", sub: "This lets CalmFeed lock the real apps. Your data never leaves your phone.")
            Image(systemName: state.store.screenTimeConnected ? "checkmark.shield.fill" : "hourglass.circle.fill")
                .font(.system(size: 90)).foregroundStyle(state.store.screenTimeConnected ? Theme.good : Theme.accent)
                .frame(maxWidth: .infinity).padding(.vertical, 20)
            Card {
                Label("Simulated in this preview", systemImage: "info.circle")
                    .font(Theme.head(15))
                Text("A real phone would show Apple's Screen Time permission here. This rebuild only pretends to connect.")
                    .font(Theme.body(14)).foregroundStyle(Theme.muted)
            }
        } footer: {
            if state.store.screenTimeConnected {
                Button("Continue", action: next).buttonStyle(PrimaryButton(color: Theme.good))
            } else {
                Button("Connect Screen Time") { asking = true }.buttonStyle(PrimaryButton())
            }
        }
        .alert("\"CalmFeed\" Would Like to Access Screen Time", isPresented: $asking) {
            Button("Don't Allow", role: .cancel) {}
            Button("Continue") { state.store.screenTimeConnected = true }
        } message: {
            Text("Providing access lets CalmFeed see and limit your app use. (Simulated.)")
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
    @State private var held = false

    var body: some View {
        OBPage {
            OBTitle(text: "Make it a promise.")
            Card {
                Text("I, the person holding this phone, commit to:").font(Theme.head(16))
                promise("Using my apps on purpose, not by habit")
                promise("Keeping the shield on")
                promise("Giving my time to \(state.store.goals.first?.lowercased() ?? "what matters")")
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
                    if v.translation == .zero || lines.isEmpty { lines.append([v.location]) }
                    else { lines[lines.count - 1].append(v.location) }
                }
                .onEnded { _ in state.store.signatureDone = !lines.isEmpty })
            if !lines.isEmpty {
                Button("Clear signature") { lines = []; state.store.signatureDone = false; held = false }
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

// MARK: - Reviews and paywall

struct ReviewsPage: View {
    let next: () -> Void
    private let reviews: [(String, String)] = [
        ("Got my evenings back", "I still talk to my friends. I just don't lose two hours to videos any more."),
        ("My kids noticed first", "Dinner is quieter. In a good way."),
        ("Finally sticks", "Other blockers I'd switch off in a minute. The hold and the waiting make me think twice.")
    ]
    var body: some View {
        OBPage {
            OBTitle(text: "You're not alone.", sub: "Over a million people use apps like this to take back their time.")
            HStack(spacing: 4) {
                ForEach(0..<5) { _ in Image(systemName: "star.fill").foregroundStyle(.yellow) }
                Text("4.8 average").font(Theme.head(16)).padding(.leading, 6)
            }
            ForEach(reviews, id: \.0) { r in
                Card {
                    Text(r.0).font(Theme.head(17))
                    Text(r.1).font(Theme.body(15)).foregroundStyle(Theme.muted)
                    Text("Sample review written for this preview").font(Theme.body(11)).foregroundStyle(Theme.muted.opacity(0.7))
                }
            }
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }
}

struct PaywallPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var yearly = true
    @State private var showPromo = false

    var body: some View {
        OBPage {
            OBTitle(text: "Unlock CalmFeed Pro", sub: "Try it free for 7 days. Cancel any time.")
            Card {
                feature("All 8 apps, clean")
                feature("Hard Mode and Sleep Mode")
                feature("Family controls for up to 5 children")
                feature("Weekly recap and every badge")
            }
            plan(true, "Yearly", "$—.— / year", "Best value")
            plan(false, "Monthly", "$—.— / month", nil)
            Text("Prices are placeholders. Nothing is charged in this preview.")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
            if showPromo {
                TextField("Promo code", text: $state.store.promoCode)
                    .textInputAutocapitalization(.characters)
                    .padding(12).background(RoundedRectangle(cornerRadius: 12).fill(Theme.card))
            } else {
                Button("Have a promo code?") { showPromo = true }.buttonStyle(GhostButton())
            }
        } footer: {
            Button("Start free trial") { state.store.isPro = true; next() }.buttonStyle(PrimaryButton())
            Button("The free plan is fine", action: next).buttonStyle(GhostButton())
        }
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

// MARK: - Widget, building, try it

struct WidgetPage: View {
    let next: () -> Void
    @State private var step = 0
    private let steps = [
        ("hand.tap.fill", "Touch and hold an empty spot on your Home Screen"),
        ("plus.circle.fill", "Tap the + button in the top corner"),
        ("magnifyingglass", "Search for CalmFeed"),
        ("square.grid.2x2.fill", "Pick the ring widget and tap Add")
    ]
    var body: some View {
        OBPage {
            OBTitle(text: "Add the widget.", sub: "See how locked in you are every time you unlock your phone.")
            Text("STEP \(step + 1) OF 4").font(Theme.caps(13)).foregroundStyle(Theme.accent)
            Image(systemName: steps[step].0).font(.system(size: 80)).foregroundStyle(Theme.accent)
                .frame(maxWidth: .infinity).padding(.vertical, 24)
                .id(step).transition(.scale.combined(with: .opacity))
            Text(steps[step].1).font(Theme.head(20)).frame(maxWidth: .infinity)
                .multilineTextAlignment(.center)
        } footer: {
            Button(step < 3 ? "Next step" : "Done") {
                if step < 3 { withAnimation { step += 1 } } else { next() }
            }.buttonStyle(PrimaryButton())
            Button("Skip", action: next).buttonStyle(GhostButton())
        }
    }
}

struct BuildingPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var progress = 0.0
    private let tasks = ["Locking your apps", "Cleaning your feeds", "Setting your limits", "Preparing your sleep plan"]
    private let timer = Timer.publish(every: 0.05, on: .main, in: .common).autoconnect()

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
        .onReceive(timer) { _ in
            guard progress < 1 else { return }
            progress = min(1, progress + 0.012)
            if progress >= 1 { DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) { next() } }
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
                Text("The real app stays locked. CalmFeed opens a calm version inside.")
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
                    Text("Left: blocking. Right: feed settings and family.").font(Theme.body(14)).foregroundStyle(Theme.muted)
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
