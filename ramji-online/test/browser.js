// browser helpers
const {chromium}=require('playwright');const B=process.env.B||'http://localhost:3100';
exports.B=B;exports.open=async(opt={})=>{const b=await chromium.launch({...(process.env.B?{proxy:{server:process.env.HTTPS_PROXY}}:{}),args:['--use-fake-device-for-media-stream','--use-fake-ui-for-media-stream']});return b};
exports.phone=async(b,name,o={})=>{const c=await b.newContext({viewport:{width:390,height:780},hasTouch:true,isMobile:true,permissions:['clipboard-write','microphone'],...o});c.setDefaultTimeout(+process.env.T||9000);const p=await c.newPage();p.errs=[];p.on('pageerror',e=>{p.errs.push(e.message);console.log(name,'ERR',e.message,(e.stack||'').split('\n')[1])});p.on('console',m=>{if(m.type()==='error')console.log(name,'console',m.text().slice(0,160))});return p};
exports.hello=async(p,n)=>{await p.evaluate(n=>localStorage.setItem('ramji-gn',JSON.stringify(n)),n);await p.click('#gbtn')};
// place a legal arrangement by tapping: engine picks best hands from what is visible to this player
exports.arrange=async p=>{const ids=await p.evaluate(()=>{const l=[...document.querySelectorAll('.c')].map((e,i)=>e.classList.contains('mine')?i:-1).filter(i=>i>=0);return Ramji.arrange(l).slice(0,5)});
 for(const h of ids)for(const c of h){const b=await p.evaluate(i=>{const r=document.querySelectorAll('.c')[i].getBoundingClientRect();return [r.x+r.width/2,r.y+r.height/2]},c);await p.touchscreen.tap(...b);await p.waitForTimeout(25)}return ids.length};
