package ee.forgr.ivsplayer;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import app.capgo.nativesurface.core.NativeViewProvider;
import com.amazonaws.ivs.player.Cue;
import com.amazonaws.ivs.player.Player;
import com.amazonaws.ivs.player.PlayerException;
import com.amazonaws.ivs.player.PlayerView;
import com.amazonaws.ivs.player.Quality;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Mode B ({@link NativeViewProvider}) host for Amazon IVS {@link PlayerView} instances.
 *
 * <p>Embeds a native {@link PlayerView} inside a container managed by
 * {@code @capgo/capacitor-native-surface} so live Amazon IVS streams integrate cleanly in DOM
 * feeds and cards without requiring the {@code toBack} transparent-WebView workaround.
 */
public class IvsPlayerViewProvider implements NativeViewProvider {

    public static final String VIEW_TYPE = "ivs-player";

    static final class SurfaceOptions {

        @Nullable
        final String url;

        final boolean autoPlay;
        final boolean muted;

        @Nullable
        final Float volume;

        SurfaceOptions(@Nullable String url, boolean autoPlay, boolean muted, @Nullable Float volume) {
            this.url = url;
            this.autoPlay = autoPlay;
            this.muted = muted;
            this.volume = volume;
        }
    }

    private static final class SurfacePlayerEntry {

        final PlayerView playerView;
        final Player.Listener listener;
        final AtomicBoolean playWhenReady;

        SurfacePlayerEntry(PlayerView playerView, Player.Listener listener, AtomicBoolean playWhenReady) {
            this.playerView = playerView;
            this.listener = listener;
            this.playWhenReady = playWhenReady;
        }
    }

    private final ConcurrentHashMap<String, SurfacePlayerEntry> sessions = new ConcurrentHashMap<>();

    @Nullable
    private volatile IvsPlayerSurfaceErrorListener errorListener;

    IvsPlayerViewProvider(@NonNull IvsPlayerSurfaceErrorListener errorListener) {
        this.errorListener = errorListener;
    }

    void clearErrorListener() {
        errorListener = null;
    }

    void reportError(@NonNull String surfaceId, @NonNull String message, int code) {
        IvsPlayerSurfaceErrorListener listener = errorListener;
        if (listener != null) {
            listener.onSurfaceError(surfaceId, message, code);
        }
    }

    /** Start playback now, or as soon as the stream is ready. Returns false when the surface is not mounted. */
    boolean play(@NonNull String surfaceId) {
        SurfacePlayerEntry entry = sessions.get(surfaceId);
        if (entry == null) {
            return false;
        }
        entry.playWhenReady.set(true);
        entry.playerView.getPlayer().play();
        return true;
    }

    /** Pause playback and cancel a pending autoplay. Returns false when the surface is not mounted. */
    boolean pause(@NonNull String surfaceId) {
        SurfacePlayerEntry entry = sessions.get(surfaceId);
        if (entry == null) {
            return false;
        }
        entry.playWhenReady.set(false);
        entry.playerView.getPlayer().pause();
        return true;
    }

    @NonNull
    @Override
    public String getViewType() {
        return VIEW_TYPE;
    }

    @NonNull
    @Override
    public View createView(@NonNull Context context, @NonNull String surfaceId, @NonNull Map<String, String> options) {
        SurfacePlayerEntry previous = sessions.remove(surfaceId);
        if (previous != null) {
            cleanupEntry(previous);
        }

        SurfaceOptions parsed = parseOptions(options);

        PlayerView playerView = new PlayerView(context);
        playerView.setBackgroundColor(Color.BLACK);
        playerView.setControlsEnabled(false);

        Player player = playerView.getPlayer();
        player.setMuted(parsed.muted);
        if (parsed.volume != null) {
            player.setVolume(parsed.volume);
        }

        AtomicBoolean playWhenReady = new AtomicBoolean(parsed.autoPlay);
        Player.Listener listener = new Player.Listener() {
            @Override
            public void onStateChanged(@NonNull Player.State state) {
                if (state == Player.State.READY && playWhenReady.get()) {
                    player.play();
                }
            }

            @Override
            public void onCue(@NonNull Cue cue) {}

            @Override
            public void onDurationChanged(long duration) {}

            @Override
            public void onError(@NonNull PlayerException exception) {
                String message = exception.getErrorMessage();
                reportError(surfaceId, message != null ? message : exception.toString(), exception.getCode());
            }

            @Override
            public void onRebuffering() {}

            @Override
            public void onSeekCompleted(long position) {}

            @Override
            public void onVideoSizeChanged(int width, int height) {}

            @Override
            public void onQualityChanged(@NonNull Quality quality) {}
        };
        player.addListener(listener);

        sessions.put(surfaceId, new SurfacePlayerEntry(playerView, listener, playWhenReady));

        if (parsed.url != null && !parsed.url.isEmpty()) {
            player.load(Uri.parse(parsed.url));
        }

        return playerView;
    }

    @Override
    public void destroyView(@NonNull String surfaceId, @NonNull View view) {
        SurfacePlayerEntry entry = sessions.remove(surfaceId);
        if (entry != null) {
            cleanupEntry(entry);
        }
        if (view instanceof ViewGroup) {
            ((ViewGroup) view).removeAllViews();
        }
    }

    static SurfaceOptions parseOptions(@Nullable Map<String, String> options) {
        if (options == null) {
            return new SurfaceOptions(null, true, false, null);
        }
        String rawUrl = options.get("url");
        String url = rawUrl != null ? rawUrl.trim() : null;
        if (url != null && url.isEmpty()) {
            url = null;
        }
        boolean autoPlay = parseBoolean(options.get("autoPlay"), true);
        boolean muted = parseBoolean(options.get("muted"), false);
        Float volume = parseVolume(options.get("volume"));
        return new SurfaceOptions(url, autoPlay, muted, volume);
    }

    private static boolean parseBoolean(@Nullable String value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return defaultValue;
        }
        if ("true".equals(normalized) || "1".equals(normalized)) {
            return true;
        }
        if ("false".equals(normalized) || "0".equals(normalized)) {
            return false;
        }
        return defaultValue;
    }

    @Nullable
    private static Float parseVolume(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            float parsed = Float.parseFloat(trimmed);
            if (!Float.isFinite(parsed)) {
                return null;
            }
            return Math.max(0.0f, Math.min(1.0f, parsed));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static void cleanupEntry(SurfacePlayerEntry entry) {
        Player player = entry.playerView.getPlayer();
        player.removeListener(entry.listener);
        player.pause();
        player.release();
    }
}
