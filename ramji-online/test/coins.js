// coins, shop, missions, challenges: server rules, straight on account.js functions over HTTP + database
const {spawn}=require('child_process'),fs=require('fs');const {F,listen}=require('./fake-providers.js');const fk=listen(3162);const B='http://localhost:3161';const R=require('../public/engine.js');const {DatabaseSync}=require('node:sqlite');
fs.rmSync('/tmp/data25',{recursive:true,force:true});let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL coin',m)};
const srv=spawn('node',['--no-warnings',__dirname+'/../server.js'],{env:{...process.env,PORT:3161,DATA_DIR:'/tmp/data25',BASE_URL:B,OAUTH_TEST:'http://localhost:3162',GOOGLE_CLIENT_ID:'test-id',GOOGLE_CLIENT_SECRET:'test-secret'},stdio:'inherit'});
const die=c=>{srv.kill();fk.close();process.exit(c)};setTimeout(()=>{console.log('STOP coin time');die(1)},58000).unref();const zz=ms=>new Promise(r=>setTimeout(r,ms));
const db=f=>{const d=new DatabaseSync('/tmp/data25/ramji.db');d.exec('PRAGMA busy_timeout=3000');const r=f(d);d.close();return r};
(async()=>{await zz(700);const {chromium}=require('playwright');const b=await chromium.launch();
const mk=async(sub,name)=>{const c=await b.newContext();F.who={sub,name};F.names[sub]=name;await c.request.get(B+'/g/auth/google');const o={c,q:async(p,d,t)=>{const r=await c.request.post(B+p,{data:d,headers:t?{authorization:'Bearer '+t}:{}});return [r.status(),await r.json()]},me:async()=>(await(await c.request.get(B+'/g/me')).json()).u};return o};
const a=await mk('q1','Ali'),s=await mk('q2','Sara');let A=await a.me(),S=await s.me();ok(A.coin===1000&&A.day===0&&A.has.length===0&&A.q.d.length===3&&A.q.s.n===0,'new account: start coins, three missions');
const buy=(o,w,x,d,c)=>o.q('/g/acc',{k:'buy',w,x,d,c});const set=(id,c)=>db(d=>d.prepare('UPDATE users SET coin=? WHERE id=?').run(c,id));
ok((await buy(a,'fr',7,0,1000))[1].r==='poor','no coins, no purchase');
for(const [w,x,d,c] of [['fr',6,0,0],['fr',13,0,0],['ti',7,0,0],['fr',7,3,0],['fr','7',0,0],['constructor',7,0,0],['__proto__',7,0,0],['fr',-7,0,0]])ok((await buy(a,w,x,d,c))[0]===400,'refused: '+[w,x,d]);
set(A.id,16600);ok((await buy(a,'fr',7,0,99999))[1].r==='stale'&&(await a.me()).coin===16600,'wrong balance refused, nothing taken');
let r=(await buy(a,'fr',7,7,16600))[1];ok(r.r==='bought'&&r.u.coin===15100&&r.u.fr===7&&r.u.has[0].t>6.9*R.DAY,'rent 1,500: 7 days, worn at once');
ok((await buy(a,'fr',7,7,16600))[1].r==='stale'&&(await a.me()).coin===15100,'same request again after a lost answer: not taken twice');
r=(await buy(a,'fr',7,7,15100))[1];ok(r.u.coin===13600&&r.u.has[0].t>13.9*R.DAY,'renting again adds 7 days');
ok((await buy(a,'fr',7,0,13600))[1].r==='poor','15,000 with 13,600: no');set(A.id,15000);r=(await buy(a,'fr',7,0,15000))[1];ok(r.r==='bought'&&r.u.coin===0&&r.u.has[0].t===0,'bought forever');set(A.id,19000);ok((await buy(a,'fr',7,0,19000))[1].r==='have'&&(await buy(a,'fr',7,7,19000))[1].r==='have'&&(await a.me()).coin===19000,'owned: not sold again');
r=(await buy(a,'ch',12,7,19000))[1];ok(r.u.ch===12&&r.u.coin===16500,'chair rent 2,500');db(d=>d.prepare("UPDATE own SET till=? WHERE k='ch'").run(Date.now()-1000));A=await a.me();ok(A.ch===1&&!A.has.some(o=>o.k==='ch')&&(await a.q('/g/acc',{k:'wear',w:'ch',x:12}))[0]===400,'rent over: back to the level chair, cannot be worn');
const two=await Promise.all([1,2,3,4].map(()=>buy(a,'bk',9,7,16500)));ok(two.filter(x=>x[1].r==='bought').length===1&&(await a.me()).coin===15500,'four taps at once: paid once');
ok((await s.q('/g/acc',{k:'wear',w:'fr',x:7}))[0]===400,'other account cannot wear it');
// games
const game=async(tot)=>{const [,v]=await a.q('/g/create',{name:'x',look:1}),[,w]=await s.q('/g/join',{c:v.c,name:'y',look:2});const act=(o,t,k,d)=>o.q('/g/act',{c:v.c,k,d,u:{g:0,n:0,m:0}},t);await act(a,v.t,'bot',{i:2});
 const st=async(o,t)=>(await o.c.request.get(`${B}/g/s?c=${v.c}&k=&g=0&n=0&m=0`,{headers:{authorization:'Bearer '+t}})).json();let g;for(let i=0;i<60;i++){g=await st(a,v.t);if(g.phase==='build')break;if(g.phase==='rest')break;await zz(250)}
 db(d=>{const r=JSON.parse(d.prepare('SELECT data x FROM rooms WHERE code=?').get(v.c).x);r.tot=tot;d.prepare('UPDATE rooms SET data=? WHERE code=?').run(JSON.stringify(r),v.c)});
 const rdy=async(o,t)=>{const x=await st(o,t);const h=R.arrange(x.r.got.concat(x.r.owner===x.you?[x.r.field]:[])).slice(0,5);return act(o,t,'ready',{rid:x.rid,h})};await rdy(a,v.t);await rdy(s,w.t);for(let i=0;i<60;i++){g=await st(a,v.t);if(g.phase==='rest')break;await zz(250)}return g};
const day=R.dayOf(Date.now()),wk=R.weekOf(day),mo=R.monthOf(day);const before=(await a.me());
let g=await game([300,150,0]),p=g.pay[0];const D=R.daily(day),q1=D.filter(m=>m.k!=='hm'&&m.of===1).reduce((x,m)=>x+m.c,0);A=await a.me();S=await s.me();console.log('pay',JSON.stringify(g.pay));
const hamA=p.hm?D.filter(m=>m.k==='hm').reduce((x,m)=>x+m.c,0):0;
ok(p.c===200&&p.q===q1+hamA&&A.coin===before.coin+200+q1+hamA&&A.day===200+q1+hamA,'win: 200 + mission '+q1);ok(g.pay[1].c===100&&S.coin===S.day+1000&&S.coin>=1100,'second: 100');ok(A.wp===p.n&&A.q.s.n===1&&A.q.w[0].n===1,'week points, streak and challenge counted');ok(g.pay[2]===null,'nothing for the computer');
// cap + challenges + streak
db(d=>{d.prepare('UPDATE tally SET coin=980 WHERE uid=? AND p=?').run(A.id,'d'+day);d.prepare('UPDATE tally SET wn=4,gm=11 WHERE uid=? AND p=?').run(A.id,'w'+wk);d.prepare('UPDATE tally SET wn=19 WHERE uid=? AND p=?').run(A.id,'m'+mo);d.prepare('UPDATE users SET stk=6,sday=? WHERE id=?').run(day-1,A.id)});
const b4=await a.me(),show=[b4.q.w[0].x,b4.q.w[1].x,b4.q.m[0].x,b4.q.s.x];g=await game([300,150,0]);p=g.pay[0];A=await a.me();console.log('pay2',JSON.stringify(p),A.day);
ok(p.c===20&&p.full===1&&A.day===1000&&A.coin===b4.coin+20,'daily limit 1,000 holds, missions included');
ok(p.got.map(x=>x.w).join()==='ch,bk,tb,fr'&&p.got.map(x=>x.x).join()===show.join(),'challenges give exactly the shown designs: '+show);
const o=k=>A.has.find(x=>x.k===k&&x.x===p.got.find(y=>y.w===k).x);ok(o('ch').t<=7*R.DAY&&o('ch').t>6.9*R.DAY&&o('tb').t>29.9*R.DAY&&p.got[3].x!==7,'7 and 30 days; the frame owned forever is skipped');
ok(A.q.s.n===7&&A.q.w[0].n===5,'shown as finished');
const sum=db(d=>d.prepare('SELECT sum(n) n FROM ledger WHERE uid=?').get(A.id).n),man=16600-0; // hand-set amounts are not in the ledger
const L=db(d=>d.prepare("SELECT sum(n) n FROM ledger WHERE uid=? AND why IN('game','daily')").get(A.id).n);ok(L===200+q1+hamA+20,'ledger matches earnings');
const f=await a.q('/g/acc',{k:'link',x:S.link});await s.q('/g/acc',{k:'yes',id:A.id});const fr=(await a.me()).friends[0];ok(fr&&fr.wp===(await s.me()).wp&&fr.coin===undefined,'friend: week points seen, coins not');
await a.q('/g/acc',{k:'delete'});ok(db(d=>['own','tally','ledger'].every(t=>d.prepare(`SELECT count(*) n FROM ${t} WHERE uid=?`).get(A.id).n===0)),'deleting the account removes coins, designs, counters');
console.log(bad?'FAIL':'coins all ok');await b.close();die(bad?1:0)})().catch(e=>{console.log('STOP coin',e.stack.slice(0,500));die(1)});
