import SwiftUI

/// You: weekly recap, badges, invite friends, family, inbox and a door to Settings.
struct YouPage: View {
    @EnvironmentObject var state: AppState
    @State private var showSettings = YouPage.launchOpen == "settings"
    @State private var showInbox = YouPage.launchOpen == "inbox"

    static var launchOpen: String? {
        #if DEBUG
        let args = ProcessInfo.processInfo.arguments
        guard let i = args.firstIndex(of: "--open"), i + 1 < args.count else { return nil }
        return args[i + 1]
        #else
        return nil
        #endif
    }
    @State private var badge: BadgeDef? = nil
    @State private var friendCode = ""

    var body: some View {
        PageScroll(title: "You", sub: "Your progress, your people and your settings.",
                   trailingSymbol: "gearshape.fill", trailingAction: { showSettings = true }) {
            recapCard
            badgesCard
            inviteCard
            FamilyCard()
            inboxRow
        }
        .sheet(isPresented: $showSettings) { SettingsPage().environmentObject(state) }
        .sheet(isPresented: $showInbox) { InboxSheet().environmentObject(state) }
        .sheet(item: $badge) { b in BadgeSheet(badge: b).environmentObject(state).presentationDetents([.medium]) }
    }

    // MARK: Weekly recap

    private var recapCard: some View {
        let week = state.last7
        let scored = week.filter { $0.score >= 0 }
        let avg = scored.isEmpty ? 0 : scored.reduce(0) { $0 + $1.score } / scored.count
        let minutes = week.reduce(0) { $0 + $1.minutes }
        let saved = week.reduce(0) { $0 + $1.protectedMinutes }
        return Card {
            HStack {
                Text("This week").font(Theme.head(19)).foregroundStyle(Theme.ink)
                Spacer()
                Pill(text: "\(state.lockedDays) LOCKED-IN DAYS", color: Theme.good)
            }
            HStack(alignment: .bottom, spacing: 8) {
                ForEach(week, id: \.day) { d in
                    VStack(spacing: 6) {
                        RoundedRectangle(cornerRadius: 6)
                            .fill(d.score < 0 ? Theme.cardAlt : (d.score >= 90 ? Theme.good : Theme.accent))
                            .frame(height: max(6, CGFloat(max(0, d.score)) * 0.9))
                        Text(dayLetter(d.day)).font(Theme.caps(10)).foregroundStyle(Theme.muted)
                    }
                    .frame(maxWidth: .infinity)
                }
            }
            .frame(height: 110)
            HStack {
                stat("\(avg)%", "average Locked In")
                stat("\(minutes)m", "spent in apps")
                stat("\(saved)m", "protected")
            }
            Text("Reclaimed since you started: \(state.reclaimedMinutes / 60)h \(state.reclaimedMinutes % 60)m")
                .font(Theme.body(13)).foregroundStyle(Theme.muted)
            TextField("One habit to keep next week", text: $state.store.weeklyHabit)
                .font(Theme.body(15))
                .padding(12)
                .background(RoundedRectangle(cornerRadius: 12).fill(Theme.cardAlt))
        }
    }

    private func stat(_ value: String, _ label: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(value).font(Theme.head(20)).monospacedDigit().foregroundStyle(Theme.ink)
            Text(label).font(Theme.body(11)).foregroundStyle(Theme.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func dayLetter(_ key: String) -> String {
        ThemeDateFormatters.narrowWeekday(forKey: key)
    }

    // MARK: Badges

    private var badgesCard: some View {
        Card {
            HStack {
                Text("Badges").font(Theme.head(19)).foregroundStyle(Theme.ink)
                Spacer()
                Text("\(state.earnedCount) of \(BadgeDef.all.count)").font(Theme.head(15)).foregroundStyle(Theme.accent)
            }
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 4), spacing: 14) {
                ForEach(BadgeDef.all) { b in
                    Button { badge = b } label: {
                        let got = state.earned(b)
                        VStack(spacing: 6) {
                            ZStack {
                                Circle().fill(got ? b.color.opacity(0.2) : Theme.cardAlt)
                                Image(systemName: got ? b.symbol : "lock.fill")
                                    .font(.system(size: got ? 22 : 16, weight: .semibold))
                                    .foregroundStyle(got ? b.color : Theme.muted)
                            }
                            .frame(width: 56, height: 56)
                            Text(b.name).font(Theme.body(10)).foregroundStyle(got ? Theme.ink : Theme.muted)
                                .lineLimit(2).multilineTextAlignment(.center)
                        }
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    // MARK: Invite

    private var inviteCard: some View {
        let myCode = state.activeInviteCode
        return Card {
            HStack(spacing: 14) {
                Image(systemName: "person.2.fill").font(.system(size: 26)).foregroundStyle(Theme.accent)
                VStack(alignment: .leading, spacing: 3) {
                    Text("Bring a friend").font(Theme.head(17)).foregroundStyle(Theme.ink)
                    Text("\(state.store.friendsJoined) connected · Your code: \(myCode)")
                        .font(Theme.body(13)).foregroundStyle(Theme.muted)
                }
            }
            ShareLink(item: "I'm taking my feeds back with CalmFeed. Use my invite code \(myCode) inside CalmFeed → You.") {
                Label("Share invite", systemImage: "square.and.arrow.up").frame(maxWidth: .infinity)
            }
            .buttonStyle(PrimaryButton(color: Theme.accent, enabled: true))
            HStack(spacing: 8) {
                TextField("Enter a friend's 6-letter code", text: $friendCode)
                    .textInputAutocapitalization(.characters)
                    .autocorrectionDisabled()
                    .font(Theme.body(14))
                    .padding(10)
                    .background(RoundedRectangle(cornerRadius: 10).fill(Theme.cardAlt))
                Button("Add") {
                    if state.redeemReferralCode(friendCode) {
                        friendCode = ""
                    }
                }
                .font(Theme.head(14))
                .disabled(friendCode.trimmingCharacters(in: .whitespaces).count < 6)
            }
            Text("Exchange 6-letter codes with friends on CalmFeed to track accountability badges together.")
                .font(Theme.body(11)).foregroundStyle(Theme.muted)
        }
    }

    // MARK: Inbox

    private var inboxRow: some View {
        Button { showInbox = true } label: {
            Card {
                HStack {
                    Image(systemName: "tray.full.fill").foregroundStyle(Theme.accent)
                    Text("Inbox").font(Theme.head(17)).foregroundStyle(Theme.ink)
                    Spacer()
                    if !state.store.inbox.isEmpty { Pill(text: "\(state.store.inbox.count)", color: Theme.accent) }
                    Image(systemName: "chevron.right").foregroundStyle(Theme.muted)
                }
            }
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Badge detail

struct BadgeSheet: View {
    @EnvironmentObject var state: AppState
    let badge: BadgeDef

    var body: some View {
        let got = state.earned(badge)
        let prog = state.progress(for: badge)
        VStack(spacing: 16) {
            ZStack {
                Circle().fill(got ? badge.color.opacity(0.2) : Theme.cardAlt)
                Image(systemName: got ? badge.symbol : "lock.fill")
                    .font(.system(size: 44, weight: .semibold))
                    .foregroundStyle(got ? badge.color : Theme.muted)
            }
            .frame(width: 110, height: 110)
            Text(badge.name).font(Theme.title(26)).foregroundStyle(Theme.ink)
            Text(badge.requirement).font(Theme.body(15)).foregroundStyle(Theme.muted).multilineTextAlignment(.center)
            ProgressBar(value: Double(min(prog, badge.goal)) / Double(max(1, badge.goal)), color: badge.color, height: 10)
            Text(got ? "Earned" : "\(min(prog, badge.goal)) of \(badge.goal)")
                .font(Theme.head(15)).foregroundStyle(got ? Theme.good : Theme.ink)
        }
        .padding(28)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Theme.background.ignoresSafeArea())
    }
}

// MARK: - Inbox

struct InboxSheet: View {
    @EnvironmentObject var state: AppState
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                if state.store.inbox.isEmpty {
                    Text("Nothing here yet. Reminders and recaps will show up here.")
                        .font(Theme.body(15)).foregroundStyle(Theme.muted)
                }
                ForEach(state.store.inbox) { n in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(n.title).font(Theme.head(16))
                        Text(n.body).font(Theme.body(14)).foregroundStyle(Theme.muted)
                        Text(n.at.shortTime).font(Theme.body(11)).foregroundStyle(Theme.muted)
                    }
                    .padding(.vertical, 4)
                }
            }
            .navigationTitle("Inbox")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Done") { dismiss() } }
                ToolbarItem(placement: .primaryAction) {
                    Button("Clear") { state.store.inbox.removeAll() }.disabled(state.store.inbox.isEmpty)
                }
            }
        }
    }
}

// MARK: - Family

struct FamilyCard: View {
    @EnvironmentObject var state: AppState
    @State private var newName = ""
    @State private var open: UUID? = nil

    var body: some View {
        Card {
            HStack {
                Image(systemName: "figure.2.and.child.holdinghands").foregroundStyle(Theme.good)
                Text("Family").font(Theme.head(19)).foregroundStyle(Theme.ink)
                Spacer()
                Text("\(state.store.children.count) of 5").font(Theme.body(13)).foregroundStyle(Theme.muted)
            }
            Text("Add a child, then enter their code in CalmFeed on their phone. You choose what they can open.")
                .font(Theme.body(13)).foregroundStyle(Theme.muted)
            ForEach($state.store.children) { $kid in
                childRow($kid)
                Divider()
            }
            if state.store.children.count < 5 {
                HStack {
                    TextField("Child's name", text: $newName)
                        .font(Theme.body(15))
                        .padding(10)
                        .background(RoundedRectangle(cornerRadius: 10).fill(Theme.cardAlt))
                    Button("Add") { add() }
                        .font(Theme.head(15))
                        .disabled(newName.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }

    private func childRow(_ kid: Binding<Child>) -> some View {
        let k = kid.wrappedValue
        return VStack(alignment: .leading, spacing: 10) {
            Button { withAnimation { open = open == k.id ? nil : k.id } } label: {
                HStack(spacing: 12) {
                    ZStack {
                        Circle().fill(Theme.good.opacity(0.18))
                        Text(String(k.name.prefix(1)).uppercased()).font(Theme.head(17)).foregroundStyle(Theme.good)
                    }
                    .frame(width: 40, height: 40)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(k.name).font(Theme.head(16)).foregroundStyle(Theme.ink)
                        Text(k.pending ? "Waiting · code \(k.code)" : "Connected · \(k.blocked.count) apps blocked")
                            .font(Theme.body(12)).foregroundStyle(k.pending ? Theme.warn : Theme.muted)
                    }
                    Spacer()
                    Image(systemName: open == k.id ? "chevron.up" : "chevron.down").foregroundStyle(Theme.muted)
                }
            }
            .buttonStyle(.plain)
            if open == k.id {
                if k.pending {
                    Button("Confirm device linked") {
                        kid.wrappedValue.pending = false
                        state.note("\(k.name) linked", "Device paired with code \(k.code). You can now manage their app rules.")
                    }
                    .font(Theme.head(14))
                }
                Toggle("Greyscale on their phone", isOn: kid.greyscale).font(Theme.body(15)).tint(Theme.accent)
                Text("BLOCKED APPS").font(Theme.caps(11)).foregroundStyle(Theme.muted)
                LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 10) {
                    ForEach(Platform.allCases) { p in
                        let blocked = k.blocked.contains(p)
                        Button {
                            if blocked { kid.wrappedValue.blocked.removeAll { $0 == p } }
                            else { kid.wrappedValue.blocked.append(p) }
                        } label: {
                            ZStack(alignment: .topTrailing) {
                                AppBadge(platform: p, size: 46, dimmed: blocked)
                                if blocked {
                                    Image(systemName: "lock.fill").font(.system(size: 11))
                                        .padding(4).background(Circle().fill(Theme.bad)).foregroundStyle(.white)
                                        .offset(x: 4, y: -4)
                                }
                            }
                        }
                        .buttonStyle(.plain)
                    }
                }
                HStack {
                    Button("New code") { kid.wrappedValue.code = AppState.makeCode(); kid.wrappedValue.pending = true }
                        .font(Theme.head(14))
                    Spacer()
                    Button("Remove", role: .destructive) {
                        state.store.children.removeAll { $0.id == k.id }
                    }
                    .font(Theme.head(14))
                }
            }
        }
        .padding(.vertical, 4)
    }

    private func add() {
        let name = newName.trimmingCharacters(in: .whitespaces)
        guard !name.isEmpty, state.store.children.count < 5 else { return }
        state.store.children.append(Child(name: name, code: AppState.makeCode()))
        newName = ""
    }
}
