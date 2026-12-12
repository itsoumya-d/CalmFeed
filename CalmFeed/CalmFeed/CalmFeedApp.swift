import SwiftUI

@main
struct CalmFeedApp: App {
    @StateObject private var state = AppState()
    @StateObject private var storeKit = StoreKitManager()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(state)
                .environmentObject(storeKit)
                .dynamicTypeSize(state.store.largerText ? .xxLarge : .large)
                .onChange(of: storeKit.isPro) { _, active in
                    state.syncProEntitlement(active)
                }
                .onChange(of: scenePhase) { _, phase in
                    switch phase {
                    case .active:
                        state.refreshOnForeground()
                        Task { await storeKit.refreshEntitlements() }
                    case .inactive, .background:
                        state.saveNow()
                    @unknown default:
                        break
                    }
                }
        }
    }
}

/// Shows the first-run setup until it is finished, then the main app.
struct RootView: View {
    @EnvironmentObject var state: AppState

    var body: some View {
        ZStack {
            Theme.background.ignoresSafeArea()
            if state.store.onboarded {
                MainView()
                    .transition(.opacity)
            } else {
                OnboardingFlow()
                    .transition(.opacity)
            }
        }
        .animation(.easeInOut(duration: 0.35), value: state.store.onboarded)
        .tint(Theme.accent)
        .appliesSavedAppearance(refresh: state.store.onboarded)
        .alert(item: $state.alert) { a in
            Alert(title: Text(a.title), message: Text(a.message), dismissButton: .default(Text("OK")))
        }
    }
}
