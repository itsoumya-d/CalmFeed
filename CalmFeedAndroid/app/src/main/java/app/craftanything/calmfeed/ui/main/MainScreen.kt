package app.craftanything.calmfeed.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.state.LaunchFlags
import app.craftanything.calmfeed.state.SleepPhase
import app.craftanything.calmfeed.ui.pages.CleanFeedScreen
import app.craftanything.calmfeed.ui.pages.FeedsPage
import app.craftanything.calmfeed.ui.pages.HomePage
import app.craftanything.calmfeed.ui.pages.LimitsPage
import app.craftanything.calmfeed.ui.pages.SleepPage
import app.craftanything.calmfeed.ui.pages.YouPage
import app.craftanything.calmfeed.ui.theme.AppBadge
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.formatShortTime
import app.craftanything.calmfeed.ui.theme.timeString
import kotlinx.coroutines.launch

enum class MainTab(
    val rawValue: String,
    val title: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Shield),
    FEEDS("feeds", "Feeds", Icons.Rounded.ViewAgenda),
    LIMITS("limits", "Limits", Icons.Rounded.HourglassTop),
    SLEEP("sleep", "Sleep", Icons.Rounded.DarkMode),
    YOU("you", "You", Icons.Rounded.AccountCircle);

    companion object {
        fun fromLaunchFlags(flags: LaunchFlags): MainTab {
            flags.tab?.lowercase()?.let { raw ->
                entries.firstOrNull { it.rawValue == raw }?.let { return it }
            }
            if (flags.openSheet != null) return YOU
            return HOME
        }
    }
}

@Composable
fun MainScreen(
    state: AppState,
    initialTab: MainTab = MainTab.HOME,
    initialOpenSheet: String? = null
) {
    val store by state.store.collectAsState()
    val activeFeed by state.activeFeed.collectAsState()
    val shieldedApp by state.shieldedApp.collectAsState()

    var currentTab by remember { mutableStateOf(initialTab) }
    val pagerState = rememberPagerState(
        initialPage = initialTab.ordinal,
        pageCount = { MainTab.entries.size }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage, store.swipeMode) {
        if (store.swipeMode) {
            currentTab = MainTab.entries[pagerState.currentPage]
        }
    }

    fun selectTab(tab: MainTab) {
        currentTab = tab
        if (store.swipeMode) {
            scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CalmTheme.colors.background)
    ) {
        if (store.swipeMode) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { index ->
                TabPageContent(
                    tab = MainTab.entries[index],
                    state = state,
                    initialOpenSheet = initialOpenSheet,
                    goTo = ::selectTab
                )
            }
        } else {
            TabPageContent(
                tab = currentTab,
                state = state,
                initialOpenSheet = initialOpenSheet,
                goTo = ::selectTab
            )
        }

        CalmTabBar(
            currentTab = currentTab,
            onSelect = ::selectTab,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        HomeTourOverlay(
            state = state,
            currentTab = currentTab,
            onSelectTab = ::selectTab
        )

        AnimatedVisibility(
            visible = shieldedApp != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            shieldedApp?.let { platform ->
                ShieldOverlay(state = state, platform = platform)
            }
        }

        activeFeed?.let { platform ->
            Dialog(
                onDismissRequest = { state.openFeed(null) },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                CleanFeedScreen(state = state, platform = platform)
            }
        }
    }
}

@Composable
private fun TabPageContent(
    tab: MainTab,
    state: AppState,
    initialOpenSheet: String?,
    goTo: (MainTab) -> Unit
) {
    when (tab) {
        MainTab.HOME -> HomePage(state = state, goTo = goTo)
        MainTab.FEEDS -> FeedsPage(state = state)
        MainTab.LIMITS -> LimitsPage(state = state)
        MainTab.SLEEP -> SleepPage(state = state)
        MainTab.YOU -> YouPage(state = state, initialOpenSheet = initialOpenSheet)
    }
}

@Composable
fun CalmTabBar(
    currentTab: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CalmTheme.colors.card.copy(alpha = 0.96f),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = CalmTheme.colors.cardAlt)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (tab in MainTab.entries) {
                    val selected = tab == currentTab
                    val tint = if (selected) CalmTheme.colors.accent else CalmTheme.colors.muted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Tab, onClick = { onSelect(tab) })
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tab.title,
                            style = CalmTheme.caps(10.sp),
                            color = tint
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared scrolling page container with a large rounded title and optional trailing action button.
 */
@Composable
fun PageScroll(
    title: String,
    subtitle: String? = null,
    trailingIcon: ImageVector? = null,
    trailingDescription: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalmTheme.colors.background)
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = CalmTheme.title(32.sp),
                    color = CalmTheme.colors.ink
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = CalmTheme.body(15.sp),
                        color = CalmTheme.colors.muted
                    )
                }
            }
            if (trailingIcon != null && onTrailingClick != null) {
                Spacer(modifier = Modifier.size(12.dp))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(CalmTheme.colors.card)
                        .clickable(role = Role.Button, onClick = onTrailingClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = trailingDescription,
                        tint = CalmTheme.colors.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        content()
    }
}

/**
 * Shown when a whole-phone lock (focus, downtime, or sleep) is running.
 */
@Composable
fun LockBanner(state: AppState, reason: String) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()

    val focusActive = CalmFeedEngine.focusActive(store, now)
    val downtimeActive = CalmFeedEngine.downtimeActive(store, now)
    val phase = CalmFeedEngine.sleepPhase(store, now)

    val icon = when {
        focusActive -> Icons.Rounded.GpsFixed
        downtimeActive -> Icons.Rounded.PauseCircle
        phase == SleepPhase.MORNING -> Icons.Rounded.WbTwilight
        else -> Icons.Rounded.NightsStay
    }

    val detail = when {
        focusActive && store.focusUntilMillis != null ->
            "Every app is locked until ${formatShortTime(store.focusUntilMillis!!)}."
        downtimeActive && store.downtimeUntilMillis != null ->
            "Apps are paused until ${formatShortTime(store.downtimeUntilMillis!!)}."
        phase == SleepPhase.WIND_DOWN ->
            "Bedtime is ${timeString(store.bedtime)}. Apps are locked."
        phase == SleepPhase.ASLEEP ->
            "Apps unlock when you start your day."
        phase == SleepPhase.MORNING ->
            "A calm start. Apps open after your morning lock."
        else -> ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CalmTheme.storyGradient)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = reason,
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = reason, style = CalmTheme.head(17.sp), color = Color.White)
            if (detail.isNotEmpty()) {
                Text(
                    text = detail,
                    style = CalmTheme.body(13.sp),
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}

/**
 * Calm shield overlay displayed when opening a guarded app.
 */
@Composable
fun ShieldOverlay(state: AppState, platform: Platform) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()

    val blockReason = CalmFeedEngine.feedBlockReason(store, platform, now)
    val globalReason = CalmFeedEngine.globalLockReason(store, now)
    val postActive = CalmFeedEngine.postModeActive(store, now)
    val canPost = platform !in store.jailed && globalReason == null && !postActive
    val postModesLeft = CalmFeedEngine.postModesLeft(store)

    val reasonText = if (blockReason != null) {
        "$blockReason."
    } else {
        "Your shield keeps the real app closed. The clean feed has your people without the endless parts."
    }

    val postLabel = if (store.hardMode) {
        "Post Mode · ${CalmFeedEngine.HARD_MODE_BREAK_MINUTES} min ($postModesLeft left today)"
    } else {
        "Post Mode · 10 minutes to post"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CalmTheme.storyGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                }
                AppBadge(
                    platform = platform,
                    size = 46.dp,
                    modifier = Modifier.offset(x = 6.dp, y = 6.dp)
                )
            }
            Text(
                text = "${platform.displayName} is locked",
                style = CalmTheme.title(30.sp),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = reasonText,
                style = CalmTheme.body(16.sp),
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.weight(1f))
            if (blockReason == null) {
                PrimaryButton(
                    text = "Open the clean feed",
                    onClick = {
                        state.showShield(null)
                        state.openFeed(platform)
                    }
                )
            }
            if (canPost) {
                PrimaryButton(
                    text = postLabel,
                    color = Color.White.copy(alpha = 0.18f),
                    onClick = {
                        state.startPostMode(platform, minutes = 10)
                        val updated = state.store.value
                        val currentNow = state.now.value
                        if (CalmFeedEngine.postModeActive(updated, currentNow)) {
                            val mins = CalmFeedEngine.postModeLeftSeconds(updated, currentNow) / 60
                            state.showShield(null)
                            state.openFeed(platform)
                            state.showAlert(
                                "Post Mode active",
                                "You have $mins minutes for ${platform.displayName}. Your shield returns automatically when the timer ends."
                            )
                        }
                    }
                )
            }
            GhostButton(
                text = "Close",
                color = Color.White.copy(alpha = 0.75f),
                onClick = { state.showShield(null) }
            )
            Text(
                text = "Open the distraction-free feed above, or start a timed Post Mode window.",
                style = CalmTheme.body(12.sp),
                color = Color.White.copy(alpha = 0.55f),
                textAlign = TextAlign.Center
            )
        }
    }
}
