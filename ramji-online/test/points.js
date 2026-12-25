// points: two accounts + computer play a real game over HTTP; places, hammer, no double pay, wear rules, test account
const {spawn}=require('child_process'),fs=require('fs');const {F,listen}=require('./fake-providers.js');const fk=listen(3152);const B='http://localhost:3151';const R=require('../public/engine.js');
fs.rmSync('data22',{recursive:true,force:true});let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL pay',m)};
const up=()=>spawn('node',['--no-warnings',__dirname+'/../server.js'],{env:{...process.env,PORT:3151,DATA_DIR:'data22',BASE_URL:B,OAUTH_TEST:'http://localhost:3152',GOOGLE_CLIENT_ID:'test-id',GOOGLE_CLIENT_SECRET:'test-secret'},stdio:'inherit'});let srv=up();
const die=c=>{srv.kill();fk.close();process.exit(c)};setTimeout(()=>{console.log('STOP pay time');die(1)},58000).unref();const zz=ms=>new Promise(r=>setTimeout(r,ms));
(async()=>{await zz(700);const {chromium}=require('playwright');const b=await chromium.launch();
const mk=async(sub,name)=>{const c=await b.newContext();F.who={sub,name};F.names[sub]=name;await c.request.get(B+'/g/auth/google');const o={c,q:async(p,d,t)=>{const r=await c.request.post(B+p,{data:d,headers:t?{authorization:'Bearer '+t}:{}});return [r.status(),await r.json()]},me:async()=>(await(await c.request.get(B+'/g/me')).json()).u};return o};
const a=await mk('p1','Ali'),s=await mk('p2','Sara'),A=await a.me(),S=await s.me();ok(A&&A.pts===0&&A.lv===1&&A.fr===1&&!A.all,'new account: level 1, nothing extra');
ok((await a.q('/g/acc',{k:'wear',w:'tb',x:2}))[0]===400&&(await a.q('/g/acc',{k:'wear',w:'ch',x:7}))[0]===400&&(await a.q('/g/acc',{k:'wear',w:'pts',x:1}))[0]===400,'locked designs refused by the server');
const {DatabaseSync}=require('node:sqlite');const db=f=>{const d=new DatabaseSync('data22/ramji.db');d.exec('PRAGMA busy_timeout=3000');const r=f(d);d.close();return r};db(d=>d.prepare('UPDATE users SET pts=295 WHERE id=?').run(A.id));
const [,v]=await a.q('/g/create',{name:'x',look:1}),[,w]=await s.q('/g/join',{c:v.c,name:'y',look:2});const act=(o,t,k,d)=>o.q('/g/act',{c:v.c,k,d,u:{g:0,n:0,m:0}},t);await act(a,v.t,'bot',{i:2});
const st=async(o,t)=>(await o.c.request.get(`${B}/g/s?c=${v.c}&k=&g=0&n=0&m=0`,{headers:{authorization:'Bearer '+t}})).json();
let g;for(let i=0;i<60;i++){g=await st(a,v.t);if(g.phase==='build')break;await zz(300)}ok(g.phase==='build'&&g.seats[0].lv===1&&g.seats[0].ch===1,'game started, seat carries chair and level');
const jc='data';db(d=>{const r=JSON.parse(d.prepare(`SELECT ${jc} x FROM rooms WHERE code=?`).get(v.c).x);r.tot=[99,99,99];d.prepare(`UPDATE rooms SET ${jc}=? WHERE code=?`).run(JSON.stringify(r),v.c)});
const rdy=async(o,t)=>{const x=await st(o,t);if(x.phase!=='build')return;const h=R.arrange(x.r.got.concat(x.r.owner===x.you?[x.r.field]:[])).slice(0,5);return act(o,t,'ready',{rid:x.rid,h})};
for(const [o,t] of [[a,v.t],[s,w.t]])console.log('ready',JSON.stringify(await rdy(o,t)).slice(0,120));for(let i=0;i<90;i++){g=await st(a,v.t);if(g.phase==='rest')break;await zz(300)}
console.log(g.phase,g.res&&g.res.k,g.res&&g.res.over,g.tot);ok(g.phase==='rest'&&g.res.over&&g.pay,'game over with payment');const p=g.pay;const A2=await a.me(),S2=await s.me();const pl=R.place(g.tot);console.log('totals',g.tot,'places',pl,'pay',p.map(x=>x&&x.n));
ok(p[2]===null&&p[0].w===[30,10,0][pl[0]]&&p[1].w===[30,10,0][pl[1]],'30 / 10 / 0 by place, nothing for the computer');ok(A2.pts===295+p[0].n&&S2.pts===p[1].n&&A2.gm===1&&S2.gm===1,'written to both accounts once');
await zz(1200);await st(s,w.t);srv.kill();await zz(300);fs.writeFileSync(__dirname+'/../vip.json',JSON.stringify([S.pid]));srv=up();await zz(800);const A3=await a.me(),S3=await s.me();ok(A3.pts===A2.pts&&S3.pts===S2.pts,'not paid again by polling or restart');
ok(p[0].a===295&&p[0].b===A2.pts&&A2.lv===R.level(A2.pts),'level follows points: '+A2.pts+' -> '+A2.lv);
ok(S3.all===1&&!A3.all&&(await s.q('/g/acc',{k:'wear',w:'ch',x:10}))[0]===200&&(await s.me()).ch===10&&(await s.q('/g/acc',{k:'wear',w:'ti',x:7}))[0]===400,'test account opens every design, others do not');
console.log(bad?'FAIL':'pay all ok');fs.rmSync(__dirname+'/../vip.json');await b.close();die(bad?1:0)})().catch(e=>{try{fs.rmSync(__dirname+'/../vip.json')}catch(x){}console.log('STOP pay',e.stack.slice(0,400));die(1)});
