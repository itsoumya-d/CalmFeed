import SwiftUI

// MARK: - Who is this for?

struct WhoPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void

    var body: some View {
        OBPage {
            OBTitle(text: "Who is this for?", sub: "We'll shape the setup around it.")
            option(.me, "person.fill", "Just me", "Calm my own phone.")
            option(.family, "figure.2.and.child.holdinghands", "Me and my family", "Protect my children's phones too.")
            option(.child, "figure.child", "I'm a child", "A parent gave me a code.")
            if state.store.audience == .child {
                VStack(alignment: .leading, spacing: 8) {
                    SectionLabel(text: "Parent code")
                    TextField("6-letter code", text: $state.store.parentCode)
                        .textInputAutocapitalization(.characters)
                        .autocorrectionDisabled()
                        .font(Theme.head(22))
                        .padding(14)
                        .background(RoundedRectangle(cornerRadius: 14).fill(Theme.card))
                    Text("Ask your parent to open CalmFeed → Family to find it.")
                        .font(Theme.body(13)).foregroundStyle(Theme.muted)
                }
            }
        } footer: {
            Button("Continue", action: next)
                .buttonStyle(PrimaryButton(enabled: canGo))
                .disabled(!canGo)
        }
    }

    private var canGo: Bool { state.store.audience != .child || state.store.parentCode.count >= 6 }

    private func option(_ a: Audience, _ s: String, _ t: String, _ d: String) -> some View {
        let on = state.store.audience == a
        return Button { state.store.audience = a } label: {
            HStack(spacing: 14) {
                Image(systemName: s).font(.system(size: 24)).frame(width: 40)
                VStack(alignment: .leading, spacing: 2) {
                    Text(t).font(Theme.head(18))
                    Text(d).font(Theme.body(14)).foregroundStyle(Theme.muted)
                }
                Spacer()
                Image(systemName: on ? "checkmark.circle.fill" : "circle")
                    .font(.system(size: 22)).foregroundStyle(on ? Theme.accent : Theme.muted)
            }
            .padding(16)
            .background(RoundedRectangle(cornerRadius: 18).fill(Theme.card))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(on ? Theme.accent : .clear, lineWidth: 2))
        }
        .foregroundStyle(Theme.ink)
    }
}

struct FamilySetupPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void

    var body: some View {
        OBPage {
            if state.store.audience == .child {
                OBTitle(text: "You're linked.", sub: "Your parent sets which apps are calm on this phone. You'll see \"Locked by your parent\" when something is off-limits.")
                Card {
                    Label("Parent code \(state.store.parentCode.uppercased())", systemImage: "link")
                        .font(Theme.head(17))
                    Text("Waiting for your parent to approve…").font(Theme.body(14)).foregroundStyle(Theme.muted)
                }
            } else {
                OBTitle(text: "How many children?", sub: "You can add or remove them later in Family.")
                HStack(spacing: 10) {
                    ForEach(1...5, id: \.self) { n in
                        let on = state.store.childrenCount == n
                        Button { state.store.childrenCount = n } label: {
                            Text("\(n)").font(Theme.title(26))
                                .frame(maxWidth: .infinity).frame(height: 64)
                                .background(RoundedRectangle(cornerRadius: 16).fill(on ? Theme.accent : Theme.card))
                                .foregroundStyle(on ? .white : Theme.ink)
                        }
                    }
                }
                Card {
                    Label("How it works", systemImage: "info.circle.fill").font(Theme.head(16))
                    Text("Each child gets a code. They enter it on their phone and you control their apps from yours.")
                        .font(Theme.body(14)).foregroundStyle(Theme.muted)
                }
            }
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }
}

// MARK: - Goals and hours

struct GoalsPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    static let options: [(String, String)] = [
        ("Be with the people I love", "heart.fill"),
        ("Move my body", "figure.run"),
        ("Make something", "paintbrush.fill"),
        ("Focus on work or study", "book.fill"),
        ("Sleep better", "bed.double.fill"),
        ("Become an astronaut", "airplane"),
        ("Dream bigger", "sparkles")
    ]

    var body: some View {
        OBPage {
            OBTitle(text: "What would you do with more time?", sub: "Pick as many as you like.")
            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                ForEach(Self.options, id: \.0) { o in
                    let on = state.store.goals.contains(o.0)
                    Button {
                        if on { state.store.goals.removeAll { $0 == o.0 } } else { state.store.goals.append(o.0) }
                    } label: {
                        VStack(alignment: .leading, spacing: 10) {
                            Image(systemName: o.1).font(.system(size: 22))
                            Text(o.0).font(Theme.head(15)).multilineTextAlignment(.leading)
                            Spacer(minLength: 0)
                        }
                        .padding(14)
                        .frame(maxWidth: .infinity, minHeight: 104, alignment: .leading)
                        .background(RoundedRectangle(cornerRadius: 18).fill(on ? Theme.accent : Theme.card))
                        .foregroundStyle(on ? .white : Theme.ink)
                    }
                }
            }
            TextField("Something else…", text: $state.store.customGoal)
                .font(Theme.body(16))
                .padding(14)
                .background(RoundedRectangle(cornerRadius: 14).fill(Theme.card))
        } footer: {
            Button("Continue", action: next)
                .buttonStyle(PrimaryButton(enabled: canGo)).disabled(!canGo)
        }
    }
    private var canGo: Bool { !state.store.goals.isEmpty || !state.store.customGoal.isEmpty }
}

struct HoursPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var body: some View {
        OBPage {
            OBTitle(text: "How many hours a day on social apps?", sub: "A guess is fine. Your phone's Screen Time can tell you.")
            VStack(spacing: 6) {
                Text(String(format: "%.1f", state.store.hoursPerDay))
                    .font(.system(size: 88, weight: .heavy, design: .rounded))
                    .contentTransition(.numericText())
                Text("hours a day").font(Theme.head(18)).foregroundStyle(Theme.muted)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 20)
            Slider(value: $state.store.hoursPerDay, in: 0.5...12, step: 0.5)
            HStack {
                Text("30 min"); Spacer(); Text("12 hours")
            }.font(Theme.body(13)).foregroundStyle(Theme.muted)
            Stepper("Your age: \(state.store.age)", value: $state.store.age, in: 10...90)
                .font(Theme.head(16))
                .padding(14)
                .background(RoundedRectangle(cornerRadius: 14).fill(Theme.card))
        } footer: {
            Button("See what it costs", action: next).buttonStyle(PrimaryButton())
        }
    }
}

// MARK: - Results

struct ResultHoursPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var body: some View {
        let h = state.store.hoursPerDay
        let years = h * 365 * Double(max(0, 80 - state.store.age)) / 24 / 365
        OBPage {
            OBTitle(text: "Here's the cost.")
            Card {
                Text(String(format: "%.1f hrs/day", h)).font(Theme.title(40)).foregroundStyle(Theme.bad)
                Text(String(format: "That's %.0f hours a year, or %.0f full days.", h * 365, h * 365 / 24))
                    .font(Theme.body(16))
            }
            Card {
                SectionLabel(text: "What your time is worth")
                Stepper("$\(state.store.hourValue) an hour", value: $state.store.hourValue, in: 5...500, step: 5)
                    .font(Theme.head(17))
                Text("≈ $\(Int(h * 365) * state.store.hourValue) a year handed to the feeds")
                    .font(Theme.head(20)).foregroundStyle(Theme.warn)
            }
            Card {
                SectionLabel(text: "Over your lifetime")
                Text(String(format: "%.1f years", years)).font(Theme.title(34))
                Text("of waking life, if nothing changes.").font(Theme.body(15)).foregroundStyle(Theme.muted)
            }
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }
}

struct LifeWeeksPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var body: some View {
        let total = 80 * 52
        let lived = min(total, state.store.age * 52)
        let left = total - lived
        let lost = Int(Double(left) * state.store.hoursPerDay / 16)
        OBPage {
            OBTitle(text: "Your life in weeks.", sub: "Each dot is one week of an 80-year life.")
            Canvas { ctx, size in
                let cols = 52, rows = 80
                let cell = min(size.width / CGFloat(cols), size.height / CGFloat(rows))
                let dotSize = cell * 0.78
                var livedPath = Path()
                var aheadPath = Path()
                var lostPath = Path()
                for i in 0..<(cols * rows) {
                    let r = CGRect(x: CGFloat(i % cols) * cell, y: CGFloat(i / cols) * cell,
                                   width: dotSize, height: dotSize)
                    if i < lived {
                        livedPath.addEllipse(in: r)
                    } else if i >= total - lost {
                        lostPath.addEllipse(in: r)
                    } else {
                        aheadPath.addEllipse(in: r)
                    }
                }
                ctx.fill(livedPath, with: .color(.gray.opacity(0.45)))
                ctx.fill(aheadPath, with: .color(Theme.good))
                ctx.fill(lostPath, with: .color(Theme.bad))
            }
            .frame(height: 330)
            HStack(spacing: 14) {
                legend(.gray.opacity(0.45), "Lived")
                legend(Theme.good, "Ahead")
                legend(Theme.bad, "On feeds")
            }
            Text("\(lost) of your remaining \(left) weeks would go to scrolling.")
                .font(Theme.head(18))
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }
    private func legend(_ c: Color, _ t: String) -> some View {
        HStack(spacing: 6) { Circle().fill(c).frame(width: 10, height: 10); Text(t).font(Theme.body(13)) }
    }
}

struct GetBackPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var body: some View {
        let hoursYear = state.store.hoursPerDay * 365 * 0.6
        OBPage {
            OBTitle(text: "You could get back…", sub: "If CalmFeed cut your scrolling by 60%, in one year that's:")
            item("book.fill", "\(Int(hoursYear / 6)) books", "at six hours a book")
            item("figure.run", "\(Int(hoursYear / 0.5)) runs", "of thirty minutes")
            item("airplane", "\(Int(hoursYear / 10)) long flights", "of ten hours each")
            item("fork.knife", "\(Int(hoursYear)) dinners", "with people you love")
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }
    private func item(_ s: String, _ big: String, _ small: String) -> some View {
        HStack(spacing: 16) {
            Image(systemName: s).font(.system(size: 26)).foregroundStyle(Theme.accent).frame(width: 44)
            VStack(alignment: .leading) {
                Text(big).font(Theme.title(26))
                Text(small).font(Theme.body(14)).foregroundStyle(Theme.muted)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 18).fill(Theme.card))
    }
}

struct YearBackPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    @State private var shown = 0.0
    var body: some View {
        let target = state.store.hoursPerDay * 365 * 0.6
        OBPage {
            Spacer(minLength: 40)
            Text("In your first year").font(Theme.head(20)).foregroundStyle(Theme.muted)
                .frame(maxWidth: .infinity)
            Text("\(Int(shown))")
                .font(.system(size: 96, weight: .heavy, design: .rounded))
                .foregroundStyle(Theme.calmGradient)
                .contentTransition(.numericText())
                .frame(maxWidth: .infinity)
            Text("hours back").font(Theme.title(28)).frame(maxWidth: .infinity)
            Text("Time for \(state.store.goals.first?.lowercased() ?? "what matters").")
                .font(Theme.body(17)).foregroundStyle(Theme.muted)
                .frame(maxWidth: .infinity)
        } footer: {
            Button("Let's do it", action: next).buttonStyle(PrimaryButton())
        }
        .onAppear { withAnimation(.easeOut(duration: 1.6)) { shown = target } }
    }
}

// MARK: - Apps and comparison

struct PickAppsPage: View {
    @EnvironmentObject var state: AppState
    let next: () -> Void
    var body: some View {
        let n = state.store.selectedApps.count
        OBPage {
            OBTitle(text: "Which apps pull you in?", sub: "We'll lock these and give you clean versions inside CalmFeed.")
            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 18) {
                ForEach(Platform.allCases) { p in
                    let on = state.store.selectedApps.contains(p)
                    Button {
                        if on { state.store.selectedApps.removeAll { $0 == p } } else { state.store.selectedApps.append(p) }
                    } label: {
                        VStack(spacing: 6) {
                            ZStack(alignment: .topTrailing) {
                                AppBadge(platform: p, size: 62, dimmed: !on)
                                if on {
                                    Image(systemName: "checkmark.circle.fill")
                                        .font(.system(size: 20)).foregroundStyle(.white, Theme.good)
                                        .offset(x: 6, y: -6)
                                }
                            }
                            Text(p.name).font(Theme.body(12)).foregroundStyle(Theme.ink).lineLimit(1)
                        }
                    }
                }
            }
        } footer: {
            Button(n == 1 ? "Continue with 1 app" : "Continue with \(n) apps", action: next)
                .buttonStyle(PrimaryButton(enabled: n > 0)).disabled(n == 0)
        }
    }
}

struct ComparisonPage: View {
    let next: () -> Void
    private let rows: [(String, Bool, Bool)] = [
        ("Messages and friends", true, true),
        ("Posting your own photos", true, true),
        ("Endless short videos", true, false),
        ("Suggested posts from strangers", true, false),
        ("Ads in your feed", true, false),
        ("Autoplay", true, false),
        ("Daily limits that stick", false, true)
    ]
    var body: some View {
        OBPage {
            OBTitle(text: "Same friends. None of the pull.")
            VStack(spacing: 0) {
                HStack {
                    Text("").frame(maxWidth: .infinity, alignment: .leading)
                    Text("The app").font(Theme.caps(12)).frame(width: 70)
                    Text("CalmFeed").font(Theme.caps(12)).foregroundStyle(Theme.accent).frame(width: 80)
                }
                .padding(.vertical, 10)
                ForEach(rows, id: \.0) { r in
                    Divider()
                    HStack {
                        Text(r.0).font(Theme.body(15)).frame(maxWidth: .infinity, alignment: .leading)
                        mark(r.1).frame(width: 70)
                        mark(r.2).frame(width: 80)
                    }
                    .padding(.vertical, 12)
                }
            }
            .padding(.horizontal, 16)
            .background(RoundedRectangle(cornerRadius: 20).fill(Theme.card))
        } footer: {
            Button("Continue", action: next).buttonStyle(PrimaryButton())
        }
    }
    private func mark(_ on: Bool) -> some View {
        Image(systemName: on ? "checkmark.circle.fill" : "xmark.circle")
            .foregroundStyle(on ? Theme.good : Theme.muted)
            .font(.system(size: 20))
    }
}
