'use strict';
/* حساب‌ها: ورود با گوگل و فیسبوک، عکس، دوستان، دعوت. کلیدها فقط از متغیرهای محیط سرور خوانده می‌شود */
const crypto=require('crypto');
module.exports=({db,R,json,HEAD,hash,isCode,seats,room,over,push,drive})=>{
const E=process.env, BASE=(E.BASE_URL||'https://ramji.hoshmand.net').replace(/\/$/,''), TLS=BASE.startsWith('https:');
const FBV=E.FACEBOOK_VERSION||'v26.0', X=E.OAUTH_TEST||''; /* X فقط برای آزمایش داخل کمپیوتر */
const P={
  google:{id:E.GOOGLE_CLIENT_ID,key:E.GOOGLE_CLIENT_SECRET,auth:X?X+'/auth':'https://accounts.google.com/o/oauth2/v2/auth',token:X?X+'/token':'https://oauth2.googleapis.com/token',info:X?X+'/info':'https://openidconnect.googleapis.com/v1/userinfo',certs:X?X+'/certs':'https://www.googleapis.com/oauth2/v3/certs',pic:h=>h.endsWith('.googleusercontent.com')},
  facebook:{id:E.FACEBOOK_APP_ID,key:E.FACEBOOK_APP_SECRET,auth:X?X+'/auth':`https://www.facebook.com/${FBV}/dialog/oauth`,token:X?X+'/token':`https://graph.facebook.com/${FBV}/oauth/access_token`,info:X?X+'/fb':`https://graph.facebook.com/${FBV}`,pic:h=>h.endsWith('.fbcdn.net')||h.endsWith('.fbsbx.com')}};
const live=Object.keys(P).filter(k=>P[k].id&&P[k].key);
/* فیسبوک تا وقتی برای همه باز نشده، فقط با لینک /?fb=1 دیده می‌شود */
const open=live.filter(k=>k!=='facebook'||E.FACEBOOK_PUBLIC==='1'), more=live.filter(k=>!open.includes(k));
db.exec(`CREATE TABLE IF NOT EXISTS users(id TEXT PRIMARY KEY,name TEXT NOT NULL,named INTEGER NOT NULL DEFAULT 0,prov TEXT NOT NULL,accpic TEXT NOT NULL DEFAULT '',ownpic TEXT NOT NULL DEFAULT '',link TEXT NOT NULL UNIQUE,made INTEGER NOT NULL,at INTEGER NOT NULL,room INTEGER NOT NULL DEFAULT 0,chk INTEGER NOT NULL) STRICT;
CREATE TABLE IF NOT EXISTS idents(prov TEXT NOT NULL,sub TEXT NOT NULL,uid TEXT NOT NULL,rt TEXT NOT NULL DEFAULT '',PRIMARY KEY(prov,sub)) STRICT;
CREATE INDEX IF NOT EXISTS idents_uid ON idents(uid);
CREATE TABLE IF NOT EXISTS sess(h TEXT PRIMARY KEY,uid TEXT NOT NULL,at INTEGER NOT NULL) STRICT;
CREATE TABLE IF NOT EXISTS appcode(h TEXT PRIMARY KEY,uid TEXT NOT NULL,ch TEXT NOT NULL,exp INTEGER NOT NULL) STRICT;
CREATE INDEX IF NOT EXISTS sess_uid ON sess(uid);
CREATE TABLE IF NOT EXISTS pics(id TEXT PRIMARY KEY,uid TEXT NOT NULL,type TEXT NOT NULL,data BLOB NOT NULL) STRICT;
CREATE INDEX IF NOT EXISTS pics_uid ON pics(uid);
CREATE TABLE IF NOT EXISTS friends(a TEXT NOT NULL,b TEXT NOT NULL,PRIMARY KEY(a,b)) STRICT;
CREATE INDEX IF NOT EXISTS friends_b ON friends(b);
CREATE TABLE IF NOT EXISTS freq(f TEXT NOT NULL,t TEXT NOT NULL,at INTEGER NOT NULL,PRIMARY KEY(f,t)) STRICT;
CREATE INDEX IF NOT EXISTS freq_t ON freq(t);
CREATE TABLE IF NOT EXISTS inv(f TEXT NOT NULL,t TEXT NOT NULL,c TEXT NOT NULL,at INTEGER NOT NULL,PRIMARY KEY(f,t)) STRICT;
CREATE TABLE IF NOT EXISTS own(uid TEXT NOT NULL,k TEXT NOT NULL,x INTEGER NOT NULL,till INTEGER NOT NULL,PRIMARY KEY(uid,k,x)) STRICT;
CREATE TABLE IF NOT EXISTS tally(uid TEXT NOT NULL,p TEXT NOT NULL,at INTEGER NOT NULL,gm INTEGER NOT NULL DEFAULT 0,wn INTEGER NOT NULL DEFAULT 0,hm INTEGER NOT NULL DEFAULT 0,pts INTEGER NOT NULL DEFAULT 0,coin INTEGER NOT NULL DEFAULT 0,PRIMARY KEY(uid,p)) STRICT;
CREATE INDEX IF NOT EXISTS tally_at ON tally(at);
CREATE TABLE IF NOT EXISTS ledger(id INTEGER PRIMARY KEY AUTOINCREMENT,uid TEXT NOT NULL,at INTEGER NOT NULL,n INTEGER NOT NULL,why TEXT NOT NULL) STRICT;
CREATE INDEX IF NOT EXISTS ledger_uid ON ledger(uid);
CREATE TABLE IF NOT EXISTS block(a TEXT NOT NULL,b TEXT NOT NULL,at INTEGER NOT NULL,PRIMARY KEY(a,b)) STRICT;
CREATE INDEX IF NOT EXISTS block_b ON block(b);
CREATE TABLE IF NOT EXISTS report(id INTEGER PRIMARY KEY AUTOINCREMENT,f TEXT NOT NULL,t TEXT NOT NULL,why TEXT NOT NULL,said TEXT NOT NULL,at INTEGER NOT NULL,done INTEGER NOT NULL DEFAULT 0) STRICT;
CREATE INDEX IF NOT EXISTS report_t ON report(t);
CREATE TABLE IF NOT EXISTS bets(uid TEXT NOT NULL,code TEXT NOT NULL,n INTEGER NOT NULL,at INTEGER NOT NULL,PRIMARY KEY(uid,code)) STRICT;
CREATE TABLE IF NOT EXISTS wins(w TEXT NOT NULL,l TEXT NOT NULL,at INTEGER NOT NULL,n INTEGER NOT NULL) STRICT;
CREATE INDEX IF NOT EXISTS wins_at ON wins(at);
CREATE TABLE IF NOT EXISTS refs(uid TEXT PRIMARY KEY,by TEXT NOT NULL,at INTEGER NOT NULL,mine INTEGER NOT NULL DEFAULT 0,paid INTEGER NOT NULL DEFAULT 0) STRICT;
CREATE INDEX IF NOT EXISTS refs_by ON refs(by);
CREATE TABLE IF NOT EXISTS gave(h TEXT PRIMARY KEY,at INTEGER NOT NULL) STRICT;
CREATE TABLE IF NOT EXISTS games(id INTEGER PRIMARY KEY AUTOINCREMENT,at INTEGER NOT NULL,data TEXT NOT NULL) STRICT;
CREATE TABLE IF NOT EXISTS hist(uid TEXT NOT NULL,gid INTEGER NOT NULL,PRIMARY KEY(uid,gid)) STRICT;
CREATE TABLE IF NOT EXISTS pcg(k TEXT PRIMARY KEY,uid TEXT NOT NULL,at INTEGER NOT NULL,goal INTEGER NOT NULL,n INTEGER NOT NULL,t0 INTEGER NOT NULL,t1 INTEGER NOT NULL,t2 INTEGER NOT NULL,hm INTEGER NOT NULL,fo INTEGER NOT NULL,done INTEGER NOT NULL) STRICT;
CREATE INDEX IF NOT EXISTS pcg_at ON pcg(at); CREATE INDEX IF NOT EXISTS pcg_uid ON pcg(uid);`);
const st=new Map(), sql=s=>{let x=st.get(s);if(!x)st.set(s,x=db.prepare(s));return x}, one=(s,...a)=>sql(s).get(...a), all=(s,...a)=>sql(s).all(...a), run=(s,...a)=>sql(s).run(...a);
const tx=fn=>{db.exec('BEGIN IMMEDIATE');try{const x=fn();db.exec('COMMIT');return x}catch(e){try{db.exec('ROLLBACK')}catch(_){}throw e}};
/* شماره ۸ رقمی هر حساب، برای پیدا کردن دوستان */
const newPid=()=>{for(;;){const p=String(crypto.randomInt(10000000,100000000));if(!one('SELECT 1 FROM users WHERE pid=?',p))return p}};
tx(()=>{
  if(!all('PRAGMA table_info(users)').some(c=>c.name==='pid'))db.exec("ALTER TABLE users ADD COLUMN pid TEXT NOT NULL DEFAULT ''");
  if(!all('PRAGMA table_info(users)').some(c=>c.name==='look'))db.exec("ALTER TABLE users ADD COLUMN look INTEGER NOT NULL DEFAULT -1;ALTER TABLE users ADD COLUMN ava INTEGER NOT NULL DEFAULT 0;ALTER TABLE users ADD COLUMN flat TEXT NOT NULL DEFAULT ''");
  const cols=all('PRAGMA table_info(users)').map(c=>c.name);
  /* پوینت آنلاین، شمار بازی و برد و چکش، و چیزهایی که پوشیده (۰ = بهترین لیول خودش) */
  for(const c of ['pts','gm','wn','hm','fr','ch','tb','bk','ti','coin','stk','sday','ban','shw','gift','dly'])if(!cols.includes(c))db.exec(`ALTER TABLE users ADD COLUMN ${c} INTEGER NOT NULL DEFAULT 0`);
  if(!all('PRAGMA table_info(idents)').some(c=>c.name==='em'))db.exec("ALTER TABLE idents ADD COLUMN em TEXT NOT NULL DEFAULT ''"); /* ایمیل: فقط برای پنل صاحب بازی */
  if(!cols.includes('tabl'))db.exec("ALTER TABLE users ADD COLUMN tabl TEXT NOT NULL DEFAULT ''");
  for(const u of all('SELECT id FROM users WHERE look<0'))run('UPDATE users SET look=? WHERE id=?',crypto.randomInt(R.LOOKS),u.id);
  for(const u of all("SELECT id FROM users WHERE pid=''"))run('UPDATE users SET pid=? WHERE id=?',newPid(),u.id);
  db.exec('CREATE UNIQUE INDEX IF NOT EXISTS users_pid ON users(pid)');
  /* سکه آغاز: هر حساب یک بار، حساب‌های پیشین هم */
  for(const u of all('SELECT id FROM users WHERE gift=0')){run('UPDATE users SET coin=coin+?,gift=1 WHERE id=?',R.START,u.id);run('INSERT INTO ledger(uid,at,n,why) VALUES(?,?,?,?)',u.id,Date.now(),R.START,'start')}
});
const rnd=n=>crypto.randomBytes(n).toString('base64url');
/* توکن تازه‌سازی گوگل رمزشده نگه داشته می‌شود */
const boxKey=()=>crypto.hkdfSync('sha256',P.google.key||'','ramji','refresh',32);
const seal=x=>{const iv=crypto.randomBytes(12),c=crypto.createCipheriv('aes-256-gcm',Buffer.from(boxKey()),iv),b=Buffer.concat([c.update(x,'utf8'),c.final()]);return Buffer.concat([iv,c.getAuthTag(),b]).toString('base64url')};
const unseal=x=>{const b=Buffer.from(x,'base64url'),d=crypto.createDecipheriv('aes-256-gcm',Buffer.from(boxKey()),b.subarray(0,12));d.setAuthTag(b.subarray(12,28));return d.update(b.subarray(28),undefined,'utf8')+d.final('utf8')};
/* کوکی */
const N=x=>(TLS?'__Host-':'')+x, SC=TLS?'; Secure':'';
const cookie=(rq,n)=>{const m=('; '+(rq.headers.cookie||'')).split('; '+N(n)+'=')[1];return m?m.split(';')[0]:''};
const setc=(n,v,age)=>`${N(n)}=${v}; Path=/; HttpOnly; SameSite=Lax; Max-Age=${age}${SC}`;
const go=(s,to,cookies)=>{s.writeHead(302,{...HEAD,Location:to,'Cache-Control':'no-store',...(cookies?{'Set-Cookie':cookies}:{})});s.end()};
const YEAR=400*86400;
function user(rq){const c=cookie(rq,'rs');if(!/^[\w-]{43}$/.test(c))return null;const h=hash(c),s=one('SELECT uid,at FROM sess WHERE h=?',h);if(!s)return null;if(Date.now()-s.at>86400e3){run('UPDATE sess SET at=? WHERE h=?',Date.now(),h);if(rq.out&&!rq.out.headersSent)rq.out.setHeader('Set-Cookie',setc('rs',c,YEAR))/* هر روز استفاده، ورود را دوباره ۴۰۰ روز تازه می‌کند */}return one('SELECT * FROM users WHERE id=?',s.uid)||null}
/* ava: خودش آواتار خواسته. flat: عکس حساب فقط دایره رنگی با حرف نام است، پس آواتار نشان داده می‌شود */
const real=u=>u.accpic!==u.flat?u.accpic:'', picOf=u=>u.ava?'':u.ownpic||real(u);
const net=async(u,o={})=>{const r=await fetch(u,{redirect:'error',...o,signal:AbortSignal.timeout(9000)});if(!r.ok)throw new Error('http '+r.status+' '+new URL(u).hostname);return r};
const form=o=>({method:'POST',headers:{'content-type':'application/x-www-form-urlencoded'},body:new URLSearchParams(o)});
/* عکس: فقط از سرور خود گوگل/فیسبوک، با سقف حجم و بررسی نوع واقعی فایل */
const kind=b=>b[0]===0xff&&b[1]===0xd8?'image/jpeg':b.subarray(0,8).equals(Buffer.from([137,80,78,71,13,10,26,10]))?'image/png':b.subarray(0,4).toString()==='RIFF'&&b.subarray(8,12).toString()==='WEBP'?'image/webp':'';
function keep(uid,b,col){
  const type=kind(b); if(!type||b.length>200000)return ''; const id=crypto.createHash('sha256').update(uid).update(col).update(b).digest('base64url').slice(0,22), old=one(`SELECT ${col} p FROM users WHERE id=?`,uid);
  if(!old||old.p===id)return id; run('INSERT OR REPLACE INTO pics VALUES(?,?,?,?)',id,uid,type,b); run(`UPDATE users SET ${col}=? WHERE id=?`,id,uid); if(old.p)run('DELETE FROM pics WHERE id=?',old.p); return id;
}
async function pull(uid,prov,url){
  if(!url)return; const u=new URL(url); if(!X&&(u.protocol!=='https:'||!P[prov].pic(u.hostname)))return;
  if(prov==='google')u.href=u.href.replace(/=s\d+(-c)?$/,'=s160-c');
  const r=await fetch(u,{signal:AbortSignal.timeout(9000)}); if(!r.ok||+r.headers.get('content-length')>200000)return; const b=Buffer.from(await r.arrayBuffer()); keep(uid,b,'accpic');
}
const proof=t=>crypto.createHmac('sha256',P.facebook.key).update(t).digest('hex');
/* چیزی که از هر شبکه می‌گیریم: شماره، نام کوچک، عکس و از گوگل ایمیل. ایمیل را فقط صاحب بازی در پنل می‌بیند */
const mail=c=>typeof c.email==='string'&&c.email_verified!==false&&c.email.length<=254&&/^[^\s<>"@]+@[^\s<>"@]+$/.test(c.email)?c.email.toLowerCase():'';
const who={
  async google(code,ver,nonce,cb){
    const j=await(await net(P.google.token,form({code,client_id:P.google.id,client_secret:P.google.key,redirect_uri:cb,grant_type:'authorization_code',code_verifier:ver}))).json();
    const c=JSON.parse(Buffer.from(String(j.id_token).split('.')[1],'base64url').toString()); /* مستقیم از گوگل با TLS رسیده است */
    if(c.aud!==P.google.id||!['https://accounts.google.com','accounts.google.com'].includes(c.iss)||c.exp*1000<Date.now()||c.nonce!==nonce||!c.sub)throw new Error('id_token');
    return {sub:String(c.sub),name:c.given_name||c.name,pic:c.picture,em:mail(c),rt:j.refresh_token||'',scope:String(j.scope||'')};
  },
  async facebook(code,ver,nonce,cb){
    const j=await(await net(P.facebook.token+'?'+new URLSearchParams({code,client_id:P.facebook.id,client_secret:P.facebook.key,redirect_uri:cb}))).json(), t=String(j.access_token);
    const c=await(await net(P.facebook.info+'/me?'+new URLSearchParams({fields:'id,first_name,name,picture.width(160).height(160){url,is_silhouette}',access_token:t,appsecret_proof:proof(t)}))).json(), d=c.picture&&c.picture.data;
    if(!c.id)throw new Error('fb id'); return {sub:String(c.id),name:c.first_name||c.name,pic:d&&!d.is_silhouette?d.url:'',rt:''};
  }};
/* عکس حساب اگر در گوگل/فیسبوک عوض شود، اینجا هم عوض می‌شود: هر ۶ ساعت یک بار، وقتی بازیکن بازی را باز می‌کند */
async function refresh(u){
  run('UPDATE users SET chk=? WHERE id=?',Date.now(),u.id); const i=one('SELECT * FROM idents WHERE uid=? AND prov=?',u.id,u.prov); if(!i||!live.includes(u.prov))return;
  let pic='',name='';
  if(u.prov==='google'){if(!i.rt)return;const j=await(await net(P.google.token,form({client_id:P.google.id,client_secret:P.google.key,refresh_token:unseal(i.rt),grant_type:'refresh_token'}))).json(), c=await(await net(P.google.info,{headers:{authorization:'Bearer '+j.access_token}})).json();if(c.sub!==i.sub)return;if(mail(c))run("UPDATE idents SET em=? WHERE prov='google' AND sub=?",mail(c),i.sub);pic=c.picture;name=c.given_name||c.name}
  else{const c=await(await net(`${P.facebook.info}/${encodeURIComponent(i.sub)}/picture?`+new URLSearchParams({redirect:'0',width:'160',height:'160',access_token:P.facebook.id+'|'+P.facebook.key}))).json();if(c.data&&!c.data.is_silhouette)pic=c.data.url}
  name=R.cleanName(name); if(name&&!u.named)run('UPDATE users SET name=? WHERE id=?',name,u.id); await pull(u.id,u.prov,pic);
}
/* گوگل درایو صاحب بازی: فقط حساب‌های vip.json، و فقط همان حساب گوگلی که با آن وارد بازی شده‌اند. نشانی برگشت همان نشانی ورود گوگل است */
const gsub=u=>(one("SELECT sub FROM idents WHERE uid=? AND prov='google'",u.id)||{}).sub||'';
drive.use({owner:id=>{const u=one('SELECT * FROM users WHERE id=?',id);return !!u&&all1(u)},token:async rt=>{const j=await(await net(P.google.token,form({client_id:P.google.id,client_secret:P.google.key,refresh_token:unseal(rt),grant_type:'refresh_token'}))).json();if(!j.access_token)throw new Error('no token');return j.access_token}});
/* ورود اپ نیتیو: گوگل ورود داخل WebView را نمی‌پذیرد، پس اپ مرورگر گوشی را باز می‌کند. مرورگر یک کد یک‌بارمصرف
   به اپ برمی‌گرداند و اپ آن را با رمزی که فقط خودش دارد (PKCE) به نشست عوض می‌کند. کد دزدیده‌شده بی آن رمز به کار نمی‌آید */
const APPURL='net.hoshmand.ramji://auth?', isApp=x=>/^[\w-]{43}$/.test(x||'');
function toApp(s,q,cookies){
  const url=APPURL+q, ok=q.startsWith('code=');
  s.writeHead(200,{...HEAD,'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store','Content-Security-Policy':"default-src 'none'; style-src 'unsafe-inline'",...(cookies?{'Set-Cookie':cookies}:{})});
  s.end(`<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta http-equiv="refresh" content="0;url=${url}"><title>Ramji</title><style>body{margin:0;min-height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:20px;background:#04171c;color:#f2e6cc;font:18px system-ui,sans-serif;text-align:center;padding:24px}a{background:#ecd9b4;color:#04171c;padding:16px 32px;border-radius:32px;text-decoration:none;font-weight:700}</style><p>${ok?'Signed in. Return to the app.':'Sign-in did not finish.'}</p><p dir="rtl" lang="fa">${ok?'وارد شدید. به اپ برگردید.':'ورود کامل نشد. دوباره کوشش کنید.'}</p><a href="${url}">Open Ramji · باز کردن رامجی</a>`);
}
function appToken(rq,s,d){
  const code=String(d.code||''), ver=String(d.verifier||''); if(!isApp(code)||!isApp(ver))return json(rq,s,400,{e:'bad'});
  const x=one('SELECT * FROM appcode WHERE h=?',hash(code)); run('DELETE FROM appcode WHERE h=? OR exp<?',hash(code),Date.now()); /* هر کد فقط یک بار آزموده می‌شود */
  if(!x||x.exp<Date.now()||x.ch!==crypto.createHash('sha256').update(ver).digest('base64url')||!one('SELECT 1 FROM users WHERE id=?',x.uid))return json(rq,s,403,{e:'code'});
  const tok=rnd(32); run('INSERT INTO sess VALUES(?,?,?)',hash(tok),x.uid,Date.now()); return json(rq,s,200,{t:tok});
}
function start(rq,s,prov,q0){
  const app=q0&&q0.get('app'), appc=prov!=='drive'&&isApp(app)?app:'';
  const own=prov==='drive'; if(own){const u=user(rq);if(!u||!all1(u)||!gsub(u))return go(s,'/');prov='google'}
  if(!live.includes(prov))return go(s,'/?e=login'); const state=rnd(24),ver=rnd(32),nonce=rnd(16), q={client_id:P[prov].id,redirect_uri:`${BASE}/g/auth/${prov}/cb`,response_type:'code',state};
  if(prov==='google')Object.assign(q,{scope:'openid profile email',nonce,code_challenge:crypto.createHash('sha256').update(ver).digest('base64url'),code_challenge_method:'S256',access_type:'offline',prompt:'consent select_account'}); else q.scope='public_profile';
  if(own)Object.assign(q,{scope:'openid profile '+drive.SCOPE,prompt:'consent',login_hint:gsub(user(rq))});
  go(s,P[prov].auth+'?'+new URLSearchParams(q),[setc('ro',[own?'drive':prov,state,ver,nonce,appc].join('.'),900)]);
}
/* حساب این شخص: اگر هست همان، وگرنه نو. باید داخل tx صدا شود */
function account(prov,w,cur,now){
  const rt=w.rt?seal(w.rt):'';
    const i=one('SELECT uid FROM idents WHERE prov=? AND sub=?',prov,w.sub); let id=i&&i.uid;
    if(!id){id=cur&&!one('SELECT 1 FROM idents WHERE uid=? AND prov=?',cur.id,prov)?cur.id:'';
      if(!id){id=rnd(9);run('INSERT INTO users(look,pid,id,name,prov,link,made,at,chk) VALUES(?,?,?,?,?,?,?,?,?)',crypto.randomInt(R.LOOKS),newPid(),id,R.cleanName(w.name)||'Player',prov,rnd(9),now,now,now);
        /* کسی که حسابش را پاک کرده و دوباره ساخته، تا ۹۰ روز سکه آغاز را دوباره نمی‌گیرد */
        const old=one('SELECT 1 FROM gave WHERE h=? AND at>?',mark(prov,w.sub),now-90*R.DAY); run('UPDATE users SET gift=? WHERE id=?',old?2:1,id); if(!old)purse(id,R.START,'start',now)}
      run('INSERT INTO idents(prov,sub,uid,rt) VALUES(?,?,?,?)',prov,w.sub,id,rt)}
    else if(rt)run('UPDATE idents SET rt=? WHERE prov=? AND sub=?',rt,prov,w.sub);
    if(w.em)run('UPDATE idents SET em=? WHERE prov=? AND sub=?',w.em,prov,w.sub);
    run('UPDATE users SET prov=?,at=?,chk=? WHERE id=?',prov,now,now,id); const nm=R.cleanName(w.name); if(nm)run('UPDATE users SET name=? WHERE id=? AND named=0',nm,id);
    return id;
}
/* ورود داخلی اندروید (Credential Manager): اپ توکن شناسه گوگل را می‌آورد. چون از گوشی می‌آید امضایش با کلید گوگل آزموده می‌شود،
   و nonce را سرور می‌دهد و یک بار می‌پذیرد تا توکن کهنه دوباره به کار نرود */
let jwks={at:0,keys:[]};
async function key(kid){
  let k=jwks.keys.find(x=>x.kid===kid);
  if(!k&&Date.now()-jwks.at>60000||Date.now()-jwks.at>3600e3){jwks={at:Date.now(),keys:(await(await net(P.google.certs)).json()).keys||[]};k=jwks.keys.find(x=>x.kid===kid)}
  return k;
}
function appGoogle(rq,s){
  if(!live.includes('google'))return json(rq,s,503,{e:'off'});
  const nonce=rnd(24), now=Date.now(); run('DELETE FROM appcode WHERE exp<?',now); run('INSERT INTO appcode VALUES(?,?,?,?)',hash(nonce),'','nonce',now+600000);
  return json(rq,s,200,{id:P.google.id,nonce});
}
async function appId(rq,s,d){
  const no=()=>json(rq,s,403,{e:'token'});
  const t=String(d.idToken||'').split('.'); if(!live.includes('google')||t.length!==3)return no();
  let h,c,good=false;
  try{
    h=JSON.parse(Buffer.from(t[0],'base64url')); c=JSON.parse(Buffer.from(t[1],'base64url'));
    const k=h.alg==='RS256'&&await key(h.kid); good=!!k&&crypto.verify('RSA-SHA256',Buffer.from(t[0]+'.'+t[1]),crypto.createPublicKey({key:k,format:'jwk'}),Buffer.from(t[2],'base64url'));
  }catch(e){console.error('idtoken',e.message)}
  const now=Date.now();
  if(!good||c.aud!==P.google.id||!['https://accounts.google.com','accounts.google.com'].includes(c.iss)||!(c.exp*1000>now)||!c.sub||typeof c.nonce!=='string')return no();
  if(!run("DELETE FROM appcode WHERE h=? AND ch='nonce' AND exp>?",hash(c.nonce),now).changes)return no();
  const w={sub:String(c.sub),name:c.given_name||c.name,pic:c.picture,em:mail(c),rt:''}, tok=rnd(32);
  const uid=tx(()=>{const id=account('google',w,null,now); run('INSERT INTO sess VALUES(?,?,?)',hash(tok),id,now); return id});
  await pull(uid,'google',w.pic).catch(e=>console.error('photo',e.message));
  return json(rq,s,200,{t:tok});
}
async function back(rq,s,prov,u){
  const clear=setc('ro','',0), [p,state,ver,nonce,appc]=cookie(rq,'ro').split('.'); const fail=e=>isApp(appc)?toApp(s,'e='+e,[clear]):go(s,'/?e='+e,[clear]);
  const own=p==='drive'&&prov==='google';
  if(u.get('error'))return fail(own?'dno':'nologin'); if(!live.includes(prov)||p!==prov&&!own||!state||u.get('state')!==state||!u.get('code'))return fail('login');
  let w; try{w=await who[prov](u.get('code'),ver,nonce,`${BASE}/g/auth/${prov}/cb`)}catch(e){console.error('login',prov,e.message);return fail(own?'dno':'login')}
  if(own){const o=user(rq);if(!o||!all1(o))return fail('login');if(w.sub!==gsub(o))return fail('dwho');if(!w.rt||!w.scope.split(' ').includes(drive.SCOPE))return fail('dno');drive.set(o.id,seal(w.rt));drive.run();return go(s,'/?e=dok',[clear])}
  const now=Date.now(), cur=user(rq), tok=rnd(32);
  const uid=tx(()=>{
    const id=account(prov,w,cur,now);
    run('DELETE FROM sess WHERE at<?',now-YEAR*1000);
    if(isApp(appc)){run('DELETE FROM appcode WHERE exp<?',now);run('INSERT INTO appcode VALUES(?,?,?,?)',hash(tok),id,appc,now+300000);return id} /* نشست مرورگر دست نمی‌خورد */
    const c=cookie(rq,'rs'); if(c)run('DELETE FROM sess WHERE h=?',hash(c)); run('INSERT INTO sess VALUES(?,?,?)',hash(tok),id,now); return id});
  await pull(uid,prov,w.pic).catch(e=>console.error('photo',e.message));
  if(isApp(appc))return toApp(s,'code='+tok,[clear]);
  go(s,'/?e=in',[clear,setc('rs',tok,YEAR)]);
}
const mark=(prov,sub)=>hash('gave|'+prov+'|'+sub);
const pair=(a,b)=>a<b?[a,b]:[b,a], areF=(a,b)=>!!one('SELECT 1 FROM friends WHERE a=? AND b=?',...pair(a,b));
const WEAR=['fr','ch','tb','bk','ti'];
/* حساب‌های آزمایش: همه طرح‌ها برایشان باز است. فهرست فقط روی سرور است، نه در مخزن */
let ALL=[]; try{ALL=JSON.parse(require('fs').readFileSync(require('path').join(__dirname,'vip.json'),'utf8')).map(x=>String(x).replace(/\D/g,''))}catch(e){}
const all1=u=>ALL.includes(u.pid);
/* مالکیت: till صفر یعنی همیشه، وگرنه زمان پایان. طرح کرایی که تمام شد خودبه‌خود به طرح لیول برمی‌گردد */
const held=(u,k,x)=>{const o=x>=R.FIRST&&one('SELECT till FROM own WHERE uid=? AND k=? AND x=?',u.id,k,x);return !!o&&(!o.till||o.till>Date.now())};
const can=(u,k,x)=>x<=R.level(u.pts)||(all1(u)?x<=(k==='ti'?6:R.SETS):held(u,k,x));
const grant=(id,k,x,days,now)=>run('INSERT INTO own VALUES(?,?,?,?) ON CONFLICT(uid,k,x) DO UPDATE SET till=CASE WHEN own.till=0 OR excluded.till=0 THEN 0 ELSE max(own.till,?)+? END',id,k,x,days?now+days*R.DAY:0,now,days*R.DAY);
const purse=(id,n,why,now)=>{run('UPDATE users SET coin=coin+? WHERE id=?',n,id);run('INSERT INTO ledger(uid,at,n,why) VALUES(?,?,?,?)',id,now,n,why)};
/* سکه کنارگذاشته برای یک میز. هر کار یک بار: سطر bets که رفت، دوباره نه پس داده می‌شود و نه گرفته */
const coins=id=>(one('SELECT coin FROM users WHERE id=?',id)||{coin:0}).coin, bets=id=>all('SELECT code FROM bets WHERE uid=?',id).map(x=>x.code);
const stake=(id,code,n,now)=>{if(coins(id)<n||one('SELECT 1 FROM bets WHERE uid=? AND code=?',id,code))return false;purse(id,-n,'entry',now);run('INSERT INTO bets VALUES(?,?,?,?)',id,code,n,now);return true};
const refund=(id,code,now)=>{const b=one('SELECT n FROM bets WHERE uid=? AND code=?',id,code);if(!b)return;run('DELETE FROM bets WHERE uid=? AND code=?',id,code);if(one('SELECT 1 FROM users WHERE id=?',id))purse(id,b.n,'refund',now)};
function flow(r,code){
  const now=Date.now(); for(const id of r.lost||[])run('DELETE FROM bets WHERE uid=? AND code=?',id,code); if(r.owe&&r.owe.length)paid(r,code); for(const id of r.back||[])refund(id,code,now); delete r.lost; delete r.back;
}
/* برای پنل: چه کسی از چه کسی سکه برده. فقط خبر، نه جلوگیری */
function took(p,now){
  const N=p.l.map(x=>x&&x.uid?{u:x.uid,n:x.z-x.e}:null).filter(Boolean).concat((p.fled||[]).map(u=>({u,n:-p.bet})));
  for(const w of N)if(w.n>0)for(const l of N)if(l.n<0&&l.u!==w.u)run('INSERT INTO wins VALUES(?,?,?,?)',w.u,l.u,now,Math.min(w.n,-l.n)); run('DELETE FROM wins WHERE at<?',now-30*R.DAY);
}
/* جایزه روز: هر ۲۴ ساعت یک بار */
const claim=u=>tx(()=>{const now=Date.now(),x=one('SELECT dly FROM users WHERE id=?',u.id);if(!x||now-x.dly<R.DAY)return 'wait';run('UPDATE users SET dly=? WHERE id=?',now,u.id);purse(u.id,R.DAILY,'day',now);return 'got'});
/* پاداش دعوت: حساب نو که با لینک دوست آمده، پس از ۳ بازی آنلاین. برای دعوت‌کننده تا ۵ نفر در روز؛ بیشتر از آن به روز بعد می‌ماند */
const REF={by:2000,me:500,gm:3,day:5};
function referred(u,by){const now=Date.now();if(u.gift===1&&!u.gm&&now-u.made<R.DAY&&by!==u.id&&!one('SELECT 1 FROM refs WHERE uid=? OR uid=? AND by=?',u.id,by,u.id))run('INSERT INTO refs(uid,by,at) VALUES(?,?,?)',u.id,by,now)}
function refer(id,gm,now){
  const x=one('SELECT * FROM refs WHERE uid=? AND paid=0',id); if(x&&gm>=REF.gm&&!x.mine){run('UPDATE refs SET mine=? WHERE uid=?',now,id);purse(id,REF.me,'invited',now)}
  const day=R.dayOf(now)*R.DAY-162e5; for(const by of new Set([x&&x.by,id].filter(Boolean)))for(const y of all('SELECT uid FROM refs WHERE by=? AND mine>0 AND paid=0 ORDER BY mine',by)){if(one('SELECT count(*) n FROM refs WHERE by=? AND paid>=?',by,day).n>=REF.day)break;run('UPDATE refs SET paid=? WHERE uid=?',now,y.uid);if(one('SELECT 1 FROM users WHERE id=?',by))purse(by,REF.by,'invite',now)}
}
/* جایزه چالش هر دوره یک طرح دیگر است؛ طرحی که برای همیشه خریده شده رد می‌شود */
const prize=(id,k,n)=>{const N=R.SETS-R.FIRST+1;for(let i=0;i<N;i++){const x=R.FIRST+(n+i)%N;if(!one('SELECT 1 FROM own WHERE uid=? AND k=? AND x=? AND till=0',id,k,x))return x}return R.FIRST+n%N};
const periods=now=>{const d=R.dayOf(now);return {d,w:R.weekOf(d),m:R.monthOf(d)}};
const NIL={gm:0,wn:0,hm:0,pts:0,coin:0}, tally=(id,p)=>one('SELECT gm,wn,hm,pts,coin FROM tally WHERE uid=? AND p=?',id,p)||NIL;
/* یک بازی تمام‌شده: سکه بازی، ماموریت روز، چالش‌ها و روزهای پشت سر هم. همه سکه روز زیر یک سقف است */
function earn(u,x,now){
  const P=periods(now), won=x.pl===0?1:0, before={}, got=[]; let left=R.CAP-tally(u.id,'d'+P.d).coin;
  for(const k of ['d','w','m']){const p=k+P[k];before[k]=tally(u.id,p);run('INSERT INTO tally(uid,p,at,gm,wn,hm,pts) VALUES(?,?,?,1,?,?,?) ON CONFLICT(uid,p) DO UPDATE SET at=excluded.at,gm=gm+1,wn=wn+excluded.wn,hm=hm+excluded.hm,pts=pts+excluded.pts',u.id,p,now,won,x.hm,x.n)}
  const add={gm:1,wn:won,hm:x.hm}, done=(b,q)=>b[q.k]<q.of&&b[q.k]+add[q.k]>=q.of, give=(n,why)=>{const y=Math.max(0,Math.min(n,left));left-=y;if(y)purse(u.id,y,why,now);return y};
  const c=give(x.c|0,'game'); let q=0,want=x.c|0; for(const m of R.daily(P.d))if(done(before.d,m)){want+=m.c;q+=give(m.c,'daily')}
  if(c+q)run('UPDATE tally SET coin=coin+? WHERE uid=? AND p=?',c+q,u.id,'d'+P.d);
  const gift=(g,n)=>{const y=prize(u.id,g.w,n);grant(u.id,g.w,y,g.d,now);got.push({w:g.w,x:y,d:g.d})};
  R.WEEK.forEach(g=>{if(done(before.w,g))gift(g,P.w)}); R.MONTH.forEach(g=>{if(done(before.m,g))gift(g,P.m)});
  if(u.sday!==P.d){const s=u.sday===P.d-1?u.stk+1:1;run('UPDATE users SET stk=?,sday=? WHERE id=?',s,P.d,u.id);if(s%R.STREAK.of===0)gift(R.STREAK,s/R.STREAK.of-1)}
  Object.assign(x,{c,q,full:c+q<want?1:0,got}); run('DELETE FROM tally WHERE at<?',now-70*R.DAY);
}
/* آنچه صفحه ماموریت و کیف سکه نشان می‌دهد */
function wallet(u,now){
  const P=periods(now), T={d:tally(u.id,'d'+P.d),w:tally(u.id,'w'+P.w),m:tally(u.id,'m'+P.m)}, end=d=>d*R.DAY-162e5-now, n=(b,q)=>Math.min(q.of,b[q.k]);
  const s=u.sday>=P.d-1?u.stk:0, on=s%R.STREAK.of||(s&&u.sday===P.d?R.STREAK.of:0);
  return {coin:u.coin,dn:Math.max(0,u.dly+R.DAY-now),day:T.d.coin,has:all('SELECT k,x,till FROM own WHERE uid=? AND (till=0 OR till>?)',u.id,now).map(o=>({k:o.k,x:o.x,t:o.till?o.till-now:0})),
    q:{d:R.daily(P.d).map(q=>({...q,n:n(T.d,q)})),w:R.WEEK.map(q=>({...q,n:n(T.w,q),x:prize(u.id,q.w,P.w)})),m:R.MONTH.map(q=>({...q,n:n(T.m,q),x:prize(u.id,q.w,P.m)})),s:{...R.STREAK,n:on,now:u.sday===P.d?1:0,x:prize(u.id,R.STREAK.w,Math.ceil((s+(u.sday===P.d?0:1))/R.STREAK.of)-1)},ed:end(P.d+1),ew:end(P.w*7+9),em:end(P.m*30+30)}};
}
/* خرید: c همان سکه‌ای است که گوشی می‌بیند؛ اگر درخواست پس از قطع شبکه دوباره برسد، دو بار کم نمی‌شود */
const buy=(u,d)=>tx(()=>{
  const now=Date.now(), p=Object.hasOwn(R.PRICE,d.w)?R.PRICE[d.w]:0; if(!p||!Number.isInteger(d.x)||d.x<R.FIRST||d.x>R.SETS||![0,R.RENT].includes(d.d))return 'bad';
  const cur=one('SELECT coin FROM users WHERE id=?',u.id), o=one('SELECT till FROM own WHERE uid=? AND k=? AND x=?',u.id,d.w,d.x), n=d.d?R.rent(d.w):p;
  if(o&&!o.till)return 'have'; if(cur.coin!==d.c)return 'stale'; if(cur.coin<n)return 'poor';
  purse(u.id,-n,`${d.d?'rent':'buy'} ${d.w}${d.x}`,now); grant(u.id,d.w,d.x,d.d,now); run(`UPDATE users SET ${d.w}=? WHERE id=?`,d.x,u.id); return 'bought'});
const wear=u=>{const lv=R.level(u.pts),o={lv};for(const k of WEAR)o[k]=u[k]&&can(u,k,u[k])?u[k]:lv;return o};
const seat=u=>{const w=wear(u);return {uid:u.id,pic:picOf(u),...w}};
/* پایان بازی آنلاین: پوینت‌ها در همان تراکنش میز نوشته می‌شود، پس نه دو بار داده می‌شود و نه گم */
function paid(r,code){
  const now=Date.now();
  for(const p of r.owe)for(const [i,x] of p.l.entries()){
    if(!x||!x.uid)continue; if(p.bet)run('DELETE FROM bets WHERE uid=? AND code=?',x.uid,code); const u=one('SELECT * FROM users WHERE id=?',x.uid); if(!u)continue;
    if(x.z)purse(u.id,x.z,p.ar?'arena '+p.ar:'bet',now); x.a=u.pts; x.b=u.pts+x.n;
    if(x.one){Object.assign(x,{c:0,q:0,full:0,got:[]});continue} /* همه کامپیوتر بود: فقط سکه، بی پوینت و ماموریت */
    run('UPDATE users SET pts=pts+?,gm=gm+1,wn=wn+?,hm=hm+? WHERE id=?',x.n,x.pl===0?1:0,x.hm,u.id); earn(u,x,now); refer(u.id,u.gm+1,now);
    const s=r.seats[i]; if(s&&s.uid===u.id)Object.assign(s,wear({...u,pts:x.b}));
  }
  for(const p of r.owe){if(p.bet)took(p,now);if(p.t)past(r,p)}
  r.owe=[];
}
/* تاریخچه: ۵۰ بازی آخر هر نفر، تا ۹۰ روز. نام حساب‌ها نوشته نمی‌شود، فقط شماره‌شان؛ با حذف حساب، نام هم از تاریخچه دیگران می‌رود */
function past(r,p){
  const now=Date.now(), l=p.l.map((x,i)=>{const s=r.seats[i];return x&&x.uid?{u:x.uid,n:x.n,c:(x.c||0)+(x.q||0)+(x.z||0)}:s&&s.bot?{b:s.bot}:{g:s?s.name:'',k:s?s.look:0}}), ids=[...new Set(l.map(x=>x.u).filter(Boolean))]; if(!ids.length)return;
  const g=Number(run('INSERT INTO games(at,data) VALUES(?,?)',now,JSON.stringify({l,t:p.t,g:p.g})).lastInsertRowid);
  for(const id of ids){run('INSERT OR IGNORE INTO hist VALUES(?,?)',id,g);run('DELETE FROM hist WHERE uid=? AND gid NOT IN (SELECT gid FROM hist WHERE uid=? ORDER BY gid DESC LIMIT 50)',id,id)}
  run('DELETE FROM hist WHERE gid IN (SELECT id FROM games WHERE at<?)',now-90*R.DAY); run('DELETE FROM games WHERE id NOT IN (SELECT gid FROM hist)');
}
const history=u=>all('SELECT g.at,g.data FROM hist h JOIN games g ON g.id=h.gid WHERE h.uid=? ORDER BY g.id DESC LIMIT 50',u.id).map(x=>{
  const d=JSON.parse(x.data); return {at:x.at,t:d.t,g:d.g,l:d.l.map(s=>{if(s.b)return {b:s.b};if(!s.u)return {name:s.g,look:s.k};const o=one('SELECT * FROM users WHERE id=?',s.u);return {...(o?{name:o.name,look:o.look,pic:picOf(o)}:{x:1,look:0}),me:s.u===u.id?1:0,n:s.n,...(s.u===u.id?{c:s.c}:{})}})}});
/* مسدود کردن: دو طرفه پنهان می‌شوند؛ طرف مقابل خبر نمی‌شود */
const cut=(a,b)=>!!one('SELECT 1 FROM block WHERE (a=? AND b=?) OR (a=? AND b=?)',a,b,b,a), shut=(id,r)=>r.seats.some(s=>s&&s.uid&&s.uid!==id&&!s.bot&&one('SELECT 1 FROM block WHERE a=? AND b=?',s.uid,id));
const block=(a,b)=>tx(()=>{run('INSERT OR IGNORE INTO block VALUES(?,?,?)',a,b,Date.now());run('DELETE FROM friends WHERE a=? AND b=?',...pair(a,b));for(const t of ['freq','inv'])run(`DELETE FROM ${t} WHERE (f=? AND t=?) OR (f=? AND t=?)`,a,b,b,a)});
/* گزارش: فقط درباره کسی که سر همان میز است یا دوست است یا درخواست داده. پیام‌های آخر او از روی میز برداشته می‌شود، نه از گفته گزارش‌دهنده */
const WHY=['talk','name','photo','cheat'];
function report(u,d){
  const id=String(d.id||''), t=one('SELECT id FROM users WHERE id=?',id), r=isCode(d.c)?room(d.c):null, at=r?[...r.seats,...(r.sp||[])].filter(s=>s&&!s.bot):[], here=at.some(s=>s.uid===u.id)&&at.some(s=>s.uid===id);
  if(!t||id===u.id||!WHY.includes(d.why)||!(here||areF(u.id,id)||one('SELECT 1 FROM freq WHERE f=? AND t=?',id,u.id)))return 'bad'; const now=Date.now();
  if(one('SELECT 1 FROM report WHERE f=? AND t=? AND at>?',u.id,id,now-R.DAY)||one('SELECT count(*) n FROM report WHERE f=? AND at>?',u.id,now-R.DAY).n>=10)return 'done';
  const n=here?(i=>i>=0?i:(r.sp.find(s=>s.uid===id)||{}).n)(r.seats.findIndex(s=>s&&s.uid===id)):-1;
  run('INSERT INTO report(f,t,why,said,at) VALUES(?,?,?,?,?)',u.id,id,d.why,JSON.stringify(here?r.ev.filter(e=>e.k==='m'&&e.f===n).slice(-6).map(e=>e.x):[]),now); run('DELETE FROM report WHERE at<?',now-180*R.DAY); return 'done';
}
/* صاحب بازی: گزارش‌ها را می‌بیند و تصمیم می‌گیرد */
const reports=now=>all('SELECT * FROM report WHERE done=0 ORDER BY id DESC LIMIT 50').map(x=>{const t=one('SELECT * FROM users WHERE id=?',x.t),f=one('SELECT * FROM users WHERE id=?',x.f);return t&&{i:x.id,at:x.at,why:x.why,said:JSON.parse(x.said),n:one('SELECT count(DISTINCT f) n FROM report WHERE t=?',x.t).n,t:{name:t.name,look:t.look,pic:picOf(t),pid:t.pid,ban:t.ban>now?1:0},f:f?f.name:''}}).filter(Boolean);
function judge(d){
  const x=Number.isInteger(d.i)&&one('SELECT * FROM report WHERE id=? AND done=0',d.i), t=x&&one('SELECT * FROM users WHERE id=?',x.t); if(!x)return;
  if(t&&d.x==='clean'){run('DELETE FROM pics WHERE uid=?',t.id);run("UPDATE users SET name=?,named=1,ava=1,ownpic='',accpic='' WHERE id=?",'Player '+t.pid.slice(-4),t.id)}
  if(t&&d.x==='ban'&&!all1(t))run('UPDATE users SET ban=? WHERE id=?',Date.now()+7*R.DAY,t.id);
  run('UPDATE report SET done=1 WHERE t=? AND done=0',x.t);
}
const card=(u,now)=>{const w=wear(u);return {id:u.id,look:u.look,name:u.name,pic:picOf(u),lv:w.lv,fr:w.fr,ti:w.ti,pts:u.pts,wp:tally(u.id,'w'+periods(now).w).pts,gm:u.gm,wn:u.wn,hm:u.hm,on:now-u.room<45000?2:now-u.at<50000?1:0}};
/* کارت بازیکن سر میز: آمار بازی، میز و چوکی فعال. فهرست چوکی‌های باز فقط وقتی خود شخص روشن کرده باشد. سکه و شماره حساب نشان داده نمی‌شود */
function face1(uid){const u=one('SELECT * FROM users WHERE id=?',uid); if(!u)return null; const w=wear(u); return {lv:w.lv,ti:w.ti,pts:u.pts,gm:u.gm,wn:u.wn,hm:u.hm,ch:w.ch,tb:w.tb,...(u.shw?{chs:Array.from({length:R.SETS},(_,i)=>i+1).filter(x=>can(u,'ch',x))}:{})}}
/* تماشای میز دوست: باز باشد، جا داشته باشد، بازی آغاز شده باشد و لیدر او را بیرون نکرده باشد */
const mayWatch=(u,r)=>{if(!r||!r.open||r.phase==='lobby'||(r.ban||[]).includes(u.id)||shut(u.id,r)||r.seats.some(s=>s&&s.uid===u.id))return -1;return r.seats.findIndex(s=>s&&!s.bot&&s.uid&&areF(u.id,s.uid))};
const tableOf=(u,id)=>{if(typeof id!=='string'||!areF(u.id,id))return '';const x=one('SELECT tabl,room FROM users WHERE id=?',id);return x&&x.tabl&&Date.now()-x.room<45000?x.tabl:''};
const canSee=(u,x)=>{if(x.on!==2)return x;const c=tableOf(u,x.id),r=c&&room(c);if(r&&r.seats.some(s=>s&&s.uid===x.id&&!s.bot)&&mayWatch(u,r)>=0&&(r.sp||[]).length<R.SPMAX)x.w=1;return x};
function info(rq){
  const u=user(rq); if(!u)return {p:open,h:more,u:null}; const now=Date.now(); if(now-u.at>15000)run('UPDATE users SET at=? WHERE id=?',now,u.id);
  if(now-u.chk>6*3600e3)refresh(u).catch(e=>console.error('refresh',e.message));
  const F=all('SELECT u.* FROM friends f JOIN users u ON u.id=f.b WHERE f.a=? UNION ALL SELECT u.* FROM friends f JOIN users u ON u.id=f.a WHERE f.b=?',u.id,u.id).map(x=>canSee(u,card(x,now))).sort((a,b)=>(b.on>0)-(a.on>0)||a.name.localeCompare(b.name));
  return {p:open,h:more,u:{id:u.id,pid:u.pid,name:u.name,look:u.look,pic:picOf(u),pts:u.pts,gm:u.gm,wn:u.wn,hm:u.hm,shw:u.shw,wp:tally(u.id,'w'+periods(now).w).pts,...wear(u),...wallet(u,now),all:all1(u)?1:0,ban:u.ban>now?u.ban-now:0,vk:push.pub,blk:all('SELECT u.id,u.name,u.look FROM block b JOIN users u ON u.id=b.b WHERE b.a=? ORDER BY b.at DESC',u.id).map(x=>({...x})),...(all1(u)?{rn:one('SELECT count(*) n FROM report WHERE done=0').n,dv:drive.info()}:{}),own:u.ownpic&&!u.ava?1:0,acc:real(u)?1:0,raw:real(u),prov:u.prov,nets:all('SELECT prov FROM idents WHERE uid=?',u.id).map(x=>x.prov),link:u.link,friends:F,out:all('SELECT t FROM freq WHERE f=?',u.id).map(x=>x.t),
    reqs:all('SELECT u.* FROM freq q JOIN users u ON u.id=q.f WHERE q.t=? ORDER BY q.at DESC LIMIT 30',u.id).map(x=>card(x,now)),inv:all('SELECT u.*,i.c c FROM inv i JOIN users u ON u.id=i.f WHERE i.t=? AND i.at>? ORDER BY i.at DESC',u.id,now-600000).map(x=>({...card(x,now),c:x.c}))}};
}
function ask(u,id){ /* درخواست دوستی؛ اگر او هم خواسته باشد، همان لحظه دوست می‌شوند */
  if(!id||id===u.id||!one('SELECT 1 FROM users WHERE id=?',id)||cut(u.id,id))return 'none'; if(areF(u.id,id))return 'already';
  if(one('SELECT 1 FROM freq WHERE f=? AND t=?',id,u.id)){tx(()=>{run('DELETE FROM freq WHERE (f=? AND t=?) OR (f=? AND t=?)',id,u.id,u.id,id);run('INSERT OR IGNORE INTO friends VALUES(?,?)',...pair(u.id,id))});return 'friends'}
  if(one('SELECT count(*) n FROM freq WHERE f=?',u.id).n>=100)return 'slow'; if(run('INSERT OR IGNORE INTO freq VALUES(?,?,?)',u.id,id,Date.now()).changes)tell(id,'ask',u); return 'asked';
}
/* خبر روی گوشی: دعوت به میز و درخواست دوستی */
const SAY={en:{inv:n=>[`${n} invites you to a game`,'Tap to sit at the table. The invitation lasts 10 minutes.'],ask:n=>[`${n} wants to be your friend`,'Tap to answer.']},fa:{inv:n=>[`${n} شما را به بازی دعوت کرد`,'بزنید تا سر میز بنشینید. دعوت ۱۰ دقیقه اعتبار دارد.'],ask:n=>[`${n} می‌خواهد دوست شما شود`,'بزنید تا جواب بدهید.']}};
const tell=(id,k,u,c)=>push.send(id,l=>{const [t,b]=SAY[l][k](R.cleanName(u.name));return {t,b,l,u:c?'/t/'+c:'/',g:k+u.id}},k==='inv'?600:86400);
/* پنل صاحب بازی: آمار، میزهای فعال و فهرست حساب‌ها. کد میز و کارت‌های دست فرستاده نمی‌شود */
const PAGE=30, LIVE='(u.at>? OR u.room>?)';
/* بازی با کامپیوتر: گوشی پس از هر دور می‌فرستد. برای مهمان نه نام نگه داشته می‌شود و نه نشانی گوشی. تا ۱۸۰ روز */
const PCKEEP=180*86400e3, PCMAX=50000, int=(x,a,b)=>Number.isInteger(x)&&x>=a&&x<=b;
function pcSave(rq,d){
  const u=user(rq), now=Date.now(), l=Array.isArray(d.l)?d.l.slice(0,30):[];
  tx(()=>{for(const x of l){
    if(!x||typeof x.k!=='string'||!/^[0-9a-f]{24}\.\d{1,5}$/.test(x.k)||!int(x.at,now-PCKEEP,now+86400e3)||(x.g!==50&&x.g!==100)||!int(x.n,1,500)||!Array.isArray(x.t)||x.t.length!==3||!x.t.every(v=>int(v,-20000,20000))||!int(x.o,0,1)||!int(x.h,0,500)||!int(x.f,0,500))continue;
    run('INSERT INTO pcg(k,uid,at,goal,n,t0,t1,t2,hm,fo,done) VALUES(?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT(k) DO UPDATE SET at=excluded.at,n=excluded.n,t0=excluded.t0,t1=excluded.t1,t2=excluded.t2,hm=excluded.hm,fo=excluded.fo,done=excluded.done,uid=CASE WHEN pcg.uid=\'\' THEN excluded.uid ELSE pcg.uid END WHERE excluded.n>=pcg.n AND pcg.done=0',
      x.k,u&&x.u===u.id?u.id:'',Math.min(x.at,now),x.g,x.n,...x.t,x.h,x.f,x.o);
  }
  run('DELETE FROM pcg WHERE at<?',now-PCKEEP); const extra=one('SELECT count(*) n FROM pcg').n-PCMAX; if(extra>0)run('DELETE FROM pcg WHERE k IN (SELECT k FROM pcg ORDER BY at LIMIT ?)',extra)});
  return {ok:1};
}
const WON='done=1 AND t0>=t1 AND t0>=t2';
function pcReport(d,now){
  const day=R.dayOf(now)*R.DAY-162e5, wk=day-6*R.DAY, p=int(d.p,1,1e5)?d.p:0, n=(q,...a)=>one('SELECT count(*) n FROM pcg'+q,...a).n, c=n(''), done=n(' WHERE done=1');
  const L=all('SELECT * FROM pcg ORDER BY at DESC,k LIMIT ? OFFSET ?',PAGE,p*PAGE).map(g=>{const u=g.uid?one('SELECT * FROM users WHERE id=?',g.uid):null, t=[g.t0,g.t1,g.t2];
    return {name:u?u.name:null,pid:u?u.pid:'',look:u?u.look:0,pic:u?picOf(u):'',at:g.at,goal:g.goal,n:g.n,t,done:g.done,pl:R.place(t)[0]}});
  return {tab:'pc',now,p,c,pp:PAGE,L,s:{g1:n(' WHERE at>=?',day),g7:n(' WHERE at>=?',wk),all:c,r1:one('SELECT coalesce(sum(n),0) n FROM pcg WHERE at>=?',day).n,p7:one('SELECT count(DISTINCT uid) n FROM pcg WHERE at>=? AND uid<>\'\'',wk).n,u7:n(' WHERE at>=? AND uid=\'\'',wk),f7:n(' WHERE at>=? AND done=1',wk),win:done?Math.round(n(' WHERE '+WON)*100/done):0}};
}
function panel(d,now){
  if(d.tab==='pc')return pcReport(d,now);
  const n=(q,...a)=>one('SELECT count(*) n FROM '+q,...a).n, day=R.dayOf(now)*R.DAY-162e5, wk=day-6*R.DAY, on=[now-50000,now-45000];
  const T=[]; let guests=0; for(const {code} of all('SELECT DISTINCT code FROM seen WHERE at>?',now-45000)){
    const r=room(code); if(!r)continue; const here=new Set(all('SELECT seat FROM seen WHERE code=? AND at>?',code,now-45000).map(x=>x.seat)), P=r.seats.map((s,i)=>s&&{n:s.bot?'':s.name,b:s.bot||0,g:!s.bot&&!s.uid?1:0,on:s.bot||here.has(i)?1:0,t:r.tot[i]}), W=(r.sp||[]).filter(s=>here.has(s.n));
    if(!P.some(p=>p&&!p.b&&p.on)&&!W.length)continue; guests+=P.filter(p=>p&&p.g&&p.on).length+W.filter(s=>!s.uid).length; T.push({c:code,p:P,w:W.length,s:r.phase==='lobby'?0:1,ar:r.ar||0,bet:r.bet||0})}
  const q=(typeof d.q==='string'?d.q:'').trim().slice(0,60), like='%'+q.replace(/[\\%_]/g,'\\$&')+'%', pid=q.replace(/\s/g,''), f=d.f==='on'||d.f==='off'?d.f:'all', p=Number.isInteger(d.p)&&d.p>0?Math.min(d.p,1e5):0;
  const w=[],a=[]; if(f!=='all'){w.push((f==='off'?'NOT ':'')+LIVE);a.push(...on)}
  if(q){w.push("(u.name LIKE ? ESCAPE '\\' OR u.pid=? OR EXISTS(SELECT 1 FROM idents i WHERE i.uid=u.id AND i.em LIKE ? ESCAPE '\\'))");a.push(like,pid,like)}
  const W=w.length?' WHERE '+w.join(' AND '):'', c=n('users u'+W,...a);
  const L=all(`SELECT u.* FROM users u${W} ORDER BY ${LIVE} DESC,max(u.at,u.room) DESC,u.id LIMIT ${PAGE} OFFSET ?`,...a,...on,p*PAGE).map(u=>{const I=all('SELECT prov,em FROM idents WHERE uid=? ORDER BY prov DESC',u.id);
    return {pid:u.pid,name:u.name,look:u.look,pic:picOf(u),em:(I.find(x=>x.em)||{}).em||'',nets:I.map(x=>x.prov),on:u.room>now-45000?2:u.at>now-50000?1:0,at:Math.max(u.at,u.room),made:u.made,lv:R.level(u.pts),pts:u.pts,gm:u.gm,wn:u.wn,ban:u.ban>now?1:0,pc:one('SELECT count(*) g,coalesce(sum('+WON+'),0) w FROM pcg WHERE uid=?',u.id)}});
  /* در ۷ روز، دست‌کم ۵ بار و ۲٬۰۰۰ سکه از یک نفر */
  const who1=id=>{const u=one('SELECT name,pid FROM users WHERE id=?',id);return u?{n:u.name,p:u.pid}:null}, X=all('SELECT w,l,count(*) c,sum(n) n FROM wins WHERE at>? GROUP BY w,l HAVING count(*)>=5 AND sum(n)>=2000 ORDER BY sum(n) DESC LIMIT 20',now-7*R.DAY).map(x=>({w:who1(x.w),l:who1(x.l),c:x.c,n:x.n})).filter(x=>x.w&&x.l);
  return {now,q,f,p,c,pp:PAGE,L,T,X,s:{all:n('users'),on:n('users u WHERE '+LIVE,...on),play:n('users WHERE room>?',now-45000)+guests,guests,tabs:T.length,new1:n('users WHERE made>=?',day),new7:n('users WHERE made>=?',wk),act1:n('users WHERE max(at,room)>=?',day),act7:n('users WHERE max(at,room)>=?',wk),gm1:n('games WHERE at>=?',day),gm7:n('games WHERE at>=?',wk)}};
}
function erase(id){
  tx(()=>{const G=one('SELECT gift FROM users WHERE id=?',id);if(G&&G.gift)for(const i of all('SELECT prov,sub FROM idents WHERE uid=?',id))run('INSERT OR REPLACE INTO gave VALUES(?,?)',mark(i.prov,i.sub),Date.now()); run('DELETE FROM gave WHERE at<?',Date.now()-90*R.DAY);
  run('DELETE FROM wins WHERE w=? OR l=?',id,id);run('DELETE FROM refs WHERE uid=? OR by=?',id,id);run('DELETE FROM bets WHERE uid=?',id);
  for(const s of ['DELETE FROM idents WHERE uid=?','DELETE FROM sess WHERE uid=?','DELETE FROM appcode WHERE uid=?','DELETE FROM pics WHERE uid=?','DELETE FROM own WHERE uid=?','DELETE FROM tally WHERE uid=?','DELETE FROM ledger WHERE uid=?','DELETE FROM push WHERE uid=?','DELETE FROM hist WHERE uid=?','DELETE FROM pcg WHERE uid=?','DELETE FROM report WHERE t=?','DELETE FROM report WHERE f=?','DELETE FROM users WHERE id=?'])run(s,id);
  run('DELETE FROM friends WHERE a=? OR b=?',id,id);run('DELETE FROM freq WHERE f=? OR t=?',id,id);run('DELETE FROM inv WHERE f=? OR t=?',id,id);run('DELETE FROM block WHERE a=? OR b=?',id,id)});
}
function act(rq,s,d){
  const u=user(rq); if(!u)return json(rq,s,401,{e:'login'}); if(over('u'+u.id,300))return json(rq,s,429,{e:'slow'}); const id=typeof d.id==='string'?d.id:''; let r='';
  if(d.k==='name'){const n=R.cleanName(d.x);if(!n)return json(rq,s,400,{e:'name'});run('UPDATE users SET name=?,named=1 WHERE id=?',n,u.id)}
  else if(d.k==='photo'){const m=/^data:image\/jpeg;base64,([\w+/=]+)$/.exec(typeof d.x==='string'?d.x:''),b=m&&Buffer.from(m[1],'base64');if(!b||b.length>40000||!keep(u.id,b,'ownpic'))return json(rq,s,400,{e:'pic'});run('UPDATE users SET ava=0 WHERE id=?',u.id)}
  else if(d.k==='look'){if(!Number.isInteger(d.x)||d.x<0||d.x>=R.LOOKS)return json(rq,s,400,{e:'bad'});if(u.ownpic)run('DELETE FROM pics WHERE id=?',u.ownpic);run("UPDATE users SET look=?,ava=1,ownpic='' WHERE id=?",d.x,u.id)}
  else if(d.k==='wear'){if(!WEAR.includes(d.w)||!Number.isInteger(d.x)||d.x<1||!can(u,d.w,d.x))return json(rq,s,400,{e:'bad'});run(`UPDATE users SET ${d.w}=? WHERE id=?`,d.x,u.id)}
  else if(d.k==='push'){if(!push.add(u.id,d.x,d.l))return json(rq,s,400,{e:'bad'})}
  else if(d.k==='unpush')push.off(u.id,d.x);
  else if(d.k==='show')run('UPDATE users SET shw=? WHERE id=?',d.x?1:0,u.id);
  else if(d.k==='hist')r=history(u);
  else if(d.k==='daily')r=claim(u);
  else if(d.k==='block'){if(id===u.id||!one('SELECT 1 FROM users WHERE id=?',id))return json(rq,s,400,{e:'bad'});if(one('SELECT count(*) n FROM block WHERE a=?',u.id).n<500)block(u.id,id)}
  else if(d.k==='unblock')run('DELETE FROM block WHERE a=? AND b=?',u.id,id);
  else if(d.k==='report'){r=report(u,d);if(r==='bad')return json(rq,s,400,{e:'bad'})}
  else if(d.k==='dvoff'||d.k==='dvnow'){if(!all1(u))return json(rq,s,403,{e:'no'});if(d.k==='dvoff')drive.off();else drive.again()}
  else if(d.k==='panel'){if(!all1(u))return json(rq,s,403,{e:'no'});r=panel(d,Date.now())}
  else if(d.k==='reports'||d.k==='judge'){if(!all1(u))return json(rq,s,403,{e:'no'});if(d.k==='judge')tx(()=>judge(d));r=reports(Date.now())}
  else if(d.k==='buy'){r=buy(u,d);if(r==='bad')return json(rq,s,400,{e:'bad'})}
  else if(d.k==='flat'){if(d.x===u.accpic)run('UPDATE users SET flat=accpic WHERE id=?',u.id)}
  else if(d.k==='unphoto'){run('UPDATE users SET ava=0 WHERE id=?',u.id);if(u.ownpic){run('DELETE FROM pics WHERE id=?',u.ownpic);run("UPDATE users SET ownpic='' WHERE id=?",u.id)}}
  else if(d.k==='link'){const t=typeof d.x==='string'&&one('SELECT id FROM users WHERE link=?',d.x);if(t)referred(u,t.id);r=t?ask(u,t.id):'none'}
  else if(d.k==='seat'){const l=isCode(d.c)?seats(d.c):[],t=l[d.i|0];r=l.some(x=>x===u.id)&&t?ask(u,t):'none'}
  else if(d.k==='find'||d.k==='add'){
    if(over('f'+u.id,60))return json(rq,s,429,{e:'slow'});
    let t=/^\d{8}$/.test(d.x)?one('SELECT * FROM users WHERE pid=?',String(d.x)):null; if(t&&cut(u.id,t.id))t=null;
    if(d.k==='add')r=t?ask(u,t.id):'none';
    else r=t?{look:t.look,name:t.name,pic:picOf(t),lv:R.level(t.pts),fr:wear(t).fr,pid:t.pid,rel:t.id===u.id?'self':areF(u.id,t.id)?'friend':one('SELECT 1 FROM freq WHERE f=? AND t=?',u.id,t.id)?'sent':one('SELECT 1 FROM freq WHERE f=? AND t=?',t.id,u.id)?'asked':'new'}:'none';
  }
  else if(d.k==='yes'){if(one('SELECT 1 FROM freq WHERE f=? AND t=?',id,u.id))r=ask(u,id)}
  else if(d.k==='no')run('DELETE FROM freq WHERE f=? AND t=?',id,u.id);
  else if(d.k==='unfriend')run('DELETE FROM friends WHERE a=? AND b=?',...pair(u.id,id));
  else if(d.k==='invite'){if(!areF(u.id,id)||!isCode(d.c)||!seats(d.c).includes(u.id))return json(rq,s,400,{e:'bad'});const o=one('SELECT c,at FROM inv WHERE f=? AND t=?',u.id,id);run('INSERT OR REPLACE INTO inv VALUES(?,?,?,?)',u.id,id,d.c,Date.now());if(!o||o.c!==d.c||Date.now()-o.at>30000)tell(id,'inv',u,d.c)}
  else if(d.k==='uninv')run('DELETE FROM inv WHERE f=? AND t=?',id,u.id);
  else if(d.k==='out'){if(typeof d.x==='string')push.off(u.id,d.x);run('DELETE FROM sess WHERE h=?',hash(cookie(rq,'rs')));s.setHeader('Set-Cookie',setc('rs','',0));return json(rq,s,200,{p:open,h:more,u:null})}
  else if(d.k==='delete'){const g=one("SELECT rt FROM idents WHERE uid=? AND prov='google'",u.id);if(g&&g.rt&&!X)try{fetch('https://oauth2.googleapis.com/revoke',form({token:unseal(g.rt)})).catch(()=>{})}catch(e){}erase(u.id);s.setHeader('Set-Cookie',setc('rs','',0));return json(rq,s,200,{p:open,h:more,u:null})}
  else return json(rq,s,400,{e:'bad'});
  json(rq,s,200,{...info(rq),r});
}
/* فیسبوک هنگام حذف برنامه از حساب، این را صدا می‌زند */
function fbDelete(rq,s,raw){
  const [sig,pay]=String(new URLSearchParams(raw).get('signed_request')||'').split('.'); if(!sig||!pay||!P.facebook.key)return json(rq,s,400,{e:'bad'});
  const a=Buffer.from(sig,'base64url'),b=crypto.createHmac('sha256',P.facebook.key).update(pay).digest(); if(a.length!==b.length||!crypto.timingSafeEqual(a,b))return json(rq,s,403,{e:'sig'});
  const i=one("SELECT uid FROM idents WHERE prov='facebook' AND sub=?",String(JSON.parse(Buffer.from(pay,'base64url').toString()).user_id));
  if(i){if(one('SELECT count(*) n FROM idents WHERE uid=?',i.uid).n>1){const o=one("SELECT prov FROM idents WHERE uid=? AND prov<>'facebook'",i.uid);tx(()=>{run("DELETE FROM idents WHERE uid=? AND prov='facebook'",i.uid);run('UPDATE users SET prov=?,chk=0 WHERE id=?',o.prov,i.uid)})}else erase(i.uid)}
  json(rq,s,200,{url:BASE+'/privacy#deleted',confirmation_code:rnd(9)});
}
function pic(rq,s,id){const p=/^[\w-]{22}$/.test(id)&&one('SELECT type,data FROM pics WHERE id=?',id);if(!p){s.writeHead(404,HEAD);return s.end()}s.writeHead(200,{...HEAD,'Content-Type':p.type,'Content-Length':p.data.length,'Cache-Control':'private, max-age=31536000, immutable'});s.end(rq.method==='HEAD'?undefined:Buffer.from(p.data))}
const owner=rq=>{const u=user(rq);return u&&all1(u)?u:null};
return {owner,appGoogle,appId,appToken,flow,coins,bets,stake,cut,waiting:t=>all('SELECT DISTINCT code FROM bets WHERE at<?',t).map(x=>x.code),orphans:()=>tx(()=>{const now=Date.now();for(const b of all('SELECT uid,code FROM bets WHERE code NOT IN (SELECT code FROM rooms)'))refund(b.uid,b.code,now)}),face1,shut,user,picOf,seat,start,back,info,act,fbDelete,pcSave,pic,mayWatch,tableOf,atTable:(id,c)=>{const now=Date.now();run('UPDATE users SET at=?,room=?,tabl=? WHERE id=?',now,now,c,id)},drop:(f,c)=>run('DELETE FROM inv WHERE t=? AND c=?',f,c)};
};
