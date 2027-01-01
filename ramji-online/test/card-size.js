// card size setting: two rows as always, or three rows with large cards. node t61.js fa|en
const L=process.argv[2]||'fa',{open,phone}=require('./browser.js');let bad=0;const ok=(c,m)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL size',m)};
setTimeout(()=>{console.log('STOP size time');process.exit(1)},95000).unref();const zz=ms=>new Promise(r=>setTimeout(r,ms));
// the order on screen and the place where each card shows (its upper left part)
const spots=p=>p.evaluate(()=>{const k=document.getElementById('stage').getBoundingClientRect().width/412;return [...document.querySelectorAll('.c.mine')].map(e=>{const r=e.getBoundingClientRect(),m=new DOMMatrix(getComputedStyle(e).transform);return {i:[...document.querySelectorAll('.c')].indexOf(e),z:+getComputedStyle(e).zIndex,w:58*Math.hypot(m.a,m.b)*k,x:r.x+r.width/2,y:r.y+r.height/2,l:r.left,r:r.right}}).sort((a,b)=>a.z-b.z)});
const rows=l=>{const o=[];for(const c of l){const q=o.find(r=>Math.abs(r[0].y-c.y)<26);q?q.push(c):o.push([c])}return o.map(r=>r.length).join()};
(async()=>{const b=await open();for(const [w,h] of [[412,800],[360,740]]){
 const p=await phone(b,'size'+w,{viewport:{width:w,height:h},deviceScaleFactor:1});await p.addInitScript(l=>localStorage.setItem('ramji-lang',JSON.stringify(l)),L);await p.goto(process.env.B||'http://localhost:3100');await p.click('#gbtn');
 const game=async()=>{for(let n=0;n<5;n++){await p.evaluate(()=>{localStorage.removeItem('ramji-solo')});await p.click('#solo');const r=await p.waitForSelector('#trays.on',{state:'attached',timeout:30000}).catch(()=>0);if(r){await zz(700);return}await p.reload()}};
 const me=async()=>{await p.reload();await p.waitForSelector('#menu:not([hidden])');await p.click('#toacc')};
 await me();ok(await p.getAttribute('#csz [data-z="0"]','aria-pressed')==='true','small at first');await p.locator('#csz').scrollIntoViewIfNeeded();await zz(300);await p.screenshot({path:`/tmp/size-${L}-${w}-me.png`});
 const wide=await p.evaluate(()=>[...document.querySelectorAll('.box.rows *')].filter(e=>e.getBoundingClientRect().right>innerWidth+1||e.scrollWidth>e.clientWidth+2&&!e.children.length&&getComputedStyle(e).display!=='inline').map(e=>e.textContent));ok(!wide.length,'settings fit '+wide);
 await p.click('#nav [data-go=menu]');await game();let l=await spots(p);ok(/^9,[89]$/.test(rows(l)),'small: '+rows(l));const small=l[0].w;
 await me();await p.click('#csz [data-z="1"]');ok(await p.getAttribute('#csz [data-z="1"]','aria-pressed')==='true','large chosen');await me();ok(await p.getAttribute('#csz [data-z="1"]','aria-pressed')==='true','large stays after reload');
 await p.click('#nav [data-go=menu]');await game();l=await spots(p);ok(/^6,6,[56]$/.test(rows(l)),'large: '+rows(l));ok(l[0].w/small>1.25,'cards '+(l[0].w/small).toFixed(2)+' times as wide');ok(l.every(c=>c.l>-1&&c.r<w+1),'inside the screen');await p.screenshot({path:`/tmp/size-${L}-${w}.png`});
 // a tap on the visible corner of every card takes exactly that card
 const k=Math.min(w/412,h/800);let miss=0;for(const c of l){await p.touchscreen.tap(c.x-24*k,c.y-36*k);await zz(330);const n=(await spots(p)).find(x=>x.i===c.i);if(!(n.w<c.w*.7))miss++;else{await p.touchscreen.tap(n.x,n.y);await zz(330)}}ok(!miss,miss+' cards missed of '+l.length);
 ok(!p.errs.length,'no page errors');await p.close()}
 console.log(bad?'FAIL':'size all ok');process.exit(bad?1:0)})().catch(e=>{console.log('STOP size',e.stack.slice(0,500));process.exit(1)});
