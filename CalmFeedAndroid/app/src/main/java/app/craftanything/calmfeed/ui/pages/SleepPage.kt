package app.craftanything.calmfeed.ui.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.state.SleepPhase
import app.craftanything.calmfeed.ui.main.PageScroll
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.SettingToggle
import app.craftanything.calmfeed.ui.theme.timeString
import kotlin.math.max
import kotlin.math.min

@Composable
fun SleepPage(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val phase = CalmFeedEngine.sleepPhase(store, now)
    val minuteOfDay = CalmFeedEngine.minuteOfDay(now)

    PageScroll(
        title = "Sleep",
        subtitle = "Put your phone to bed before you go, and wake up to a quiet morning."
    ) {
        SleepPhaseCard(state = state, phase = phase, minuteOfDay = minuteOfDay)

        CalmCard {
            SettingToggle(
                title = "Sleep mode",
                subtitle = "Locks your apps overnight, with a wind-down before bed and a calm morning.",
                checked = store.sleepEnabled,
                onCheckedChange = { state.setSleepEnabled(it) }
            )
        }

        if (store.sleepEnabled) {
            CalmCard {
                SleepTimeRow("Bedtime", Icons.Rounded.DarkMode, store.bedtime) { v ->
                    if (store.hardMode) state.blockedByHardMode()
                    else state.updateStore { it.copy(bedtime = v) }
                }
                HorizontalDivider(color = CalmTheme.colors.cardAlt)
                SleepTimeRow("Wake up", Icons.Rounded.Alarm, store.wake) { v ->
                    if (store.hardMode) state.blockedByHardMode()
                    else state.updateStore {
                        it.copy(wake = v.coerceIn(CalmFeedEngine.EARLIEST_WAKE, CalmFeedEngine.SAFETY_CUTOFF))
                    }
                }
            }

            CalmCard {
                SleepLengthRow("Wind-down before bed", store.windDown) { v ->
                    if (v < store.windDown && store.hardMode) state.blockedByHardMode()
                    else state.updateStore { it.copy(windDown = v) }
                }
                HorizontalDivider(color = CalmTheme.colors.cardAlt)
                SleepLengthRow("Morning lock after waking", store.morningLock) { v ->
                    if (v < store.morningLock && store.hardMode) state.blockedByHardMode()
                    else state.updateStore { it.copy(morningLock = v) }
                }
                Text("Each can run from 0 to 240 minutes.", style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
            }
        }

        SleepTimelineCard(state = state, minuteOfDay = minuteOfDay)

        Text(
            text = "For your safety, the morning lock always ends by ${timeString(CalmFeedEngine.SAFETY_CUTOFF)}, even if you never tap Start my day. You can start your day from ${timeString(CalmFeedEngine.EARLIEST_WAKE)}.",
            style = CalmTheme.body(12.sp),
            color = CalmTheme.colors.muted
        )
    }
}

@Composable
private fun SleepPhaseCard(state: AppState, phase: SleepPhase, minuteOfDay: Int) {
    val store by state.store.collectAsState()
    val icon = when (phase) {
        SleepPhase.NONE -> if (store.sleepEnabled) Icons.Rounded.NightsStay else Icons.Rounded.DarkMode
        SleepPhase.WIND_DOWN -> Icons.Rounded.NightsStay
        SleepPhase.ASLEEP -> Icons.Rounded.Bedtime
        SleepPhase.MORNING -> Icons.Rounded.WbTwilight
    }
    val title = when (phase) {
        SleepPhase.NONE -> if (store.sleepEnabled) "Bedtime at ${timeString(store.bedtime)}" else "Sleep mode is off"
        SleepPhase.WIND_DOWN -> "Time to wind down"
        SleepPhase.ASLEEP -> "Your apps are asleep"
        SleepPhase.MORNING -> "Good morning"
    }
    val detail = when (phase) {
        SleepPhase.NONE -> if (store.sleepEnabled)
            "Wind-down starts at ${timeString((store.bedtime - store.windDown + 1440) % 1440)}."
        else
            "Turn it on to lock your apps overnight."
        SleepPhase.WIND_DOWN -> "Your apps lock at ${timeString(store.bedtime)}. Put the phone down a little early."
        SleepPhase.ASLEEP -> "They wake up at ${timeString(store.wake)}."
        SleepPhase.MORNING -> "Take a calm start. Apps open after your morning lock, or when you start your day."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    listOf(CalmTheme.colors.night, CalmTheme.colors.night.copy(alpha = 0.72f))
                )
            )
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
        Text(title, style = CalmTheme.title(26.sp), color = Color.White)
        Text(detail, style = CalmTheme.body(15.sp), color = Color.White.copy(alpha = 0.85f))
        when (phase) {
            SleepPhase.MORNING -> PrimaryButton(
                text = "Start my day",
                color = CalmTheme.colors.warn,
                onClick = { state.startMyDay() }
            )
            SleepPhase.ASLEEP -> PrimaryButton(
                text = "I'm up — start my day",
                color = CalmTheme.colors.warn,
                enabled = minuteOfDay >= CalmFeedEngine.EARLIEST_WAKE,
                onClick = { state.startMyDay() }
            )
            SleepPhase.WIND_DOWN -> GhostButton(
                text = "Skip wind-down tonight (−3 points)",
                color = Color.White.copy(alpha = 0.8f),
                onClick = { state.skipWindDown() }
            )
            SleepPhase.NONE -> Unit
        }
    }
}

@Composable
private fun SleepTimeRow(label: String, icon: ImageVector, value: Int, onSet: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.night, modifier = Modifier.size(22.dp))
        Text(label, style = CalmTheme.body(16.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
        StepCircleButton(Icons.Rounded.Remove, "Earlier $label") { onSet((value + 1425) % 1440) }
        Text(timeString(value), style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
        StepCircleButton(Icons.Rounded.Add, "Later $label") { onSet((value + 15) % 1440) }
    }
}

@Composable
private fun SleepLengthRow(label: String, value: Int, onSet: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = CalmTheme.body(16.sp), color = CalmTheme.colors.ink)
            Text(
                text = if (value == 0) "Off" else "$value minutes",
                style = CalmTheme.body(13.sp),
                color = CalmTheme.colors.muted
            )
        }
        StepCircleButton(Icons.Rounded.Remove, "Decrease $label") { onSet(max(0, value - 15)) }
        StepCircleButton(Icons.Rounded.Add, "Increase $label") { onSet(min(240, value + 15)) }
    }
}

@Composable
private fun SleepTimelineCard(state: AppState, minuteOfDay: Int) {
    val store by state.store.collectAsState()
    val cardAlt = CalmTheme.colors.cardAlt
    val nightColor = CalmTheme.colors.night
    val warnColor = CalmTheme.colors.warn
    val badColor = CalmTheme.colors.bad

    CalmCard {
        Text("Your night", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(CircleShape)
        ) {
            val w = size.width
            val h = size.height
            val r = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(color = cardAlt, size = size, cornerRadius = r)

            fun drawBand(fromMin: Int, toMin: Int, color: Color) {
                val a = ((fromMin % 1440) + 1440) % 1440
                val b = ((toMin % 1440) + 1440) % 1440
                if (a == b) return
                if (a < b) {
                    val x = w * a / 1440f
                    val bw = w * (b - a) / 1440f
                    drawRoundRect(color, Offset(x, 0f), Size(bw, h), r)
                } else {
                    val x1 = w * a / 1440f
                    drawRoundRect(color, Offset(x1, 0f), Size(w - x1, h), r)
                    drawRoundRect(color, Offset(0f, 0f), Size(w * b / 1440f, h), r)
                }
            }

            if (store.sleepEnabled) {
                val windStart = (store.bedtime - store.windDown + 1440) % 1440
                drawBand(windStart, store.bedtime, nightColor.copy(alpha = 0.45f))
                drawBand(store.bedtime, store.wake, nightColor)
                drawBand(store.wake, min(store.wake + store.morningLock, CalmFeedEngine.SAFETY_CUTOFF), warnColor)
            }

            val nowX = w * minuteOfDay / 1440f
            drawRect(
                color = badColor,
                topLeft = Offset(nowX - 1.dp.toPx(), 0f),
                size = Size(2.dp.toPx(), h)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { label ->
                Text(label, style = CalmTheme.body(10.sp), color = CalmTheme.colors.muted)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot(nightColor.copy(alpha = 0.45f), "Wind-down")
            LegendDot(nightColor, "Asleep")
            LegendDot(warnColor, "Morning")
            LegendDot(badColor, "Now")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = CalmTheme.body(11.sp), color = CalmTheme.colors.muted)
    }
}
