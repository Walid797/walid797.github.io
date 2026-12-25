// tables with 3 long-polling people each; stops at the first errors. node load.js base "2,5,10"
const B=process.argv[2],steps=process.argv[3].split(',').map(Number);
const J=(p,o,t)=>fetch(B+p,{method:o?'POST':'GET',headers:{'content-type':'application/json',...(t?{authorization:'Bearer '+t}:{})},body:o?JSON.stringify(o):undefined}).then(async r=>{if(!r.ok)throw Error('HTTP '+r.status+' '+p.slice(0,9));return r.json()});
const pc=(l,q)=>l.sort((a,b)=>a-b)[Math.floor(l.length*q)];
(async()=>{let polls=0,stop=false,errs=[],tabs=[];
 for(const want of steps){
  while(tabs.length<want){const a=await J('/g/create',{name:'t'}),b=await J('/g/join',{c:a.c,name:'u'});const T={c:a.c,p:[a.t,b.t],seen:0,at:0,del:[]};tabs.push(T);
   [a.t,b.t,b.t].forEach((t,n)=>(async()=>{let k='',m=0;while(!stop){try{const v=await J(`/g/s?c=${T.c}&k=${k}&m=${m}`,null,t);k=v.k;if(v.ev)for(const e of v.ev){m=Math.max(m,e.i);if(n===1&&e.x===T.want){T.del.push(Date.now()-T.at)}}polls++;await new Promise(r=>setTimeout(r,v.w))}catch(e){errs.push(String(e.message));await new Promise(r=>setTimeout(r,1000))}}})())}
  await new Promise(r=>setTimeout(r,1500));tabs.forEach(T=>T.del=[]);const lat=[];const t0=Date.now();
  while(Date.now()-t0<9000){await Promise.all(tabs.map(async T=>{const s=Date.now();T.want='x'+s;T.at=s;try{await J('/g/act',{c:T.c,k:'msg',d:{x:T.want}},T.p[0]);lat.push(Date.now()-s)}catch(e){errs.push(String(e.message))}}));await new Promise(r=>setTimeout(r,2000))}
  const h0=Date.now(),h=await J('/g/health'),del=tabs.flatMap(T=>T.del);
  console.log(`${want} tables, ${want*3} players: action p50 ${pc(lat,.5)} p95 ${pc(lat,.95)} ms | friend sees it p50 ${pc(del,.5)} p95 ${pc(del,.95)} ms | ${polls} polls | mem ${h.mb}MB pid ${h.pid} | errors ${errs.length} ${[...new Set(errs)].join()}`);
  if(errs.length>2)break;
 }stop=true;setTimeout(()=>process.exit(),300)})();
