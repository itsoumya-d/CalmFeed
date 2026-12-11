import SwiftUI

/// The five sections of the main app, reached from the bottom bar (or by swiping).
enum MainTab: String, CaseIterable, Identifiable {
    case home, feeds, limits, sleep, you
    var id: String { rawValue }

    var title: String {
        switch self {
        case .home: return "Home"
        case .feeds: return "Feeds"
        case .limits: return "Limits"
        case .sleep: return "Sleep"
        case .you: return "You"
        }
    }

    var symbol: String {
        switch self {
        case .home: return "shield.lefthalf.filled"
        case .feeds: return "rectangle.stack.fill"
        case .limits: return "hourglass"
        case .sleep: return "moon.fill"
        case .you: return "person.crop.circle.fill"
        }
    }

    /// `--tab home|feeds|limits|sleep|you`, or `--open <screen>` (which lands on You).
    static var launchTab: MainTab {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "--tab"), i + 1 < args.count, let t = MainTab(rawValue: args[i + 1]) { return t }
        if args.contains("--open") { return .you }
        return .home
    }
}

struct MainView: View {
    @EnvironmentObject var state: AppState
    @State private var tab: MainTab = MainTab.launchTab

    var body: some View {
        ZStack(alignment: .bottom) {
            Theme.background.ignoresSafeArea()
            pages
            TabBar(tab: $tab)
        }
        .overlay { HomeTourOverlay(tab: $tab) }
        .animation(.easeInOut(duration: 0.3), value: state.store.tutorialStep)
        .overlay {
            if let p = state.shieldedApp {
                ShieldOverlay(platform: p)
                    .transition(.opacity)
            }
        }
        .fullScreenCover(item: $state.activeFeed) { p in
            CleanFeedView(platform: p).environmentObject(state)
        }
        .animation(.easeInOut(duration: 0.25), value: state.shieldedApp)
    }

    @ViewBuilder private var pages: some View {
        if state.store.swipeMode {
            TabView(selection: $tab) {
                ForEach(MainTab.allCases) { t in
                    page(for: t).tag(t)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
        } else {
            page(for: tab)
        }
    }

    @ViewBuilder private func page(for t: MainTab) -> some View {
        switch t {
        case .home: HomePage(goTo: { tab = $0 })
        case .feeds: FeedsPage()
        case .limits: LimitsPage()
        case .sleep: SleepPage()
        case .you: YouPage()
        }
    }
}

struct TabBar: View {
    @Binding var tab: MainTab

    var body: some View {
        HStack(spacing: 0) {
            ForEach(MainTab.allCases) { t in
                Button {
                    withAnimation(.easeInOut(duration: 0.25)) { tab = t }
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: t.symbol).font(.system(size: 20, weight: .semibold))
                        Text(t.title).font(Theme.caps(10))
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .foregroundStyle(tab == t ? Theme.accent : Theme.muted)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 8)
        .padding(.top, 4)
        .background(.ultraThinMaterial, ignoresSafeAreaEdges: .bottom)
        .overlay(alignment: .top) { Divider() }
    }
}

// MARK: - Shared page pieces

/// A scrolling page with a big title, used by every main section.
struct PageScroll<Content: View>: View {
    let title: String
    var sub: String? = nil
    var trailingSymbol: String? = nil
    var trailingAction: (() -> Void)? = nil
    @ViewBuilder var content: Content

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(alignment: .leading, spacing: 16) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(title).font(Theme.title(32)).foregroundStyle(Theme.ink)
                        if let sub {
                            Text(sub).font(Theme.body(15)).foregroundStyle(Theme.muted)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    }
                    Spacer()
                    if let trailingSymbol, let trailingAction {
                        Button(action: trailingAction) {
                            Image(systemName: trailingSymbol)
                                .font(.system(size: 19, weight: .semibold))
                                .frame(width: 42, height: 42)
                                .background(Circle().fill(Theme.card))
                        }
                        .foregroundStyle(Theme.ink)
                    }
                }
                .padding(.top, 8)
                content
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 110)
        }
        .background(Theme.background.ignoresSafeArea())
    }
}

struct ProgressBar: View {
    let value: Double
    var color: Color = Theme.accent
    var height: CGFloat = 8

    var body: some View {
        GeometryReader { g in
            ZStack(alignment: .leading) {
                Capsule().fill(Theme.cardAlt)
                Capsule().fill(color)
                    .frame(width: value <= 0 ? 0 : max(height, g.size.width * min(1, value)))
            }
        }
        .frame(height: height)
    }
}

/// Shown when a whole-phone lock (sleep, focus, downtime) is running.
struct LockBanner: View {
    @EnvironmentObject var state: AppState
    let reason: String

    var body: some View {
        HStack(spacing: 14) {
            Image(systemName: icon).font(.system(size: 26, weight: .bold))
            VStack(alignment: .leading, spacing: 2) {
                Text(reason).font(Theme.head(17))
                Text(detail).font(Theme.body(13)).opacity(0.75)
            }
            Spacer()
        }
        .foregroundStyle(.white)
        .padding(16)
        .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Theme.storyGradient))
    }

    private var icon: String {
        if state.focusActive { return "scope" }
        if state.downtimeActive { return "pause.circle.fill" }
        return state.sleepPhase == .morning ? "sunrise.fill" : "moon.zzz.fill"
    }

    private var detail: String {
        if state.focusActive, let f = state.store.focusUntil { return "Every app is locked until \(f.shortTime)." }
        if state.downtimeActive, let d = state.store.downtimeUntil { return "Apps are paused until \(d.shortTime)." }
        switch state.sleepPhase {
        case .windDown: return "Bedtime is \(timeString(minutesOfDay: state.store.bedtime)). Apps are locked."
        case .asleep: return "Apps unlock when you start your day."
        case .morning: return "A calm start. Apps open after your morning lock."
        case .none: return ""
        }
    }
}

/// The lock screen a blocked app shows. On a real iPhone Screen Time draws this; here it is simulated.
struct ShieldOverlay: View {
    @EnvironmentObject var state: AppState
    let platform: Platform

    var body: some View {
        ZStack {
            Theme.storyGradient.ignoresSafeArea()
            VStack(spacing: 16) {
                Spacer()
                ZStack(alignment: .bottomTrailing) {
                    ZStack {
                        Circle().fill(.white.opacity(0.1)).frame(width: 140, height: 140)
                        Image(systemName: "shield.lefthalf.filled").font(.system(size: 64, weight: .bold))
                    }
                    AppBadge(platform: platform, size: 46).offset(x: 6, y: 6)
                }
                Text("\(platform.name) is locked").font(Theme.title(30)).multilineTextAlignment(.center)
                Text(reason).font(Theme.body(16)).opacity(0.75).multilineTextAlignment(.center)
                Spacer()
                if !state.feedBlocked(platform) {
                    Button("Open the clean feed") {
                        state.shieldedApp = nil
                        state.activeFeed = platform
                    }
                    .buttonStyle(PrimaryButton())
                }
                if canPost {
                    Button(postLabel) { startPost() }
                        .buttonStyle(PrimaryButton(color: .white.opacity(0.18)))
                }
                Button("Close") { state.shieldedApp = nil }.buttonStyle(GhostButton())
                Text("Simulated: on a real iPhone, Screen Time shows this over the app itself.")
                    .font(Theme.body(12)).opacity(0.5).multilineTextAlignment(.center)
            }
            .padding(24)
            .foregroundStyle(.white)
        }
    }

    private var reason: String {
        if let r = state.feedBlockReason(platform) { return r + "." }
        return "Your shield keeps the real app closed. The clean feed has your people without the endless parts."
    }

    private var canPost: Bool {
        !state.store.jailed.contains(platform) && state.globalLockReason == nil && !state.postModeActive
    }

    private var postLabel: String {
        state.store.hardMode
            ? "Post Mode · \(AppState.hardModeBreakMinutes) min (\(state.postModesLeft) left today)"
            : "Post Mode · 10 minutes to post"
    }

    private func startPost() {
        state.startPostMode(platform, minutes: 10)
        if state.postModeActive {
            state.shieldedApp = nil
            state.alert = AlertItem(title: "\(platform.name) is unlocked",
                                    message: "You have \(state.postModeLeft / 60) minutes to post. It locks again by itself. (Simulated: the real app isn't opened.)")
        }
    }
}

/// Lets sheets and covers show the app's alerts too.
struct StateAlert: ViewModifier {
    @EnvironmentObject var state: AppState
    func body(content: Content) -> some View {
        content.alert(item: $state.alert) { a in
            Alert(title: Text(a.title), message: Text(a.message), dismissButton: .default(Text("OK")))
        }
    }
}

/// A switch row used across the main app.
struct SettingToggle: View {
    let title: String
    var sub: String = ""
    @Binding var isOn: Bool

    var body: some View {
        Toggle(isOn: $isOn) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(Theme.body(16)).foregroundStyle(Theme.ink)
                if !sub.isEmpty {
                    Text(sub).font(Theme.body(13)).foregroundStyle(Theme.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
        .tint(Theme.accent)
    }
}
