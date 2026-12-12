package app.craftanything.calmfeed.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

// MARK: - Platforms

/**
 * The eight apps CalmFeed supports in its own clean feeds. Names and neutral tints only; no logos.
 */
@Serializable
enum class Platform(
    val rawValue: String,
    val displayName: String,
    val initials: String,
    val icon: ImageVector,
    val tint: Color,
    val shortForm: String,
    val toggles: List<FeedToggle>
) {
    @SerialName("instagram")
    INSTAGRAM(
        rawValue = "instagram",
        displayName = "Instagram",
        initials = "IG",
        icon = Icons.Rounded.PhotoCamera,
        tint = Color(0.84f, 0.36f, 0.56f),
        shortForm = "Reels",
        toggles = listOf(
            FeedToggle.ADS,
            FeedToggle.SUGGESTED,
            FeedToggle.AI_POSTS,
            FeedToggle.STORIES,
            FeedToggle.STORY_ADS,
            FeedToggle.EXPLORE,
            FeedToggle.COMMENTS,
            FeedToggle.MESSAGES_ONLY,
            FeedToggle.GREYSCALE
        )
    ),
    @SerialName("tiktok")
    TIKTOK(
        rawValue = "tiktok",
        displayName = "TikTok",
        initials = "TT",
        icon = Icons.Rounded.MusicNote,
        tint = Color(0.20f, 0.22f, 0.30f),
        shortForm = "For You videos",
        toggles = listOf(
            FeedToggle.MESSAGES_ONLY,
            FeedToggle.COMMENTS,
            FeedToggle.GREYSCALE
        )
    ),
    @SerialName("youtube")
    YOUTUBE(
        rawValue = "youtube",
        displayName = "YouTube",
        initials = "YT",
        icon = Icons.Rounded.SmartDisplay,
        tint = Color(0.86f, 0.30f, 0.28f),
        shortForm = "Shorts",
        toggles = listOf(
            FeedToggle.SEARCH_ONLY,
            FeedToggle.AUTOPLAY,
            FeedToggle.SUGGESTED,
            FeedToggle.COMMENTS,
            FeedToggle.GREYSCALE
        )
    ),
    @SerialName("facebook")
    FACEBOOK(
        rawValue = "facebook",
        displayName = "Facebook",
        initials = "FB",
        icon = Icons.Rounded.Groups,
        tint = Color(0.30f, 0.46f, 0.86f),
        shortForm = "Reels",
        toggles = listOf(
            FeedToggle.ADS,
            FeedToggle.SUGGESTED,
            FeedToggle.AI_POSTS,
            FeedToggle.STORIES,
            FeedToggle.COMMENTS,
            FeedToggle.MESSAGES_ONLY,
            FeedToggle.GREYSCALE
        )
    ),
    @SerialName("x")
    X(
        rawValue = "x",
        displayName = "X",
        initials = "X",
        icon = Icons.Rounded.ChatBubble,
        tint = Color(0.32f, 0.34f, 0.40f),
        shortForm = "video carousel",
        toggles = listOf(
            FeedToggle.ADS,
            FeedToggle.FOR_YOU,
            FeedToggle.SUGGESTED,
            FeedToggle.COMMENTS,
            FeedToggle.GREYSCALE
        )
    ),
    @SerialName("snapchat")
    SNAPCHAT(
        rawValue = "snapchat",
        displayName = "Snapchat",
        initials = "SC",
        icon = Icons.Rounded.Bolt,
        tint = Color(0.93f, 0.74f, 0.16f),
        shortForm = "Spotlight",
        toggles = listOf(
            FeedToggle.STORIES,
            FeedToggle.SUGGESTED,
            FeedToggle.MESSAGES_ONLY,
            FeedToggle.GREYSCALE
        )
    ),
    @SerialName("reddit")
    REDDIT(
        rawValue = "reddit",
        displayName = "Reddit",
        initials = "RD",
        icon = Icons.Rounded.Forum,
        tint = Color(0.95f, 0.48f, 0.20f),
        shortForm = "video feed",
        toggles = listOf(
            FeedToggle.ADS,
            FeedToggle.POPULAR,
            FeedToggle.SUGGESTED,
            FeedToggle.COMMENTS,
            FeedToggle.GREYSCALE
        )
    ),
    @SerialName("linkedin")
    LINKEDIN(
        rawValue = "linkedin",
        displayName = "LinkedIn",
        initials = "IN",
        icon = Icons.Rounded.Work,
        tint = Color(0.18f, 0.50f, 0.70f),
        shortForm = "video feed",
        toggles = listOf(
            FeedToggle.ADS,
            FeedToggle.SUGGESTED,
            FeedToggle.AI_POSTS,
            FeedToggle.COMMENTS,
            FeedToggle.GREYSCALE
        )
    );

    fun webUrl(tab: Int): String = when (this) {
        INSTAGRAM -> when (tab) {
            1 -> "https://www.instagram.com/explore/search/"
            2 -> "https://www.instagram.com/direct/inbox/"
            else -> "https://www.instagram.com/?variant=following"
        }
        TIKTOK -> when (tab) {
            1 -> "https://www.tiktok.com/search"
            2 -> "https://www.tiktok.com/messages"
            else -> "https://www.tiktok.com/following"
        }
        YOUTUBE -> when (tab) {
            1 -> "https://m.youtube.com/results?search_query="
            2 -> "https://m.youtube.com/feed/subscriptions"
            else -> "https://m.youtube.com/feed/subscriptions"
        }
        FACEBOOK -> when (tab) {
            1 -> "https://m.facebook.com/search/"
            2 -> "https://m.facebook.com/messages/"
            else -> "https://m.facebook.com/?sk=h_chr"
        }
        X -> when (tab) {
            1 -> "https://x.com/search"
            2 -> "https://x.com/messages"
            else -> "https://x.com/home"
        }
        SNAPCHAT -> "https://web.snapchat.com/"
        REDDIT -> when (tab) {
            1 -> "https://www.reddit.com/search/"
            2 -> "https://www.reddit.com/message/inbox/"
            else -> "https://www.reddit.com/"
        }
        LINKEDIN -> when (tab) {
            1 -> "https://www.linkedin.com/search/results/all/"
            2 -> "https://www.linkedin.com/messaging/"
            else -> "https://www.linkedin.com/feed/"
        }
    }

    val allowedHosts: List<String>
        get() = when (this) {
            INSTAGRAM -> listOf("instagram.com", "facebook.com")
            TIKTOK -> listOf("tiktok.com")
            YOUTUBE -> listOf("youtube.com", "youtu.be", "accounts.google.com")
            FACEBOOK -> listOf("facebook.com", "messenger.com")
            X -> listOf("x.com", "twitter.com")
            SNAPCHAT -> listOf("snapchat.com", "accounts.snapchat.com")
            REDDIT -> listOf("reddit.com")
            LINKEDIN -> listOf("linkedin.com")
        }

    companion object {
        val defaultToggleRawValues: Map<Platform, List<String>> = entries.associateWith { platform ->
            platform.toggles.filter { it in FeedToggle.defaults }.map { it.rawValue }
        }
    }
}

@Serializable
enum class FeedToggle(
    val rawValue: String,
    val title: String,
    val detail: String = ""
) {
    @SerialName("ads") ADS("ads", "Hide ads"),
    @SerialName("suggested") SUGGESTED("suggested", "Hide suggested posts", "Only people you follow."),
    @SerialName("aiPosts") AI_POSTS("aiPosts", "Hide AI-made posts"),
    @SerialName("stories") STORIES("stories", "Hide stories"),
    @SerialName("storyAds") STORY_ADS("storyAds", "Hide ads between stories"),
    @SerialName("explore") EXPLORE("explore", "Hide Explore"),
    @SerialName("saved") SAVED("saved", "Hide saved"),
    @SerialName("comments") COMMENTS("comments", "Hide comments under videos"),
    @SerialName("messagesOnly") MESSAGES_ONLY("messagesOnly", "Messages only", "Opens straight into your messages."),
    @SerialName("forYou") FOR_YOU("forYou", "Hide the For You tab"),
    @SerialName("popular") POPULAR("popular", "Hide Popular"),
    @SerialName("searchOnly") SEARCH_ONLY("searchOnly", "Search only (no home feed)", "Find what you came for, without a feed of picks."),
    @SerialName("autoplay") AUTOPLAY("autoplay", "Turn off autoplay"),
    @SerialName("greyscale") GREYSCALE("greyscale", "Greyscale", "Colour pulls you in. Grey lets you go.");

    companion object {
        val defaults: Set<FeedToggle> = setOf(
            ADS, SUGGESTED, AI_POSTS, STORY_ADS, FOR_YOU, POPULAR, AUTOPLAY
        )
    }
}

// MARK: - Appearance & tile styles

@Serializable
enum class IconStyle(val rawValue: String, val title: String, val subtitle: String) {
    @SerialName("colour") COLOUR("colour", "Colour", "Bright tiles"),
    @SerialName("light") LIGHT("light", "Light", "Soft and white"),
    @SerialName("modern") MODERN("modern", "Modern", "Dark with a glow");

    companion object {
        const val PREF_KEY = "cf.iconStyle"
        fun fromRaw(raw: String?): IconStyle = entries.firstOrNull { it.rawValue == raw } ?: COLOUR
    }
}

@Serializable
enum class AppearanceChoice(val rawValue: String, val title: String) {
    @SerialName("system") SYSTEM("system", "Automatic"),
    @SerialName("light") LIGHT("light", "Light"),
    @SerialName("dark") DARK("dark", "Dark");

    companion object {
        const val PREF_KEY = "cf.appearance"
        fun fromRaw(raw: String?): AppearanceChoice = entries.firstOrNull { it.rawValue == raw } ?: SYSTEM
    }
}

// MARK: - People and records

@Serializable
enum class Audience {
    @SerialName("me") ME,
    @SerialName("family") FAMILY,
    @SerialName("child") CHILD
}

@Serializable
data class Child(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val code: String,
    val pending: Boolean = true,
    val greyscale: Boolean = false,
    val blocked: List<Platform> = listOf(Platform.TIKTOK)
)

@Serializable
data class Deduction(
    val id: String = UUID.randomUUID().toString(),
    val reason: String,
    val points: Int,
    val atMillis: Long = System.currentTimeMillis()
)

@Serializable
data class DayRecord(
    val day: String,
    val score: Int,
    val minutes: Int,
    val protectedMinutes: Int
)

@Serializable
data class InboxNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val atMillis: Long = System.currentTimeMillis()
)

// MARK: - Badges (12)

enum class BadgeKind { SETUP, LOCKED_DAYS, PROTECTED_MINUTES, FRIENDS }

data class BadgeDef(
    val id: String,
    val name: String,
    val kind: BadgeKind,
    val goal: Int,
    val icon: ImageVector,
    val color: Color
) {
    val requirement: String
        get() = when (kind) {
            BadgeKind.SETUP -> "Finish setting up CalmFeed"
            BadgeKind.LOCKED_DAYS -> if (goal == 1) "1 day at 90%+ locked in" else "$goal days at 90%+ locked in"
            BadgeKind.PROTECTED_MINUTES -> "$goal minutes protected"
            BadgeKind.FRIENDS -> if (goal == 1) "1 friend joins" else "$goal friends join"
        }

    companion object {
        val all: List<BadgeDef> = listOf(
            BadgeDef("first", "First Step", BadgeKind.SETUP, 1, Icons.Rounded.DirectionsWalk, Color(0xFF009688)),
            BadgeDef("d1", "Quiet Start", BadgeKind.LOCKED_DAYS, 1, Icons.Rounded.Eco, Color(0xFF24A66E)),
            BadgeDef("d3", "Three-Day Spark", BadgeKind.LOCKED_DAYS, 3, Icons.Rounded.AutoAwesome, Color(0xFF8D6E63)),
            BadgeDef("d7", "Week of Calm", BadgeKind.LOCKED_DAYS, 7, Icons.Rounded.NightsStay, Color(0xFF78909C)),
            BadgeDef("d30", "Month Strong", BadgeKind.LOCKED_DAYS, 30, Icons.Rounded.WbSunny, Color(0xFFF0921E)),
            BadgeDef("d90", "Clear Mind", BadgeKind.LOCKED_DAYS, 90, Icons.Rounded.Diamond, Color(0xFF00BCD4)),
            BadgeDef("d180", "Steady Ruler", BadgeKind.LOCKED_DAYS, 180, Icons.Rounded.EmojiEvents, Color(0xFF9C27B0)),
            BadgeDef("d365", "Year of Calm", BadgeKind.LOCKED_DAYS, 365, Icons.Rounded.Stars, Color(0xFFFFC107)),
            BadgeDef("m25", "First Glow", BadgeKind.PROTECTED_MINUTES, 25, Icons.Rounded.WbTwilight, Color(0xFFE91E63)),
            BadgeDef("m300", "Guardian", BadgeKind.PROTECTED_MINUTES, 300, Icons.Rounded.Shield, Color(0xFF3F51B5)),
            BadgeDef("f1", "Ripple", BadgeKind.FRIENDS, 1, Icons.Rounded.WaterDrop, Color(0xFF2196F3)),
            BadgeDef("f5", "Wave Maker", BadgeKind.FRIENDS, 5, Icons.Rounded.Waves, Color(0xFF26A69A))
        )
    }
}

// MARK: - Saved state

/**
 * Everything CalmFeed remembers, persisted on-device as JSON.
 */
@Serializable
data class Store(
    // Setup
    val onboarded: Boolean = false,
    val onboardingStep: Int = 0,
    val audience: Audience = Audience.ME,
    val childrenCount: Int = 1,
    val parentCode: String = "",
    val goals: List<String> = emptyList(),
    val customGoal: String = "",
    val hoursPerDay: Double = 4.0,
    val age: Int = 25,
    val hourValue: Int = 20,
    val selectedApps: List<Platform> = listOf(Platform.INSTAGRAM, Platform.TIKTOK, Platform.YOUTUBE),
    val screenTimeConnected: Boolean = false,
    val signatureDone: Boolean = false,
    val isPro: Boolean = false,
    val promoCode: String = "",
    val setupDateMillis: Long = System.currentTimeMillis(),
    val tutorialStep: Int = 0,

    // Blocking
    val shieldOn: Boolean = true,
    val unshielded: List<Platform> = emptyList(),
    val jailed: List<Platform> = emptyList(),
    val hardMode: Boolean = false,
    val unblockedSinceMillis: Long? = null,
    val nagsShown: List<Int> = emptyList(),

    // Feeds
    val feedOn: Map<String, List<String>> = emptyMap(),
    val timerOverlay: Boolean = true,
    val timerPerDay: Boolean = false,
    val favorites: List<String> = emptyList(),

    // Limits
    val limits: Map<String, Int> = emptyMap(),
    val usedSeconds: Map<String, Int> = emptyMap(),

    // Post Mode
    val postModeApp: Platform? = null,
    val postModeUntilMillis: Long? = null,
    val postModesToday: Int = 0,

    // Focus and downtime
    val focusMinutes: Int = 30,
    val focusStartMillis: Long? = null,
    val focusUntilMillis: Long? = null,
    val downtimeUntilMillis: Long? = null,

    // Sleep (wake 08:00, earliest 06:00, cutoff 11:00, 30/30 min; 22:00 bedtime default)
    val sleepEnabled: Boolean = false,
    val bedtime: Int = 22 * 60,
    val wake: Int = 8 * 60,
    val windDown: Int = 30,
    val morningLock: Int = 30,
    val dayStartedAtMillis: Long? = null,
    val windDownSkippedDay: String = "",

    // Scores and history
    val dayKey: String = "",
    val deductions: List<Deduction> = emptyList(),
    val history: List<DayRecord> = emptyList(),
    val protectedSeconds: Int = 0,
    val friendsJoined: Int = 0,
    val inviteCode: String = "",
    val redeemedReferralCodes: List<String> = emptyList(),
    val weeklyHabit: String = "",

    // Family
    val children: List<Child> = emptyList(),

    // Settings
    val largerText: Boolean = false,
    val swipeMode: Boolean = true,
    val notifyNags: Boolean = true,
    val notifyRecap: Boolean = true,
    val notifyBedtime: Boolean = true,
    val inbox: List<InboxNote> = emptyList()
) {
    val primaryGoal: String
        get() {
            goals.firstOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
            customGoal.trim().takeIf { it.isNotEmpty() }?.let { return it }
            return "what matters"
        }
}
