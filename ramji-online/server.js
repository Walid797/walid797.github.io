'use strict';
const http=require('http'),fs=require('fs'),path=require('path'),os=require('os'),zlib=require('zlib'),crypto=require('crypto');
const {DatabaseSync}=require('node:sqlite');
const R=require('./public/engine.js');

/* داده بیرون از پوشه برنامه می‌ماند تا با هر نسخه نو پاک نشود */
const dir=process.env.DATA_DIR||path.join(os.homedir(),'ramji-data'); fs.mkdirSync(dir,{recursive:true,mode:0o700});
const db=new DatabaseSync(path.join(dir,'ramji.db'));
db.exec(`PRAGMA busy_timeout=4000;PRAGMA journal_mode=WAL;PRAGMA synchronous=NORMAL;
CREATE TABLE IF NOT EXISTS rooms(code TEXT PRIMARY KEY,v INTEGER NOT NULL,due INTEGER NOT NULL,upd INTEGER NOT NULL,data TEXT NOT NULL) STRICT;
CREATE TABLE IF NOT EXISTS voice(id INTEGER PRIMARY KEY AUTOINCREMENT,code TEXT NOT NULL,seat INTEGER NOT NULL,at INTEGER NOT NULL,data BLOB NOT NULL) STRICT;
CREATE INDEX IF NOT EXISTS voice_code ON voice(code,id);
CREATE TABLE IF NOT EXISTS queue(code TEXT PRIMARY KEY,ar INTEGER NOT NULL,goal INTEGER NOT NULL,at INTEGER NOT NULL) STRICT;
CREATE TABLE IF NOT EXISTS seen(code TEXT NOT NULL,seat INTEGER NOT NULL,at INTEGER NOT NULL,PRIMARY KEY(code,seat)) STRICT;`);
const q={get:db.prepare('SELECT v,due,data FROM rooms WHERE code=?'),head:db.prepare('SELECT v,due FROM rooms WHERE code=?'),
  ins:db.prepare('INSERT INTO rooms VALUES(?,1,?,?,?)'),put:db.prepare('UPDATE rooms SET v=v+1,due=?,upd=?,data=? WHERE code=?'),
  seen:db.prepare('INSERT INTO seen VALUES(?,?,?) ON CONFLICT(code,seat) DO UPDATE SET at=excluded.at'),on:db.prepare('SELECT seat,at FROM seen WHERE code=?'),
  vput:db.prepare('INSERT INTO voice(code,seat,at,data) VALUES(?,?,?,?)'),vget:db.prepare('SELECT id,seat,data FROM voice WHERE code=? AND id>? AND at>? AND seat<>? ORDER BY id LIMIT 48'),vold:db.prepare('DELETE FROM voice WHERE at<?'),
  qin:db.prepare('INSERT INTO queue VALUES(?,?,?,?)'),qout:db.prepare('DELETE FROM queue WHERE code=?'),qfind:db.prepare('SELECT code FROM queue WHERE ar=? AND goal=? ORDER BY at LIMIT 50'),qall:db.prepare('SELECT code FROM queue'),del:db.prepare('DELETE FROM rooms WHERE code=?'),
  old:db.prepare('DELETE FROM rooms WHERE upd<?'),oldSeen:db.prepare('DELETE FROM seen WHERE at<?'),n:db.prepare('SELECT count(*) n FROM rooms')};
const PK=JSON.parse(fs.readFileSync(path.join(__dirname,'package.json'),'utf8')).version, K=require('./backup.js')(db,dir,PK); K.before();
/* هر تغییر در یک تراکنش: حتی اگر هاست چند پروسه اجرا کند، دو حرکت روی هم نمی‌افتد */
function edit(code,fn,pre){db.exec('BEGIN IMMEDIATE');try{const o=edit1(code,fn,pre);db.exec('COMMIT');return o}catch(e){try{db.exec('ROLLBACK')}catch(_){}throw e}}
/* همان کار، داخل تراکنشی که باز است. سکه‌های کنارگذاشته، پس‌داده و جایزه همین‌جا و همراه با خود میز نوشته می‌شود */
function edit1(code,fn,pre){
  const row=q.get.get(code);if(!row)return null;
  const r=JSON.parse(row.data),now=Date.now();if(pre)pre(r,now);let ch=prune(r,code,now);if(R.advance(r,now)||pre)ch=true;const out=fn(r,now);if(out.ch)ch=true;if(r.owe&&r.owe.length||r.back||r.lost){A.flow(r,code);ch=true}if(ch)R.order(r);
  if(ch){
    if(r.ar&&r.phase==='lobby'&&!r.seats.some(Boolean)&&!r.xo){q.qout.run(code);q.del.run(code);return out}
    if(r.ar&&(r.phase!=='lobby'||!r.seats.some(Boolean)))q.qout.run(code);
    q.put.run(R.due(r),now,JSON.stringify(r),code)}
  return out;
}
/* در جستجوی میدان، کسی که گوشی‌اش خاموش یا بسته شده جای خود را از دست می‌دهد و سکه‌اش برمی‌گردد؛ بازی با جای خالی آغاز نمی‌شود */
const AWAY=25000;
function prune(r,code,now){
  if(!r.ar||r.phase!=='lobby')return false; const at={}; for(const x of q.on.all(code))at[x.seat]=x.at; let ch=false;
  r.seats.forEach((s,i)=>{if(s&&!s.bot&&now-Math.max(s.at,at[i]||0)>AWAY){R.unseat(r,i,now,'none');ch=true}});
  return ch;
}
/* میدان سکه: کسی بازی سکه‌ای ناتمام داشته باشد، به همان برمی‌گردد. وگرنه در صف همان میدان می‌نشیند یا صف نو باز می‌کند */
function arena(acc,who,tok,a,goal){
  const ar=R.ARENA[a-1]; db.exec('BEGIN IMMEDIATE');
  try{
    const now=Date.now(), end=o=>{db.exec('COMMIT');return o};
    for(const c of A.bets(acc.id)){
      const o=edit1(c,r=>{const i=r.seats.findIndex(s=>s&&!s.bot&&s.uid===acc.id);if(i<0||!r.seats[i].pd)return{i:-1};if(r.phase==='lobby'||R.ended(r)){if(r.ar)R.unseat(r,i,now,'moved');else return{i:-1,hold:1};return{ch:1,i:-1}}r.seats[i].tok=who.tok;return{ch:1,i}});
      if(o&&o.hold)return end({e:'busy'}); if(o&&o.i>=0){q.seen.run(c,o.i,now);return end({c,re:1})}
    }
    if(A.coins(acc.id)<ar.e)return end({e:'poor'});
    const sit=r=>{const i=r.phase==='lobby'?r.seats.indexOf(null):-1;if(i<0||r.seats.some(s=>s&&s.uid&&(s.uid===acc.id||A.cut(s.uid,acc.id))))return{i:-1};R.sit(r,i,{...who,pd:ar.e});R.seek(r,now);R.seated(r,now);return{ch:1,i}};
    for(const {code} of q.qfind.all(a,goal)){const o=edit1(code,sit);if(o&&o.i>=0){if(!A.stake(acc.id,code,ar.e,now))throw new Error('stake');q.seen.run(code,o.i,now);return end({c:code})}}
    if(q.n.get().n>5000)return end({e:'busy1'});
    const r=R.room({goal,bet:ar.e,ar:a}), code=newCode(); sit(r); if(!A.stake(acc.id,code,ar.e,now))throw new Error('stake'); q.ins.run(code,R.due(r),now,JSON.stringify(r)); q.qin.run(code,a,goal,now); q.seen.run(code,0,now); return end({c:code});
  }catch(e){try{db.exec('ROLLBACK')}catch(_){}throw e}
}
/* هر ۲۰ ثانیه: صف‌هایی که کسی در آن نمانده بسته می‌شود و سکه هیچ‌کس در میز گم‌شده نمی‌ماند */
function sweep(){
  try{const now=Date.now(); for(const {code} of q.qall.all())if(!edit(code,()=>({})))q.qout.run(code);
    for(const c of A.waiting(now-600000)){const at={};for(const x of q.on.all(c))at[x.seat]=x.at;edit(c,r=>{let ch=0;if(r.bet&&!r.ar&&(r.phase==='lobby'||R.ended(r)))r.seats.forEach((s,i)=>{if(s&&s.pd&&now-Math.max(s.at||0,at[i]||0)>600000){r.back=[...(r.back||[]),s.uid];s.pd=0;ch=1}});if(ch&&r.phase==='lobby')R.seated(r,now);return{ch}})}
    A.orphans()}catch(e){console.error('sweep',e.message)}
}
const hash=t=>crypto.createHash('sha256').update(t).digest('hex');
const seatOf=(r,tok)=>{const h=hash(tok);return r.seats.findIndex(s=>s&&s.tok===h)};
/* جای این گوشی: ۰ تا ۲ بازیکن، ۳ به بالا تماشاچی */
const whoOf=(r,tok)=>{const i=seatOf(r,tok);if(i>=0)return i;const h=hash(tok),s=(r.sp||[]).find(x=>x.tok===h);return s?s.n:-1};
const lost=(r,tok)=>((r.xo||[]).find(x=>x.t===hash(tok))||{}).e||((r.outs||[]).includes(hash(tok))?'out':'seat');
const ABC='abcdefghjkmnpqrstuvwxyz23456789', newCode=()=>Array.from({length:10},()=>ABC[crypto.randomInt(ABC.length)]).join('');
const isCode=c=>typeof c==='string'&&/^[a-z2-9]{10}$/.test(c), isTok=t=>typeof t==='string'&&/^[\w-]{43}$/.test(t);

/* سقف درخواست */
const hits=new Map(); setInterval(()=>hits.clear(),600000).unref();
const over=(k,max)=>{const n=(hits.get(k)||0)+1;hits.set(k,n);return n>max};
const ipOf=q=>String(q.headers['x-forwarded-for']||q.socket.remoteAddress||'').split(',')[0].trim();

const HEAD={'X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','X-Frame-Options':'DENY','Permissions-Policy':'camera=(self), geolocation=(), microphone=(self)',
  'Content-Security-Policy':"default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; font-src 'self'; connect-src 'self'; manifest-src 'self'; worker-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'"};
function json(q,s,code,o){
  if(s.destroyed||s.writableEnded)return; let b=Buffer.from(JSON.stringify(o)); const h={'X-Content-Type-Options':'nosniff','Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store'};
  if(b.length>700&&/\bgzip\b/.test(q.headers['accept-encoding']||'')){b=zlib.gzipSync(b);h['Content-Encoding']='gzip'}
  h['Content-Length']=b.length; s.writeHead(code,h); s.end(b);
}
const text=(q,max)=>new Promise((ok,no)=>{let n=0;const l=[];q.on('data',c=>{n+=c.length;if(n>max){no(Object.assign(new Error('big'),{code:413}));q.destroy()}else l.push(c)});q.on('end',()=>{ok(Buffer.concat(l).toString())});q.on('error',no)});
const body=async(q,max=12000)=>{const x=await text(q,max);try{const o=JSON.parse(x||'{}');if(!o||typeof o!=='object')throw 0;return o}catch(e){throw Object.assign(new Error('json'),{code:400})}};

const V=require('./drive.js')({dir,copy:K.newest,test:process.env.OAUTH_TEST});
const A=require('./account.js')({db,drive:V,R,json,HEAD,hash,isCode,over,push:require('./push.js')({db,dir,base:(process.env.BASE_URL||'https://ramji.hoshmand.net').replace(/\/$/,''),test:process.env.OAUTH_TEST}),seats:c=>{const r=q.get.get(c);return r?JSON.parse(r.data).seats.map(s=>s&&s.uid||''):[]},room:c=>{const r=q.get.get(c);return r?JSON.parse(r.data):null}});
setInterval(sweep,20000).unref(); setImmediate(sweep);
const present=(code,now)=>{const o=[0,0,0];for(const x of q.on.all(code))if(x.seat<3&&now-x.at<R.OFFLINE)o[x.seat]=1;return o};
const touched=new Map(); setInterval(()=>touched.clear(),3600000).unref();

/* هیچ درخواستی نگه داشته نمی‌شود: هاست اشتراکی با چند اتصالِ منتظر گیر می‌کند (آزمایش شد). گوشی هر w میلی‌ثانیه می‌پرسد */
const pace=(r,now)=>r.phase==='lobby'?(r.startAt?700:1500):r.ev.length&&now-r.ev[r.ev.length-1].at<15000?800:r.phase==='build'?r.ready.some(Boolean)?800:1800:r.seats.some((s,i)=>s&&!s.bot&&r.next[i])?700:1200;
function state(code,seat,tok,u,known){
  const now=Date.now(); let h=q.head.get(code); if(!h)return [404,{e:'gone'}];
  const empty=!present(code,now).some(Boolean), last=touched.get(code+seat)||0; if(now-last>8000){touched.set(code+seat,now);q.seen.run(code,seat,now)}
  if(empty&&seat<3){edit(code,()=>({}),R.wake);h=q.head.get(code)}else if(h.due&&now>=h.due){edit(code,()=>({}));h=q.head.get(code)}
  let r,i; const read=()=>{h=q.head.get(code);r=JSON.parse(q.get.get(code).data);i=whoOf(r,tok);return i<0};
  if(read())return [403,{e:lost(r,tok)}];
  if(i<3&&r.seats[i].bot){edit(code,x=>{const j=seatOf(x,tok);return{ch:j>=0&&R.back(x,j)}});if(read())return [403,{e:'seat'}]}
  const uid=i<3?r.seats[i].uid:(R.spec(r,i)||{}).uid; if(now-last>8000&&uid)A.atTable(uid,code);
  const on=present(code,now);
  /* تا هیچ بازیکنی وصل نیست (برق رفته)، پرسش تماشاچی مهلت کسی را تمام نمی‌کند */
  if((i<3||on.some(Boolean))&&R.watch(r,on,now)){edit(code,x=>({ch:R.watch(x,on,now)}));if(read())return [403,{e:lost(r,tok)}]}
  if(R.crowd(r).length){const seen={};for(const x of q.on.all(code))seen[x.seat]=x.at;if(R.fading(r,seen,now).length){edit(code,x=>{const l=R.fading(x,seen,now);l.forEach(s=>R.dismiss(x,s,'faded'));return{ch:l.length>0}});if(read())return [403,{e:lost(r,tok)}]}}
  const k=h.v+'.'+on.join(''), w=pace(r,now), d=h.due>now?h.due-now+60:undefined; /* d: تا رویداد بعدی چقدر مانده */
  return [200,k===known?{k,w,d,same:1,now}:{k,w,d,...R.view(r,i,now,{on,g:+u.g,n:+u.n,m:+u.m})}];
}
function poll(rq,s,u){
  const code=u.get('c'),tok=(rq.headers.authorization||'').slice(7); if(!isCode(code)||!isTok(tok))return json(rq,s,400,{e:'bad'});
  const row=q.get.get(code); if(!row)return json(rq,s,404,{e:'gone'});
  const now0=JSON.parse(row.data), seat=whoOf(now0,tok); if(seat<0)return json(rq,s,403,{e:lost(now0,tok)});
  json(rq,s,...state(code,seat,tok,{g:u.get('g'),n:u.get('n'),m:u.get('m')},u.get('k')||''));
}
/* صاحب بازی از پنل ادمین یک میز فعال را آرام می‌بیند: میز و کارت‌های بازشده و امتیازها، بی صدا.
   فقط خواندن است؛ هیچ‌چیز میز عوض نمی‌شود و هیچ تماشاچی ساخته نمی‌شود، پس بازیکنان چیزی نمی‌بینند. */
function peek(rq,s,u){
  const code=u.get('c'); if(!isCode(code))return json(rq,s,400,{e:'bad'});
  if(!A.owner(rq))return json(rq,s,403,{e:'no'});
  const row=q.get.get(code); if(!row)return json(rq,s,404,{e:'gone'});
  const now=Date.now(), r=JSON.parse(row.data), h=q.head.get(code), on=present(code,now);
  const k=h.v+'.'+on.join(''), known=u.get('k')||'', w=pace(r,now), d=h.due>now?h.due-now+60:undefined;
  return json(rq,s,200,k===known?{k,w,d,same:1,now}:{k,w,d,...R.view(r,-1,now,{on,g:+u.get('g'),n:+u.get('n'),m:+u.get('m'),ghost:1})});
}
/* صدای پشتیبان: وقتی شبکه موبایل راه مستقیم گوشی به گوشی را می‌بندد، تکه‌های کوتاه صدا از این‌جا می‌گذرد. چند ثانیه بعد پاک می‌شود و هیچ‌جا ضبط نمی‌ماند */
const raw=(q,max)=>new Promise((ok,no)=>{let n=0;const l=[];q.on('data',c=>{n+=c.length;if(n>max){no(Object.assign(new Error('big'),{code:413}));q.destroy()}else l.push(c)});q.on('end',()=>ok(Buffer.concat(l)));q.on('error',no)});
let swept=0;
async function voice(rq,s,u){
  const code=u.get('c'),tok=(rq.headers.authorization||'').slice(7); if(!isCode(code)||!isTok(tok))return json(rq,s,400,{e:'bad'});
  const row=q.get.get(code), rm=row&&JSON.parse(row.data), seat=row?whoOf(rm,tok):-1; if(seat<0)return json(rq,s,row?403:404,{e:row?'seat':'gone'}); const now=Date.now();
  if(rq.method==='POST'){
    if(seat>2&&!R.spec(rm,seat).mic)return json(rq,s,403,{e:'no'}); if(over('v'+hash(tok),3500))return json(rq,s,429,{e:'slow'}); const b=await raw(rq,4000); if(b.length<8)return json(rq,s,400,{e:'bad'});
    q.vput.run(code,seat,now,b); if(now-swept>5000){swept=now;q.vold.run(now-12000)} s.writeHead(204,{'Cache-Control':'no-store'}); return s.end();
  }
  const l=q.vget.all(code,Math.max(0,+u.get('a')||0),now-1800,seat).filter(x=>R.hears(rm,seat,x.seat)).slice(0,12), h={'Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}; if(!l.length){s.writeHead(204,h);return s.end()}
  const out=Buffer.concat(l.flatMap(x=>{const k=Buffer.alloc(7);k.writeUInt32LE(x.id,0);k[4]=x.seat;k.writeUInt16LE(x.data.length,5);return [k,Buffer.from(x.data)]})); s.writeHead(200,{...h,'Content-Type':'application/octet-stream','Content-Length':out.length}); s.end(out);
}
/* راه پشتیبان صدا (TURN) برای شبکه‌هایی که اتصال مستقیم را می‌بندند. کلید فقط در سرور است؛ گوشی رمز کوتاه‌مدت می‌گیرد */
const STUN={urls:['stun:stun.cloudflare.com:3478','stun:stun.l.google.com:19302']}, TID=process.env.TURN_KEY_ID, TKEY=process.env.TURN_KEY_TOKEN, TURL=process.env.TURN_API||'https://rtc.live.cloudflare.com'; let turn=null, turnBad=0;
async function relays(){
  const n=Date.now(); if(!TID||!TKEY)return []; if(turn&&n-turn.at<7200000)return turn.l; if(n-turnBad<60000)return [];
  try{const r=await fetch(`${TURL}/v1/turn/keys/${encodeURIComponent(TID)}/credentials/generate-ice-servers`,{method:'POST',headers:{authorization:'Bearer '+TKEY,'content-type':'application/json'},body:'{"ttl":21600}',signal:AbortSignal.timeout(5000)}); if(!r.ok)throw new Error('HTTP '+r.status);
    const l=[].concat((await r.json()).iceServers||[]).filter(x=>x&&x.username&&x.credential).map(x=>({urls:[].concat(x.urls).filter(u=>/^turns?:/.test(u)&&!/:53(\?|$)/.test(u)),username:x.username,credential:x.credential})).filter(x=>x.urls.length); if(!l.length)throw new Error('empty'); turn={at:n,l}; return l;
  }catch(e){turnBad=n;console.error('turn',e.message);return []}
}
async function iceOf(rq,s,u){
  const code=u.get('c'),tok=(rq.headers.authorization||'').slice(7); if(!isCode(code)||!isTok(tok))return json(rq,s,400,{e:'bad'}); const row=q.get.get(code); if(!row||whoOf(JSON.parse(row.data),tok)<0)return json(rq,s,403,{e:'seat'});
  if(over('t'+hash(tok),40))return json(rq,s,429,{e:'slow'}); const l=await relays(); return json(rq,s,200,{l:[STUN,...l],t:l.length?1:0});
}
/* قبول شرط: سکه همان دم کنار گذاشته می‌شود؛ با رفتن از میز پیش از آغاز، برمی‌گردد */
function wager(r,i,acc,code,now){
  const s=r.seats[i]; if(!r.bet||r.ar||!s||!acc||s.uid!==acc.id)return{e:'no',i}; if(s.pd)return{ch:0,i}; if(A.bets(acc.id).length)return{e:'busy',i}; if(!A.stake(acc.id,code,r.bet,now))return{e:'poor',i};
  s.pd=r.bet; s.at=s.at||now; R.seated(r,now); return{ch:1,i};
}
async function post(rq,s,p){
  if(p==='/g/auth/facebook/delete')return A.fbDelete(rq,s,await text(rq,8000));
  if(!/^application\/json/.test(rq.headers['content-type']||''))return json(rq,s,415,{e:'type'});
  const ip=ipOf(rq), d=await body(rq,p==='/g/acc'?60000:12000); if(p==='/g/acc')return A.act(rq,s,d);
  if(p==='/g/app/token'){if(over('t'+ip,60))return json(rq,s,429,{e:'slow'});return A.appToken(rq,s,d)}
  if(p==='/g/app/google'){if(over('t'+ip,60))return json(rq,s,429,{e:'slow'});return d.idToken?await A.appId(rq,s,d):A.appGoogle(rq,s)}
  if(p==='/g/pc'){if(over('pc'+ip,200))return json(rq,s,429,{e:'slow'});return json(rq,s,200,A.pcSave(rq,d))}
  if(p==='/g/create'||p==='/g/join'||p==='/g/watch'||p==='/g/arena'){
    if(over('n'+ip,200))return json(rq,s,429,{e:'slow'});
    const acc=A.user(rq), name=acc?acc.name:R.cleanName(d.name); if(!name)return json(rq,s,400,{e:'name'});
    const tok=crypto.randomBytes(32).toString('base64url'), who={name,at:Date.now(),tok:hash(tok),want:d.look,...(acc?{...A.seat(acc),want:acc.look,fix:1}:{})};
    if(acc&&acc.ban>Date.now())return json(rq,s,403,{e:'ban'});
    if(p==='/g/arena'){
      if(!acc)return json(rq,s,401,{e:'login'}); if(!R.ARENA[d.a-1]||![50,100].includes(d.goal))return json(rq,s,400,{e:'bad'});
      const o=arena(acc,who,tok,d.a,d.goal); return o.e?json(rq,s,409,{e:o.e}):json(rq,s,200,{c:o.c,t:tok,...(o.re?{re:1}:{})});
    }
    if(p==='/g/create'){
      const goal=d.goal===50?50:100, bet=d.bet||0; if(bet){if(!acc)return json(rq,s,401,{e:'login'});if(!Number.isInteger(bet)||bet<R.BET[0]||bet>R.BET[1])return json(rq,s,400,{e:'bad'});if(A.coins(acc.id)<bet)return json(rq,s,409,{e:'poor'});if(A.bets(acc.id).length)return json(rq,s,409,{e:'busy'})}
      const now=Date.now(); q.old.run(now-2*864e5); q.oldSeen.run(now-2*864e5); if(q.n.get().n>5000)return json(rq,s,503,{e:'busy'});
      const r=R.room({goal,bet}); R.sit(r,0,who); const code=newCode(); q.ins.run(code,0,now,JSON.stringify(r)); q.seen.run(code,0,now); if(bet)edit(code,(r,now)=>wager(r,0,acc,code,now)); return json(rq,s,200,{c:code,t:tok});
    }
    /* تماشا: فقط حساب‌دار، و فقط میزی که دوستش سر آن است. نشانی میز به کسی داده نمی‌شود مگر پس از پذیرش */
    if(p==='/g/watch'){
      if(!acc)return json(rq,s,401,{e:'login'}); const c=isCode(d.c)?d.c:A.tableOf(acc,d.id); if(!c)return json(rq,s,404,{e:'gone'});
      const o=edit(c,(r,now)=>{const m=r.sp&&r.sp.find(x=>x.uid===acc.id);if(m){m.tok=who.tok;return{ch:1,i:m.n}}const v=A.mayWatch(acc,r);if(v<0)return{e:'closed'};const n=R.watchIn(r,who,v,now);return n<0?{e:'crowd'}:{ch:1,i:n}});
      if(!o)return json(rq,s,404,{e:'gone'}); if(o.e)return json(rq,s,409,{e:o.e}); q.seen.run(c,o.i,Date.now()); return json(rq,s,200,{c,t:tok});
    }
    if(!isCode(d.c))return json(rq,s,404,{e:'gone'});
    const o=edit(d.c,(r,now)=>{
      /* همان نام با مرورگر یا گوشی دیگر، وقتی جای قبلی‌اش قطع است: به جای خودش برمی‌گردد */
      const on=present(d.c,now), same=r.seats.findIndex((s,j)=>s&&s.tok&&(s.uid?acc&&s.uid===acc.id:!on[j]&&s.name.toLowerCase()===name.toLowerCase())); if(same>=0){r.seats[same].tok=who.tok;delete r.seats[same].bot;if(acc)Object.assign(r.seats[same],A.seat(acc),{look:acc.look,name});return{ch:1,i:same}}
      if(r.ar)return{e:'gone'}; if(r.bet&&!acc)return{e:'login1'}; if(acc&&A.shut(acc.id,r))return{e:'full'};
      if(r.phase!=='lobby'){ /* کسی که از همین بازی رفته بود: اگر با لینک یا دعوت دوباره بیاید، با حساب خودش همان لحظه سر جایش است. مهمان تا دور بعد تماشا می‌کند */
        const b=r.seats.findIndex((x,j)=>R.freeSeat(r,j)&&x.was&&acc&&x.was.uid===acc.id); if(b>=0){R.retake(r,b,who);return{ch:1,i:b}}
        const m=(r.sp||[]).find(x=>acc&&x.uid===acc.id), j=r.seats.findIndex((x,j)=>R.freeSeat(r,j)&&x.was&&(x.was.uid?acc&&x.was.uid===acc.id:!acc&&x.was.name===name)); if(j>=0||m){if(m){m.tok=who.tok;if(j>=0){r.sp.forEach(x=>{if(x.to===j)delete x.to});m.to=j}return{ch:1,i:m.n}}const n=R.watchIn(r,who,j,now,j);return n<0?{e:'full'}:{ch:1,i:n}}}
      const i=r.phase==='lobby'?r.seats.indexOf(null):-1;if(i<0)return{e:'full'};R.sit(r,i,who);R.seated(r,now);return{ch:1,i}});
    if(!o)return json(rq,s,404,{e:'gone'}); if(o.e)return json(rq,s,409,{e:o.e});
    if(acc)A.drop(acc.id,d.c); q.seen.run(d.c,o.i,Date.now()); return json(rq,s,200,{c:d.c,t:tok});
  }
  if(p==='/g/card'){ /* فقط کسی که سر همین میز است */
    const tok=(rq.headers.authorization||'').slice(7); if(!isCode(d.c)||!isTok(tok)||!Number.isInteger(d.i))return json(rq,s,400,{e:'bad'}); if(over('k'+hash(tok),300))return json(rq,s,429,{e:'slow'});
    const x=q.get.get(d.c),r=x&&JSON.parse(x.data); if(!r||whoOf(r,tok)<0)return json(rq,s,403,{e:'seat'}); const w=d.i>2?R.spec(r,d.i):r.seats[d.i], f=w&&!w.bot&&w.uid?A.face1(w.uid):null; return f?json(rq,s,200,f):json(rq,s,404,{e:'none'});
  }
  if(p==='/g/act'){
    const tok=(rq.headers.authorization||'').slice(7); if(!isCode(d.c)||!isTok(tok))return json(rq,s,400,{e:'bad'});
    if(over('a'+hash(tok),1500)||((d.k==='msg'||d.k==='emo')&&over('m'+hash(tok),150)))return json(rq,s,429,{e:'slow'});
    const o=edit(d.c,(r,now)=>{const i=whoOf(r,tok);if(i<0)return{e:'seat',w:lost(r,tok)};if(i>2){const e=R.actS(r,i,d.k,d.d,now);return e?{e,i}:{ch:1,i}}R.back(r,i);if(d.k==='bet')return r.phase==='lobby'?wager(r,i,A.user(rq),d.c,now):{e:'old',i};
      if(d.k==='next'&&r.bet&&!r.ar&&R.ended(r)&&d.d&&d.d.rid===r.rid&&!r.seats.some(s=>s.bot)){const w=wager(r,i,A.user(rq),d.c,now);if(w.e)return w}
      if(d.k==='acc'){const a=A.user(rq);if(!a||r.bet&&r.seats[i].uid!==a.id||r.seats.some((s,j)=>s&&j!==i&&s.uid===a.id))return{e:'no',i};Object.assign(r.seats[i],A.seat(a),{name:a.name,look:a.look});return{ch:1,i}}const e=R.act(r,i,d.k,d.d,now,present(d.c,now));return e?{e,i}:{ch:1,i}});
    if(!o)return json(rq,s,404,{e:'gone'}); if(o.e==='seat')return json(rq,s,403,{e:o.w||'seat'}); if(d.k==='leave'&&!o.e)return json(rq,s,200,{ok:1});
    const [c,v]=state(d.c,o.i,tok,d.u||{},''); return json(rq,s,c,o.e?{...v,e:o.e}:{...v,ok:1});
  }
  json(rq,s,404,{e:'path'});
}
/* فایل‌ها یک بار خوانده و فشرده می‌شود */
const TYPE={'.html':'text/html; charset=utf-8','.js':'text/javascript; charset=utf-8','.css':'text/css; charset=utf-8','.woff2':'font/woff2','.png':'image/png','.webp':'image/webp','.flac':'audio/flac','.json':'application/json','.mp3':'audio/mpeg','.svg':'image/svg+xml','.webmanifest':'application/manifest+json','.apk':'application/vnd.android.package-archive'};
const files=new Map(), pub=path.join(__dirname,'public');
(function walk(d){for(const e of fs.readdirSync(d,{withFileTypes:true})){const f=path.join(d,e.name);if(e.isDirectory())walk(f);else{const b=fs.readFileSync(f),x=path.extname(f),t=TYPE[x];if(t)files.set('/'+path.relative(pub,f).split(path.sep).join('/'),{b,t,x,g:/html|js|css|svg|mani/.test(x)?zlib.gzipSync(b,{level:9}):null,tag:'"'+crypto.createHash('sha1').update(b).digest('base64url')+'"'})}}})(pub);
const VER=crypto.createHash('sha1').update([...files].filter(([p])=>p!=='/sw.js').map(([p,f])=>p+f.tag).sort().join()).digest('hex').slice(0,12);
{const f=files.get('/sw.js');if(f){f.b=Buffer.from(f.b.toString().replace('__VER__',VER));f.g=zlib.gzipSync(f.b,{level:9});f.tag='"'+VER+'"'}}
function file(rq,s,p){
  if(p==='/'||/^\/t\/[a-z2-9]{10}$/.test(p)||/^\/f\/[\w-]{12}$/.test(p))p='/index.html'; if(p==='/privacy')p='/privacy.html'; if(p==='/lan')p='/index.html'; const f=files.get(p); if(!f){s.writeHead(404,{...HEAD,'Content-Type':'text/plain'});return s.end('Not found')}
  const h={...HEAD,'Content-Type':f.t,ETag:f.tag,Vary:'Accept-Encoding','Cache-Control':f.x==='.woff2'||f.x==='.png'||f.x==='.webp'||f.x==='.flac'||f.x==='.mp3'?'public, max-age=31536000, immutable':'no-cache'};
  if((rq.headers['if-none-match']||'').replace(/^W\//,'').replace(/-gzip"$/,'"')===f.tag){s.writeHead(304,h);return s.end()}
  let b=f.b; if(f.g&&/\bgzip\b/.test(rq.headers['accept-encoding']||'')){b=f.g;h['Content-Encoding']='gzip'} h['Content-Length']=b.length; s.writeHead(200,h); s.end(rq.method==='HEAD'?undefined:b);
}
const server=http.createServer(async(rq,s)=>{rq.out=s;
  try{
    const u=new URL(rq.url,'http://x'),p=u.pathname;
    if(p==='/g/v'&&(rq.method==='POST'||rq.method==='GET'))return await voice(rq,s,u.searchParams);
    if(rq.method==='POST')return await post(rq,s,p);
    if(rq.method!=='GET'&&rq.method!=='HEAD'){s.writeHead(405,HEAD);return s.end()}
    if(p==='/g/ice'&&rq.method==='GET')return await iceOf(rq,s,u.searchParams);
    if(p==='/g/s')return await poll(rq,s,u.searchParams);
    if(p==='/g/peek')return peek(rq,s,u.searchParams);
    if(p==='/g/me'){if(over('i'+ipOf(rq),3000))return json(rq,s,429,{e:'slow'});return json(rq,s,200,A.info(rq))}
    if(p.startsWith('/g/p/'))return A.pic(rq,s,p.slice(5));
    const au=/^\/g\/auth\/(google|facebook|drive)(\/cb)?$/.exec(p); if(au){if(over('l'+ipOf(rq),200))return json(rq,s,429,{e:'slow'});return au[2]&&au[1]!=='drive'?await A.back(rq,s,au[1],u.searchParams):A.start(rq,s,au[1],u.searchParams)}
    if(p==='/g/ok'){s.writeHead(302,{...HEAD,Location:'/','Cache-Control':'no-store'});return s.end()}
    if(p==='/g/health')return json(rq,s,200,{ok:1,pid:process.pid,up:Math.round(process.uptime()),mb:Math.round(process.memoryUsage().rss/1048576),node:process.version,v:PK,bk:K.last()?Math.round((Date.now()-K.last())/36e5):-1});
    file(rq,s,p);
  }catch(e){if(!e.code||e.code>599||typeof e.code!=='number')console.error(e);json(rq,s,typeof e.code==='number'?e.code:500,{e:'server'})}
});
server.keepAliveTimeout=65000; K.start(); V.start();
server.listen(process.env.PORT||3000,()=>console.log('ramji on',process.env.PORT||3000));
for(const x of ['SIGTERM','SIGINT'])process.on(x,()=>{server.close();setTimeout(()=>process.exit(0),300).unref()});
