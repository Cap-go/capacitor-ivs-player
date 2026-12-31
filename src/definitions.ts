/** Build-time settings under `plugins.CapacitorIvsPlayer` in capacitor.config.ts. */
export interface CapacitorIvsPlayerConfig {
  /**
   * Compile in in-feed playback (`IvsPlayerSurface`, built on Native Surface).
   * Disabled by default. Run `bunx cap sync` and rebuild the native app after changing it.
   * The sync hook adds the native code for Swift Package Manager and Android; CocoaPods apps also add the Podfile lines from the README.
   * @default false
   */
  nativeSurface?: boolean;
}

interface CapacitorFrame {
  x: number;
  y: number;
  width: number;
  height: number;
}
export interface PluginListenerHandle {
  remove: () => Promise<void>;
}
export type CapacitorIvsPlayerState = 'IDLE' | 'BUFFERING' | 'READY' | 'PLAYING' | 'ENDED' | 'UNKNOWN';
export type CapacitorIvsPlayerBackgroundState = 'PAUSED' | 'PLAYING';
/**
 * Fatal playback error raised by one `IvsPlayerSurface`.
 */
export interface IvsPlayerSurfaceError {
  /** Identifier of the surface whose playback failed. */
  surfaceId: string;
  /** Error message from the native Amazon IVS player. */
  error: string;
  /** Error code from the native Amazon IVS player. */
  code: number;
}
export interface CapacitorIvsPlayerPlugin {
  /**
   * Frame values are CSS pixels (iOS points, Android dp) relative to the web view.
   * Omitted values follow the container the player is drawn in:
   * `x` defaults to 0, `y` to the top safe-area inset on iOS (0 on Android),
   * `width` to the container width, and `height` to 16:9 of the container width
   * (also when an explicit `width` is passed).
   * While any value is omitted, the player is laid out again automatically when the
   * container changes size (rotation, split screen, or a foldable folding or unfolding).
   * A fully explicit frame is kept as is: call `setFrame` again when your layout changes.
   *
   * @since 1.0.0
   */
  create(options: {
    url: string;
    pip?: boolean;
    title?: string;
    subtitle?: string;
    cover?: string;
    autoPlay?: boolean;
    toBack?: boolean;
    x?: number;
    y?: number;
    width?: number;

    height?: number;
  }): Promise<void>;
  start(): Promise<void>;
  /**
   * Start playback of one mounted `IvsPlayerSurface`. Prefer `IvsPlayerSurface.play()`.
   * Rejects when no surface is mounted for `surfaceId`.
   *
   * @since 9.1.0
   */
  playSurface(options: { surfaceId: string }): Promise<void>;
  /**
   * Pause playback of one mounted `IvsPlayerSurface`. Prefer `IvsPlayerSurface.pause()`.
   * Rejects when no surface is mounted for `surfaceId`.
   *
   * @since 9.1.0
   */
  pauseSurface(options: { surfaceId: string }): Promise<void>;
  cast(): Promise<void>;
  getCastStatus(): Promise<{ isActive: boolean }>;
  pause(): Promise<void>;
  delete(): Promise<void>;
  getUrl(): Promise<{ url: string }>;
  getState(): Promise<{ state: CapacitorIvsPlayerState }>;
  setPlayerPosition(options?: { toBack: boolean }): Promise<void>;
  getPlayerPosition(): Promise<{ toBack: boolean }>;
  setAutoQuality(options?: { autoQuality?: boolean }): Promise<void>;
  getAutoQuality(): Promise<{ autoQuality: boolean }>;
  setPip(options?: { pip?: boolean }): Promise<void>;
  getPip(): Promise<{ pip: boolean }>;
  /**
   * Set the frame of the player view, all number have to be positive and integers.
   * Frame values are CSS pixels (iOS points, Android dp) relative to the web view.
   * Omitted values follow the container the player is drawn in:
   * `x` defaults to 0, `y` to the top safe-area inset on iOS (0 on Android),
   * `width` to the container width, and `height` to 16:9 of the container width
   * (also when an explicit `width` is passed).
   * While any value is omitted, the player is laid out again automatically when the
   * container changes size (rotation, split screen, or a foldable folding or unfolding).
   * A fully explicit frame is kept as is: call `setFrame` again when your layout changes.
   *
   * @param options {x: number, y: number, width: number, height: number}
   * @returns
   * @since 1.0.0
   */
  setFrame(options?: { x?: number; y?: number; width?: number; height?: number }): Promise<void>;
  getFrame(): Promise<CapacitorFrame>;
  setBackgroundState(options: { backgroundState: CapacitorIvsPlayerBackgroundState }): Promise<void>;
  getBackgroundState(): Promise<{
    backgroundState: CapacitorIvsPlayerBackgroundState;
  }>;
  setMute(options?: { muted?: boolean }): Promise<void>;
  getMute(): Promise<{ mute: boolean }>;
  setQuality(options?: { quality: string }): Promise<void>;
  getQuality(): Promise<{ quality: string }>;
  getQualities(): Promise<{ qualities: string[] }>;

  /**
   * Get the native Capacitor plugin version
   *
   * @returns {Promise<{ id: string }>} an Promise with version for this device
   * @throws An error if the something went wrong
   */
  getPluginVersion(): Promise<{ version: string }>;
  /**
   * Listen for start pip
   *
   * @since 1.0.0
   */
  addListener(eventName: 'startPip', listenerFunc: () => void): Promise<PluginListenerHandle>;
  /**
   * Listen for stop pip
   *
   * @since 1.0.0
   */
  addListener(eventName: 'stopPip', listenerFunc: () => void): Promise<PluginListenerHandle>;
  /**
   * Listen for expend pip
   *
   * @since 1.0.0
   */
  addListener(eventName: 'expandPip', listenerFunc: () => void): Promise<PluginListenerHandle>;
  /**
   * Listen for close pip
   *
   * @since 1.0.0
   */
  addListener(eventName: 'closePip', listenerFunc: () => void): Promise<PluginListenerHandle>;
  /**
   * Listen for state changes
   *
   * @since 1.0.0
   */
  addListener(
    eventName: 'onState',
    listenerFunc: (data: { state: CapacitorIvsPlayerState }) => void,
  ): Promise<PluginListenerHandle>;
  /**
   * Listen for cue changes
   *
   * @since 1.0.0
   */
  addListener(eventName: 'onCues', listenerFunc: (data: { cues: string }) => void): Promise<PluginListenerHandle>;
  /**
   * Listen for duration changes
   *
   * @since 1.0.0
   */
  addListener(
    eventName: 'onDuration',
    listenerFunc: (data: { duration: number }) => void,
  ): Promise<PluginListenerHandle>;
  /**
   * Listen for errors
   *
   * @since 1.0.0
   */
  addListener(eventName: 'onError', listenerFunc: (data: { error: string }) => void): Promise<PluginListenerHandle>;
  /**
   * Listen for playback errors of every mounted `IvsPlayerSurface`.
   * Use the `onError` option of `IvsPlayerSurface` to listen to a single surface.
   *
   * @since 9.1.0
   */
  addListener(
    eventName: 'onSurfaceError',
    listenerFunc: (data: IvsPlayerSurfaceError) => void,
  ): Promise<PluginListenerHandle>;
  /**
   * Listen for rebuffering
   *
   * @since 1.0.0
   */
  addListener(eventName: 'onRebuffering', listenerFunc: () => void): Promise<PluginListenerHandle>;
  /**
   * Listen for position changes
   *
   * @since 1.0.0
   */
  addListener(
    eventName: 'onSeekCompleted',
    listenerFunc: (data: { position: number }) => void,
  ): Promise<PluginListenerHandle>;
  /**
   * Listen for video size changes
   *
   * @since 1.0.0
   */
  addListener(
    eventName: 'onVideoSize',
    listenerFunc: (data: { width: number; height: number }) => void,
  ): Promise<PluginListenerHandle>;
  /**
   * Listen for quality changes
   *
   * @since 1.0.0
   */
  addListener(eventName: 'onQuality', listenerFunc: (data: { quality: string }) => void): Promise<PluginListenerHandle>;
  /**
   * Listen for cast status changes
   *
   * @since 1.0.0
   */
  addListener(
    eventName: 'onCastStatus',
    listenerFunc: (data: { isActive: boolean }) => void,
  ): Promise<PluginListenerHandle>;
  /**
   * Remove all listeners for this plugin.
   *
   * @since 1.0.0
   */
  removeAllListeners(): Promise<void>;
}
