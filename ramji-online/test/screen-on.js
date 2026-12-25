// the screen stays on at the table only
const {B,open,phone,hello}=require('./browser.js');let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL lamp',m)};
(async()=>{const b=await open(),p=await phone(b,'A');await p.addInitScript(()=>{let d=0,h=false;const n=Date.now;Date.now=()=>n()+d;window.skip=x=>d+=x;Object.defineProperty(document,'hidden',{get:()=>h});window.on=0;window.locks=[];
const real=navigator.wakeLock&&navigator.wakeLock.request.bind(navigator.wakeLock);window.real=async()=>{try{const l=await real('screen');await l.release();return 'works'}catch(e){return e.name}};
Object.defineProperty(navigator,'wakeLock',{value:{request:async()=>{on++;const l=new EventTarget();l.release=async()=>{if(!l.x){l.x=1;on--;l.dispatchEvent(new Event('release'))}};locks.push(l);return l}}});window.see=v=>{h=!v;if(h)locks.forEach(l=>l.release());document.dispatchEvent(new Event('visibilitychange'))}});
const on=()=>p.evaluate(()=>window.on);await p.goto(B);await hello(p,'Ali');await p.waitForTimeout(3300);ok(await on()===0,'menu: phone timer works');console.log('browser itself:',await p.evaluate(()=>real()));
await p.click('#solo');await p.waitForSelector('body.play');await p.waitForTimeout(3300);ok(await on()===1,'at the table: screen stays on, one lock');
await p.evaluate(()=>see(false));ok(await on()===0,'other app: off');await p.evaluate(()=>see(true));await p.waitForTimeout(200);ok(await on()===1,'back: on again');
await p.evaluate(()=>skip(601000));await p.waitForTimeout(3300);ok(await on()===0,'10 minutes untouched: phone timer works');await p.touchscreen.tap(200,250);await p.waitForTimeout(200);ok(await on()===1,'one touch: on again');
await p.click('#open');await p.click('#quit');await p.waitForSelector('#menu:not([hidden])');await p.waitForTimeout(3300);ok(await on()===0,'left the table: phone timer works');
console.log('lamp errors',p.errs,'bad',bad);await b.close();process.exit(bad?1:0)})().catch(e=>{console.log('STOP lamp',e.message.slice(0,300));process.exit(1)});
