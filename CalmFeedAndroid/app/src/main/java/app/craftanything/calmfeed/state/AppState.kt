package app.craftanything.calmfeed.state

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.craftanything.calmfeed.model.AppearanceChoice
import app.craftanything.calmfeed.model.Audience
import app.craftanything.calmfeed.model.BadgeDef
import app.craftanything.calmfeed.model.BadgeKind
import app.craftanything.calmfeed.model.Child
import app.craftanything.calmfeed.model.DayRecord
import app.craftanything.calmfeed.model.Deduction
import app.craftanything.calmfeed.model.FeedToggle
import app.craftanything.calmfeed.model.IconStyle
import app.craftanything.calmfeed.model.InboxNote
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.model.Store
import app.craftanything.calmfeed.services.NotificationHelper
import app.craftanything.calmfeed.ui.theme.formatShortTime
import app.craftanything.calmfeed.ui.theme.timeString
import app.craftanything.calmfeed.widget.CalmFeedWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class AlertItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String
)

enum class SleepPhase { NONE, WIND_DOWN, ASLEEP, MORNING }

data class WidgetFacts(
    val percent: Int,
    val filters: Int,
    val apps: Int,
    val downtimeOn: Boolean,
    val downtimeLine: String,
    val downtimeSub: String
)

data class LaunchFlags(
    val fresh: Boolean = false,
    val skipSetup: Boolean = false,
    val tour: Boolean = false,
    val step: Int? = null,
    val tab: String? = null,
    val openSheet: String? = null
)

interface StorePersistence {
    fun loadStore(): Store?
    fun saveStore(store: Store)
    fun loadAppearance(): AppearanceChoice
    fun saveAppearance(choice: AppearanceChoice)
    fun loadIconStyle(): IconStyle
    fun saveIconStyle(style: IconStyle)
}

class SharedPrefsPersistence(
    context: Context,
    private val onStoreSaved: ((Store) -> Unit)? = null
) : StorePersistence {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun loadStore(): Store? {
        val raw = prefs.getString(AppState.SAVE_KEY, null) ?: return null
        return runCatching { json.decodeFromString<Store>(raw) }.getOrNull()
    }

    override fun saveStore(store: Store) {
        val raw = runCatching { json.encodeToString(store) }.getOrNull() ?: return
        prefs.edit().putString(AppState.SAVE_KEY, raw).apply()
        onStoreSaved?.invoke(store)
    }

    override fun loadAppearance(): AppearanceChoice =
        AppearanceChoice.fromRaw(prefs.getString(AppearanceChoice.PREF_KEY, null))

    override fun saveAppearance(choice: AppearanceChoice) {
        prefs.edit().putString(AppearanceChoice.PREF_KEY, choice.rawValue).apply()
    }

    override fun loadIconStyle(): IconStyle =
        IconStyle.fromRaw(prefs.getString(IconStyle.PREF_KEY, null))

    override fun saveIconStyle(style: IconStyle) {
        prefs.edit().putString(IconStyle.PREF_KEY, style.rawValue).apply()
    }

    companion object {
        private const val PREFS_NAME = "calmfeed_prefs"
    }
}

/**
 * Pure domain calculations separated for deterministic unit testing and zero-allocation recomposition.
 */
object CalmFeedEngine {
    const val HARD_MODE_BREAKS = 2
    const val HARD_MODE_BREAK_MINUTES = 5
    const val EARLIEST_WAKE = 6 * 60
    const val SAFETY_CUTOFF = 11 * 60
    const val RAISE_WAIT_SECONDS = 60
    const val MIN_WINDOW_MINUTES = 15
    const val DAILY_GOAL_MINUTES = 42
    val NAG_HOURS = listOf(1, 6, 12, 24)
    const val RAISE_SENTENCE = "I am choosing to spend more of my day scrolling."

    private val dayKeyFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun dayKey(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate().format(dayKeyFormatter)

    fun minuteOfDay(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Int {
        val dt = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime()
        return dt.hour * 60 + dt.minute
    }

    fun pointsLost(store: Store): Int = store.deductions.sumOf { it.points }

    fun lockedInPercent(store: Store): Int = max(0, 100 - pointsLost(store))

    fun usedSeconds(store: Store, platform: Platform): Int = store.usedSeconds[platform.rawValue] ?: 0

    fun usedTodayMinutes(store: Store): Int = store.usedSeconds.values.sum() / 60

    fun limit(store: Store, platform: Platform): Int? = store.limits[platform.rawValue]

    fun leftSeconds(store: Store, platform: Platform): Int? {
        val lim = limit(store, platform) ?: return null
        return max(0, lim * 60 - usedSeconds(store, platform))
    }

    fun lockedDays(store: Store): Int = store.history.count { it.score >= 90 }

    fun protectedMinutes(store: Store): Int = store.protectedSeconds / 60

    fun progress(store: Store, badge: BadgeDef): Int = when (badge.kind) {
        BadgeKind.SETUP -> if (store.onboarded) 1 else 0
        BadgeKind.LOCKED_DAYS -> lockedDays(store)
        BadgeKind.PROTECTED_MINUTES -> protectedMinutes(store)
        BadgeKind.FRIENDS -> store.friendsJoined
    }

    fun earned(store: Store, badge: BadgeDef): Boolean = progress(store, badge) >= badge.goal

    fun earnedCount(store: Store): Int = BadgeDef.all.count { earned(store, it) }

    fun reclaimedMinutes(store: Store, nowMillis: Long): Int {
        val hours = (nowMillis - store.setupDateMillis).toDouble() / 3_600_000.0
        val baseline = hours * (store.hoursPerDay / 24.0) * 60.0
        val used = (store.history.sumOf { it.minutes } + usedTodayMinutes(store)).toDouble()
        return max(0, (baseline - used).toInt())
    }

    fun last7(store: Store, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): List<DayRecord> {
        val byDay = HashMap<String, DayRecord>(store.history.size)
        for (record in store.history) {
            byDay[record.day] = record
        }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val out = ArrayList<DayRecord>(7)
        for (back in 6 downTo 1) {
            val k = today.minusDays(back.toLong()).format(dayKeyFormatter)
            out.add(byDay[k] ?: DayRecord(day = k, score = -1, minutes = 0, protectedMinutes = 0))
        }
        out.add(
            DayRecord(
                day = store.dayKey.ifEmpty { today.format(dayKeyFormatter) },
                score = lockedInPercent(store),
                minutes = usedTodayMinutes(store),
                protectedMinutes = protectedMinutes(store)
            )
        )
        return out
    }

    fun yesterday(store: Store, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): DayRecord? {
        val k = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().minusDays(1).format(dayKeyFormatter)
        return store.history.lastOrNull { it.day == k }
    }

    fun focusActive(store: Store, nowMillis: Long): Boolean =
        (store.focusUntilMillis ?: Long.MIN_VALUE) > nowMillis

    fun downtimeActive(store: Store, nowMillis: Long): Boolean =
        (store.downtimeUntilMillis ?: Long.MIN_VALUE) > nowMillis

    fun postModeActive(store: Store, nowMillis: Long): Boolean =
        (store.postModeUntilMillis ?: Long.MIN_VALUE) > nowMillis

    fun postModeLeftSeconds(store: Store, nowMillis: Long): Int =
        max(0, (((store.postModeUntilMillis ?: nowMillis) - nowMillis) / 1000L).toInt())

    fun postModesLeft(store: Store): Int = max(0, HARD_MODE_BREAKS - store.postModesToday)

    fun sleepPhase(
        store: Store,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SleepPhase {
        if (!store.sleepEnabled) return SleepPhase.NONE
        val m = minuteOfDay(nowMillis, zoneId)
        val bed = ((store.bedtime % 1440) + 1440) % 1440
        val wake = ((store.wake % 1440) + 1440) % 1440
        val windStart = (bed - store.windDown + 1440) % 1440

        fun inRange(a: Int, b: Int): Boolean =
            if (a <= b) (m in a until b) else (m >= a || m < b)

        val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startedToday = store.dayStartedAtMillis?.let {
            Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() == todayDate
        } ?: false

        // Morning: from wake (or "Start my day") for morningLock minutes, never past 11:00 safety cutoff.
        if (m < SAFETY_CUTOFF && (bed <= wake || m < bed)) {
            val startedAt = store.dayStartedAtMillis
            if (startedAt != null && startedToday) {
                if (nowMillis < startedAt + store.morningLock * 60_000L) return SleepPhase.MORNING
            } else if (inRange(wake, min(wake + store.morningLock, SAFETY_CUTOFF))) {
                return SleepPhase.MORNING
            }
        }
        if (inRange(bed, wake) && !(startedToday && m < wake)) return SleepPhase.ASLEEP
        if (inRange(windStart, bed) && store.windDownSkippedDay != store.dayKey) return SleepPhase.WIND_DOWN
        return SleepPhase.NONE
    }

    fun globalLockReason(
        store: Store,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String? {
        if (focusActive(store, nowMillis)) return "Focus session"
        if (downtimeActive(store, nowMillis)) return "Downtime"
        return when (sleepPhase(store, nowMillis, zoneId)) {
            SleepPhase.ASLEEP -> "Sleep mode"
            SleepPhase.MORNING -> "Morning calm"
            SleepPhase.WIND_DOWN -> "Winding down"
            SleepPhase.NONE -> null
        }
    }

    fun isShielded(
        store: Store,
        platform: Platform,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (postModeActive(store, nowMillis) && store.postModeApp == platform) return false
        if (platform in store.jailed) return true
        if (globalLockReason(store, nowMillis, zoneId) != null) return true
        return store.shieldOn && platform !in store.unshielded
    }

    fun feedBlockReason(
        store: Store,
        platform: Platform,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String? {
        if (platform in store.jailed) return "${platform.displayName} is in App jail"
        globalLockReason(store, nowMillis, zoneId)?.let { return it }
        if (leftSeconds(store, platform) == 0) return "No time left today"
        return null
    }

    fun isToggleOn(store: Store, platform: Platform, toggle: FeedToggle): Boolean {
        val list = store.feedOn[platform.rawValue]
        return if (list != null) toggle.rawValue in list else toggle in FeedToggle.defaults
    }

    fun rollDay(store: Store, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Store {
        val today = dayKey(nowMillis, zoneId)
        if (store.dayKey.isEmpty()) return store.copy(dayKey = today)
        if (store.dayKey == today) return store

        val updatedHistory = if (store.onboarded) {
            val next = store.history + DayRecord(
                day = store.dayKey,
                score = lockedInPercent(store),
                minutes = usedTodayMinutes(store),
                protectedMinutes = protectedMinutes(store)
            )
            if (next.size > 400) next.takeLast(400) else next
        } else {
            store.history
        }

        return store.copy(
            history = updatedHistory,
            dayKey = today,
            deductions = emptyList(),
            usedSeconds = emptyMap(),
            postModesToday = 0,
            dayStartedAtMillis = null
        )
    }

    fun widgetFacts(store: Store, nowMillis: Long): WidgetFacts {
        val apps = store.selectedApps.ifEmpty { Platform.entries }
        val filters = apps.sumOf { p ->
            1 + p.toggles.count { it != FeedToggle.GREYSCALE && isToggleOn(store, p, it) }
        }
        val dtUntil = store.downtimeUntilMillis
        return when {
            downtimeActive(store, nowMillis) && dtUntil != null -> WidgetFacts(
                percent = lockedInPercent(store),
                filters = filters,
                apps = apps.size,
                downtimeOn = true,
                downtimeLine = "Locked until ${formatShortTime(dtUntil)}",
                downtimeSub = "Ends on its own. No early exits in Hard Mode."
            )
            store.sleepEnabled -> {
                val windStart = (store.bedtime - store.windDown + 1440) % 1440
                WidgetFacts(
                    percent = lockedInPercent(store),
                    filters = filters,
                    apps = apps.size,
                    downtimeOn = false,
                    downtimeLine = "Bedtime ${timeString(store.bedtime)}",
                    downtimeSub = "Wind-down starts at ${timeString(windStart)}."
                )
            }
            else -> WidgetFacts(
                percent = lockedInPercent(store),
                filters = filters,
                apps = apps.size,
                downtimeOn = false,
                downtimeLine = "Not scheduled",
                downtimeSub = "Lock every app until a time you pick."
            )
        }
    }

    fun makeCode(random: Random = Random.Default): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(chars[random.nextInt(chars.length)]) }
        }
    }
}

/**
 * Single source of truth ViewModel for CalmFeed Android.
 * Uses debounced IO persistence and adaptive ticking to stay battery-friendly.
 */
@OptIn(FlowPreview::class)
class AppState(
    private val persistence: StorePersistence,
    launchFlags: LaunchFlags = LaunchFlags(),
    private val clock: () -> Long = { System.currentTimeMillis() },
    startTicker: Boolean = true,
    private val onNotify: ((String, String) -> Unit)? = null
) : ViewModel() {

    private val _store: MutableStateFlow<Store>
    val store: StateFlow<Store> get() = _store.asStateFlow()

    private val _now = MutableStateFlow(clock())
    val now: StateFlow<Long> = _now.asStateFlow()

    private val _alert = MutableStateFlow<AlertItem?>(null)
    val alert: StateFlow<AlertItem?> = _alert.asStateFlow()

    private val _activeFeed = MutableStateFlow<Platform?>(null)
    val activeFeed: StateFlow<Platform?> = _activeFeed.asStateFlow()

    private val _shieldedApp = MutableStateFlow<Platform?>(null)
    val shieldedApp: StateFlow<Platform?> = _shieldedApp.asStateFlow()

    private val _appearance = MutableStateFlow(persistence.loadAppearance())
    val appearance: StateFlow<AppearanceChoice> = _appearance.asStateFlow()

    private val _iconStyle = MutableStateFlow(persistence.loadIconStyle())
    val iconStyle: StateFlow<IconStyle> = _iconStyle.asStateFlow()

    private val _modalAlertHosts = MutableStateFlow<List<String>>(emptyList())
    val modalAlertHosts: StateFlow<List<String>> = _modalAlertHosts.asStateFlow()

    private var lastProtectTick = _now.value
    private var lastPublishedMinute = CalmFeedEngine.minuteOfDay(_now.value)
    private var liveTickCount = 0

    init {
        var initial = if (launchFlags.fresh) Store(setupDateMillis = _now.value)
        else persistence.loadStore() ?: Store(setupDateMillis = _now.value)

        if (launchFlags.skipSetup) initial = initial.copy(onboarded = true)
        if (launchFlags.tour) initial = initial.copy(onboarded = true, tutorialStep = 1)
        if (launchFlags.step != null) {
            initial = initial.copy(onboarded = false, onboardingStep = launchFlags.step)
        }
        if (initial.inviteCode.isEmpty()) {
            initial = initial.copy(inviteCode = CalmFeedEngine.makeCode())
        }
        initial = CalmFeedEngine.rollDay(initial, _now.value)
        _store = MutableStateFlow(initial)

        viewModelScope.launch(Dispatchers.IO) {
            _store
                .drop(1)
                .distinctUntilChanged()
                .debounce(300L)
                .collect { snapshot -> persistence.saveStore(snapshot) }
        }

        if (startTicker) {
            viewModelScope.launch {
                while (isActive) {
                    delay(1_000L)
                    tick(clock())
                }
            }
        }
    }

    fun saveNow() {
        val snapshot = _store.value
        viewModelScope.launch(Dispatchers.IO) {
            persistence.saveStore(snapshot)
        }
    }

    fun refreshOnForeground() {
        tick(clock(), forcePublish = true)
    }

    fun beginLiveTick() {
        liveTickCount += 1
    }

    fun endLiveTick() {
        liveTickCount = max(0, liveTickCount - 1)
    }

    fun dismissAlert() {
        _alert.value = null
    }

    fun showAlert(title: String, message: String) {
        _alert.value = AlertItem(title = title, message = message)
    }

    fun registerModalAlertHost(hostId: String) {
        _modalAlertHosts.update { list -> list.filterNot { it == hostId } + hostId }
    }

    fun unregisterModalAlertHost(hostId: String) {
        _modalAlertHosts.update { list -> list.filterNot { it == hostId } }
    }

    fun openFeed(platform: Platform?) {
        _activeFeed.value = platform
    }

    fun showShield(platform: Platform?) {
        _shieldedApp.value = platform
    }

    fun setAppearance(choice: AppearanceChoice) {
        _appearance.value = choice
        persistence.saveAppearance(choice)
    }

    fun setIconStyle(style: IconStyle) {
        _iconStyle.value = style
        persistence.saveIconStyle(style)
    }

    fun updateStore(transform: (Store) -> Store) {
        _store.update(transform)
    }

    // MARK: Clock tick

    private fun needsSecondTick(s: Store, nowMillis: Long): Boolean =
        _activeFeed.value != null ||
            CalmFeedEngine.focusActive(s, nowMillis) ||
            CalmFeedEngine.postModeActive(s, nowMillis) ||
            liveTickCount > 0

    fun tick(nowMillis: Long, forcePublish: Boolean = false) {
        val currentMinute = CalmFeedEngine.minuteOfDay(nowMillis)
        val sBefore = _store.value
        val shouldPublish = forcePublish || needsSecondTick(sBefore, nowMillis) || currentMinute != lastPublishedMinute
        if (shouldPublish) {
            _now.value = nowMillis
            lastPublishedMinute = currentMinute
        }

        val rolled = CalmFeedEngine.rollDay(_store.value, nowMillis)
        if (rolled != _store.value) _store.value = rolled

        val current = _store.value
        val postUntil = current.postModeUntilMillis
        if (postUntil != null && nowMillis >= postUntil) {
            _now.value = nowMillis
            endPostMode(timeUp = true)
        }

        val focusUntil = _store.value.focusUntilMillis
        if (focusUntil != null && nowMillis >= focusUntil) {
            _now.value = nowMillis
            _store.update { it.copy(focusUntilMillis = null, focusStartMillis = null) }
            note("Focus done", "Nice work. Your focus session is over.")
            onNotify?.invoke("Focus done", "Nice work. Your focus session is over.")
            showAlert("Focus done", "You stayed with it. Your apps are back to normal.")
        }

        val downtimeUntil = _store.value.downtimeUntilMillis
        if (downtimeUntil != null && nowMillis >= downtimeUntil) {
            _now.value = nowMillis
            _store.update { it.copy(downtimeUntilMillis = null) }
            note("Downtime over", "Downtime has ended.")
            onNotify?.invoke("Downtime over", "Downtime has ended.")
        }

        val feed = _activeFeed.value
        if (feed != null && CalmFeedEngine.feedBlockReason(_store.value, feed, nowMillis) == null) {
            _store.update { st ->
                val nextUsed = (st.usedSeconds[feed.rawValue] ?: 0) + 1
                st.copy(usedSeconds = st.usedSeconds + (feed.rawValue to nextUsed))
            }
            val lim = _store.value.limits[feed.rawValue]
            if (lim != null && CalmFeedEngine.usedSeconds(_store.value, feed) >= lim * 60) {
                showAlert(
                    "That's today's time",
                    "You've used your $lim minutes for ${feed.displayName}. It resets at midnight."
                )
            }
        }

        checkNags(nowMillis)
        if (nowMillis - lastProtectTick >= 15_000L) {
            addProtected(nowMillis)
        }
    }

    private fun addProtected(nowMillis: Long) {
        val gapSeconds = ((nowMillis - lastProtectTick) / 1000L).toInt()
        lastProtectTick = nowMillis
        if (_store.value.shieldOn && gapSeconds > 0) {
            _store.update { it.copy(protectedSeconds = it.protectedSeconds + min(gapSeconds, 3600)) }
        }
    }

    // MARK: Score & Inbox

    fun deduct(reason: String, points: Int) {
        val entry = Deduction(reason = reason, points = points, atMillis = clock())
        _store.update { it.copy(deductions = listOf(entry) + it.deductions) }
    }

    fun note(title: String, body: String) {
        val entry = InboxNote(title = title, body = body, atMillis = clock())
        _store.update { st ->
            val updated = listOf(entry) + st.inbox
            st.copy(inbox = if (updated.size > 60) updated.take(60) else updated)
        }
    }

    // MARK: Limits

    fun setLimit(platform: Platform, minutes: Int?) {
        val old = _store.value.limits[platform.rawValue]
        if (minutes != null && old != null && minutes > old) {
            deduct("Raised ${platform.displayName} limit", 5)
        }
        if (minutes == null && old != null) {
            deduct("Removed ${platform.displayName} limit", 10)
        }
        _store.update { st ->
            val next = st.limits.toMutableMap()
            if (minutes == null) next.remove(platform.rawValue) else next[platform.rawValue] = minutes
            st.copy(limits = next)
        }
    }

    // MARK: Locks & Sleep

    fun startMyDay() {
        val nowMillis = clock()
        if (CalmFeedEngine.minuteOfDay(nowMillis) < CalmFeedEngine.EARLIEST_WAKE) {
            showAlert(
                "Too early",
                "You can start your day from ${timeString(CalmFeedEngine.EARLIEST_WAKE)}."
            )
            return
        }
        _store.update { it.copy(dayStartedAtMillis = nowMillis) }
        note("Good morning", "Your morning calm runs for ${_store.value.morningLock} minutes.")
    }

    fun toggleJail(platform: Platform) {
        val current = _store.value
        if (platform in current.jailed) {
            if (current.hardMode) {
                blockedByHardMode()
                return
            }
            _store.update { it.copy(jailed = it.jailed - platform) }
            deduct("Let ${platform.displayName} out of jail", 3)
        } else {
            _store.update { it.copy(jailed = it.jailed + platform) }
        }
    }

    fun setShield(on: Boolean) {
        val current = _store.value
        if (!on && current.hardMode) {
            blockedByHardMode()
            return
        }
        val nowMillis = clock()
        if (on) {
            _store.update { it.copy(shieldOn = true, unblockedSinceMillis = null, nagsShown = emptyList()) }
        } else {
            _store.update { it.copy(shieldOn = false, unblockedSinceMillis = nowMillis, nagsShown = emptyList()) }
            deduct("Unblocked all apps", 10)
        }
    }

    private fun checkNags(nowMillis: Long) {
        val current = _store.value
        val since = current.unblockedSinceMillis ?: return
        if (current.shieldOn || !current.notifyNags) return
        val hours = ((nowMillis - since) / 3_600_000L).toInt()
        for (h in CalmFeedEngine.NAG_HOURS) {
            if (hours >= h && h !in _store.value.nagsShown) {
                _store.update { it.copy(nagsShown = it.nagsShown + h) }
                val text = when (h) {
                    1 -> "Your apps have been open for an hour. Lock them again?"
                    6 -> "Six hours unprotected. The feeds are winning today."
                    12 -> "Half a day without your shield. One tap brings it back."
                    else -> "A full day unblocked. Ready to start fresh?"
                }
                note("Still unblocked", text)
                onNotify?.invoke("Still unblocked", text)
            }
        }
    }

    fun blockedByHardMode() {
        showAlert(
            "Hard Mode is on",
            "You can't loosen your settings while Hard Mode is on. Turn it off in Settings first."
        )
    }

    // MARK: Post Mode

    fun startPostMode(platform: Platform, minutes: Int) {
        val current = _store.value
        if (platform in current.jailed) {
            showAlert("In App jail", "Let ${platform.displayName} out of jail first.")
            return
        }
        var mins = minutes
        if (current.hardMode) {
            if (CalmFeedEngine.postModesLeft(current) <= 0) {
                showAlert(
                    "No breaks left",
                    "Hard Mode allows ${CalmFeedEngine.HARD_MODE_BREAKS} Post Modes a day. They reset at midnight."
                )
                return
            }
            mins = CalmFeedEngine.HARD_MODE_BREAK_MINUTES
        }
        val nowMillis = clock()
        _now.value = nowMillis
        _store.update {
            it.copy(
                postModesToday = it.postModesToday + 1,
                postModeApp = platform,
                postModeUntilMillis = nowMillis + mins * 60_000L
            )
        }
        deduct("Post Mode on ${platform.displayName}", 2)
    }

    fun endPostMode(timeUp: Boolean = false) {
        val app = _store.value.postModeApp
        _store.update { it.copy(postModeApp = null, postModeUntilMillis = null) }
        if (app != null && timeUp) {
            note("Time's up", "${app.displayName} is locked again. Hope the post went well.")
            onNotify?.invoke("Time's up", "${app.displayName} is locked again.")
            showAlert("Time's up", "${app.displayName} is locked again.")
        }
    }

    // MARK: Focus and Downtime

    fun startFocus(minutes: Int) {
        val clamped = minutes.coerceIn(15, 120)
        val nowMillis = clock()
        _now.value = nowMillis
        _store.update {
            it.copy(
                focusMinutes = clamped,
                focusStartMillis = nowMillis,
                focusUntilMillis = nowMillis + clamped * 60_000L
            )
        }
    }

    fun endFocusEarly() {
        if (_store.value.hardMode) {
            blockedByHardMode()
            return
        }
        _store.update { it.copy(focusUntilMillis = null, focusStartMillis = null) }
        deduct("Ended focus early", 5)
    }

    fun startDowntime(untilMinuteOfDay: Int) {
        val nowMillis = clock()
        val zone = ZoneId.systemDefault()
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var target = LocalDateTime.of(
            nowZoned.toLocalDate(),
            java.time.LocalTime.of((untilMinuteOfDay / 60) % 24, untilMinuteOfDay % 60)
        ).atZone(zone)
        if (!target.isAfter(nowZoned)) {
            target = target.plusDays(1)
        }
        _now.value = nowMillis
        _store.update { it.copy(downtimeUntilMillis = target.toInstant().toEpochMilli()) }
    }

    fun endDowntime() {
        if (_store.value.hardMode) {
            blockedByHardMode()
            return
        }
        _store.update { it.copy(downtimeUntilMillis = null) }
        deduct("Ended downtime early", 3)
    }

    // MARK: Sleep settings

    fun setSleepEnabled(on: Boolean) {
        if (!on && _store.value.hardMode) {
            blockedByHardMode()
            return
        }
        _store.update { it.copy(sleepEnabled = on) }
        if (on) {
            val s = _store.value
            note("Sleep mode on", "Bedtime ${timeString(s.bedtime)}, wake ${timeString(s.wake)}.")
        }
    }

    fun skipWindDown() {
        if (_store.value.hardMode) {
            blockedByHardMode()
            return
        }
        _store.update { it.copy(windDownSkippedDay = it.dayKey) }
        deduct("Skipped wind-down", 3)
    }

    // MARK: Feed toggles & favorites

    fun setToggle(platform: Platform, toggle: FeedToggle, on: Boolean) {
        if (!on && _store.value.hardMode) {
            blockedByHardMode()
            return
        }
        _store.update { st ->
            val currentList = st.feedOn[platform.rawValue]
                ?: Platform.defaultToggleRawValues[platform].orEmpty()
            val updated = currentList.filterNot { it == toggle.rawValue } +
                if (on) listOf(toggle.rawValue) else emptyList()
            st.copy(feedOn = st.feedOn + (platform.rawValue to updated))
        }
    }

    fun toggleFavorite(platform: Platform) {
        _store.update { st ->
            val next = if (platform.rawValue in st.favorites) {
                st.favorites - platform.rawValue
            } else {
                st.favorites + platform.rawValue
            }
            st.copy(favorites = next)
        }
    }

    // MARK: Family

    fun addChild(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty() || _store.value.children.size >= 5) return
        _store.update { st ->
            st.copy(children = st.children + Child(name = name, code = CalmFeedEngine.makeCode()))
        }
    }

    fun updateChild(childId: String, transform: (Child) -> Child) {
        _store.update { st ->
            st.copy(children = st.children.map { if (it.id == childId) transform(it) else it })
        }
    }

    fun removeChild(childId: String) {
        _store.update { st ->
            st.copy(children = st.children.filterNot { it.id == childId })
        }
    }

    // MARK: Setup and reset

    fun finishSetup() {
        val nowMillis = clock()
        lastProtectTick = nowMillis
        _store.update { st ->
            val kids = if (st.audience == Audience.FAMILY && st.children.isEmpty()) {
                (1..st.childrenCount).map { i -> Child(name = "Child $i", code = CalmFeedEngine.makeCode()) }
            } else {
                st.children
            }
            st.copy(
                setupDateMillis = nowMillis,
                onboarded = true,
                onboardingStep = 0,
                tutorialStep = 1,
                children = kids
            )
        }
        note("Welcome to CalmFeed", "Your shield is on. Tap an app on Home to try it out.")
        saveNow()
    }

    fun setUpAgain() {
        endPostMode()
        _store.update {
            it.copy(onboarded = false, onboardingStep = 0, signatureDone = false)
        }
        saveNow()
    }

    fun activeInviteCode(): String {
        val current = _store.value.inviteCode
        if (current.isNotEmpty()) return current
        val generated = CalmFeedEngine.makeCode()
        _store.update { it.copy(inviteCode = generated) }
        return generated
    }

    fun redeemReferralCode(raw: String): Boolean {
        val cleaned = raw.trim().uppercase()
        if (cleaned.length != 6 || !cleaned.all { it.isLetterOrDigit() }) return false
        val current = _store.value
        if (cleaned == current.inviteCode || cleaned in current.redeemedReferralCodes) return false
        val nextCount = current.friendsJoined + 1
        _store.update {
            it.copy(
                friendsJoined = nextCount,
                redeemedReferralCodes = it.redeemedReferralCodes + cleaned
            )
        }
        note("Friend code redeemed", "Connected with code $cleaned. Friends connected: $nextCount.")
        saveNow()
        return true
    }

    fun syncProEntitlement(active: Boolean) {
        if (_store.value.isPro != active) {
            _store.update { it.copy(isPro = active) }
            saveNow()
        }
    }

    fun clearAll() {
        val nowMillis = clock()
        _store.value = Store(
            setupDateMillis = nowMillis,
            dayKey = CalmFeedEngine.dayKey(nowMillis),
            inviteCode = CalmFeedEngine.makeCode()
        )
        saveNow()
    }

    fun deactivate() {
        val nowMillis = clock()
        _store.update {
            it.copy(
                hardMode = false,
                shieldOn = false,
                unblockedSinceMillis = nowMillis,
                sleepEnabled = false,
                focusUntilMillis = null,
                focusStartMillis = null,
                downtimeUntilMillis = null
            )
        }
        deduct("Turned CalmFeed off", 20)
        saveNow()
    }

    companion object {
        const val SAVE_KEY = "calmfeed.store.v1"

        fun factory(context: Context, launchFlags: LaunchFlags): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appContext = context.applicationContext
                    return AppState(
                        persistence = SharedPrefsPersistence(appContext) {
                            CalmFeedWidgetProvider.requestUpdate(appContext)
                        },
                        launchFlags = launchFlags,
                        onNotify = { title, body -> NotificationHelper.post(appContext, title, body) }
                    ) as T
                }
            }
    }
}
