'use strict';
/* خبر روی گوشی، حتی وقتی بازی بسته است: Web Push (RFC 8030، 8188، 8291، 8292) بدون هیچ بسته بیرونی.
   متن با کلید خود همان گوشی رمز می‌شود؛ شرکت مرورگر که آن را می‌رساند، متن را نمی‌بیند */
const crypto=require('crypto'),fs=require('fs'),path=require('path');
const b64=b=>Buffer.from(b).toString('base64url'), un=s=>Buffer.from(String(s),'base64url');
/* فقط نشانی سرویس‌های رسمی مرورگرها پذیرفته می‌شود تا سرور ما به نشانی دلخواه کسی درخواست نفرستد */
const HOSTS=[/^fcm\.googleapis\.com$/,/^(?:[\w-]+\.)*push\.services\.mozilla\.com$/,/^(?:[\w-]+\.)*push\.apple\.com$/,/^(?:[\w-]+\.)*notify\.windows\.com$/];
module.exports=({db,dir,base,test})=>{
db.exec(`CREATE TABLE IF NOT EXISTS push(ep TEXT PRIMARY KEY,uid TEXT NOT NULL,p256 TEXT NOT NULL,auth TEXT NOT NULL,l TEXT NOT NULL,at INTEGER NOT NULL) STRICT;
CREATE INDEX IF NOT EXISTS push_uid ON push(uid);`);
const file=path.join(dir,'push-key.json');
/* کلید سرور یک بار ساخته می‌شود و در پوشه داده می‌ماند؛ با عوض شدنش همه گوشی‌ها باید دوباره اجازه بدهند */
function keys(){
  try{return JSON.parse(fs.readFileSync(file,'utf8'))}catch(e){if(e.code!=='ENOENT')throw e}
  const {privateKey}=crypto.generateKeyPairSync('ec',{namedCurve:'P-256'}), tmp=file+'.'+process.pid; fs.writeFileSync(tmp,JSON.stringify(privateKey.export({format:'jwk'})),{mode:0o600});
  try{fs.linkSync(tmp,file)}catch(e){if(e.code!=='EEXIST')throw e}finally{fs.rmSync(tmp,{force:true})} return JSON.parse(fs.readFileSync(file,'utf8'));
}
const jwk=keys(), priv=crypto.createPrivateKey({key:jwk,format:'jwk'}), pub=b64(Buffer.concat([Buffer.from([4]),un(jwk.x),un(jwk.y)]));
const okUrl=s=>{try{const u=new URL(s);return s.length<1000&&(u.protocol==='https:'&&!u.port&&!u.username&&HOSTS.some(h=>h.test(u.hostname))||!!test&&u.hostname==='localhost')}catch(e){return false}};
const jwt=aud=>{const h=b64('{"typ":"JWT","alg":"ES256"}')+'.'+b64(JSON.stringify({aud,exp:Math.floor(Date.now()/1000)+43200,sub:base}));return h+'.'+b64(crypto.sign('sha256',Buffer.from(h),{key:priv,dsaEncoding:'ieee-p1363'}))};
function seal(text,p256,auth){
  const e=crypto.createECDH('prime256v1'), mine=e.generateKeys(), theirs=un(p256), salt=crypto.randomBytes(16), hk=(k,s,i,n)=>Buffer.from(crypto.hkdfSync('sha256',k,s,i,n));
  const ikm=hk(e.computeSecret(theirs),un(auth),Buffer.concat([Buffer.from('WebPush: info\0'),theirs,mine]),32);
  const c=crypto.createCipheriv('aes-128-gcm',hk(ikm,salt,'Content-Encoding: aes128gcm\0',16),hk(ikm,salt,'Content-Encoding: nonce\0',12)), rs=Buffer.alloc(5); rs.writeUInt32BE(4096,0); rs[4]=mine.length;
  return Buffer.concat([salt,rs,mine,c.update(Buffer.concat([Buffer.from(text),Buffer.from([2])])),c.final(),c.getAuthTag()]);
}
async function one(s,msg,ttl){
  const r=await fetch(s.ep,{method:'POST',redirect:'error',signal:AbortSignal.timeout(9000),headers:{TTL:String(ttl),Urgency:'high','Content-Encoding':'aes128gcm','Content-Type':'application/octet-stream',Authorization:`vapid t=${jwt(new URL(s.ep).origin)}, k=${pub}`},body:seal(JSON.stringify(msg),s.p256,s.auth)});
  await r.arrayBuffer().catch(()=>{}); if(r.status===404||r.status===410)db.prepare('DELETE FROM push WHERE ep=?').run(s.ep); else if(!r.ok)console.error('push',r.status,new URL(s.ep).hostname);
}
return {pub,
  add(uid,x,l){
    const k=x&&x.keys||{}; if(!x||typeof x.endpoint!=='string'||!okUrl(x.endpoint)||un(k.p256dh).length!==65||un(k.p256dh)[0]!==4||un(k.auth).length!==16)return false;
    try{crypto.ECDH.convertKey(un(k.p256dh),'prime256v1')}catch(e){return false}
    db.prepare('INSERT OR REPLACE INTO push VALUES(?,?,?,?,?,?)').run(x.endpoint,uid,k.p256dh,k.auth,l==='fa'?'fa':'en',Date.now());
    db.prepare('DELETE FROM push WHERE uid=? AND ep NOT IN (SELECT ep FROM push WHERE uid=? ORDER BY at DESC LIMIT 5)').run(uid,uid); return true;
  },
  off(uid,ep){db.prepare('DELETE FROM push WHERE uid=? AND ep=?').run(uid,String(ep))},
  /* جواب درخواست منتظر این نمی‌ماند */
  send(uid,make,ttl=600){for(const s of db.prepare('SELECT * FROM push WHERE uid=?').all(uid))one(s,make(s.l),ttl).catch(e=>console.error('push',e.message))}};
};
