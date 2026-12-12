import SwiftUI

// MARK: - Platforms

/// The eight supported social platforms in CalmFeed. Names and neutral tints only; no third-party logos.
enum Platform: String, Codable, CaseIterable, Identifiable, Hashable {
    case instagram, tiktok, youtube, facebook, x, snapchat, reddit, linkedin
    var id: String { rawValue }

    var name: String {
        switch self {
        case .instagram: return "Instagram"
        case .tiktok: return "TikTok"
        case .youtube: return "YouTube"
        case .facebook: return "Facebook"
        case .x: return "X"
        case .snapchat: return "Snapchat"
        case .reddit: return "Reddit"
        case .linkedin: return "LinkedIn"
        }
    }
    var initials: String {
        switch self {
        case .instagram: return "IG"
        case .tiktok: return "TT"
        case .youtube: return "YT"
        case .facebook: return "FB"
        case .x: return "X"
        case .snapchat: return "SC"
        case .reddit: return "RD"
        case .linkedin: return "IN"
        }
    }
    var symbol: String {
        switch self {
        case .instagram: return "camera.fill"
        case .tiktok: return "music.note"
        case .youtube: return "play.rectangle.fill"
        case .facebook: return "person.2.fill"
        case .x: return "text.bubble.fill"
        case .snapchat: return "bolt.fill"
        case .reddit: return "bubble.left.and.bubble.right.fill"
        case .linkedin: return "briefcase.fill"
        }
    }
    /// Our own soft tints.
    var tint: Color {
        switch self {
        case .instagram: return Color(red: 0.84, green: 0.36, blue: 0.56)
        case .tiktok: return Color(red: 0.20, green: 0.22, blue: 0.30)
        case .youtube: return Color(red: 0.86, green: 0.30, blue: 0.28)
        case .facebook: return Color(red: 0.30, green: 0.46, blue: 0.86)
        case .x: return Color(red: 0.32, green: 0.34, blue: 0.40)
        case .snapchat: return Color(red: 0.93, green: 0.74, blue: 0.16)
        case .reddit: return Color(red: 0.95, green: 0.48, blue: 0.20)
        case .linkedin: return Color(red: 0.18, green: 0.50, blue: 0.70)
        }
    }
    /// The short-video section that is always removed and can't be turned back on.
    var shortForm: String {
        switch self {
        case .youtube: return "Shorts"
        case .snapchat: return "Spotlight"
        case .tiktok: return "For You videos"
        case .x: return "video carousel"
        case .reddit: return "video feed"
        case .linkedin: return "video feed"
        default: return "Reels"
        }
    }
    /// Which in-app switches each platform offers (from the original's per-app setting strings).
    var toggles: [FeedToggle] {
        switch self {
        case .instagram: return [.ads, .suggested, .aiPosts, .stories, .storyAds, .explore, .comments, .messagesOnly, .greyscale]
        case .tiktok: return [.messagesOnly, .comments, .greyscale]
        case .youtube: return [.searchOnly, .autoplay, .suggested, .comments, .greyscale]
        case .facebook: return [.ads, .suggested, .aiPosts, .stories, .comments, .messagesOnly, .greyscale]
        case .x: return [.ads, .forYou, .suggested, .comments, .greyscale]
        case .snapchat: return [.stories, .suggested, .messagesOnly, .greyscale]
        case .reddit: return [.ads, .popular, .suggested, .comments, .greyscale]
        case .linkedin: return [.ads, .suggested, .aiPosts, .comments, .greyscale]
        }
    }

    /// Clean web entry URLs for Following/Home (0), Search (1), and Messages (2).
    func webURL(tab: Int) -> URL {
        let string: String
        switch self {
        case .instagram:
            string = tab == 2 ? "https://www.instagram.com/direct/inbox/" : (tab == 1 ? "https://www.instagram.com/explore/search/" : "https://www.instagram.com/?variant=following")
        case .tiktok:
            string = tab == 2 ? "https://www.tiktok.com/messages" : (tab == 1 ? "https://www.tiktok.com/search" : "https://www.tiktok.com/following")
        case .youtube:
            string = tab == 1 ? "https://m.youtube.com/results" : "https://m.youtube.com/feed/subscriptions"
        case .facebook:
            string = tab == 2 ? "https://m.facebook.com/messages/" : (tab == 1 ? "https://m.facebook.com/search/" : "https://m.facebook.com/?sk=h_chr")
        case .x:
            string = tab == 2 ? "https://x.com/messages" : (tab == 1 ? "https://x.com/search" : "https://x.com/home")
        case .snapchat:
            string = "https://web.snapchat.com/"
        case .reddit:
            string = tab == 2 ? "https://www.reddit.com/message/inbox" : (tab == 1 ? "https://www.reddit.com/search/" : "https://www.reddit.com/")
        case .linkedin:
            string = tab == 2 ? "https://www.linkedin.com/messaging/" : (tab == 1 ? "https://www.linkedin.com/search/results/all/" : "https://www.linkedin.com/feed/")
        }
        return URL(string: string)!
    }

    /// Permitted domains when navigating inside the distraction-free browser.
    var allowedHosts: [String] {
        switch self {
        case .instagram: return ["instagram.com", "facebook.com", "meta.com"]
        case .tiktok: return ["tiktok.com"]
        case .youtube: return ["youtube.com", "google.com", "accounts.google.com"]
        case .facebook: return ["facebook.com", "messenger.com", "meta.com"]
        case .x: return ["x.com", "twitter.com"]
        case .snapchat: return ["snapchat.com"]
        case .reddit: return ["reddit.com"]
        case .linkedin: return ["linkedin.com"]
        }
    }

    /// Precomputed default active toggle raw values for fast initialization without repeated filtering.
    static let defaultToggleRawValues: [Platform: [String]] = Dictionary(
        uniqueKeysWithValues: Platform.allCases.map { p in
            (p, p.toggles.filter { FeedToggle.defaults.contains($0) }.map(\.rawValue))
        }
    )
}

enum FeedToggle: String, Codable, CaseIterable, Identifiable {
    case ads, suggested, aiPosts, stories, storyAds, explore, saved, comments, messagesOnly, forYou, popular, searchOnly, autoplay, greyscale
    var id: String { rawValue }

    var title: String {
        switch self {
        case .ads: return "Hide ads"
        case .suggested: return "Hide suggested posts"
        case .aiPosts: return "Hide AI-made posts"
        case .stories: return "Hide stories"
        case .storyAds: return "Hide ads between stories"
        case .explore: return "Hide Explore"
        case .saved: return "Hide saved"
        case .comments: return "Hide comments under videos"
        case .messagesOnly: return "Messages only"
        case .forYou: return "Hide the For You tab"
        case .popular: return "Hide Popular"
        case .searchOnly: return "Search only (no home feed)"
        case .autoplay: return "Turn off autoplay"
        case .greyscale: return "Greyscale"
        }
    }
    var detail: String {
        switch self {
        case .messagesOnly: return "Opens straight into your messages."
        case .searchOnly: return "Find what you came for, without a feed of picks."
        case .greyscale: return "Colour pulls you in. Grey lets you go."
        case .suggested: return "Only people you follow."
        default: return ""
        }
    }
    /// Switches that start on.
    static let defaults: Set<FeedToggle> = [.ads, .suggested, .aiPosts, .storyAds, .forYou, .popular, .autoplay]
}

// MARK: - People and records

enum Audience: String, Codable { case me, family, child }

struct Child: Codable, Identifiable, Hashable {
    var id = UUID()
    var name: String
    var code: String
    var pending = true
    var greyscale = false
    var blocked: [Platform] = [.tiktok]
}

struct Deduction: Codable, Identifiable, Hashable {
    var id = UUID()
    var reason: String
    var points: Int
    var at = Date()
}

struct DayRecord: Codable, Hashable {
    var day: String
    var score: Int
    var minutes: Int
    var protectedMinutes: Int
}

struct InboxNote: Codable, Identifiable, Hashable {
    var id = UUID()
    var title: String
    var body: String
    var at = Date()
}

// MARK: - Badges

enum BadgeKind { case setup, lockedDays, protectedMinutes, friends }

struct BadgeDef: Identifiable {
    let id: String
    let name: String
    let kind: BadgeKind
    let goal: Int
    let symbol: String
    let color: Color

    var requirement: String {
        switch kind {
        case .setup: return "Finish setting up CalmFeed"
        case .lockedDays: return goal == 1 ? "1 day at 90%+ locked in" : "\(goal) days at 90%+ locked in"
        case .protectedMinutes: return "\(goal) minutes protected"
        case .friends: return goal == 1 ? "1 friend joins" : "\(goal) friends join"
        }
    }

    static let all: [BadgeDef] = [
        BadgeDef(id: "first", name: "First Step", kind: .setup, goal: 1, symbol: "figure.walk", color: .teal),
        BadgeDef(id: "d1", name: "Quiet Start", kind: .lockedDays, goal: 1, symbol: "leaf.fill", color: .green),
        BadgeDef(id: "d3", name: "Three-Day Spark", kind: .lockedDays, goal: 3, symbol: "sparkles", color: .brown),
        BadgeDef(id: "d7", name: "Week of Calm", kind: .lockedDays, goal: 7, symbol: "moon.stars.fill", color: .gray),
        BadgeDef(id: "d30", name: "Month Strong", kind: .lockedDays, goal: 30, symbol: "sun.max.fill", color: .orange),
        BadgeDef(id: "d90", name: "Clear Mind", kind: .lockedDays, goal: 90, symbol: "diamond.fill", color: .cyan),
        BadgeDef(id: "d180", name: "Steady Ruler", kind: .lockedDays, goal: 180, symbol: "crown.fill", color: .purple),
        BadgeDef(id: "d365", name: "Year of Calm", kind: .lockedDays, goal: 365, symbol: "star.circle.fill", color: .yellow),
        BadgeDef(id: "m25", name: "First Glow", kind: .protectedMinutes, goal: 25, symbol: "sunrise.fill", color: .pink),
        BadgeDef(id: "m300", name: "Guardian", kind: .protectedMinutes, goal: 300, symbol: "shield.lefthalf.filled", color: .indigo),
        BadgeDef(id: "f1", name: "Ripple", kind: .friends, goal: 1, symbol: "drop.fill", color: .blue),
        BadgeDef(id: "f5", name: "Wave Maker", kind: .friends, goal: 5, symbol: "water.waves", color: .mint)
    ]
}

// MARK: - Saved state

/// Everything CalmFeed remembers, saved as JSON in UserDefaults.
struct Store: Codable, Equatable {
    // Setup
    var onboarded = false
    var onboardingStep = 0
    var audience: Audience = .me
    var childrenCount = 1
    var parentCode = ""
    var goals: [String] = []
    var customGoal = ""
    var hoursPerDay: Double = 4
    var age: Int = 25
    var hourValue: Int = 20
    var selectedApps: [Platform] = [.instagram, .tiktok, .youtube]
    var screenTimeConnected = false
    var signatureDone = false
    var isPro = false
    var promoCode = ""
    var setupDate = Date()
    var tutorialStep = 0

    // Blocking
    var shieldOn = true
    var unshielded: [Platform] = []
    var jailed: [Platform] = []
    var hardMode = false
    var unblockedSince: Date? = nil
    var nagsShown: [Int] = []

    // Feeds
    var feedOn: [String: [String]] = [:]
    var timerOverlay = true
    var timerPerDay = false
    var favorites: [String] = []

    // Limits
    var limits: [String: Int] = [:]
    var usedSeconds: [String: Int] = [:]

    // Post Mode
    var postModeApp: Platform? = nil
    var postModeUntil: Date? = nil
    var postModesToday = 0

    // Focus and downtime
    var focusMinutes = 30
    var focusStart: Date? = nil
    var focusUntil: Date? = nil
    var downtimeUntil: Date? = nil

    // Sleep
    var sleepEnabled = false
    var bedtime = 22 * 60
    var wake = 8 * 60
    var windDown = 30
    var morningLock = 30
    var dayStartedAt: Date? = nil
    var windDownSkippedDay = ""

    // Scores and history
    var dayKey = ""
    var deductions: [Deduction] = []
    var history: [DayRecord] = []
    var protectedSeconds = 0
    var friendsJoined = 0
    var inviteCode: String? = nil
    var redeemedReferralCodes: [String]? = nil
    var weeklyHabit = ""

    // Family
    var children: [Child] = []

    // Settings
    var largerText = false
    var swipeMode = true
    var notifyNags = true
    var notifyRecap = true
    var notifyBedtime = true
    var inbox: [InboxNote] = []

    /// Returns the user's first selected goal, falling back to their custom goal or a neutral phrase.
    var primaryGoal: String {
        if let first = goals.first, !first.trimmingCharacters(in: .whitespaces).isEmpty {
            return first.lowercased()
        }
        let custom = customGoal.trimmingCharacters(in: .whitespaces)
        return custom.isEmpty ? "what matters" : custom.lowercased()
    }
}
