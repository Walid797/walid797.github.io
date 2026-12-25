// the host's robot check appears in the middle of a table, and when opening an invitation
const {open,phone,hello}=require('./browser.js');const B='http://localhost:3100',ok=(c,m)=>console.log(c?'ok  ':'FAIL gate',m);
(async()=>{const b=await open(),p=await phone(b,'A'),q=await phone(b,'B');let gate=false,seen=0;
const wall=async c=>c.route('**/g/**',r=>{if(!gate)return r.continue();if(r.request().url().endsWith('/g/ok'))seen++;return r.fulfill({status:403,contentType:'text/html',body:'<h1 id=chk>Verifying</h1>'})});await wall(p.context());await wall(q.context());
await p.goto(B);await hello(p,'A');await p.click('#create').then(()=>p.click('#mk'));await p.waitForFunction(()=>document.getElementById('link').textContent);const l=B+'/t/'+(await p.textContent('#link')).split('/t/')[1];await p.evaluate(()=>navigator.serviceWorker.ready);
gate=true;await p.waitForSelector('#chk',{timeout:9000});ok(1,'check page shown, not hidden by the offline copy');
await q.goto(l);await hello(q,'B');await q.waitForSelector('#chk',{timeout:9000});ok(1,'check on invitation');gate=false;
await p.goto(B+'/g/ok');await p.waitForSelector('#lobby:not([hidden])',{timeout:6000});ok(1,'A is back at the table');await q.goto(B+'/g/ok');await q.waitForSelector('#lobby:not([hidden])',{timeout:6000});await p.waitForFunction(()=>/2 of 3/.test(document.getElementById('count').textContent),null,{timeout:6000});ok(1,'B still got the seat');console.log(p.errs,q.errs);await b.close()})().catch(e=>{console.log('STOP gate',e.message.slice(0,300));process.exit(1)});
