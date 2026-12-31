import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { after, beforeEach, test } from 'node:test';

import { loadPlugin } from './load-plugin.mjs';

// Fake native bridge, installed by loadPlugin() before @capacitor/core is loaded.
let calls = [];
let listeners = new Map();
let mountFailures = 0;
const method = (name, rtype = 'promise') => ({ name, rtype });
const bridge = {
  PluginHeaders: [
    {
      name: 'NativeSurface',
      methods: ['mountNativeView', 'updateNativeView', 'unmountNativeView'].map((name) => method(name)),
    },
    {
      name: 'CapacitorIvsPlayer',
      methods: [
        method('playSurface'),
        method('pauseSurface'),
        method('addListener', 'callback'),
        method('removeListener', 'callback'),
      ],
    },
  ],
  nativePromise: async (_plugin, name, options) => {
    calls.push({ name, options });
    if (name !== 'mountNativeView') return undefined;
    if (mountFailures > 0) {
      mountFailures -= 1;
      throw new Error('mount failed');
    }
    return { surfaceId: options.surfaceId, resolvedPlacement: 'overlay' };
  },
  nativeCallback: (_plugin, name, options, callback) => {
    if (name === 'addListener') {
      const id = `cb${Math.random()}`;
      listeners.set(id, callback);
      return Promise.resolve(id);
    }
    listeners.delete(options.callbackId);
    return Promise.resolve();
  },
};

// Loaded at the top level on purpose: no DOM global exists yet, like on a server.
assert.equal(typeof globalThis.HTMLElement, 'undefined');
const {
  plugin: { CapacitorIvsPlayer, IvsPlayerSurface },
  unload,
} = loadPlugin({ CapacitorCustomPlatform: { name: 'test' }, Capacitor: bridge });

globalThis.HTMLElement = class {};
globalThis.window = Object.assign(new EventTarget(), { innerHeight: 800, scrollX: 0, scrollY: 0 });

const element = { getBoundingClientRect: () => ({ left: 0, top: 0, width: 320, height: 180 }) };
const names = () => calls.map(({ name }) => name);
const createSurface = (options) => new IvsPlayerSurface(element, { url: 'https://example.com/a.m3u8', ...options });

after(() => {
  unload();
  delete globalThis.HTMLElement;
  delete globalThis.window;
});

beforeEach(() => {
  calls = [];
  listeners = new Map();
  mountFailures = 0;
});

test('is importable without a DOM and exposes surfaceId synchronously', () => {
  assert.equal(typeof CapacitorIvsPlayer, 'object');
  assert.match(createSurface().surfaceId, /^ivs_/);
  assert.equal(createSurface({ surfaceId: 'custom' }).surfaceId, 'custom');
});

test('retries the native mount after a rejected mount', async () => {
  mountFailures = 1;
  const surface = createSurface({ onError: () => undefined });
  await assert.rejects(surface.mount(), /mount failed/);
  assert.equal(listeners.size, 0);
  assert.equal(await surface.mount(), 'overlay');
  assert.equal(await surface.mount(), 'overlay');
  // Native Surface 9.1+ skips unmountNativeView after a rejected mount: no native view was created.
  assert.deepEqual(names(), ['mountNativeView', 'mountNativeView']);
});

test('plays and pauses its own surface once mounted', async () => {
  const surface = createSurface({ surfaceId: 'one', autoPlay: false });
  await Promise.all([surface.mount(), surface.play(), surface.pause()]);
  assert.deepEqual(names(), ['mountNativeView', 'playSurface', 'pauseSurface']);
  assert.equal(calls[0].options.options.autoPlay, 'false');
  assert.deepEqual(calls[1].options, { surfaceId: 'one' });
});

test('rejects play and pause while not mounted', async () => {
  const surface = createSurface({ surfaceId: 'one' });
  await assert.rejects(surface.play(), /No IVS player surface is mounted for 'one'/);
  await assert.rejects(surface.pause(), /No IVS player surface is mounted for 'one'/);
  assert.deepEqual(names(), []);
  await surface.mount();
  await surface.play();
  await surface.unmount();
  await assert.rejects(surface.play(), /No IVS player surface is mounted for 'one'/);
  assert.deepEqual(names(), ['mountNativeView', 'playSurface', 'unmountNativeView']);
});

test('forwards only its own errors and stops after unmount', async () => {
  const errors = [];
  const surface = createSurface({ surfaceId: 'one', onError: (error) => errors.push(error) });
  await surface.mount();
  const emit = (event) => listeners.forEach((listener) => listener(event));
  emit({ surfaceId: 'two', error: 'other', code: 1 });
  emit({ surfaceId: 'one', error: 'expired', code: 403 });
  assert.deepEqual(errors, [{ surfaceId: 'one', error: 'expired', code: 403 }]);
  await surface.unmount();
  assert.equal(listeners.size, 0);
});

test('applies visibility requested before mounting', async () => {
  const surface = createSurface();
  await surface.setVisible(false);
  await surface.mount();
  assert.equal(calls.at(-1).name, 'updateNativeView');
  assert.equal(calls.at(-1).options.visible, false);
});

test('the IIFE bundle reads native-surface from its global', () => {
  const bundle = readFileSync(new URL('../dist/plugin.js', import.meta.url), 'utf8');
  assert.match(bundle, /=> capacitorNativeSurface\)/);
  assert.doesNotMatch(bundle, /import\(/);
});
