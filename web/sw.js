// Offline support: keeps the app, its data and the compiled Java engine in the browser cache.
const CACHE = 'pondwise-1.0.0';
const FILES = [
  './', 'index.html', 'favicon.svg', 'manifest.webmanifest', 'css/lab.css', 'css/pondwise.css',
  'js/app.js', 'js/api.js', 'js/worker.js', 'js/map.js', 'js/charts.js', 'js/drawing.js', 'js/pond3d.js',
  'java/app.js', 'data/vellore_hills_grid.json', 'data/era5_precip_grid.json',
  'vendor/chartjs/chart.umd.js', 'vendor/three/three.module.min.js', 'vendor/three/addons/controls/OrbitControls.js',
  'icons/icon-192.png', 'icons/icon-512.png'
];

self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(FILES)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', (e) => {
  e.waitUntil(caches.keys().then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
    .then(() => self.clients.claim()));
});

self.addEventListener('fetch', (e) => {
  if (e.request.method !== 'GET') return;
  e.respondWith(caches.match(e.request).then((hit) => hit || fetch(e.request)));
});
