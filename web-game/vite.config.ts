import { writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { defineConfig, type Plugin } from 'vite';

// The Java service sits behind same-origin /api (ADR-14). LUNA_API points the dev and preview proxy at it.
const api = process.env['LUNA_API'] ?? 'http://127.0.0.1:18095';
const build = process.env['LUNA_BUILD'] ?? new Date().toISOString();
const proxy = { '/api': { target: api, changeOrigin: true, rewrite: (path: string) => path.replace(/^\/api/, '') } };

// version.json is revalidated on every load; a different build id means a new deploy is live.
const versionFile: Plugin = {
  name: 'luna-version-file',
  apply: 'build',
  writeBundle(options) {
    writeFileSync(resolve(options.dir ?? 'dist', 'version.json'), JSON.stringify({ build }) + '\n');
  },
};

export default defineConfig({
  define: { __LUNA_BUILD__: JSON.stringify(build) },
  server: { proxy, fs: { allow: [resolve(import.meta.dirname, '..')] } },
  preview: { proxy },
  // Phaser is one lazy chunk of about 1.4 MB (360 KB gzip) loaded by the first Phaser screen, never by boot.
  build: { target: 'es2022', manifest: true, sourcemap: true, chunkSizeWarningLimit: 1500 },
  plugins: [versionFile],
});
