import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const MODULES = ['@capacitor/core', '@capgo/capacitor-native-surface', '../dist/plugin.cjs.js'];
const PLATFORM_GLOBALS = ['Capacitor', 'CapacitorCustomPlatform'];

const unload = () => {
  for (const id of MODULES) delete require.cache[require.resolve(id)];
  for (const name of PLATFORM_GLOBALS) delete globalThis[name];
};

/**
 * Load a fresh copy of the built plugin for one platform.
 *
 * Capacitor picks its platform once, when it is first loaded. `bun test` runs every file in one
 * process, so without this the first test file would choose the platform for all of them.
 */
export function loadPlugin(platformGlobals = {}) {
  unload();
  Object.assign(globalThis, platformGlobals);
  const core = require('@capacitor/core');
  const plugin = require('../dist/plugin.cjs.js');
  return { core, plugin, unload };
}
