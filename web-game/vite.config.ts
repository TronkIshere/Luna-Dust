import { readdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { join, relative, resolve, sep } from 'node:path';
import { defineConfig, type Plugin } from 'vite';

// The Java service sits behind same-origin /api (ADR-14). LUNA_API points the dev and preview proxy at it.
const api = process.env['LUNA_API'] ?? 'http://127.0.0.1:18095';
const build = process.env['LUNA_BUILD'] ?? new Date().toISOString();
const proxy = { '/api': { target: api, changeOrigin: true, rewrite: (path: string) => path.replace(/^\/api/, '') } };

// version.json is revalidated on every load; a different build id means a new deploy is live.
// offline.json lists every static file of this build for the service worker (public/sw.js) to pin under the build
// id, and sw.js gets the build id written in, so each build's worker reads only its own cache.
const NEVER_PINNED = new Set(['sw.js', 'offline.json', 'version.json']);
const walk = (dir: string): string[] =>
  readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    return statSync(path).isDirectory() ? walk(path) : [path];
  });
const versionFile: Plugin = {
  name: 'luna-version-file',
  apply: 'build',
  writeBundle(options) {
    const dist = resolve(options.dir ?? 'dist');
    writeFileSync(resolve(dist, 'version.json'), JSON.stringify({ build }) + '\n');
    const files = walk(dist)
      .map((path) => relative(dist, path).split(sep).join('/'))
      .filter((path) => !NEVER_PINNED.has(path) && !path.startsWith('.vite/') && !path.endsWith('.map'))
      // Audio streams from the network (96 MB, #445): pinning it would download all of it on the first visit.
      .filter((path) => !path.startsWith('generated/audio/'))
      .map((path) => (path === 'index.html' ? '/' : `/${path}`))
      .sort();
    writeFileSync(resolve(dist, 'offline.json'), JSON.stringify({ build, files }) + '\n');
    const worker = resolve(dist, 'sw.js');
    const source = readFileSync(worker, 'utf8');
    if (!source.includes("'__LUNA_SW_BUILD__'")) throw new Error('public/sw.js has no build placeholder');
    writeFileSync(worker, source.replace("'__LUNA_SW_BUILD__'", JSON.stringify(build)));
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
