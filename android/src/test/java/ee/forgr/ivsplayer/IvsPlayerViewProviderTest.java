package ee.forgr.ivsplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class IvsPlayerViewProviderTest {

    @Test
    public void viewTypeMatchesIvsPlayer() {
        IvsPlayerViewProvider provider = new IvsPlayerViewProvider((surfaceId, message, code) -> {});
        assertEquals("ivs-player", provider.getViewType());
    }

    @Test
    public void playbackCommandsReportUnmountedSurface() {
        IvsPlayerViewProvider provider = new IvsPlayerViewProvider((surfaceId, message, code) -> {});
        assertFalse(provider.play("missing"));
        assertFalse(provider.pause("missing"));
    }

    @Test
    public void parseOptionsDefaults() {
        IvsPlayerViewProvider.SurfaceOptions options = IvsPlayerViewProvider.parseOptions(Collections.emptyMap());
        assertNull(options.url);
        assertTrue(options.autoPlay);
        assertFalse(options.muted);
        assertNull(options.volume);
    }

    @Test
    public void parseOptionsCustomAndVolumeClamping() {
        Map<String, String> raw = new HashMap<>();
        raw.put("url", " https://example.com/live/stream.m3u8 ");
        raw.put("autoPlay", "false");
        raw.put("muted", "true");
        raw.put("volume", "1.5");

        IvsPlayerViewProvider.SurfaceOptions options = IvsPlayerViewProvider.parseOptions(raw);
        assertEquals("https://example.com/live/stream.m3u8", options.url);
        assertFalse(options.autoPlay);
        assertTrue(options.muted);
        assertNotNull(options.volume);
        assertEquals(1.0f, options.volume, 0.0001f);

        Map<String, String> negative = Collections.singletonMap("volume", "-0.25");
        IvsPlayerViewProvider.SurfaceOptions clampedLow = IvsPlayerViewProvider.parseOptions(negative);
        assertNotNull(clampedLow.volume);
        assertEquals(0.0f, clampedLow.volume, 0.0001f);

        Map<String, String> invalid = Collections.singletonMap("volume", "invalid");
        assertNull(IvsPlayerViewProvider.parseOptions(invalid).volume);
    }

    @Test
    public void reportError_stopsAfterTheListenerIsCleared() {
        List<String> errors = new ArrayList<>();
        IvsPlayerViewProvider provider = new IvsPlayerViewProvider((surfaceId, message, code) ->
            errors.add(surfaceId + ":" + message + ":" + code)
        );
        provider.reportError("one", "expired", 403);
        provider.clearErrorListener();
        provider.reportError("one", "late", 500);
        assertEquals(Collections.singletonList("one:expired:403"), errors);
    }
}
