import SwiftUI
import UIKit

/// CalmFeed's own palette and type. The original's colours are unknown, so these are ours.
enum Theme {
    static func dyn(_ light: UIColor, _ dark: UIColor) -> Color {
        Color(UIColor { $0.userInterfaceStyle == .dark ? dark : light })
    }
    static func rgb(_ r: CGFloat, _ g: CGFloat, _ b: CGFloat) -> UIColor {
        UIColor(red: r / 255, green: g / 255, blue: b / 255, alpha: 1)
    }

    static let background = dyn(rgb(246, 244, 239), rgb(14, 16, 26))
    static let card = dyn(rgb(255, 255, 255), rgb(28, 31, 46))
    static let cardAlt = dyn(rgb(236, 233, 226), rgb(38, 42, 60))
    static let ink = dyn(rgb(22, 24, 34), rgb(240, 240, 246))
    static let muted = dyn(rgb(110, 112, 124), rgb(150, 154, 172))
    static let accent = dyn(rgb(84, 92, 245), rgb(130, 138, 255))
    static let good = dyn(rgb(36, 166, 110), rgb(72, 210, 140))
    static let warn = dyn(rgb(240, 146, 30), rgb(255, 176, 70))
    static let bad = dyn(rgb(226, 64, 64), rgb(255, 100, 100))
    static let night = Color(rgb(26, 22, 64))

    static let storyGradient = LinearGradient(colors: [Color(rgb(20, 20, 40)), Color(rgb(52, 36, 96))],
                                              startPoint: .top, endPoint: .bottom)
    static let calmGradient = LinearGradient(colors: [Color(rgb(98, 104, 250)), Color(rgb(64, 190, 170))],
                                             startPoint: .topLeading, endPoint: .bottomTrailing)

    static func title(_ size: CGFloat = 34) -> Font { .system(size: size, weight: .heavy, design: .rounded) }
    static func head(_ size: CGFloat = 20) -> Font { .system(size: size, weight: .bold, design: .rounded) }
    static func body(_ size: CGFloat = 16) -> Font { .system(size: size, weight: .medium, design: .rounded) }
    static func caps(_ size: CGFloat = 12) -> Font { .system(size: size, weight: .heavy, design: .rounded) }
}

struct PrimaryButton: ButtonStyle {
    var color: Color = Theme.accent
    var enabled: Bool = true
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(Theme.head(18))
            .foregroundStyle(.white)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 17)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous)
                .fill(enabled ? color : Color.gray.opacity(0.45)))
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(.spring(response: 0.25), value: configuration.isPressed)
    }
}

struct GhostButton: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(Theme.body(15))
            .foregroundStyle(Theme.muted)
            .padding(.vertical, 10)
            .opacity(configuration.isPressed ? 0.5 : 1)
    }
}

struct Card<Content: View>: View {
    var padding: CGFloat = 16
    @ViewBuilder var content: Content
    var body: some View {
        VStack(alignment: .leading, spacing: 10) { content }
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Theme.card))
            .shadow(color: .black.opacity(0.06), radius: 10, y: 4)
    }
}

/// A neutral app badge: our own colour and symbol, never the platform's logo.
/// Drawn in the tile style picked in Settings → Look (LookSettings.swift) unless `style` is given.
struct AppBadge: View {
    let platform: Platform
    var size: CGFloat
    var dimmed: Bool
    var style: IconStyle?
    @AppStorage(IconStyle.key) private var savedStyle = IconStyle.colour.rawValue

    init(platform: Platform, size: CGFloat = 54, dimmed: Bool = false, style: IconStyle? = nil) {
        self.platform = platform
        self.size = size
        self.dimmed = dimmed
        self.style = style
    }

    private var current: IconStyle { style ?? IconStyle(rawValue: savedStyle) ?? .colour }

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: size * 0.27, style: .continuous)
        ZStack {
            switch current {
            case .colour:
                shape.fill(platform.tint.gradient)
            case .light:
                shape.fill(Color.white)
                shape.fill(platform.tint).opacity(0.08)
                shape.stroke(platform.tint.opacity(0.35), lineWidth: max(1, size * 0.03))
            case .modern:
                shape.fill(LinearGradient(colors: [Color(white: 0.16), Color(white: 0.05)],
                                          startPoint: .top, endPoint: .bottom))
                shape.stroke(platform.tint.opacity(0.55), lineWidth: max(1, size * 0.025))
            }
            VStack(spacing: 0) {
                Image(systemName: platform.symbol)
                    .font(.system(size: size * 0.36, weight: .bold))
                    .shadow(color: current == .modern ? platform.tint.opacity(0.9) : .clear, radius: size * 0.08)
                Text(platform.initials)
                    .font(.system(size: size * 0.17, weight: .heavy, design: .rounded))
                    .opacity(current == .modern ? 0.75 : 1)
            }
            .foregroundStyle(current == .colour ? Color.white : platform.tint)
        }
        .frame(width: size, height: size)
        .shadow(color: current == .light ? Color.black.opacity(0.10) : .clear, radius: size * 0.06, y: size * 0.03)
        .saturation(dimmed ? 0 : 1)
        .opacity(dimmed ? 0.55 : 1)
    }
}

struct Pill: View {
    let text: String
    var color: Color = Theme.accent
    var body: some View {
        Text(text)
            .font(Theme.caps(11))
            .padding(.horizontal, 9).padding(.vertical, 4)
            .background(Capsule().fill(color.opacity(0.16)))
            .foregroundStyle(color)
    }
}

struct SectionLabel: View {
    let text: String
    var body: some View {
        Text(text.uppercased())
            .font(Theme.caps(12))
            .kerning(1.2)
            .foregroundStyle(Theme.muted)
    }
}

/// Slide-to-confirm control, used for "slide to turn on Hard Mode".
struct SlideToConfirm: View {
    let label: String
    var color: Color = Theme.bad
    let onDone: () -> Void
    @State private var offset: CGFloat = 0
    @State private var done = false
    @State private var feedback = UINotificationFeedbackGenerator()

    var body: some View {
        GeometryReader { geo in
            let knob: CGFloat = 58
            let maxX = max(1, geo.size.width - knob - 8)
            ZStack(alignment: .leading) {
                Capsule().fill(color.opacity(0.18))
                Text(done ? "Hard Mode is on" : label)
                    .font(Theme.head(16))
                    .foregroundStyle(color)
                    .frame(maxWidth: .infinity)
                    .opacity(done ? 1 : Double(1 - offset / maxX))
                Circle()
                    .fill(color)
                    .frame(width: knob, height: knob)
                    .overlay(Image(systemName: done ? "lock.fill" : "chevron.right.2")
                        .font(.system(size: 20, weight: .bold)).foregroundStyle(.white))
                    .offset(x: 4 + offset)
                    .gesture(DragGesture()
                        .onChanged { v in
                            if !done {
                                if offset == 0 { feedback.prepare() }
                                offset = min(max(0, v.translation.width), maxX)
                            }
                        }
                        .onEnded { _ in
                            if offset > maxX * 0.85 {
                                withAnimation(.spring) { offset = maxX; done = true }
                                feedback.notificationOccurred(.success)
                                onDone()
                            } else {
                                withAnimation(.spring) { offset = 0 }
                            }
                        })
            }
        }
        .frame(height: 66)
    }
}

/// A view that reports when the person is holding it with the given number of fingers.
struct MultiFingerHold: UIViewRepresentable {
    var fingers: Int
    var onChange: (Bool) -> Void

    func makeUIView(context: Context) -> UIView {
        let v = UIView()
        v.backgroundColor = .clear
        v.isMultipleTouchEnabled = true
        let g = UILongPressGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.handle(_:)))
        g.minimumPressDuration = 0.05
        g.numberOfTouchesRequired = fingers
        g.allowableMovement = 60
        v.addGestureRecognizer(g)
        return v
    }

    func updateUIView(_ uiView: UIView, context: Context) {
        context.coordinator.onChange = onChange
        (uiView.gestureRecognizers?.first as? UILongPressGestureRecognizer)?.numberOfTouchesRequired = fingers
    }

    func makeCoordinator() -> Coordinator { Coordinator(onChange: onChange) }

    final class Coordinator: NSObject {
        var onChange: (Bool) -> Void
        init(onChange: @escaping (Bool) -> Void) { self.onChange = onChange }
        @objc func handle(_ g: UILongPressGestureRecognizer) {
            switch g.state {
            case .began: onChange(true)
            case .ended, .cancelled, .failed: onChange(false)
            default: break
            }
        }
    }
}

/// "Hold with two fingers for N seconds" pad with a filling ring.
/// Driven by structured concurrency `.task(id: holding)` so it uses zero CPU when idle.
struct HoldPad: View {
    let seconds: Double
    var title: String = "Hold with two fingers"
    var color: Color = Theme.accent
    let onDone: () -> Void
    @State private var holding = false
    @State private var progress: Double = 0
    @State private var finished = false
    @State private var oneFinger = false

    var body: some View {
        VStack(spacing: 12) {
            ZStack {
                Circle().stroke(color.opacity(0.15), lineWidth: 14)
                Circle().trim(from: 0, to: progress)
                    .stroke(color, style: StrokeStyle(lineWidth: 14, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                VStack(spacing: 6) {
                    Image(systemName: finished ? "checkmark.seal.fill" : (oneFinger ? "hand.point.up.fill" : "hand.raised.fingers.spread.fill"))
                        .font(.system(size: 40))
                    Text(finished ? "Locked in" : (holding ? "Keep holding… \(Int(ceil(seconds * (1 - progress))))" : title))
                        .font(Theme.head(16))
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 20)
                }
                .foregroundStyle(color)
                MultiFingerHold(fingers: oneFinger ? 1 : 2) { down in
                    if !finished {
                        holding = down
                        if !down { withAnimation(.easeOut(duration: 0.2)) { progress = 0 } }
                    }
                }
            }
            .frame(width: 220, height: 220)
            Button(oneFinger ? "Use two fingers" : "Can't use two fingers? Use one") { oneFinger.toggle() }
                .buttonStyle(GhostButton())
        }
        .task(id: holding) {
            guard holding, !finished, seconds > 0 else { return }
            let feedback = UINotificationFeedbackGenerator()
            feedback.prepare()
            let start = Date()
            let initial = progress
            while !Task.isCancelled && holding && !finished {
                let elapsed = Date().timeIntervalSince(start)
                let nextProgress = min(1, initial + elapsed / seconds)
                progress = nextProgress
                if nextProgress >= 1 {
                    finished = true
                    holding = false
                    feedback.notificationOccurred(.success)
                    onDone()
                    return
                }
                try? await Task.sleep(nanoseconds: 33_000_000)
            }
        }
    }
}

enum ThemeDateFormatters {
    private static let dayKeyParser: DateFormatter = {
        let f = DateFormatter()
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        return f
    }()

    private static let narrowWeekdayFormatter: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "EEEEE"
        return f
    }()

    private static let shortTimeFormatter: DateFormatter = {
        let f = DateFormatter()
        f.dateStyle = .none
        f.timeStyle = .short
        return f
    }()

    static func narrowWeekday(forKey key: String) -> String {
        guard let d = dayKeyParser.date(from: key) else { return "·" }
        return narrowWeekdayFormatter.string(from: d)
    }

    static func timeString(minutesOfDay m: Int) -> String {
        var c = DateComponents()
        c.hour = ((m % 1440) + 1440) % 1440 / 60
        c.minute = ((m % 1440) + 1440) % 1440 % 60
        guard let d = Calendar.current.date(from: c) else {
            return String(format: "%02d:%02d", c.hour ?? 0, c.minute ?? 0)
        }
        return shortTimeFormatter.string(from: d)
    }
}

extension Int {
    var mmss: String { String(format: "%d:%02d", Swift.max(0, self) / 60, Swift.max(0, self) % 60) }
}

extension Date {
    var shortTime: String { formatted(date: .omitted, time: .shortened) }
}

func timeString(minutesOfDay m: Int) -> String {
    ThemeDateFormatters.timeString(minutesOfDay: m)
}
