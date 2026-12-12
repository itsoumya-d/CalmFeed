package app.craftanything.calmfeed.services

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AppOpsManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.craftanything.calmfeed.MainActivity
import app.craftanything.calmfeed.R
import app.craftanything.calmfeed.ui.theme.CalmCard
import app.craftanything.calmfeed.ui.theme.CalmTheme
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// MARK: - Google Play Billing v7

val LocalBillingManager = staticCompositionLocalOf<PlayBillingManager?> { null }

class PlayBillingManager(
    context: Context,
    private val onProStatusChanged: (Boolean) -> Unit
) : PurchasesUpdatedListener {

    companion object {
        const val YEARLY_ID = "calmfeed_pro_yearly"
        const val MONTHLY_ID = "calmfeed_pro_monthly"
        val ALL_PRODUCT_IDS = listOf(YEARLY_ID, MONTHLY_ID)
    }

    private val appContext = context.applicationContext

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    private val _products = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val products: StateFlow<Map<String, ProductDetails>> = _products.asStateFlow()

    private val _isPro = MutableStateFlow(false)
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun connect() {
        if (billingClient.isReady) {
            queryProducts()
            queryActiveSubscriptions()
            return
        }
        _isLoading.value = true
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProducts()
                    queryActiveSubscriptions()
                } else {
                    _isLoading.value = false
                    _statusMessage.value = "Google Play Billing isn't available on this device right now."
                }
            }

            override fun onBillingServiceDisconnected() {
                _isLoading.value = false
            }
        })
    }

    fun queryProducts() {
        if (!billingClient.isReady) return
        val productList = ALL_PRODUCT_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            _isLoading.value = false
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                _products.value = detailsList.associateBy { it.productId }
                _statusMessage.value = null
            } else {
                _statusMessage.value = "Couldn't load subscription prices from Google Play."
            }
        }
    }

    fun queryActiveSubscriptions(onFinished: ((Boolean) -> Unit)? = null) {
        if (!billingClient.isReady) {
            onFinished?.invoke(_isPro.value)
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                var active = false
                purchases.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        purchase.products.any { it in ALL_PRODUCT_IDS }
                    ) {
                        active = true
                        acknowledgeIfNeeded(purchase)
                    }
                }
                _isPro.value = active
                onProStatusChanged(active)
                onFinished?.invoke(active)
            } else {
                onFinished?.invoke(_isPro.value)
            }
        }
    }

    fun formattedPrice(productId: String): String? {
        val details = _products.value[productId] ?: return null
        val offer = details.subscriptionOfferDetails?.firstOrNull() ?: return null
        val phases = offer.pricingPhases.pricingPhaseList
        val recurring = phases.lastOrNull() ?: return null
        return recurring.formattedPrice
    }

    fun launchPurchase(activity: Activity, productId: String): Boolean {
        if (!billingClient.isReady) {
            _statusMessage.value = "Google Play isn't connected yet. Please try again in a moment."
            connect()
            return false
        }
        val details = _products.value[productId]
        val offerToken = details?.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (details == null || offerToken == null) {
            _statusMessage.value = "Subscription options are unavailable right now. Please try again shortly."
            queryProducts()
            return false
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _statusMessage.value = "Couldn't start Google Play checkout. Please try again."
            return false
        }
        return true
    }

    fun restorePurchases(onComplete: (Boolean, String) -> Unit) {
        if (!billingClient.isReady) {
            connect()
            onComplete(false, "Connecting to Google Play. Please tap Restore again in a moment.")
            return
        }
        queryActiveSubscriptions { active ->
            if (active) {
                onComplete(true, "Your CalmFeed Pro subscription is active on this Google account.")
            } else {
                onComplete(false, "No active CalmFeed Pro subscription was found for this Google account.")
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                var unlocked = false
                purchases.orEmpty().forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                        purchase.products.any { it in ALL_PRODUCT_IDS }
                    ) {
                        unlocked = true
                        acknowledgeIfNeeded(purchase)
                    } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                        _statusMessage.value = "Your purchase is pending in Google Play."
                    }
                }
                if (unlocked) {
                    _isPro.value = true
                    _statusMessage.value = null
                    onProStatusChanged(true)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _statusMessage.value = null
            }
            else -> {
                _statusMessage.value = "Google Play couldn't complete the purchase. Please try again."
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { /* handled asynchronously by Play */ }
    }

    fun openManageSubscriptions(context: Context) {
        val uri = Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun destroy() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}

// MARK: - Native Notifications

object NotificationHelper {
    const val CHANNEL_ID = "calmfeed_reminders"

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "CalmFeed Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Focus completion, Post Mode timers, bedtime wind-down, and weekly recaps."
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.createNotificationChannel(channel)
    }

    fun isEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun post(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        if (!isEnabled(context)) return

        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        }
    }
}

// MARK: - Usage Access Helper

object UsageAccessHelper {
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }
}

// MARK: - WebView Session Store

object CleanFeedWebStore {
    fun clearAllSessions() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
    }
}

// MARK: - Distraction-Free Android WebView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CleanWebView(
    url: String,
    allowedHosts: List<String>,
    cssRules: String,
    reloadToken: Int,
    onLoadingChange: (Boolean) -> Unit,
    onErrorChange: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val webView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.safeBrowsingEnabled = true
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    LaunchedEffect(url, reloadToken) {
        onErrorChange(null)
        onLoadingChange(true)
        webView.loadUrl(url)
    }

    LaunchedEffect(cssRules) {
        injectFilterCss(webView, cssRules)
    }

    AndroidView(
        factory = {
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return true
                    if (!uri.scheme.equals("https", ignoreCase = true)) return true
                    val host = uri.host?.lowercase().orEmpty()
                    val allowed = allowedHosts.any { candidate ->
                        host == candidate || host.endsWith(".$candidate")
                    }
                    return !allowed
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    onErrorChange(null)
                    onLoadingChange(true)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    onLoadingChange(false)
                    if (view != null) {
                        injectFilterCss(view, cssRules)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        onLoadingChange(false)
                        onErrorChange("Couldn't reach this feed right now. Check your connection or switch to Calm Reader.")
                    }
                }
            }
            webView
        },
        modifier = modifier
    )
}

private fun injectFilterCss(webView: WebView, cssRules: String) {
    if (cssRules.isBlank()) return
    val escaped = cssRules
        .replace("\\", "\\\\")
        .replace("`", "\\`")
        .replace("$", "\\$")
    val script = """
        (function() {
            var id = 'calmfeed-filter-style';
            var style = document.getElementById(id);
            if (!style) {
                style = document.createElement('style');
                style.id = id;
                (document.head || document.documentElement).appendChild(style);
            }
            style.textContent = `$escaped`;
        })();
    """.trimIndent()
    webView.evaluateJavascript(script, null)
}

// MARK: - Legal Documents (Privacy Policy & Terms of Service)

enum class LegalDoc(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service")
}

@Composable
fun LegalDocumentDialog(doc: LegalDoc, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(doc.title, style = CalmTheme.head(20.sp), color = CalmTheme.colors.ink)
                Text(
                    text = "Done",
                    style = CalmTheme.head(16.sp),
                    color = CalmTheme.colors.accent,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(6.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (doc == LegalDoc.PRIVACY) {
                    LegalSection(
                        "On-Device Storage Only",
                        "CalmFeed stores your schedules, daily limits, clean-feed filter settings, sleep hours, family setup, and Locked-In scores exclusively on your Android device. We do not operate tracking servers or sell personal data."
                    )
                    LegalSection(
                        "Clean Web Feeds",
                        "When you open a live web feed inside CalmFeed, Android WebView connects directly over HTTPS to the third-party service you chose. CalmFeed never reads, intercepts, or transmits your passwords or messages. You can clear all web cookies and site data at any time from Settings → Sign out of feeds."
                    )
                    LegalSection(
                        "Permissions",
                        "Notification access is optional and used strictly for on-device focus, Post Mode, and bedtime reminders. Android Usage Access is optional, processed exclusively on your device, and never transmitted off your phone."
                    )
                    LegalSection(
                        "Subscriptions & Billing",
                        "CalmFeed Pro subscriptions are processed directly by Google Play Billing. CalmFeed does not receive or store your payment card details."
                    )
                    LegalSection(
                        "Deleting Your Data",
                        "Open Settings → Erase all data to immediately remove all stored preferences, history, and web sessions from this device. For privacy inquiries, contact support@calmfeed.app."
                    )
                } else {
                    LegalSection(
                        "Using CalmFeed",
                        "CalmFeed helps you set intentional time limits, bedtime boundaries, and distraction-reduced views for supported social services. CalmFeed is an independent application and is not affiliated with or endorsed by any third-party social network."
                    )
                    LegalSection(
                        "Subscriptions & Renewal",
                        "CalmFeed Pro is offered as an optional auto-renewing yearly or monthly subscription via Google Play. Payment is charged to your Google Play account at confirmation of purchase. Subscriptions renew automatically unless cancelled at least 24 hours before the end of the current period in Google Play → Payments & subscriptions."
                    )
                    LegalSection(
                        "Your Responsibility",
                        "You are responsible for complying with the terms of any third-party website you sign into through CalmFeed's built-in browser and for reviewing family settings you configure on household devices."
                    )
                    LegalSection(
                        "Contact",
                        "Questions about these terms or your subscription can be sent to support@calmfeed.app."
                    )
                }
            }
        }
    }
}

@Composable
private fun LegalSection(heading: String, body: String) {
    CalmCard {
        Text(heading, style = CalmTheme.head(16.sp), color = CalmTheme.colors.ink)
        Text(body, style = CalmTheme.body(14.sp), color = CalmTheme.colors.muted)
    }
}
