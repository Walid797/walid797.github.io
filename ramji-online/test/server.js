// full online flow against a base URL: node srvtest.js [base]
const B=process.argv[2]||'http://127.0.0.1:3100',R=require('../public/engine.js');
const J=(p,o,t)=>fetch(B+p,{method:o?'POST':'GET',headers:{'content-type':'application/json',...(t?{authorization:'Bearer '+t}:{})},body:o?JSON.stringify(o):undefined}).then(async r=>({s:r.status,...await r.json()}));
const ok=(c,m)=>{console.log(c?'ok  ':'FAIL',m);if(!c)process.exitCode=1};
(async()=>{
 console.log(await J('/g/health'));
 const a=await J('/g/create',{name:'Ali<b>'}),c=a.c;ok(a.s===200&&a.t.length===43,'create');
 const P=async(t,k='',x='')=>{if(k)await new Promise(r=>setTimeout(r,500));return J(`/g/s?c=${c}&k=${k}${x}`,null,t)},act=(t,k,d)=>J('/g/act',{c,k,d},t);
 let v=await P(a.t);ok(v.seats[0].name==='Alib'&&v.phase==='lobby','state, name cleaned');
 const b=await J('/g/join',{c,name:'بهرام'});v=await P(a.t,v.k);ok(v.seats[1]&&v.seats[1].name==='بهرام','join seen after '+'one poll');
 ok((await act(b.t,'bot',{i:2})).ok,'add computer');const d=await J('/g/join',{c,name:'x'});ok(d.s===409&&d.e==='full','4th refused');
 ok((await J(`/g/s?c=${c}`,null,'A'.repeat(43))).s===403,'stranger refused');
 for(let i=0;i<90&&v.phase==='lobby';i++){const n=await P(a.t,v.k);if(!n.same)v=n}ok(v.phase!=='lobby','started by itself');
 if(v.phase==='rest')return console.log('four 4s round; run again');
 ok(v.r.got.length===17&&!JSON.stringify(v).includes('tok')&&!v.res,'only own cards');
 const vb=await P(b.t);const hand=x=>R.arrange([...x.r.got,...(x.r.owner===x.you?[x.r.field]:[])]);
 ok((await act(a.t,'ready',{rid:v.rid,h:hand(v)})).ok,'A ready');ok((await act(b.t,'minus',{rid:v.rid})).e==='locked','minus closed');ok((await act(b.t,'ready',{rid:v.rid,h:hand(vb)})).ok,'B ready');
 for(let i=0;i<90&&v.phase!=='rest';i++){const n=await P(a.t,v.k);if(!n.same)v=n}ok(v.phase==='rest'&&v.tot.reduce((x,y)=>x+y)>=15,'result '+v.tot);
 ok((await act(a.t,'msg',{x:'سلام <script>'})).ok,'chat');ok((await act(a.t,'emo',{x:'👏',to:1})).ok,'emoji');v=await P(b.t);ok(v.ev.length===2&&v.ev[0].x==='سلام script','events');
 await act(a.t,'next',{rid:v.rid});await act(b.t,'next',{rid:v.rid});const r0=v.rid;for(let i=0;i<90&&v.rid===r0;i++){const n=await P(a.t,v.k);if(!n.same)v=n}ok(v.rid===r0+1,'next round');
 ok((await act(b.t,'leave')).ok,'leave');v=await P(a.t);ok(v.seats[1].bot,'computer replaces who left');ok((await P(b.t)).s===403,'left player out');
 })();
