// coin arenas and stakes: money rules over HTTP + database (no browser)
const {spawn}=require('child_process'),fs=require('fs');const {F,listen}=require('./fake-providers.js');const fk=listen(3442);const B='http://localhost:3441';const R=require('./app/public/engine.js');const {DatabaseSync}=require('node:sqlite');const DD=fs.mkdtempSync(require('os').tmpdir()+'/ramji44-');
let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL arena',m)};
const srv=spawn('node',['--no-warnings',__dirname+'/../server.js'],{env:{...process.env,PORT:3441,DATA_DIR:DD,BASE_URL:B,OAUTH_TEST:'http://localhost:3442',GOOGLE_CLIENT_ID:'test-id',GOOGLE_CLIENT_SECRET:'test-secret'},stdio:'inherit'});
const die=c=>{srv.kill();fk.close();process.exit(c)};setTimeout(()=>{console.log('STOP arena time');die(1)},95000).unref();const zz=ms=>new Promise(r=>setTimeout(r,ms));
const db=f=>{const d=new DatabaseSync(DD+'/ramji.db');d.exec('PRAGMA busy_timeout=3000');const r=f(d);d.close();return r};
const room=c=>{const x=db(d=>d.prepare('SELECT data x FROM rooms WHERE code=?').get(c));return x&&JSON.parse(x.x)}, setR=(c,f)=>db(d=>{const r=JSON.parse(d.prepare('SELECT data x FROM rooms WHERE code=?').get(c).x);f(r);d.prepare('UPDATE rooms SET data=?,due=1 WHERE code=?').run(JSON.stringify(r),c)});
(async()=>{await zz(700);const {request}=require('playwright');
const mk=async(sub,name)=>{const c=await request.newContext();F.who={sub,name};F.names[sub]=name;await c.get(B+'/g/auth/google');const o={c,name,q:async(p,d,t)=>{const r=await c.post(B+p,{data:d,headers:t?{authorization:'Bearer '+t}:{}});return [r.status(),await r.json()]},me:async()=>(await(await c.get(B+'/g/me')).json()).u,st:async v=>{const r=await c.get(`${B}/g/s?c=${v.c}&k=&g=0&n=0&m=0`,{headers:{authorization:'Bearer '+v.t}});return {s:r.status(),...await r.json()}},act:(v,k,d={})=>o.q('/g/act',{c:v.c,k,d,u:{g:0,n:0,m:0}},v.t)};o.id=(await o.me()).id;return o};
const coin=async o=>(await o.me()).coin, setc=(o,n)=>db(d=>d.prepare('UPDATE users SET coin=? WHERE id=?').run(n,o.id)), ar=(o,a,goal=50)=>o.q('/g/arena',{a,goal,name:o.name,look:1});
const P=[];for(const [i,n] of ['Ali','Sara','Omid','Nila','Reza'].entries())P.push(await mk('w'+i,n));const [a,s,o,n,z]=P; db(d=>{for(const p of P)d.prepare('INSERT INTO tally(uid,p,at,gm,wn,hm) VALUES(?,?,?,100,100,100)').run(p.id,'d'+R.dayOf(Date.now()),Date.now())}); /* day missions already done: only entries and prizes move coins */
ok(await coin(a)===1000,'new account: 1,000 coins');ok((await a.q('/g/acc',{k:'daily'}))[1].r==='got'&&await coin(a)===1100,'daily gift 100');
{const l=await Promise.all([1,2,3].map(()=>a.q('/g/acc',{k:'daily'})));ok(l.every(x=>x[1].r==='wait')&&await coin(a)===1100&&(await a.me()).dn>86e6,'second gift only after 24 hours')}
const g=await request.newContext();ok((await g.post(B+'/g/arena',{data:{a:1,goal:50,name:'Guest',look:1}})).status()===401,'guests cannot enter');
for(const d of [{a:0,goal:50},{a:9,goal:50},{a:1,goal:60},{a:'1x',goal:50},{a:-1,goal:100}])ok((await a.q('/g/arena',d))[0]===400,'refused '+JSON.stringify(d));
ok((await ar(a,5))[1].e==='poor','10,000 arena with 1,100 coins: no');
let va=(await ar(a,1))[1];ok(va.c&&await coin(a)===1000,'entry 100 set aside');let x=await a.st(va);ok(x.phase==='lobby'&&x.ar===1&&x.goal===50&&x.tb==='a1'&&x.lead===-1&&x.till>x.now+27000,'search page: arena table, 30 seconds');
await a.act(va,'leave');ok(await coin(a)===1100&&!room(va.c),'cancel: coins back, table gone');
va=(await ar(a,1))[1];let v2=(await ar(a,2))[1];ok(await coin(a)===900&&(await a.st(va)).s!==200,'second search closes the first and returns its coins');await a.act(v2,'leave');
va=(await ar(a,1))[1];const vh=(await ar(z,1,100))[1];ok(vh.c!==va.c,'50 and 100 point queues are apart');await z.act(vh,'leave');
const [vs,vo]=(await Promise.all([ar(s,1),ar(o,1)])).map(x=>x[1]);ok(vs.c===va.c&&vo.c===va.c,'two more: same table');
ok((await a.act(va,'bot',{i:1}))[1].e==='no'&&(await a.act(va,'set',{open:1}))[1].e==='no','no leader powers in an arena');ok((await n.q('/g/join',{c:va.c,name:'x',look:1}))[1].e!==undefined,'no entering by link');
const wait=async(f,ms=9000)=>{for(let i=0;i<ms/250;i++){const y=await f();if(y)return y;await zz(250)}};const V=[[a,va],[s,vs],[o,vo]];
const poll=(c,ph)=>wait(async()=>{let y;for(const [p,v] of V)y=await p.st(v);return y.phase!=='lobby'&&(!ph||y.phase===ph)&&y});
const finish=async(L,tot)=>{ // set totals, then end the round with a minus of the last player
 for(let i=0;i<40;i++){for(const [p,v] of L)await p.st(v);const r=room(L[0][1].c);if(r.phase==='build')break;if(r.phase==='rest'&&!r.res.over)for(const [p,v] of L)await p.act(v,'next',{rid:r.rid});await zz(250)}
 const c=L[0][1].c;setR(c,r=>{r.tot=[...tot]});const r=room(c),[p,v]=L[L.length-1];const i=(await p.st(v)).you;setR(c,r=>{r.tot[i]+=3;r.negs[i]=0});return (await p.act(v,'minus',{rid:r.rid}))[1]};
await poll(va.c);ok(!db(d=>d.prepare('SELECT 1 FROM queue WHERE code=?').get(va.c)),'started: out of the queue');
ok((await ar(a,1))[1].re===1&&await coin(a)===1000,'entering again during a game opens the same game, nothing paid twice');va=(await ar(a,3))[1];V[0][1]=va;ok(va.c===vs.c,'also from another arena');
ok((await a.act(va,'sub',{i:1}))[1].e==='no','computer cannot be put in for a player');
let r=await finish(V,[60,40,20]);ok(r.res&&r.res.over&&r.goal===50,'50-point game ends at 50');console.log(JSON.stringify(r.pay));
ok(await coin(a)===1200&&await coin(s)===1000&&await coin(o)===900,'200 / 100 / 0');A=await a.me();ok(A.pts-(r.pay[0].h+r.pay[0].f)===15&&(await s.me()).pts===5&&A.day<=100,'15 / 5 / 0 points');
ok((await a.act(va,'next',{rid:r.rid}))[1].e==='old','no free second game');await a.st(va);await a.act(va,'leave');ok(await coin(a)===1200,'leaving after the end changes nothing');
{const h=(await a.q('/g/acc',{k:'hist'}))[1].r;ok(h.length===1&&h[0].l.find(y=>y.me).c>=200,'history shows the coins')}
// leaver
for(const p of [a,s,o])setc(p,1000);const go3=async(k,goal)=>{const l=[];for(const p of [a,s,o])l.push([p,(await ar(p,k,goal))[1]]);V.splice(0,3,...l);await poll();return l};
let L=await go3(4,100);await a.act(L[0][1],'leave');ok(await coin(a)===0&&(await a.st(L[0][1])).s===403,'leaving mid-game: no refund');ok((await a.q('/g/join',{c:L[0][1].c,name:'Ali',look:1}))[1].e!==undefined,'and no way back in');
r=await finish(L.slice(1),[150,30,60]);ok(r.res.over&&await coin(o)===2000&&await coin(s)===1000,'the two who stayed share first and second, the computer takes nothing');ok(db(d=>d.prepare('SELECT count(*) n FROM bets').get().n)===0,'nothing left aside');
// tie
for(const p of [a,s,o])setc(p,1000);L=await go3(1,50);r=await finish(L,[70,70,10]);ok(await coin(a)===1050&&await coin(s)===1050&&await coin(o)===900,'equal firsts: 150 each');
// alone: computers after 30 s
setc(n,1000);let vn=(await ar(n,2))[1];setR(vn.c,r=>{r.till=Date.now()-1});x=await n.st(vn);ok(x.seats.filter(q=>q&&q.bot).length===2,'time over: two computers, marked as computers');V.splice(0,3,[n,vn]);await poll();r=await finish([[n,vn]],[0,0,0].map((_,i)=>i===x.you?90:10));ok(await coin(n)===1200&&(await n.me()).pts===0&&(await n.me()).gm===0,'against computers: coins yes, points no');
// big arena: never computers
setc(n,20000);vn=(await ar(n,5))[1];ok(await coin(n)===10000,'10,000 set aside');setR(vn.c,r=>{r.till=Date.now()-1});x=await n.st(vn);ok(x.s===403&&x.e==='none'&&await coin(n)===20000,'nobody came: no computer, full entry back');
// phone gone while searching
vn=(await ar(n,6))[1]||{};setc(n,60000);vn=(await ar(n,6))[1];db(d=>{d.prepare('UPDATE seen SET at=at-60000 WHERE code=?').run(vn.c)});setR(vn.c,r=>{r.seats[0].at-=60000});const vz=(setc(z,60000),(await ar(z,6))[1]);await wait(async()=>await coin(n)===60000,24000);ok(await coin(n)===60000,'phone switched off during the search: coins back');await z.act(vz,'leave');ok(await coin(z)===60000,'the other cancels: back');
// table lost completely
vz1=(await ar(z,1))[1];db(d=>{d.prepare('DELETE FROM rooms WHERE code=?').run(vz1.c);d.prepare('DELETE FROM queue WHERE code=?').run(vz1.c)});await wait(async()=>await coin(z)===60000,24000);ok(await coin(z)===60000,'table lost: coins found again');
// block
await a.q('/g/acc',{k:'block',id:s.id});for(const p of [a,s])setc(p,1000);const b1=(await ar(a,1))[1],b2=(await ar(s,1))[1];ok(b1.c!==b2.c,'blocked people are not put together');await a.act(b1,'leave');await s.act(b2,'leave');await a.q('/g/acc',{k:'unblock',id:s.id});
// stakes among friends
const cr=(p,d)=>p.q('/g/create',{name:p.name,look:1,...d}), jo=(p,c)=>p.q('/g/join',{c,name:p.name,look:1});for(const p of [a,s,o])setc(p,1000);
for(const bet of [5,1.5,-10,'100',2e6])ok((await cr(a,{bet}))[0]===400,'stake refused: '+bet);ok((await cr(a,{bet:1001}))[1].e==='poor','stake above own coins: no');
let c=(await cr(a,{bet:750,goal:50}))[1];ok(await coin(a)===250,'maker has accepted, 750 aside');const js=(await jo(s,c.c))[1],jx=await(await g.post(B+'/g/join',{data:{c:c.c,name:'Guest',look:1}})).json();ok(jx.e==='login1','guest cannot sit at a stake table');setc(o,700);const jo1=(await jo(o,c.c))[1];
ok((await a.act(c,'bot',{i:2}))[1].e==='no','no computer at a stake table');ok((await o.act(jo1,'bet'))[1].e==='poor','too few coins: cannot accept');await s.act(js,'bet');ok((await s.act(js,'bet'))[1].ok===1&&await coin(s)===250,'accepting twice takes once');
await zz(2600);ok((await a.st(c)).phase==='lobby','not started until all three accept');await s.act(js,'leave');ok(await coin(s)===1000,'leaving before the start: back');const js2=(await jo(s,c.c))[1];await s.act(js2,'bet');setc(o,1000);await o.act(jo1,'bet');
V.splice(0,9,[a,c],[s,js2],[o,jo1]);await poll();const you=(await Promise.all(V.map(([p,v])=>p.st(v)))).map(q=>q.you);const T=[0,0,0];T[you[0]]=20;T[you[1]]=55;T[you[2]]=30;r=await finish(V,T);ok(await coin(s)===1750&&await coin(o)===1000&&await coin(a)===250,'1,500 / 750 / 0');
ok((await a.act(c,'next',{rid:r.rid}))[1].e==='poor','again without enough coins: no');await s.act(js2,'next',{rid:r.rid});ok(await coin(s)===1000,'again: new entry');await a.act(c,'leave');await wait(async()=>{await s.st(js2);await o.st(jo1);const q=room(c.c);if(q.phase==='rest'&&!q.next[you[2]])await o.act(jo1,'next',{rid:r.rid});return q.phase==='lobby'},12000);x=await s.st(js2);ok(x.phase==='lobby'&&x.seats.filter(Boolean).length===2&&await coin(s)===1750&&await coin(o)===1000,'one left: back to waiting, coins returned');
// panel notice, invite, delete
db(d=>{for(let i=0;i<5;i++)d.prepare('INSERT INTO wins VALUES(?,?,?,?)').run(a.id,s.id,Date.now(),1000)});ok(db(d=>d.prepare('SELECT count(*) n FROM wins').get().n)>=8,'who won from whom is kept');
const y=await mk('new1','Nima');await y.q('/g/acc',{k:'link',x:(await a.me()).link});const ca=await coin(a);db(d=>d.prepare('UPDATE users SET gm=2 WHERE id=?').run(y.id));ok(db(d=>d.prepare('SELECT by FROM refs WHERE uid=?').get(y.id).by)===a.id,'invited friend noted');
{const c=(await cr(y,{goal:50}))[1],w=(await jo(z,c.c))[1];await y.act(c,'bot',{i:2});V.splice(0,3,[y,c],[z,w]);await poll();const cz=await coin(z);r=await finish(V,[60,20,0]);const Y=await y.me();ok(await coin(a)===ca+2000,'third game: inviter +2,000');ok(Y.coin-Y.day===1500&&r.pay[0].c===100,'friend +500, and 100 for a 50-point win without stake')}
await z.q('/g/acc',{k:'link',x:(await a.me()).link});ok(!db(d=>d.prepare('SELECT 1 FROM refs WHERE uid=?').get(z.id)),'an old account brings no invite reward');
await y.q('/g/acc',{k:'delete'});const y2=await mk('new1','Nima');ok(await coin(y2)===0,'deleted and made again: no second start gift');
ok(db(d=>d.prepare("SELECT count(*) n FROM users WHERE coin<0").get().n)===0,'nobody below zero');
console.log(bad?'FAIL':'arena all ok');die(bad?1:0)})().catch(e=>{console.log('STOP arena',e.stack.slice(0,600));die(1)});
