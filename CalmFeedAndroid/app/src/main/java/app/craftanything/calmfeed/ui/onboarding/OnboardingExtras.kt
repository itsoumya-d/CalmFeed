package app.craftanything.calmfeed.ui.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.Pill
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.SettingToggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// MARK: - Quote cards

@Composable
fun QuotesPage(onNext: () -> Unit) {
    val quotes = remember {
        listOf(
            "You can't get back the time. You can decide where the next hour goes." to Icons.Rounded.History,
            "A feed with no bottom is not a place you finish. It's a place you leave." to Icons.Rounded.ArrowDownward,
            "The people you follow are worth keeping. The endless stream between them is not." to Icons.Rounded.Groups
        )
    }
    val pagerState = rememberPagerState(pageCount = { quotes.size })
    val scope = rememberCoroutineScope()

    OBPage(
        dark = true,
        footer = {
            if (pagerState.currentPage < quotes.lastIndex) {
                PrimaryButton(
                    text = "Next",
                    color = Color.White.copy(alpha = 0.18f),
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }
                )
                GhostButton(text = "Skip", color = Color.White.copy(alpha = 0.65f), onClick = onNext)
            } else {
                PrimaryButton(text = "Continue", onClick = onNext)
            }
        }
    ) {
        Text(
            text = "WORTH REMEMBERING",
            style = CalmTheme.caps(13.sp).copy(letterSpacing = 2.sp),
            color = Color.White.copy(alpha = 0.6f)
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
        ) { i ->
            val (quote, icon) = quotes[i]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(36.dp))
                Text(quote, style = CalmTheme.title(26.sp), color = Color.White)
                Spacer(modifier = Modifier.weight(1f))
                Text("— CalmFeed", style = CalmTheme.body(14.sp), color = Color.White.copy(alpha = 0.5f))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            repeat(quotes.size) { i ->
                Box(
                    modifier = Modifier
                        .size(width = if (i == pagerState.currentPage) 22.dp else 8.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (i == pagerState.currentPage) 1f else 0.25f))
                )
            }
        }
    }
}

// MARK: - Could have done

@Composable
fun CouldHaveDonePage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val years = max(0, 80 - store.age)
    val hours = store.hoursPerDay * 365.0 * years
    val nf = remember { NumberFormat.getIntegerInstance() }

    fun fmtHours(h: Double): String = if (h == h.roundToInt().toDouble()) "${h.toInt()}" else "%.1f".format(Locale.US, h)
    fun times(v: Double): String = if (v >= 10) "${nf.format(v.toInt())}×" else "%.1f×".format(Locale.US, v)

    OBPage(footer = { PrimaryButton("I want that time back", onClick = onNext) }) {
        OBTitle(
            "With that time, you could…",
            "At ${fmtHours(store.hoursPerDay)} hours a day, the rest of your life holds about ${nf.format(hours.toInt())} hours of scrolling."
        )
        FeatRow(Icons.Rounded.Landscape, CalmTheme.colors.accent, "Climb the world's highest mountain", times(hours / 1000.0), "A full expedition is roughly 1,000 waking hours.", 0)
        FeatRow(Icons.Rounded.Public, CalmTheme.colors.good, "Circle the Earth in orbit", times(hours * 60.0 / 92.0), "A space station lap takes about 92 minutes.", 1)
        FeatRow(Icons.Rounded.Palette, CalmTheme.colors.warn, "Paint a famous chapel ceiling", times(hours / 8000.0), "It took one painter about four years of work.", 2)
        FeatRow(Icons.Rounded.PedalBike, CalmTheme.colors.bad, "Cycle to the Moon", times(hours / 19220.0), "384,400 km at an easy 20 km an hour.", 3)
        Text("Rough figures worked out by CalmFeed, just to show the scale.", style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
    }
}

@Composable
private fun FeatRow(icon: ImageVector, tint: Color, title: String, count: String, note: String, index: Int) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 110L)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, spring(), label = "featAlpha")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .clip(RoundedCornerShape(20.dp))
            .background(CalmTheme.colors.card)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0.8f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
            Text(note, style = CalmTheme.body(13.sp), color = CalmTheme.colors.muted)
        }
        Text(count, style = CalmTheme.title(21.sp), color = tint)
    }
}

// MARK: - Clean-Feed Filter Tuning

@Composable
fun PickerGuidePage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    val chosen = store.selectedApps.ifEmpty { listOf(Platform.INSTAGRAM, Platform.YOUTUBE) }
    var activePlatform by remember(chosen) { mutableStateOf(chosen.first()) }

    OBPage(
        footer = {
            PrimaryButton(text = "Save filters & continue", onClick = onNext)
        }
    ) {
        OBTitle(
            "Tune your clean feeds.",
            "Choose what CalmFeed hides when you open each app. Short videos stay off automatically."
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            chosen.take(4).forEach { p ->
                val selected = p == activePlatform
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) CalmTheme.colors.accent.copy(alpha = 0.14f) else CalmTheme.colors.card)
                        .clickable { activePlatform = p }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppBadge(platform = p, size = 34.dp, dimmed = !selected)
                    Text(
                        text = p.initials,
                        style = CalmTheme.caps(11.sp),
                        color = if (selected) CalmTheme.colors.accent else CalmTheme.colors.muted
                    )
                }
            }
        }

        CalmCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = CalmTheme.colors.muted, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hide ${activePlatform.shortForm}", style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
                    Text("Always filtered in CalmFeed.", style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
                }
                Pill("ALWAYS", color = CalmTheme.colors.muted)
            }
            HorizontalDivider(color = CalmTheme.colors.cardAlt)
            activePlatform.toggles.take(5).forEach { toggle ->
                SettingToggle(
                    title = toggle.title,
                    subtitle = toggle.detail,
                    checked = CalmFeedEngine.isToggleOn(store, activePlatform, toggle),
                    onCheckedChange = { on -> state.setToggle(activePlatform, toggle, on) }
                )
            }
        }
    }
}

// MARK: - Home Screen Declutter Checklist

@Composable
fun RemoveAppsPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    var checked by remember { mutableStateOf(emptySet<Platform>()) }
    val apps = store.selectedApps.ifEmpty { listOf(Platform.INSTAGRAM, Platform.TIKTOK, Platform.YOUTUBE) }
    val remaining = apps.filterNot { it in checked }

    OBPage(
        footer = {
            PrimaryButton(
                text = if (remaining.isEmpty()) "All clear — Continue" else "Continue",
                color = if (remaining.isEmpty()) CalmTheme.colors.good else CalmTheme.colors.accent,
                onClick = onNext
            )
            if (remaining.isNotEmpty()) GhostButton(text = "I'll tidy my home screen later", onClick = onNext)
        }
    ) {
        OBTitle(
            "Move distracting apps off your Home Screen.",
            "Out of sight is out of thumb. Keep them installed in your App Drawer and open them calmly through CalmFeed."
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TipRow(Icons.Rounded.TouchApp, "Press and hold an app icon on your Android Home Screen")
            TipRow(Icons.Rounded.RemoveCircle, "Drag it to Remove (not Uninstall)")
            TipRow(Icons.Rounded.ViewAgenda, "Check each app off below once it's tucked away")
        }

        CalmCard {
            apps.forEachIndexed { idx, p ->
                val done = p in checked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            checked = if (done) checked - p else checked + p
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (done) "Moved" else "Not moved yet",
                        tint = if (done) CalmTheme.colors.good else CalmTheme.colors.muted,
                        modifier = Modifier.size(22.dp)
                    )
                    AppBadge(platform = p, size = 34.dp, dimmed = done)
                    Text(
                        text = p.displayName,
                        style = CalmTheme.head(16.sp),
                        color = if (done) CalmTheme.colors.muted else CalmTheme.colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (done) "Moved" else "Tap to check off",
                        style = CalmTheme.body(12.sp),
                        color = if (done) CalmTheme.colors.good else CalmTheme.colors.muted
                    )
                }
                if (idx < apps.lastIndex) HorizontalDivider(color = CalmTheme.colors.cardAlt)
            }
        }
    }
}

@Composable
private fun TipRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.accent, modifier = Modifier.size(22.dp))
        Text(text, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
    }
}
