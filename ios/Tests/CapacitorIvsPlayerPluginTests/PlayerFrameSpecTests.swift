import XCTest
@testable import CapacitorIvsPlayerPlugin

final class PlayerFrameSpecTests: XCTestCase {
    // iPhone Duo panels (points): cover screen and inner screen.
    private let coverSize = CGSize(width: 466, height: 678)
    private let innerSize = CGSize(width: 951, height: 669)

    func testDefaultFrameFollowsContainerWidthWith16By9Height() {
        let spec = PlayerFrameSpec()
        XCTAssertTrue(spec.followsContainer)
        XCTAssertEqual(spec.resolve(containerSize: coverSize, safeAreaTop: 0), CGRect(x: 0, y: 0, width: 466, height: 262))
        XCTAssertEqual(spec.resolve(containerSize: innerSize, safeAreaTop: 0), CGRect(x: 0, y: 0, width: 951, height: 535))
    }

    func testDefaultYUsesSafeAreaTop() {
        let spec = PlayerFrameSpec()
        XCTAssertEqual(spec.resolve(containerSize: coverSize, safeAreaTop: 47).origin.y, 47)
    }

    func testExplicitFrameIgnoresContainer() {
        let spec = PlayerFrameSpec(originX: 10.4, originY: 20.6, width: 300, height: 200)
        XCTAssertFalse(spec.followsContainer)
        let expected = CGRect(x: 10, y: 21, width: 300, height: 200)
        XCTAssertEqual(spec.resolve(containerSize: coverSize, safeAreaTop: 47), expected)
        XCTAssertEqual(spec.resolve(containerSize: innerSize, safeAreaTop: 0), expected)
    }

    func testPartialFrameStillFollowsContainer() {
        let spec = PlayerFrameSpec(originX: 0, originY: 100, width: nil, height: nil)
        XCTAssertTrue(spec.followsContainer)
        XCTAssertEqual(spec.resolve(containerSize: innerSize, safeAreaTop: 0).width, 951)
    }
}
