const cache = 'primeprofast-flight-v4';
const files = ['./', './index.html', './style.css', './game.js', './flight.js', './rules.json',
  './manifest.webmanifest', ...['space.jpg','earth.png','airplane.png','rocket.png','spaceship.png',
    'icon.png','icon-large.png','tap.wav','prime.wav','composite.wav','combo.wav','power.wav','victory.wav',
    'flight-zone-0.jpg','flight-zone-1.jpg','flight-zone-2.jpg','flight-zone-3.jpg']
    .map(name => './assets/' + name)];
self.addEventListener('install', event => event.waitUntil(
  caches.open(cache).then(store => store.addAll(files)).then(() => self.skipWaiting())));
self.addEventListener('activate', event => event.waitUntil(
  caches.keys().then(keys => Promise.all(keys.filter(key => key.startsWith('primeprofast-flight-') && key !== cache)
    .map(key => caches.delete(key)))).then(() => self.clients.claim())));
self.addEventListener('fetch', event => {
  if (event.request.method !== 'GET' || !event.request.url.startsWith(self.registration.scope)) return;
  event.respondWith(caches.open(cache).then(async store => {
    try { return await fetch(event.request); }
    catch { return (await store.match(event.request)) || Response.error(); }
  }));
});
