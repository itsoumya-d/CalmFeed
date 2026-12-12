package app.craftanything.calmfeed.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.craftanything.calmfeed.model.Audience
import app.craftanything.calmfeed.services.LegalDoc
import app.craftanything.calmfeed.services.LegalDocumentDialog
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.PrimaryButton

enum class OBStep(val dark: Boolean = false, val bare: Boolean = false) {
    SPLASH(dark = true, bare = true),
    STORY_1(dark = true),
    STORY_2(dark = true),
    STORY_3(dark = true),
    STORY_4(dark = true),
    STORY_5(dark = true),
    EVIDENCE_1(dark = true),
    EVIDENCE_2(dark = true),
    EVIDENCE_3(dark = true),
    QUOTES(dark = true),
    SOLUTION,
    WHO,
    FAMILY_SETUP,
    GOALS,
    HOURS,
    RESULT_HOURS,
    LIFE_WEEKS,
    GET_BACK,
    YEAR_BACK,
    COULD_HAVE_DONE,
    APPS,
    COMPARISON,
    SLEEP,
    SCREEN_TIME,
    PICKER_GUIDE,
    REMOVE_APPS,
    HARD_MODE,
    CONTRACT,
    REVIEWS,
    PAYWALL,
    WIDGET,
    BUILDING(dark = true, bare = true),
    TRY_IT(bare = true);

    companion object {
        fun fromIndex(index: Int): OBStep = entries.getOrElse(index) { SPLASH }
    }
}

@Composable
fun OnboardingFlow(state: AppState) {
    val store by state.store.collectAsState()
    val step = OBStep.fromIndex(store.onboardingStep)

    fun go(target: OBStep) {
        state.updateStore { it.copy(onboardingStep = target.ordinal) }
    }

    fun next() {
        var n = step.ordinal + 1
        if (OBStep.entries.getOrNull(n) == OBStep.FAMILY_SETUP && store.audience == Audience.ME) {
            n += 1
        }
        state.updateStore { it.copy(onboardingStep = n.coerceAtMost(OBStep.entries.lastIndex)) }
    }

    fun back() {
        var n = step.ordinal - 1
        if (OBStep.entries.getOrNull(n) == OBStep.FAMILY_SETUP && store.audience == Audience.ME) {
            n -= 1
        }
        state.updateStore { it.copy(onboardingStep = n.coerceAtLeast(0)) }
    }

    val bgModifier = if (step.dark) {
        Modifier.background(CalmTheme.storyGradient)
    } else {
        Modifier.background(CalmTheme.colors.background)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(bgModifier)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (!step.bare) {
            OnboardingTopBar(step = step, onBack = ::back)
        }
        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                val enterOffset = { fullWidth: Int -> if (forward) fullWidth / 3 else -fullWidth / 3 }
                val exitOffset = { fullWidth: Int -> if (forward) -fullWidth / 3 else fullWidth / 3 }
                (slideInHorizontally(tween(280), enterOffset) + fadeIn(tween(280))) togetherWith
                    (slideOutHorizontally(tween(240), exitOffset) + fadeOut(tween(240)))
            },
            label = "onboardingStep"
        ) { currentStep ->
            when (currentStep) {
                OBStep.SPLASH -> SplashPage(onNext = ::next)
                OBStep.STORY_1 -> StoryPage(
                    index = 1,
                    icon = Icons.Rounded.ArrowDownward,
                    title = "The scroll never ends.",
                    text = "Feeds are built with no bottom. Somewhere in the endless stream, the worst of the internet finds you.",
                    onNext = ::next
                )
                OBStep.STORY_2 -> StoryPage(
                    index = 2,
                    icon = Icons.Rounded.HourglassTop,
                    title = "Minutes become years.",
                    text = "A few minutes here and there quietly add up to a big part of your life.",
                    onNext = ::next
                )
                OBStep.STORY_3 -> StoryPage(
                    index = 3,
                    icon = Icons.Rounded.Favorite,
                    title = "This isn't your fault.",
                    text = "You're not weak. You're up against rooms full of people paid to keep you watching.",
                    onNext = ::next
                )
                OBStep.STORY_4 -> StoryPage(
                    index = 4,
                    icon = Icons.Rounded.SettingsSuggest,
                    title = "It's designed to hold you.",
                    text = "Autoplay, endless video, picks made for you. Every part is tuned to stop you leaving.",
                    onNext = ::next
                )
                OBStep.STORY_5 -> StoryChoicePage(onNext = ::next)
                OBStep.EVIDENCE_1 -> EvidencePage(
                    number = 1,
                    headline = "Heavy use is linked to lower mood",
                    text = "Several large studies have found that people who spend many hours a day on social feeds report feeling worse, more often.",
                    onNext = ::next,
                    onSkip = { go(OBStep.SOLUTION) }
                )
                OBStep.EVIDENCE_2 -> EvidencePage(
                    number = 2,
                    headline = "Short videos break attention",
                    text = "Jumping between quick clips trains the brain to expect a new hit every few seconds. Longer tasks start to feel harder.",
                    onNext = ::next,
                    onSkip = { go(OBStep.SOLUTION) }
                )
                OBStep.EVIDENCE_3 -> EvidencePage(
                    number = 3,
                    headline = "The people who build it limit it at home",
                    text = "Many who work on these apps say they keep their own children away from them, or set strict rules.",
                    onNext = ::next,
                    onSkip = { go(OBStep.SOLUTION) }
                )
                OBStep.QUOTES -> QuotesPage(onNext = ::next)
                OBStep.SOLUTION -> SolutionPage(onNext = ::next)
                OBStep.WHO -> WhoPage(state = state, onNext = ::next)
                OBStep.FAMILY_SETUP -> FamilySetupPage(state = state, onNext = ::next)
                OBStep.GOALS -> GoalsPage(state = state, onNext = ::next)
                OBStep.HOURS -> HoursPage(state = state, onNext = ::next)
                OBStep.RESULT_HOURS -> ResultHoursPage(state = state, onNext = ::next)
                OBStep.LIFE_WEEKS -> LifeWeeksPage(state = state, onNext = ::next)
                OBStep.GET_BACK -> GetBackPage(state = state, onNext = ::next)
                OBStep.YEAR_BACK -> YearBackPage(state = state, onNext = ::next)
                OBStep.COULD_HAVE_DONE -> CouldHaveDonePage(state = state, onNext = ::next)
                OBStep.APPS -> PickAppsPage(state = state, onNext = ::next)
                OBStep.COMPARISON -> ComparisonPage(onNext = ::next)
                OBStep.SLEEP -> SleepSetupPage(state = state, onNext = ::next)
                OBStep.SCREEN_TIME -> ScreenTimePage(state = state, onNext = ::next)
                OBStep.PICKER_GUIDE -> PickerGuidePage(state = state, onNext = ::next)
                OBStep.REMOVE_APPS -> RemoveAppsPage(state = state, onNext = ::next)
                OBStep.HARD_MODE -> HardModePage(state = state, onNext = ::next)
                OBStep.CONTRACT -> ContractPage(state = state, onNext = ::next)
                OBStep.REVIEWS -> ReviewsPage(onNext = ::next)
                OBStep.PAYWALL -> PaywallPage(state = state, onNext = ::next)
                OBStep.WIDGET -> WidgetShowcasePage(state = state, onNext = ::next)
                OBStep.BUILDING -> BuildingPage(onNext = ::next)
                OBStep.TRY_IT -> TryItPage(state = state, onDone = { state.finishSetup() })
            }
        }
    }
}

@Composable
private fun OnboardingTopBar(step: OBStep, onBack: () -> Unit) {
    val fg = if (step.dark) Color.White else CalmTheme.colors.ink
    val progress = step.ordinal.toFloat() / (OBStep.entries.size - 1).toFloat()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Back",
                tint = fg,
                modifier = Modifier.size(24.dp)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape)
                .background(fg.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (step.dark) Color.White else CalmTheme.colors.accent)
            )
        }
        Spacer(modifier = Modifier.width(36.dp))
    }
}

@Composable
fun OBPage(
    dark: Boolean = false,
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = footer
        )
    }
}

@Composable
fun OBTitle(text: String, subtitle: String? = null, dark: Boolean = false) {
    val fg = if (dark) Color.White else CalmTheme.colors.ink
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = text, style = CalmTheme.title(32.sp), color = fg)
        if (subtitle != null) {
            Text(text = subtitle, style = CalmTheme.body(17.sp), color = fg.copy(alpha = 0.7f))
        }
    }
}

// MARK: - Story pages

@Composable
private fun SplashPage(onNext: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDoc?>(null) }
    val scale by animateFloatAsState(
        targetValue = if (show) 1f else 0.6f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "splashScale"
    )
    LaunchedEffect(Unit) { show = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(130.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(CalmTheme.calmGradient),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Eco,
                contentDescription = "CalmFeed",
                tint = Color.White,
                modifier = Modifier.size(60.dp)
            )
        }
        Text("CalmFeed", style = CalmTheme.title(40.sp), color = Color.White)
        Text(
            text = "Keep the people. Lose the pull.",
            style = CalmTheme.body(18.sp),
            color = Color.White.copy(alpha = 0.72f)
        )
        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(
            text = "Get started",
            color = Color.White.copy(alpha = 0.18f),
            onClick = onNext
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            Text(
                text = "By continuing you agree to our",
                style = CalmTheme.body(12.sp),
                color = Color.White.copy(alpha = 0.55f),
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Terms of Service",
                    style = CalmTheme.head(12.sp),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.clickable { activeLegalDoc = LegalDoc.TERMS }.padding(4.dp)
                )
                Text("·", style = CalmTheme.body(12.sp), color = Color.White.copy(alpha = 0.5f))
                Text(
                    text = "Privacy Policy",
                    style = CalmTheme.head(12.sp),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.clickable { activeLegalDoc = LegalDoc.PRIVACY }.padding(4.dp)
                )
            }
        }
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(doc = doc, onDismiss = { activeLegalDoc = null })
    }
}

@Composable
private fun StoryPage(
    index: Int,
    icon: ImageVector,
    title: String,
    text: String,
    onNext: () -> Unit
) {
    var appear by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (appear) 1f else 0.7f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "storyScale"
    )
    val alpha by animateFloatAsState(if (appear) 1f else 0f, tween(450), label = "storyAlpha")
    LaunchedEffect(index) { appear = true }

    OBPage(
        dark = true,
        footer = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                for (i in 1..5) {
                    Box(
                        modifier = Modifier
                            .size(width = if (i == index) 22.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (i == index) 1f else 0.25f))
                    )
                }
            }
            PrimaryButton(
                text = "Continue",
                color = Color.White.copy(alpha = 0.18f),
                onClick = onNext
            )
        }
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .size(70.dp)
                    .scale(scale)
                    .alpha(alpha)
            )
        }
        Text(title, style = CalmTheme.title(36.sp), color = Color.White)
        Text(text, style = CalmTheme.body(19.sp), color = Color.White.copy(alpha = 0.76f))
    }
}

@Composable
private fun StoryChoicePage(onNext: () -> Unit) {
    OBPage(
        dark = true,
        footer = {
            PrimaryButton(text = "I choose my time", onClick = onNext)
        }
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("You have two choices.", style = CalmTheme.title(36.sp), color = Color.White)
        ChoiceBox("1", "Keep scrolling", "Let the apps decide how your days go.", Color.White.copy(alpha = 0.08f))
        ChoiceBox(
            "2",
            "Take your time back",
            "Keep the friends, messages and posting. Lose the endless feed.",
            CalmTheme.colors.accent.copy(alpha = 0.35f)
        )
    }
}

@Composable
private fun ChoiceBox(number: String, title: String, detail: String, bg: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(number, style = CalmTheme.title(26.sp), color = Color.White, modifier = Modifier.width(34.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = CalmTheme.head(20.sp), color = Color.White)
            Text(detail, style = CalmTheme.body(15.sp), color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun EvidencePage(
    number: Int,
    headline: String,
    text: String,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    OBPage(
        dark = true,
        footer = {
            PrimaryButton(
                text = if (number == 3) "Show me the way out" else "Next",
                color = Color.White.copy(alpha = 0.18f),
                onClick = onNext
            )
            if (number < 3) {
                GhostButton(
                    text = "I've seen enough",
                    color = Color.White.copy(alpha = 0.65f),
                    onClick = onSkip
                )
            }
        }
    ) {
        Text(
            text = "THE EVIDENCE  0$number / 03",
            style = CalmTheme.caps(13.sp).copy(letterSpacing = 2.sp),
            color = Color.White.copy(alpha = 0.6f)
        )
        Text(headline, style = CalmTheme.title(32.sp), color = Color.White)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(32.dp)
            )
            Text(text, style = CalmTheme.body(19.sp), color = Color.White)
            Text("Summary written by CalmFeed", style = CalmTheme.body(13.sp), color = Color.White.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun SolutionPage(onNext: () -> Unit) {
    OBPage(
        footer = {
            PrimaryButton(text = "Show me how", onClick = onNext)
        }
    ) {
        OBTitle("Meet CalmFeed.", "Your apps, without the parts made to trap you.")
        SolutionRow(Icons.Rounded.Security, "Lock the apps", "The real apps stay shut. A shield shows when you open them.")
        SolutionRow(Icons.Rounded.ViewAgenda, "Use clean feeds instead", "Friends, messages and posting. No reels, no suggested posts, no ads.")
        SolutionRow(Icons.Rounded.NightsStay, "Protect your sleep", "Phones wind down before bed and stay calm when you wake.")
        SolutionRow(Icons.Rounded.FamilyRestroom, "Look after your family", "Set the same calm for your children from your phone.")
    }
}

@Composable
private fun SolutionRow(icon: ImageVector, title: String, detail: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = CalmTheme.colors.accent, modifier = Modifier.size(26.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = CalmTheme.head(18.sp), color = CalmTheme.colors.ink)
            Text(detail, style = CalmTheme.body(15.sp), color = CalmTheme.colors.muted)
        }
    }
}
