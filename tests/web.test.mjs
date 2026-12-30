import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import { test } from 'node:test';

// No native bridge here: Capacitor resolves the default web implementation.
const require = createRequire(import.meta.url);
const { Capacitor } = require('@capacitor/core');
const { CapacitorIvsPlayer, IvsPlayerSurface } = require('../dist/plugin.cjs.js');

test('web rejects surface playback as unavailable', async () => {
  assert.equal(Capacitor.getPlatform(), 'web');
  await assert.rejects(CapacitorIvsPlayer.playSurface({ surfaceId: 'one' }), { code: 'UNAVAILABLE' });
  await assert.rejects(CapacitorIvsPlayer.pauseSurface({ surfaceId: 'one' }), { code: 'UNAVAILABLE' });
});

test('web rejects play and pause on an unmounted surface', async () => {
  const surface = new IvsPlayerSurface({}, { url: 'https://example.com/a.m3u8', surfaceId: 'one' });
  await assert.rejects(surface.play(), /No IVS player surface is mounted for 'one'/);
  await assert.rejects(surface.pause(), /No IVS player surface is mounted for 'one'/);
});
