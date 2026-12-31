const CACHE_NAME = 'vocabook-pwa-p1.0.43';
const CORE_ASSETS = [
  './',
  './index.html',
  './vocab_5000.tsv',
  './manifest.webmanifest',
  './apple-touch-icon.png',
  './icon-192.png',
  './icon-512.png',
  './img-campfire-lake-bg.jpg',
  './img-campfire-hearth.png',
  './img-cannon-log.png',
  './mascot-cat-happy.png',
  './mascot-cat-chill.png',
  './mascot-pose-smile.png',
  './mascot-pose-plead.png',
  './mascot-pose-sit_blink.png',
  './mascot-pose-sit_tilt.png',
  './mascot-pose-sit_side.png',
  './mascot-pose-sit_happy.png',
  './mascot-pose-walk1.png',
  './mascot-pose-walk1b.png',
  './mascot-pose-walk2.png',
  './mascot-pose-walk2b.png',
  './mascot-pose-walk3.png',
  './mascot-pose-walk3b.png',
  './mascot-pose-walk4.png',
  './mascot-pose-walk4b.png',
  './mascot-pose-meow.png',
  './mascot-pose-leap.png',
  './mascot-pose-leap_up.png',
  './mascot-pose-leap_down.png',
  './mascot-pose-gallop.png',
  './mascot-pose-gallop2.png',
  './mascot-pose-roll0.png',
  './mascot-pose-roll.png',
  './mascot-pose-roll2.png',
  './mascot-pose-roll3.png',
  './mascot-pose-stretch0.png',
  './mascot-pose-stretch0b.png',
  './mascot-pose-stretch1.png',
  './mascot-pose-stretch1b.png',
  './mascot-pose-stretch2.png',
  './mascot-pose-groom0.png',
  './mascot-pose-groom1.png',
  './mascot-pose-groom2.png',
  './mascot-pose-groom2b.png',
  './mascot-pose-groom3b.png',
  './mascot-pose-groom3.png',
  './mascot-pose-stalk1.png',
  './mascot-pose-stalk2.png',
  './mascot-pose-slide1.png',
  './mascot-pose-slide2.png',
  './mascot-pose-run.png',
  './mascot-meow.mp3',
  './mascot-purr.mp3',
  './mascot-chirp.mp3'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(CORE_ASSETS))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;

  const isHtml = req.mode === 'navigate' || url.pathname.endsWith('/') || url.pathname.endsWith('.html');
  if (isHtml) {
    event.respondWith(
      fetch(req, { cache: 'no-cache' })
        .then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(req, copy));
          }
          return res;
        })
        .catch(() => caches.match(req).then((c) => c || caches.match('./index.html')))
    );
    return;
  }

  event.respondWith(
    caches.match(req).then((cached) => {
      const networkFetch = fetch(req)
        .then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(req, copy));
          }
          return res;
        })
        .catch(() => cached);
      return cached || networkFetch;
    })
  );
});
