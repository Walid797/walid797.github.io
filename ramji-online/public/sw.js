/* همه فایل‌های بازی در گوشی می‌ماند؛ بازی با کامپیوتر بدون انترنت باز می‌شود. نسخه با هر تغییر فایل‌ها عوض می‌شود */
const V='ramji-__VER__',F=['/','/app.css','/app.js','/engine.js','/sfx.js','/manifest.webmanifest','/f/vazir-la.woff2','/f/vazir-ar.woff2','/i/k192.png'];
addEventListener('install',e=>e.waitUntil(caches.open(V).then(c=>c.addAll(F.map(u=>new Request(u,{cache:'reload'})))).then(()=>skipWaiting())));
addEventListener('activate',e=>e.waitUntil(caches.keys().then(l=>Promise.all(l.filter(k=>k!==V).map(k=>caches.delete(k)))).then(()=>clients.claim())));
addEventListener('fetch',e=>{const u=new URL(e.request.url);if(e.request.method!=='GET'||u.origin!==location.origin||u.pathname.startsWith('/g/')||u.pathname==='/privacy')return;
  e.respondWith(caches.open(V).then(c=>c.match(e.request.mode==='navigate'?'/':e.request)).then(r=>r||fetch(e.request)))});
