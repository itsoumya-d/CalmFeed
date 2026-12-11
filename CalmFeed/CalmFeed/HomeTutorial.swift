import SwiftUI

// Post-setup tour. The original's asset catalog names a tutorial shown after setup (fnd_6);
// its exact screens are unknown, so this tour, its order and all wording are CalmFeed's own.
//
// Driven by store.tutorialStep (no new saved fields):
//   1…5            one stop per tab, shown as a spotlight over the bottom bar
//   HomeTour.tryStep  the "tap an app to try it out" card on Home (the original's last setup line)
//   0              finished

enum HomeTour {
    static let tryStep = 9

    struct Stop {
        let tab: MainTab
        let symbol: String
        let title: String
        let text: String
    }

    static func stops(_ state: AppState) -> [Stop] {
        let s = state.store
        return [
            Stop(tab: .home, symbol: "shield.lefthalf.filled", title: "Your shield",
                 text: "The ring fills as you stay locked in today. The apps you picked stay blocked unless you open them through CalmFeed."),
            Stop(tab: .feeds, symbol: "rectangle.stack.fill", title: "Calm feeds",
                 text: "Open an app here to see just the people you follow. Short videos are always gone, and you choose what else to hide."),
            Stop(tab: .limits, symbol: "hourglass", title: "Limits and breaks",
                 text: "Give each app a daily allowance. Post Mode opens a short window to share something. Raising a limit means typing a sentence and waiting \(AppState.raiseWaitSeconds) seconds."),
            Stop(tab: .sleep, symbol: "moon.fill", title: "Sleep",
                 text: "Apps lock \(s.windDown) minutes before bed and stay locked for \(s.morningLock) minutes after you wake."),
            Stop(tab: .you, symbol: "person.crop.circle.fill", title: "You",
                 text: "Badges, your weekly recap, family and the inbox live here. Hard Mode and setting up again are in Settings.")
        ]
    }
}

struct HomeTourOverlay: View {
    @EnvironmentObject var state: AppState
    @Binding var tab: MainTab

    var body: some View {
        let stops = HomeTour.stops(state)
        let i = state.store.tutorialStep - 1
        if stops.indices.contains(i) {
            let stop = stops[i]
            GeometryReader { geo in
                let tabs = MainTab.allCases
                let idx = CGFloat(tabs.firstIndex(of: stop.tab) ?? 0)
                let column = (geo.size.width - 16) / CGFloat(tabs.count)
                let center = CGPoint(x: 8 + column * (idx + 0.5), y: geo.size.height - 30)
                let cardBottom = geo.size.height - 84

                ZStack(alignment: .topLeading) {
                    Spotlight(center: center, radius: 34)
                        .fill(Color.black.opacity(0.62), style: FillStyle(eoFill: true))
                        .contentShape(Rectangle())
                        .onTapGesture { advance(count: stops.count) }

                    Circle()
                        .stroke(Color.white, lineWidth: 2.5)
                        .frame(width: 68, height: 68)
                        .position(center)
                        .allowsHitTesting(false)

                    PointerTriangle()
                        .fill(Theme.card)
                        .frame(width: 24, height: 12)
                        .position(x: center.x, y: cardBottom + 6)
                        .allowsHitTesting(false)

                    VStack {
                        Spacer()
                        card(stop, index: i, count: stops.count)
                            .padding(.horizontal, 16)
                            .padding(.bottom, 84)
                    }
                    .frame(width: geo.size.width, height: geo.size.height)
                }
            }
            .onAppear { if tab != stop.tab { tab = stop.tab } }
            .transition(.opacity)
        }
    }

    private func card(_ stop: HomeTour.Stop, index: Int, count: Int) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 10) {
                Image(systemName: stop.symbol)
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(.white)
                    .frame(width: 38, height: 38)
                    .background(Circle().fill(Theme.accent))
                Text(stop.title).font(Theme.head(19)).foregroundStyle(Theme.ink)
                Spacer()
                Text("\(index + 1) of \(count)").font(Theme.caps(12)).foregroundStyle(Theme.muted)
            }
            Text(stop.text)
                .font(Theme.body(15))
                .foregroundStyle(Theme.ink.opacity(0.82))
                .fixedSize(horizontal: false, vertical: true)
            HStack(spacing: 6) {
                ForEach(0..<count, id: \.self) { d in
                    Capsule().fill(d == index ? Theme.accent : Theme.muted.opacity(0.3))
                        .frame(width: d == index ? 18 : 7, height: 7)
                }
                Spacer()
                Button { finish() } label: { Text("Skip tour") }
                    .buttonStyle(GhostButton())
                Button { advance(count: count) } label: {
                    Text(index == count - 1 ? "Got it" : "Next")
                        .font(Theme.head(16))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 22)
                        .padding(.vertical, 11)
                        .background(Capsule().fill(Theme.accent))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(18)
        .background(RoundedRectangle(cornerRadius: 24, style: .continuous).fill(Theme.card))
        .shadow(color: .black.opacity(0.25), radius: 18, y: 8)
    }

    private func advance(count: Int) {
        let nextStep = state.store.tutorialStep + 1
        guard nextStep <= count else { finish(); return }
        let target = HomeTour.stops(state)[nextStep - 1].tab
        withAnimation(.easeInOut(duration: 0.3)) {
            state.store.tutorialStep = nextStep
            tab = target
        }
    }

    private func finish() {
        withAnimation(.easeInOut(duration: 0.3)) {
            state.store.tutorialStep = HomeTour.tryStep
            tab = .home
        }
    }
}

/// A dim layer with a round hole over one tab of the bottom bar.
private struct Spotlight: Shape {
    var center: CGPoint
    var radius: CGFloat

    var animatableData: CGFloat {
        get { center.x }
        set { center.x = newValue }
    }

    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.addRect(rect.insetBy(dx: -400, dy: -400))
        p.addEllipse(in: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
        return p
    }
}

/// The little arrow under the tour card, pointing down at the highlighted tab.
private struct PointerTriangle: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.midX, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}
