/* همه فایل‌های بازی در گوشی می‌ماند؛ بازی با کامپیوتر بدون انترنت باز می‌شود. نسخه با هر تغییر فایل‌ها عوض می‌شود */
const V='ramji-__VER__',F=['/','/app.css','/app.js','/engine.js','/sfx.js','/manifest.webmanifest','/f/vazir-la.woff2','/f/vazir-ar.woff2','/i/k192.png'];
/* تصویرها جدا می‌ماند تا با هر نسخه دوباره دانلود نشود؛ اگر تصویری عوض شد نام این مخزن عوض شود */
const A='ramji-art-1',P=[...Array.from({length:14},(_,i)=>`/i/ava${i+1}.webp`),'/i/table1.webp','/i/hand4.webp','/i/frame1.webp','/i/tall1.webp','/i/chair1.webp','/i/chair2.webp','/i/back1.webp'];
const art=q=>caches.open(A).then(c=>c.match(q).then(r=>r||fetch(q).then(n=>{if(n.ok)c.put(q,n.clone());return n})));
addEventListener('install',e=>e.waitUntil(caches.open(V).then(c=>c.addAll(F.map(u=>new Request(u,{cache:'reload'})))).then(()=>caches.open(A)).then(c=>Promise.all(P.map(u=>c.match(u).then(r=>r||c.add(u))))).then(()=>skipWaiting())));
addEventListener('activate',e=>e.waitUntil(caches.keys().then(l=>Promise.all(l.filter(k=>k!==V&&k!==A).map(k=>caches.delete(k)))).then(()=>clients.claim())));
addEventListener('fetch',e=>{const u=new URL(e.request.url);if(e.request.method!=='GET'||u.origin!==location.origin||u.pathname.startsWith('/g/')||u.pathname==='/privacy')return;
  if(u.pathname.endsWith('.webp'))return e.respondWith(art(e.request));
  e.respondWith(caches.open(V).then(c=>c.match(e.request.mode==='navigate'?'/':e.request)).then(r=>r||fetch(e.request)))});
