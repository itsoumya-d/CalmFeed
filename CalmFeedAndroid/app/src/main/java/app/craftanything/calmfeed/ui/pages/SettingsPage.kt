package app.craftanything.calmfeed.ui.pages

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.craftanything.calmfeed.BuildConfig
import app.craftanything.calmfeed.services.CleanFeedWebStore
import app.craftanything.calmfeed.services.LegalDoc
import app.craftanything.calmfeed.services.LegalDocumentDialog
import app.craftanything.calmfeed.services.LocalBillingManager
import app.craftanything.calmfeed.services.NotificationHelper
import app.craftanything.calmfeed.services.UsageAccessHelper
import app.craftanything.calmfeed.state.AppState
import app.craftanything.calmfeed.state.CalmFeedEngine
import app.craftanything.calmfeed.ui.onboarding.PaywallPage
import app.craftanything.calmfeed.ui.onboarding.WidgetsSettingsCard
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import app.craftanything.calmfeed.ui.theme.GhostButton
import app.craftanything.calmfeed.ui.theme.HoldPad
import app.craftanything.calmfeed.ui.theme.PrimaryButton
import app.craftanything.calmfeed.ui.theme.SectionLabel
import app.craftanything.calmfeed.ui.theme.SettingToggle
import app.craftanything.calmfeed.ui.theme.SlideToConfirm
import app.craftanything.calmfeed.ui.theme.StateAlertDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(
    state: AppState,
    onDismiss: () -> Unit
) {
    val store by state.store.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val billingManager = LocalBillingManager.current

    var confirmReset by remember { mutableStateOf(false) }
    var confirmSetup by remember { mutableStateOf(false) }
    var showHardOff by remember { mutableStateOf(false) }
    var showDeactivate by remember { mutableStateOf(false) }
    var showPaywall by remember { mutableStateOf(false) }
    var showUsageDisclosure by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDoc?>(null) }

    var usageGranted by remember { mutableStateOf(UsageAccessHelper.hasUsageAccess(context)) }
    var notificationsOn by remember { mutableStateOf(NotificationHelper.isEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = UsageAccessHelper.hasUsageAccess(context)
                usageGranted = granted
                notificationsOn = NotificationHelper.isEnabled(context)
                if (granted != state.store.value.screenTimeConnected) {
                    state.updateStore { it.copy(screenTimeConnected = granted) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalmTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Settings", style = CalmTheme.head(20.sp), color = CalmTheme.colors.ink)
            Text(
                text = "Done",
                style = CalmTheme.head(16.sp),
                color = CalmTheme.colors.accent,
                modifier = Modifier.clickable(onClick = onDismiss).padding(6.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Protection
            CalmCard {
                SectionLabel("PROTECTION")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (store.hardMode) CalmTheme.colors.bad else CalmTheme.colors.muted,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Hard Mode", style = CalmTheme.head(17.sp), color = CalmTheme.colors.ink)
                        Text(
                            text = if (store.hardMode)
                                "On · ${CalmFeedEngine.HARD_MODE_BREAKS} Post Mode breaks a day, ${CalmFeedEngine.HARD_MODE_BREAK_MINUTES} min each. Limits and sleep can't be loosened."
                            else
                                "Stops you from loosening limits, skipping sleep or taking extra breaks.",
                            style = CalmTheme.body(13.sp),
                            color = CalmTheme.colors.muted
                        )
                    }
                }
                if (store.hardMode) {
                    GhostButton(text = "Turn off Hard Mode…", onClick = { showHardOff = true })
                } else {
                    SlideToConfirm(
                        label = "Slide to turn on Hard Mode",
                        color = CalmTheme.colors.bad,
                        onDone = {
                            state.updateStore { it.copy(hardMode = true) }
                            state.note(
                                "Hard Mode is on",
                                "Breaks are capped at ${CalmFeedEngine.HARD_MODE_BREAKS} a day. You've got this."
                            )
                        }
                    )
                }

                HorizontalDivider(color = CalmTheme.colors.cardAlt)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Android Usage Access", style = CalmTheme.body(16.sp), color = CalmTheme.colors.ink)
                        Text(
                            text = if (usageGranted) "Granted on this device" else "Optional · Not granted",
                            style = CalmTheme.body(13.sp),
                            color = if (usageGranted) CalmTheme.colors.good else CalmTheme.colors.muted
                        )
                    }
                    Text(
                        text = if (usageGranted) "Manage" else "Set up",
                        style = CalmTheme.head(15.sp),
                        color = CalmTheme.colors.accent,
                        modifier = Modifier
                            .clickable {
                                if (usageGranted) {
                                    UsageAccessHelper.openUsageAccessSettings(context)
                                } else {
                                    showUsageDisclosure = true
                                }
                            }
                            .padding(6.dp)
                    )
                }

                SettingToggle(
                    title = "Shield my apps",
                    subtitle = "Open guarded apps through CalmFeed's clean feed.",
                    checked = store.shieldOn,
                    onCheckedChange = { state.setShield(it) }
                )
                SettingToggle(
                    title = "Timer on screen",
                    subtitle = "Show a small clock while you scroll.",
                    checked = store.timerOverlay,
                    onCheckedChange = { on -> state.updateStore { it.copy(timerOverlay = on) } }
                )
            }

            // Display
            CalmCard {
                SectionLabel("DISPLAY")
                SettingToggle(
                    title = "Larger text",
                    subtitle = "Bigger posts and captions in feeds.",
                    checked = store.largerText,
                    onCheckedChange = { on -> state.updateStore { it.copy(largerText = on) } }
                )
                SettingToggle(
                    title = "Swipe between apps",
                    subtitle = "Swipe left and right to switch tabs.",
                    checked = store.swipeMode,
                    onCheckedChange = { on -> state.updateStore { it.copy(swipeMode = on) } }
                )
            }

            // Look & Widgets
            LookSettingsCard(state = state)
            WidgetsSettingsCard(state = state)

            // Reminders
            CalmCard {
                SectionLabel("REMINDERS")
                SettingsActionRow(
                    title = "Device notifications",
                    value = if (notificationsOn) "Allowed" else "Off"
                ) {
                    NotificationHelper.openNotificationSettings(context)
                }
                HorizontalDivider(color = CalmTheme.colors.cardAlt)
                SettingToggle(
                    title = "Gentle nudges",
                    subtitle = "A note when you've been unblocked for a while.",
                    checked = store.notifyNags,
                    onCheckedChange = { on -> state.updateStore { it.copy(notifyNags = on) } }
                )
                SettingToggle(
                    title = "Weekly recap",
                    subtitle = "Your week in one card, every Sunday.",
                    checked = store.notifyRecap,
                    onCheckedChange = { on -> state.updateStore { it.copy(notifyRecap = on) } }
                )
                SettingToggle(
                    title = "Bedtime reminder",
                    subtitle = "A heads-up when wind-down starts.",
                    checked = store.notifyBedtime,
                    onCheckedChange = { on -> state.updateStore { it.copy(notifyBedtime = on) } }
                )
            }

            // Account & Legal
            CalmCard {
                SectionLabel("ACCOUNT")
                SettingsActionRow("Plan", if (store.isPro) "CalmFeed Pro" else "Free") {
                    if (store.isPro) {
                        billingManager?.openManageSubscriptions(context)
                    } else {
                        showPaywall = true
                    }
                }
                SettingsActionRow("Restore purchases", null) {
                    val manager = billingManager
                    if (manager == null) {
                        state.showAlert(
                            "Google Play unavailable",
                            "Google Play Billing isn't available on this device."
                        )
                    } else {
                        manager.restorePurchases { _, message ->
                            state.showAlert("Restore purchases", message)
                        }
                    }
                }
                SettingsActionRow("Questions and answers", null) {
                    state.showAlert(
                        "Quick answers",
                        "CalmFeed opens your feeds with filters for ads, suggested posts, and short videos. Limits, sleep schedules, and focus sessions stay private on your device. Hard Mode prevents loosening your rules in a weak moment."
                    )
                }
                SettingsActionRow("Send feedback", null) {
                    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:support@calmfeed.app?subject=CalmFeed%20Android%20Feedback")
                    }
                    runCatching { context.startActivity(mailIntent) }.onFailure {
                        state.showAlert("Contact support", "Email us anytime at support@calmfeed.app.")
                    }
                }
                SettingsActionRow("Sign out of feeds", null) {
                    CleanFeedWebStore.clearAllSessions()
                    state.showAlert(
                        "Signed out",
                        "All web cookies and feed sessions have been cleared from this device."
                    )
                }
                HorizontalDivider(color = CalmTheme.colors.cardAlt)
                SettingsActionRow("Privacy Policy", null) {
                    activeLegalDoc = LegalDoc.PRIVACY
                }
                SettingsActionRow("Terms of Service", null) {
                    activeLegalDoc = LegalDoc.TERMS
                }
            }

            // Start over / Danger zone
            CalmCard {
                SectionLabel("START OVER")
                GhostButton(text = "Set up CalmFeed again", onClick = { confirmSetup = true })
                PrimaryButton(
                    text = "Turn CalmFeed off",
                    color = CalmTheme.colors.bad,
                    onClick = {
                        if (store.hardMode) state.blockedByHardMode() else showDeactivate = true
                    }
                )
                GhostButton(
                    text = "Erase all data",
                    color = CalmTheme.colors.bad,
                    onClick = { confirmReset = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Text(
                text = "CalmFeed v${BuildConfig.VERSION_NAME} · Your schedules, limits, and scores stay on this device.",
                style = CalmTheme.body(11.sp),
                color = CalmTheme.colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showUsageDisclosure) {
        AlertDialog(
            onDismissRequest = { showUsageDisclosure = false },
            title = { Text("Optional Usage Access", style = CalmTheme.head()) },
            text = {
                Text(
                    "CalmFeed can optionally read Android Usage Access solely on your device to help track time spent in your chosen social apps. Usage information is never collected, shared, or sent off your phone.",
                    style = CalmTheme.body()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showUsageDisclosure = false
                    UsageAccessHelper.openUsageAccessSettings(context)
                }) { Text("Open Android Settings", color = CalmTheme.colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showUsageDisclosure = false }) { Text("Not now") }
            }
        )
    }

    if (showPaywall) {
        Dialog(
            onDismissRequest = { showPaywall = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CalmTheme.colors.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Close",
                        style = CalmTheme.head(15.sp),
                        color = CalmTheme.colors.accent,
                        modifier = Modifier.clickable { showPaywall = false }.padding(6.dp)
                    )
                }
                PaywallPage(state = state, onNext = { showPaywall = false })
            }
        }
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(doc = doc, onDismiss = { activeLegalDoc = null })
    }

    if (confirmSetup) {
        AlertDialog(
            onDismissRequest = { confirmSetup = false },
            title = { Text("Set up again?", style = CalmTheme.head()) },
            text = { Text("You'll go through the first-run steps again. Your history stays.", style = CalmTheme.body()) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSetup = false
                    state.setUpAgain()
                    onDismiss()
                }) { Text("Start setup", color = CalmTheme.colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSetup = false }) { Text("Cancel") }
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Erase everything?", style = CalmTheme.head()) },
            text = { Text("Your setup, limits, history, badges, and web sessions will be removed from this phone.", style = CalmTheme.body()) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    CleanFeedWebStore.clearAllSessions()
                    state.clearAll()
                    onDismiss()
                }) { Text("Erase all data", color = CalmTheme.colors.bad) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }

    if (showHardOff) {
        ModalBottomSheet(
            onDismissRequest = { showHardOff = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CalmTheme.colors.background
        ) {
            HoldSheetContent(
                title = "Turn off Hard Mode",
                message = "Hard Mode is there for the moments you'd give in. Hold for 10 seconds if you really mean it.",
                seconds = 10.0,
                color = CalmTheme.colors.warn,
                onDone = {
                    state.updateStore { it.copy(hardMode = false) }
                    state.deduct("Turned off Hard Mode", 10)
                    showHardOff = false
                }
            )
        }
    }

    if (showDeactivate) {
        ModalBottomSheet(
            onDismissRequest = { showDeactivate = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CalmTheme.colors.background
        ) {
            HoldSheetContent(
                title = "Turn CalmFeed off",
                message = "This lifts every block, sleep schedule and focus session. Hold for 5 seconds to confirm.",
                seconds = 5.0,
                color = CalmTheme.colors.bad,
                onDone = {
                    state.deactivate()
                    showDeactivate = false
                }
            )
        }
    }

    StateAlertDialog(state = state, hostId = "settings")
}

@Composable
private fun SettingsActionRow(title: String, value: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = CalmTheme.body(16.sp), color = CalmTheme.colors.ink, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(value, style = CalmTheme.body(15.sp), color = CalmTheme.colors.muted)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CalmTheme.colors.muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun HoldSheetContent(
    title: String,
    message: String,
    seconds: Double,
    color: Color,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(title, style = CalmTheme.title(24.sp), color = CalmTheme.colors.ink)
        Text(message, style = CalmTheme.body(15.sp), color = CalmTheme.colors.muted, textAlign = TextAlign.Center)
        HoldPad(seconds = seconds, title = "Hold with two fingers", color = color, onDone = onDone)
    }
}
