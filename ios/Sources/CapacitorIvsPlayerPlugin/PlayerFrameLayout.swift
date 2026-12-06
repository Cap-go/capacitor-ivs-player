import UIKit

/// The frame requested from JS. A `nil` field means "use the default", and the default is
/// derived from the container the player lives in, so it must be recomputed whenever that
/// container changes size (rotation, iPad split view, or a foldable switching screens).
struct PlayerFrameSpec: Equatable {
    var originX: CGFloat?
    var originY: CGFloat?
    var width: CGFloat?
    var height: CGFloat?

    /// True when at least one field follows the container, so a container resize must relayout.
    var followsContainer: Bool {
        return originX == nil || originY == nil || width == nil || height == nil
    }

    /// Resolves the frame against the container's current size and top safe-area inset.
    /// Defaults: x = 0, y = safe-area top, width = container width, height = 16:9 of the container width.
    func resolve(containerSize: CGSize, safeAreaTop: CGFloat) -> CGRect {
        let resolvedX = (originX ?? 0).rounded()
        let resolvedY = (originY ?? safeAreaTop).rounded()
        let resolvedWidth = (width ?? containerSize.width).rounded()
        let resolvedHeight = (height ?? containerSize.width * (9.0 / 16.0)).rounded()
        return CGRect(x: resolvedX, y: resolvedY, width: resolvedWidth, height: resolvedHeight)
    }
}

/// An invisible view that fills its superview and reports every size or safe-area change.
/// Used to relayout the player when the Capacitor view controller's view changes size,
/// for example when an iPhone Duo or other foldable moves between its cover and inner screens.
final class ContainerBoundsObserverView: UIView {
    var onChange: (() -> Void)?
    private var lastSize: CGSize = .zero
    private var lastSafeAreaInsets: UIEdgeInsets = .zero

    override init(frame: CGRect) {
        super.init(frame: frame)
        autoresizingMask = [.flexibleWidth, .flexibleHeight]
        isUserInteractionEnabled = false
        backgroundColor = .clear
        isAccessibilityElement = false
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        notifyIfChanged()
    }

    override func safeAreaInsetsDidChange() {
        super.safeAreaInsetsDidChange()
        notifyIfChanged()
    }

    private func notifyIfChanged() {
        guard bounds.size != lastSize || safeAreaInsets != lastSafeAreaInsets else {
            return
        }
        lastSize = bounds.size
        lastSafeAreaInsets = safeAreaInsets
        onChange?()
    }
}

extension CapacitorIvsPlayerPlugin {
    func applyPlayerFrame(in container: UIView) {
        let frame = frameSpec.resolve(containerSize: container.bounds.size, safeAreaTop: container.safeAreaInsets.top)
        self.playerView.playerLayer.zPosition = -1
        if self.playerView.frame != frame {
            self.playerView.frame = frame
        }
        print("CapacitorIVSPlayer _setFrame x:\(frame.origin.x) y:\(frame.origin.y) width:\(frame.width) height:\(frame.height) done")
    }

    /// Relayouts default-sized players when the container changes size or safe area
    /// (rotation, split view, or a foldable moving between its cover and inner screens).
    func observeContainerLayout(_ container: UIView) {
        if let observer = containerObserver, observer.superview === container {
            return
        }
        containerObserver?.removeFromSuperview()
        let observer = ContainerBoundsObserverView(frame: container.bounds)
        observer.onChange = { [weak self, weak container] in
            guard let self = self, let container = container, self.frameSpec.followsContainer else {
                return
            }
            self.applyPlayerFrame(in: container)
        }
        container.insertSubview(observer, at: 0)
        containerObserver = observer
    }
}
