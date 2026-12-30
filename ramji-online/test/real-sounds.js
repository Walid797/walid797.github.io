// real recorded sounds: every part has its own, exact rhythm on a busy phone, old sounds if the files do not arrive. node t46.js
const {B,open,phone,arrange}=require('./browser.js'),{rig,load}=require('./rig.js'),fs=require('fs');let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL snd',m)};
setTimeout(()=>{console.log('STOP snd time');process.exit(1)},98000).unref();
(async()=>{const b=await open();
const src=fs.readFileSync(__dirname+'/../public/app.js','utf8'),used=new Set([...src.matchAll(/sfx\((?:q<0\?|b>a\?|!WATCH[^?]*\?)?'([a-z]+)'(?::'([a-z]+)')?/g)].flatMap(m=>[m[1],m[2]].filter(Boolean)));
const init=p=>p.evaluate(()=>{window.LOG=[];const o=RamjiSfx.play;RamjiSfx.play=(c,out,n,t,k)=>{const r=o(c,out,n,t,k);LOG.push([n,t,r,k]);return r}});
const p=await phone(b,'snd');await load(p,B,rig('hammer',{tot:[85,20,30]}),'fa');await init(p);
const names=await p.evaluate(()=>RamjiSfx.names);ok([...used].every(n=>names.includes(n)),'every sound of the game has a recording: '+used.size+' '+[...used].filter(n=>!names.includes(n)));ok(names.every(n=>used.has(n)),'no unused recording '+names.filter(n=>!used.has(n)));
await p.evaluate(()=>{setInterval(()=>{if(document.body.classList.contains('moving')){const t=performance.now();while(performance.now()-t<180);}},600)});
await p.click('#solo');await p.waitForFunction(()=>RamjiSfx.ready(),null,{timeout:15000}).then(()=>ok(1,'both files decoded'),()=>ok(0,'both files decoded'));
await p.waitForSelector('#trays.on',{state:'attached',timeout:25000});let L=await p.evaluate(()=>LOG);const d=L.filter(x=>x[0]==='deal').map(x=>x[1]),g=d.slice(1).map((t,i)=>Math.round((t-d[i])*1000)).slice(9);
ok(d.length>=45,'one sound per card: '+d.length);const odd=g.filter(x=>Math.abs(x-82)>14).length;ok(odd<=2,'even rhythm while the phone is busy: '+Math.min(...g)+'..'+Math.max(...g)+' ms, uneven '+odd);
await p.waitForTimeout(300);await arrange(p);await p.waitForTimeout(400);await p.click('#go');await p.waitForFunction(()=>/چکش/.test(document.getElementById('go').textContent),null,{timeout:50000});await p.waitForFunction(()=>LOG.some(x=>x[0]==='count'),null,{timeout:12000}).catch(()=>{});
L=await p.evaluate(()=>LOG);const seq=[];for(const x of L)if(seq[seq.length-1]!==x[0])seq.push(x[0]);console.log(seq.join(' > '));ok(L.slice(5).every(x=>x[2]==='rec'),'only recordings after loading');
for(const n of ['cut','riffle','gather','flip','owner','deal','place','valid','ready','win','hammer','cheer','count'])ok(L.some(x=>x[0]===n),'heard: '+n);ok(JSON.stringify(L.filter(x=>x[0]==='win').map(x=>x[3]))==='[0,1,2,3,4]','every hand win is heard once');
// loudness, clipping and difference of all sounds
const M=await p.evaluate(async()=>{const o=[];for(const n of RamjiSfx.names){const c=new OfflineAudioContext(1,48000*4,48000);const g=RamjiSfx.out(c);const r=RamjiSfx.play(c,g,n,.01,0);const x=(await c.startRendering()).getChannelData(0);let pk=0,m=0;for(let i=0;i+2400<x.length;i+=1200){let s=0;for(let j=i;j<i+2400;j++){s+=x[j]*x[j];pk=Math.max(pk,Math.abs(x[j]))}m=Math.max(m,s/2400)}o.push([n,r,+pk.toFixed(2),Math.round(10*Math.log10(m+1e-9))])}return o});
console.log(M.map(x=>`${x[0]} ${x[3]}dB pk${x[2]}`).join(' | '));ok(M.every(x=>x[1]==='rec'&&x[2]<.95&&x[3]>-32&&x[3]<-6),'all audible, none too loud, none distorted');ok(!p.errs.length,'no page errors '+p.errs);
// no internet: recordings come from the phone itself
{const z=await phone(b,'snd3');await z.goto(B);await z.evaluate(()=>navigator.serviceWorker.ready);for(let i=0;i<40&&!await z.evaluate(async()=>{const c=await caches.open('ramji-art-1');return !!(await c.match('/i/snd-a4.flac')&&await c.match('/i/snd-b3.mp3'))});i++)await z.waitForTimeout(500);await z.context().setOffline(true);await z.reload();ok(await z.evaluate(async()=>{const c=new OfflineAudioContext(1,48000,48000);await RamjiSfx.load(c);return RamjiSfx.ready()}),'without internet: recordings are on the phone');await z.context().close()}
// files do not arrive: old sounds, no error
const q=await phone(b,'snd2',{serviceWorkers:'block'});await q.route(/snd-[ab][34]/,r=>r.abort());await load(q,B,rig('build'),'fa');await init(q);await q.click('#solo');await q.waitForSelector('#trays.on',{state:'attached',timeout:15000});await q.waitForTimeout(400);await q.click('#sortb');await q.waitForTimeout(200);const K=await q.evaluate(()=>LOG);ok(K.length&&K.every(x=>x[2]==='made'),'without the files: made sounds, '+K.length);
console.log(bad?'FAIL':'sounds all ok');await b.close();process.exit(bad?1:0)})().catch(e=>{console.log('STOP snd',e.message.slice(0,300));process.exit(1)});
