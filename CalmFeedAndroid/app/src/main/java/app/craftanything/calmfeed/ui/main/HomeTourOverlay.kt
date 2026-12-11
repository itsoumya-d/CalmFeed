package app.craftanything.calmfeed.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Store
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton

object HomeTour {
    const val TRY_STEP = 9

    data class Stop(
        val tab: MainTab,
        val icon: ImageVector,
        val title: String,
        val text: String
    )

    fun stops(store: Store): List<Stop> = listOf(
        Stop(
            tab = MainTab.HOME,
            icon = MainTab.HOME.icon,
            title = "Your shield",
            text = "The ring fills as you stay locked in today. The apps you picked stay blocked unless you open them through CalmFeed."
        ),
        Stop(
            tab = MainTab.FEEDS,
            icon = MainTab.FEEDS.icon,
            title = "Calm feeds",
            text = "Open an app here to see just the people you follow. Short videos are always gone, and you choose what else to hide."
        ),
        Stop(
            tab = MainTab.LIMITS,
            icon = MainTab.LIMITS.icon,
            title = "Limits and breaks",
            text = "Give each app a daily allowance. Post Mode opens a short window to share something. Raising a limit means typing a sentence and waiting ${CalmFeedEngine.RAISE_WAIT_SECONDS} seconds."
        ),
        Stop(
            tab = MainTab.SLEEP,
            icon = MainTab.SLEEP.icon,
            title = "Sleep",
            text = "Apps lock ${store.windDown} minutes before bed and stay locked for ${store.morningLock} minutes after you wake."
        ),
        Stop(
            tab = MainTab.YOU,
            icon = MainTab.YOU.icon,
            title = "You",
            text = "Badges, your weekly recap, family and the inbox live here. Hard Mode and setting up again are in Settings."
        )
    )
}

@Composable
fun HomeTourOverlay(
    state: AppState,
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val store by state.store.collectAsState()
    val stops = remember(store.windDown, store.morningLock) { HomeTour.stops(store) }
    val index = store.tutorialStep - 1
    val visible = index in stops.indices

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(300)),
        exit = fadeOut(tween(300))
    ) {
        if (!visible) return@AnimatedVisibility
        val stop = stops[index]
        val cardColor = CalmTheme.colors.card

        LaunchedEffect(stop.tab) {
            if (currentTab != stop.tab) onSelectTab(stop.tab)
        }

        fun finish() {
            state.updateStore { it.copy(tutorialStep = HomeTour.TRY_STEP) }
            onSelectTab(MainTab.HOME)
        }

        fun advance() {
            val nextStep = store.tutorialStep + 1
            if (nextStep > stops.size) {
                finish()
                return
            }
            val target = stops[nextStep - 1].tab
            state.updateStore { it.copy(tutorialStep = nextStep) }
            onSelectTab(target)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val sidePadPx = with(density) { 8.dp.toPx() }
            val tabs = MainTab.entries
            val tabIdx = tabs.indexOf(stop.tab).coerceAtLeast(0)
            val colWidth = (widthPx - sidePadPx * 2) / tabs.size
            val targetCenterX = sidePadPx + colWidth * (tabIdx + 0.5f)
            val centerX by animateFloatAsState(
                targetValue = targetCenterX,
                animationSpec = tween(300),
                label = "spotlightX"
            )
            val centerY = heightPx - with(density) { 30.dp.toPx() }
            val radiusPx = with(density) { 34.dp.toPx() }
            val pointerBaseY = heightPx - with(density) { 84.dp.toPx() }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = ::advance
                    )
            ) {
                drawRect(Color.Black.copy(alpha = 0.62f))
                drawCircle(
                    color = Color.Transparent,
                    radius = radiusPx,
                    center = Offset(centerX, centerY),
                    blendMode = BlendMode.Clear
                )
                drawCircle(
                    color = Color.White,
                    radius = radiusPx,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                val triWidth = 24.dp.toPx()
                val triHeight = 12.dp.toPx()
                val pointer = Path().apply {
                    moveTo(centerX - triWidth / 2f, pointerBaseY)
                    lineTo(centerX + triWidth / 2f, pointerBaseY)
                    lineTo(centerX, pointerBaseY + triHeight)
                    close()
                }
                drawPath(pointer, color = cardColor)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 84.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CalmTheme.colors.card,
                    shadowElevation = 14.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(CalmTheme.colors.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = stop.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = stop.title,
                                style = CalmTheme.head(19.sp),
                                color = CalmTheme.colors.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${index + 1} of ${stops.size}",
                                style = CalmTheme.caps(12.sp),
                                color = CalmTheme.colors.muted
                            )
                        }
                        Text(
                            text = stop.text,
                            style = CalmTheme.body(15.sp),
                            color = CalmTheme.colors.ink.copy(alpha = 0.84f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(stops.size) { d ->
                                Box(
                                    modifier = Modifier
                                        .size(width = if (d == index) 18.dp else 7.dp, height = 7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (d == index) CalmTheme.colors.accent
                                            else CalmTheme.colors.muted.copy(alpha = 0.3f)
                                        )
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            GhostButton(text = "Skip tour", onClick = ::finish)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CalmTheme.colors.accent)
                                    .clickable(onClick = ::advance)
                                    .padding(horizontal = 22.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    text = if (index == stops.size - 1) "Got it" else "Next",
                                    style = CalmTheme.head(16.sp),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
