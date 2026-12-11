package app.craftanything.calmfeed.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.ui.main.LockBanner
import app.craftanything.calmfeed.ui.main.PageScroll
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.Pill
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.ProgressBar
import app.craftanything.calmfeed.ui.theme.SectionLabel
import app.craftanything.calmfeed.ui.theme.formatShortTime
import app.craftanything.calmfeed.ui.theme.mmss
import app.craftanything.calmfeed.ui.theme.timeString
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LimitsPage(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()

    var editing by remember { mutableStateOf<Platform?>(null) }
    var focusPick by remember { mutableFloatStateOf(store.focusMinutes.toFloat()) }
    var downtimeEnd by remember {
        mutableIntStateOf(((CalmFeedEngine.minuteOfDay(now) / 15 + 4) * 15) % 1440)
    }
    var postPick by remember { mutableStateOf(Platform.INSTAGRAM) }

    val globalReason = CalmFeedEngine.globalLockReason(store, now)
    val apps = store.selectedApps.ifEmpty { Platform.entries }

    PageScroll(
        title = "Limits",
        subtitle = "Set a budget for each app. Raising one takes a moment on purpose."
    ) {
        if (globalReason != null) LockBanner(state = state, reason = globalReason)

        FocusCard(
            state = state,
            focusPick = focusPick,
            onFocusPickChange = { focusPick = it }
        )

        PostModeCardSection(
            state = state,
            postPick = postPick,
            onPickChange = { postPick = it }
        )

        SectionLabel("DAILY LIMITS")
        CalmCard {
            apps.forEachIndexed { idx, platform ->
                LimitRow(
                    state = state,
                    platform = platform,
                    onClick = { editing = platform }
                )
                if (idx < apps.lastIndex) {
                    HorizontalDivider(color = CalmTheme.colors.cardAlt)
                }
            }
        }
        Text(
            text = "Limits reset at midnight. Lowering a limit is instant. Raising or removing one asks you to type a sentence and wait ${CalmFeedEngine.RAISE_WAIT_SECONDS} seconds, and costs points.",
            style = CalmTheme.body(12.sp),
            color = CalmTheme.colors.muted
        )

        DowntimeCard(
            state = state,
            downtimeEnd = downtimeEnd,
            onDowntimeEndChange = { downtimeEnd = it }
        )
    }

    editing?.let { platform ->
        ModalBottomSheet(
            onDismissRequest = { editing = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CalmTheme.colors.background
        ) {
            LimitEditorSheet(
                state = state,
                platform = platform,
                onDismiss = { editing = null }
            )
        }
    }
}

@Composable
private fun LimitRow(state: AppState, platform: Platform, onClick: () -> Unit) {
    val store by state.store.collectAsState()
    val used = CalmFeedEngine.usedSeconds(store, platform)
    val lim = CalmFeedEngine.limit(store, platform)
    val left = CalmFeedEngine.leftSeconds(store, platform)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppBadge(platform = platform, size = 38.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(platform.displayName, style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
                Text(
                    text = lim?.let { "${used / 60} of $it min used" } ?: "${used / 60} min used · no limit",
                    style = CalmTheme.body(13.sp),
                    color = CalmTheme.colors.muted
                )
            }
            when {
                left == 0 -> Pill(text = "TIME'S UP", color = CalmTheme.colors.bad)
                lim != null -> Text("${lim}m", style = CalmTheme.head(16.sp), color = CalmTheme.colors.accent)
                else -> Text("Set", style = CalmTheme.head(15.sp), color = CalmTheme.colors.accent)
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = CalmTheme.colors.muted,
                modifier = Modifier.size(18.dp)
            )
        }
        if (lim != null && lim > 0) {
            ProgressBar(
                value = min(1.0, used.toDouble() / (lim * 60).toDouble()),
                color = if (used >= lim * 60) CalmTheme.colors.bad else CalmTheme.colors.accent,
                height = 6.dp
            )
        }
    }
}

@Composable
private fun FocusCard(
    state: AppState,
    focusPick: Float,
    onFocusPickChange: (Float) -> Unit
) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val active = CalmFeedEngine.focusActive(store, now)

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = CalmTheme.colors.accent)
            Text("Focus", style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
            if (active) Pill("ON", color = CalmTheme.colors.good)
        }

        val until = store.focusUntilMillis
        val start = store.focusStartMillis
        if (active && until != null && start != null) {
            val totalSec = ((until - start) / 1000L).coerceAtLeast(1L).toDouble()
            val leftSec = max(0, ((until - now) / 1000L).toInt())
            Text(leftSec.mmss(), style = CalmTheme.title(44.sp), color = CalmTheme.colors.ink)
            ProgressBar(value = 1.0 - leftSec.toDouble() / totalSec, color = CalmTheme.colors.good)
            Text(
                text = "Every app is locked until ${formatShortTime(until)}. Stay with it.",
                style = CalmTheme.body(14.sp),
                color = CalmTheme.colors.muted
            )
            GhostButton(text = "End early (−5 points)", onClick = { state.endFocusEarly() })
        } else {
            Text(
                text = "Lock every app for a set time so you can get something done.",
                style = CalmTheme.body(14.sp),
                color = CalmTheme.colors.muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text("${focusPick.roundToInt()} min", style = CalmTheme.title(30.sp), color = CalmTheme.colors.ink)
                Text("15 – 120", style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
            }
            Slider(
                value = focusPick,
                onValueChange = { onFocusPickChange((it / 5f).roundToInt() * 5f) },
                valueRange = 15f..120f,
                colors = SliderDefaults.colors(
                    thumbColor = CalmTheme.colors.accent,
                    activeTrackColor = CalmTheme.colors.accent
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25, 45, 60, 90).forEach { m ->
                    val selected = focusPick.roundToInt() == m
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) CalmTheme.colors.accent.copy(alpha = 0.18f) else CalmTheme.colors.cardAlt)
                            .clickable { onFocusPickChange(m.toFloat()) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("$m", style = CalmTheme.head(13.sp), color = CalmTheme.colors.ink)
                    }
                }
            }
            PrimaryButton(
                text = "Start focus",
                onClick = { state.startFocus(focusPick.roundToInt()) }
            )
        }
    }
}

@Composable
private fun PostModeCardSection(
    state: AppState,
    postPick: Platform,
    onPickChange: (Platform) -> Unit
) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val active = CalmFeedEngine.postModeActive(store, now)
    val leftBreaks = CalmFeedEngine.postModesLeft(store)
    var pickerOpen by remember { mutableStateOf(false) }

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = CalmTheme.colors.warn)
            Text("Post Mode", style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
            if (store.hardMode) {
                Pill("$leftBreaks of ${CalmFeedEngine.HARD_MODE_BREAKS} left", color = CalmTheme.colors.warn)
            }
        }

        val activeApp = store.postModeApp
        if (active && activeApp != null) {
            val leftSec = CalmFeedEngine.postModeLeftSeconds(store, now)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppBadge(platform = activeApp, size = 40.dp)
                Column {
                    Text("${activeApp.displayName} is open", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
                    Text(
                        text = "${leftSec.mmss()} left, then it locks again",
                        style = CalmTheme.body(13.sp),
                        color = CalmTheme.colors.muted
                    )
                }
            }
            PrimaryButton(
                text = "Lock it now",
                color = CalmTheme.colors.ink,
                onClick = { state.endPostMode() }
            )
        } else {
            Text(
                text = if (store.hardMode)
                    "Need to post or reply? Open the full app for ${CalmFeedEngine.HARD_MODE_BREAK_MINUTES} minutes. Hard Mode gives you ${CalmFeedEngine.HARD_MODE_BREAKS} a day; they reset at midnight."
                else
                    "Need to post or reply? Open the full app for 10 minutes, then it locks itself again.",
                style = CalmTheme.body(14.sp),
                color = CalmTheme.colors.muted
            )
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CalmTheme.colors.cardAlt)
                        .clickable { pickerOpen = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("App: ${postPick.displayName}", style = CalmTheme.head(15.sp), color = CalmTheme.colors.accent)
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = CalmTheme.colors.accent)
                }
                DropdownMenu(expanded = pickerOpen, onDismissRequest = { pickerOpen = false }) {
                    Platform.entries.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.displayName) },
                            onClick = {
                                onPickChange(p)
                                pickerOpen = false
                            }
                        )
                    }
                }
            }
            val enabled = !(store.hardMode && leftBreaks == 0)
            PrimaryButton(
                text = "Start Post Mode",
                color = CalmTheme.colors.warn,
                enabled = enabled,
                onClick = { state.startPostMode(postPick, minutes = 10) }
            )
        }
    }
}

@Composable
private fun DowntimeCard(
    state: AppState,
    downtimeEnd: Int,
    onDowntimeEndChange: (Int) -> Unit
) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val active = CalmFeedEngine.downtimeActive(store, now)

    CalmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = CalmTheme.colors.night)
            Text("Downtime", style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
            if (active) Pill("ON", color = CalmTheme.colors.night)
        }

        val until = store.downtimeUntilMillis
        if (active && until != null) {
            Text("Everything is locked until ${formatShortTime(until)}.", style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
            GhostButton(text = "End downtime (−3 points)", onClick = { state.endDowntime() })
        } else {
            Text(
                text = "Lock every app from now until a time you choose.",
                style = CalmTheme.body(14.sp),
                color = CalmTheme.colors.muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Until", style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StepCircleButton(Icons.Rounded.Remove, "Earlier") {
                        onDowntimeEndChange((downtimeEnd + 1425) % 1440)
                    }
                    Text(timeString(downtimeEnd), style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
                    StepCircleButton(Icons.Rounded.Add, "Later") {
                        onDowntimeEndChange((downtimeEnd + 15) % 1440)
                    }
                }
            }
            PrimaryButton(
                text = "Start downtime",
                color = CalmTheme.colors.night,
                onClick = { state.startDowntime(downtimeEnd) }
            )
        }
    }
}

@Composable
internal fun StepCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(CalmTheme.colors.cardAlt)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = CalmTheme.colors.ink, modifier = Modifier.size(18.dp))
    }
}

// MARK: - Limit editor bottom sheet (typed sentence + 60s wait gate when raising/removing)

@Composable
private fun LimitEditorSheet(
    state: AppState,
    platform: Platform,
    onDismiss: () -> Unit
) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()

    val current = CalmFeedEngine.limit(store, platform)
    var minutes by remember(platform) { mutableFloatStateOf((current ?: 30).toFloat()) }
    var noLimit by remember(platform) { mutableStateOf(false) }
    var typed by remember(platform) { mutableStateOf("") }
    var waitStartedMillis by remember(platform) { mutableStateOf<Long?>(null) }

    DisposableEffect(Unit) {
        state.beginLiveTick()
        onDispose { state.endLiveTick() }
    }

    val newValue: Int? = if (noLimit) null else minutes.roundToInt()
    val isLoosening = when {
        current == null -> false
        newValue == null -> true
        else -> newValue > current
    }
    val sentenceOk = typed.trim().equals(CalmFeedEngine.RAISE_SENTENCE, ignoreCase = true)

    LaunchedEffect(sentenceOk) {
        if (sentenceOk && waitStartedMillis == null) {
            waitStartedMillis = state.now.value
        }
    }

    val waitLeft = waitStartedMillis?.let { started ->
        max(0, CalmFeedEngine.RAISE_WAIT_SECONDS - ((now - started) / 1000L).toInt())
    } ?: CalmFeedEngine.RAISE_WAIT_SECONDS

    val canSave = !isLoosening || (!store.hardMode && sentenceOk && waitStartedMillis != null && waitLeft == 0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Daily limit", style = CalmTheme.head(20.sp), color = CalmTheme.colors.ink)
            GhostButton(text = "Cancel", onClick = onDismiss)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppBadge(platform = platform, size = 48.dp)
            Column {
                Text(platform.displayName, style = CalmTheme.head(20.sp), color = CalmTheme.colors.ink)
                Text(
                    text = "Used today: ${CalmFeedEngine.usedSeconds(store, platform) / 60} min",
                    style = CalmTheme.body(14.sp),
                    color = CalmTheme.colors.muted
                )
            }
        }

        CalmCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("No daily limit", style = CalmTheme.body(16.sp), color = CalmTheme.colors.ink)
                Switch(
                    checked = noLimit,
                    onCheckedChange = { noLimit = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CalmTheme.colors.accent
                    )
                )
            }
            if (!noLimit) {
                Text("${minutes.roundToInt()} minutes a day", style = CalmTheme.title(28.sp), color = CalmTheme.colors.ink)
                Slider(
                    value = minutes,
                    onValueChange = { minutes = (it / 5f).roundToInt() * 5f },
                    valueRange = 5f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = CalmTheme.colors.accent,
                        activeTrackColor = CalmTheme.colors.accent
                    )
                )
            }
        }

        if (isLoosening) {
            CalmCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = CalmTheme.colors.bad)
                    Text("Raising a limit", style = CalmTheme.head(16.sp), color = CalmTheme.colors.bad)
                }
                if (store.hardMode) {
                    Text(
                        text = "Hard Mode is on, so limits can't be raised. Turn it off in Settings first.",
                        style = CalmTheme.body(14.sp),
                        color = CalmTheme.colors.muted
                    )
                } else {
                    Text("Type this sentence exactly:", style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
                    Text("“${CalmFeedEngine.RAISE_SENTENCE}”", style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        placeholder = { Text("Type it here") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (sentenceOk) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (waitLeft == 0) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (waitLeft == 0) CalmTheme.colors.good else CalmTheme.colors.warn
                            )
                            Text(
                                text = if (waitLeft == 0) "Okay. You can raise it now."
                                else "Wait $waitLeft seconds… still want to?",
                                style = CalmTheme.body(14.sp),
                                color = CalmTheme.colors.ink
                            )
                        }
                        ProgressBar(
                            value = 1.0 - waitLeft.toDouble() / CalmFeedEngine.RAISE_WAIT_SECONDS.toDouble(),
                            color = CalmTheme.colors.warn,
                            height = 6.dp
                        )
                    }
                    Text(
                        text = if (newValue == null) "Removing the limit costs 10 points."
                        else "Raising the limit costs 5 points.",
                        style = CalmTheme.body(12.sp),
                        color = CalmTheme.colors.muted
                    )
                }
            }
        }

        PrimaryButton(
            text = if (isLoosening) "Raise limit" else "Save",
            color = if (isLoosening) CalmTheme.colors.bad else CalmTheme.colors.accent,
            enabled = canSave,
            onClick = {
                if (isLoosening && store.hardMode) {
                    state.blockedByHardMode()
                    return@PrimaryButton
                }
                state.setLimit(platform, newValue)
                onDismiss()
            }
        )
    }
}
