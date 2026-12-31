package ee.forgr.ivsplayer;

import android.animation.ValueAnimator;
import android.app.PictureInPictureParams;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.Rational;
import android.view.Display;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.core.app.PictureInPictureModeChangedInfo;
import androidx.core.util.Consumer;
import androidx.lifecycle.Lifecycle;
import androidx.mediarouter.app.MediaRouteButton;
import com.amazonaws.ivs.player.Cue;
import com.amazonaws.ivs.player.Player;
import com.amazonaws.ivs.player.PlayerException;
import com.amazonaws.ivs.player.PlayerView;
import com.amazonaws.ivs.player.Quality;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.gms.cast.MediaInfo;
import com.google.android.gms.cast.MediaLoadOptions;
import com.google.android.gms.cast.MediaMetadata;
import com.google.android.gms.cast.framework.CastButtonFactory;
import com.google.android.gms.cast.framework.CastContext;
import com.google.android.gms.cast.framework.CastSession;
import com.google.android.gms.cast.framework.CastState;
import com.google.android.gms.cast.framework.SessionManager;
import com.google.android.gms.cast.framework.SessionManagerListener;
import com.google.android.gms.cast.framework.media.RemoteMediaClient;
import com.google.android.gms.common.api.ResultCallback;
import com.google.android.gms.common.images.WebImage;
import java.lang.ref.WeakReference;
import java.util.function.Predicate;
import org.json.JSONArray;

@CapacitorPlugin(name = "CapacitorIvsPlayer")
public class CapacitorIvsPlayerPlugin extends Plugin {

    public final String pluginVersion = "7.0.12";

    private final int mainPiPFrameLayoutId = 257;
    private PlayerView playerView;
    private final IvsPlayerSurfaces surfaces = new IvsPlayerSurfaces(weakSurfaceErrorListener(this));
    // Material minimum touch target, and the inset between the target and the player edge.
    private static final float BUTTON_TARGET_DP = 48f;
    private static final float BUTTON_INSET_DP = 4f;
    private static final long CONTROLS_AUTO_HIDE_MS = 3000;
    // Overlay controls: quick ease-out entrance, faster exit.
    private static final long CONTROLS_FADE_IN_MS = 180;
    private static final long CONTROLS_FADE_OUT_MS = 120;
    private static final float CONTROLS_SHADOW_ALPHA = 0.5f;
    private static final long RESIZE_DURATION_MS = 300;
    // Strong ease-out, cubic-bezier(0.23, 1, 0.32, 1).
    private static final PathInterpolator EASE_OUT = new PathInterpolator(0.23f, 1f, 0.32f, 1f);
    // Material standard (FastOutSlowIn) for on-screen size changes.
    private static final PathInterpolator FAST_OUT_SLOW_IN = new PathInterpolator(0.4f, 0f, 0.2f, 1f);
    private final Handler controlsHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideControlsRunnable = () -> setDisplayPipButton(false);
    private ValueAnimator resizeAnimator;
    private MediaRouteButton mediaRouteButton;
    private Boolean currentStateDisplayButton = true;

    // Current size of the player container, in pixels. Refreshed on every container layout change so
    // a fold, unfold, rotation or split-screen resize never leaves a stale screen size behind.
    private final Point size = new Point();
    // The frame last requested from JS (pixels); null values follow the container size.
    private Integer requestedX;
    private Integer requestedY;
    private Integer requestedWidth;
    private Integer requestedHeight;
    private Rational aspectRatio = new Rational(16, 9);
    private FrameLayout.LayoutParams playerViewParams;
    public String lastUrl = "";
    private Boolean isPip = false;
    private Boolean isCast = false;
    private Boolean autoPlay = false;
    private Boolean toBack = false;
    ImageView expandButton;
    ImageView closeButton;
    ImageView playPauseButton;
    View shadowView;
    CastContext castContext;
    CastSession castSession;

    private GestureDetector gestureDetector;
    private ScaleGestureDetector scaleGestureDetector;
    private boolean isFullScreen = false;
    private SessionManagerListener<CastSession> mSessionManagerListener;
    private CastSession mCastSession;
    private SessionManager mSessionManager;
    public String title = "";
    public String description = "";
    public String cover = "";

    @Override
    public void handleOnStop() {
        Log.i("CapacitorIvsPlayer", "onActivityStopped");
        // pause the player
        if (playerView != null) {
            playerView.getPlayer().pause();
        }
    }

    @Override
    public void handleOnPause() {
        Log.i("CapacitorIvsPlayer", "onActivityPaused");
        // check if player is playing if so do nothing
        if (playerView == null || playerView.getPlayer().getState() != Player.State.PLAYING) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PictureInPictureParams params = new PictureInPictureParams.Builder().setAspectRatio(aspectRatio).build();
            Boolean didWorked = getBridge().getActivity().enterPictureInPictureMode(params);
            if (didWorked) {
                _setPip(true, false);
            }
        }
    }

    @Override
    public void handleOnDestroy() {
        surfaces.detach();
        super.handleOnDestroy();
    }

    private void togglePip(Boolean pip) {
        if (pip) {
            playerView.setClipToOutline(false);
            getBridge().getWebView().setVisibility(View.VISIBLE);
            isPip = false;
            Log.i("CapacitorIvsPlayer", "togglePip false");
            final JSObject ret = new JSObject();
            notifyListeners("expandPip", ret);
            notifyListeners("stopPip", ret);
        } else {
            getBridge().getWebView().setVisibility(View.INVISIBLE);
            isPip = true;
            Log.i("CapacitorIvsPlayer", "togglePip true");
            final JSObject ret = new JSObject();
            notifyListeners("startPip", ret);
        }
    }

    private void closePip() {
        final JSObject ret = new JSObject();
        getBridge().getWebView().setVisibility(View.VISIBLE);
        notifyListeners("closePip", ret);
        notifyListeners("stopPip", ret);
        Log.i("CapacitorIvsPlayer", "closePip");
        isPip = false;
    }

    // function to calc 16:9 ratio height
    private int calcHeight(int width) {
        return PlayerFrameMath.height16by9(width);
    }

    private Integer optionalDpToPixel(PluginCall call, String key) {
        Float value = call.getFloat(key);
        return value == null ? null : (int) convertDpToPixel(value);
    }

    private void rememberRequestedFrame(PluginCall call) {
        requestedX = optionalDpToPixel(call, "x");
        requestedY = optionalDpToPixel(call, "y");
        requestedWidth = optionalDpToPixel(call, "width");
        requestedHeight = optionalDpToPixel(call, "height");
    }

    private boolean requestedFrameFollowsContainer() {
        return requestedX == null || requestedY == null || requestedWidth == null || requestedHeight == null;
    }

    /**
     * Called when the player container changes size (fold, unfold, rotation, split screen). The
     * activity is not recreated on these changes, so the player must be laid out again here.
     */
    private void onContainerResized(int width, int height) {
        size.set(width, height);
        Log.i("CapacitorIvsPlayer", "container resized: " + width + "x" + height);
        if (playerView == null || playerView.getParent() == null || playerViewParams == null) {
            return;
        }
        relayoutForContainer();
    }

    /**
     * Lays the attached player out again for the current container size: the in-app floating
     * player goes back to its corner, and a frame that follows the container is resolved again.
     * Both replace a maximized layout, so the fullscreen flag is cleared to keep the next
     * double-tap consistent. System PiP and fully explicit frames are left as they are.
     */
    private void relayoutForContainer() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && getActivity().isInPictureInPictureMode()) {
            // System PiP: the player already matches its parent.
            return;
        }
        if (isPip) {
            // In-app floating player: recompute its corner for the new container.
            isFullScreen = false;
            layoutFloating();
        } else if (requestedFrameFollowsContainer()) {
            isFullScreen = false;
            int[] frame = PlayerFrameMath.resolveFrame(requestedX, requestedY, requestedWidth, requestedHeight, size.x);
            _setFrame(frame[0], frame[1], frame[2], frame[3]);
        }
    }

    private void addPipListener() {
        getBridge().getActivity().addOnPictureInPictureModeChangedListener(
            new Consumer<PictureInPictureModeChangedInfo>() {
                @Override
                public void accept(PictureInPictureModeChangedInfo pictureInPictureModeChangedInfo) {
                    getBridge().getActivity().getLifecycle().getCurrentState();
                    final JSObject ret = new JSObject();
                    if (getBridge().getActivity().getLifecycle().getCurrentState() == Lifecycle.State.CREATED) {
                        closePip();
                    } else if (getBridge().getActivity().getLifecycle().getCurrentState() == Lifecycle.State.STARTED) {
                        togglePip(!pictureInPictureModeChangedInfo.isInPictureInPictureMode());
                    }
                }
            }
        );
    }

    private void addPlayerListener() {
        // listen on player event
        playerView.getPlayer().addListener(
            new Player.Listener() {
                @Override
                public void onStateChanged(Player.State state) {
                    if (isCast) {
                        return;
                    }
                    final JSObject ret = new JSObject();
                    ret.put("state", state);
                    Log.i("CapacitorIvsPlayer", "onStateChanged: " + state);
                    if (state == Player.State.READY && autoPlay) {
                        playerView.getPlayer().play();
                    }
                    if (state == Player.State.PLAYING && playerView.getParent() == null) {
                        FrameLayout mainPiPFrameLayout = getBridge().getActivity().findViewById(mainPiPFrameLayoutId);
                        mainPiPFrameLayout.addView(playerView);
                        // The container may have resized (fold, rotation) while the player was detached
                        // for a URL change: lay the floating player or a container-following frame out again.
                        if (playerViewParams != null) {
                            relayoutForContainer();
                        }
                    }
                    // Keep the in-app PiP play/pause control (icon + TalkBack label) in sync.
                    if (playPauseButton != null) {
                        setPlayPauseButtonState(isPlaybackActive(state));
                    }
                    notifyListeners("onState", ret);
                }

                @Override
                public void onCue(Cue cue) {
                    final JSObject ret = new JSObject();
                    ret.put("cue", cue);
                    notifyListeners("onCue", ret);
                }

                @Override
                public void onDurationChanged(long duration) {
                    final JSObject ret = new JSObject();
                    ret.put("duration", duration);
                    notifyListeners("onDuration", ret);
                }

                @Override
                public void onError(PlayerException error) {
                    final JSObject ret = new JSObject();
                    ret.put("error", error);
                    notifyListeners("onError", ret);
                }

                @Override
                public void onRebuffering() {
                    final JSObject ret = new JSObject();
                    notifyListeners("onRebuffering", ret);
                }

                @Override
                public void onSeekCompleted(long var1) {
                    final JSObject ret = new JSObject();
                    ret.put("position", var1);
                    notifyListeners("onSeekCompleted", ret);
                }

                @Override
                public void onVideoSizeChanged(int var1, int var2) {
                    final JSObject ret = new JSObject();
                    ret.put("width", var1);
                    ret.put("height", var2);
                    notifyListeners("onVideoSize", ret);
                }

                @Override
                public void onQualityChanged(@NonNull Quality var1) {
                    final JSObject ret = new JSObject();
                    ret.put("quality", var1);
                    notifyListeners("onQuality", ret);
                }
            }
        );
    }

    public void loadUrl(String url) {
        Log.i("CapacitorIvsPlayer", "loadUrl: " + url);
        playerView.getPlayer().load(Uri.parse(url));
    }

    public void cyclePlayer(String prevUrl, String nextUrl) {
        FrameLayout mainPiPFrameLayout = getBridge().getActivity().findViewById(mainPiPFrameLayoutId);
        // && prevUrl != nextUrl
        if (mainPiPFrameLayout != null) {
            Log.i("CapacitorIvsPlayer", "FrameLayout for VideoPicker already exists");
            // check if playerView is already in mainPiPFrameLayout
            if (playerView.getParent() != null) {
                Log.i("CapacitorIvsPlayer", "playerView is already in mainPiPFrameLayout");
                if (prevUrl.equals(nextUrl)) {
                    loadUrl(nextUrl);
                    return;
                }
                mainPiPFrameLayout.removeView(playerView);
                loadUrl(nextUrl);
            } else {
                Log.i("CapacitorIvsPlayer", "playerView is not in mainPiPFrameLayout");
                // add playerView to mainPiPFrameLayout
                mainPiPFrameLayout.addView(playerView);
                loadUrl(nextUrl);
            }
        } else {
            // Initialize a new FrameLayout as container for fragment
            mainPiPFrameLayout = new FrameLayout(getActivity().getApplicationContext());
            mainPiPFrameLayout.setId(mainPiPFrameLayoutId);
            // Apply the Layout Parameters to frameLayout
            mainPiPFrameLayout.setLayoutParams(
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            );
            mainPiPFrameLayout.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                int width = right - left;
                int height = bottom - top;
                if (width > 0 && height > 0 && (width != oldRight - oldLeft || height != oldBottom - oldTop)) {
                    // Post: changing layout params from inside a layout pass is ignored until the next one.
                    v.post(() -> onContainerResized(width, height));
                }
            });
            final FrameLayout finalMainPiPFrameLayout = mainPiPFrameLayout;

            getActivity().runOnUiThread(
                new Runnable() {
                    @Override
                    public void run() {
                        ((ViewGroup) getBridge().getWebView().getParent()).addView(finalMainPiPFrameLayout);
                        finalMainPiPFrameLayout.addView(playerView);
                        loadUrl(nextUrl);
                    }
                }
            );
        }
    }

    private void setupCastListener() {
        mSessionManager = CastContext.getSharedInstance(getContext()).getSessionManager();
        mSessionManagerListener = new SessionManagerListener<CastSession>() {
            @Override
            public void onSessionStarted(CastSession session, String sessionId) {
                castSession = session;
                Log.i("CapacitorIvsPlayer", "onSessionStarted");
                // Create a new MediaMetadata object.
                MediaMetadata metadata = new MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE);
                metadata.putString(MediaMetadata.KEY_TITLE, CapacitorIvsPlayerPlugin.this.title);
                metadata.putString(MediaMetadata.KEY_SUBTITLE, CapacitorIvsPlayerPlugin.this.description);
                metadata.addImage(new WebImage(Uri.parse(CapacitorIvsPlayerPlugin.this.cover)));

                MediaLoadOptions mediaLoadOptions = new MediaLoadOptions.Builder()
                    .setAutoplay(true)
                    .setPlayPosition(playerView.getPlayer().getPosition())
                    .build();

                // Create a new MediaInfo object.
                MediaInfo mediaInfo = new MediaInfo.Builder(CapacitorIvsPlayerPlugin.this.lastUrl)
                    .setStreamType(MediaInfo.STREAM_TYPE_LIVE)
                    .setContentType("application/x-mpegURL")
                    .setMetadata(metadata)
                    .build();

                // Load the media.
                session.getRemoteMediaClient().load(mediaInfo, mediaLoadOptions).setResultCallback(
                    new ResultCallback<RemoteMediaClient.MediaChannelResult>() {
                        @Override
                        public void onResult(RemoteMediaClient.MediaChannelResult result) {
                            if (result.getStatus().isSuccess()) {
                                Log.d("CapacitorIvsPlayer", "Media loaded successfully");
                            } else {
                                Log.e("CapacitorIvsPlayer", "Error loading media: " + result.getStatus().getStatusCode());
                            }
                        }
                    }
                );
                playerView.getPlayer().pause();
                isCast = true;
                final JSObject ret = new JSObject();
                ret.put("isActive", isCast);
                notifyListeners("onCastStatus", ret);
            }

            @Override
            public void onSessionStarting(@NonNull CastSession castSession) {
                Log.i("CapacitorIvsPlayer", "onSessionStarting");
            }

            @Override
            public void onSessionSuspended(@NonNull CastSession castSession, int i) {
                Log.i("CapacitorIvsPlayer", "onSessionSuspended");
            }

            @Override
            public void onSessionResumed(CastSession session, boolean wasSuspended) {
                castSession = session;
                Log.i("CapacitorIvsPlayer", "onSessionResumed");
            }

            @Override
            public void onSessionResuming(@NonNull CastSession castSession, @NonNull String s) {
                Log.i("CapacitorIvsPlayer", "onSessionResuming");
            }

            @Override
            public void onSessionStartFailed(@NonNull CastSession castSession, int i) {
                Log.i("CapacitorIvsPlayer", "onSessionStartFailed");
            }

            @Override
            public void onSessionEnded(CastSession session, int error) {
                Log.i("CapacitorIvsPlayer", "onSessionEnded");
                isCast = false;
                mSessionManager.removeSessionManagerListener(mSessionManagerListener, CastSession.class);
                final JSObject ret = new JSObject();
                ret.put("isActive", isCast);
                notifyListeners("onCastStatus", ret);
                playerView.getPlayer().pause();
            }

            @Override
            public void onSessionEnding(@NonNull CastSession castSession) {
                Log.i("CapacitorIvsPlayer", "onSessionEnding");
            }

            @Override
            public void onSessionResumeFailed(@NonNull CastSession castSession, int i) {
                Log.i("CapacitorIvsPlayer", "onSessionResumeFailed");
            }
        };
    }

    @PluginMethod
    public void getPluginVersion(final PluginCall call) {
        try {
            final JSObject ret = new JSObject();
            ret.put("version", this.pluginVersion);
            call.resolve(ret);
        } catch (final Exception e) {
            call.reject("Could not get plugin version", e);
        }
    }

    @PluginMethod
    public void cast(PluginCall call) {
        Log.i("CapacitorIvsPlayer", "cast");
        // app:actionProviderClass="androidx.mediarouter.app.MediaRouteActionProvider"
        // open MediaRouteActionProvider

        var lastUrl = this.lastUrl;
        getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    Log.i("CapacitorIvsPlayer", "CreateCast");
                    // Check if the CastContext is null
                    if (castContext == null) {
                        Log.i("CapacitorIvsPlayer", "CastContext is null");
                    } else {
                        // Check if there are any available devices
                        if (castContext.getCastState() == CastState.NO_DEVICES_AVAILABLE) {
                            Log.i("CapacitorIvsPlayer", "No devices available for casting");
                        } else {
                            Log.i("CapacitorIvsPlayer", "Devices available for casting");
                        }
                    }
                    mSessionManager.addSessionManagerListener(mSessionManagerListener, CastSession.class);
                    if (mSessionManager.getCurrentCastSession() != null) {
                        mCastSession = mSessionManager.getCurrentCastSession();
                    }
                    // Programmatically click the MediaRouteButton to show the device selection
                    // dialog.
                    mediaRouteButton.performClick();
                    Log.i("CapacitorIvsPlayer", "CreateCast performClick");
                    // Check if a session is active
                    call.resolve();
                }
            }
        );
    }

    @PluginMethod
    public void getCastStatus(PluginCall call) {
        Log.i("CapacitorIvsPlayer", "getCastStatus");
        final JSObject ret = new JSObject();
        ret.put("isActive", isCast);
        call.resolve(ret);
    }

    @PluginMethod
    public void create(PluginCall call) {
        Log.i("CapacitorIvsPlayer", "create");
        String url = call.getString("url", "");
        if (url == null) {
            call.reject("url is required");
        }
        var prevUrl = lastUrl;
        lastUrl = url;
        autoPlay = call.getBoolean("autoPlay", false);
        Boolean toBack = call.getBoolean("toBack", false);
        this.title = call.getString("title", "");
        this.description = call.getString("description", "");
        this.cover = call.getString("cover", "");
        getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    // Resolve the frame on the UI thread, in the same queue as setFrame and the
                    // container resize listener, so requests never interleave.
                    getDisplaySize();
                    rememberRequestedFrame(call);
                    int[] frame = PlayerFrameMath.resolveFrame(requestedX, requestedY, requestedWidth, requestedHeight, size.x);
                    cyclePlayer(prevUrl, url);
                    _setFrame(frame[0], frame[1], frame[2], frame[3]);
                    playerView.setClipToOutline(false);
                    _setPlayerPosition(toBack);
                    setPip(call);
                }
            }
        );
    }

    private void getDisplaySize() {
        // Prefer the real container: it is what the player is laid out in, and it follows folds,
        // rotation and multi-window. Fall back to the current window size before the first layout.
        FrameLayout container = getActivity().findViewById(mainPiPFrameLayoutId);
        if (container != null && container.getWidth() > 0 && container.getHeight() > 0) {
            size.set(container.getWidth(), container.getHeight());
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Rect bounds = getActivity().getWindowManager().getCurrentWindowMetrics().getBounds();
            size.set(bounds.width(), bounds.height());
        } else {
            Display display = getActivity().getWindowManager().getDefaultDisplay();
            display.getSize(size);
        }
        Log.i("CapacitorIvsPlayer", "getDisplaySize: " + size.x + "x" + size.y);
    }

    private void prepareButtonInternalPip() {
        shadowView = new View(getContext());
        shadowView.setBackgroundColor(Color.BLACK);
        shadowView.setAlpha(CONTROLS_SHADOW_ALPHA);

        expandButton = createPipControlButton(R.drawable.baseline_zoom_out_map_24, R.string.capacitor_ivs_player_expand);
        closeButton = createPipControlButton(R.drawable.baseline_close_24, R.string.capacitor_ivs_player_close);
        playPauseButton = createPipControlButton(R.drawable.baseline_pause_24, R.string.capacitor_ivs_player_pause);

        int inset = (int) convertDpToPixel(BUTTON_INSET_DP);
        FrameLayout.LayoutParams expandButtonParams = (FrameLayout.LayoutParams) expandButton.getLayoutParams();
        expandButtonParams.gravity = Gravity.START | Gravity.TOP;
        expandButtonParams.topMargin = inset;
        expandButtonParams.leftMargin = inset;

        FrameLayout.LayoutParams closeButtonParams = (FrameLayout.LayoutParams) closeButton.getLayoutParams();
        closeButtonParams.gravity = Gravity.END | Gravity.TOP;
        closeButtonParams.topMargin = inset;
        closeButtonParams.rightMargin = inset;

        FrameLayout.LayoutParams playPauseButtonParams = (FrameLayout.LayoutParams) playPauseButton.getLayoutParams();
        playPauseButtonParams.gravity = Gravity.CENTER;
        syncPlayPauseButtonWithPlayer();

        // Set the button click listeners
        expandButton.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    togglePip(true);
                    setDisplayPipButton(false);
                }
            }
        );

        closeButton.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setDisplayPipButton(false);
                    playerView.getPlayer().pause();
                    playerView.setClipToOutline(false);
                    _setPip(false, true);
                    // Same events as closing the system PiP window, so the app can restore its layout.
                    final JSObject ret = new JSObject();
                    notifyListeners("closePip", ret);
                    notifyListeners("stopPip", ret);
                }
            }
        );

        playPauseButton.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (isPlaybackActive(playerView.getPlayer().getState())) {
                        setPlayPauseButtonState(false);
                        playerView.getPlayer().pause();
                    } else {
                        setPlayPauseButtonState(true);
                        playerView.getPlayer().play();
                    }
                    // Keep the controls up while the user is interacting with them.
                    setAutoHideDisplayButton();
                }
            }
        );
        // Add the buttons to the player view layout
        playerView.addView(shadowView);
        playerView.addView(expandButton);
        playerView.addView(closeButton);
        playerView.addView(playPauseButton);
        setDisplayPipButton(false);
    }

    private ImageView createPipControlButton(int iconRes, int labelRes) {
        ImageView button = new ImageView(getContext());
        button.setImageResource(iconRes);
        button.setContentDescription(getContext().getString(labelRes));
        // Center the 24dp icon inside a 48dp touch target.
        button.setScaleType(ImageView.ScaleType.CENTER);
        int target = (int) convertDpToPixel(BUTTON_TARGET_DP);
        button.setLayoutParams(new FrameLayout.LayoutParams(target, target));
        // Borderless white ripple: visible on top of the dark video scrim.
        RippleDrawable ripple = new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), null, null);
        ripple.setRadius(target / 2);
        button.setBackground(ripple);
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    // BUFFERING counts as active: the player is trying to play, so the control offers "Pause".
    private static boolean isPlaybackActive(Player.State state) {
        return state == Player.State.PLAYING || state == Player.State.BUFFERING;
    }

    private void syncPlayPauseButtonWithPlayer() {
        Player player = playerView != null ? playerView.getPlayer() : null;
        setPlayPauseButtonState(player != null && isPlaybackActive(player.getState()));
    }

    private void setPlayPauseButtonState(boolean playing) {
        playPauseButton.setImageResource(playing ? R.drawable.baseline_pause_24 : R.drawable.baseline_play_arrow_24);
        playPauseButton.setContentDescription(
            getContext().getString(playing ? R.string.capacitor_ivs_player_pause : R.string.capacitor_ivs_player_play)
        );
    }

    @Override
    public void load() {
        super.load();
        surfaces.register(getBridge());
        getDisplaySize();
        setupCastListener();
        mediaRouteButton = new MediaRouteButton(bridge.getActivity());
        CastButtonFactory.setUpMediaRouteButton(bridge.getActivity().getApplicationContext(), mediaRouteButton);
        mediaRouteButton.setVisibility(View.GONE);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.TOP | Gravity.END;
        bridge.getActivity().addContentView(mediaRouteButton, params);

        castContext = CastContext.getSharedInstance(getActivity());
        // Initialize the Player view
        playerView = new PlayerView(getContext());
        playerView.requestFocus();
        playerView.setControlsEnabled(false);
        prepareButtonInternalPip();
        addPipListener();
        addPlayerListener();

        // Set the corner radius
        playerView.setOutlineProvider(
            new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), 64);
                }
            }
        );

        gestureDetector = new GestureDetector(
            getContext(),
            new GestureDetector.SimpleOnGestureListener() {
                @Override
                public boolean onDoubleTap(MotionEvent e) {
                    toggleFullScreen();
                    return true;
                }
            }
        );

        // Initialize the scale gesture detector
        scaleGestureDetector = new ScaleGestureDetector(
            getContext(),
            new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override
                public boolean onScale(ScaleGestureDetector detector) {
                    // TODO: Handle scale gestures if needed
                    return true;
                }
            }
        );

        playerView.setOnTouchListener(
            new View.OnTouchListener() {
                private int initialX;
                private int initialY;
                private float initialTouchX;
                private float initialTouchY;
                private int maxMarginX;
                private int maxMarginY;

                @Override
                public boolean onTouch(View view, MotionEvent event) {
                    // Calculate the maximum margin values for X and Y
                    gestureDetector.onTouchEvent(event);
                    scaleGestureDetector.onTouchEvent(event);
                    maxMarginX = size.x - playerViewParams.width;
                    maxMarginY = size.y - playerViewParams.height;
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = playerViewParams.leftMargin;
                            initialY = playerViewParams.topMargin;
                            initialTouchX = event.getRawX();
                            initialTouchY = event.getRawY();
                            // Show the buttons for 3 seconds
                            setAutoHideDisplayButton();
                            break;
                        case MotionEvent.ACTION_MOVE:
                            int deltaX = (int) (event.getRawX() - initialTouchX);
                            int deltaY = (int) (event.getRawY() - initialTouchY);
                            // Clamp the new margin values within the screen limits
                            int newMarginX = initialX + deltaX;
                            int newMarginY = initialY + deltaY;
                            newMarginX = Math.max(0, Math.min(newMarginX, maxMarginX));
                            newMarginY = Math.max(0, Math.min(newMarginY, maxMarginY));
                            playerViewParams.leftMargin = newMarginX;
                            playerViewParams.topMargin = newMarginY;
                            playerView.setLayoutParams(playerViewParams);
                            break;
                    }
                    return true;
                }
            }
        );
    }

    @PluginMethod
    public void start(PluginCall call) {
        setPlayPauseButtonState(true);
        playerView.getPlayer().play();
        call.resolve();
    }

    @PluginMethod
    public void pause(PluginCall call) {
        setPlayPauseButtonState(false);
        playerView.getPlayer().pause();
        call.resolve();
    }

    @PluginMethod
    public void playSurface(PluginCall call) {
        runSurfaceCommand(call, surfaces::play);
    }

    @PluginMethod
    public void pauseSurface(PluginCall call) {
        runSurfaceCommand(call, surfaces::pause);
    }

    private void runSurfaceCommand(PluginCall call, Predicate<String> command) {
        String surfaceId = call.getString("surfaceId");
        if (surfaceId == null || surfaceId.isEmpty()) {
            call.reject("surfaceId is required");
            return;
        }
        getActivity().runOnUiThread(() -> {
            if (command.test(surfaceId)) {
                call.resolve();
            } else {
                call.reject("No IVS player surface is mounted for '" + surfaceId + "'");
            }
        });
    }

    // The process-wide surface registry outlives this plugin, so it must not hold the plugin and its Activity.
    private static IvsPlayerSurfaceErrorListener weakSurfaceErrorListener(CapacitorIvsPlayerPlugin plugin) {
        WeakReference<CapacitorIvsPlayerPlugin> reference = new WeakReference<>(plugin);
        return (surfaceId, message, code) -> {
            CapacitorIvsPlayerPlugin target = reference.get();
            if (target != null) {
                target.notifySurfaceError(surfaceId, message, code);
            }
        };
    }

    private void notifySurfaceError(String surfaceId, String message, int code) {
        JSObject ret = new JSObject();
        ret.put("surfaceId", surfaceId);
        ret.put("error", message);
        ret.put("code", code);
        notifyListeners("onSurfaceError", ret);
    }

    @PluginMethod
    public void delete(PluginCall call) {
        FrameLayout mainPiPFrameLayout = getBridge().getActivity().findViewById(mainPiPFrameLayoutId);
        playerView.getPlayer().pause();
        if (mainPiPFrameLayout != null) {
            // remove playerView from mainPiPFrameLayout
            getActivity().runOnUiThread(
                new Runnable() {
                    @Override
                    public void run() {
                        mainPiPFrameLayout.removeView(playerView);
                    }
                }
            );
        }
        call.resolve();
    }

    @PluginMethod
    public void getUrl(PluginCall call) {
        final JSObject ret = new JSObject();
        ret.put("url", lastUrl);
        call.resolve(ret);
    }

    @PluginMethod
    public void getState(PluginCall call) {
        final JSObject ret = new JSObject();
        ret.put("state", playerView.getPlayer().getState());
        call.resolve(ret);
    }

    @PluginMethod
    public void setAutoQuality(PluginCall call) {
        Boolean autoQuality = call.getBoolean("autoQuality", false);
        playerView.getPlayer().setAutoQualityMode(autoQuality);
        call.resolve();
    }

    @PluginMethod
    public void getAutoQuality(PluginCall call) {
        final JSObject ret = new JSObject();
        ret.put("autoQuality", playerView.getPlayer().isAutoQualityMode());
        call.resolve(ret);
    }

    @PluginMethod
    public void getPip(PluginCall call) {
        final JSObject ret = new JSObject();
        ret.put("pip", isPip);
        call.resolve(ret);
    }

    private void setAutoHideDisplayButton() {
        setDisplayPipButton(true);
        // Restart the countdown on every interaction instead of stacking timers,
        // otherwise an earlier tap's timer hides the controls too soon.
        controlsHandler.removeCallbacks(hideControlsRunnable);
        controlsHandler.postDelayed(hideControlsRunnable, getControlsAutoHideDelay());
    }

    private long getControlsAutoHideDelay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            AccessibilityManager accessibilityManager = (AccessibilityManager) getContext().getSystemService(
                android.content.Context.ACCESSIBILITY_SERVICE
            );
            if (accessibilityManager != null) {
                // Honors the user's "Time to take action" accessibility setting.
                return accessibilityManager.getRecommendedTimeoutMillis(
                    (int) CONTROLS_AUTO_HIDE_MS,
                    AccessibilityManager.FLAG_CONTENT_ICONS | AccessibilityManager.FLAG_CONTENT_CONTROLS
                );
            }
        }
        return CONTROLS_AUTO_HIDE_MS;
    }

    private void setDisplayPipButton(boolean displayPipButton) {
        if (!displayPipButton) {
            controlsHandler.removeCallbacks(hideControlsRunnable);
        }
        if (currentStateDisplayButton == displayPipButton) {
            return;
        }
        if (displayPipButton) {
            syncPlayPauseButtonWithPlayer();
        }
        int visibility = displayPipButton ? View.VISIBLE : View.GONE;
        fadeAnimation(shadowView, visibility, CONTROLS_SHADOW_ALPHA);
        fadeAnimation(expandButton, visibility, 1f);
        fadeAnimation(closeButton, visibility, 1f);
        fadeAnimation(playPauseButton, visibility, 1f);
        currentStateDisplayButton = displayPipButton;
    }

    private void fadeAnimation(View view, int visibility, float visibleAlpha) {
        // animate() replaces any running fade, so a quick show/hide/show retargets
        // from the current alpha instead of restarting from 0 or 1.
        view.animate().cancel();
        if (visibility == View.VISIBLE) {
            if (view.getVisibility() != View.VISIBLE) {
                view.setAlpha(0f);
                view.setVisibility(View.VISIBLE);
            }
            view.animate().alpha(visibleAlpha).setDuration(CONTROLS_FADE_IN_MS).setInterpolator(EASE_OUT).start();
        } else {
            if (view.getVisibility() != View.VISIBLE) {
                return;
            }
            view.animate()
                .alpha(0f)
                .setDuration(CONTROLS_FADE_OUT_MS)
                .setInterpolator(EASE_OUT)
                .withEndAction(() -> view.setVisibility(visibility))
                .start();
        }
    }

    private void toggleFullScreen() {
        Log.i("CapacitorIvsPlayer", "toggleFullScreen: " + isFullScreen);
        int x = playerView.getLeft();
        int y = playerView.getTop();

        if (isFullScreen) {
            int halfScreenSizeX = size.x / 2;
            animateResize(playerView.getWidth(), playerView.getHeight(), halfScreenSizeX, calcHeight(halfScreenSizeX), x, y, x, y);
        } else {
            // Maximize the player view width with animation and calculate the new height
            int newPlayerSizeX = calcHeight(size.x);
            animateResize(playerView.getWidth(), playerView.getHeight(), size.x, newPlayerSizeX, x, y, x, y);
        }

        // Toggle the full screen flag
        isFullScreen = !isFullScreen;
    }

    private void animateResize(int startWidth, int startHeight, int endWidth, int endHeight, int startX, int startY, int endX, int endY) {
        // Retarget: a double tap mid-animation starts from the current size instead of
        // fighting the previous animator.
        cancelResizeAnimation();
        // A single animator drives both dimensions so there is one layout pass per frame
        // (instead of two setLayoutParams + two requestLayout calls). Layout-based resizing
        // is kept on purpose: scaling the view would stretch the video surface mid-animation.
        resizeAnimator = ValueAnimator.ofFloat(0f, 1f);
        resizeAnimator.setDuration(RESIZE_DURATION_MS);
        resizeAnimator.setInterpolator(FAST_OUT_SLOW_IN);
        resizeAnimator.addUpdateListener(
            new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    float fraction = (float) animation.getAnimatedValue();
                    int width = Math.round(startWidth + (endWidth - startWidth) * fraction);
                    int height = Math.round(startHeight + (endHeight - startHeight) * fraction);
                    FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) playerView.getLayoutParams();
                    layoutParams.width = width;
                    layoutParams.height = height;
                    layoutParams.leftMargin = PlayerFrameMath.clampOrigin(playerView.getLeft(), width, size.x);
                    layoutParams.topMargin = PlayerFrameMath.clampOrigin(playerView.getTop(), height, size.y);
                    playerView.setLayoutParams(layoutParams);
                }
            }
        );
        resizeAnimator.start();
    }

    private void cancelResizeAnimation() {
        if (resizeAnimator != null) {
            resizeAnimator.cancel();
            resizeAnimator = null;
        }
    }

    public void makeFloating() {
        Log.i("CapacitorIvsPlayer", "makeFloating");
        playerView.setClipToOutline(true);

        // Show the buttons for 3 seconds
        setAutoHideDisplayButton();

        getDisplaySize();
        layoutFloating();
    }

    // Half the container width, 16:9, in the bottom-end corner of the current container.
    private void layoutFloating() {
        int[] frame = PlayerFrameMath.floatingFrame(size.x, size.y);
        _setFrame(frame[0], frame[1], frame[2], frame[3], true);
    }

    // function to send webview to front
    private void _setPlayerPosition(Boolean toBack) {
        if (toBack) {
            getBridge().getActivity().findViewById(mainPiPFrameLayoutId).setBackgroundColor(Color.parseColor("#000000"));
            getBridge().getWebView().getParent().bringChildToFront(getBridge().getWebView());
            getBridge().getWebView().setBackgroundColor(0x00000000);
        } else {
            getBridge().getActivity().findViewById(mainPiPFrameLayoutId).setBackgroundColor(Color.parseColor("#00000000"));
            FrameLayout mainPiPFrameLayout = getBridge().getActivity().findViewById(mainPiPFrameLayoutId);
            getBridge().getWebView().getParent().bringChildToFront(mainPiPFrameLayout);
            getBridge().getWebView().setBackgroundColor(0x000000);
        }
    }

    @PluginMethod
    public void setPlayerPosition(PluginCall call) {
        this.toBack = call.getBoolean("toBack", false);
        _setPlayerPosition(toBack);
        call.resolve();
    }

    @PluginMethod
    public void getPlayerPosition(PluginCall call) {
        final JSObject ret = new JSObject();
        ret.put("toBack", toBack);
        call.resolve(ret);
    }

    public void _setPip(Boolean pip, Boolean foregroundApp) {
        Log.i("CapacitorIvsPlayer", "_setPip pip: " + pip);
        getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    Log.i("CapacitorIvsPlayer", "foregroundApp: " + foregroundApp + " pip: " + pip);
                    isPip = pip;
                    if (foregroundApp) {
                        _setPlayerPosition(!pip);
                        if (pip) {
                            makeFloating();
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        if (pip) {
                            playerView.setClipToOutline(false);
                            setDisplayPipButton(false);
                            // Set player width to 100% of parent (Native PiP window)
                            _setFrameMatchParent();
                        }
                    }
                }
            }
        );
    }

    @PluginMethod
    public void setPip(PluginCall call) {
        Boolean pip = call.getBoolean("pip", false);
        _setPip(pip, true);
        call.resolve();
    }

    private void _setFrame(int x, int y, int width, int height) {
        this._setFrame(x, y, width, height, false);
    }

    private void _setFrame(int x, int y, int width, int height, boolean forceSetFrame) {
        if (isPip && !forceSetFrame) {
            return;
        }
        getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    cancelResizeAnimation();
                    playerViewParams = new FrameLayout.LayoutParams(width, height);
                    playerViewParams.setMargins(x, y, 0, 0);
                    playerView.setLayoutParams(playerViewParams);
                }
            }
        );
    }

    private void _setFrameMatchParent() {
        getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    cancelResizeAnimation();
                    playerViewParams = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    );
                    playerViewParams.setMargins(0, 0, 0, 0);
                    playerView.setLayoutParams(playerViewParams);
                }
            }
        );
    }

    // function to get default height and width of the screen

    /**
     * This method converts dp unit to equivalent pixels, depending on device
     * density.
     *
     * @param dp A value in dp (density independent pixels) unit. Which we need to
     *           convert into pixels
     * @return A float value to represent px equivalent to dp depending on device
     *         density
     */
    public float convertDpToPixel(float dp) {
        return dp * ((float) getContext().getResources().getDisplayMetrics().densityDpi / DisplayMetrics.DENSITY_DEFAULT);
    }

    /**
     * This method converts device specific pixels to density independent pixels.
     *
     * @param px A value in px (pixels) unit. Which we need to convert into db
     * @return A float value to represent dp equivalent to px value
     */
    public float convertPixelsToDp(float px) {
        return px / ((float) getContext().getResources().getDisplayMetrics().densityDpi / DisplayMetrics.DENSITY_DEFAULT);
    }

    @PluginMethod
    public void setFrame(PluginCall call) {
        Log.i("CapacitorIvsPlayer", "setFrame");
        getActivity().runOnUiThread(
            new Runnable() {
                @Override
                public void run() {
                    getDisplaySize();
                    rememberRequestedFrame(call);
                    int[] frame = PlayerFrameMath.resolveFrame(requestedX, requestedY, requestedWidth, requestedHeight, size.x);
                    _setFrame(frame[0], frame[1], frame[2], frame[3]);
                    call.resolve();
                }
            }
        );
    }

    @PluginMethod
    public void getFrame(PluginCall call) {
        var layoutParams = (FrameLayout.LayoutParams) playerView.getLayoutParams();
        final JSObject ret = new JSObject();
        ret.put("x", layoutParams.leftMargin);
        ret.put("y", layoutParams.topMargin);
        ret.put("width", layoutParams.width);
        ret.put("height", layoutParams.height);
        call.resolve(ret);
    }

    @PluginMethod
    public void setMute(PluginCall call) {
        Boolean muted = call.getBoolean("muted", false);
        playerView.getPlayer().setMuted(muted);
        call.resolve();
    }

    @PluginMethod
    public void getMute(PluginCall call) {
        final JSObject ret = new JSObject();
        ret.put("muted", playerView.getPlayer().isMuted());
        call.resolve(ret);
        call.resolve();
    }

    @PluginMethod
    public void setQuality(PluginCall call) {
        String qualityName = call.getString("quality");
        // loop through qualities and find the one with the name
        Quality quality = null;
        for (var q : playerView.getPlayer().getQualities()) {
            if (q.getName().equals(qualityName)) {
                quality = q;
            }
        }
        playerView.getPlayer().setQuality(quality);
        call.resolve();
    }

    @PluginMethod
    public void getQuality(PluginCall call) {
        final JSObject ret = new JSObject();
        ret.put("quality", playerView.getPlayer().getQuality().getName());
        call.resolve();
    }

    @PluginMethod
    public void getQualities(PluginCall call) {
        final JSObject ret = new JSObject();
        var qualities = playerView.getPlayer().getQualities();
        var qualitiesArray = new JSONArray();
        for (var quality : qualities) {
            qualitiesArray.put(quality.getName());
        }
        ret.put("qualities", qualitiesArray);
        call.resolve(ret);
    }
}
