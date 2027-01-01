// admin peek: the owner watches a started table — read-only, invisible, no hidden hands, no voice. node t62.js
const {spawn}=require('child_process'),fs=require('fs');const {F,listen}=require('./fake-providers.js');const fk=listen(3622);const B='http://localhost:3621';const {DatabaseSync}=require('node:sqlite');const DD=fs.mkdtempSync(require('os').tmpdir()+'/ramji62-');const AP=fs.mkdtempSync(require('os').tmpdir()+'/app62-');fs.cpSync(__dirname+'/..',AP,{recursive:true});
let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL peek',m)};
let srv;const up=()=>srv=spawn('node',['--no-warnings',AP+'/server.js'],{env:{...process.env,PORT:3621,DATA_DIR:DD,BASE_URL:B,OAUTH_TEST:'http://localhost:3622',GOOGLE_CLIENT_ID:'test-id',GOOGLE_CLIENT_SECRET:'test-secret'},stdio:'inherit'});up();
const die=c=>{srv.kill();fk.close();fs.rmSync(DD,{recursive:true,force:true});fs.rmSync(AP,{recursive:true,force:true});process.exit(c)};setTimeout(()=>{console.log('STOP peek time');die(1)},90000).unref();const zz=ms=>new Promise(r=>setTimeout(r,ms));
const db=f=>{const d=new DatabaseSync(DD+'/ramji.db');d.exec('PRAGMA busy_timeout=3000');const r=f(d);d.close();return r};
const room=c=>{const x=db(d=>d.prepare('SELECT data x FROM rooms WHERE code=?').get(c));return x&&JSON.parse(x.x)};
(async()=>{await zz(800);const {request}=require('playwright');
const mk=async(sub,name)=>{const c=await request.newContext();F.who={sub,name};F.names[sub]=name;await c.get(B+'/g/auth/google');const o={c,name,
  q:async(p,d,t)=>{const r=await c.post(B+p,{data:d,headers:t?{authorization:'Bearer '+t}:{}});return [r.status(),await r.json()]},
  me:async()=>(await(await c.get(B+'/g/me')).json()).u,
  st:async v=>{const r=await c.get(`${B}/g/s?c=${v.c}&k=&g=0&n=0&m=0`,{headers:{authorization:'Bearer '+v.t}});return {s:r.status(),...await r.json()}},
  act:(v,k,d={})=>o.q('/g/act',{c:v.c,k,d,u:{g:0,n:0,m:0}},v.t),
  peek:async(c2,k='')=>{const r=await c.get(`${B}/g/peek?c=${c2}&k=${k}&g=0&n=0&m=0`);let j=null;try{j=await r.json()}catch(e){}return {s:r.status(),t:await r.text().catch(()=>''),j}}};
  o.id=(await o.me()).id;return o};
const own=await mk('w0','Owner');const a=await mk('w1','Ali'),s=await mk('w2','Sara'),o=await mk('w3','Omid');
// make Owner the game owner, restart so vip.json is read
fs.writeFileSync(AP+'/vip.json',JSON.stringify([(await own.me()).pid]));srv.kill();await zz(300);up();await zz(800);
const ar=(p)=>p.q('/g/arena',{a:1,goal:50,name:p.name,look:1});
const V=[];for(const p of [a,s,o]){V.push([p,(await ar(p))[1]]);}
const wait=async(f,ms=12000)=>{for(let i=0;i<ms/250;i++){const y=await f();if(y)return y;await zz(250)}};
// poll until started (out of lobby)
const started=await wait(async()=>{let y;for(const [p,v] of V)y=await p.st(v);return y.phase&&y.phase!=='lobby'&&y});
ok(started,'table started: phase '+(started&&started.phase));
const code=V[0][1].c;
// every card is still hidden (build phase: nothing opened)
const r0=room(code);
ok((r0.sp||[]).length===0,'no spectators before peek');
// non-owner and guest are refused
ok((await a.peek(code)).s===403,'a player cannot peek');
const guest=await request.newContext();const gp=await guest.get(`${B}/g/peek?c=${code}&k=&g=0&n=0&m=0`);ok(gp.status()===403,'a guest cannot peek');await guest.dispose();
// snapshot room, then owner peeks, then room must be byte-for-byte unchanged (truly invisible)
const before=db(d=>d.prepare('SELECT data x FROM rooms WHERE code=?').get(code).x);
const pk=await own.peek(code);ok(pk.s===200&&pk.j,'owner peek 200');const v=pk.j||{};
const after=db(d=>d.prepare('SELECT data x FROM rooms WHERE code=?').get(code).x);
ok(before===after,'peek changes nothing in the room');
ok((room(code).sp||[]).length===0,'peek adds no spectator');
// ghost markers + no own hand
ok(v.me===-1,'view marked as ghost (me=-1)');
ok(v.you===0,'ghost sits at 0 so seat math works');
ok(Array.isArray(v.r&&v.r.got)&&v.r.got.length===0,'ghost gets no hand');
ok(v.mine===undefined,'ghost gets no arrangement');
// NOT ONE hidden card leaks
const R=require(AP+'/public/engine.js'),see=(r,i,o)=>JSON.stringify(R.view(r,i,1,{g:0,n:0,m:0,...o})),q=JSON.parse(before);q.D.four=-1;const q2=JSON.parse(JSON.stringify(q));q2.D.got=q2.D.got.map(h=>h.map(c=>(c+1)%52));q2.D.all=q2.D.all.map(h=>h.map(c=>(c+1)%52));q2.ready=q.ready.map(x=>x&&{...x,h:x.h.map(()=>[0,1,2])});
ok(q.D.got.flat().length===51,'51 hidden cards in the deal');ok(see(q,0,{})!==see(q2,0,{}),'a player view does change with the hand (the check can see cards)');ok(see(q,-1,{ghost:1})===see(q2,-1,{ghost:1}),'the owner view is the same for any hidden hands');
// players never learn the owner watched
const ps=await a.st(V[0][1]);ok((ps.sp||[]).length===0&&ps.me===undefined,'players see no watcher');
// same-version shortcut
const again=await own.peek(code,v.k);ok(again.j&&again.j.same===1,'same version -> nothing resent');
// a table that is gone -> 404
ok((await own.peek('abcdefghij')).s===404,'missing table -> 404');
console.log(bad?'FAIL':'peek all ok');die(bad?1:0)})().catch(e=>{console.log('STOP peek',String(e&&e.stack||e).slice(0,500));die(1)});
