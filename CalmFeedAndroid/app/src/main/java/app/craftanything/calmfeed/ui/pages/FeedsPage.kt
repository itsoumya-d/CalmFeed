package app.craftanything.calmfeed.ui.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.FeedToggle
import app.craftanything.calmfeed.model.Platform
import app.craftanything.calmfeed.model.Store
import app.craftanything.calmfeed.services.CleanWebView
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
import app.craftanything.calmfeed.ui.theme.SettingToggle
import app.craftanything.calmfeed.ui.theme.StateAlertDialog
import app.craftanything.calmfeed.ui.theme.mmss
import kotlin.math.max

@Composable
fun FeedsPage(state: AppState) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()
    var expandedPlatform by remember { mutableStateOf<Platform?>(null) }
    val globalReason = CalmFeedEngine.globalLockReason(store, now)

    PageScroll(
        title = "Feeds",
        subtitle = "Your apps, without the endless parts. Pick what to hide."
    ) {
        if (globalReason != null) LockBanner(state = state, reason = globalReason)
        CalmCard {
            SettingToggle(
                title = "Show a timer while I scroll",
                subtitle = "A small clock in the corner of every clean feed.",
                checked = store.timerOverlay,
                onCheckedChange = { on -> state.updateStore { it.copy(timerOverlay = on) } }
            )
            SettingToggle(
                title = "Timer counts the whole day",
                subtitle = "Off: the timer starts at zero each time you open a feed.",
                checked = store.timerPerDay,
                onCheckedChange = { on -> state.updateStore { it.copy(timerPerDay = on) } }
            )
        }

        Platform.entries.forEach { platform ->
            val expanded = expandedPlatform == platform
            val reason = CalmFeedEngine.feedBlockReason(store, platform, now)
            val isFavorite = platform.rawValue in store.favorites
            val activeCount = platform.toggles.count { CalmFeedEngine.isToggleOn(store, platform, it) } + 1
            val arrowAngle by animateFloatAsState(if (expanded) 180f else 0f, label = "filterArrow")

            CalmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppBadge(platform = platform, size = 44.dp, dimmed = reason != null)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(platform.displayName, style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                            if (isFavorite) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Favourite",
                                    tint = CalmTheme.colors.warn,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = reason ?: "$activeCount filters on · ${platform.shortForm} removed",
                            style = CalmTheme.body(13.sp),
                            color = if (reason == null) CalmTheme.colors.muted else CalmTheme.colors.bad
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (reason == null) CalmTheme.colors.accent else CalmTheme.colors.cardAlt)
                            .clickable(enabled = reason == null) { state.openFeed(platform) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Open",
                            style = CalmTheme.head(14.sp),
                            color = if (reason == null) Color.White else CalmTheme.colors.muted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { expandedPlatform = if (expanded) null else platform }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (expanded) "Hide filters" else "Filters",
                            style = CalmTheme.head(14.sp),
                            color = CalmTheme.colors.accent
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = CalmTheme.colors.accent,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(arrowAngle)
                        )
                    }
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) "Remove favourite" else "Add favourite",
                        tint = CalmTheme.colors.accent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { state.toggleFavorite(platform) }
                            .padding(6.dp)
                            .size(20.dp)
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = CalmTheme.colors.muted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hide ${platform.shortForm}",
                                    style = CalmTheme.body(15.sp),
                                    color = CalmTheme.colors.ink
                                )
                                Text(
                                    text = "Always removed. This one can't be turned back on.",
                                    style = CalmTheme.body(12.sp),
                                    color = CalmTheme.colors.muted
                                )
                            }
                            Pill(text = "ALWAYS", color = CalmTheme.colors.muted)
                        }
                        platform.toggles.forEach { toggle ->
                            SettingToggle(
                                title = toggle.title,
                                subtitle = toggle.detail,
                                checked = CalmFeedEngine.isToggleOn(store, platform, toggle),
                                onCheckedChange = { on -> state.setToggle(platform, toggle, on) }
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Clean feeds load directly over HTTPS inside CalmFeed with your chosen filters applied. Switch between Live Web and Calm Reader anytime.",
            style = CalmTheme.body(12.sp),
            color = CalmTheme.colors.muted
        )
    }
}

// MARK: - Clean feed screen

@Composable
fun CleanFeedScreen(state: AppState, platform: Platform) {
    val store by state.store.collectAsState()
    val now by state.now.collectAsState()

    var startUsed by remember(platform) { mutableIntStateOf(CalmFeedEngine.usedSeconds(store, platform)) }
    var tab by remember(platform) { mutableIntStateOf(0) }
    var useLiveWeb by remember(platform) { mutableStateOf(true) }
    var reloadToken by remember(platform) { mutableIntStateOf(0) }
    var webLoading by remember(platform) { mutableStateOf(false) }
    var webError by remember(platform) { mutableStateOf<String?>(null) }

    LaunchedEffect(platform) {
        startUsed = CalmFeedEngine.usedSeconds(state.store.value, platform)
    }

    val grey = CalmFeedEngine.isToggleOn(store, platform, FeedToggle.GREYSCALE)
    val messagesOnly = CalmFeedEngine.isToggleOn(store, platform, FeedToggle.MESSAGES_ONLY)
    val searchOnly = CalmFeedEngine.isToggleOn(store, platform, FeedToggle.SEARCH_ONLY)
    val hideStories = CalmFeedEngine.isToggleOn(store, platform, FeedToggle.STORIES)
    val hideComments = CalmFeedEngine.isToggleOn(store, platform, FeedToggle.COMMENTS)
    val hideExplore = CalmFeedEngine.isToggleOn(store, platform, FeedToggle.EXPLORE)
    val blockReason = CalmFeedEngine.feedBlockReason(store, platform, now)

    val effectiveTab = when {
        messagesOnly -> 2
        searchOnly -> 1
        else -> tab
    }
    val targetUrl = remember(platform, effectiveTab) { platform.webUrl(effectiveTab) }
    val cssRules = remember(platform, store.feedOn) { buildFilterCss(store, platform) }

    val posts = remember(platform, store.feedOn) {
        SampleFeed.posts(platform).filter { post ->
            if (post.isAd && CalmFeedEngine.isToggleOn(store, platform, FeedToggle.ADS)) return@filter false
            if (post.isSuggested && CalmFeedEngine.isToggleOn(store, platform, FeedToggle.SUGGESTED)) return@filter false
            if (post.isAI && CalmFeedEngine.isToggleOn(store, platform, FeedToggle.AI_POSTS)) return@filter false
            true
        }
    }

    val greyModifier = if (grey) {
        val paint = remember {
            Paint().apply {
                colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            }
        }
        Modifier.drawWithContent {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), paint)
                drawContent()
                canvas.restore()
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CalmTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize().then(greyModifier)) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CalmTheme.colors.background)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CalmTheme.colors.card)
                        .clickable { state.openFeed(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Close ${platform.displayName}",
                        tint = CalmTheme.colors.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
                AppBadge(platform = platform, size = 30.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(platform.displayName, style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                    Text(
                        text = if (useLiveWeb) "Live clean web · ${platform.shortForm} filtered" else "Calm Reader · ${platform.shortForm} removed",
                        style = CalmTheme.body(11.sp),
                        color = CalmTheme.colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CalmTheme.colors.card)
                        .clickable {
                            useLiveWeb = !useLiveWeb
                            webError = null
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (useLiveWeb) "Reader" else "Live Web",
                        style = CalmTheme.caps(11.sp),
                        color = CalmTheme.colors.accent
                    )
                }
                if (useLiveWeb) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CalmTheme.colors.card)
                            .clickable {
                                webError = null
                                reloadToken += 1
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload feed",
                            tint = CalmTheme.colors.ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (useLiveWeb && webLoading && blockReason == null) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = CalmTheme.colors.accent,
                    trackColor = CalmTheme.colors.cardAlt
                )
            }

            // Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    blockReason != null -> BlockedFeedBody(platform, blockReason) { state.openFeed(null) }
                    useLiveWeb && webError != null -> WebErrorBody(
                        message = webError!!,
                        onRetry = {
                            webError = null
                            reloadToken += 1
                        },
                        onSwitchReader = {
                            webError = null
                            useLiveWeb = false
                        }
                    )
                    useLiveWeb -> CleanWebView(
                        url = targetUrl,
                        allowedHosts = platform.allowedHosts,
                        cssRules = cssRules,
                        reloadToken = reloadToken,
                        onLoadingChange = { webLoading = it },
                        onErrorChange = { webError = it },
                        modifier = Modifier.fillMaxSize()
                    )
                    messagesOnly || tab == 2 -> MessagesFeedBody(messagesOnly)
                    searchOnly || tab == 1 -> SearchFeedBody(platform, hideExplore || searchOnly)
                    else -> FollowingFeedBody(
                        platform = platform,
                        posts = posts,
                        showStories = !hideStories && platform in listOf(Platform.INSTAGRAM, Platform.FACEBOOK, Platform.SNAPCHAT),
                        hideComments = hideComments,
                        onClose = { state.openFeed(null) }
                    )
                }
            }

            if (!messagesOnly && !searchOnly) {
                Surface(color = CalmTheme.colors.card, shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    ) {
                        FeedTabButton(0, tab, Icons.Rounded.Home, "Following", Modifier.weight(1f)) { tab = 0 }
                        FeedTabButton(1, tab, Icons.Rounded.Search, "Search", Modifier.weight(1f)) { tab = 1 }
                        FeedTabButton(2, tab, Icons.Rounded.Send, "Messages", Modifier.weight(1f)) { tab = 2 }
                    }
                }
            }
        }

        // Corner timer chip (positioned below header bar to avoid overlapping Reader/Reload actions)
        if (store.timerOverlay && blockReason == null) {
            val usedSec = CalmFeedEngine.usedSeconds(store, platform)
            val shown = if (store.timerPerDay) usedSec else max(0, usedSec - startUsed)
            val leftSec = CalmFeedEngine.leftSeconds(store, platform)

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 64.dp, end = 14.dp)
                    .clip(CircleShape)
                    .background(CalmTheme.colors.card.copy(alpha = 0.92f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = CalmTheme.colors.ink,
                    modifier = Modifier.size(14.dp)
                )
                Text(shown.mmss(), style = CalmTheme.head(13.sp), color = CalmTheme.colors.ink)
                if (leftSec != null) {
                    Text("· ${leftSec / 60}m left", style = CalmTheme.head(13.sp), color = CalmTheme.colors.ink)
                }
            }
        }
        StateAlertDialog(state = state, hostId = "cleanFeed")
    }
}

@Composable
private fun WebErrorBody(
    message: String,
    onRetry: () -> Unit,
    onSwitchReader: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = CalmTheme.colors.muted,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text("Connection unavailable", style = CalmTheme.head(20.sp), color = CalmTheme.colors.ink)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = CalmTheme.body(14.sp),
            color = CalmTheme.colors.muted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        PrimaryButton(text = "Retry", onClick = onRetry)
        Spacer(modifier = Modifier.height(8.dp))
        GhostButton(text = "Switch to Calm Reader", onClick = onSwitchReader)
    }
}

private fun buildFilterCss(store: Store, platform: Platform): String {
    val rules = mutableListOf(
        "a[href*='/reels'], a[href*='/shorts'], ytm-reel-shelf-renderer, ytd-reel-shelf-renderer { display: none !important; }"
    )
    if (CalmFeedEngine.isToggleOn(store, platform, FeedToggle.ADS)) {
        rules += "[data-testid='placementTracking'], ytm-promoted-sparkles-web-renderer, shreddit-ad-post { display: none !important; }"
    }
    if (CalmFeedEngine.isToggleOn(store, platform, FeedToggle.STORIES)) {
        rules += "[aria-label*='Stories'], [data-testid='stories_tray'] { display: none !important; }"
    }
    if (CalmFeedEngine.isToggleOn(store, platform, FeedToggle.EXPLORE) ||
        CalmFeedEngine.isToggleOn(store, platform, FeedToggle.POPULAR)
    ) {
        rules += "a[href*='/explore'], a[href*='/r/popular'] { display: none !important; }"
    }
    if (CalmFeedEngine.isToggleOn(store, platform, FeedToggle.COMMENTS)) {
        rules += "ytm-comment-section-renderer, [data-testid='comments-section'] { display: none !important; }"
    }
    return rules.joinToString("\n")
}

@Composable
private fun FeedTabButton(
    index: Int,
    selected: Int,
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val tint = if (index == selected) CalmTheme.colors.accent else CalmTheme.colors.muted
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = CalmTheme.body(11.sp), color = tint)
    }
}

@Composable
private fun FollowingFeedBody(
    platform: Platform,
    posts: List<SamplePost>,
    showStories: Boolean,
    hideComments: Boolean,
    onClose: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showStories) {
            item(key = "stories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SampleFeed.people.take(7).forEach { name ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(CalmTheme.colors.cardAlt)
                                    .border(2.5.dp, platform.tint, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name.take(1),
                                    style = CalmTheme.head(18.sp),
                                    color = CalmTheme.colors.ink
                                )
                            }
                            Text(name, style = CalmTheme.body(11.sp), color = CalmTheme.colors.muted)
                        }
                    }
                }
            }
        }

        items(posts, key = { it.id }) { post ->
            PostCard(post = post, platform = platform, hideComments = hideComments)
        }

        item(key = "end") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = CalmTheme.colors.good,
                    modifier = Modifier.size(40.dp)
                )
                Text("You're all caught up", style = CalmTheme.head(19.sp), color = CalmTheme.colors.ink)
                Text(
                    text = "That's everything new from people you follow. No suggested posts, no ${platform.shortForm}.",
                    style = CalmTheme.body(14.sp),
                    color = CalmTheme.colors.muted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrimaryButton(
                    text = "Close ${platform.displayName}",
                    color = CalmTheme.colors.good,
                    onClick = onClose
                )
            }
        }
    }
}

@Composable
private fun SearchFeedBody(platform: Platform, exploreHidden: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CalmTheme.colors.card)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = CalmTheme.colors.muted)
            Text("Search ${platform.displayName}", style = CalmTheme.body(16.sp), color = CalmTheme.colors.muted)
        }
        Text(
            text = if (exploreHidden) "Explore is hidden. Search for what you came for."
            else "Search results only. Trending picks are hidden.",
            style = CalmTheme.body(14.sp),
            color = CalmTheme.colors.muted
        )
    }
}

@Composable
private fun MessagesFeedBody(messagesOnly: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SampleFeed.people.take(6).forEachIndexed { i, name ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(CalmTheme.colors.cardAlt),
                    contentAlignment = Alignment.Center
                ) {
                    Text(name.take(1), style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
                    Text(
                        text = SampleFeed.messages[i % SampleFeed.messages.size],
                        style = CalmTheme.body(13.sp),
                        color = CalmTheme.colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("${i + 1}h", style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
            }
            HorizontalDivider(color = CalmTheme.colors.cardAlt)
        }
        Text(
            text = if (messagesOnly) "Messages only is on, so the feed is hidden." else "Your messages.",
            style = CalmTheme.body(12.sp),
            color = CalmTheme.colors.muted,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Composable
private fun BlockedFeedBody(platform: Platform, reason: String, onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = CalmTheme.colors.bad,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(reason, style = CalmTheme.head(22.sp), color = CalmTheme.colors.ink)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${platform.displayName} can't be opened right now.",
            style = CalmTheme.body(15.sp),
            color = CalmTheme.colors.muted
        )
        Spacer(modifier = Modifier.height(14.dp))
        GhostButton(text = "Close", onClick = onClose)
    }
}

// MARK: - Calm Reader offline sample entries

data class SamplePost(
    val id: Int,
    val author: String,
    val text: String,
    val hours: Int,
    val isAd: Boolean = false,
    val isSuggested: Boolean = false,
    val isAI: Boolean = false,
    val hasImage: Boolean = true
)

object SampleFeed {
    val people = listOf("Maya", "Sam", "Priya", "Leo", "Aisha", "Tom", "Noor", "Ravi", "Elena")
    val messages = listOf(
        "See you Saturday?",
        "Haha that's great",
        "Sent you the notes",
        "Call me when you're free",
        "Thanks again!",
        "On my way"
    )
    private val lines = listOf(
        "Morning walk before work. The light was lovely today.",
        "Finally finished the bookshelf. Two weekends, zero leftover screws.",
        "Trying a new recipe tonight. Wish me luck.",
        "Big news soon. Thanks everyone for the support this year.",
        "Back from the hills. No signal for three days and I didn't miss it.",
        "First 10k done. Slow, but done."
    )

    fun posts(platform: Platform): List<SamplePost> {
        val out = ArrayList<SamplePost>(9)
        for (i in 0 until 6) {
            out.add(
                SamplePost(
                    id = i * 4,
                    author = people[i],
                    text = lines[i],
                    hours = i * 2 + 1,
                    hasImage = (platform != Platform.X && platform != Platform.REDDIT) || i % 2 == 0
                )
            )
            if (i == 1) out.add(SamplePost(i * 4 + 1, "Sponsored", "A product you might like.", 0, isAd = true))
            if (i == 2) out.add(SamplePost(i * 4 + 2, "Suggested for you", "A popular account you don't follow.", 0, isSuggested = true))
            if (i == 3) out.add(SamplePost(i * 4 + 3, "Generated post", "An AI-made image post.", 0, isAI = true))
        }
        return out
    }
}

@Composable
private fun PostCard(post: SamplePost, platform: Platform, hideComments: Boolean) {
    var liked by remember(post.id) { mutableStateOf(false) }
    val tag = when {
        post.isAd -> "Ad"
        post.isSuggested -> "Suggested"
        post.isAI -> "AI-made"
        else -> "${post.hours}h ago"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CalmTheme.colors.card)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(CalmTheme.colors.cardAlt),
                contentAlignment = Alignment.Center
            ) {
                Text(post.author.take(1), style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(post.author, style = CalmTheme.head(15.sp), color = CalmTheme.colors.ink)
                Text(tag, style = CalmTheme.body(11.sp), color = CalmTheme.colors.muted)
            }
            Icon(Icons.Rounded.MoreHoriz, contentDescription = null, tint = CalmTheme.colors.muted)
        }

        Text(post.text, style = CalmTheme.body(15.sp), color = CalmTheme.colors.ink)

        if (post.hasImage) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(platform.tint.copy(alpha = 0.35f), platform.tint.copy(alpha = 0.12f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Photo,
                    contentDescription = null,
                    tint = platform.tint.copy(alpha = 0.6f),
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Icon(
                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (liked) "Unlike" else "Like",
                tint = if (liked) CalmTheme.colors.bad else CalmTheme.colors.ink,
                modifier = Modifier
                    .size(22.dp)
                    .clickable { liked = !liked }
            )
            if (!hideComments) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = "Comments",
                    tint = CalmTheme.colors.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.Send,
                contentDescription = "Share",
                tint = CalmTheme.colors.ink,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.Rounded.BookmarkBorder,
                contentDescription = "Bookmark",
                tint = CalmTheme.colors.ink,
                modifier = Modifier.size(22.dp)
            )
        }

        if (hideComments) {
            Text("Comments hidden", style = CalmTheme.body(12.sp), color = CalmTheme.colors.muted)
        }
    }
}
