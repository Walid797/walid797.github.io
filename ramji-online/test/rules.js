const R=require('../public/engine.js');let n=0,bad=0,ck=(c,m)=>{n++;if(!c){bad++;console.log('FAIL',m)}};
const C=(s,v)=>s*13+v-2;
let fours=0,ham=0,neg=0,wins=0,leaks=0,rounds=0,games=0;
for(let k=0;k<300;k++){const r=R.room();let now=1e6;R.sit(r,0,{name:'a'});R.sit(r,1,{name:'b'});if(k%2)R.sit(r,2,{name:'c'});else R.addBot(r,2,now);R.seated(r,now);now+=3000;R.advance(r,now);
 for(let m=0;m<25;m++){rounds++;const D=r.D;ck(D.all.flat().length===52&&new Set(D.all.flat()).size===52&&D.got.every(g=>g.length===17),'deal');ck(D.got[D.owner].includes(D.key),'owner');
  const before=r.tot.map((x,i)=>r.res?x-r.res.s[i]:x),g0=r.g,dl=r.dealer;
  if(r.phase==='build'){
   for(let i=0;i<3;i++){const v=JSON.stringify(R.view(r,i,now));const o=JSON.parse(v);if(o.res||o.r.got.length!==17||(o.r.four))leaks++;const others=[0,1,2].filter(x=>x!==i);ck(!('D' in o)&&!v.includes('"all"')&&!v.includes('tok'),'leak')}
   if(Math.random()<.12){neg++;const w=R.minus(r.negs[0]);ck(R.act(r,0,'minus',{rid:r.rid},now)==='','minus');ck(r.tot[0]===before[0]-w&&r.tot[1]===before[1]&&r.dealer===dl,'minus score')}
   else{ck(R.act(r,0,'ready',{rid:r.rid,h:[]},now)==='few','few');ck(R.act(r,0,'ready',{rid:r.rid,h:[D.all[1].slice(0,3)]},now)==='bad','foreign card');
    ck(R.act(r,0,'ready',{rid:r.rid,h:R.arrange(D.all[0]).reverse()},now)==='','ready');ck(R.act(r,1,'minus',{rid:r.rid},now)==='locked','lock');ck(R.act(r,0,'ready',{rid:r.rid,h:[]},now)==='done','twice');
    const v1=R.view(r,1,now);ck(v1.ready[0]>=3&&!v1.res&&!JSON.stringify({...v1,log:0}).includes('"h":'),'ready leak');
    if(Math.random()<.2){now=r.buildEnd+R.GRACE+1;R.advance(r,now)}else{R.act(r,1,'ready',{rid:r.rid,h:R.arrange(D.all[1])},now);if(!r.seats[2].bot)R.act(r,2,'ready',{rid:r.rid,h:R.arrange(D.all[2])},now);now+=9000;R.advance(r,now)}
    ck(r.phase==='rest','rest');const s=r.res.s;if(r.res.k==='hammer'){ham++;ck(s[r.res.p]===20&&s.reduce((a,b)=>a+b)===20,'hammer')}else ck(s.reduce((a,b)=>a+b)===15,'15 total');
    ck(r.dealer===r.res.w[4],'dealer=hand5 winner')}
  }else{fours++;ck(r.res.k==='four'&&r.res.s[r.res.p]===15&&r.dealer===dl,'four')}
  ck(r.tot.every((x,i)=>x===before[i]+r.res.s[i]),'sum');if(r.res.over){wins++;ck(Math.max(...r.tot)>=100,'over')}else ck(Math.max(...r.tot)<100,'not over');
  const ov=r.res.over,rid0=r.rid;if(m%5===0){now=r.restEnd+1;const id=r.rid;R.advance(r,now);ck(r.rid===id,'nobody ready: waits')}{for(let i=0;i<3;i++)R.act(r,i,'next',{rid:r.rid},now);if(r.rid===rid0){now=Math.max(now,...r.bot)+1;R.advance(r,now)}}
  ck(r.g===g0+(ov?1:0),'new game');if(ov){games++;ck(r.log.length<=1,'log reset')}
 }}
// time limits between rounds, lost players, everybody away
{const mk=()=>{const r=R.room();let t=1e6;['a','b','c'].forEach((n,i)=>R.sit(r,i,{name:n,tok:n}));R.seated(r,t);R.advance(r,t+=3000);while(r.phase!=='build'){[0,1,2].forEach(i=>R.act(r,i,'next',{rid:r.rid},t));R.advance(r,t)}return [r,t]};
 let [r,t]=mk();R.act(r,0,'minus',{rid:r.rid},t);const e=r.restEnd,id=r.rid;R.advance(r,e+R.LAST*9);ck(r.seats.every(s=>!s.bot)&&r.rid===id,'nobody ready, nobody out');R.act(r,0,'next',{rid:id},e-5000);ck(R.view(r,1,e).kick===e+R.LAST&&R.due(r)===e+R.LAST,'kick time');R.advance(r,e+R.LAST-1);ck(!r.seats[1].bot,'last minute');R.act(r,1,'next',{rid:id},e+30000);R.advance(r,e+R.LAST);ck(!r.seats[1].bot&&r.seats[2].bot&&!r.seats[2].tok&&r.outs[0]==='c','only the late one is out');R.advance(r,e+R.LAST+2000);ck(r.rid===id+1,'game goes on');
 [r,t]=mk();ck(R.watch(r,[1,0,1],t)&&r.gone[1]===t&&!R.watch(r,[1,0,1],t+R.KICK-1),'ring starts');ck(R.view(r,0,t).gone[1]===t+R.KICK,'ring sent');ck(R.watch(r,[1,1,1],t+9000)&&!r.gone[1],'came back in time');R.watch(r,[1,0,1],t+20000);ck(R.watch(r,[1,0,1],t+20000+R.KICK)&&r.seats[1].bot&&r.outs[0]==='b','out after 2 minutes');
 [r,t]=mk();R.watch(r,[1,0,0],t);R.wake(r,t+9e6);ck(!R.watch(r,[1,1,1],t+9e6)&&!r.seats[1].bot,'power cut: clocks start again');
 [r,t]=mk();R.act(r,1,'sub',{i:2},t,[1,1,0]);R.watch(r,[1,1,0],t);R.watch(r,[1,1,0],t+9e6);ck(r.seats[2].tok==='c','covered player keeps the seat');
 [r,t]=mk();R.act(r,1,'leave',{},t);R.act(r,2,'leave',{},t);R.act(r,0,'minus',{rid:r.rid},t);const i2=r.rid;R.advance(r,r.restEnd+1);ck(r.rid===i2+1&&!r.seats[0].bot,'alone with computers: next round after 2 minutes');}
// tie: last played wins; nobody: last in order
ck(R.winner([500,500,100],[0,1,2])===1&&R.winner([-1,-1,-1],[1,2,0])===0&&R.winner([-1,7,-1],[0,1,2])===1,'ties');
console.log({checks:n,bad,rounds,fours:(fours/rounds*100).toFixed(1)+'%',hammers:ham,minus:neg,finishedGames:wins,leaks});
