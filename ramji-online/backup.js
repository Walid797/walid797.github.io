'use strict';
/* نسخه پشتیبان پایگاه داده: هر روز یکی، و یکی پیش از هر نسخه نو. در پوشه داده می‌ماند، بیرون از پوشه برنامه و سایت.
   هر نسخه پس از ساختن باز و بررسی می‌شود؛ نسخه خراب نگه داشته نمی‌شود. ۷ روز آخر، ۴ هفته آخر و ۳ نسخه پیش از به‌روزرسانی می‌ماند */
const fs=require('fs'),path=require('path'),{DatabaseSync}=require('node:sqlite');
module.exports=(db,dir,version)=>{
const box=path.join(dir,'backup'); fs.mkdirSync(box,{recursive:true,mode:0o700});
const KABUL=162e5, stamp=now=>new Date(now+KABUL).toISOString().slice(0,10), hour=now=>new Date(now+KABUL).getUTCHours();
const list=re=>fs.readdirSync(box).filter(f=>re.test(f)).sort(), DAILY=/^ramji-(\d{4}-\d\d-\d\d)\.db$/, PRE=/^before-[\w.-]+\.db$/;
const age=f=>fs.statSync(path.join(box,f)).mtimeMs;
function check(f){const c=new DatabaseSync(f);try{
  c.exec('PRAGMA journal_mode=DELETE'); const has=c.prepare("SELECT 1 FROM sqlite_master WHERE name='voice'").get(); if(has)c.exec('DELETE FROM voice');
  const r=c.prepare('PRAGMA quick_check').get(); if(Object.values(r)[0]!=='ok')throw new Error('backup is damaged')}finally{c.close()}}
/* چند پروسه: فقط یکی می‌سازد. قفل مانده از پروسه مرده پس از ۱۰ دقیقه باز می‌شود */
function make(name){
  const out=path.join(box,name), lock=out+'.lock', tmp=out+'.tmp'; if(fs.existsSync(out))return false;
  try{if(Date.now()-fs.statSync(lock).mtimeMs>600000)fs.rmSync(lock,{force:true})}catch(e){}
  try{fs.closeSync(fs.openSync(lock,'wx',0o600))}catch(e){return false}
  try{fs.rmSync(tmp,{force:true});db.prepare('VACUUM INTO ?').run(tmp);fs.chmodSync(tmp,0o600);check(tmp);fs.renameSync(tmp,out);tidy();return true}
  catch(e){console.error('backup',e.message);fs.rmSync(tmp,{force:true});return false}finally{fs.rmSync(lock,{force:true})}
}
function tidy(){
  const d=list(DAILY), keep=new Set(d.slice(-7)), week=f=>Math.floor((Date.parse(f.match(DAILY)[1])/864e5-2)/7), seen=new Map();
  for(const f of d)if(!seen.has(week(f)))seen.set(week(f),f); [...seen.values()].slice(-4).forEach(f=>keep.add(f));
  for(const f of d)if(!keep.has(f))fs.rmSync(path.join(box,f),{force:true});
  list(PRE).sort((a,b)=>age(b)-age(a)).forEach((f,i)=>{if(i>2||Date.now()-age(f)>35*864e5)fs.rmSync(path.join(box,f),{force:true})}); /* در صفحه حریم خصوصی گفته شده: داده حذف‌شده بیش از ۳۵ روز نمی‌ماند */
}
const last=()=>{const d=list(DAILY);return d.length?age(d.at(-1)):0};
/* ساعت ۴ صبح کابل به بعد؛ اگر سرور آن وقت خاموش بود، همین که روشن شد */
function daily(now=Date.now()){if(hour(now)>=4||now-last()>28*36e5)return make(`ramji-${stamp(now)}.db`);return false}
/* پیش از آن که نسخه نو ساختار پایگاه را عوض کند */
function before(){
  const f=path.join(dir,'version'); let old='';try{old=fs.readFileSync(f,'utf8').trim()}catch(e){} if(old===version)return;
  const used=db.prepare("SELECT 1 FROM sqlite_master WHERE name='users'").get(); if(used)make(`before-${version}.db`); fs.writeFileSync(f,version,{mode:0o600});
}
/* تازه‌ترین نسخه روزانه؛ اگر هنوز هیچ نیست، همین حالا ساخته می‌شود */
const newest=()=>{let d=list(DAILY);if(!d.length){make(`ramji-${stamp(Date.now())}.db`);d=list(DAILY)}return d.length?path.join(box,d.at(-1)):''};
return {before,daily,last,newest,start:()=>{setTimeout(daily,60000).unref();setInterval(daily,1800000).unref()}};
};
