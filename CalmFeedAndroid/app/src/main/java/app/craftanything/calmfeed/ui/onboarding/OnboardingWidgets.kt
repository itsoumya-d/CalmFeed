package app.craftanything.calmfeed.ui.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.state.WidgetFacts
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.SectionLabel
import app.craftanything.calmfeed.widget.CalmFeedWidgetProvider

enum class WidgetKind(val title: String, val blurb: String, val isWide: Boolean) {
    RING(
        title = "Locked-in ring",
        blurb = "Today's locked-in score, right where you'd normally tap an app.",
        isWide = false
    ),
    FILTERS(
        title = "Ad blocker",
        blurb = "How many filters are cleaning your feeds. Ads and short videos stay gone.",
        isWide = false
    ),
    DOWNTIME(
        title = "Downtime",
        blurb = "Your next bedtime, or how long every app stays locked.",
        isWide = true
    )
}

private val WidgetSmall = 136.dp
private val WidgetGap = 14.dp

@Composable
fun MockWidget(kind: WidgetKind, facts: WidgetFacts, modifier: Modifier = Modifier) {
    val width = if (kind.isWide) WidgetSmall * 2 + WidgetGap else WidgetSmall
    Surface(
        modifier = modifier
            .size(width = width, height = WidgetSmall)
            .shadow(8.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = CalmTheme.colors.card
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(13.dp)) {
            when (kind) {
                WidgetKind.RING -> RingWidgetBody(facts)
                WidgetKind.FILTERS -> FiltersWidgetBody(facts)
                WidgetKind.DOWNTIME -> DowntimeWidgetBody(facts)
            }
        }
    }
}

@Composable
private fun RingWidgetBody(facts: WidgetFacts) {
    val cardAlt = CalmTheme.colors.cardAlt
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = CalmTheme.colors.accent, modifier = Modifier.size(16.dp))
            Text("TODAY", style = CalmTheme.caps(10.sp), color = CalmTheme.colors.muted)
        }
        Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 8.dp.toPx()
                drawCircle(color = cardAlt, style = Stroke(width = stroke))
                drawArc(
                    brush = CalmTheme.calmGradient,
                    startAngle = -90f,
                    sweepAngle = 360f * (facts.percent / 100f),
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text("${facts.percent}%", style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
        }
        Text("locked in", style = CalmTheme.body(11.sp), color = CalmTheme.colors.muted)
    }
}

@Composable
private fun FiltersWidgetBody(facts: WidgetFacts) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = CalmTheme.colors.good, modifier = Modifier.size(18.dp))
            Text("FEEDS", style = CalmTheme.caps(10.sp), color = CalmTheme.colors.muted)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${facts.filters}", style = CalmTheme.title(32.sp), color = CalmTheme.colors.ink)
            Text(
                text = "filters on in ${facts.apps} ${if (facts.apps == 1) "app" else "apps"}",
                style = CalmTheme.body(11.sp),
                color = CalmTheme.colors.muted,
                maxLines = 2
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CalmTheme.colors.good))
                Text("ADS OFF", style = CalmTheme.caps(9.sp), color = CalmTheme.colors.good)
            }
        }
    }
}

@Composable
private fun DowntimeWidgetBody(facts: WidgetFacts) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(72.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(CalmTheme.colors.night),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (facts.downtimeOn) Icons.Rounded.Lock else Icons.Rounded.NightsStay,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("DOWNTIME", style = CalmTheme.caps(10.sp), color = CalmTheme.colors.muted)
                Text(
                    text = facts.downtimeLine,
                    style = CalmTheme.head(16.sp),
                    color = CalmTheme.colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = facts.downtimeSub,
                    style = CalmTheme.body(11.sp),
                    color = CalmTheme.colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CalmTheme.colors.accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (facts.downtimeOn) "EVERY APP LOCKED" else "TAP TO START",
                    style = CalmTheme.caps(9.sp),
                    color = CalmTheme.colors.accent
                )
            }
        }
    }
}

@Composable
fun MockHomeScreen(
    facts: WidgetFacts,
    pick: WidgetKind,
    onPick: (WidgetKind) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(34.dp))
            .background(CalmTheme.storyGradient)
            .padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(WidgetGap)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(WidgetGap)) {
            SelectableWidgetTile(WidgetKind.RING, facts, pick == WidgetKind.RING) { onPick(WidgetKind.RING) }
            SelectableWidgetTile(WidgetKind.FILTERS, facts, pick == WidgetKind.FILTERS) { onPick(WidgetKind.FILTERS) }
        }
        SelectableWidgetTile(WidgetKind.DOWNTIME, facts, pick == WidgetKind.DOWNTIME) { onPick(WidgetKind.DOWNTIME) }
        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                )
            }
        }
    }
}

@Composable
private fun SelectableWidgetTile(
    kind: WidgetKind,
    facts: WidgetFacts,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(if (selected) 1.03f else 1f, spring(), label = "widgetScale")
    MockWidget(
        kind = kind,
        facts = facts,
        modifier = Modifier
            .scale(scale)
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = if (selected) CalmTheme.colors.accent else Color.Transparent,
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
    )
}

@Composable
fun WidgetShowcasePage(
    state: AppState,
    onNext: () -> Unit,
    finishLabel: String = "Done"
) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val context = LocalContext.current
    val facts = remember(store, now) { CalmFeedEngine.widgetFacts(store, now) }
    val widgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    val canPinWidget = remember(widgetManager) {
        runCatching { widgetManager.isRequestPinAppWidgetSupported }.getOrDefault(false)
    }

    var pick by remember { mutableStateOf(WidgetKind.FILTERS) }
    var step by remember { mutableIntStateOf(-1) }

    val steps = listOf(
        Icons.Rounded.TouchApp to "Touch and hold an empty spot on your Home Screen.",
        Icons.Rounded.AddCircle to "Tap Widgets at the bottom of the screen.",
        Icons.Rounded.Search to "Search for CalmFeed.",
        Icons.Rounded.Apps to "Drag the CalmFeed widget onto your Home Screen."
    )

    OBPage(
        footer = {
            if (step < 0) {
                if (canPinWidget) {
                    PrimaryButton("Add widget to Home Screen", onClick = {
                        val provider = ComponentName(context, CalmFeedWidgetProvider::class.java)
                        val requested = runCatching {
                            widgetManager.requestPinAppWidget(provider, null, null)
                        }.getOrDefault(false)
                        if (!requested) {
                            step = 0
                        }
                    })
                    GhostButton("Show manual steps", onClick = { step = 0 })
                    GhostButton("Continue", onClick = onNext)
                } else {
                    PrimaryButton("Show me how", onClick = { step = 0 })
                    GhostButton("Maybe later", onClick = onNext)
                }
            } else {
                PrimaryButton(
                    text = if (step < steps.lastIndex) "Next step" else finishLabel,
                    onClick = {
                        if (step < steps.lastIndex) step += 1 else onNext()
                    }
                )
                GhostButton("Back to widgets", onClick = { step = -1 })
            }
        }
    ) {
        if (step < 0) {
            OBTitle("Keep it on your Home Screen.", "A live CalmFeed widget updates with your score, active filters, and bedtime.")
            MockHomeScreen(facts = facts, pick = pick, onPick = { pick = it })
            CalmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pick.title, style = CalmTheme.head(18.sp), color = CalmTheme.colors.ink)
                    Text(if (pick.isWide) "MEDIUM" else "SMALL", style = CalmTheme.caps(10.sp), color = CalmTheme.colors.muted)
                }
                Text(pick.blurb, style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
            }
        } else {
            OBTitle("Add the ${pick.title} widget.", "Four quick steps on your Home Screen.")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(steps.size) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (i <= step) CalmTheme.colors.accent else CalmTheme.colors.cardAlt)
                    )
                }
            }
            Text("STEP ${step + 1} OF ${steps.size}", style = CalmTheme.caps(13.sp), color = CalmTheme.colors.accent)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                if (step == steps.lastIndex) {
                    MockWidget(kind = pick, facts = facts)
                } else {
                    Icon(
                        imageVector = steps[step].first,
                        contentDescription = null,
                        tint = CalmTheme.colors.accent,
                        modifier = Modifier.size(76.dp)
                    )
                }
            }
            Text(
                text = steps[step].second,
                style = CalmTheme.head(20.sp),
                color = CalmTheme.colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun WidgetsSettingsCard(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    val facts = remember(store, now) { CalmFeedEngine.widgetFacts(store, now) }
    var showHow by remember { mutableStateOf(false) }

    CalmCard {
        SectionLabel("HOME SCREEN WIDGETS")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(WidgetGap)
        ) {
            WidgetKind.entries.forEach { kind ->
                MockWidget(kind = kind, facts = facts)
            }
        }
        GhostButton("How to add a widget", onClick = { showHow = true })
    }

    if (showHow) {
        Dialog(
            onDismissRequest = { showHow = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CalmTheme.colors.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                WidgetShowcasePage(
                    state = state,
                    onNext = { showHow = false },
                    finishLabel = "Close"
                )
            }
        }
    }
}
