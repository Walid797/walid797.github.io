// leader and spectators over HTTP: who may watch, nothing hidden leaks, requests, seat change, leadership, voice groups, closing
const {spawn}=require('child_process'),fs=require('fs');const {F,listen}=require('./fake-providers.js');const fk=listen(3162);const B='http://localhost:3161';const R=require('../public/engine.js');
fs.rmSync('data23',{recursive:true,force:true});let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL lead',m)};
const srv=spawn('node',['--no-warnings',__dirname+'/../server.js'],{env:{...process.env,PORT:3161,DATA_DIR:'data23',BASE_URL:B,OAUTH_TEST:'http://localhost:3162',GOOGLE_CLIENT_ID:'test-id',GOOGLE_CLIENT_SECRET:'test-secret'},stdio:'inherit'});
const die=c=>{srv.kill();fk.close();process.exit(c)};setTimeout(()=>{console.log('STOP lead time');die(1)},58000).unref();const zz=ms=>new Promise(r=>setTimeout(r,ms));
(async()=>{await zz(700);const {chromium}=require('playwright');const b=await chromium.launch();
const mk=async(sub,name)=>{const c=await b.newContext();F.who={sub,name};F.names[sub]=name;await c.request.get(B+'/g/auth/google');const o={c,q:async(p,d,t)=>{const r=await c.request.post(B+p,{data:d,headers:t?{authorization:'Bearer '+t}:{}});return [r.status(),await r.json()]},me:async()=>(await(await c.request.get(B+'/g/me')).json()).u};return o};
const L=await mk('l','Leila'),P=await mk('p','Parwiz'),W=await mk('w','Wali'),W2=await mk('w2','Zara'),N=await mk('n','Nobody');const uL=await L.me(),uW=await W.me(),uP=await P.me(),uZ=await W2.me();
for(const [a,x] of [[W,uL],[W2,uL],[P,uL]]){await a.q('/g/acc',{k:'add',x:x.pid})}for(const u of [uW,uZ,uP])await L.q('/g/acc',{k:'yes',id:u.id});
const {DatabaseSync}=require('node:sqlite');const db=f=>{const d=new DatabaseSync('data23/ramji.db');d.exec('PRAGMA busy_timeout=3000');const r=f(d);d.close();return r};
const room=f=>db(d=>{const x=d.prepare('SELECT data FROM rooms WHERE code=?').get(C),r=JSON.parse(x.data);if(f){f(r);d.prepare('UPDATE rooms SET v=v+1,due=1,data=? WHERE code=?').run(JSON.stringify(r),C)}return r});
db(d=>d.prepare('UPDATE users SET pts=5000,tb=3,bk=2 WHERE id=?').run(uL.id));
let [,v]=await L.q('/g/create',{name:'x',look:1});const C=v.c,tL=v.t;[,v]=await P.q('/g/join',{c:C,name:'y',look:2});const tP=v.t;
const act=(o,t,k,d)=>o.q('/g/act',{c:C,k,d,u:{g:0,n:0,m:0}},t), st=async(o,t)=>{const r=await o.c.request.get(`${B}/g/s?c=${C}&k=&g=0&n=0&m=0`,{headers:{authorization:'Bearer '+t}});return {code:r.status(),...await r.json()}};
await st(L,tL);ok((await W.q('/g/watch',{id:uL.id}))[0]===409,'waiting room cannot be watched');await act(L,tL,'bot',{i:2});
let g;for(let i=0;i<60;i++){g=await st(L,tL);if(g.phase==='build')break;await zz(250)}ok(g.phase==='build'&&g.lead===0&&g.tb===3&&g.bk===2,'opener leads, table and cards are his');ok((await st(P,tP)).tb===3,'other player sees the leader’s table');
ok((await W.q('/g/watch',{id:uL.id}))[0]===409&&!(await W.me()).friends[0].w,'closed by default');ok((await act(P,tP,'set',{open:1}))[1].e==='lead','only the leader opens watching');await act(L,tL,'set',{open:1});
ok((await W.me()).friends[0].w===1,'friend sees the watch button');ok((await N.q('/g/watch',{id:uL.id}))[0]===404&&(await N.q('/g/watch',{c:C}))[0]===409,'a stranger cannot watch, even with the code');
[,v]=await W.q('/g/watch',{id:uL.id});const tW=v.t;[,v]=await W2.q('/g/watch',{id:uP.id});ok(!v.t,'not a friend of Parwiz');[,v]=await W2.q('/g/watch',{id:uL.id});const tZ=v.t;
let w=await st(W,tW);const D=room().D,hid=JSON.stringify(w);ok(w.me===3&&w.r.got.length===0&&!w.mine&&!hid.includes('"all"')&&!/"tok"/.test(hid),'spectator gets no hidden card and no token');ok(!('q' in w.sp[1]),'ok');
await act(L,tL,'msg',{x:'players only'});await act(W,tW,'msg',{x:'watchers only'});const has=(s,x)=>s.ev.some(e=>e.x===x);let a=await st(P,tP),z=await st(W2,tZ);ok(has(a,'players only')&&!has(a,'watchers only')&&has(z,'watchers only')&&!has(z,'players only'),'two separate chats');
await act(L,tL,'set',{mix:1});await act(W,tW,'msg',{x:'to all'});ok(has(await st(P,tP),'to all'),'mixed: everyone reads');await act(L,tL,'set',{mix:0});
const say=(o,t)=>o.c.request.post(`${B}/g/v?c=${C}`,{data:Buffer.alloc(40,1),headers:{authorization:'Bearer '+t,'content-type':'application/octet-stream'}}).then(r=>r.status()),hear=(o,t)=>o.c.request.get(`${B}/g/v?c=${C}&a=0`,{headers:{authorization:'Bearer '+t}}).then(r=>r.status());
ok(await say(W,tW)===403&&(await act(W,tW,'mic',{on:1}))[1].e==='no','voice is closed at first');ok(!(await act(W,tW,'req',{x:'mic'}))[1].e,'asks for voice');ok((await act(W,tW,'req',{x:'mic'}))[1].e==='wait','not twice');
ok((await st(L,tL)).sp[0].q.x==='mic'&&!(await st(P,tP)).sp[0].q,'only the leader sees the request');await act(L,tL,'ans',{n:3,y:1});ok(await say(W,tW)===204,'may speak now');ok(await hear(W2,tZ)===200&&await hear(P,tP)===204,'watchers hear, players do not');await act(L,tL,'set',{mix:1});ok(await hear(P,tP)===200,'mixed: players hear');
ok((await act(W2,tZ,'ready',{rid:1,h:[]}))[1].e==='bad'&&(await act(W2,tZ,'minus',{rid:1}))[1].e==='bad','spectator cannot play');
/* leadership */
await act(L,tL,'give',{i:1});ok((await st(P,tP)).give.to===1,'offer reaches the other player');await act(P,tP,'take',{y:1});ok((await st(L,tL)).lead===1,'accepted: leadership moved');await act(P,tP,'give',{i:0});await act(L,tL,'take',{y:1});
/* leader leaves mid round; Wali takes the computer seat; Leila returns to hers */
await act(L,tL,'seat',{n:3});ok((await st(W,tW)).sp[0].to===2,'spectator chosen for the computer’s seat');await act(L,tL,'leave',{});ok((await st(P,tP)).lead===1,'leader left: oldest player leads');
[,v]=await L.q('/g/join',{c:C,name:'x',look:1});const tL2=v.t;g=await st(L,tL2);ok(g.me>2&&g.sp.find(s=>s.n===g.me).to===0&&g.r.got.length===0,'returner watches until the round ends');
await act(P,tP,'minus',{rid:1});g=await st(P,tP);for(let i=0;i<40&&g.phase!=='rest';i++){await zz(200);g=await st(P,tP)}room(r=>{r.bot=r.bot.map(x=>x&&1)});await act(P,tP,'next',{rid:g.rid});for(let i=0;i<40&&g.rid===1;i++){g=await st(P,tP);await zz(250)}
ok(g.rid===2&&g.seats[0].name==='Leila'&&!g.seats[0].bot&&g.seats[2].name==='Wali','next round: both sit');w=await st(W,tW);ok(w.you===2&&w.me===undefined&&(w.phase!=='build'||w.r.got.length===17),'same phone, now a player');ok(g.sp.length===1,'one spectator left');
/* kick, ban, close */
await act(P,tP,'kick',{n:g.sp[0].n});const k=await st(W2,tZ);ok(k.code===403&&k.e==='kicked','kicked');ok((await W2.q('/g/watch',{id:uL.id}))[0]===409,'cannot come back');
console.log(bad?'FAIL':'lead all ok');await b.close();die(bad?1:0)})().catch(e=>{console.log('STOP lead',e.stack.slice(0,500));die(1)});
