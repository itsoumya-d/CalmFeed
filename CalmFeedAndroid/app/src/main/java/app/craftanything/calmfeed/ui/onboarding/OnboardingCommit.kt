package app.craftanything.calmfeed.ui.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.ui.pages.StepCircleButton
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.HoldPad
import app.craftanything.calmfeed.ui.theme.Pill
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.SectionLabel
import app.craftanything.calmfeed.ui.theme.SlideToConfirm
import app.craftanything.calmfeed.ui.theme.timeString
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.min

// MARK: - Sleep setup

@Composable
fun SleepSetupPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()

    OBPage(footer = { PrimaryButton("Continue", onClick = onNext) }) {
        OBTitle("Protect your sleep.", "Feeds lock before bed and stay calm for a while after you wake.")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CalmTheme.colors.card)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Use Sleep Mode", style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
            Switch(
                checked = store.sleepEnabled,
                onCheckedChange = { on -> state.updateStore { it.copy(sleepEnabled = on) } },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CalmTheme.colors.accent)
            )
        }
        if (store.sleepEnabled) {
            CalmCard {
                SetupTimeRow("Bedtime", Icons.Rounded.DarkMode, store.bedtime, 18 * 60..26 * 60) { v ->
                    state.updateStore { it.copy(bedtime = v) }
                }
                HorizontalDivider(color = CalmTheme.colors.cardAlt)
                SetupTimeRow("Wake up", Icons.Rounded.WbSunny, store.wake, CalmFeedEngine.EARLIEST_WAKE..CalmFeedEngine.SAFETY_CUTOFF) { v ->
                    state.updateStore { it.copy(wake = v) }
                }
            }
            CalmCard {
                SetupMinutesRow("Wind-down before bed", store.windDown) { v ->
                    state.updateStore { it.copy(windDown = v) }
                }
                HorizontalDivider(color = CalmTheme.colors.cardAlt)
                SetupMinutesRow("Morning calm after waking", store.morningLock) { v ->
                    state.updateStore { it.copy(morningLock = v) }
                }
                Text(
                    text = "Morning calm never runs past ${timeString(CalmFeedEngine.SAFETY_CUTOFF)}. You can tap \"Start my day\" from ${timeString(CalmFeedEngine.EARLIEST_WAKE)}.",
                    style = CalmTheme.body(13.sp),
                    color = CalmTheme.colors.muted
                )
            }
        }
    }
}

@Composable
private fun SetupTimeRow(label: String, icon: ImageVector, value: Int, range: IntRange, onSet: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.ink, modifier = Modifier.size(22.dp))
        Text(label, style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
        StepCircleButton(Icons.Rounded.Remove, "Earlier") { onSet((value - 15).coerceAtLeast(range.first)) }
        Text(timeString(value % 1440), style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
        StepCircleButton(Icons.Rounded.Add, "Later") { onSet((value + 15).coerceAtMost(range.last)) }
    }
}

@Composable
private fun SetupMinutesRow(label: String, value: Int, onSet: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(label, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
            Text("$value min", style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StepCircleButton(Icons.Rounded.Remove, "Less") { onSet((value - 15).coerceAtLeast(0)) }
            StepCircleButton(Icons.Rounded.Add, "More") { onSet((value + 15).coerceAtMost(240)) }
        }
    }
}

// MARK: - Screen Time / Usage Access (simulated)

@Composable
fun ScreenTimePage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    var asking by remember { mutableStateOf(false) }

    OBPage(
        footer = {
            if (store.screenTimeConnected) {
                PrimaryButton("Continue", color = CalmTheme.colors.good, onClick = onNext)
            } else {
                PrimaryButton("Connect App Blocking", onClick = { asking = true })
            }
        }
    ) {
        OBTitle("Connect App Blocking.", "This lets CalmFeed lock the real apps. Your data never leaves your phone.")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (store.screenTimeConnected) Icons.Rounded.Security else Icons.Rounded.HourglassTop,
                contentDescription = null,
                tint = if (store.screenTimeConnected) CalmTheme.colors.good else CalmTheme.colors.accent,
                modifier = Modifier.size(92.dp)
            )
        }
        CalmCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = CalmTheme.colors.accent)
                Text("Simulated in this preview", style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
            }
            Text(
                text = "A production build requests Android Usage Access & Overlay permissions here. This preview simulates connecting locally.",
                style = CalmTheme.body(14.sp),
                color = CalmTheme.colors.muted
            )
        }
    }

    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("\"CalmFeed\" Would Like App Usage Access", style = CalmTheme.head()) },
            text = { Text("Providing access lets CalmFeed see and limit your app use. (Simulated.)", style = CalmTheme.body()) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    state.updateStore { it.copy(screenTimeConnected = true) }
                }) { Text("Continue", color = CalmTheme.colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text("Don't Allow") }
            }
        )
    }
}

// MARK: - Hard Mode

@Composable
fun HardModePage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()

    OBPage(
        footer = {
            PrimaryButton(
                text = if (store.hardMode) "Continue" else "Not now",
                color = if (store.hardMode) CalmTheme.colors.accent else CalmTheme.colors.muted,
                onClick = onNext
            )
        }
    ) {
        OBTitle("Want Hard Mode?", "For when willpower isn't enough. You can turn it off later in Settings.")
        CalmCard {
            RuleRow(Icons.Rounded.Lock, "Settings can't be loosened while it's on")
            RuleRow(Icons.Rounded.Timer, "Post Mode: ${CalmFeedEngine.HARD_MODE_BREAKS} breaks a day, ${CalmFeedEngine.HARD_MODE_BREAK_MINUTES} minutes each")
            RuleRow(Icons.Rounded.RestartAlt, "Breaks reset at midnight")
            RuleRow(Icons.Rounded.DoNotDisturbOn, "Focus and downtime can't be ended early")
        }
        if (store.hardMode) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Verified, contentDescription = null, tint = CalmTheme.colors.bad)
                Text("Hard Mode is on", style = CalmTheme.head(18.sp), color = CalmTheme.colors.bad)
            }
        } else {
            SlideToConfirm(label = "Slide to turn on Hard Mode") {
                state.updateStore { it.copy(hardMode = true) }
            }
        }
    }
}

@Composable
private fun RuleRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.ink, modifier = Modifier.size(18.dp))
        Text(text, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
    }
}

// MARK: - Contract (interactive signature canvas + 5s hold pad)

@Composable
fun ContractPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var held by remember { mutableStateOf(false) }
    val inkColor = CalmTheme.colors.ink

    OBPage(
        footer = {
            PrimaryButton(text = "I commit", enabled = held, onClick = onNext)
        }
    ) {
        OBTitle("Make it a promise.")
        CalmCard {
            Text("I, the person holding this phone, commit to:", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
            PromiseRow("Using my apps on purpose, not by habit", bad = false)
            PromiseRow("Keeping the shield on", bad = false)
            PromiseRow("Giving my time to ${store.goals.firstOrNull()?.lowercase(Locale.getDefault()) ?: "what matters"}", bad = false)
            HorizontalDivider(color = CalmTheme.colors.cardAlt)
            Text("Without this, I risk:", style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
            PromiseRow("Losing hours I'll never get back", bad = true)
            PromiseRow("Worse sleep and a shorter attention span", bad = true)
        }

        SectionLabel("Sign here")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CalmTheme.colors.card)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            strokes.add(listOf(start))
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val lastIdx = strokes.lastIndex
                            if (lastIdx >= 0) {
                                strokes[lastIdx] = strokes[lastIdx] + change.position
                            }
                        },
                        onDragEnd = {
                            if (strokes.isNotEmpty()) {
                                state.updateStore { it.copy(signatureDone = true) }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                strokes.forEach { pts ->
                    if (pts.size > 1) {
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        }
                        drawPath(
                            path = path,
                            color = inkColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
            if (strokes.isEmpty()) {
                Text("Draw your signature", style = CalmTheme.body(15.sp), color = CalmTheme.colors.muted)
            }
        }

        if (strokes.isNotEmpty()) {
            GhostButton(
                text = "Clear signature",
                onClick = {
                    strokes.clear()
                    held = false
                    state.updateStore { it.copy(signatureDone = false) }
                }
            )
        }

        if (store.signatureDone) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                HoldPad(
                    seconds = 5.0,
                    title = "Hold for 5 seconds to commit",
                    onDone = { held = true }
                )
            }
        }
    }
}

@Composable
private fun PromiseRow(text: String, bad: Boolean) {
    val tint = if (bad) CalmTheme.colors.warn else CalmTheme.colors.good
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = if (bad) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(text, style = CalmTheme.body(15.sp), color = tint)
    }
}

// MARK: - Reviews & Paywall

@Composable
fun ReviewsPage(onNext: () -> Unit) {
    val reviews = remember {
        listOf(
            "Got my evenings back" to "I still talk to my friends. I just don't lose two hours to videos any more.",
            "My kids noticed first" to "Dinner is quieter. In a good way.",
            "Finally sticks" to "Other blockers I'd switch off in a minute. The hold and the waiting make me think twice."
        )
    }

    OBPage(footer = { PrimaryButton("Continue", onClick = onNext) }) {
        OBTitle("You're not alone.", "Over a million people use apps like this to take back their time.")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(5) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(20.dp))
            }
            Text("4.8 average", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink, modifier = Modifier.padding(start = 6.dp))
        }
        reviews.forEach { (title, body) ->
            CalmCard {
                Text(title, style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                Text(body, style = CalmTheme.body(15.sp), color = CalmTheme.colors.muted)
                Text(
                    text = "Sample review written for this preview",
                    style = CalmTheme.body(11.sp),
                    color = CalmTheme.colors.muted.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun PaywallPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    var yearly by remember { mutableStateOf(true) }
    var showPromo by remember { mutableStateOf(false) }

    OBPage(
        footer = {
            PrimaryButton("Start free trial", onClick = {
                state.updateStore { it.copy(isPro = true) }
                onNext()
            })
            GhostButton("The free plan is fine", onClick = onNext)
        }
    ) {
        OBTitle("Unlock CalmFeed Pro", "Try it free for 7 days. Cancel any time.")
        CalmCard {
            listOf(
                "All 8 apps, clean",
                "Hard Mode and Sleep Mode",
                "Family controls for up to 5 children",
                "Weekly recap and every badge"
            ).forEach { feat ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = CalmTheme.colors.good, modifier = Modifier.size(18.dp))
                    Text(feat, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
                }
            }
        }
        PlanOption(selected = yearly, title = "Yearly", price = "$—.— / year", tag = "Best value") { yearly = true }
        PlanOption(selected = !yearly, title = "Monthly", price = "$—.— / month", tag = null) { yearly = false }
        Text("Prices are placeholders. Nothing is charged in this preview.", style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
        if (showPromo) {
            OutlinedTextField(
                value = store.promoCode,
                onValueChange = { v -> state.updateStore { it.copy(promoCode = v.uppercase(Locale.US)) } },
                placeholder = { Text("Promo code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        } else {
            GhostButton("Have a promo code?", onClick = { showPromo = true })
        }
    }
}

@Composable
private fun PlanOption(selected: Boolean, title: String, price: String, tag: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CalmTheme.colors.card)
            .border(2.dp, if (selected) CalmTheme.colors.accent else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = CalmTheme.colors.accent
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
            Text(price, style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
        }
        if (tag != null) Pill(tag, color = CalmTheme.colors.good)
    }
}

// MARK: - Building & Try It

@Composable
fun BuildingPage(onNext: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val tasks = remember {
        listOf("Locking your apps", "Cleaning your feeds", "Setting your limits", "Preparing your sleep plan")
    }

    LaunchedEffect(Unit) {
        while (progress < 1f) {
            delay(50L)
            progress = min(1f, progress + 0.015f)
        }
        delay(600L)
        onNext()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(190.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                drawCircle(color = Color.White.copy(alpha = 0.15f), style = Stroke(width = stroke))
                drawArc(
                    brush = CalmTheme.calmGradient,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text("${(progress * 100).toInt()}%", style = CalmTheme.title(40.sp), color = Color.White)
        }
        Spacer(modifier = Modifier.height(28.dp))
        Text("Building your setup…", style = CalmTheme.title(26.sp), color = Color.White)
        Spacer(modifier = Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            tasks.forEachIndexed { i, t ->
                val done = progress >= (i + 1).toFloat() / tasks.size.toFloat()
                Row(
                    modifier = Modifier.alpha(if (done) 1f else 0.5f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(t, style = CalmTheme.body(17.sp), color = Color.White)
                }
            }
        }
    }
}

@Composable
fun TryItPage(state: AppState, onDone: () -> Unit) {
    val store by state.store.collectAsState()
    val first = store.selectedApps.firstOrNull() ?: Platform.INSTAGRAM
    var opened by remember { mutableStateOf<Platform?>(null) }

    val pulse = rememberInfiniteTransition(label = "tryPulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "tryScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = if (opened == null) "Tap ${first.displayName} to try it out" else "That's your clean ${first.displayName}.",
            style = CalmTheme.title(28.sp),
            color = CalmTheme.colors.ink,
            textAlign = TextAlign.Center
        )
        if (opened == null) {
            AppBadge(
                platform = first,
                size = 110.dp,
                modifier = Modifier
                    .scale(scale)
                    .clickable { opened = first }
            )
            Text(
                text = "The real app stays locked. CalmFeed opens a calm version inside.",
                style = CalmTheme.body(15.sp),
                color = CalmTheme.colors.muted,
                textAlign = TextAlign.Center
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TryRow(Icons.Rounded.Cancel, "No ${first.shortForm}", CalmTheme.colors.ink)
                TryRow(Icons.Rounded.Cancel, "No suggested posts", CalmTheme.colors.ink)
                TryRow(Icons.Rounded.Cancel, "No ads", CalmTheme.colors.ink)
                TryRow(Icons.Rounded.CheckCircle, "Friends and messages stay", CalmTheme.colors.good)
            }
            CalmCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Swipe, contentDescription = null, tint = CalmTheme.colors.accent)
                    Text("Swipe left or right on Home", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
                }
                Text("Left: blocking. Right: feed settings and family.", style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        if (opened != null) {
            PrimaryButton(text = "Go to Home", onClick = onDone)
        }
    }
}

@Composable
private fun TryRow(icon: ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(text, style = CalmTheme.head(18.sp), color = color)
    }
}
