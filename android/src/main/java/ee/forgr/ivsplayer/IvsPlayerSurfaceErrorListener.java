package ee.forgr.ivsplayer;

import androidx.annotation.NonNull;

/** Receives fatal playback errors raised by a single {@code IvsPlayerSurface}. */
interface IvsPlayerSurfaceErrorListener {
    void onSurfaceError(@NonNull String surfaceId, @NonNull String message, int code);
}
