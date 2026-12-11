import SwiftUI
import UIKit

// The original ships light and dark wallpapers and three icon styles for every platform
// (asset names "fiddle", "light" and "modern", see fnd_6). CalmFeed offers the same two
// choices with its own designs. Both are kept in UserDefaults through @AppStorage, outside
// the saved Store, so older saved data still loads.

/// How the app tiles for each platform are drawn.
enum IconStyle: String, CaseIterable, Identifiable {
    case colour, light, modern
    static let key = "cf.iconStyle"
    var id: String { rawValue }

    var title: String {
        switch self {
        case .colour: return "Colour"
        case .light: return "Light"
        case .modern: return "Modern"
        }
    }
    var sub: String {
        switch self {
        case .colour: return "Bright tiles"
        case .light: return "Soft and white"
        case .modern: return "Dark with a glow"
        }
    }
}

/// Light, dark or follow the phone.
enum AppearanceChoice: String, CaseIterable, Identifiable {
    case system, light, dark
    static let key = "cf.appearance"
    var id: String { rawValue }

    var title: String {
        switch self {
        case .system: return "Automatic"
        case .light: return "Light"
        case .dark: return "Dark"
        }
    }
    var symbol: String {
        switch self {
        case .system: return "circle.lefthalf.filled"
        case .light: return "sun.max.fill"
        case .dark: return "moon.fill"
        }
    }
    var uiStyle: UIUserInterfaceStyle {
        switch self {
        case .system: return .unspecified
        case .light: return .light
        case .dark: return .dark
        }
    }

    /// Applies the choice to every window, so sheets and alerts follow it too.
    static func apply(_ raw: String) {
        let style = (AppearanceChoice(rawValue: raw) ?? .system).uiStyle
        DispatchQueue.main.async {
            for scene in UIApplication.shared.connectedScenes {
                guard let ws = scene as? UIWindowScene else { continue }
                for w in ws.windows { w.overrideUserInterfaceStyle = style }
            }
        }
    }
}

/// Watches the saved appearance and applies it. Attach once at the root. `refresh` re-applies it
/// when it changes (setup's own dark pages can reset the window while they are showing).
struct AppearanceApplier: ViewModifier {
    @AppStorage(AppearanceChoice.key) var appearance = AppearanceChoice.system.rawValue
    let refresh: Bool
    func body(content: Content) -> some View {
        content
            .onAppear { AppearanceChoice.apply(appearance) }
            .onChange(of: appearance) { _, new in AppearanceChoice.apply(new) }
            .onChange(of: refresh) { _, _ in AppearanceChoice.apply(appearance) }
    }
}

extension View {
    func appliesSavedAppearance(refresh: Bool) -> some View { modifier(AppearanceApplier(refresh: refresh)) }
}

// MARK: - Settings card

/// Settings → Look: appearance and app tile style, with a live preview of your apps.
struct LookSettingsCard: View {
    @EnvironmentObject var state: AppState
    @AppStorage(AppearanceChoice.key) var appearance = AppearanceChoice.system.rawValue
    @AppStorage(IconStyle.key) var iconStyle = IconStyle.colour.rawValue

    private var previewApps: [Platform] {
        let picked = state.store.selectedApps
        return Array((picked.isEmpty ? [.instagram, .tiktok, .youtube, .reddit] : picked).prefix(5))
    }

    var body: some View {
        Card {
            SectionLabel(text: "LOOK")
            Text("Appearance").font(Theme.head(16)).foregroundStyle(Theme.ink)
            HStack(spacing: 10) {
                ForEach(AppearanceChoice.allCases) { c in appearanceTile(c) }
            }
            Divider().padding(.vertical, 4)
            Text("App tiles").font(Theme.head(16)).foregroundStyle(Theme.ink)
            HStack(spacing: 10) {
                ForEach(IconStyle.allCases) { s in styleTile(s) }
            }
            HStack(spacing: 10) {
                ForEach(previewApps) { p in AppBadge(platform: p, size: 44) }
                Spacer(minLength: 0)
            }
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(Theme.cardAlt))
            .animation(.easeInOut(duration: 0.25), value: iconStyle)
            Text("Changes the tiles inside CalmFeed only. Your phone's own app icons aren't touched.")
                .font(Theme.body(11)).foregroundStyle(Theme.muted)
        }
    }

    private func appearanceTile(_ c: AppearanceChoice) -> some View {
        let on = appearance == c.rawValue
        return Button {
            appearance = c.rawValue
        } label: {
            VStack(spacing: 8) {
                MiniScreen(choice: c)
                    .frame(width: 54, height: 84)
                Label(c.title, systemImage: c.symbol)
                    .font(Theme.caps(11))
                    .labelStyle(.titleOnly)
                    .foregroundStyle(on ? Theme.accent : Theme.muted)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .background(RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(on ? Theme.accent : Theme.cardAlt, lineWidth: on ? 2.5 : 1.5))
        }
        .buttonStyle(.plain)
        .accessibilityLabel("Appearance \(c.title)")
        .accessibilityAddTraits(on ? .isSelected : [])
    }

    private func styleTile(_ s: IconStyle) -> some View {
        let on = iconStyle == s.rawValue
        return Button {
            iconStyle = s.rawValue
        } label: {
            VStack(spacing: 6) {
                AppBadge(platform: .instagram, size: 46, style: s)
                Text(s.title).font(Theme.caps(11)).foregroundStyle(on ? Theme.accent : Theme.ink)
                Text(s.sub).font(Theme.body(10)).foregroundStyle(Theme.muted)
                    .lineLimit(1).minimumScaleFactor(0.8)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .background(RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(on ? Theme.accent : Theme.cardAlt, lineWidth: on ? 2.5 : 1.5))
        }
        .buttonStyle(.plain)
        .accessibilityLabel("App tiles \(s.title)")
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}

/// A tiny phone drawn in light, dark or half-and-half.
private struct MiniScreen: View {
    let choice: AppearanceChoice
    private let lightBG = Color(red: 0.965, green: 0.957, blue: 0.937)
    private let darkBG = Color(red: 0.055, green: 0.063, blue: 0.10)

    var body: some View {
        GeometryReader { geo in
            ZStack {
                RoundedRectangle(cornerRadius: 12, style: .continuous).fill(lightBG)
                if choice == .dark {
                    RoundedRectangle(cornerRadius: 12, style: .continuous).fill(darkBG)
                } else if choice == .system {
                    HStack(spacing: 0) {
                        Color.clear
                        darkBG
                    }
                    .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
                VStack(spacing: 5) {
                    Circle()
                        .stroke(Theme.accent, lineWidth: 4)
                        .frame(width: geo.size.width * 0.42, height: geo.size.width * 0.42)
                    ForEach(0..<3, id: \.self) { i in
                        Capsule()
                            .fill(Color.gray.opacity(0.45))
                            .frame(width: geo.size.width * (i == 0 ? 0.62 : 0.48), height: 4)
                    }
                }
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .stroke(Color.gray.opacity(0.35), lineWidth: 1)
            }
        }
    }
}
