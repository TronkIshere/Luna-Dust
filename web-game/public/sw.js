// Offline play (#444): pins the static files of one build (offline.json) in a cache named after that build, so code,
// strings, art, the rules bundle and the content pack always come from the same build. /api and version.json always
// go to the network: authenticated replies are never cached. A new build's worker waits until the old build's tabs
// close, or until the player chooses Reload on the update banner, so a running tab never mixes two builds.
// The build step replaces the placeholder below with the build id (vite.config.ts).
const BUILD = '__LUNA_SW_BUILD__';
const PREFIX = 'luna-static-';
const CACHE = PREFIX + BUILD;

self.addEventListener('install', (event) => {
  event.waitUntil(
    (async () => {
      const offline = await (await fetch('/offline.json', { cache: 'no-store' })).json();
      if (offline.build !== BUILD) throw new Error(`offline.json is build ${offline.build}, not ${BUILD}`);
      const cache = await caches.open(CACHE);
      await cache.addAll(offline.files.map((path) => new Request(path, { cache: 'reload' })));
    })(),
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    (async () => {
      for (const name of await caches.keys()) {
        if (name.startsWith(PREFIX) && name !== CACHE) await caches.delete(name);
      }
      await self.clients.claim();
    })(),
  );
});

self.addEventListener('message', (event) => {
  if (event.data === 'activate') void self.skipWaiting();
});

self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  if (event.request.method !== 'GET' || url.origin !== self.location.origin) return;
  if (url.pathname.startsWith('/api/') || url.pathname === '/version.json' || url.pathname === '/sw.js') return;
  // Audio streams with range requests straight from the network; it is never pinned (vite.config.ts).
  if (url.pathname.startsWith('/generated/audio/')) return;
  event.respondWith(
    (async () => {
      const cache = await caches.open(CACHE);
      const pinned = await cache.match(event.request.mode === 'navigate' ? '/' : url.pathname);
      return pinned ?? fetch(event.request);
    })(),
  );
});
