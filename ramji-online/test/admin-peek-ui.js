// admin peek in the browser: owner opens the panel, enters a live table quietly, controls hidden, then leaves. node t63.js fa|en
const L=process.argv[2]||'fa',PT=L==='fa'?3631:3633,FP=PT+1;const {spawn}=require('child_process'),fs=require('fs');const {F,listen}=require('./fake-providers.js');const fk=listen(FP),{open,phone}=require('./browser.js');const B='http://localhost:'+PT,D='/tmp/data63'+L,AP='/tmp/app63'+L;let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL peekui',m)};
for(const x of [D,AP])fs.rmSync(x,{recursive:true,force:true});fs.cpSync(__dirname+'/..',AP,{recursive:true});let srv;const up=()=>srv=spawn('node',['--no-warnings',AP+'/server.js'],{env:{...process.env,PORT:PT,DATA_DIR:D,BASE_URL:B,OAUTH_TEST:'http://localhost:'+FP,GOOGLE_CLIENT_ID:'test-id',GOOGLE_CLIENT_SECRET:'test-secret'},stdio:'inherit'});up();
const end=c=>{srv.kill();fk.close();for(const x of [D,AP])fs.rmSync(x,{recursive:true,force:true});process.exit(c)};setTimeout(()=>{console.log('STOP peekui time');end(1)},90000).unref();const zz=ms=>new Promise(r=>setTimeout(r,ms));
(async()=>{await zz(800);const b=await open();const {DatabaseSync}=require('node:sqlite');const db=f=>{const d=new DatabaseSync(D+'/ramji.db');d.exec('PRAGMA busy_timeout=3000');const r=f(d);d.close();return r};
const {request}=require('playwright');
const mk=async(sub,name)=>{const c=await request.newContext();F.who={sub,name};F.names[sub]=name;await c.get(B+'/g/auth/google');const o={c,name,q:async(p,d,t)=>{const r=await c.post(B+p,{data:d,headers:t?{authorization:'Bearer '+t}:{}});return [r.status(),await r.json()]},me:async()=>(await(await c.get(B+'/g/me')).json()).u,st:async v=>{const r=await c.get(`${B}/g/s?c=${v.c}&k=&g=0&n=0&m=0`,{headers:{authorization:'Bearer '+v.t}});return await r.json()}};o.id=(await o.me()).id;return o};
// browser owner
const own=await phone(b,'Owner');await own.addInitScript(l=>localStorage.setItem('ramji-lang',JSON.stringify(l)),L);await own.goto(B);F.who={sub:'m0',name:'Owner'};F.names['m0']='Owner';await own.click('#login [data-in=google]');await own.waitForSelector('#menu:not([hidden])');
const oid=(await own.evaluate(()=>fetch('/g/me').then(r=>r.json()))).u.id;
// three players as API contexts
const a=await mk('w1','Ali'),s=await mk('w2','Sara'),o=await mk('w3','Omid');
fs.writeFileSync(AP+'/vip.json',JSON.stringify([db(d=>d.prepare('SELECT pid FROM users WHERE id=?').get(oid)).pid]));srv.kill();await zz(300);up();await zz(800);
const ar=p=>p.q('/g/arena',{a:1,goal:50,name:p.name,look:1});const V=[];for(const p of [a,s,o])V.push([p,(await ar(p))[1]]);
// keep players present and the table alive in the background
let live=true;(async()=>{while(live){for(const [p,v] of V){try{await p.st(v)}catch(e){}}await zz(900)}})();
const wait=async(f,ms=14000)=>{for(let i=0;i<ms/250;i++){const y=await f();if(y)return y;await zz(250)}};
const started=await wait(async()=>{const y=await a.st(V[0][1]);return y.phase&&y.phase!=='lobby'});ok(started,'table started');
// owner opens the admin panel
await own.reload();await own.waitForSelector('#menu:not([hidden])');await zz(900);await own.click('[data-go=acct]');await own.click('#lpanel');await own.waitForSelector('.pt');await zz(400);
const btn=await own.waitForSelector('.pt .pvw',{timeout:8000}).catch(()=>null);ok(btn,'View-table button shown for the live table');
await own.screenshot({path:`/tmp/peek-panel-${L}.png`});
await btn.click();
await own.waitForFunction(()=>document.body.classList.contains('play')&&document.body.classList.contains('peek'),null,{timeout:15000});
ok(true,'entered quiet view (body.play + body.peek)');
const hid=await own.evaluate(()=>['mic','chat','face','eye','go'].map(id=>{const e=document.getElementById(id);return !e||getComputedStyle(e).display==='none'}));
ok(hid.every(Boolean),'chat, mic, emoji, eye, play-button all hidden');
ok(await own.isVisible('#peekbar'),'a back-to-panel bar is shown');
// the owner is invisible: players still see no spectator
await zz(1200);const sp=(await a.st(V[0][1])).sp||[];ok(sp.length===0,'players still see no watcher');
await own.screenshot({path:`/tmp/peek-table-${L}.png`});
// leave -> reload -> back to the panel
await own.click('#peekout');await own.waitForSelector('#panel:not([hidden])',{timeout:15000});await own.waitForSelector('.pt',{timeout:8000});
ok(!await own.evaluate(()=>document.body.classList.contains('peek')),'left quiet view');
ok(await own.evaluate(()=>document.querySelector('#home').scrollWidth<=innerWidth),'nothing wider than the phone');
// inside the native app: the page opens at acct and the app asks for the panel
await own.evaluate(()=>localStorage.removeItem('ramji-to'));await own.goto(`${B}/?app=full&lang=${L}&p=acct&n=${oid}`);const inPanel=()=>own.waitForFunction(()=>!document.getElementById('panel').hidden&&document.querySelector('#panel .pvw'),null,{timeout:15000});
await own.waitForFunction(l=>window.ramjiOpen&&window.ramjiOpen('panel',l,true),L,{timeout:15000});await inPanel();await zz(500);ok(await own.evaluate(()=>document.getElementById('note').hidden&&!!localStorage.getItem('ramji-sv-reports')),'no false no-internet note; reports are kept');ok(await own.evaluate(()=>getComputedStyle(document.querySelector('.pvw')).backgroundColor!=='rgba(0, 0, 0, 0)'),'the button has its colour');await own.locator('.pvw').scrollIntoViewIfNeeded();await own.screenshot({path:`/tmp/peek-app-panel-${L}.png`});
for(const how of ['button','phone back']){await own.click('.pvw');await own.waitForFunction(()=>document.body.classList.contains('play')&&document.body.classList.contains('peek'),null,{timeout:15000});await zz(1500);await own.screenshot({path:`/tmp/peek-app-${L}.png`});
if(how==='button')await own.click('#peekout');else ok(await own.evaluate(()=>window.ramjiBack()),'phone back is taken');await zz(600);await inPanel();ok(!await own.evaluate(()=>document.body.classList.contains('peek')),'app: back in the panel with '+how)}
live=false;ok(!own.errs.filter(x=>!/40[13]/.test(x)).length,'no page errors '+own.errs.join('|'));
console.log(bad?'FAIL':'peekui all ok');await b.close();end(bad?1:0)})().catch(e=>{console.log('STOP peekui',String(e&&e.stack||e).slice(0,400));end(1)});
