import SwiftUI

/// Feeds: each app's clean-feed switches. The short-video section is always removed.
struct FeedsPage: View {
    @EnvironmentObject var state: AppState
    @State private var open: Platform? = nil

    var body: some View {
        PageScroll(title: "Feeds", sub: "Your apps, without the endless parts. Pick what to hide.") {
            if let reason = state.globalLockReason { LockBanner(reason: reason) }
            Card {
                SettingToggle(title: "Show a timer while I scroll",
                              sub: "A small clock in the corner of every clean feed.",
                              isOn: $state.store.timerOverlay)
                SettingToggle(title: "Timer counts the whole day",
                              sub: "Off: the timer starts at zero each time you open a feed.",
                              isOn: $state.store.timerPerDay)
            }
            ForEach(Platform.allCases) { p in appCard(p) }
            Text("Open any platform in CalmFeed's distraction-free web view with your active filters, or switch to Calm Reader mode offline.")
                .font(Theme.body(12)).foregroundStyle(Theme.muted)
        }
    }

    private func appCard(_ p: Platform) -> some View {
        let expanded = open == p
        let reason = state.feedBlockReason(p)
        return Card {
            HStack(spacing: 12) {
                AppBadge(platform: p, size: 44, dimmed: reason != nil)
                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: 6) {
                        Text(p.name).font(Theme.head(17)).foregroundStyle(Theme.ink)
                        if state.store.favorites.contains(p.rawValue) {
                            Image(systemName: "star.fill").font(.system(size: 11)).foregroundStyle(Theme.warn)
                        }
                    }
                    Text(reason ?? "\(activeCount(p)) filters on · \(p.shortForm) removed")
                        .font(Theme.body(13)).foregroundStyle(reason == nil ? Theme.muted : Theme.bad)
                }
                Spacer()
                Button("Open") { state.activeFeed = p }
                    .font(Theme.head(14))
                    .padding(.horizontal, 14).padding(.vertical, 8)
                    .background(Capsule().fill(reason == nil ? Theme.accent : Theme.cardAlt))
                    .foregroundStyle(reason == nil ? .white : Theme.muted)
                    .disabled(reason != nil)
            }
            HStack {
                Button {
                    withAnimation(.snappy) { open = expanded ? nil : p }
                } label: {
                    HStack(spacing: 6) {
                        Text(expanded ? "Hide filters" : "Filters").font(Theme.head(14))
                        Image(systemName: "chevron.down").rotationEffect(.degrees(expanded ? 180 : 0))
                        Spacer()
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                Button {
                    toggleFavorite(p)
                } label: {
                    Image(systemName: state.store.favorites.contains(p.rawValue) ? "star.fill" : "star")
                        .padding(.leading, 12)
                        .padding(.vertical, 4)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(state.store.favorites.contains(p.rawValue) ? "Remove \(p.name) from favourites" : "Add \(p.name) to favourites")
            }
            .foregroundStyle(Theme.accent)
            if expanded {
                HStack(spacing: 10) {
                    Image(systemName: "lock.fill").foregroundStyle(Theme.muted)
                    VStack(alignment: .leading, spacing: 1) {
                        Text("Hide \(p.shortForm)").font(Theme.body(15)).foregroundStyle(Theme.ink)
                        Text("Always removed. This one can't be turned back on.")
                            .font(Theme.body(12)).foregroundStyle(Theme.muted)
                    }
                    Spacer()
                    Pill(text: "ALWAYS", color: Theme.muted)
                }
                .padding(.vertical, 4)
                ForEach(p.toggles) { t in
                    SettingToggle(title: t.title, sub: t.detail,
                                  isOn: Binding(get: { state.isOn(p, t) },
                                                set: { state.setToggle(p, t, $0) }))
                }
            }
        }
    }

    private func activeCount(_ p: Platform) -> Int {
        p.toggles.filter { state.isOn(p, $0) }.count + 1
    }

    private func toggleFavorite(_ p: Platform) {
        if let i = state.store.favorites.firstIndex(of: p.rawValue) {
            state.store.favorites.remove(at: i)
        } else {
            state.store.favorites.append(p.rawValue)
        }
    }
}

// MARK: - Clean feed

/// Distraction-free feed browser with live web view + offline Calm Reader mode, active CSS/content filters,
/// greyscale toggle, live session timer, and daily allowance enforcement.
struct CleanFeedView: View {
    @EnvironmentObject var state: AppState
    let platform: Platform
    @State private var openedAt = Date()
    @State private var startUsed = 0
    @State private var tab = 0
    @State private var liveWeb = true
    @State private var webLoading = false
    @State private var webError: String? = nil
    @State private var reloadToken = 0

    private var grey: Bool { state.isOn(platform, .greyscale) }
    private var messagesOnly: Bool { state.isOn(platform, .messagesOnly) }
    private var searchOnly: Bool { state.isOn(platform, .searchOnly) }
    private var effectiveTab: Int {
        if messagesOnly { return 2 }
        if searchOnly { return 1 }
        return tab
    }

    var body: some View {
        ZStack(alignment: .topTrailing) {
            VStack(spacing: 0) {
                header
                if let reason = state.feedBlockReason(platform) {
                    blocked(reason)
                } else if liveWeb {
                    webBrowser
                } else if effectiveTab == 2 {
                    messages
                } else if effectiveTab == 1 {
                    search
                } else {
                    feed
                }
                if !messagesOnly && !searchOnly { bottomTabs }
            }
            .background(Theme.background.ignoresSafeArea())
            .grayscale(grey ? 1 : 0)
            if state.store.timerOverlay && state.feedBlockReason(platform) == nil { timerChip }
        }
        .onAppear { openedAt = state.now; startUsed = state.usedSeconds(platform) }
        .modifier(StateAlert())
    }

    private var header: some View {
        HStack(spacing: 10) {
            Button { state.activeFeed = nil } label: {
                Image(systemName: "chevron.left").font(.system(size: 18, weight: .bold))
                    .frame(width: 38, height: 38).background(Circle().fill(Theme.card))
            }
            .foregroundStyle(Theme.ink)
            .accessibilityLabel("Close \(platform.name)")
            AppBadge(platform: platform, size: 30)
            VStack(alignment: .leading, spacing: 0) {
                Text(platform.name).font(Theme.head(17)).foregroundStyle(Theme.ink)
                Text("Clean feed · \(platform.shortForm) filtered").font(Theme.body(11)).foregroundStyle(Theme.muted)
            }
            Spacer()
            Button {
                withAnimation(.easeInOut(duration: 0.2)) {
                    liveWeb.toggle()
                    webError = nil
                }
            } label: {
                Text(liveWeb ? "Reader" : "Live Web")
                    .font(Theme.caps(11))
                    .padding(.horizontal, 10).padding(.vertical, 6)
                    .background(Capsule().fill(Theme.card))
                    .foregroundStyle(Theme.accent)
            }
            .buttonStyle(.plain)
            if liveWeb {
                Button { reloadToken += 1 } label: {
                    Image(systemName: "arrow.clockwise")
                        .font(.system(size: 14, weight: .semibold))
                        .frame(width: 32, height: 32)
                        .background(Circle().fill(Theme.card))
                        .foregroundStyle(Theme.ink)
                }
                .buttonStyle(.plain)
                .accessibilityLabel("Reload \(platform.name)")
            }
        }
        .padding(.horizontal, 16).padding(.vertical, 10)
        .background(Theme.background)
    }

    private var webBrowser: some View {
        ZStack {
            CleanWebView(
                url: platform.webURL(tab: effectiveTab),
                allowedHosts: platform.allowedHosts,
                cssRules: activeCSSRules,
                reloadToken: reloadToken,
                isLoading: $webLoading,
                loadError: $webError
            )
            if webLoading {
                VStack {
                    ProgressView()
                        .padding(12)
                        .background(RoundedRectangle(cornerRadius: 12).fill(.ultraThinMaterial))
                    Spacer()
                }
                .padding(.top, 18)
            }
            if let err = webError {
                VStack(spacing: 14) {
                    Image(systemName: "wifi.exclamationmark").font(.system(size: 38)).foregroundStyle(Theme.warn)
                    Text("Could not load \(platform.name)").font(Theme.head(19)).foregroundStyle(Theme.ink)
                    Text(err).font(Theme.body(14)).foregroundStyle(Theme.muted).multilineTextAlignment(.center)
                    HStack(spacing: 12) {
                        Button("Try again") { reloadToken += 1 }.buttonStyle(PrimaryButton())
                        Button("Calm Reader") { liveWeb = false; webError = nil }.buttonStyle(GhostButton())
                    }
                }
                .padding(24)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Theme.background)
            }
        }
    }

    private var activeCSSRules: String {
        var rules: [String] = [
            "a[href*='/reels'], a[href*='/shorts'], ytd-reel-shelf-renderer, ytm-reel-shelf-renderer { display: none !important; }"
        ]
        if state.isOn(platform, .explore) {
            rules.append("a[href*='/explore'] { display: none !important; }")
        }
        if state.isOn(platform, .stories) {
            rules.append("[aria-label*='Stories'], [role='menu'][aria-label*='Story'] { display: none !important; }")
        }
        if state.isOn(platform, .comments) {
            rules.append("#comments, ytm-comment-section-renderer, [data-testid='comments'] { display: none !important; }")
        }
        if state.isOn(platform, .ads) {
            rules.append("[data-ad], [aria-label='Sponsored'], ytm-promoted-sparkles-web-renderer { display: none !important; }")
        }
        return rules.joined(separator: "\n")
    }

    private var timerChip: some View {
        let shown = state.store.timerPerDay ? state.usedSeconds(platform) : max(0, state.usedSeconds(platform) - startUsed)
        return HStack(spacing: 5) {
            Image(systemName: "timer")
            Text(shown.mmss).monospacedDigit()
            if let left = state.leftSeconds(platform) {
                Text("· \(left / 60)m left").monospacedDigit()
            }
        }
        .font(Theme.head(13))
        .padding(.horizontal, 10).padding(.vertical, 6)
        .background(Capsule().fill(.ultraThinMaterial))
        .foregroundStyle(Theme.ink)
        .padding(.top, 64).padding(.trailing, 14)
    }

    private var feed: some View {
        ScrollView(showsIndicators: false) {
            LazyVStack(spacing: 14) {
                if !state.isOn(platform, .stories) && [.instagram, .facebook, .snapchat].contains(platform) {
                    storiesRow
                }
                ForEach(posts) { post in PostCard(post: post, platform: platform,
                                                   hideComments: state.isOn(platform, .comments)) }
                endOfFeed
            }
            .padding(16)
        }
    }

    private var storiesRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 14) {
                ForEach(SampleFeed.people.prefix(7), id: \.self) { name in
                    VStack(spacing: 4) {
                        Circle().strokeBorder(platform.tint, lineWidth: 2.5)
                            .background(Circle().fill(Theme.cardAlt))
                            .overlay(Text(String(name.prefix(1))).font(Theme.head(18)).foregroundStyle(Theme.ink))
                            .frame(width: 58, height: 58)
                        Text(name).font(Theme.body(11)).foregroundStyle(Theme.muted)
                    }
                }
            }
        }
    }

    private var endOfFeed: some View {
        VStack(spacing: 10) {
            Image(systemName: "checkmark.seal.fill").font(.system(size: 38)).foregroundStyle(Theme.good)
            Text("You're all caught up").font(Theme.head(19)).foregroundStyle(Theme.ink)
            Text("That's everything new from people you follow. No suggested posts, no \(platform.shortForm).")
                .font(Theme.body(14)).foregroundStyle(Theme.muted).multilineTextAlignment(.center)
            Button("Close \(platform.name)") { state.activeFeed = nil }
                .buttonStyle(PrimaryButton(color: Theme.good, enabled: true))
        }
        .padding(.vertical, 30)
    }

    private var search: some View {
        VStack(spacing: 14) {
            HStack {
                Image(systemName: "magnifyingglass")
                Text("Search \(platform.name)").foregroundStyle(Theme.muted)
                Spacer()
            }
            .font(Theme.body(16))
            .padding(14).background(RoundedRectangle(cornerRadius: 14).fill(Theme.card))
            Text(state.isOn(platform, .explore) || searchOnly
                 ? "Explore is hidden. Search for what you came for."
                 : "Search results only. Trending picks are hidden.")
                .font(Theme.body(14)).foregroundStyle(Theme.muted)
            Spacer()
        }
        .padding(16)
    }

    private var messages: some View {
        ScrollView {
            VStack(spacing: 0) {
                ForEach(Array(SampleFeed.people.prefix(6).enumerated()), id: \.offset) { i, name in
                    HStack(spacing: 12) {
                        Circle().fill(Theme.cardAlt).frame(width: 46, height: 46)
                            .overlay(Text(String(name.prefix(1))).font(Theme.head(17)).foregroundStyle(Theme.ink))
                        VStack(alignment: .leading, spacing: 2) {
                            Text(name).font(Theme.head(15)).foregroundStyle(Theme.ink)
                            Text(SampleFeed.messages[i % SampleFeed.messages.count])
                                .font(Theme.body(13)).foregroundStyle(Theme.muted).lineLimit(1)
                        }
                        Spacer()
                        Text("\(i + 1)h").font(Theme.body(12)).foregroundStyle(Theme.muted)
                    }
                    .padding(.vertical, 10)
                    Divider()
                }
                Text(messagesOnly ? "Messages only is on, so the feed is hidden." : "Your messages.")
                    .font(Theme.body(12)).foregroundStyle(Theme.muted).padding(.top, 16)
            }
            .padding(16)
        }
    }

    private var bottomTabs: some View {
        HStack {
            tabButton(0, "house.fill", "Following")
            tabButton(1, "magnifyingglass", "Search")
            tabButton(2, "paperplane.fill", "Messages")
        }
        .padding(.vertical, 10)
        .background(Theme.card.ignoresSafeArea(edges: .bottom))
    }

    private func tabButton(_ i: Int, _ symbol: String, _ label: String) -> some View {
        Button { tab = i } label: {
            VStack(spacing: 3) {
                Image(systemName: symbol).font(.system(size: 18))
                Text(label).font(Theme.body(11))
            }
            .frame(maxWidth: .infinity)
            .foregroundStyle(tab == i ? Theme.accent : Theme.muted)
        }
    }

    private func blocked(_ reason: String) -> some View {
        VStack(spacing: 14) {
            Spacer()
            Image(systemName: "lock.fill").font(.system(size: 44)).foregroundStyle(Theme.bad)
            Text(reason).font(Theme.head(22)).foregroundStyle(Theme.ink)
            Text("\(platform.name) can't be opened right now.").font(Theme.body(15)).foregroundStyle(Theme.muted)
            Button("Close") { state.activeFeed = nil }.buttonStyle(GhostButton())
            Spacer()
        }
        .frame(maxWidth: .infinity)
        .padding(24)
    }

    private var posts: [SamplePost] {
        SampleFeed.posts(for: platform).filter { p in
            if p.isAd && state.isOn(platform, .ads) { return false }
            if p.isSuggested && state.isOn(platform, .suggested) { return false }
            if p.isAI && state.isOn(platform, .aiPosts) { return false }
            return true
        }
    }
}

// MARK: - Calm Reader offline feed content

struct SamplePost: Identifiable {
    let id: Int
    let author: String
    let text: String
    let hours: Int
    var isAd = false
    var isSuggested = false
    var isAI = false
    var hasImage = true
}

enum SampleFeed {
    static let people = ["Maya", "Sam", "Priya", "Leo", "Aisha", "Tom", "Noor", "Ravi", "Elena"]
    static let messages = ["See you Saturday?", "Haha that's great", "Sent you the notes",
                           "Call me when you're free", "Thanks again!", "On my way"]
    private static let lines = [
        "Morning walk before work. The light was lovely today.",
        "Finally finished the bookshelf. Two weekends, zero leftover screws.",
        "Trying a new recipe tonight. Wish me luck.",
        "Big news soon. Thanks everyone for the support this year.",
        "Back from the hills. No signal for three days and I didn't miss it.",
        "First 10k done. Slow, but done."
    ]

    static func posts(for p: Platform) -> [SamplePost] {
        var out: [SamplePost] = []
        for i in 0..<6 {
            out.append(SamplePost(id: i * 4, author: people[i], text: lines[i], hours: i * 2 + 1,
                                  hasImage: p != .x && p != .reddit || i % 2 == 0))
            if i == 1 { out.append(SamplePost(id: i * 4 + 1, author: "Sponsored", text: "A product you might like.", hours: 0, isAd: true)) }
            if i == 2 { out.append(SamplePost(id: i * 4 + 2, author: "Suggested for you", text: "A popular account you don't follow.", hours: 0, isSuggested: true)) }
            if i == 3 { out.append(SamplePost(id: i * 4 + 3, author: "Generated post", text: "An AI-made image post.", hours: 0, isAI: true)) }
        }
        return out
    }
}

private struct PostCard: View {
    let post: SamplePost
    let platform: Platform
    let hideComments: Bool
    @State private var liked = false

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 10) {
                Circle().fill(Theme.cardAlt).frame(width: 36, height: 36)
                    .overlay(Text(String(post.author.prefix(1))).font(Theme.head(15)).foregroundStyle(Theme.ink))
                VStack(alignment: .leading, spacing: 0) {
                    Text(post.author).font(Theme.head(15)).foregroundStyle(Theme.ink)
                    Text(tag).font(Theme.body(11)).foregroundStyle(Theme.muted)
                }
                Spacer()
                Image(systemName: "ellipsis").foregroundStyle(Theme.muted)
            }
            Text(post.text).font(Theme.body(15)).foregroundStyle(Theme.ink)
            if post.hasImage {
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(LinearGradient(colors: [platform.tint.opacity(0.35), platform.tint.opacity(0.12)],
                                         startPoint: .topLeading, endPoint: .bottomTrailing))
                    .frame(height: 190)
                    .overlay(Image(systemName: "photo").font(.system(size: 30)).foregroundStyle(platform.tint.opacity(0.6)))
            }
            HStack(spacing: 18) {
                Button { liked.toggle() } label: {
                    Image(systemName: liked ? "heart.fill" : "heart").foregroundStyle(liked ? Theme.bad : Theme.ink)
                }
                if !hideComments { Image(systemName: "bubble.right") }
                Image(systemName: "paperplane")
                Spacer()
                Image(systemName: "bookmark")
            }
            .font(.system(size: 18)).foregroundStyle(Theme.ink)
            if hideComments {
                Text("Comments hidden").font(Theme.body(12)).foregroundStyle(Theme.muted)
            }
        }
        .padding(14)
        .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Theme.card))
    }

    private var tag: String {
        if post.isAd { return "Ad" }
        if post.isSuggested { return "Suggested" }
        if post.isAI { return "AI-made" }
        return "\(post.hours)h ago"
    }
}
