// a new version arrives with one opening; a running game is not interrupted. Own server on 3106
const fs=require('fs'),{spawn}=require('child_process');for(const d of ['ver','data14'])fs.rmSync(d,{recursive:true,force:true});fs.cpSync(__dirname+'/..','ver',{recursive:true});
const {open,phone,hello}=require('./browser.js'),B='http://localhost:3106';let bad=0,srv;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL ver',m)};
const cur=/const VER='([^']+)'/.exec(fs.readFileSync('app/public/app.js','utf8'))[1];
const up=async v=>{if(srv){srv.kill();await new Promise(r=>srv.on('exit',r))}const f='ver/public/app.js';fs.writeFileSync(f,fs.readFileSync('app/public/app.js','utf8').replace(`const VER='${cur}'`,`const VER='${v}'`));srv=spawn('node',['--no-warnings','ver/server.js'],{env:{...process.env,PORT:3106,DATA_DIR:'data14'},stdio:'ignore'});await new Promise(r=>setTimeout(r,700))};
const die=c=>{srv&&srv.kill();process.exit(c)};setTimeout(()=>{console.log('STOP ver time');die(1)},95000).unref();
const ver=(p,v,ms=9000)=>p.waitForFunction(v=>document.querySelector('.ver').textContent.endsWith(v),v,{timeout:ms}).then(()=>true,()=>false);
const ctl=p=>p.waitForFunction(()=>navigator.serviceWorker.controller),cards=p=>p.waitForSelector('#trays.on',{state:'attached',timeout:20000});
(async()=>{await up('9.1');const b=await open(),[m,s,a,q]=await Promise.all(['M','S','O','Q'].map(n=>phone(b,n)));require('./rig.js').goOn(s);
await Promise.all([m,s,a,q].map(p=>p.goto(B)));for(const p of [m,s,a,q]){await hello(p,'Ali');await ctl(p)}ok(await ver(m,'9.1'),'number in the menu: '+await m.textContent('#acct .ver'));await m.screenshot({path:'/tmp/ver.png'});
await s.click('#solo');await cards(s);const id=()=>s.evaluate(()=>JSON.stringify(JSON.parse(localStorage['ramji-solo']).r.D.got[0])),h=await id();
await a.click('#create').then(()=>a.click('#mk'));await a.waitForFunction(()=>document.getElementById('link').textContent);await q.goto(B+'/t/'+(await a.textContent('#link')).split('/t/')[1]);await a.waitForFunction(()=>/2 of 3/.test(document.getElementById('count').textContent));await a.click('[data-pc]');await a.waitForSelector('body.play');await a.waitForTimeout(500);
await up('9.2');let loads=0;m.on('load',()=>loads++);await m.reload();ok(await ver(m,'9.2'),'menu: one reload brings the new version');await m.waitForFunction(()=>/Updated to version 9.2/.test(document.getElementById('note').textContent),null,{timeout:4000}).then(()=>ok(1,'told so'),()=>ok(0,'told so'));await m.waitForTimeout(2500);ok(loads<=2,'no reload loop: '+loads);
await a.reload();ok(await ver(a,'9.2'),'friends table: one reload');await a.waitForSelector('body.play',{timeout:9000});ok(1,'still at the friends table');
await s.reload();if(await s.isVisible('#menu'))await s.click('#solo').catch(()=>{});ok(await ver(s,'9.2'),'computer game: one reload');
await s.waitForTimeout(1500);if(await s.isVisible('#menu'))await s.click('#solo');await cards(s);ok(await id()===h,'same hand kept');
await s.waitForTimeout(15500);await up('9.3');await s.evaluate(()=>navigator.serviceWorker.getRegistration().then(r=>r.update()));await s.waitForFunction(()=>/new version is ready/.test((document.getElementById('toast')||{}).textContent),null,{timeout:9000}).then(()=>ok(1,'in the middle of a game: only told'),()=>ok(0,'told in game'));ok(await s.evaluate(()=>document.querySelector('.ver').textContent.endsWith('9.2'))&&await s.isVisible('#neg'),'game not interrupted');
await s.click('#open');await s.click('#quit');ok(await ver(s,'9.3'),'after the game: new version');
console.log('ver errors',[m,s,a,q].flatMap(p=>p.errs),'bad',bad);await b.close();die(bad?1:0)})().catch(e=>{console.log('STOP ver',e.message.slice(0,300));die(1)});
