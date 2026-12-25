'use strict';
/* نسخه پشتیبان روزانه در گوگل درایو صاحب بازی. دسترسی فقط drive.file است: برنامه جز فایل‌هایی که خودش ساخته، چیزی از درایو نمی‌بیند.
   آنچه برای برگرداندن لازم نیست و حساس است (ورودها، توکن‌ها، نشانی خبر گوشی‌ها، میزهای باز) پیش از فرستادن پاک می‌شود */
const fs=require('fs'),path=require('path'),crypto=require('crypto'),zlib=require('zlib'),{promisify}=require('util'),{DatabaseSync}=require('node:sqlite'); const gzip=promisify(zlib.gzip);
const SCOPE='https://www.googleapis.com/auth/drive.file', KEEP=30, NAME=/^ramji-(\d{4}-\d\d-\d\d)\.db\.gz$/, FOLDER='application/vnd.google-apps.folder';
module.exports=({dir,copy,test})=>{
const file=path.join(dir,'drive.json'), lock=file+'.lock', API=test?test+'/drive':'https://www.googleapis.com'; let auth=null; /* auth: {token(rt), owner(uid)} از account.js */
const read=()=>{try{return JSON.parse(fs.readFileSync(file,'utf8'))}catch(e){return null}};
const write=o=>{const t=file+'.'+process.pid;fs.writeFileSync(t,JSON.stringify(o),{mode:0o600});fs.renameSync(t,file)};
/* اگر در میان کار قطع یا دوباره وصل شده باشد، وضع نو دست نمی‌خورد */
const note=(id,o)=>{const s=read();if(s&&s.id===id)write({...s,...o})};
const bad=(k,m)=>Object.assign(new Error(m||k),{k});
async function call(tok,url,o={},ms=20000){
  const r=await fetch(url,{redirect:'error',...o,headers:{authorization:'Bearer '+tok,...o.headers},signal:AbortSignal.timeout(ms)}); if(r.ok)return r;
  const x=await r.text().catch(()=>''), k=r.status===401?'auth':/accessNotConfigured|SERVICE_DISABLED/.test(x)?'api':/storageQuotaExceeded/.test(x)?'full':/insufficient|ACCESS_TOKEN_SCOPE/i.test(x)?'auth':'net'; throw Object.assign(bad(k,'drive http '+r.status),{status:r.status});
}
const J={'content-type':'application/json; charset=UTF-8'};
async function folder(tok,s){
  if(s.folder)try{const f=await(await call(tok,`${API}/drive/v3/files/${encodeURIComponent(s.folder)}?fields=id,trashed`)).json();if(!f.trashed)return f.id}catch(e){if(e.status!==404)throw e}
  const f=await(await call(tok,`${API}/drive/v3/files?fields=id`,{method:'POST',headers:J,body:JSON.stringify({name:'Ramji backup',mimeType:FOLDER})})).json(); note(s.id,{folder:f.id}); return f.id;
}
async function pack(src){
  const tmp=path.join(dir,'drive-'+process.pid+'.tmp'); try{
    fs.copyFileSync(src,tmp); fs.chmodSync(tmp,0o600); const c=new DatabaseSync(tmp);
    try{for(const t of ['sess','push','rooms','seen','voice'])if(c.prepare("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?").get(t))c.exec('DELETE FROM '+t); c.exec("UPDATE idents SET rt='';");if(c.prepare('PRAGMA table_info(idents)').all().some(x=>x.name==='em'))c.exec("UPDATE idents SET em=''");c.exec("VACUUM")}finally{c.close()}
    return await gzip(await fs.promises.readFile(tmp));
  }finally{for(const x of ['','-journal','-wal','-shm'])fs.rmSync(tmp+x,{force:true})}
}
async function send(tok,dirId,name,b){
  const r=await call(tok,`${API}/upload/drive/v3/files?uploadType=resumable&fields=id,size,md5Checksum`,{method:'POST',headers:{...J,'X-Upload-Content-Type':'application/gzip','X-Upload-Content-Length':String(b.length)},body:JSON.stringify({name,parents:[dirId]})}); await r.arrayBuffer();
  const u=new URL(r.headers.get('location')||''); if(!test&&(u.protocol!=='https:'||!u.hostname.endsWith('.googleapis.com')))throw bad('net','upload address');
  const f=await(await call(tok,u,{method:'PUT',headers:{'content-type':'application/gzip'},body:b},300000)).json();
  if(f.md5Checksum!==crypto.createHash('md5').update(b).digest('hex')){await call(tok,`${API}/drive/v3/files/${encodeURIComponent(f.id)}`,{method:'DELETE'}).catch(()=>{});throw bad('net','copy differs')} return f.id;
}
/* نسخه‌های کهنه‌تر از ۳۰ روز، و دوباره‌های همان روز، برای همیشه پاک می‌شود */
async function thin(tok,dirId,id,name){
  const q=new URLSearchParams({q:`'${dirId}' in parents and trashed=false`,fields:'files(id,name)',pageSize:'200'}), l=(await(await call(tok,`${API}/drive/v3/files?${q}`)).json()).files||[];
  for(const f of l){const m=NAME.exec(f.name); if(m&&f.id!==id&&(f.name===name||Date.now()-Date.parse(m[1])>KEEP*864e5))await call(tok,`${API}/drive/v3/files/${encodeURIComponent(f.id)}`,{method:'DELETE'})}
}
async function run(){
  const s=read(); if(!s||!auth||s.err==='auth')return; if(!auth.owner(s.uid)){fs.rmSync(file,{force:true});return}
  const src=copy(); if(!src||path.basename(src)===s.last)return;
  try{if(Date.now()-fs.statSync(lock).mtimeMs>900000)fs.rmSync(lock,{force:true})}catch(e){} try{fs.closeSync(fs.openSync(lock,'wx',0o600))}catch(e){return}
  try{const tok=await auth.token(s.rt).catch(e=>{throw bad(/http 40[01]/.test(e.message)?'auth':'net',e.message)}), d=await folder(tok,s), name=path.basename(src)+'.gz', b=await pack(src), id=await send(tok,d,name,b);
    note(s.id,{last:path.basename(src),at:Date.now(),size:b.length,err:''}); await thin(tok,d,id,name).catch(e=>console.error('drive thin',e.message))}
  catch(e){console.error('drive',e.k||'',e.message);note(s.id,{err:e.k||'net'})}finally{fs.rmSync(lock,{force:true})}
}
return {SCOPE,run,use:a=>{auth=a},set(uid,rt){const o=read();write({id:crypto.randomBytes(8).toString('hex'),uid,rt,folder:o&&o.uid===uid?o.folder:'',last:'',at:0,err:''})},off(){fs.rmSync(file,{force:true})},
  /* پس از درست شدن مشکل: همین حالا دوباره */
  again(){const s=read();if(s){write({...s,last:'',err:s.err==='auth'?'auth':''});run()}},
  info(){const s=read();return s?{on:1,at:s.at,size:s.size||0,err:s.err}:{on:0}},
  start(){setTimeout(run,90000).unref();setInterval(run,600000).unref()}};
};
