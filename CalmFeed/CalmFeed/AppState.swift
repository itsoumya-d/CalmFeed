import SwiftUI
import Combine

struct AlertItem: Identifiable {
    let id = UUID()
    let title: String
    let message: String
}

enum SleepPhase { case none, windDown, asleep, morning }

/// The one object that holds and saves everything. Timers, limits and locks all run here.
final class AppState: ObservableObject {
    static let saveKey = "calmfeed.store.v1"

    // Default protection parameters.
    static let hardModeBreaks = 2
    static let hardModeBreakMinutes = 5
    static let earliestWake = 6 * 60
    static let safetyCutoff = 11 * 60
    static let raiseWaitSeconds = 60
    static let minWindowMinutes = 15
    static let dailyGoalMinutes = 42
    static let nagHours = [1, 6, 12, 24]
    static let raiseSentence = "I am choosing to spend more of my day scrolling."

    private static let encoder = JSONEncoder()
    private static let decoder = JSONDecoder()
    private static let saveQueue = DispatchQueue(label: "app.craftanything.calmfeed.save", qos: .utility)

    @Published var store: Store
    @Published var now = Date()
    @Published var alert: AlertItem?
    @Published var activeFeed: Platform?
    @Published var shieldedApp: Platform?

    private var timer: AnyCancellable?
    private var saveCancellable: AnyCancellable?
    private var lastProtectTick = Date()
    private var lastPublishedMinute = -1
    private var liveTickCount = 0

    init() {
        if let data = UserDefaults.standard.data(forKey: Self.saveKey),
           let s = try? Self.decoder.decode(Store.self, from: data) {
            store = s
        } else {
            store = Store()
        }
        if (store.inviteCode ?? "").isEmpty {
            store.inviteCode = Self.makeCode()
        }
        #if DEBUG
        let args = ProcessInfo.processInfo.arguments
        if args.contains("--fresh") { store = Store(); store.inviteCode = Self.makeCode() }
        if args.contains("--skip-setup") { store.onboarded = true }
        if args.contains("--tour") { store.onboarded = true; store.tutorialStep = 1 }
        if let i = args.firstIndex(of: "--step"), i + 1 < args.count, let n = Int(args[i + 1]) {
            store.onboarded = false; store.onboardingStep = n
        }
        #endif
        rollDay()
        lastPublishedMinute = Self.minuteOfDay(for: now)

        saveCancellable = $store
            .dropFirst()
            .removeDuplicates()
            .debounce(for: .milliseconds(300), scheduler: Self.saveQueue)
            .sink { snapshot in
                Self.persist(snapshot)
                NotificationService.shared.syncSchedules(for: snapshot)
            }

        timer = Timer.publish(every: 1, on: .main, in: .common).autoconnect()
            .sink { [weak self] d in self?.tick(d) }
    }

    deinit {
        timer?.cancel()
        saveCancellable?.cancel()
    }

    private static func persist(_ snapshot: Store) {
        if let data = try? encoder.encode(snapshot) {
            UserDefaults.standard.set(data, forKey: saveKey)
        }
    }

    /// Immediately writes the current store to UserDefaults (used on backgrounding and major state resets).
    func saveNow() {
        let snapshot = store
        Self.saveQueue.async {
            Self.persist(snapshot)
        }
    }

    /// Reconciles clock and protected time immediately when returning to the foreground.
    func refreshOnForeground() {
        tick(Date(), forcePublish: true)
    }

    func beginLiveTick() { liveTickCount += 1 }
    func endLiveTick() { liveTickCount = max(0, liveTickCount - 1) }

    // MARK: Clock

    static func key(for d: Date) -> String {
        let c = Calendar.current.dateComponents([.year, .month, .day], from: d)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0)
    }

    private static func minuteOfDay(for d: Date) -> Int {
        let c = Calendar.current.dateComponents([.hour, .minute], from: d)
        return (c.hour ?? 0) * 60 + (c.minute ?? 0)
    }

    var minuteOfDay: Int { Self.minuteOfDay(for: now) }

    private var needsSecondTick: Bool {
        activeFeed != nil || focusActive || postModeActive || liveTickCount > 0
    }

    private func tick(_ d: Date, forcePublish: Bool = false) {
        let currentMinute = Self.minuteOfDay(for: d)
        let shouldPublishNow = forcePublish || needsSecondTick || currentMinute != lastPublishedMinute
        if shouldPublishNow {
            now = d
            lastPublishedMinute = currentMinute
        }

        rollDay(at: d)
        if let until = store.postModeUntil, d >= until {
            now = d
            endPostMode(timeUp: true)
        }
        if let f = store.focusUntil, d >= f {
            now = d
            store.focusUntil = nil; store.focusStart = nil
            note("Focus done", "Nice work. Your focus session is over.")
            alert = AlertItem(title: "Focus done", message: "You stayed with it. Your apps are back to normal.")
        }
        if let dt = store.downtimeUntil, d >= dt {
            now = d
            store.downtimeUntil = nil
            note("Downtime over", "Downtime has ended.")
        }
        if let feed = activeFeed, !feedBlocked(feed) {
            store.usedSeconds[feed.rawValue, default: 0] += 1
            if let lim = store.limits[feed.rawValue], usedSeconds(feed) >= lim * 60 {
                alert = AlertItem(title: "That's today's time", message: "You've used your \(lim) minutes for \(feed.name). It resets at midnight.")
            }
        }
        checkNags(at: d)
        if d.timeIntervalSince(lastProtectTick) >= 15 { addProtected(at: d) }
    }

    private func addProtected(at d: Date) {
        let gap = Int(d.timeIntervalSince(lastProtectTick))
        lastProtectTick = d
        if store.shieldOn && gap > 0 { store.protectedSeconds += min(gap, 3600) }
    }

    private func rollDay(at d: Date = Date()) {
        let today = Self.key(for: d)
        if store.dayKey.isEmpty { store.dayKey = today; return }
        guard store.dayKey != today else { return }
        if store.onboarded {
            store.history.append(DayRecord(day: store.dayKey, score: lockedInPercent,
                                           minutes: usedTodayMinutes,
                                           protectedMinutes: store.protectedSeconds / 60))
            if store.history.count > 400 { store.history.removeFirst(store.history.count - 400) }
        }
        store.dayKey = today
        store.deductions = []
        store.usedSeconds = [:]
        store.postModesToday = 0
        store.dayStartedAt = nil
    }

    // MARK: Score

    var pointsLost: Int { store.deductions.reduce(0) { $0 + $1.points } }
    var lockedInPercent: Int { max(0, 100 - pointsLost) }

    func deduct(_ reason: String, _ points: Int) {
        store.deductions.insert(Deduction(reason: reason, points: points), at: 0)
    }

    func note(_ title: String, _ body: String) {
        store.inbox.insert(InboxNote(title: title, body: body), at: 0)
        if store.inbox.count > 60 { store.inbox.removeLast(store.inbox.count - 60) }
    }

    var lockedDays: Int { store.history.reduce(0) { $0 + ($1.score >= 90 ? 1 : 0) } }
    var protectedMinutes: Int { store.protectedSeconds / 60 }

    func progress(for b: BadgeDef) -> Int {
        switch b.kind {
        case .setup: return store.onboarded ? 1 : 0
        case .lockedDays: return lockedDays
        case .protectedMinutes: return protectedMinutes
        case .friends: return store.friendsJoined
        }
    }
    func earned(_ b: BadgeDef) -> Bool { progress(for: b) >= b.goal }
    var earnedCount: Int { BadgeDef.all.reduce(0) { $0 + (earned($1) ? 1 : 0) } }

    /// Minutes kept back since setup, against the hours a day given during setup.
    var reclaimedMinutes: Int {
        let hours = now.timeIntervalSince(store.setupDate) / 3600
        let baseline = hours * (store.hoursPerDay / 24) * 60
        let used = Double(store.history.reduce(0) { $0 + $1.minutes } + usedTodayMinutes)
        return max(0, Int(baseline - used))
    }

    var last7: [DayRecord] {
        let byDay = Dictionary(store.history.map { ($0.day, $0) }, uniquingKeysWith: { _, latest in latest })
        var out: [DayRecord] = []
        out.reserveCapacity(7)
        for back in (1...6).reversed() {
            let d = Calendar.current.date(byAdding: .day, value: -back, to: now) ?? now
            let k = Self.key(for: d)
            out.append(byDay[k] ?? DayRecord(day: k, score: -1, minutes: 0, protectedMinutes: 0))
        }
        out.append(DayRecord(day: store.dayKey, score: lockedInPercent, minutes: usedTodayMinutes, protectedMinutes: protectedMinutes))
        return out
    }

    var yesterday: DayRecord? {
        let k = Self.key(for: Calendar.current.date(byAdding: .day, value: -1, to: now) ?? now)
        return store.history.last { $0.day == k }
    }

    // MARK: Usage and limits

    func usedSeconds(_ p: Platform) -> Int { store.usedSeconds[p.rawValue] ?? 0 }
    var usedTodayMinutes: Int { store.usedSeconds.values.reduce(0, +) / 60 }

    func limit(_ p: Platform) -> Int? { store.limits[p.rawValue] }
    func leftSeconds(_ p: Platform) -> Int? {
        guard let l = limit(p) else { return nil }
        return max(0, l * 60 - usedSeconds(p))
    }

    func setLimit(_ p: Platform, minutes: Int?) {
        let old = limit(p)
        if let m = minutes, let o = old, m > o { deduct("Raised \(p.name) limit", 5) }
        if minutes == nil, old != nil { deduct("Removed \(p.name) limit", 10) }
        store.limits[p.rawValue] = minutes
    }

    // MARK: Locks

    var focusActive: Bool { (store.focusUntil ?? .distantPast) > now }
    var downtimeActive: Bool { (store.downtimeUntil ?? .distantPast) > now }
    var postModeActive: Bool { (store.postModeUntil ?? .distantPast) > now }
    var postModeLeft: Int { Int((store.postModeUntil ?? now).timeIntervalSince(now)) }
    var postModesLeft: Int { max(0, Self.hardModeBreaks - store.postModesToday) }

    var sleepPhase: SleepPhase {
        guard store.sleepEnabled else { return .none }
        let m = minuteOfDay
        let bed = ((store.bedtime % 1440) + 1440) % 1440
        let wake = ((store.wake % 1440) + 1440) % 1440
        let windStart = (bed - store.windDown + 1440) % 1440
        func inRange(_ a: Int, _ b: Int) -> Bool { a <= b ? (m >= a && m < b) : (m >= a || m < b) }
        let startedToday = store.dayStartedAt.map { Calendar.current.isDate($0, inSameDayAs: now) } ?? false
        // Morning: from wake (or "Start my day") for the morning-lock length, never past 11:00.
        if m < Self.safetyCutoff && (bed <= wake || m < bed) {
            if let s = store.dayStartedAt, startedToday {
                if now < s.addingTimeInterval(Double(store.morningLock * 60)) { return .morning }
            } else if inRange(wake, min(wake + store.morningLock, Self.safetyCutoff)) {
                return .morning
            }
        }
        if inRange(bed, wake) && !(startedToday && m < wake) { return .asleep }
        if inRange(windStart, bed) && store.windDownSkippedDay != store.dayKey { return .windDown }
        return .none
    }

    func startMyDay() {
        guard minuteOfDay >= Self.earliestWake else {
            alert = AlertItem(title: "Too early", message: "You can start your day from \(timeString(minutesOfDay: Self.earliestWake)).")
            return
        }
        store.dayStartedAt = now
        note("Good morning", "Your morning calm runs for \(store.morningLock) minutes.")
    }

    var globalLockReason: String? {
        if focusActive { return "Focus session" }
        if downtimeActive { return "Downtime" }
        switch sleepPhase {
        case .asleep: return "Sleep mode"
        case .morning: return "Morning calm"
        case .windDown: return "Winding down"
        case .none: return nil
        }
    }

    func isShielded(_ p: Platform) -> Bool {
        if postModeActive && store.postModeApp == p { return false }
        if store.jailed.contains(p) { return true }
        if globalLockReason != nil { return true }
        return store.shieldOn && !store.unshielded.contains(p)
    }

    /// Why the clean feed can't open right now, or nil.
    func feedBlockReason(_ p: Platform) -> String? {
        if store.jailed.contains(p) { return "\(p.name) is in App jail" }
        if let r = globalLockReason { return r }
        if let left = leftSeconds(p), left == 0 { return "No time left today" }
        return nil
    }
    func feedBlocked(_ p: Platform) -> Bool { feedBlockReason(p) != nil }

    func toggleJail(_ p: Platform) {
        if store.jailed.contains(p) {
            if store.hardMode { blockedByHardMode(); return }
            store.jailed.removeAll { $0 == p }
            deduct("Let \(p.name) out of jail", 3)
        } else {
            store.jailed.append(p)
        }
    }

    func setShield(_ on: Bool) {
        if !on && store.hardMode { blockedByHardMode(); return }
        store.shieldOn = on
        if on {
            store.unblockedSince = nil; store.nagsShown = []
        } else {
            store.unblockedSince = now; store.nagsShown = []
            deduct("Unblocked all apps", 10)
        }
    }

    private func checkNags(at d: Date = Date()) {
        guard let since = store.unblockedSince, !store.shieldOn, store.notifyNags else { return }
        let hours = Int(d.timeIntervalSince(since) / 3600)
        for h in Self.nagHours where hours >= h && !store.nagsShown.contains(h) {
            store.nagsShown.append(h)
            let text: String
            switch h {
            case 1: text = "Your apps have been open for an hour. Lock them again?"
            case 6: text = "Six hours unprotected. The feeds are winning today."
            case 12: text = "Half a day without your shield. One tap brings it back."
            default: text = "A full day unblocked. Ready to start fresh?"
            }
            note("Still unblocked", text)
        }
    }

    func blockedByHardMode() {
        alert = AlertItem(title: "Hard Mode is on", message: "You can't loosen your settings while Hard Mode is on. Turn it off in Settings first.")
    }

    // MARK: Post Mode

    func startPostMode(_ p: Platform, minutes: Int) {
        if store.jailed.contains(p) {
            alert = AlertItem(title: "In App jail", message: "Let \(p.name) out of jail first."); return
        }
        var mins = minutes
        if store.hardMode {
            guard postModesLeft > 0 else {
                alert = AlertItem(title: "No breaks left", message: "Hard Mode allows \(Self.hardModeBreaks) Post Modes a day. They reset at midnight.")
                return
            }
            mins = Self.hardModeBreakMinutes
        }
        store.postModesToday += 1
        store.postModeApp = p
        store.postModeUntil = now.addingTimeInterval(Double(mins * 60))
        deduct("Post Mode on \(p.name)", 2)
    }

    func endPostMode(timeUp: Bool = false) {
        guard let p = store.postModeApp else { store.postModeUntil = nil; return }
        store.postModeApp = nil
        store.postModeUntil = nil
        if timeUp {
            note("Time's up", "\(p.name) is locked again. Hope the post went well.")
            alert = AlertItem(title: "Time's up", message: "\(p.name) is locked again.")
        }
    }

    // MARK: Focus and downtime

    func startFocus(_ minutes: Int) {
        let m = min(120, max(15, minutes))
        store.focusMinutes = m
        store.focusStart = now
        store.focusUntil = now.addingTimeInterval(Double(m * 60))
    }

    func endFocusEarly() {
        if store.hardMode { blockedByHardMode(); return }
        store.focusUntil = nil; store.focusStart = nil
        deduct("Ended focus early", 5)
    }

    func startDowntime(until minuteOfDay: Int) {
        var c = Calendar.current.dateComponents([.year, .month, .day], from: now)
        c.hour = minuteOfDay / 60; c.minute = minuteOfDay % 60
        var d = Calendar.current.date(from: c) ?? now
        if d <= now { d = Calendar.current.date(byAdding: .day, value: 1, to: d) ?? d }
        store.downtimeUntil = d
    }

    func endDowntime() {
        if store.hardMode { blockedByHardMode(); return }
        store.downtimeUntil = nil
        deduct("Ended downtime early", 3)
    }

    // MARK: Feed settings

    func isOn(_ p: Platform, _ t: FeedToggle) -> Bool {
        if let list = store.feedOn[p.rawValue] { return list.contains(t.rawValue) }
        return FeedToggle.defaults.contains(t)
    }

    func setToggle(_ p: Platform, _ t: FeedToggle, _ on: Bool) {
        if !on && store.hardMode { blockedByHardMode(); return }
        var list = store.feedOn[p.rawValue] ?? Platform.defaultToggleRawValues[p] ?? []
        list.removeAll { $0 == t.rawValue }
        if on { list.append(t.rawValue) }
        store.feedOn[p.rawValue] = list
    }

    // MARK: Setup and reset

    func finishSetup() {
        store.setupDate = now
        store.onboarded = true
        store.onboardingStep = 0
        store.tutorialStep = 1
        lastProtectTick = now
        if store.audience == .family && store.children.isEmpty {
            store.children = (0..<store.childrenCount).map { i in
                Child(name: "Child \(i + 1)", code: Self.makeCode())
            }
        }
        note("Welcome to CalmFeed", "Your shield is on. Tap an app on Home to try it out.")
        saveNow()
    }

    /// "Set up again": runs setup once more, keeps badges and history, ends Post Mode.
    func setUpAgain() {
        endPostMode()
        store.onboarded = false
        store.onboardingStep = 0
        store.signatureDone = false
        saveNow()
    }

    func syncProEntitlement(_ active: Bool) {
        if store.isPro != active {
            store.isPro = active
        }
    }

    var activeInviteCode: String {
        if let code = store.inviteCode, !code.isEmpty { return code }
        let fresh = Self.makeCode()
        store.inviteCode = fresh
        return fresh
    }

    /// Validates and records a 6-character friend invite code locally.
    @discardableResult
    func redeemReferralCode(_ raw: String) -> Bool {
        let code = raw.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        guard code.count == 6, code.allSatisfy({ $0.isASCII && ($0.isLetter || $0.isNumber) }) else {
            alert = AlertItem(title: "Invalid code", message: "Enter a 6-character invite code from a friend.")
            return false
        }
        if code == activeInviteCode {
            alert = AlertItem(title: "That's your own code", message: "Share your code with a friend, or enter theirs here.")
            return false
        }
        var used = store.redeemedReferralCodes ?? []
        if used.contains(code) {
            alert = AlertItem(title: "Already redeemed", message: "Code \(code) has already been recorded.")
            return false
        }
        used.append(code)
        store.redeemedReferralCodes = used
        store.friendsJoined += 1
        note("Friend connected", "Recorded invite code \(code). Friends connected: \(store.friendsJoined).")
        alert = AlertItem(title: "Friend added", message: "Invite code \(code) has been recorded toward your friend badges.")
        return true
    }

    func clearAll() {
        store = Store()
        store.dayKey = Self.key(for: now)
        store.inviteCode = Self.makeCode()
        NotificationService.shared.cancelAll()
        saveNow()
    }

    /// Two-finger hold in Settings: turns protection off.
    func deactivate() {
        store.hardMode = false
        store.shieldOn = false
        store.unblockedSince = now
        store.sleepEnabled = false
        store.focusUntil = nil
        store.downtimeUntil = nil
        deduct("Turned CalmFeed off", 20)
        NotificationService.shared.syncSchedules(for: store)
        saveNow()
    }

    static func makeCode() -> String {
        let chars = Array("ABCDEFGHJKLMNPQRSTUVWXYZ23456789")
        return String((0..<6).map { _ in chars.randomElement()! })
    }
}
