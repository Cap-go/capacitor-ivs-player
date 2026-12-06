// @capgo/capacitor-updater has no Capacitor 9 release yet. No-op stand-in for the example app until it does.
const CapacitorUpdater = {
  notifyAppReady: async () => undefined,
};
import { Capacitor } from '@capacitor/core';
// import { Camera } from '@capacitor/camera';
import { SplashScreen } from '@capacitor/splash-screen';
import { CapacitorIvsPlayer } from '@capgo/capacitor-ivs-player';

const STREAM_URL =
  'https://d6hwdeiig07o4.cloudfront.net/ivs/956482054022/cTo5UpKS07do/2020-07-13T22-54-42.188Z/OgRXMLtq8M11/media/hls/master.m3u8';

window.customElements.define(
  'capacitor-welcome',
  class extends HTMLElement {
    constructor() {
      super();
      SplashScreen.hide();

      const root = this.attachShadow({ mode: 'open' });

      root.innerHTML = `
    <style>
      :host {
        --bg: #f4f6fa;
        --surface: #ffffff;
        --text: #1d2330;
        --muted: #5b6475;
        --accent: #2f6fdb;
        --accent-text: #ffffff;
        --border: #d9dee8;
        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
        color: var(--text);
        display: block;
        /* No page background: the native player sits behind the transparent web view (toBack). */
        background: transparent;
      }
      @media (prefers-color-scheme: dark) {
        :host {
          --bg: #0f1218;
          --surface: #1a1f29;
          --text: #e8ecf3;
          --muted: #a3acbd;
          --accent: #5b93f0;
          --accent-text: #0b0e14;
          --border: #2c3341;
        }
      }
      * { box-sizing: border-box; }
      .app {
        height: 100vh;
        height: 100dvh;
        display: flex;
        flex-direction: column;
        overflow: hidden;
      }
      header {
        flex: none;
        background: var(--accent);
        color: var(--accent-text);
        /* Clear the status bar, notch and the iPhone Duo cover camera. */
        padding: calc(env(safe-area-inset-top) + 10px) calc(env(safe-area-inset-right) + 16px) 10px
          calc(env(safe-area-inset-left) + 16px);
      }
      header h1 {
        margin: 0;
        font-size: 1rem;
        font-weight: 600;
        letter-spacing: 0.02em;
        /* Keep the title clear of a top-right camera cluster. */
        max-width: calc(100% - 64px);
      }
      .layout {
        flex: 1;
        min-height: 0;
        width: 100%;
        max-width: 1200px;
        margin: 0 auto;
        display: flex;
        flex-direction: column;
      }
      .stage {
        flex: none;
        overflow: hidden;
        padding: 12px calc(env(safe-area-inset-right) + 16px) 12px calc(env(safe-area-inset-left) + 16px);
      }
      .player-slot {
        /* 16:9 that never takes more than half of a short (landscape) screen. */
        width: min(100%, calc(50vh * 16 / 9));
        width: min(100%, calc(50dvh * 16 / 9));
        aspect-ratio: 16 / 9;
        margin: 0 auto;
        border-radius: 12px;
        display: flex;
        align-items: center;
        justify-content: center;
        text-align: center;
        padding: 12px;
        color: #ffffff;
        background: rgba(0, 0, 0, 0.72);
        /* Paints the page colour around the slot while leaving the slot itself see-through. */
        box-shadow: 0 0 0 200vmax var(--bg);
      }
      .player-slot.live {
        background: transparent;
        color: transparent;
      }
      .panel {
        flex: 1;
        min-height: 0;
        overflow-y: auto;
        background: var(--bg);
        padding: 4px calc(env(safe-area-inset-right) + 16px) calc(env(safe-area-inset-bottom) + 16px)
          calc(env(safe-area-inset-left) + 16px);
      }
      .panel p { margin: 0 0 12px; color: var(--muted); font-size: 0.9rem; line-height: 1.4; }
      .buttons {
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
        gap: 8px;
      }
      button {
        min-height: 44px;
        padding: 10px 12px;
        border: 0;
        border-radius: 8px;
        background: var(--accent);
        color: var(--accent-text);
        font: inherit;
        font-size: 0.9rem;
        cursor: pointer;
      }
      pre {
        margin: 12px 0 0;
        padding: 10px;
        min-height: 3em;
        border: 1px solid var(--border);
        border-radius: 8px;
        background: var(--surface);
        color: var(--text);
        font-size: 0.75rem;
        white-space: pre-wrap;
        overflow-wrap: anywhere;
      }
      /* Wide screens (unfolded foldables, tablets, landscape): player on the left, controls on the right. */
      @media (min-width: 600px) and (min-aspect-ratio: 1 / 1) {
        .layout { flex-direction: row; }
        /* The stage fills the height left under the header; size the slot from it. */
        .stage { flex: 3 1 0; min-width: 0; padding-right: 8px; container-type: size; }
        /* Stay 16:9 and never taller than the stage (fallback first for engines without container units). */
        .player-slot {
          width: min(100%, calc((100vh - 96px) * 16 / 9));
          width: min(100%, calc(100cqh * 16 / 9));
        }
        .panel { flex: 2 1 0; min-width: 260px; padding-top: 12px; padding-left: 8px; }
      }
    </style>
    <div class="app">
      <header><h1>IVS Player example</h1></header>
      <div class="layout">
        <section class="stage">
          <div class="player-slot" id="player-slot">Tap "Create stream" to load the sample stream here.</div>
        </section>
        <section class="panel">
          <p>The native player is drawn behind the web view and kept on the video slot with setFrame, also after a fold, unfold or rotation.</p>
          <div class="buttons">
            <button id="create-stream">Create stream</button>
            <button id="autostart-stream">AutoStart stream</button>
            <button id="start-stream">Start</button>
            <button id="pause-stream">Pause</button>
            <button id="delete-stream">Delete</button>
            <button id="get-frame">Get frame</button>
            <button id="get-qualities">Get qualities</button>
            <button id="toggle-pip">Toggle PiP</button>
          </div>
          <pre id="log" aria-live="polite"></pre>
        </section>
      </div>
    </div>
    `;
    }

    connectedCallback() {
      const root = this.shadowRoot;
      const slot = root.querySelector('#player-slot');
      const logEl = root.querySelector('#log');
      let playerCreated = false;

      const log = (label, value) => {
        const text = value === undefined ? label : `${label}: ${JSON.stringify(value)}`;
        console.log(text);
        logEl.textContent = text;
      };

      // Native frames use CSS pixels (iOS points, Android dp) relative to the web view.
      const slotFrame = () => {
        const rect = slot.getBoundingClientRect();
        return {
          x: Math.round(rect.left),
          y: Math.round(rect.top),
          width: Math.round(rect.width),
          height: Math.round(rect.height),
        };
      };

      let frameRequest = 0;
      const syncFrame = () => {
        if (!playerCreated) return;
        cancelAnimationFrame(frameRequest);
        frameRequest = requestAnimationFrame(() => {
          CapacitorIvsPlayer.setFrame(slotFrame()).catch((error) => log('setFrame failed', String(error)));
        });
      };
      // Fold, unfold, rotation and split screen all resize the slot.
      new ResizeObserver(syncFrame).observe(slot);
      window.addEventListener('resize', syncFrame);

      const create = async (autoPlay) => {
        await CapacitorIvsPlayer.create({ url: STREAM_URL, autoPlay, toBack: true, ...slotFrame() });
        playerCreated = true;
        slot.classList.add('live');
        // The slot may have moved (fold, rotation) while create() was pending.
        syncFrame();
        log(autoPlay ? 'Stream created and playing' : 'Stream created');
      };

      CapacitorIvsPlayer.addListener('expandPip', (res) => log('expandPip', res));
      CapacitorIvsPlayer.addListener('closePip', (res) => log('closePip', res));
      // Leaving the floating player keeps its frame: put the player back on the slot.
      CapacitorIvsPlayer.addListener('stopPip', (res) => {
        log('stopPip', res);
        syncFrame();
      });

      root.querySelector('#create-stream').addEventListener('click', () => create(false));
      root.querySelector('#autostart-stream').addEventListener('click', () => create(true));
      root.querySelector('#start-stream').addEventListener('click', () => CapacitorIvsPlayer.start());
      root.querySelector('#pause-stream').addEventListener('click', () => CapacitorIvsPlayer.pause());
      root.querySelector('#delete-stream').addEventListener('click', async () => {
        await CapacitorIvsPlayer.delete();
        playerCreated = false;
        slot.classList.remove('live');
        log('Stream deleted');
      });
      root.querySelector('#get-frame').addEventListener('click', async () => {
        log('frame', await CapacitorIvsPlayer.getFrame());
      });
      root.querySelector('#get-qualities').addEventListener('click', async () => {
        log('qualities', await CapacitorIvsPlayer.getQualities());
      });
      root.querySelector('#toggle-pip').addEventListener('click', async () => {
        const res = await CapacitorIvsPlayer.getPip();
        await CapacitorIvsPlayer.setPip({ pip: !res.pip });
        log('pip', !res.pip);
        // setPip({ pip: false }) does not emit stopPip.
        if (res.pip) syncFrame();
      });
    }
  },
);

if (Capacitor.isNativePlatform()) {
  CapacitorUpdater.notifyAppReady().catch((error) => {
    console.error('Capgo notifyAppReady failed', error);
  });
}
