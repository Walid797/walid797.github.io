// sign-in stays: cookie renewed by use, survives server restart and app close, ends only on sign-out
const {spawn}=require('child_process'),fs=require('fs');const {F,listen}=require('./fake-providers.js');const fk=listen(3112),{open,phone}=require('./browser.js');const B='http://localhost:3111';
fs.rmSync('data15',{recursive:true,force:true});let bad=0,srv;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL stay',m)};
const up=async()=>{srv=spawn('node',['--no-warnings',require('path').join(__dirname,'../server.js')],{env:{...process.env,PORT:3111,DATA_DIR:'data15',BASE_URL:B,OAUTH_TEST:'http://localhost:3112',GOOGLE_CLIENT_ID:'test-id',GOOGLE_CLIENT_SECRET:'test-secret'},stdio:'inherit'});await new Promise(r=>setTimeout(r,800))};
const end=c=>{srv.kill();fk.close();process.exit(c)};setTimeout(()=>{console.log('STOP stay time');end(1)},50000).unref();
(async()=>{await up();const b=await open(),p=await phone(b,'A'),x=p.context();await p.goto(B);await p.waitForSelector('#login .so:not([hidden])');F.who={sub:'s1',name:'Ali'};F.names.s1='Ali';await p.click('#login [data-in=google]');await p.waitForSelector('#toacc:not([hidden])');
const ck=async()=>(await x.cookies()).find(c=>c.name==='rs'),day=86400;let c=await ck();
await x.addCookies([{...c,expires:Date.now()/1000+5*day}]);const db=q=>{const {DatabaseSync}=require('node:sqlite');const d=new DatabaseSync('data15/ramji.db');d.exec('PRAGMA busy_timeout=3000;'+q);d.close()};
await p.reload();await p.waitForTimeout(700);ok((await ck()).expires<Date.now()/1000+6*day,'not rewritten on every request');
db('UPDATE sess SET at=at-172800000');await p.reload();await p.waitForTimeout(900);const n=await ck();ok(n.expires>Date.now()/1000+390*day&&n.value===c.value&&n.httpOnly&&n.sameSite==='Lax','five days left becomes 400 again by using it');
srv.kill();await new Promise(r=>setTimeout(r,500));await up();await p.close();const q=await x.newPage();await q.goto(B);await q.waitForSelector('#toacc:not([hidden])');ok(await q.textContent('#myname')==='Ali','still signed in after app close and server restart');
db('UPDATE sess SET at=at-172800000');const r=await q.request.post(B+'/g/acc',{data:{k:'out'}});ok(r.status()===200&&!(await ck()),'sign-out removes it even on a renewal day');await b.close();console.log(bad?'FAIL':'stay all ok');end(bad?1:0)})().catch(e=>{console.log('STOP stay',e.message.slice(0,300));end(1)});
