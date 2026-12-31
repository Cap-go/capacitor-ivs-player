import XCTest
@testable import CapacitorIvsPlayerPlugin

#if canImport(CapgoNativeSurfaceCore)
import CapgoNativeSurfaceCore
#elseif canImport(CapgoCapacitorNativeSurface)
import CapgoCapacitorNativeSurface
#endif

final class IvsPlayerViewProviderTests: XCTestCase {
    #if canImport(CapgoNativeSurfaceCore) || canImport(CapgoCapacitorNativeSurface)
    func testViewTypeConstant() {
        let provider = IvsPlayerViewProvider()
        XCTAssertEqual(provider.viewType, "ivs-player")
    }

    @MainActor
    func testPlaybackCommandsReportUnmountedSurface() {
        let provider = IvsPlayerViewProvider()
        XCTAssertFalse(provider.play(surfaceId: "missing"))
        XCTAssertFalse(provider.pause(surfaceId: "missing"))
    }

    func testParseDefaultOptions() {
        let config = IvsPlayerSurfaceConfig.parse(options: [:])
        XCTAssertNil(config.url)
        XCTAssertTrue(config.autoPlay)
        XCTAssertFalse(config.muted)
        XCTAssertNil(config.volume)
        XCTAssertFalse(config.pip)
    }

    func testParseCustomOptionsAndClampsVolume() {
        let config = IvsPlayerSurfaceConfig.parse(options: [
            "url": " https://example.com/live/stream.m3u8 ",
            "autoPlay": "false",
            "muted": "true",
            "volume": "1.5",
            "pip": "1"
        ])
        XCTAssertEqual(config.url?.absoluteString, "https://example.com/live/stream.m3u8")
        XCTAssertFalse(config.autoPlay)
        XCTAssertTrue(config.muted)
        XCTAssertEqual(config.volume, 1.0)
        XCTAssertTrue(config.pip)

        let negativeVolume = IvsPlayerSurfaceConfig.parse(options: ["volume": "-0.5"])
        XCTAssertEqual(negativeVolume.volume, 0.0)

        let invalidVolume = IvsPlayerSurfaceConfig.parse(options: ["volume": "not-a-number"])
        XCTAssertNil(invalidVolume.volume)
    }
    #endif
}
