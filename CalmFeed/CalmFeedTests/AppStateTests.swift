import XCTest
@testable import CalmFeed

@MainActor
final class AppStateTests: XCTestCase {

    func testPrimaryGoalFallbackOrder() {
        var store = Store()
        store.goals = ["Sleep better"]
        store.customGoal = "Write a book"
        XCTAssertEqual(store.primaryGoal, "Sleep better")

        store.goals = []
        store.customGoal = "  Write a book  "
        XCTAssertEqual(store.primaryGoal, "Write a book")

        store.customGoal = "   "
        XCTAssertEqual(store.primaryGoal, "what matters")
    }

    func testAllPlatformsExposeHttpsWebURLsAndAllowlists() {
        for platform in Platform.allCases {
            for tab in 0...2 {
                let url = platform.webURL(tab: tab)
                XCTAssertEqual(url.scheme, "https", "Expected HTTPS URL for \(platform.rawValue) tab \(tab)")
            }
            XCTAssertFalse(platform.allowedHosts.isEmpty, "Expected allowedHosts for \(platform.rawValue)")
        }
    }

    func testReferralCodeRedemptionValidation() {
        let state = AppState()
        state.clearAll()
        let ownCode = state.activeInviteCode
        XCTAssertEqual(ownCode.count, 6)

        XCTAssertFalse(state.redeemReferralCode(ownCode))
        XCTAssertFalse(state.redeemReferralCode("123"))
        XCTAssertFalse(state.redeemReferralCode("AB!234"))

        let friendCode = ownCode == "WXY789" ? "PQR456" : "WXY789"
        XCTAssertTrue(state.redeemReferralCode(friendCode.lowercased()))
        XCTAssertEqual(state.store.friendsJoined, 1)
        XCTAssertFalse(state.redeemReferralCode(friendCode))
        XCTAssertEqual(state.store.friendsJoined, 1)
    }

    func testHardModeShieldAndPostModeLimit() {
        let state = AppState()
        state.clearAll()
        state.store.onboarded = true
        state.store.hardMode = true
        state.store.shieldOn = true

        state.setShield(false)
        XCTAssertTrue(state.store.shieldOn)
        XCTAssertNotNil(state.alert)

        state.startPostMode(for: .instagram, minutes: 10)
        XCTAssertEqual(state.store.postModesToday, 1)
        state.endPostMode()

        state.startPostMode(for: .instagram, minutes: 10)
        XCTAssertEqual(state.store.postModesToday, 2)
        state.endPostMode()

        state.alert = nil
        state.startPostMode(for: .instagram, minutes: 10)
        XCTAssertEqual(state.store.postModesToday, 2)
        XCTAssertNil(state.store.postModeApp)
        XCTAssertNotNil(state.alert)
    }

    func testProEntitlementSync() {
        let state = AppState()
        state.clearAll()
        XCTAssertFalse(state.store.isPro)
        state.syncProEntitlement(true)
        XCTAssertTrue(state.store.isPro)
        state.syncProEntitlement(false)
        XCTAssertFalse(state.store.isPro)
    }
}
