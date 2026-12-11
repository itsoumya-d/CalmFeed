package app.craftanything.calmfeed

import app.craftanything.calmfeed.model.AppearanceChoice
import app.craftanything.calmfeed.model.BadgeDef
import app.craftanything.calmfeed.model.Deduction
import app.craftanything.calmfeed.model.FeedToggle
import app.craftanything.calmfeed.model.IconStyle
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.model.Store
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.state.SleepPhase
import app.craftanything.calmfeed.state.StorePersistence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

private class InMemoryPersistence(
    private var stored: Store? = null
) : StorePersistence {
    var appearance: AppearanceChoice = AppearanceChoice.SYSTEM
    var iconStyle: IconStyle = IconStyle.COLOUR

    override fun loadStore(): Store? = stored
    override fun saveStore(store: Store) { stored = store }
    override fun loadAppearance(): AppearanceChoice = appearance
    override fun saveAppearance(choice: AppearanceChoice) { appearance = choice }
    override fun loadIconStyle(): IconStyle = iconStyle
    override fun saveIconStyle(style: IconStyle) { iconStyle = style }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppStateLogicTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun lockedInScoreClampsAtZeroAndSumsDeductions() {
        val store = Store(
            deductions = listOf(
                Deduction(reason = "A", points = 60),
                Deduction(reason = "B", points = 55)
            )
        )
        assertEquals(115, CalmFeedEngine.pointsLost(store))
        assertEquals(0, CalmFeedEngine.lockedInPercent(store))
    }

    @Test
    fun sleepPhaseRespectsWindDownAsleepMorningAndSafetyCutoff() {
        val zone = ZoneOffset.UTC
        val store = Store(
            sleepEnabled = true,
            bedtime = 22 * 60,
            wake = 8 * 60,
            windDown = 30,
            morningLock = 60,
            dayKey = "2026-12-11"
        )

        fun millis(h: Int, m: Int): Long =
            LocalDateTime.of(2026, 12, 11, h, m).toInstant(zone).toEpochMilli()

        assertEquals(SleepPhase.NONE, CalmFeedEngine.sleepPhase(store, millis(20, 0), zone))
        assertEquals(SleepPhase.WIND_DOWN, CalmFeedEngine.sleepPhase(store, millis(21, 45), zone))
        assertEquals(SleepPhase.ASLEEP, CalmFeedEngine.sleepPhase(store, millis(23, 15), zone))
        assertEquals(SleepPhase.ASLEEP, CalmFeedEngine.sleepPhase(store, millis(7, 30), zone))
        assertEquals(SleepPhase.MORNING, CalmFeedEngine.sleepPhase(store, millis(8, 20), zone))
        assertEquals(SleepPhase.NONE, CalmFeedEngine.sleepPhase(store, millis(9, 15), zone))

        // Safety cutoff: morning lock never runs past 11:00 even with 240-minute morningLock
        val longMorning = store.copy(wake = 9 * 60, morningLock = 240)
        assertEquals(SleepPhase.MORNING, CalmFeedEngine.sleepPhase(longMorning, millis(10, 59), zone))
        assertEquals(SleepPhase.NONE, CalmFeedEngine.sleepPhase(longMorning, millis(11, 0), zone))

        // After-midnight bedtime (00:30) still transitions cleanly into ASLEEP and MORNING
        val lateBed = store.copy(bedtime = 24 * 60 + 30, wake = 8 * 60, windDown = 30, morningLock = 60)
        assertEquals(SleepPhase.WIND_DOWN, CalmFeedEngine.sleepPhase(lateBed, millis(0, 15), zone))
        assertEquals(SleepPhase.ASLEEP, CalmFeedEngine.sleepPhase(lateBed, millis(1, 0), zone))
        assertEquals(SleepPhase.MORNING, CalmFeedEngine.sleepPhase(lateBed, millis(8, 20), zone))
    }

    @Test
    fun midnightRollDayArchivesPreviousDayAndResetsDailyCounters() {
        val zone = ZoneOffset.UTC
        val day1 = LocalDateTime.of(2026, 12, 10, 23, 59).toInstant(zone).toEpochMilli()
        val day2 = LocalDateTime.of(2026, 12, 11, 0, 1).toInstant(zone).toEpochMilli()

        val store = Store(
            onboarded = true,
            dayKey = CalmFeedEngine.dayKey(day1, zone),
            deductions = listOf(Deduction(reason = "Slip", points = 5)),
            usedSeconds = mapOf(Platform.INSTAGRAM.rawValue to 600),
            postModesToday = 2,
            protectedSeconds = 3600
        )

        val rolled = CalmFeedEngine.rollDay(store, day2, zone)
        assertEquals("2026-12-11", rolled.dayKey)
        assertTrue(rolled.deductions.isEmpty())
        assertTrue(rolled.usedSeconds.isEmpty())
        assertEquals(0, rolled.postModesToday)
        assertEquals(1, rolled.history.size)
        assertEquals(95, rolled.history.first().score)
        assertEquals(10, rolled.history.first().minutes)
        assertEquals(60, rolled.history.first().protectedMinutes)
    }

    @Test
    fun hardModeCapsPostModeBreaksAndPreventsLoosening() {
        var fakeNow = 1_700_000_000_000L
        val state = AppState(
            persistence = InMemoryPersistence(Store(onboarded = true, hardMode = true, shieldOn = true)),
            clock = { fakeNow },
            startTicker = false
        )

        // Turning shield off is blocked in Hard Mode
        state.setShield(false)
        assertTrue(state.store.value.shieldOn)
        assertNotNull(state.alert.value)

        // Two 5-minute Post Mode breaks allowed; third is blocked
        state.startPostMode(Platform.INSTAGRAM, minutes = 10)
        assertEquals(1, state.store.value.postModesToday)
        assertEquals(fakeNow + 5 * 60_000L, state.store.value.postModeUntilMillis)
        state.endPostMode()

        state.startPostMode(Platform.INSTAGRAM, minutes = 10)
        assertEquals(2, state.store.value.postModesToday)
        state.endPostMode()

        state.dismissAlert()
        state.startPostMode(Platform.INSTAGRAM, minutes = 10)
        assertEquals(2, state.store.value.postModesToday)
        assertNull(state.store.value.postModeApp)
        assertNotNull(state.alert.value)
    }

    @Test
    fun badgesAndDefaultFeedTogglesWorkCorrectly() {
        val store = Store(onboarded = true, friendsJoined = 1, protectedSeconds = 300 * 60)
        val firstStep = BadgeDef.all.first { it.id == "first" }
        val guardian = BadgeDef.all.first { it.id == "m300" }
        val ripple = BadgeDef.all.first { it.id == "f1" }
        val waveMaker = BadgeDef.all.first { it.id == "f5" }

        assertTrue(CalmFeedEngine.earned(store, firstStep))
        assertTrue(CalmFeedEngine.earned(store, guardian))
        assertTrue(CalmFeedEngine.earned(store, ripple))
        assertFalse(CalmFeedEngine.earned(store, waveMaker))

        assertTrue(CalmFeedEngine.isToggleOn(store, Platform.INSTAGRAM, FeedToggle.ADS))
        assertFalse(CalmFeedEngine.isToggleOn(store, Platform.INSTAGRAM, FeedToggle.GREYSCALE))
    }

    @Test
    fun makeCodeProducesSixValidCharacters() {
        val code = CalmFeedEngine.makeCode()
        assertEquals(6, code.length)
        assertTrue(code.all { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" })
    }
}
