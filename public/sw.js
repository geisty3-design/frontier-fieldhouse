const CACHE_NAME = 'frontier-fieldhouse-pwa-v9.0.0';
const APP_SHELL = [
  './',
  './index.html',
  './manifest.json',
  './icons/fieldhouse-icon.svg',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/icon-maskable-512.png',
  './images/frontier-ridge.jpg',
  './images/klondike-sled.jpg',
  './images/hmsr-camp.jpg',
  './images/compass-topo.jpg',
  './images/trail-bridge.jpg',
  './images/camp-coffee.jpg',
  './images/oley-covered-bridge.jpg',
  './images/blue-mountain-vista.jpg',
  './images/pinewood-track.jpg',
  './images/campfire-embers.jpg',
];

self.addEventListener('install', (event) => {
  self.skipWaiting();
  event.waitUntil(
    caches
      .open(CACHE_NAME)
      .then((cache) => cache.addAll(APP_SHELL))
      .catch(() => {})
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;

  const url = new URL(req.url);
  if (
    url.pathname.startsWith('/api/') ||
    url.pathname.startsWith('/__/auth') ||
    url.pathname.endsWith('.apk') ||
    url.hostname.includes('googleapis.com') ||
    url.hostname.includes('firebaseapp.com') ||
    url.hostname.includes('gstatic.com') ||
    url.hostname.includes('api.github.com')
  ) {
    return;
  }

  // Network-first for HTML navigation so new deployments are picked up immediately
  if (req.mode === 'navigate') {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((c) => c.put('./index.html', copy));
          }
          return res;
        })
        .catch(() => caches.match('./index.html') || caches.match('./'))
    );
    return;
  }

  // Stale-while-revalidate for zero-tap silent background updates + instant offline launch
  event.respondWith(
    caches.open(CACHE_NAME).then(async (cache) => {
      const cached = await cache.match(req);
      const networkFetch = fetch(req)
        .then((res) => {
          if (
            res &&
            res.status === 200 &&
            (url.origin === self.location.origin || url.hostname.includes('fonts.'))
          ) {
            cache.put(req, res.clone());
          }
          return res;
        })
        .catch(() => cached);

      return cached || networkFetch;
    })
  );
});
