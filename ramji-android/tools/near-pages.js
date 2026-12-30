// real pages of the site in the game without internet, at one table with the app; driven line by line by NearTest. Needs Playwright.
const rl=require('readline'),{chromium}=require('playwright'),BASE=process.argv[2],P={};let B;
const go={
 async open(n){B=B||await chromium.launch({args:['--use-fake-device-for-media-stream','--use-fake-ui-for-media-stream']});const c=await B.newContext({viewport:{width:390,height:780},hasTouch:true,isMobile:true,permissions:['camera']});c.setDefaultTimeout(15000);const p=P[n]=await c.newPage();p.on('pageerror',e=>console.log('page error',e.message));await p.addInitScript(n=>{localStorage.setItem('ramji-lang','"en"');localStorage.setItem('ramji-gn',JSON.stringify(n))},n);await p.goto(BASE);await p.click('#gbtn');await p.waitForSelector('#menu:not([hidden])');await p.click('#near')},
 async host(n){const p=P[n];await p.locator('#pair .b1.gold').click();await p.waitForSelector('#pair .qr');return p.evaluate(()=>NEAR.code)},
 async more(n){const p=P[n];await p.click('#nadd');await p.waitForSelector('#pair .qr');return p.evaluate(()=>NEAR.code)},
 async accept(n,c){const p=P[n];await p.locator('#pair .b1.gold').click();await p.waitForSelector('#pair video');return String(await p.evaluate(c=>NEAR.read(c),c))},
 async guest(n,c){const p=P[n];if(!await p.isVisible('#pair'))await p.click('#near');await p.locator('#pair .b1.teal').last().click();await p.waitForSelector('#pair video');await p.evaluate(c=>NEAR.read(c),c);await p.waitForSelector('#pair .qr');return p.evaluate(()=>NEAR.code)},
 async state(n){return JSON.stringify(await P[n].evaluate(()=>({pair:!document.getElementById('pair').hidden,title:document.querySelector('#pair h1')?.textContent,net:document.getElementById('net').hidden?'':document.getElementById('net').firstChild.textContent,note:document.getElementById('note')?.textContent,menu:!document.getElementById('menu').hidden,play:document.body.classList.contains('play'),phase:typeof S==='undefined'||!S?'':S.phase,rid:typeof S==='undefined'||!S?0:S.rid,tot:typeof S==='undefined'||!S?[]:S.tot,seats:typeof S==='undefined'||!S?[]:S.seats.map(s=>s&&(s.name||'#'+s.bot)),got:typeof S==='undefined'||!S||!S.r?[]:S.r.got,said:[...document.querySelectorAll('#msgs span')].map(e=>e.textContent),pics:typeof S==='undefined'||!S?[]:S.seats.map(s=>s?(s.pic||'').length:0)})))},
 async say(n,...x){return String(await P[n].evaluate(x=>src.act('msg',{x}),x.join(' ')))},
 async ready(n){return String(await P[n].evaluate(()=>{const all=S.r.owner===S.you?[...S.r.got,S.r.field]:S.r.got;return src.act('ready',{rid:S.rid,h:R.arrange(all)})}))},
 async next(n){return String(await P[n].evaluate(()=>src.act('next',{rid:S.rid})))},
 async drop(n){await P[n].evaluate(()=>window.nearTest.drop())},
 async quit(n){await P[n].evaluate(()=>leave())},
 async bye(){if(B)await B.close();process.exit(0)}};
rl.createInterface({input:process.stdin}).on('line',async l=>{const [c,...a]=l.trim().split(' ');try{console.log('= '+(await go[c](...a)||''))}catch(e){console.log('! '+e.message.replace(/\n/g,' ').slice(0,300))}}).on('close',()=>process.exit(0));
