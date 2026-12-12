package app.craftanything.calmfeed

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.craftanything.calmfeed.services.LocalBillingManager
import app.craftanything.calmfeed.services.NotificationHelper
import app.craftanything.calmfeed.services.PlayBillingManager
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.LaunchFlags
import app.craftanything.calmfeed.ui.main.MainScreen
import app.craftanything.calmfeed.ui.main.MainTab
import app.craftanything.calmfeed.ui.onboarding.OnboardingFlow
import app.craftanything.calmfeed.ui.theme.CalmFeedTheme
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.StateAlertDialog

class MainActivity : ComponentActivity() {

    private val launchFlags: LaunchFlags by lazy {
        if (BuildConfig.DEBUG) {
            LaunchFlags(
                fresh = intent.getBooleanExtra("fresh", false),
                skipSetup = intent.getBooleanExtra("skip_setup", false),
                tour = intent.getBooleanExtra("tour", false),
                step = if (intent.hasExtra("step")) intent.getIntExtra("step", 0) else null,
                tab = intent.getStringExtra("tab"),
                openSheet = intent.getStringExtra("open")
            )
        } else {
            LaunchFlags()
        }
    }

    private val appState: AppState by viewModels {
        AppState.factory(applicationContext, launchFlags)
    }

    private lateinit var billingManager: PlayBillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(applicationContext)
        billingManager = PlayBillingManager(applicationContext) { active ->
            runOnUiThread { appState.syncProEntitlement(active) }
        }
        billingManager.connect()

        setContent {
            CompositionLocalProvider(LocalBillingManager provides billingManager) {
                CalmFeedRoot(
                    state = appState,
                    initialTab = MainTab.fromLaunchFlags(launchFlags),
                    initialOpenSheet = launchFlags.openSheet
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appState.refreshOnForeground()
        billingManager.queryActiveSubscriptions()
    }

    override fun onStop() {
        super.onStop()
        appState.saveNow()
    }

    override fun onDestroy() {
        billingManager.destroy()
        super.onDestroy()
    }
}

@Composable
fun CalmFeedRoot(
    state: AppState,
    initialTab: MainTab = MainTab.HOME,
    initialOpenSheet: String? = null
) {
    val store by state.store.collectAsState()
    val appearance by state.appearance.collectAsState()
    val iconStyle by state.iconStyle.collectAsState()

    CalmFeedTheme(
        appearance = appearance,
        iconStyle = iconStyle,
        largerText = store.largerText
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CalmTheme.colors.background)
        ) {
            AnimatedContent(
                targetState = store.onboarded,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(350)) },
                label = "rootTransition"
            ) { onboarded ->
                if (onboarded) {
                    MainScreen(
                        state = state,
                        initialTab = initialTab,
                        initialOpenSheet = initialOpenSheet
                    )
                } else {
                    OnboardingFlow(state = state)
                }
            }

            StateAlertDialog(state = state, hostId = "root")
        }
    }
}
