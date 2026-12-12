import SwiftUI
import StoreKit
import UserNotifications
import WebKit
import UIKit

// MARK: - StoreKit 2 Subscriptions

/// Real StoreKit 2 subscription manager for CalmFeed Pro.
/// Configure matching Auto-Renewable Subscription IDs in App Store Connect before release.
@MainActor
final class StoreKitManager: ObservableObject {
    static let yearlyProductID = "app.craftanything.calmfeed.pro.yearly"
    static let monthlyProductID = "app.craftanything.calmfeed.pro.monthly"
    static let productIDs = [yearlyProductID, monthlyProductID]

    @Published private(set) var products: [Product] = []
    @Published private(set) var purchasedProductIDs: Set<String> = []
    @Published private(set) var isLoading = false
    @Published private(set) var isPurchasing = false
    @Published var statusMessage: String?

    private var updatesTask: Task<Void, Never>?

    var isPro: Bool { !purchasedProductIDs.isEmpty }
    var yearlyProduct: Product? { products.first { $0.id == Self.yearlyProductID } }
    var monthlyProduct: Product? { products.first { $0.id == Self.monthlyProductID } }

    init() {
        updatesTask = listenForTransactions()
        Task {
            await loadProducts()
            await refreshEntitlements()
        }
    }

    deinit {
        updatesTask?.cancel()
    }

    func loadProducts() async {
        isLoading = true
        defer { isLoading = false }
        do {
            let loaded = try await Product.products(for: Self.productIDs)
            products = loaded.sorted { $0.price > $1.price }
            statusMessage = nil
        } catch {
            statusMessage = "Unable to connect to the App Store right now."
        }
    }

    func refreshEntitlements() async {
        var active: Set<String> = []
        for await result in Transaction.currentEntitlements {
            if case .verified(let tx) = result, tx.revocationDate == nil {
                active.insert(tx.productID)
            }
        }
        purchasedProductIDs = active
    }

    @discardableResult
    func purchase(_ product: Product) async -> Bool {
        isPurchasing = true
        defer { isPurchasing = false }
        do {
            let result = try await product.purchase()
            switch result {
            case .success(let verification):
                if case .verified(let tx) = verification {
                    await tx.finish()
                    await refreshEntitlements()
                    statusMessage = nil
                    return true
                } else {
                    statusMessage = "Could not verify purchase receipt."
                    return false
                }
            case .pending:
                statusMessage = "Purchase is pending approval."
                return false
            case .userCancelled:
                statusMessage = nil
                return false
            @unknown default:
                return false
            }
        } catch {
            statusMessage = "Purchase could not be completed. Please try again."
            return false
        }
    }

    func restorePurchases() async -> String {
        isLoading = true
        defer { isLoading = false }
        do {
            try await AppStore.sync()
            await refreshEntitlements()
            return isPro
                ? "Your CalmFeed Pro subscription has been restored."
                : "No active CalmFeed Pro subscription was found for this Apple Account."
        } catch {
            return "Could not sync purchases with the App Store. Please check your connection and try again."
        }
    }

    func openManageSubscriptions() async {
        guard let scene = UIApplication.shared.connectedScenes.first as? UIWindowScene else { return }
        try? await AppStore.showManageSubscriptions(in: scene)
    }

    private func listenForTransactions() -> Task<Void, Never> {
        Task.detached(priority: .background) { [weak self] in
            for await result in Transaction.updates {
                if case .verified(let tx) = result {
                    await tx.finish()
                    await self?.refreshEntitlements()
                }
            }
        }
    }
}

// MARK: - Local Notifications

/// Real local notification scheduling for bedtime wind-down, focus timers, Post Mode, and gentle reminders.
final class NotificationService {
    static let shared = NotificationService()

    private let center = UNUserNotificationCenter.current()
    private let bedtimeID = "calmfeed.bedtime.winddown"
    private let focusID = "calmfeed.focus.complete"
    private let postModeID = "calmfeed.postmode.complete"
    private let recapID = "calmfeed.weekly.recap"
    private let nagPrefix = "calmfeed.unblocked.nag."

    func authorizationStatus() async -> UNAuthorizationStatus {
        let settings = await center.notificationSettings()
        return settings.authorizationStatus
    }

    func requestAuthorization() async -> Bool {
        do {
            return try await center.requestAuthorization(options: [.alert, .sound, .badge])
        } catch {
            return false
        }
    }

    func syncSchedules(for store: Store) {
        center.getNotificationSettings { [weak self] settings in
            guard let self else { return }
            let authorized = settings.authorizationStatus == .authorized || settings.authorizationStatus == .provisional
            guard authorized else { return }

            // 1. Bedtime wind-down daily reminder
            self.center.removePendingNotificationRequests(withIdentifiers: [self.bedtimeID])
            if store.sleepEnabled && store.notifyBedtime {
                let windStart = ((store.bedtime - store.windDown) % 1440 + 1440) % 1440
                var components = DateComponents()
                components.hour = windStart / 60
                components.minute = windStart % 60
                let content = UNMutableNotificationContent()
                content.title = "Wind-down starts now"
                content.body = "Your apps are locked for bedtime. Have a restful night."
                content.sound = .default
                let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: true)
                self.center.add(UNNotificationRequest(identifier: self.bedtimeID, content: content, trigger: trigger))
            }

            // 2. Weekly recap reminder (Sunday 6:00 PM)
            self.center.removePendingNotificationRequests(withIdentifiers: [self.recapID])
            if store.notifyRecap && store.onboarded {
                var components = DateComponents()
                components.weekday = 1
                components.hour = 18
                components.minute = 0
                let content = UNMutableNotificationContent()
                content.title = "Your weekly CalmFeed recap is ready"
                content.body = "Check your locked-in score and set one habit for next week."
                content.sound = .default
                let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: true)
                self.center.add(UNNotificationRequest(identifier: self.recapID, content: content, trigger: trigger))
            }

            // 3. Focus completion notification
            self.center.removePendingNotificationRequests(withIdentifiers: [self.focusID])
            if let until = store.focusUntil, until > Date() {
                let interval = max(1, until.timeIntervalSinceNow)
                let content = UNMutableNotificationContent()
                content.title = "Focus session complete"
                content.body = "Nice work staying locked in. Your apps are available again."
                content.sound = .default
                let trigger = UNTimeIntervalNotificationTrigger(timeInterval: interval, repeats: false)
                self.center.add(UNNotificationRequest(identifier: self.focusID, content: content, trigger: trigger))
            }

            // 4. Post Mode expiry notification
            self.center.removePendingNotificationRequests(withIdentifiers: [self.postModeID])
            if let until = store.postModeUntil, let app = store.postModeApp, until > Date() {
                let interval = max(1, until.timeIntervalSinceNow)
                let content = UNMutableNotificationContent()
                content.title = "Post Mode ended"
                content.body = "\(app.name) is shielded again."
                content.sound = .default
                let trigger = UNTimeIntervalNotificationTrigger(timeInterval: interval, repeats: false)
                self.center.add(UNNotificationRequest(identifier: self.postModeID, content: content, trigger: trigger))
            }

            // 5. Gentle unblocked nudges
            let nagIDs = AppState.nagHours.map { "\(self.nagPrefix)\($0)" }
            self.center.removePendingNotificationRequests(withIdentifiers: nagIDs)
            if !store.shieldOn, let since = store.unblockedSince, store.notifyNags {
                for h in AppState.nagHours {
                    let fireDate = since.addingTimeInterval(Double(h * 3600))
                    guard fireDate > Date() else { continue }
                    let content = UNMutableNotificationContent()
                    content.title = "Still unblocked"
                    content.body = h == 1
                        ? "Your apps have been open for an hour. Ready to turn the shield back on?"
                        : "Your shield has been off for \(h) hours. One tap brings it back."
                    content.sound = .default
                    let trigger = UNTimeIntervalNotificationTrigger(timeInterval: max(1, fireDate.timeIntervalSinceNow), repeats: false)
                    self.center.add(UNNotificationRequest(identifier: "\(self.nagPrefix)\(h)", content: content, trigger: trigger))
                }
            }
        }
    }

    func cancelAll() {
        center.removeAllPendingNotificationRequests()
    }
}

// MARK: - Legal Documents (Privacy Policy & Terms of Service)

enum LegalDoc: String, Identifiable {
    case privacy, terms
    var id: String { rawValue }

    var title: String {
        switch self {
        case .privacy: return "Privacy Policy"
        case .terms: return "Terms of Service"
        }
    }
}

struct LegalDocumentSheet: View {
    let doc: LegalDoc
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text(doc.title).font(Theme.title(26)).foregroundStyle(Theme.ink)
                    Text("Effective Date: December 2026").font(Theme.body(13)).foregroundStyle(Theme.muted)
                    if doc == .privacy {
                        section("1. On-Device by Default",
                                "CalmFeed stores your setup preferences, daily limits, sleep schedules, focus sessions, badges, and clean-feed filters exclusively on your device using local storage. CalmFeed does not operate tracking servers, sell personal information, or share usage history with third-party advertisers.")
                        section("2. Clean-Feed Web Sessions",
                                "When you choose to sign in to a third-party website inside CalmFeed's distraction-free browser, your credentials and session cookies are managed directly by Apple's WKWebView on your device. CalmFeed never reads, intercepts, or transmits your passwords. You can clear all web sessions at any time in Settings → Sign out of feeds.")
                        section("3. Subscriptions & Billing",
                                "Optional CalmFeed Pro subscriptions are processed securely by Apple through the App Store. CalmFeed receives only an anonymous entitlement confirmation from StoreKit and never sees your payment details.")
                        section("4. Local Notifications",
                                "If you grant notification permission, CalmFeed schedules local reminders on your device for wind-down, focus completion, Post Mode timers, and weekly recaps. You may revoke permission at any time in iOS Settings.")
                        section("5. Your Control & Deletion",
                                "You can erase all locally stored CalmFeed data at any time from Settings → Erase all data, or by uninstalling the app. For privacy questions, contact support@calmfeed.app.")
                    } else {
                        section("1. Purpose of CalmFeed",
                                "CalmFeed is a personal digital wellbeing tool designed to help you reduce mindless scrolling through daily budgets, sleep schedules, focus timers, and distraction-reduced web viewing.")
                        section("2. Subscriptions & Auto-Renewal",
                                "CalmFeed offers a Free plan and an optional CalmFeed Pro subscription (monthly or yearly). Payment is charged to your Apple Account upon confirmation of purchase. Subscriptions automatically renew unless canceled at least 24 hours before the end of the current period. Manage or cancel anytime in your Apple Account Settings.")
                        section("3. Third-Party Services",
                                "CalmFeed is an independent application and is not affiliated with, endorsed by, or sponsored by Instagram, TikTok, YouTube, Facebook, X, Snapchat, Reddit, or LinkedIn. Your use of third-party websites inside the distraction-free browser remains subject to each platform's own terms.")
                        section("4. Support",
                                "For assistance, billing questions, or feedback, reach out to support@calmfeed.app.")
                    }
                }
                .padding(20)
            }
            .background(Theme.background.ignoresSafeArea())
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }

    private func section(_ heading: String, _ body: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(heading).font(Theme.head(17)).foregroundStyle(Theme.ink)
            Text(body).font(Theme.body(15)).foregroundStyle(Theme.ink.opacity(0.85))
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(Theme.card))
    }
}

// MARK: - Distraction-Free Web Browser

enum CleanFeedWebStore {
    static func clearAllSessions() async {
        let types = WKWebsiteDataStore.allWebsiteDataTypes()
        await WKWebsiteDataStore.default().removeData(ofTypes: types, modifiedSince: .distantPast)
    }
}

struct CleanWebView: UIViewRepresentable {
    let url: URL
    let allowedHosts: [String]
    let cssRules: String
    let reloadToken: Int
    @Binding var isLoading: Bool
    @Binding var loadError: String?

    func makeCoordinator() -> Coordinator {
        Coordinator(parent: self)
    }

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.allowsInlineMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = .all

        let script = WKUserScript(source: Self.buildScript(css: cssRules),
                                  injectionTime: .atDocumentEnd,
                                  forMainFrameOnly: false)
        config.userContentController.addUserScript(script)

        let webView = WKWebView(frame: .zero, configuration: config)
        webView.navigationDelegate = context.coordinator
        webView.allowsBackForwardNavigationGestures = true
        webView.isOpaque = false
        webView.backgroundColor = .clear
        context.coordinator.lastURL = url
        context.coordinator.lastReloadToken = reloadToken
        webView.load(URLRequest(url: url))
        return webView
    }

    func updateUIView(_ webView: WKWebView, context: Context) {
        context.coordinator.parent = self
        if context.coordinator.lastURL != url || context.coordinator.lastReloadToken != reloadToken {
            context.coordinator.lastURL = url
            context.coordinator.lastReloadToken = reloadToken
            webView.configuration.userContentController.removeAllUserScripts()
            let script = WKUserScript(source: Self.buildScript(css: cssRules),
                                      injectionTime: .atDocumentEnd,
                                      forMainFrameOnly: false)
            webView.configuration.userContentController.addUserScript(script)
            webView.load(URLRequest(url: url))
        }
    }

    private static func buildScript(css: String) -> String {
        let escaped = css
            .replacingOccurrences(of: "\\", with: "\\\\")
            .replacingOccurrences(of: "`", with: "\\`")
        return """
        (function() {
            var style = document.getElementById('calmfeed-filter-style');
            if (!style) {
                style = document.createElement('style');
                style.id = 'calmfeed-filter-style';
                document.documentElement.appendChild(style);
            }
            style.textContent = `\(escaped)`;
            document.querySelectorAll('video').forEach(function(v) {
                v.autoplay = false;
                v.removeAttribute('autoplay');
            });
        })();
        """
    }

    final class Coordinator: NSObject, WKNavigationDelegate {
        var parent: CleanWebView
        var lastURL: URL?
        var lastReloadToken = 0

        init(parent: CleanWebView) {
            self.parent = parent
        }

        func webView(_ webView: WKWebView, decidePolicyFor navigationAction: WKNavigationAction,
                     decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
            guard let targetURL = navigationAction.request.url,
                  let scheme = targetURL.scheme?.lowercased(),
                  scheme == "https" || scheme == "about" else {
                decisionHandler(.cancel)
                return
            }
            if let host = targetURL.host?.lowercased(),
               !parent.allowedHosts.isEmpty,
               navigationAction.navigationType == .linkActivated {
                let allowed = parent.allowedHosts.contains { host == $0 || host.hasSuffix("." + $0) }
                if !allowed {
                    decisionHandler(.cancel)
                    return
                }
            }
            decisionHandler(.allow)
        }

        func webView(_ webView: WKWebView, didStartProvisionalNavigation navigation: WKNavigation!) {
            DispatchQueue.main.async {
                self.parent.isLoading = true
                self.parent.loadError = nil
            }
        }

        func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
            DispatchQueue.main.async {
                self.parent.isLoading = false
            }
        }

        func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
            let ns = error as NSError
            if ns.code == NSURLErrorCancelled { return }
            DispatchQueue.main.async {
                self.parent.isLoading = false
                self.parent.loadError = "Unable to load right now. Check your connection or switch to Calm Reader."
            }
        }
    }
}
