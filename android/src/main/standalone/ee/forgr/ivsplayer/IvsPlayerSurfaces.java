package ee.forgr.ivsplayer;

import androidx.annotation.NonNull;

/**
 * No-op variant, compiled when the app does not install {@code @capgo/capacitor-native-surface}.
 * Keep the API in sync with the {@code src/main/surface} variant.
 */
final class IvsPlayerSurfaces {

    IvsPlayerSurfaces(@NonNull IvsPlayerSurfaceErrorListener errorListener) {}

    void register() {}

    void detach() {}

    boolean play(@NonNull String surfaceId) {
        return false;
    }

    boolean pause(@NonNull String surfaceId) {
        return false;
    }
}
