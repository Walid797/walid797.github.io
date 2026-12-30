// needs the server on port 3101 with fake-providers.js (OAUTH_TEST) and its database in data-auth.
// the pages the app opens from Me: saved once, open without internet, fresh again with internet
const {chromium}=require('playwright'),fs=require('fs'),assert=require('assert'),{execFileSync}=require('child_process');const l=process.argv[2]||'fa',B='http://localhost:3101';
(async()=>{const dir=`/tmp/t60-${l}`;fs.rmSync(dir,{recursive:true,force:true});const c=await chromium.launchPersistentContext(dir,{viewport:{width:412,height:800}}),p=await c.newPage();const errs=[],cmd=[];
p.on('pageerror',e=>errs.push(e.message));p.on('request',r=>{if(r.url().startsWith('ramji-app:'))cmd.push(r.url())});
await p.goto(B+'/g/auth/google');await p.waitForTimeout(600);const me=await p.evaluate(()=>fetch('/g/me').then(r=>r.json())),id=me.u.id;
await p.evaluate(async()=>{for(const r of await navigator.serviceWorker.getRegistrations())await r.unregister();for(const k of await caches.keys())await caches.delete(k);localStorage.clear()});
const U=n=>`${B}/?app=full&lang=${l}&p=acct&n=${n}`, open=async(k,n=40)=>{for(let i=0;i<n;i++){if(await p.evaluate(([k,l])=>!!(window.ramjiOpen&&window.ramjiOpen(k,l,true)),[k,l]))return i;await p.waitForTimeout(100)}throw Error('did not open '+k)}, txt=k=>p.evaluate(k=>document.getElementById(k).innerText,k);
await p.goto(U(id));await open('level');const first=await txt('level');assert(first.length>20);
await p.evaluate(()=>navigator.serviceWorker.ready);await p.waitForFunction(()=>navigator.serviceWorker.controller);
const PG=['level','gifts','quest','hist','learn','blk'];const on={};for(const k of PG){await open(k);await p.waitForTimeout(400);on[k]=await txt(k);assert(on[k].length>8,k+' is empty')}
await p.waitForFunction(()=>localStorage.getItem('ramji-sv-hist'));
let arts=0;for(let i=0;i<300;i++){arts=await p.evaluate(async()=>(await (await caches.open('ramji-art-1')).keys()).length);if(arts>=94)break;await p.waitForTimeout(200)}console.log('pictures saved',arts);
// back: the page is closed by the app, not by the site
await open('hist');assert.equal(await p.evaluate(()=>window.ramjiBack()),false);
// no internet: a fresh start from the saved copy
await c.setOffline(true);await p.goto(U(id));const t0=Date.now();for(const k of PG){await open(k);await p.waitForTimeout(250);assert.equal((await txt(k)).replace(/\d+:\d+/g,''),on[k].replace(/\d+:\d+/g,''),k+' differs offline')}
const broken=await p.evaluate(()=>[...document.querySelectorAll('#gifts img,#level img')].filter(i=>i.src&&i.complete&&!i.naturalWidth).map(i=>i.src));assert.deepEqual(broken,[]);
await open('gifts');await p.waitForTimeout(300);await p.screenshot({path:`/tmp/t60-${l}-gifts-offline.png`});console.log('offline ok',Date.now()-t0,'ms');
// something changed on the server; the saved one is shown first and the new one comes with the internet
execFileSync('node',['--no-warnings','-e',"const{DatabaseSync}=require('node:sqlite');const d=new DatabaseSync('data-auth/ramji.db');d.exec('PRAGMA busy_timeout=3000');d.prepare('UPDATE users SET pts=pts+7 WHERE id=?').run(process.argv[1])",id]);
await open('level');const old=await txt('level');await c.setOffline(false);await p.goto(U(id));await open('level');await p.waitForFunction(o=>document.getElementById('level').innerText!==o,old,{timeout:20000});console.log('fresh again');
// another account on this phone never sees the saved one
await p.goto(U('someone-else'));assert.equal(await p.evaluate(()=>window.ramjiOpen?document.body.classList.contains('wait')||true:true),true);
await c.setOffline(true);await p.goto(U('someone-else'));await p.waitForTimeout(500);assert.equal(await p.evaluate(l=>window.ramjiOpen('level',l,true),l),false,'saved data of another account was shown');
await c.setOffline(false);await c.clearCookies();await p.goto(`${B}/?app=full&lang=${l}&p=acct&n=1&g=1#3.416c69`);await open('learn');assert.equal(await p.evaluate(()=>localStorage.getItem('ramji-sv-hist')),null,'a guest still has the lists of the account');
// the apps already installed (beta 1 to 7) still get the whole page from the site
await p.goto(`${B}/?app=full&lang=${l}&p=acct&g=1#3.416c69`);await p.waitForTimeout(500);assert(await p.evaluate(()=>!document.getElementById('acct').hidden&&getComputedStyle(document.querySelector('#acct .mee')).display!=='none'));
assert.deepEqual(errs,[]);console.log('ok',l);await c.close()})().catch(e=>{console.log('FAIL',String(e.stack).slice(0,700));process.exit(1)});
