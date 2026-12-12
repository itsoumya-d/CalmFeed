import SwiftUI

/// First-run onboarding steps.
enum OBStep: Int, CaseIterable {
    case splash, story1, story2, story3, story4, story5
    case evidence1, evidence2, evidence3, quotes, solution
    case who, familySetup, goals, hours
    case resultHours, lifeWeeks, getBack, yearBack, couldHaveDone
    case apps, comparison, sleep, screenTime, pickerGuide, removeApps, hardMode, contract
    case reviews, paywall, widget, building, tryIt

    var dark: Bool {
        switch self {
        case .splash, .story1, .story2, .story3, .story4, .story5, .evidence1, .evidence2, .evidence3, .quotes, .building: return true
        default: return false
        }
    }
    /// Screens without the top bar.
    var bare: Bool { self == .splash || self == .building || self == .tryIt }
}

struct OnboardingFlow: View {
    @EnvironmentObject var state: AppState

    private var step: OBStep { OBStep(rawValue: state.store.onboardingStep) ?? .splash }

    var body: some View {
        ZStack {
            Rectangle()
                .fill(step.dark ? AnyShapeStyle(Theme.storyGradient) : AnyShapeStyle(Theme.background))
                .ignoresSafeArea()
            VStack(spacing: 0) {
                if !step.bare { topBar }
                page
                    .id(step)
                    .transition(.asymmetric(insertion: .move(edge: .trailing).combined(with: .opacity),
                                            removal: .move(edge: .leading).combined(with: .opacity)))
            }
        }
        .preferredColorScheme(step.dark ? .dark : nil)
        .animation(.easeInOut(duration: 0.3), value: step)
    }

    private var topBar: some View {
        HStack(spacing: 14) {
            Button { back() } label: {
                Image(systemName: "chevron.left").font(.system(size: 18, weight: .bold))
                    .frame(width: 36, height: 36)
            }
            .foregroundStyle(step.dark ? .white : Theme.ink)
            GeometryReader { g in
                ZStack(alignment: .leading) {
                    Capsule().fill((step.dark ? Color.white : Theme.ink).opacity(0.12))
                    Capsule().fill(step.dark ? Color.white : Theme.accent)
                        .frame(width: g.size.width * CGFloat(step.rawValue) / CGFloat(OBStep.allCases.count - 1))
                }
            }
            .frame(height: 6)
            Spacer().frame(width: 36)
        }
        .padding(.horizontal, 16)
        .padding(.top, 6)
    }

    @ViewBuilder private var page: some View {
        switch step {
        case .splash: SplashPage(next: next)
        case .story1: StoryPage(index: 1, symbol: "arrow.down.to.line.compact",
                                title: "The scroll never ends.",
                                text: "Feeds are built with no bottom. Somewhere in the endless stream, the worst of the internet finds you.", next: next)
        case .story2: StoryPage(index: 2, symbol: "hourglass",
                                title: "Minutes become years.",
                                text: "A few minutes here and there quietly add up to a big part of your life.", next: next)
        case .story3: StoryPage(index: 3, symbol: "heart",
                                title: "This isn't your fault.",
                                text: "You're not weak. You're up against rooms full of people paid to keep you watching.", next: next)
        case .story4: StoryPage(index: 4, symbol: "gearshape.2",
                                title: "It's designed to hold you.",
                                text: "Autoplay, endless video, picks made for you. Every part is tuned to stop you leaving.", next: next)
        case .story5: StoryChoicePage(next: next)
        case .evidence1: EvidencePage(number: 1,
                                      headline: "Heavy use is linked to lower mood",
                                      text: "Several large studies have found that people who spend many hours a day on social feeds report feeling worse, more often.",
                                      next: next, skip: { go(.solution) })
        case .evidence2: EvidencePage(number: 2,
                                      headline: "Short videos break attention",
                                      text: "Jumping between quick clips trains the brain to expect a new hit every few seconds. Longer tasks start to feel harder.",
                                      next: next, skip: { go(.solution) })
        case .evidence3: EvidencePage(number: 3,
                                      headline: "The people who build it limit it at home",
                                      text: "Many who work on these apps say they keep their own children away from them, or set strict rules.",
                                      next: next, skip: { go(.solution) })
        case .quotes: QuotesPage(next: next)
        case .solution: SolutionPage(next: next)
        case .who: WhoPage(next: next)
        case .familySetup: FamilySetupPage(next: next)
        case .goals: GoalsPage(next: next)
        case .hours: HoursPage(next: next)
        case .resultHours: ResultHoursPage(next: next)
        case .lifeWeeks: LifeWeeksPage(next: next)
        case .getBack: GetBackPage(next: next)
        case .yearBack: YearBackPage(next: next)
        case .couldHaveDone: CouldHaveDonePage(next: next)
        case .apps: PickAppsPage(next: next)
        case .comparison: ComparisonPage(next: next)
        case .sleep: SleepSetupPage(next: next)
        case .screenTime: ScreenTimePage(next: next)
        case .pickerGuide: PickerGuidePage(next: next)
        case .removeApps: RemoveAppsPage(next: next)
        case .hardMode: HardModePage(next: next)
        case .contract: ContractPage(next: next)
        case .reviews: ReviewsPage(next: next)
        case .paywall: PaywallPage(next: next)
        case .widget: WidgetShowcasePage(next: next)
        case .building: BuildingPage(next: next)
        case .tryIt: TryItPage(done: { state.finishSetup() })
        }
    }

    private func go(_ s: OBStep) { state.store.onboardingStep = s.rawValue }

    private func next() {
        var n = step.rawValue + 1
        if OBStep(rawValue: n) == .familySetup && state.store.audience == .me { n += 1 }
        state.store.onboardingStep = min(n, OBStep.allCases.count - 1)
    }

    private func back() {
        var n = step.rawValue - 1
        if OBStep(rawValue: n) == .familySetup && state.store.audience == .me { n -= 1 }
        state.store.onboardingStep = max(0, n)
    }
}

// MARK: - Shared page frame

struct OBPage<Content: View, Footer: View>: View {
    var dark = false
    @ViewBuilder var content: Content
    @ViewBuilder var footer: Footer

    var body: some View {
        VStack(spacing: 0) {
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 18) { content }
                    .padding(.horizontal, 24)
                    .padding(.top, 24)
                    .padding(.bottom, 20)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            VStack(spacing: 6) { footer }
                .padding(.horizontal, 24)
                .padding(.bottom, 12)
        }
        .foregroundStyle(dark ? Color.white : Theme.ink)
    }
}

struct OBTitle: View {
    let text: String
    var sub: String? = nil
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(text).font(Theme.title(32)).fixedSize(horizontal: false, vertical: true)
            if let sub { Text(sub).font(Theme.body(17)).opacity(0.7).fixedSize(horizontal: false, vertical: true) }
        }
    }
}

// MARK: - Story pages

struct SplashPage: View {
    let next: () -> Void
    @State private var show = false
    @State private var legalDoc: LegalDoc? = nil

    var body: some View {
        VStack(spacing: 22) {
            Spacer()
            ZStack {
                Circle().fill(Theme.calmGradient).frame(width: 130, height: 130)
                    .blur(radius: show ? 0 : 20)
                Image(systemName: "leaf.fill").font(.system(size: 58, weight: .bold)).foregroundStyle(.white)
            }
            .scaleEffect(show ? 1 : 0.6)
            Text("CalmFeed").font(Theme.title(40)).foregroundStyle(.white)
            Text("Keep the people. Lose the pull.")
                .font(Theme.body(18)).foregroundStyle(.white.opacity(0.7))
            Spacer()
            Button("Get started", action: next).buttonStyle(PrimaryButton(color: .white.opacity(0.18)))
                .padding(.horizontal, 24)
            HStack(spacing: 6) {
                Text("By continuing you agree to our")
                Button("Terms") { legalDoc = .terms }.underline()
                Text("and")
                Button("Privacy Policy") { legalDoc = .privacy }.underline()
            }
            .font(Theme.body(12)).foregroundStyle(.white.opacity(0.65)).padding(.bottom, 12)
        }
        .onAppear { withAnimation(.spring(response: 0.9, dampingFraction: 0.6)) { show = true } }
        .sheet(item: $legalDoc) { doc in LegalDocumentSheet(doc: doc) }
    }
}

struct StoryPage: View {
    let index: Int
    let symbol: String
    let title: String
    let text: String
    let next: () -> Void
    @State private var appear = false

    var body: some View {
        OBPage(dark: true) {
            Spacer(minLength: 40)
            Image(systemName: symbol)
                .font(.system(size: 64, weight: .semibold))
                .foregroundStyle(.white.opacity(0.9))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 30)
                .scaleEffect(appear ? 1 : 0.7).opacity(appear ? 1 : 0)
            Text(title).font(Theme.title(36))
            Text(text).font(Theme.body(19)).opacity(0.75)
        } footer: {
            HStack(spacing: 6) {
                ForEach(1...5, id: \.self) { i in
                    Capsule().fill(.white.opacity(i == index ? 1 : 0.25)).frame(width: i == index ? 22 : 8, height: 8)
                }
            }
            .padding(.bottom, 8)
            Button("Continue", action: next).buttonStyle(PrimaryButton(color: .white.opacity(0.18)))
        }
        .onAppear { withAnimation(.spring(response: 0.7)) { appear = true } }
    }
}

struct StoryChoicePage: View {
    let next: () -> Void
    var body: some View {
        OBPage(dark: true) {
            Spacer(minLength: 30)
            Text("You have two choices.").font(Theme.title(36))
            choice("1", "Keep scrolling", "Let the apps decide how your days go.", .white.opacity(0.08))
            choice("2", "Take your time back", "Keep the friends, messages and posting. Lose the endless feed.", Theme.accent.opacity(0.35))
        } footer: {
            Button("I choose my time", action: next).buttonStyle(PrimaryButton())
        }
    }
    private func choice(_ n: String, _ t: String, _ d: String, _ bg: Color) -> some View {
        HStack(alignment: .top, spacing: 14) {
            Text(n).font(Theme.title(26)).frame(width: 34)
            VStack(alignment: .leading, spacing: 4) {
                Text(t).font(Theme.head(20))
                Text(d).font(Theme.body(15)).opacity(0.7)
            }
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 20).fill(bg))
    }
}

struct EvidencePage: View {
    let number: Int
    let headline: String
    let text: String
    let next: () -> Void
    let skip: () -> Void

    var body: some View {
        OBPage(dark: true) {
            Text("THE EVIDENCE  0\(number) / 03").font(Theme.caps(13)).kerning(2).opacity(0.6)
            Text(headline).font(Theme.title(32))
            VStack(alignment: .leading, spacing: 14) {
                Image(systemName: "quote.opening").font(.system(size: 28)).opacity(0.5)
                Text(text).font(Theme.body(19))
                Text("Summary written by CalmFeed").font(Theme.body(13)).opacity(0.5)
            }
            .padding(22)
            .background(RoundedRectangle(cornerRadius: 24).fill(.white.opacity(0.08)))
        } footer: {
            Button(number == 3 ? "Show me the way out" : "Next", action: next).buttonStyle(PrimaryButton(color: .white.opacity(0.18)))
            if number < 3 {
                Button("I've seen enough", action: skip).buttonStyle(GhostButton())
            }
        }
    }
}

struct SolutionPage: View {
    let next: () -> Void
    var body: some View {
        OBPage {
            OBTitle(text: "Meet CalmFeed.", sub: "Your apps, without the parts made to trap you.")
            row("lock.shield.fill", "Lock the apps", "The real apps stay shut. A shield shows when you open them.")
            row("rectangle.stack.fill", "Use clean feeds instead", "Friends, messages and posting. No reels, no suggested posts, no ads.")
            row("moon.zzz.fill", "Protect your sleep", "Phones wind down before bed and stay calm when you wake.")
            row("figure.2.and.child.holdinghands", "Look after your family", "Set the same calm for your children from your phone.")
        } footer: {
            Button("Show me how", action: next).buttonStyle(PrimaryButton())
        }
    }
    private func row(_ s: String, _ t: String, _ d: String) -> some View {
        HStack(alignment: .top, spacing: 14) {
            Image(systemName: s).font(.system(size: 22)).foregroundStyle(Theme.accent).frame(width: 34)
            VStack(alignment: .leading, spacing: 3) {
                Text(t).font(Theme.head(18))
                Text(d).font(Theme.body(15)).foregroundStyle(Theme.muted)
            }
        }
    }
}
