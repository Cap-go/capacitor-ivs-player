import { Capacitor, CapacitorException, ExceptionCode } from '@capacitor/core';
import type { NativeViewController, NativeViewPlacement } from '@capgo/capacitor-native-surface';

import type { IvsPlayerSurfaceError, PluginListenerHandle } from './definitions';
import { CapacitorIvsPlayer } from './plugin';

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
  /**
   * Called when the native player of this surface fails, for example when the stream URL expired.
   * To retry, call `unmount()` then `mount()`.
   */
  onError?: (error: IvsPlayerSurfaceError) => void;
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
  private readonly element: HTMLElement;
  private readonly options: IvsPlayerSurfaceOptions;
  private controller: NativeViewController | null = null;
  private placement: NativeViewPlacement | null = null;
  private errorListener: PluginListenerHandle | null = null;
  private visible = true;
  /** Runs operations one after another, so `unmount()` or `play()` can be called while mounting. */
  private queue: Promise<unknown> = Promise.resolve();

  constructor(element: HTMLElement, options: IvsPlayerSurfaceOptions) {
    this.element = element;
    this.options = { ...options };
    this.surfaceId = options.surfaceId ?? `ivs_${Math.random().toString(36).slice(2, 10)}`;
  }

  /**
   * Mount the native Amazon IVS player view onto the DOM placeholder.
   *
   * When mounting fails the surface is reset, so `mount()` can be called again.
   * Rejects with code `UNAVAILABLE` on web, where no native player exists.
   */
  public async mount(): Promise<NativeViewPlacement> {
    return this.enqueue(async () => {
      if (this.placement) return this.placement;
      // The controller would resolve a placement on web without creating a player.
      if (!Capacitor.isNativePlatform()) {
        throw new CapacitorException('IVS player surfaces are not available on web.', ExceptionCode.Unavailable);
      }
      try {
        // Loaded on demand: the module needs the DOM, and this package must stay importable on a server.
        const { NativeViewController } = await import('@capgo/capacitor-native-surface');
        const { onError } = this.options;
        if (onError) {
          this.errorListener = await CapacitorIvsPlayer.addListener('onSurfaceError', (event) => {
            if (event.surfaceId === this.surfaceId) onError(event);
          });
        }
        this.controller = new NativeViewController(this.element, {
          surfaceId: this.surfaceId,
          viewType: 'ivs-player',
          placement: this.options.placement ?? 'same-layer',
          scrollContainer: this.options.scrollContainer,
          options: this.providerOptions(),
        });
        const placement = await this.controller.mount();
        if (!this.visible) await this.controller.setVisible(false);
        this.placement = placement;
        return placement;
      } catch (error) {
        await this.reset().catch(() => undefined);
        throw error;
      }
    });
  }

  /**
   * Start playback, or resume it after `pause()`. Required when `autoPlay` is `false`.
   *
   * Rejects when the surface is not mounted.
   */
  public async play(): Promise<void> {
    await this.enqueue(async () => {
      this.assertMounted();
      await CapacitorIvsPlayer.playSurface({ surfaceId: this.surfaceId });
    });
  }

  /**
   * Pause playback without destroying the player.
   *
   * Rejects when the surface is not mounted.
   */
  public async pause(): Promise<void> {
    await this.enqueue(async () => {
      this.assertMounted();
      await CapacitorIvsPlayer.pauseSurface({ surfaceId: this.surfaceId });
    });
  }

  /**
   * Show or hide the native player view without destroying playback state.
   */
  public async setVisible(visible: boolean): Promise<void> {
    this.visible = visible;
    await this.enqueue(async () => this.controller?.setVisible(visible));
  }

  /**
   * Re-synchronize the native player geometry and clipping bounds with the DOM placeholder.
   */
  public async syncGeometry(): Promise<void> {
    await this.enqueue(async () => this.controller?.syncGeometry());
  }

  /**
   * Unmount and destroy the native IVS player view and detach DOM observers.
   */
  public async unmount(): Promise<void> {
    await this.enqueue(() => this.reset());
  }

  private assertMounted(): void {
    if (!this.placement) throw new Error(`No IVS player surface is mounted for '${this.surfaceId}'`);
  }

  private enqueue<T>(operation: () => Promise<T>): Promise<T> {
    const result = this.queue.then(operation);
    this.queue = result.catch(() => undefined);
    return result;
  }

  private async reset(): Promise<void> {
    const { controller, errorListener } = this;
    this.controller = null;
    this.placement = null;
    this.errorListener = null;
    try {
      await controller?.unmount();
    } finally {
      await errorListener?.remove();
    }
  }

  private providerOptions(): Record<string, string> {
    const { url, autoPlay = true, muted = false, volume, pip } = this.options;
    const providerOptions: Record<string, string> = {
      url,
      autoPlay: autoPlay ? 'true' : 'false',
      muted: muted ? 'true' : 'false',
    };
    if (volume !== undefined && Number.isFinite(volume)) {
      providerOptions.volume = String(Math.min(1, Math.max(0, volume)));
    }
    if (pip !== undefined) {
      providerOptions.pip = pip ? 'true' : 'false';
    }
    return providerOptions;
  }
}
