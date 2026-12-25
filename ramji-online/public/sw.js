/* همه فایل‌های بازی در گوشی می‌ماند؛ بازی با کامپیوتر بدون انترنت باز می‌شود. نسخه با هر تغییر فایل‌ها عوض می‌شود */
const V='ramji-__VER__',F=['/','/app.css','/app.js','/engine.js','/sfx.js','/manifest.webmanifest','/f/vazir-la.woff2','/f/vazir-ar.woff2','/i/k192.png'];
/* تصویرها جدا می‌ماند تا با هر نسخه دوباره دانلود نشود؛ اگر تصویری عوض شد نام این مخزن عوض شود */
const N='ramji-lan-1',A='ramji-art-1',P=[...Array.from({length:14},(_,i)=>`/i/ava${i+1}.webp`),'/i/table1.webp','/i/hand4.webp','/i/frame1.webp','/i/tall1.webp','/i/chair1.webp','/i/chair2.webp','/i/back1.webp'];
const art=q=>caches.open(A).then(c=>c.match(q).then(r=>r||fetch(q).then(n=>{if(n.ok)c.put(q,n.clone());return n})));
addEventListener('install',e=>e.waitUntil(caches.open(V).then(c=>c.addAll(F.map(u=>new Request(u,{cache:'reload'})))).then(()=>caches.open(A)).then(c=>Promise.all(P.map(u=>c.match(u).then(r=>r||c.add(u))))).then(()=>skipWaiting())));
addEventListener('activate',e=>e.waitUntil(caches.keys().then(l=>Promise.all(l.filter(k=>k!==V&&k!==A&&k!==N).map(k=>caches.delete(k)))).then(()=>clients.claim())));
addEventListener('fetch',e=>{const u=new URL(e.request.url);if(e.request.method!=='GET'||u.origin!==location.origin||u.pathname.startsWith('/g/')||u.pathname==='/privacy')return;
  /* صفحه آزمایش بی‌انترنت: اول شبکه، اگر در دو ثانیه نیامد همان که در گوشی مانده */
  if(/^\/lan(-qr)?(\.js|\.css)?$/.test(u.pathname)){const old=caches.open(N).then(c=>c.match(u.pathname)),net=fetch(e.request);return e.respondWith(Promise.race([net.then(r=>r.ok?r:Promise.reject(0)),new Promise((_,x)=>setTimeout(x,2000))]).catch(()=>old.then(r=>r||net)))}
  if(u.pathname.endsWith('.webp'))return e.respondWith(art(e.request));
  e.respondWith(caches.open(V).then(c=>c.match(e.request.mode==='navigate'?'/':e.request)).then(r=>r||fetch(e.request)))});
/* خبر دعوت: متن رمزشده از سرور بازی می‌رسد. اگر بازی همین حالا جلو چشم است، خودش می‌گوید */
addEventListener('push',e=>e.waitUntil((async()=>{let d={};try{d=e.data.json()}catch(x){}
  const l=await clients.matchAll({type:'window',includeUncontrolled:true});l.forEach(c=>c.postMessage({look:1}));if(/Chrome|Firefox/.test(navigator.userAgent)&&l.some(c=>c.focused))return;
  await registration.showNotification(d.t||'Ramji',{body:d.b||'',icon:'/i/k192.png',tag:d.g||'ramji',renotify:true,lang:d.l||'en',dir:d.l==='fa'?'rtl':'ltr',data:{u:/^\/(t\/[a-z2-9]{10})?$/.test(d.u)?d.u:'/'}})})()));
addEventListener('notificationclick',e=>{e.notification.close();const u=(e.notification.data||{}).u||'/';e.waitUntil(clients.matchAll({type:'window',includeUncontrolled:true}).then(async l=>{const c=l[0];if(!c)return clients.openWindow(u);await c.focus().catch(()=>{});c.postMessage({open:u})}))});
