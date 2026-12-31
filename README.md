# @capgo/capacitor-ivs-player

Play Amazon IVS live streams in your Capacitor app with the native IVS player on iOS and Android, including picture in picture and playback events.

<a href="https://capgo.app/?ref=plugin_ivs_player"><img src="https://capgo.app/readme-banner.svg?repo=Cap-go/capacitor-ivs-player" alt="Capgo - Build Capacitor apps with AI, ship updates instantly" /></a>

<div align="center">
  <p><b>Capgo</b>: push fixes to your Capacitor users in minutes, build signed iOS and Android apps without a Mac, and roll back in one click.</p>
  <h2><a href="https://capgo.app/register/?ref=plugin_ivs_player">➡️ Get started for free</a></h2>
  <p>14-day free trial</p>
</div>

> 🤖 **Building with an AI coding agent?** Install [Capgo skills](https://capgo.app/skills/?ref=plugin_ivs_player) so Claude Code, Codex, Cursor, Copilot, or Gemini CLI know how to install and use `@capgo/capacitor-ivs-player` in your Capacitor app: `npx skills add Cap-go/capgo-skills`. Then ask your agent: *"Add @capgo/capacitor-ivs-player to my Capacitor app and wire it up."* [Agent setup guides](https://capgo.app/agents/?ref=plugin_ivs_player) · [Hosted MCP](https://capgo.app/docs/ai/mcp/?ref=plugin_ivs_player)

<p align="center">
  <img src="https://raw.githubusercontent.com/Cap-go/capacitor-ivs-player/main/assets/github-social-preview.png" alt="@capgo/capacitor-ivs-player for Capacitor apps" width="300" />
</p>

## Built and maintained with AI

We build, improve and fix our plugins with heavy use of AI, so issues usually get fixed in under a day and pull requests get feedback the same day. A human still reviews, tests and merges 50+ pull requests daily.

- Most plugin issues get a fix pull request the same day, often within a couple of hours, and are usually resolved in one to two days.
- Every pull request goes through our AI review system, usually within minutes.
- Our AI pre-checks tests, code review, conventions and security, then a human reviews, tests and merges.
- A human, Martin, reviews, tests and merges 50+ pull requests every day.
- In the last 90 days, 95% of plugin issues were resolved.

[Learn more about how we build with AI](https://capgo.app/docs/plugins/ai-engineering/)

## Key features

- **Foldable ready**: tested on iPhone Duo. See [Foldables, tablets and split screen](#foldables-tablets-and-split-screen).
- **Player**: `create()` with a stream URL, then `start()`, `pause()` and `delete()`.
- **Layout**: `setFrame()` and `setPlayerPosition()` place the native player in front of or behind your web UI.
- **In-feed native surface (Mode B)**: `IvsPlayerSurface` mounts a scroll-linked native IVS player inside DOM feeds and cards via `@capgo/capacitor-native-surface` (`same-layer` placement), with `play()`, `pause()` and per-surface errors, without the `toBack` transparent-WebView hack.
- **Picture in picture**: `setPip()` with `startPip`, `stopPip` and `closePip` events.
- **Quality**: `setAutoQuality()` and quality change events.
- **Playback events**: state, duration, cues, rebuffering, seek and error listeners.
- **Platforms**: iOS and Android. Uses the Amazon IVS player SDKs. Not available on web.

## Documentation

The most complete doc is available here: https://capgo.app/docs/plugins/ivs-player/

## Compatibility

| Plugin version | Capacitor compatibility | Maintained |
| -------------- | ----------------------- | ---------- |
| v9.\*.\* | v9.\*.\* | ✅ |
| v8.\*.\* | v8.\*.\* | On demand |
| v7.\*.\*       | v7.\*.\*                | On demand   |
| v6.\*.\*       | v6.\*.\*                | ❌          |
| v5.\*.\*       | v5.\*.\*                | ❌          |

> **Note:** The major version of this plugin follows the major version of Capacitor. Use the version that matches your Capacitor installation (e.g., plugin v9 for Capacitor 9). Only the latest major version is actively maintained.

## Migrating from v8 to v9

v9 of `@capgo/capacitor-ivs-player` targets Capacitor 9. Update Capacitor and this plugin together, then sync the native projects:

```bash
npm install @capacitor/core@^9.0.0 @capacitor/cli@^9.0.0 @capacitor/ios@^9.0.0 @capacitor/android@^9.0.0 @capgo/capacitor-ivs-player@^9.0.0
npx cap sync
```

Capacitor 9 needs Node.js 24+, iOS 16+ (Xcode 27) and Android minSdk 26 / compileSdk 37. Follow the official [Capacitor 9 update guide](https://capacitorjs.com/docs/updating/9-0) for the app side changes.

No plugin API was removed: the JavaScript API of v9 is the same as v8.

## Foldables, tablets and split screen

Relayout on fold, unfold and rotation follows the latest frame you set, whether it came from `create()` or a later `setFrame()`. If that frame leaves out at least one of `x`, `y`, `width` or `height`, the player re-lays out on its own; if it gives all four, call `setFrame` again after the size changes. On Android, a `setFrame` call made while the in-app floating (PiP) player is shown is not applied, so call `setFrame` again once the floating player is gone: after the `stopPip` event when the user expands or closes it, or after your own `setPip({ pip: false })` call resolves (that call does not emit `stopPip`).

- **iPhone Duo**: tested on the iPhone Duo simulator (iOS 27.2) on the folded cover screen, the unfolded inner screen, and through a live fold and unfold.
- **Android foldables (Galaxy Z Fold, Pixel Fold), tablets and multi-window**: default frames and the in-app floating player follow the container's live size.

## Install

You can use our AI-Assisted Setup to install the plugin. Add the Capgo skills to your AI tool using the following command:

```bash
npx skills add https://github.com/cap-go/capacitor-skills --skill capacitor-plugins
```

Then use the following prompt:

```text
Use the `capacitor-plugins` skill from `cap-go/capacitor-skills` to install the `@capgo/capacitor-ivs-player` plugin in my project.
```

If you prefer Manual Setup, install the plugin by running the following commands and follow the platform-specific instructions below:

```bash
npm install @capgo/capacitor-ivs-player
npx cap sync
```

## In-feed streams with Native Surface (Mode B)

Turn it on in your Capacitor config, then sync. Nothing else to install or edit: the sync hook adds the native code on iOS and Android.

```ts
import type { CapacitorConfig } from '@capacitor/cli';
import type { CapacitorIvsPlayerConfig } from '@capgo/capacitor-ivs-player';

const config: CapacitorConfig = {
  plugins: {
    CapacitorIvsPlayer: {
      nativeSurface: true,
    } satisfies CapacitorIvsPlayerConfig,
  },
};

export default config;
```

```sh
bunx cap sync
```

With CocoaPods, the sync hook cannot edit your Podfile, so also add these lines to your app target in `ios/App/Podfile`, then run `bunx cap sync ios` again (Swift Package Manager and Android need nothing more):

```ruby
pod 'CapgoCapacitorNativeSurface', :path => '../../node_modules/@capgo/capacitor-native-surface'
pod 'CapgoIvsPlayer/NativeSurface', :path => '../../node_modules/@capgo/capacitor-ivs-player'
```

Upgrading from a setup that installed `@capgo/capacitor-native-surface` in your app: set `nativeSurface: true` before you sync (Swift Package Manager builds leave Native Surface out without it), and remove `@capgo/capacitor-native-surface` from your app's `package.json` or update it to 9.1.0 or later.

Apps that only use the `CapacitorIvsPlayer` API leave it off and ship no extra code.

`IvsPlayerSurface` mounts a **real native** Amazon IVS `IVSPlayerView` (iOS) / `PlayerView` (Android) synchronized to a DOM placeholder using `@capgo/capacitor-native-surface` **Mode B** (`same-layer` by default). Live IVS streams scroll naturally inside DOM feeds and cards without requiring the `toBack` transparent-WebView hack, while preserving native IVS hardware decoding and Picture-in-Picture.

```typescript
import { IvsPlayerSurface } from '@capgo/capacitor-ivs-player';

const feedScroll = document.querySelector<HTMLElement>('.feed-scroll');
const slotEl = document.querySelector<HTMLElement>('.ivs-player-slot')!;

const playerSurface = new IvsPlayerSurface(slotEl, {
  url: 'https://fcc3ddae59ed.us-west-2.playback.live-video.net/api/video/v1/us-west-2.893648527354.channel.DmumNckWFTqz.m3u8',
  autoPlay: true,
  muted: false,
  volume: 1,
  scrollContainer: feedScroll,
  // Fatal player errors of this surface only, e.g. an expired stream URL
  onError: ({ error, code }) => console.error('Stream failed', code, error),
});

// Mounts a native IVS player inside the scroll container (`same-layer` on iOS, clipped overlay on Android)
await playerSurface.mount();

// Control playback of this surface (call `play()` yourself when `autoPlay` is false)
await playerSurface.pause();
await playerSurface.play();

// Temporarily hide behind a modal without destroying the player
await playerSurface.setVisible(false);
await playerSurface.setVisible(true);

// Force geometry sync after manual DOM layout changes
await playerSurface.syncGeometry();

// Clean up when the feed item unmounts
await playerSurface.unmount();
```

After an error, call `unmount()` then `mount()` to retry with a fresh player. If `mount()` itself rejects, just call `mount()` again. On web `mount()` rejects with code `UNAVAILABLE`, so fall back to a web player there. To observe every surface at once, use `CapacitorIvsPlayer.addListener('onSurfaceError', ...)`.

## API

<docgen-index>

* [`create(...)`](#create)
* [`start()`](#start)
* [`playSurface(...)`](#playsurface)
* [`pauseSurface(...)`](#pausesurface)
* [`cast()`](#cast)
* [`getCastStatus()`](#getcaststatus)
* [`pause()`](#pause)
* [`delete()`](#delete)
* [`getUrl()`](#geturl)
* [`getState()`](#getstate)
* [`setPlayerPosition(...)`](#setplayerposition)
* [`getPlayerPosition()`](#getplayerposition)
* [`setAutoQuality(...)`](#setautoquality)
* [`getAutoQuality()`](#getautoquality)
* [`setPip(...)`](#setpip)
* [`getPip()`](#getpip)
* [`setFrame(...)`](#setframe)
* [`getFrame()`](#getframe)
* [`setBackgroundState(...)`](#setbackgroundstate)
* [`getBackgroundState()`](#getbackgroundstate)
* [`setMute(...)`](#setmute)
* [`getMute()`](#getmute)
* [`setQuality(...)`](#setquality)
* [`getQuality()`](#getquality)
* [`getQualities()`](#getqualities)
* [`getPluginVersion()`](#getpluginversion)
* [`addListener('startPip', ...)`](#addlistenerstartpip-)
* [`addListener('stopPip', ...)`](#addlistenerstoppip-)
* [`addListener('expandPip', ...)`](#addlistenerexpandpip-)
* [`addListener('closePip', ...)`](#addlistenerclosepip-)
* [`addListener('onState', ...)`](#addlisteneronstate-)
* [`addListener('onCues', ...)`](#addlisteneroncues-)
* [`addListener('onDuration', ...)`](#addlisteneronduration-)
* [`addListener('onError', ...)`](#addlisteneronerror-)
* [`addListener('onSurfaceError', ...)`](#addlisteneronsurfaceerror-)
* [`addListener('onRebuffering', ...)`](#addlisteneronrebuffering-)
* [`addListener('onSeekCompleted', ...)`](#addlisteneronseekcompleted-)
* [`addListener('onVideoSize', ...)`](#addlisteneronvideosize-)
* [`addListener('onQuality', ...)`](#addlisteneronquality-)
* [`addListener('onCastStatus', ...)`](#addlisteneroncaststatus-)
* [`removeAllListeners()`](#removealllisteners)
* [Interfaces](#interfaces)
* [Type Aliases](#type-aliases)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### create(...)

```typescript
create(options: { url: string; pip?: boolean; title?: string; subtitle?: string; cover?: string; autoPlay?: boolean; toBack?: boolean; x?: number; y?: number; width?: number; height?: number; }) => Promise<void>
```

Frame values are CSS pixels (iOS points, Android dp) relative to the web view.
Omitted values follow the container the player is drawn in:
`x` defaults to 0, `y` to the top safe-area inset on iOS (0 on Android),
`width` to the container width, and `height` to 16:9 of the container width
(also when an explicit `width` is passed).
While any value is omitted, the player is laid out again automatically when the
container changes size (rotation, split screen, or a foldable folding or unfolding).
A fully explicit frame is kept as is: call `setFrame` again when your layout changes.

| Param         | Type                                                                                                                                                                                           |
| ------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **`options`** | <code>{ url: string; pip?: boolean; title?: string; subtitle?: string; cover?: string; autoPlay?: boolean; toBack?: boolean; x?: number; y?: number; width?: number; height?: number; }</code> |

**Since:** 1.0.0

--------------------


### start()

```typescript
start() => Promise<void>
```

--------------------


### playSurface(...)

```typescript
playSurface(options: { surfaceId: string; }) => Promise<void>
```

Start playback of one mounted `IvsPlayerSurface`. Prefer `IvsPlayerSurface.play()`.
Rejects when no surface is mounted for `surfaceId`.

| Param         | Type                                |
| ------------- | ----------------------------------- |
| **`options`** | <code>{ surfaceId: string; }</code> |

**Since:** 9.1.0

--------------------


### pauseSurface(...)

```typescript
pauseSurface(options: { surfaceId: string; }) => Promise<void>
```

Pause playback of one mounted `IvsPlayerSurface`. Prefer `IvsPlayerSurface.pause()`.
Rejects when no surface is mounted for `surfaceId`.

| Param         | Type                                |
| ------------- | ----------------------------------- |
| **`options`** | <code>{ surfaceId: string; }</code> |

**Since:** 9.1.0

--------------------


### cast()

```typescript
cast() => Promise<void>
```

--------------------


### getCastStatus()

```typescript
getCastStatus() => Promise<{ isActive: boolean; }>
```

**Returns:** <code>Promise&lt;{ isActive: boolean; }&gt;</code>

--------------------


### pause()

```typescript
pause() => Promise<void>
```

--------------------


### delete()

```typescript
delete() => Promise<void>
```

--------------------


### getUrl()

```typescript
getUrl() => Promise<{ url: string; }>
```

**Returns:** <code>Promise&lt;{ url: string; }&gt;</code>

--------------------


### getState()

```typescript
getState() => Promise<{ state: CapacitorIvsPlayerState; }>
```

**Returns:** <code>Promise&lt;{ state: <a href="#capacitorivsplayerstate">CapacitorIvsPlayerState</a>; }&gt;</code>

--------------------


### setPlayerPosition(...)

```typescript
setPlayerPosition(options?: { toBack: boolean; } | undefined) => Promise<void>
```

| Param         | Type                              |
| ------------- | --------------------------------- |
| **`options`** | <code>{ toBack: boolean; }</code> |

--------------------


### getPlayerPosition()

```typescript
getPlayerPosition() => Promise<{ toBack: boolean; }>
```

**Returns:** <code>Promise&lt;{ toBack: boolean; }&gt;</code>

--------------------


### setAutoQuality(...)

```typescript
setAutoQuality(options?: { autoQuality?: boolean | undefined; } | undefined) => Promise<void>
```

| Param         | Type                                    |
| ------------- | --------------------------------------- |
| **`options`** | <code>{ autoQuality?: boolean; }</code> |

--------------------


### getAutoQuality()

```typescript
getAutoQuality() => Promise<{ autoQuality: boolean; }>
```

**Returns:** <code>Promise&lt;{ autoQuality: boolean; }&gt;</code>

--------------------


### setPip(...)

```typescript
setPip(options?: { pip?: boolean | undefined; } | undefined) => Promise<void>
```

| Param         | Type                            |
| ------------- | ------------------------------- |
| **`options`** | <code>{ pip?: boolean; }</code> |

--------------------


### getPip()

```typescript
getPip() => Promise<{ pip: boolean; }>
```

**Returns:** <code>Promise&lt;{ pip: boolean; }&gt;</code>

--------------------


### setFrame(...)

```typescript
setFrame(options?: { x?: number | undefined; y?: number | undefined; width?: number | undefined; height?: number | undefined; } | undefined) => Promise<void>
```

Set the frame of the player view, all number have to be positive and integers.
Frame values are CSS pixels (iOS points, Android dp) relative to the web view.
Omitted values follow the container the player is drawn in:
`x` defaults to 0, `y` to the top safe-area inset on iOS (0 on Android),
`width` to the container width, and `height` to 16:9 of the container width
(also when an explicit `width` is passed).
While any value is omitted, the player is laid out again automatically when the
container changes size (rotation, split screen, or a foldable folding or unfolding).
A fully explicit frame is kept as is: call `setFrame` again when your layout changes.

| Param         | Type                                                                      | Description                                         |
| ------------- | ------------------------------------------------------------------------- | --------------------------------------------------- |
| **`options`** | <code>{ x?: number; y?: number; width?: number; height?: number; }</code> | : number, y: number, width: number, height: number} |

**Since:** 1.0.0

--------------------


### getFrame()

```typescript
getFrame() => Promise<CapacitorFrame>
```

**Returns:** <code>Promise&lt;<a href="#capacitorframe">CapacitorFrame</a>&gt;</code>

--------------------


### setBackgroundState(...)

```typescript
setBackgroundState(options: { backgroundState: CapacitorIvsPlayerBackgroundState; }) => Promise<void>
```

| Param         | Type                                                                                                                  |
| ------------- | --------------------------------------------------------------------------------------------------------------------- |
| **`options`** | <code>{ backgroundState: <a href="#capacitorivsplayerbackgroundstate">CapacitorIvsPlayerBackgroundState</a>; }</code> |

--------------------


### getBackgroundState()

```typescript
getBackgroundState() => Promise<{ backgroundState: CapacitorIvsPlayerBackgroundState; }>
```

**Returns:** <code>Promise&lt;{ backgroundState: <a href="#capacitorivsplayerbackgroundstate">CapacitorIvsPlayerBackgroundState</a>; }&gt;</code>

--------------------


### setMute(...)

```typescript
setMute(options?: { muted?: boolean | undefined; } | undefined) => Promise<void>
```

| Param         | Type                              |
| ------------- | --------------------------------- |
| **`options`** | <code>{ muted?: boolean; }</code> |

--------------------


### getMute()

```typescript
getMute() => Promise<{ mute: boolean; }>
```

**Returns:** <code>Promise&lt;{ mute: boolean; }&gt;</code>

--------------------


### setQuality(...)

```typescript
setQuality(options?: { quality: string; } | undefined) => Promise<void>
```

| Param         | Type                              |
| ------------- | --------------------------------- |
| **`options`** | <code>{ quality: string; }</code> |

--------------------


### getQuality()

```typescript
getQuality() => Promise<{ quality: string; }>
```

**Returns:** <code>Promise&lt;{ quality: string; }&gt;</code>

--------------------


### getQualities()

```typescript
getQualities() => Promise<{ qualities: string[]; }>
```

**Returns:** <code>Promise&lt;{ qualities: string[]; }&gt;</code>

--------------------


### getPluginVersion()

```typescript
getPluginVersion() => Promise<{ version: string; }>
```

Get the native Capacitor plugin version

**Returns:** <code>Promise&lt;{ version: string; }&gt;</code>

--------------------


### addListener('startPip', ...)

```typescript
addListener(eventName: 'startPip', listenerFunc: () => void) => Promise<PluginListenerHandle>
```

Listen for start pip

| Param              | Type                       |
| ------------------ | -------------------------- |
| **`eventName`**    | <code>'startPip'</code>    |
| **`listenerFunc`** | <code>() =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('stopPip', ...)

```typescript
addListener(eventName: 'stopPip', listenerFunc: () => void) => Promise<PluginListenerHandle>
```

Listen for stop pip

| Param              | Type                       |
| ------------------ | -------------------------- |
| **`eventName`**    | <code>'stopPip'</code>     |
| **`listenerFunc`** | <code>() =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('expandPip', ...)

```typescript
addListener(eventName: 'expandPip', listenerFunc: () => void) => Promise<PluginListenerHandle>
```

Listen for expend pip

| Param              | Type                       |
| ------------------ | -------------------------- |
| **`eventName`**    | <code>'expandPip'</code>   |
| **`listenerFunc`** | <code>() =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('closePip', ...)

```typescript
addListener(eventName: 'closePip', listenerFunc: () => void) => Promise<PluginListenerHandle>
```

Listen for close pip

| Param              | Type                       |
| ------------------ | -------------------------- |
| **`eventName`**    | <code>'closePip'</code>    |
| **`listenerFunc`** | <code>() =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onState', ...)

```typescript
addListener(eventName: 'onState', listenerFunc: (data: { state: CapacitorIvsPlayerState; }) => void) => Promise<PluginListenerHandle>
```

Listen for state changes

| Param              | Type                                                                                                       |
| ------------------ | ---------------------------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'onState'</code>                                                                                     |
| **`listenerFunc`** | <code>(data: { state: <a href="#capacitorivsplayerstate">CapacitorIvsPlayerState</a>; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onCues', ...)

```typescript
addListener(eventName: 'onCues', listenerFunc: (data: { cues: string; }) => void) => Promise<PluginListenerHandle>
```

Listen for cue changes

| Param              | Type                                              |
| ------------------ | ------------------------------------------------- |
| **`eventName`**    | <code>'onCues'</code>                             |
| **`listenerFunc`** | <code>(data: { cues: string; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onDuration', ...)

```typescript
addListener(eventName: 'onDuration', listenerFunc: (data: { duration: number; }) => void) => Promise<PluginListenerHandle>
```

Listen for duration changes

| Param              | Type                                                  |
| ------------------ | ----------------------------------------------------- |
| **`eventName`**    | <code>'onDuration'</code>                             |
| **`listenerFunc`** | <code>(data: { duration: number; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onError', ...)

```typescript
addListener(eventName: 'onError', listenerFunc: (data: { error: string; }) => void) => Promise<PluginListenerHandle>
```

Listen for errors

| Param              | Type                                               |
| ------------------ | -------------------------------------------------- |
| **`eventName`**    | <code>'onError'</code>                             |
| **`listenerFunc`** | <code>(data: { error: string; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onSurfaceError', ...)

```typescript
addListener(eventName: 'onSurfaceError', listenerFunc: (data: IvsPlayerSurfaceError) => void) => Promise<PluginListenerHandle>
```

Listen for playback errors of every mounted `IvsPlayerSurface`.
Use the `onError` option of `IvsPlayerSurface` to listen to a single surface.

| Param              | Type                                                                                       |
| ------------------ | ------------------------------------------------------------------------------------------ |
| **`eventName`**    | <code>'onSurfaceError'</code>                                                              |
| **`listenerFunc`** | <code>(data: <a href="#ivsplayersurfaceerror">IvsPlayerSurfaceError</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 9.1.0

--------------------


### addListener('onRebuffering', ...)

```typescript
addListener(eventName: 'onRebuffering', listenerFunc: () => void) => Promise<PluginListenerHandle>
```

Listen for rebuffering

| Param              | Type                         |
| ------------------ | ---------------------------- |
| **`eventName`**    | <code>'onRebuffering'</code> |
| **`listenerFunc`** | <code>() =&gt; void</code>   |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onSeekCompleted', ...)

```typescript
addListener(eventName: 'onSeekCompleted', listenerFunc: (data: { position: number; }) => void) => Promise<PluginListenerHandle>
```

Listen for position changes

| Param              | Type                                                  |
| ------------------ | ----------------------------------------------------- |
| **`eventName`**    | <code>'onSeekCompleted'</code>                        |
| **`listenerFunc`** | <code>(data: { position: number; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onVideoSize', ...)

```typescript
addListener(eventName: 'onVideoSize', listenerFunc: (data: { width: number; height: number; }) => void) => Promise<PluginListenerHandle>
```

Listen for video size changes

| Param              | Type                                                               |
| ------------------ | ------------------------------------------------------------------ |
| **`eventName`**    | <code>'onVideoSize'</code>                                         |
| **`listenerFunc`** | <code>(data: { width: number; height: number; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onQuality', ...)

```typescript
addListener(eventName: 'onQuality', listenerFunc: (data: { quality: string; }) => void) => Promise<PluginListenerHandle>
```

Listen for quality changes

| Param              | Type                                                 |
| ------------------ | ---------------------------------------------------- |
| **`eventName`**    | <code>'onQuality'</code>                             |
| **`listenerFunc`** | <code>(data: { quality: string; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### addListener('onCastStatus', ...)

```typescript
addListener(eventName: 'onCastStatus', listenerFunc: (data: { isActive: boolean; }) => void) => Promise<PluginListenerHandle>
```

Listen for cast status changes

| Param              | Type                                                   |
| ------------------ | ------------------------------------------------------ |
| **`eventName`**    | <code>'onCastStatus'</code>                            |
| **`listenerFunc`** | <code>(data: { isActive: boolean; }) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 1.0.0

--------------------


### removeAllListeners()

```typescript
removeAllListeners() => Promise<void>
```

Remove all listeners for this plugin.

**Since:** 1.0.0

--------------------


### Interfaces


#### CapacitorFrame

| Prop         | Type                |
| ------------ | ------------------- |
| **`x`**      | <code>number</code> |
| **`y`**      | <code>number</code> |
| **`width`**  | <code>number</code> |
| **`height`** | <code>number</code> |


#### PluginListenerHandle

| Prop         | Type                                      |
| ------------ | ----------------------------------------- |
| **`remove`** | <code>() =&gt; Promise&lt;void&gt;</code> |


#### IvsPlayerSurfaceError

Fatal playback error raised by one `IvsPlayerSurface`.

| Prop            | Type                | Description                                      |
| --------------- | ------------------- | ------------------------------------------------ |
| **`surfaceId`** | <code>string</code> | Identifier of the surface whose playback failed. |
| **`error`**     | <code>string</code> | Error message from the native Amazon IVS player. |
| **`code`**      | <code>number</code> | Error code from the native Amazon IVS player.    |


### Type Aliases


#### CapacitorIvsPlayerState

<code>'IDLE' | 'BUFFERING' | 'READY' | 'PLAYING' | 'ENDED' | 'UNKNOWN'</code>


#### CapacitorIvsPlayerBackgroundState

<code>'PAUSED' | 'PLAYING'</code>

</docgen-api>


# Credits

This plugin was created originally for [Kick.com](https://kick.com) by [Capgo](https://capgo.app)
