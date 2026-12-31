// The IIFE build runs without a module loader, so `import()` of the external plugin must read its global.
const nativeSurfaceGlobal = {
  name: "native-surface-global",
  renderDynamicImport({ targetModuleId }) {
    if (targetModuleId !== "@capgo/capacitor-native-surface") return null;
    return { left: "Promise.resolve(", right: ").then(() => capacitorNativeSurface)" };
  },
};

export default {
  input: "dist/esm/index.js",
  output: [
    {
      file: "dist/plugin.js",
      format: "iife",
      name: "capacitorCapacitorIvsPlayer",
      globals: {
        "@capacitor/core": "capacitorExports",
      },
      plugins: [nativeSurfaceGlobal],
      sourcemap: true,
      inlineDynamicImports: true,
    },
    {
      file: "dist/plugin.cjs.js",
      format: "cjs",
      sourcemap: true,
      inlineDynamicImports: true,
    },
  ],
  external: ["@capacitor/core", "@capgo/capacitor-native-surface"],
};
