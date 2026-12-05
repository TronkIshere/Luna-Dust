// Retired (#503, D-71): the game is online-only, so nothing is pinned for offline play any more. This worker exists
// only so a browser that installed the old offline worker updates to it, drops the old build caches and unregisters.
const PREFIX = 'luna-static-';

self.addEventListener('install', () => void self.skipWaiting());

self.addEventListener('activate', (event) => {
  event.waitUntil(
    (async () => {
      for (const name of await caches.keys()) if (name.startsWith(PREFIX)) await caches.delete(name);
      await self.registration.unregister();
    })(),
  );
});
