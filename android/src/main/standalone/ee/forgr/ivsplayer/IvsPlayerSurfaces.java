package ee.forgr.ivsplayer;

import androidx.annotation.NonNull;
import com.getcapacitor.Bridge;

/**
 * No-op variant, compiled without Native Surface. Set {@code plugins.CapacitorIvsPlayer.nativeSurface} to true
 * and run cap sync to add it.
 * Keep the API in sync with the {@code src/main/surface} variant.
 */
final class IvsPlayerSurfaces {

    IvsPlayerSurfaces(@NonNull IvsPlayerSurfaceErrorListener errorListener) {}

    void register(Bridge bridge) {}

    void detach() {}

    boolean play(@NonNull String surfaceId) {
        return false;
    }

    boolean pause(@NonNull String surfaceId) {
        return false;
    }
}
