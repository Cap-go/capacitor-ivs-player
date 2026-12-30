import AmazonIVSPlayer
import AVKit
import Foundation
import UIKit

#if canImport(CapgoNativeSurfaceCore)
import CapgoNativeSurfaceCore
#elseif canImport(CapgoCapacitorNativeSurface)
import CapgoCapacitorNativeSurface
#endif

#if canImport(CapgoNativeSurfaceCore) || canImport(CapgoCapacitorNativeSurface)

struct IvsPlayerSurfaceConfig: Equatable {
    let url: URL?
    let autoPlay: Bool
    let muted: Bool
    let volume: Float?
    let pip: Bool

    static func parse(options: [String: String]) -> IvsPlayerSurfaceConfig {
        let trimmedUrl = options["url"]?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let parsedUrl = trimmedUrl.isEmpty ? nil : URL(string: trimmedUrl)
        let autoPlay = parseBool(options["autoPlay"], defaultValue: true)
        let muted = parseBool(options["muted"], defaultValue: false)
        let pip = parseBool(options["pip"], defaultValue: false)

        var volume: Float?
        if let rawVolume = options["volume"]?.trimmingCharacters(in: .whitespacesAndNewlines),
           let parsed = Float(rawVolume),
           parsed.isFinite {
            volume = min(1.0, max(0.0, parsed))
        }

        return IvsPlayerSurfaceConfig(
            url: parsedUrl,
            autoPlay: autoPlay,
            muted: muted,
            volume: volume,
            pip: pip
        )
    }

    private static func parseBool(_ value: String?, defaultValue: Bool) -> Bool {
        guard let trimmed = value?.trimmingCharacters(in: .whitespacesAndNewlines).lowercased(),
              !trimmed.isEmpty else {
            return defaultValue
        }
        if trimmed == "true" || trimmed == "1" {
            return true
        }
        if trimmed == "false" || trimmed == "0" {
            return false
        }
        return defaultValue
    }
}

/// Mode B (`NativeViewProvider`) host for Amazon IVS `IVSPlayerView` instances.
///
/// Embeds a genuine `IVSPlayerView` inside the native view hierarchy (same-layer inside a
/// scroll container, or overlay/underlay) via `@capgo/capacitor-native-surface`, avoiding
/// the `toBack` transparent-WebView hack while preserving native IVS decoding and PiP.
final class IvsPlayerViewProvider: NSObject, NativeViewProvider {
    static let providerViewType = "ivs-player"

    let viewType: String = IvsPlayerViewProvider.providerViewType

    private final class SurfacePlayerSession: NSObject, IVSPlayer.Delegate {
        let player: IVSPlayer
        let playerView: IVSPlayerView
        let onError: (Error) -> Void
        var playWhenReady: Bool
        var pipController: Any?

        init(
            player: IVSPlayer,
            playerView: IVSPlayerView,
            playWhenReady: Bool,
            onError: @escaping (Error) -> Void
        ) {
            self.player = player
            self.playerView = playerView
            self.playWhenReady = playWhenReady
            self.onError = onError
            super.init()
        }

        func player(_ player: IVSPlayer, didChangeState state: IVSPlayer.State) {
            if state == .ready && playWhenReady {
                player.play()
            }
        }

        func player(_ player: IVSPlayer, didFailWithError error: Error) {
            onError(error)
        }
    }

    @MainActor
    private var sessionsBySurfaceId: [String: SurfacePlayerSession] = [:]

    private let onError: (_ surfaceId: String, _ error: Error) -> Void

    init(onError: @escaping (_ surfaceId: String, _ error: Error) -> Void = { _, _ in }) {
        self.onError = onError
        super.init()
    }

    /// Start playback now, or as soon as the stream is ready. Returns false when the surface is not mounted.
    @MainActor
    func play(surfaceId: String) -> Bool {
        guard let session = sessionsBySurfaceId[surfaceId] else { return false }
        session.playWhenReady = true
        session.player.play()
        return true
    }

    /// Pause playback and cancel a pending autoplay. Returns false when the surface is not mounted.
    @MainActor
    func pause(surfaceId: String) -> Bool {
        guard let session = sessionsBySurfaceId[surfaceId] else { return false }
        session.playWhenReady = false
        session.player.pause()
        return true
    }

    @MainActor
    func createView(surfaceId: String, options: [String: String]) -> UIView {
        if let existing = sessionsBySurfaceId.removeValue(forKey: surfaceId) {
            cleanup(session: existing)
        }

        let config = IvsPlayerSurfaceConfig.parse(options: options)

        let player = IVSPlayer()
        player.muted = config.muted
        if let volume = config.volume {
            player.volume = volume
        }

        let playerView = IVSPlayerView()
        playerView.backgroundColor = .black
        playerView.videoGravity = .resizeAspect
        playerView.player = player

        let session = SurfacePlayerSession(
            player: player,
            playerView: playerView,
            playWhenReady: config.autoPlay,
            onError: { [onError] error in onError(surfaceId, error) }
        )
        player.delegate = session

        if config.pip,
           #available(iOS 15, *),
           AVPictureInPictureController.isPictureInPictureSupported(),
           let pipController = AVPictureInPictureController(ivsPlayerLayer: playerView.playerLayer) {
            pipController.canStartPictureInPictureAutomaticallyFromInline = true
            session.pipController = pipController
        }

        sessionsBySurfaceId[surfaceId] = session

        if let url = config.url {
            player.load(url)
        }

        return playerView
    }

    @MainActor
    func destroyView(surfaceId: String, view: UIView) {
        if let session = sessionsBySurfaceId.removeValue(forKey: surfaceId) {
            cleanup(session: session)
        }
        view.subviews.forEach { $0.removeFromSuperview() }
    }

    /// Release every mounted player, for when the owning plugin goes away without surfaces being unmounted.
    @MainActor
    func destroyAllViews() {
        let sessions = Array(sessionsBySurfaceId.values)
        sessionsBySurfaceId.removeAll()
        sessions.forEach { cleanup(session: $0) }
    }

    @MainActor
    private func cleanup(session: SurfacePlayerSession) {
        if #available(iOS 15, *),
           let pipController = session.pipController as? AVPictureInPictureController,
           pipController.isPictureInPictureActive {
            pipController.stopPictureInPicture()
        }
        session.pipController = nil
        session.player.pause()
        session.player.load(nil)
        session.player.delegate = nil
        session.playerView.player = nil
        session.playerView.removeFromSuperview()
    }
}

#endif
