package app.craftanything.calmfeed.ui.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.Pill
import app.craftanything.calmfeed.ui.theme.PrimaryButton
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

// MARK: - 3-step picker practice

@Composable
fun PickerGuidePage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    var open by remember { mutableStateOf(false) }
    var ticked by remember { mutableStateOf(emptySet<Platform>()) }
    var done by remember { mutableStateOf(false) }

    val stage = when {
        done -> 3
        !open -> 0
        ticked.containsAll(store.selectedApps) -> 2
        else -> 1
    }

    val steps = listOf("Open the Social group", "Tick each app you chose", "Tap Done")

    OBPage(
        footer = {
            PrimaryButton(
                text = if (done) "Continue" else "Finish the three steps",
                color = CalmTheme.colors.good,
                enabled = done,
                onClick = onNext
            )
            if (!done) GhostButton(text = "Skip the practice", onClick = onNext)
        }
    ) {
        OBTitle("Pick the apps to lock.", "Your phone shows its own list. Here's how to fill it in, in three taps.")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.forEachIndexed { i, label ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    i < stage -> CalmTheme.colors.good
                                    i == stage -> CalmTheme.colors.accent
                                    else -> CalmTheme.colors.cardAlt
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (i < stage) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        } else {
                            Text("${i + 1}", style = CalmTheme.caps(13.sp), color = if (i <= stage) Color.White else CalmTheme.colors.muted)
                        }
                    }
                    Text(
                        text = label,
                        style = CalmTheme.body(12.sp),
                        color = if (i == stage) CalmTheme.colors.ink else CalmTheme.colors.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CalmTheme.colors.card)
                .border(1.dp, CalmTheme.colors.ink.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Cancel", style = CalmTheme.body(15.sp), color = CalmTheme.colors.muted)
                Text("Choose Apps", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
                Text(
                    text = "Done",
                    style = CalmTheme.head(16.sp),
                    color = if (stage == 2) CalmTheme.colors.accent else CalmTheme.colors.muted,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(if (stage == 2) 2.dp else 0.dp, CalmTheme.colors.accent, CircleShape)
                        .clickable(enabled = stage == 2) { done = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            HorizontalDivider(color = CalmTheme.colors.cardAlt)
            PickerCategoryRow(Icons.Rounded.Apps, "All Apps & Categories", Color.Gray)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (stage == 0) CalmTheme.colors.accent.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { open = !open }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF2196F3)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Forum, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Text("Social", style = CalmTheme.body(16.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (open) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = CalmTheme.colors.muted
                )
            }
            if (open) {
                Platform.entries.forEach { p ->
                    val on = p in ticked
                    val wanted = p in store.selectedApps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !done) {
                                ticked = if (on) ticked - p else ticked + p
                            }
                            .padding(start = 30.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (on) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (on) CalmTheme.colors.accent else CalmTheme.colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                        AppBadge(platform = p, size = 28.dp)
                        Text(p.displayName, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
                        if (wanted && !on) Pill("TICK", color = CalmTheme.colors.accent)
                    }
                }
            }
            PickerCategoryRow(Icons.Rounded.SportsEsports, "Games", Color(0xFF9C27B0))
            PickerCategoryRow(Icons.Rounded.LiveTv, "Entertainment", Color(0xFFFF9800))
        }

        Text(
            text = "Practice copy of the system app picker. A real device shows Android's system permissions.",
            style = CalmTheme.body(12.sp),
            color = CalmTheme.colors.muted
        )
    }
}

@Composable
private fun PickerCategoryRow(icon: ImageVector, label: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Text(label, style = CalmTheme.body(16.sp), color = CalmTheme.colors.muted, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CalmTheme.colors.muted.copy(alpha = 0.5f))
    }
}

// MARK: - Move real apps off home screen

@Composable
fun RemoveAppsPage(state: AppState, onNext: () -> Unit) {
    val store by state.store.collectAsState()
    var removed by remember { mutableStateOf(emptySet<Platform>()) }
    val apps = store.selectedApps
    val remaining = apps.filterNot { it in removed }

    val infiniteTransition = rememberInfiniteTransition(label = "wiggle")
    val wiggleAngle by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(140), RepeatMode.Reverse),
        label = "wiggleAngle"
    )

    OBPage(
        footer = {
            PrimaryButton(
                text = if (remaining.isEmpty()) "Done" else "Practise on ${remaining.size} more",
                color = CalmTheme.colors.good,
                enabled = remaining.isEmpty(),
                onClick = onNext
            )
            if (remaining.isNotEmpty()) GhostButton(text = "I'll do it later", onClick = onNext)
        }
    ) {
        OBTitle(
            "Move the real apps out of sight.",
            "Out of sight is out of thumb. Keep them installed, just off your home screen. You'll use the clean versions in CalmFeed."
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TipRow(Icons.Rounded.TouchApp, "Press and hold an app icon")
            TipRow(Icons.Rounded.RemoveCircle, "Drag it to Remove from Home Screen")
            TipRow(Icons.Rounded.ViewAgenda, "It stays in your App Drawer, locked by CalmFeed")
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(CalmTheme.calmGradient)
                .background(CalmTheme.colors.background.copy(alpha = 0.72f))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            apps.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { p ->
                        val gone = p in removed
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (gone) 0.12f else 1f)
                                .scale(if (gone) 0.6f else 1f)
                                .clickable(enabled = !gone) { removed = removed + p },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier.rotate(if (gone) 0f else wiggleAngle),
                                contentAlignment = Alignment.TopStart
                            ) {
                                AppBadge(platform = p, size = 56.dp)
                                if (!gone) {
                                    Icon(
                                        imageVector = Icons.Rounded.RemoveCircle,
                                        contentDescription = "Remove",
                                        tint = Color.Gray,
                                        modifier = Modifier
                                            .offset(x = (-6).dp, y = (-6).dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                            Text(
                                text = p.displayName,
                                style = CalmTheme.body(11.sp),
                                color = CalmTheme.colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(4 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }

        Text(
            text = if (remaining.isEmpty()) "Home screen cleared."
            else "Tap each icon to practise removing it. (Simulated: your real home screen isn't changed.)",
            style = CalmTheme.body(13.sp),
            color = if (remaining.isEmpty()) CalmTheme.colors.good else CalmTheme.colors.muted
        )
    }
}

@Composable
private fun TipRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.accent, modifier = Modifier.size(22.dp))
        Text(text, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)
    }
}
