package ee.forgr.ivsplayer;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PlayerFrameMathTest {

    // Pixel 9 Pro Fold windows, in pixels: cover screen and inner screen.
    private static final int COVER_W = 1080;
    private static final int COVER_H = 2424;
    private static final int INNER_W = 2076;
    private static final int INNER_H = 2152;

    @Test
    public void height16by9() {
        assertEquals(607, PlayerFrameMath.height16by9(COVER_W));
        assertEquals(1167, PlayerFrameMath.height16by9(INNER_W));
    }

    @Test
    public void defaultFrameFollowsTheContainer() {
        assertArrayEquals(new int[] { 0, 0, COVER_W, 607 }, PlayerFrameMath.resolveFrame(null, null, null, null, COVER_W));
        assertArrayEquals(new int[] { 0, 0, INNER_W, 1167 }, PlayerFrameMath.resolveFrame(null, null, null, null, INNER_W));
    }

    @Test
    public void explicitFrameIsKept() {
        assertArrayEquals(new int[] { 10, 20, 300, 200 }, PlayerFrameMath.resolveFrame(10, 20, 300, 200, INNER_W));
    }

    @Test
    public void floatingFrameIsRecomputedForEachScreen() {
        assertArrayEquals(new int[] { 510, 2091, 540, 303 }, PlayerFrameMath.floatingFrame(COVER_W, COVER_H));
        assertArrayEquals(new int[] { 1008, 1539, 1038, 583 }, PlayerFrameMath.floatingFrame(INNER_W, INNER_H));
    }

    @Test
    public void floatingFrameFromTheInnerScreenWouldOverflowTheCoverScreen() {
        // Regression: the inner-screen mini player ends at x = 2046, far outside the 1080 px cover screen.
        int[] inner = PlayerFrameMath.floatingFrame(INNER_W, INNER_H);
        assertTrue(inner[0] + inner[2] > COVER_W);
        // Clamping alone would keep a 1038 px wide "mini" player on a 1080 px screen; it must be recomputed.
        assertEquals(42, PlayerFrameMath.clampOrigin(inner[0], inner[2], COVER_W));
        assertEquals(540, PlayerFrameMath.floatingFrame(COVER_W, COVER_H)[2]);
    }

    @Test
    public void clampOriginKeepsTheFrameInside() {
        assertEquals(0, PlayerFrameMath.clampOrigin(-50, 100, 1000));
        assertEquals(900, PlayerFrameMath.clampOrigin(950, 100, 1000));
        assertEquals(400, PlayerFrameMath.clampOrigin(400, 100, 1000));
        assertEquals(0, PlayerFrameMath.clampOrigin(400, 1200, 1000));
    }
}
