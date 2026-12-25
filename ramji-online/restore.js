'use strict';
/* برگرداندن یک نسخه پشتیبان، بدون خاموش کردن بازی:
     node restore.js                         فهرست نسخه‌ها
     node restore.js ramji-2026-01-31.db     برگرداندن همان نسخه
   پیش از برگرداندن، از وضع کنونی هم یک نسخه گرفته می‌شود (before-restore-….db). کپی با راه رسمی SQLite است: یا کامل می‌شود یا هیچ */
const fs=require('fs'),os=require('os'),path=require('path'),{DatabaseSync,backup}=require('node:sqlite');
(async()=>{
  const dir=process.env.DATA_DIR||path.join(os.homedir(),'ramji-data'), box=path.join(dir,'backup'), name=process.argv[2], live=path.join(dir,'ramji.db');
  const l=fs.existsSync(box)?fs.readdirSync(box).filter(f=>f.endsWith('.db')).sort():[];
  if(!name){for(const f of l)console.log(f,Math.round(fs.statSync(path.join(box,f)).size/1024)+' KB');return}
  if(!l.includes(name))throw new Error('no such backup: '+name);
  const from=new DatabaseSync(path.join(box,name),{readOnly:true}); if(Object.values(from.prepare('PRAGMA integrity_check').get())[0]!=='ok')throw new Error('this backup is damaged');
  const now=new DatabaseSync(live), keep=path.join(box,`before-restore-${Date.now()}.db`); now.exec('PRAGMA busy_timeout=8000'); now.prepare('VACUUM INTO ?').run(keep); fs.chmodSync(keep,0o600); now.close();
  await backup(from,live); from.close();
  const c=new DatabaseSync(live); c.exec('PRAGMA busy_timeout=8000;PRAGMA journal_mode=WAL'); console.log('restored',name,'| players',c.prepare('SELECT count(*) n FROM users').get().n,'| the state before it is in',path.basename(keep)); c.close();
})().catch(e=>{console.error('not restored:',e.message);process.exit(1)});
