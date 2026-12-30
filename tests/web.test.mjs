import assert from 'node:assert/strict';
import { after, test } from 'node:test';

import { loadPlugin } from './load-plugin.mjs';

// No native bridge here: Capacitor resolves the default web implementation.
const {
  core: { Capacitor, WebPlugin },
  plugin: { CapacitorIvsPlayer, IvsPlayerSurface },
  unload,
} = loadPlugin();

after(unload);

test('web rejects surface playback as unavailable', async () => {
  assert.equal(Capacitor.getPlatform(), 'web');
  await assert.rejects(CapacitorIvsPlayer.playSurface({ surfaceId: 'one' }), { code: 'UNAVAILABLE' });
  await assert.rejects(CapacitorIvsPlayer.pauseSurface({ surfaceId: 'one' }), { code: 'UNAVAILABLE' });
});

test('web rejects mount before attaching listeners and leaves the surface unmounted', async () => {
  const { addListener } = WebPlugin.prototype;
  let added = 0;
  WebPlugin.prototype.addListener = function (...args) {
    added += 1;
    return addListener.apply(this, args);
  };
  try {
    const surface = new IvsPlayerSurface(
      {},
      { url: 'https://example.com/a.m3u8', surfaceId: 'one', onError: () => undefined },
    );
    await assert.rejects(surface.mount(), { code: 'UNAVAILABLE' });
    await assert.rejects(surface.mount(), { code: 'UNAVAILABLE' });
    assert.equal(added, 0);
    await assert.rejects(surface.play(), /No IVS player surface is mounted for 'one'/);
    await surface.setVisible(false);
    await surface.syncGeometry();
    await surface.unmount();
  } finally {
    WebPlugin.prototype.addListener = addListener;
  }
});

test('web rejects play and pause on an unmounted surface', async () => {
  const surface = new IvsPlayerSurface({}, { url: 'https://example.com/a.m3u8', surfaceId: 'one' });
  await assert.rejects(surface.play(), /No IVS player surface is mounted for 'one'/);
  await assert.rejects(surface.pause(), /No IVS player surface is mounted for 'one'/);
});
