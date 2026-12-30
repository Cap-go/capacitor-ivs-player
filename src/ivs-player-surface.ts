import { NativeViewController, type NativeViewPlacement } from '@capgo/capacitor-native-surface';

/**
 * Options for mounting a scroll-linked native Amazon IVS player via
 * `@capgo/capacitor-native-surface` Mode B.
 */
export interface IvsPlayerSurfaceOptions {
  /** Amazon IVS playback URL (`.m3u8`). */
  url: string;
  /**
   * Automatically start playback once the stream becomes ready.
   *
   * @default true
   */
  autoPlay?: boolean;
  /**
   * Start playback muted.
   *
   * @default false
   */
  muted?: boolean;
  /**
   * Initial audio volume in the range `[0, 1]`.
   */
  volume?: number;
  /**
   * Enable inline Picture-in-Picture support on iOS when available.
   *
   * @default false
   */
  pip?: boolean;
  /**
   * Enclosing overflow scroll container (`overflow-y: auto`) for iOS `same-layer` embedding
   * and viewport clipping.
   */
  scrollContainer?: HTMLElement | null;
  /**
   * Mode B native view placement strategy.
   *
   * @default 'same-layer'
   */
  placement?: NativeViewPlacement;
  /** Optional custom surface identifier. */
  surfaceId?: string;
}

/**
 * Mode B scroll-linked Amazon IVS player host backed by `@capgo/capacitor-native-surface`.
 *
 * Mounts a real native `IVSPlayerView` (iOS) / `PlayerView` (Android) synchronized to a DOM
 * placeholder (`same-layer` by default) so live IVS streams embed cleanly inside DOM feeds and
 * cards without the `toBack` transparent-WebView hack, while preserving native IVS decoding and
 * Picture-in-Picture.
 */
export class IvsPlayerSurface {
  public readonly surfaceId: string;
  private readonly controller: NativeViewController;

  constructor(element: HTMLElement, options: IvsPlayerSurfaceOptions) {
    const providerOptions: Record<string, string> = {
      url: options.url,
      autoPlay: (options.autoPlay ?? true) ? 'true' : 'false',
      muted: (options.muted ?? false) ? 'true' : 'false',
    };

    if (options.volume !== undefined && Number.isFinite(options.volume)) {
      const clamped = Math.min(1, Math.max(0, options.volume));
      providerOptions.volume = String(clamped);
    }
    if (options.pip !== undefined) {
      providerOptions.pip = options.pip ? 'true' : 'false';
    }

    this.controller = new NativeViewController(element, {
      surfaceId: options.surfaceId,
      viewType: 'ivs-player',
      placement: options.placement ?? 'same-layer',
      scrollContainer: options.scrollContainer,
      options: providerOptions,
    });
    this.surfaceId = this.controller.surfaceId;
  }

  /**
   * Mount the native Amazon IVS player view onto the DOM placeholder.
   */
  public async mount(): Promise<NativeViewPlacement> {
    return this.controller.mount();
  }

  /**
   * Show or hide the native player view without destroying playback state.
   */
  public async setVisible(visible: boolean): Promise<void> {
    await this.controller.setVisible(visible);
  }

  /**
   * Re-synchronize the native player geometry and clipping bounds with the DOM placeholder.
   */
  public async syncGeometry(): Promise<void> {
    await this.controller.syncGeometry();
  }

  /**
   * Unmount and destroy the native IVS player view and detach DOM observers.
   */
  public async unmount(): Promise<void> {
    await this.controller.unmount();
  }
}
