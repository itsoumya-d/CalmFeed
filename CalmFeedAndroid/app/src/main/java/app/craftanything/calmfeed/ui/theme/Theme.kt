package app.craftanything.calmfeed.ui.theme

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoubleArrow
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.AppearanceChoice
import app.craftanything.calmfeed.model.IconStyle
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Immutable
data class CalmPalette(
    val background: Color,
    val card: Color,
    val cardAlt: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val night: Color = Color(26, 22, 64),
    val isDark: Boolean
)

private val LightCalmPalette = CalmPalette(
    background = Color(246, 244, 239),
    card = Color(255, 255, 255),
    cardAlt = Color(236, 233, 226),
    ink = Color(22, 24, 34),
    muted = Color(110, 112, 124),
    accent = Color(84, 92, 245),
    good = Color(36, 166, 110),
    warn = Color(240, 146, 30),
    bad = Color(226, 64, 64),
    isDark = false
)

private val DarkCalmPalette = CalmPalette(
    background = Color(14, 16, 26),
    card = Color(28, 31, 46),
    cardAlt = Color(38, 42, 60),
    ink = Color(240, 240, 246),
    muted = Color(150, 154, 172),
    accent = Color(130, 138, 255),
    good = Color(72, 210, 140),
    warn = Color(255, 176, 70),
    bad = Color(255, 100, 100),
    isDark = true
)

val LocalCalmColors = compositionLocalOf { LightCalmPalette }
val LocalIconStyle = compositionLocalOf { IconStyle.COLOUR }

object CalmTheme {
    val colors: CalmPalette
        @Composable get() = LocalCalmColors.current

    val storyGradient: Brush = Brush.verticalGradient(
        colors = listOf(Color(20, 20, 40), Color(52, 36, 96))
    )

    val calmGradient: Brush = Brush.linearGradient(
        colors = listOf(Color(98, 104, 250), Color(64, 190, 170))
    )

    fun title(size: TextUnit = 34.sp): TextStyle = TextStyle(
        fontSize = size,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.SansSerif,
        lineHeight = (size.value * 1.15f).sp
    )

    fun head(size: TextUnit = 20.sp): TextStyle = TextStyle(
        fontSize = size,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        lineHeight = (size.value * 1.25f).sp
    )

    fun body(size: TextUnit = 16.sp): TextStyle = TextStyle(
        fontSize = size,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.SansSerif,
        lineHeight = (size.value * 1.35f).sp
    )

    fun caps(size: TextUnit = 12.sp): TextStyle = TextStyle(
        fontSize = size,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.SansSerif,
        letterSpacing = 0.8.sp
    )
}

@Composable
fun CalmFeedTheme(
    appearance: AppearanceChoice,
    iconStyle: IconStyle,
    largerText: Boolean,
    forceDark: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = forceDark || when (appearance) {
        AppearanceChoice.SYSTEM -> isSystemInDarkTheme()
        AppearanceChoice.LIGHT -> false
        AppearanceChoice.DARK -> true
    }
    val palette = if (dark) DarkCalmPalette else LightCalmPalette
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.card,
            onBackground = palette.ink,
            onSurface = palette.ink
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.card,
            onBackground = palette.ink,
            onSurface = palette.ink
        )
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = remember(currentDensity, largerText) {
        if (largerText) Density(currentDensity.density, currentDensity.fontScale * 1.18f)
        else currentDensity
    }

    CompositionLocalProvider(
        LocalCalmColors provides palette,
        LocalIconStyle provides iconStyle,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

// MARK: - Reusable components

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CalmTheme.colors.accent,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "primaryButtonScale"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(if (enabled) color else Color.Gray.copy(alpha = 0.45f))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 17.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CalmTheme.head(18.sp),
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CalmTheme.colors.muted,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CalmTheme.body(15.sp),
            color = if (enabled) color else color.copy(alpha = 0.45f)
        )
    }
}

@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(22.dp),
        color = CalmTheme.colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/**
 * Neutral app badge rendered with CalmFeed's own colour, icon, and initials (Colour / Light / Modern).
 */
@Composable
fun AppBadge(
    platform: Platform,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    dimmed: Boolean = false,
    style: IconStyle? = null
) {
    val current = style ?: LocalIconStyle.current
    val shape = RoundedCornerShape(size * 0.27f)
    val tint = if (dimmed) Color(0xFF7D808E) else platform.tint

    val bgModifier = when (current) {
        IconStyle.COLOUR -> Modifier.background(
            Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0.82f))),
            shape
        )
        IconStyle.LIGHT -> Modifier
            .background(Color.White, shape)
            .background(tint.copy(alpha = 0.08f), shape)
            .border(max(1f, size.value * 0.03f).dp, tint.copy(alpha = 0.35f), shape)
        IconStyle.MODERN -> Modifier
            .background(
                Brush.verticalGradient(listOf(Color(0xFF292929), Color(0xFF0D0D0D))),
                shape
            )
            .border(max(1f, size.value * 0.025f).dp, tint.copy(alpha = 0.55f), shape)
    }

    val fgColor = if (current == IconStyle.COLOUR) Color.White else tint

    Box(
        modifier = modifier
            .size(size)
            .alpha(if (dimmed) 0.55f else 1f)
            .then(
                if (current == IconStyle.LIGHT) Modifier.shadow(3.dp, shape) else Modifier
            )
            .clip(shape)
            .then(bgModifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = platform.icon,
                contentDescription = platform.displayName,
                tint = fgColor,
                modifier = Modifier.size(size * 0.42f)
            )
            Text(
                text = platform.initials,
                style = TextStyle(
                    fontSize = (size.value * 0.18f).sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = fgColor.copy(alpha = if (current == IconStyle.MODERN) 0.78f else 1f)
            )
        }
    }
}

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = CalmTheme.colors.accent
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = CalmTheme.caps(11.sp),
            color = color
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = CalmTheme.caps(12.sp).copy(letterSpacing = 1.2.sp),
        color = CalmTheme.colors.muted,
        modifier = modifier
    )
}

@Composable
fun ProgressBar(
    value: Double,
    modifier: Modifier = Modifier,
    color: Color = CalmTheme.colors.accent,
    height: Dp = 8.dp
) {
    val clamped = value.coerceIn(0.0, 1.0).toFloat()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(CalmTheme.colors.cardAlt)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun SettingToggle(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = ""
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = CalmTheme.body(16.sp), color = CalmTheme.colors.ink)
            if (subtitle.isNotEmpty()) {
                Text(text = subtitle, style = CalmTheme.body(13.sp), color = CalmTheme.colors.muted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CalmTheme.colors.accent
            )
        )
    }
}

/**
 * Slide-to-confirm control used for turning on Hard Mode.
 */
@Composable
fun SlideToConfirm(
    label: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CalmTheme.colors.bad
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val offsetPx = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.CenterStart
    ) {
        val knobDp = 58.dp
        val padPx = with(density) { 4.dp.toPx() }
        val knobPx = with(density) { knobDp.toPx() }
        val maxX = max(1f, with(density) { maxWidth.toPx() } - knobPx - padPx * 2)

        val progress = (offsetPx.value / maxX).coerceIn(0f, 1f)
        Text(
            text = if (done) "Hard Mode is on" else label,
            style = CalmTheme.head(16.sp),
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (done) 1f else 1f - progress)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset((padPx + offsetPx.value).roundToInt(), 0) }
                .size(knobDp)
                .clip(CircleShape)
                .background(color)
                .pointerInput(maxX, done) {
                    if (done) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                offsetPx.snapTo((offsetPx.value + dragAmount).coerceIn(0f, maxX))
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (offsetPx.value > maxX * 0.85f) {
                                    done = true
                                    offsetPx.animateTo(maxX, spring())
                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                    onDone()
                                } else {
                                    offsetPx.animateTo(0f, spring())
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetPx.animateTo(0f, spring()) }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (done) Icons.Rounded.Lock else Icons.Rounded.DoubleArrow,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Multi-touch "Hold with two fingers for N seconds" pad with a filling ring.
 * Uses zero CPU when idle and supports a one-finger accessibility fallback.
 */
@Composable
fun HoldPad(
    seconds: Double,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Hold with two fingers",
    color: Color = CalmTheme.colors.accent
) {
    val view = LocalView.current
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    var oneFinger by remember { mutableStateOf(false) }

    LaunchedEffect(holding, finished, seconds) {
        if (!holding || finished || seconds <= 0.0) return@LaunchedEffect
        val startMs = System.currentTimeMillis()
        val initial = progress
        while (holding && !finished) {
            val elapsedSec = (System.currentTimeMillis() - startMs) / 1000.0
            val next = min(1.0, initial + elapsedSec / seconds).toFloat()
            progress = next
            if (next >= 1f) {
                finished = true
                holding = false
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                onDone()
                return@LaunchedEffect
            }
            delay(16L)
        }
    }

    LaunchedEffect(holding) {
        if (!holding && !finished) {
            progress = 0f
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(220.dp)
                .pointerInput(oneFinger, finished) {
                    val requiredPointers = if (oneFinger) 1 else 2
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent()
                            val downCount = event.changes.count { it.pressed }
                            if (!finished) {
                                holding = downCount >= requiredPointers
                            }
                            if (downCount == 0) {
                                holding = false
                                break
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 14.dp.toPx()
                drawCircle(
                    color = color.copy(alpha = 0.15f),
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Icon(
                    imageVector = when {
                        finished -> Icons.Rounded.Verified
                        oneFinger -> Icons.Rounded.TouchApp
                        else -> Icons.Rounded.PanTool
                    },
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(40.dp)
                )
                val remaining = ceil(seconds * (1.0 - progress)).toInt().coerceAtLeast(1)
                Text(
                    text = when {
                        finished -> "Locked in"
                        holding -> "Keep holding… $remaining"
                        else -> title
                    },
                    style = CalmTheme.head(16.sp),
                    color = color,
                    textAlign = TextAlign.Center
                )
            }
        }
        GhostButton(
            text = if (oneFinger) "Use two fingers" else "Can't use two fingers? Use one",
            onClick = { oneFinger = !oneFinger }
        )
    }
}

// MARK: - Formatting helpers (cached formatters)

private val shortTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

fun Int.mmss(): String {
    val safe = max(0, this)
    return "%d:%02d".format(Locale.US, safe / 60, safe % 60)
}

fun formatShortTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime().format(shortTimeFormatter)

fun timeString(minutesOfDay: Int): String {
    val normalized = ((minutesOfDay % 1440) + 1440) % 1440
    val localTime = LocalTime.of(normalized / 60, normalized % 60)
    return localTime.format(shortTimeFormatter)
}

fun narrowDayLetter(dayKey: String): String = runCatching {
    val date = LocalDate.parse(dayKey)
    date.dayOfWeek.getDisplayName(JavaTextStyle.NARROW, Locale.getDefault())
}.getOrDefault("·")

/**
 * Renders [AppState.alert] inside whichever window is currently on top (root activity or a full-screen Dialog),
 * mirroring SwiftUI's StateAlert view modifier so alerts triggered from Settings or CleanFeed never appear behind them.
 */
@Composable
fun StateAlertDialog(state: AppState, hostId: String = "root") {
    if (hostId != "root") {
        DisposableEffect(hostId) {
            state.registerModalAlertHost(hostId)
            onDispose { state.unregisterModalAlertHost(hostId) }
        }
    }
    val hosts by state.modalAlertHosts.collectAsState()
    val alert by state.alert.collectAsState()
    val topHost = hosts.lastOrNull() ?: "root"
    if (topHost == hostId) {
        alert?.let { item ->
            AlertDialog(
                onDismissRequest = { state.dismissAlert() },
                title = { Text(item.title, style = CalmTheme.head()) },
                text = { Text(item.message, style = CalmTheme.body()) },
                confirmButton = {
                    TextButton(onClick = { state.dismissAlert() }) {
                        Text("OK", color = CalmTheme.colors.accent)
                    }
                }
            )
        }
    }
}
