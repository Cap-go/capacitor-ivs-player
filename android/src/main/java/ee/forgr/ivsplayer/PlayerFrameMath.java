package ee.forgr.ivsplayer;

/**
 * Pure frame math for the player view, in pixels. Kept free of Android types so it can be unit
 * tested, and so every caller sizes the player from the CURRENT container size: on foldables the
 * container changes when the device folds or unfolds, without the activity being recreated.
 */
final class PlayerFrameMath {

    /** Margin between the in-app floating player and the container edges. */
    static final int FLOATING_MARGIN_PX = 30;

    private PlayerFrameMath() {}

    /** Height of a 16:9 frame of the given width. */
    static int height16by9(int width) {
        return (int) ((width * 9.0) / 16.0);
    }

    /**
     * Keeps a frame origin inside the container on one axis. A frame larger than the container is
     * pinned to the start edge.
     */
    static int clampOrigin(int origin, int frameSize, int containerSize) {
        return Math.max(0, Math.min(origin, containerSize - frameSize));
    }

    /**
     * The in-app floating (mini) player: half the container width, 16:9, in the bottom-end corner.
     *
     * @return {x, y, width, height}
     */
    static int[] floatingFrame(int containerWidth, int containerHeight) {
        int width = containerWidth / 2;
        int height = height16by9(width);
        int x = clampOrigin(containerWidth - width - FLOATING_MARGIN_PX, width, containerWidth);
        int y = clampOrigin(containerHeight - height - FLOATING_MARGIN_PX, height, containerHeight);
        return new int[] { x, y, width, height };
    }

    /**
     * Resolves a frame request where {@code null} values follow the container: width defaults to the
     * container width, height to 16:9 of the container width, x and y to 0.
     *
     * @return {x, y, width, height}
     */
    static int[] resolveFrame(Integer x, Integer y, Integer width, Integer height, int containerWidth) {
        return new int[] {
            x != null ? x : 0,
            y != null ? y : 0,
            width != null ? width : containerWidth,
            height != null ? height : height16by9(containerWidth)
        };
    }
}
