package app.craftanything.calmfeed.ui.pages

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RemoveModerator
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.ui.main.HomeTour
import app.craftanything.calmfeed.ui.main.LockBanner
import app.craftanything.calmfeed.ui.main.MainTab
import app.craftanything.calmfeed.ui.main.PageScroll
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.Pill
import app.craftanything.calmfeed.ui.theme.ProgressBar
import app.craftanything.calmfeed.ui.theme.SectionLabel
import app.craftanything.calmfeed.ui.theme.formatShortTime
import app.craftanything.calmfeed.ui.theme.mmss
import app.craftanything.calmfeed.ui.theme.narrowDayLetter
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max

@Composable
fun HomePage(
    state: AppState,
    goTo: (MainTab) -> Unit
) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()

    val hour = remember(now) {
        Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).hour
    }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    val globalReason = CalmFeedEngine.globalLockReason(store, now)

    PageScroll(
        title = greeting,
        subtitle = "Stay locked in. Your feeds are calm.",
        trailingIcon = Icons.Rounded.Inbox,
        trailingDescription = "Open You and Inbox",
        onTrailingClick = { goTo(MainTab.YOU) }
    ) {
        if (globalReason != null) LockBanner(state = state, reason = globalReason)
        if (CalmFeedEngine.postModeActive(store, now)) PostModeCard(state = state)
        if (store.tutorialStep == HomeTour.TRY_STEP) TutorialCard(state = state)
        ScoreCard(state = state)
        WeekCard(state = state)
        ShieldCard(state = state)
        AppsGrid(state = state)
        JailCard(state = state)
        SlipsCard(state = state)
    }
}

@Composable
private fun TutorialCard(state: AppState) {
    val store by state.store.collectAsState()
    val first = store.selectedApps.firstOrNull() ?: Platform.INSTAGRAM
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CalmTheme.calmGradient)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.TouchApp,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Tap ${first.displayName} to try it out",
                style = CalmTheme.head(16.sp),
                color = Color.White
            )
            Text(
                text = "See what happens when a blocked app opens.",
                style = CalmTheme.body(13.sp),
                color = Color.White.copy(alpha = 0.85f)
            )
        }
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Dismiss hint",
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier
                .size(22.dp)
                .clickable { state.updateStore { it.copy(tutorialStep = 0) } }
        )
    }
}

@Composable
private fun PostModeCard(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val app = store.postModeApp
    val left = CalmFeedEngine.postModeLeftSeconds(store, now)

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (app != null) AppBadge(platform = app, size = 40.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Post Mode", style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                Text(
                    text = "${app?.displayName ?: "App"} locks again in ${left.mmss()}",
                    style = CalmTheme.body(14.sp),
                    color = CalmTheme.colors.muted
                )
            }
            Text(
                text = "Lock now",
                style = CalmTheme.head(14.sp),
                color = CalmTheme.colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { state.endPostMode() }
                    .padding(6.dp)
            )
        }
    }
}

@Composable
private fun ScoreCard(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()

    val pct = CalmFeedEngine.lockedInPercent(store)
    val ringColor = when {
        pct >= 90 -> CalmTheme.colors.good
        pct >= 60 -> CalmTheme.colors.warn
        else -> CalmTheme.colors.bad
    }
    val sweepFraction by animateFloatAsState(
        targetValue = pct / 100f,
        animationSpec = spring(),
        label = "scoreRing"
    )
    val used = CalmFeedEngine.usedTodayMinutes(store)
    val goal = CalmFeedEngine.DAILY_GOAL_MINUTES
    val reclaimed = CalmFeedEngine.reclaimedMinutes(store, now)
    val lockedDays = CalmFeedEngine.lockedDays(store)

    CalmCard(padding = 20.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(138.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 16.dp.toPx()
                    drawCircle(
                        color = ringColor.copy(alpha = 0.15f),
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepFraction,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$pct%", style = CalmTheme.title(32.sp), color = CalmTheme.colors.ink)
                    Text("LOCKED IN", style = CalmTheme.caps(10.sp), color = CalmTheme.colors.muted)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatLine("$used min", "in feeds today")
                StatLine("$reclaimed min", "taken back since setup")
                StatLine("$lockedDays", if (lockedDays == 1) "locked-in day" else "locked-in days")
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = CalmTheme.colors.cardAlt
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Daily goal", style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
            Text("$used / $goal min", style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
        }

        ProgressBar(
            value = used.toDouble() / goal.toDouble(),
            color = if (used > goal) CalmTheme.colors.bad else CalmTheme.colors.good
        )

        Text(
            text = if (used > goal) "Over today's goal. Tomorrow is a fresh start."
            else "Stay under $goal minutes of feeds to keep your day.",
            style = CalmTheme.body(13.sp),
            color = CalmTheme.colors.muted
        )
    }
}

@Composable
private fun StatLine(value: String, label: String) {
    Column {
        Text(value, style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink)
        Text(label, style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
    }
}

@Composable
private fun WeekCard(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val last7 = remember(store.history, store.dayKey, store.deductions, now) {
        CalmFeedEngine.last7(store, now)
    }
    val yesterday = remember(store.history, now) {
        CalmFeedEngine.yesterday(store, now)
    }

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("This week")
            if (yesterday != null) {
                Text(
                    text = "Yesterday ${yesterday.score}%",
                    style = CalmTheme.body(13.sp),
                    color = CalmTheme.colors.muted
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            last7.forEachIndexed { idx, record ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .clip(CircleShape)
                            .background(CalmTheme.colors.cardAlt),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (record.score >= 0) {
                            val barColor = when {
                                record.score >= 90 -> CalmTheme.colors.good
                                record.score >= 60 -> CalmTheme.colors.warn
                                else -> CalmTheme.colors.bad
                            }
                            val h = max(8f, 90f * record.score / 100f).dp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(h)
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }
                    }
                    Text(
                        text = narrowDayLetter(record.day),
                        style = CalmTheme.caps(11.sp),
                        color = if (idx == 6) CalmTheme.colors.accent else CalmTheme.colors.muted
                    )
                }
            }
        }

        Text(
            text = "Bars show how locked in you stayed. Green means 90% or more.",
            style = CalmTheme.body(12.sp),
            color = CalmTheme.colors.muted
        )
    }
}

@Composable
private fun ShieldCard(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val on = store.shieldOn
    val tone = if (on) CalmTheme.colors.good else CalmTheme.colors.bad

    val sinceText = store.unblockedSinceMillis?.let { since ->
        val mins = ((now - since) / 60_000L).toInt().coerceAtLeast(0)
        if (mins < 60) "Unblocked for $mins min" else "Unblocked for ${mins / 60} h ${mins % 60} min"
    } ?: "Turn the shield back on any time."

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(tone.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (on) Icons.Rounded.Shield else Icons.Rounded.RemoveModerator,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (on) "Apps are blocked" else "Apps are unblocked",
                    style = CalmTheme.head(17.sp),
                    color = CalmTheme.colors.ink
                )
                Text(
                    text = if (on) "Use the clean feeds in CalmFeed instead." else sinceText,
                    style = CalmTheme.body(13.sp),
                    color = CalmTheme.colors.muted
                )
            }
            Switch(
                checked = on,
                onCheckedChange = { state.setShield(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = CalmTheme.colors.good
                )
            )
        }
        if (store.hardMode) {
            Pill(text = "HARD MODE ON", color = CalmTheme.colors.bad)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppsGrid(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val apps = store.selectedApps.ifEmpty { Platform.entries }

    CalmCard {
        SectionLabel("Your apps")
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            apps.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { platform ->
                        var menuOpen by remember(platform) { mutableStateOf(false) }
                        val shielded = CalmFeedEngine.isShielded(store, platform, now)
                        val jailed = platform in store.jailed
                        val feedBlocked = CalmFeedEngine.feedBlockReason(store, platform, now) != null
                        val leftSec = CalmFeedEngine.leftSeconds(store, platform)
                        val caption = leftSec?.let { "${it / 60} min left" } ?: platform.displayName

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (store.tutorialStep == HomeTour.TRY_STEP) {
                                                state.updateStore { it.copy(tutorialStep = 0) }
                                            }
                                            if (shielded) state.showShield(platform)
                                            else state.openFeed(platform)
                                        },
                                        onLongClick = { menuOpen = true }
                                    )
                                    .padding(4.dp)
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    AppBadge(platform = platform, size = 56.dp, dimmed = shielded)
                                    if (shielded) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 6.dp, y = (-6).dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(if (jailed) CalmTheme.colors.bad else CalmTheme.colors.ink),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Locked",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = caption,
                                    style = CalmTheme.body(11.sp),
                                    color = CalmTheme.colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Open clean feed") },
                                    enabled = !feedBlocked,
                                    onClick = {
                                        menuOpen = false
                                        state.openFeed(platform)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (jailed) "Let out of jail" else "Put in App jail") },
                                    onClick = {
                                        menuOpen = false
                                        state.toggleJail(platform)
                                    }
                                )
                            }
                        }
                    }
                    repeat(4 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Text(
            text = "Tap an app to open it, or press and hold for options. Blocked apps show the shield; the clean feed is always one tap away.",
            style = CalmTheme.body(12.sp),
            color = CalmTheme.colors.muted
        )
    }
}

@Composable
private fun JailCard(state: AppState) {
    val store by state.store.collectAsState()
    var addMenuOpen by remember { mutableStateOf(false) }
    val available = Platform.entries.filterNot { it in store.jailed }

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = CalmTheme.colors.bad,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "App jail",
                style = CalmTheme.head(17.sp),
                color = CalmTheme.colors.ink,
                modifier = Modifier.weight(1f)
            )
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = available.isNotEmpty()) { addMenuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add app to jail",
                        tint = CalmTheme.colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Add", style = CalmTheme.head(14.sp), color = CalmTheme.colors.accent)
                }
                DropdownMenu(expanded = addMenuOpen, onDismissRequest = { addMenuOpen = false }) {
                    available.forEach { platform ->
                        DropdownMenuItem(
                            text = { Text(platform.displayName) },
                            onClick = {
                                addMenuOpen = false
                                state.toggleJail(platform)
                            }
                        )
                    }
                }
            }
        }
        Text(
            text = "Jailed apps stay locked: no clean feed, no Post Mode. Letting one out costs 3 points.",
            style = CalmTheme.body(13.sp),
            color = CalmTheme.colors.muted
        )
        if (store.jailed.isEmpty()) {
            Text(
                text = "Nothing in jail.",
                style = CalmTheme.body(14.sp),
                color = CalmTheme.colors.muted,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            store.jailed.forEach { platform ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppBadge(platform = platform, size = 34.dp)
                    Text(
                        text = platform.displayName,
                        style = CalmTheme.body(15.sp),
                        color = CalmTheme.colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Let out",
                        style = CalmTheme.head(13.sp),
                        color = CalmTheme.colors.bad,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { state.toggleJail(platform) }
                            .padding(6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlipsCard(state: AppState) {
    val store by state.store.collectAsState()
    val lost = CalmFeedEngine.pointsLost(store)

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Today's slips")
            Text(
                text = "−$lost",
                style = CalmTheme.head(15.sp),
                color = if (lost == 0) CalmTheme.colors.good else CalmTheme.colors.bad
            )
        }
        if (store.deductions.isEmpty()) {
            Text(
                text = "No slips today. Fully locked in.",
                style = CalmTheme.body(14.sp),
                color = CalmTheme.colors.muted
            )
        } else {
            store.deductions.take(12).forEach { deduction ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(deduction.reason, style = CalmTheme.body(14.sp), color = CalmTheme.colors.ink)
                        Text(
                            formatShortTime(deduction.atMillis),
                            style = CalmTheme.body(11.sp),
                            color = CalmTheme.colors.muted
                        )
                    }
                    Text("−${deduction.points}%", style = CalmTheme.head(14.sp), color = CalmTheme.colors.bad)
                }
            }
        }
    }
}
