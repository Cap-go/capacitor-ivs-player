package ee.forgr.ivsplayer;

import androidx.annotation.NonNull;
import app.capgo.nativesurface.core.NativeSurfaceRegistry;

/**
 * Surface playback, compiled when the app installs {@code @capgo/capacitor-native-surface}.
 * Keep the API in sync with the {@code src/main/standalone} variant.
 */
final class IvsPlayerSurfaces {

    private final IvsPlayerViewProvider provider;

    IvsPlayerSurfaces(@NonNull IvsPlayerSurfaceErrorListener errorListener) {
        provider = new IvsPlayerViewProvider(errorListener);
    }

    void register() {
        NativeSurfaceRegistry.registerViewProvider(provider);
    }

    /** Stop reporting errors to the plugin. The registry keeps the provider after the plugin is destroyed. */
    void detach() {
        provider.clearErrorListener();
    }

    boolean play(@NonNull String surfaceId) {
        return provider.play(surfaceId);
    }

    boolean pause(@NonNull String surfaceId) {
        return provider.pause(surfaceId);
    }
}
