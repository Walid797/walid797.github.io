/* مغز مربی: بهترین چیدمان پنج دست. فقط کارت‌های خود بازیکن و ورق زمین را می‌داند، هرگز کارت حریف را. */
(function(root,make){if(typeof module==='object'&&module.exports)module.exports=make(require('./engine.js'));else root.Coach=make(root.Ramji)})(this,function(R){
'use strict';

/* همه سه‌تایی‌های معتبر، از قوی به ضعیف */
function triples(cards){
  const T=[];
  for(let i=0;i<cards.length;i++)for(let j=i+1;j<cards.length;j++)for(let k=j+1;k<cards.length;k++){
    const h=[cards[i],cards[j],cards[k]],p=R.power(h); if(p)T.push({p,h,m:1<<i|1<<j|1<<k});
  }
  return T.sort((a,b)=>b.p-a.p);
}

/* دست‌های احتمالی دو حریف. known: ورق زمین اگر دست حریف است {seat,card}. */
function sampler(my,known,style,rnd){
  const pool=[];
  for(let c=0;c<52;c++)if(!my.includes(c)&&!(known&&known.card===c))pool.push(c);
  const build=style==='pro'?R.arrange2:R.arrange;
  return function(){
    for(let i=pool.length-1;i>0;i--){const j=Math.floor(rnd()*(i+1));[pool[i],pool[j]]=[pool[j],pool[i]]}
    let at=0; const o=[1,2].map(seat=>{const extra=known&&known.seat===seat,n=17,g=pool.slice(at,at+=n);if(extra)g.push(known.card);return build(g)});
    return o;
  };
}

/* شانس بردن هر نوبت با هر قدرت، از روی نمونه‌ها */
function table(samples){
  return [0,1,2,3,4].map(n=>{
    const best=samples.map(o=>Math.max(o[0][n]?R.power(o[0][n]):-1,o[1][n]?R.power(o[1][n]):-1)).sort((a,b)=>a-b);
    const memo=new Map();
    return p=>{let v=memo.get(p); if(v===undefined){
      let lo=0,hi=best.length; while(lo<hi){const m=lo+hi>>1; if(best[m]<p)lo=m+1;else hi=m}
      let lo2=lo,hi2=best.length; while(lo2<hi2){const m=lo2+hi2>>1; if(best[m]<=p)lo2=m+1;else hi2=m}
      v=(lo+(lo2-lo)/2)/best.length; memo.set(p,v)} return v};
  });
}

/* جستجوی کامل با هرس: چون سه‌تایی‌ها به ترتیب قدرت برداشته می‌شوند، kامین انتخاب همان دست kام است */
function search(T,W,keep=250,budget=3e6){
  const heap=[]; let floor=-1, nodes=0;
  const push=(v,l)=>{
    if(heap.length<keep){heap.push({v,l:l.slice()});let i=heap.length-1;while(i){const q=i-1>>1;if(heap[q].v<=heap[i].v)break;[heap[q],heap[i]]=[heap[i],heap[q]];i=q}}
    else if(v>heap[0].v){heap[0]={v,l:l.slice()};let i=0;for(;;){let a=2*i+1,b=a+1,s=i;if(a<keep&&heap[a].v<heap[s].v)s=a;if(b<keep&&heap[b].v<heap[s].v)s=b;if(s===i)break;[heap[s],heap[i]]=[heap[i],heap[s]];i=s}}
    if(heap.length===keep)floor=heap[0].v;
  };
  const chosen=[];
  (function go(start,mask,v,n,prod){
    if(n===5)return;
    for(let i=start;i<T.length;i++){
      if(nodes>budget)return;
      const t=T[i]; if(t.m&mask)continue;
      let bound=v; for(let k=n;k<5;k++)bound+=(k+1)*W[k](t.p); bound+=5*prod;
      if(bound<=floor)break; /* سه‌تایی‌های بعدی ضعیف‌ترند */
      nodes++;
      const w=W[n](t.p), nv=v+(n+1)*w, np=prod*w;
      chosen.push(t);
      push(nv+(n===4?5*np:0),chosen);
      go(i+1,mask|t.m,nv,n+1,np);
      chosen.pop();
    }
  })(0,0,0,0,1);
  return {list:heap.sort((a,b)=>b.v-a.v),nodes,full:nodes<=budget};
}

/* بازی دادن یک چیدمان در برابر نمونه‌ها با قانون اصلی (مساوی، نوبت، چکش) */
function evaluate(hands,samples,dealer){
  const h=[...hands].sort((a,b)=>R.power(b)-R.power(a)), win=[0,0,0,0,0];
  let me=0,opp=0,ham=0;
  for(const o of samples){
    const z=R.score([h,o[0],o[1]],dealer===undefined?Math.floor((me+opp)%3):dealer);
    me+=z.got[0]; opp+=(z.got[1]+z.got[2])/2; if(z.hammer===0)ham++;
    for(let n=0;n<5;n++)if(z.w[n]===0)win[n]++;
  }
  const N=samples.length;
  return {hands:h,me:me/N,opp:opp/N,net:(me-opp)/N,hammer:ham/N,win:win.map(x=>x/N)};
}

/* بهترین چیدمان: نامزدها از جستجوی کامل، داوری نهایی با بازی کامل */
function solve(cards,samples,opt={}){
  const T=triples(cards); if(!T.length)return null;
  const S=search(T,table(samples),opt.keep||150);
  const dealer=opt.dealer===undefined?0:opt.dealer;
  const quick=samples.slice(0,Math.min(150,samples.length));
  const top=S.list.map(c=>({l:c.l,r:evaluate(c.l.map(t=>t.h),quick,dealer)})).sort((a,b)=>b.r.net-a.r.net).slice(0,12);
  const fin=top.map(c=>evaluate(c.l.map(t=>t.h),samples,dealer)).sort((a,b)=>b.net-a.net);
  return {best:fin[0],others:fin.slice(1,4),full:S.full};
}
/* روشی که انسان سر میز اجرا می‌کند: اول بیشترین تعداد دست، بعد قوی‌ترین دست چهارم، بعد پنجم، سوم، دوم، اول */
function method(cards){
  const T=triples(cards); let best=[],key=null,nodes=0;
  (function go(start,mask,l){
    const at=i=>l[i]?l[i].p:0, k=[l.length,at(3),at(4),at(2),at(1),at(0)];
    let d=0; if(key)for(let i=0;i<6&&!d;i++)d=k[i]-key[i];
    if(!key||d>0){key=k;best=l.map(t=>t.h)}
    if(l.length===5)return;
    for(let i=start;i<T.length&&nodes<200000;i++){if(T[i].m&mask)continue;nodes++;l.push(T[i]);go(i+1,mask|T[i].m,l);l.pop()}
  })(0,0,[]);
  return best;
}
const key=h=>[...h].sort((a,b)=>a-b).join();
/* یک قدم قابل فهم: یک، دو یا سه دست را باز کن و با همان کارت‌ها و کارت‌های اضافه بهتر بساز.
   کمترین تعداد دست باز شده که سود محسوس دارد برنده است */
function improve(hands,cards,samples,dealer=0,W=table(samples)){
  const cur=evaluate(hands,samples,dealer), val=hs=>{let v=0,p=1;[...hs].map(h=>R.power(h)).sort((a,b)=>b-a).forEach((x,i)=>{const w=W[i](x);v+=(i+1)*w;p*=w});return hs.length===5?v+5*p:v};
  const used=hands.flat(), spare=cards.filter(c=>!used.includes(c)), n=hands.length, base=val(hands);
  if(n<3)return null;
  for(let open=1;open<=Math.min(3,n);open++){
    let top=[];
    (function pick(i,out){
      if(out.length<open){for(;i<n;i++)pick(i+1,[...out,i]);return}
      const keep=hands.filter((_,j)=>!out.includes(j)), pool=[...out.flatMap(j=>hands[j]),...spare];
      if(pool.length>14)return; /* با دست‌های نیمه‌کاره، جستجوی کامل کار solve است */
      const T=triples(pool), want=Math.min(5-keep.length,open+(n<5?1:0));
      (function go(s,m,l){if(l.length>=open){const v=val([...keep,...l]);if(v>base+.15)top.push({v,out,l:[...l],keep})}
        if(l.length===want)return;for(let q=s;q<T.length;q++)if(!(T[q].m&m)){l.push(T[q].h);go(q+1,m|T[q].m,l);l.pop()}})(0,0,[]);
      if(top.length>400)top=top.sort((a,b)=>b.v-a.v).slice(0,40);
    })(0,[]);
    const best=top.sort((a,b)=>b.v-a.v).slice(0,8).map(t=>({t,r:evaluate([...t.keep,...t.l],samples,dealer)})).sort((a,b)=>b.r.net-a.r.net)[0];
    if(best&&best.r.net-cur.net>=.3)return {before:cur,after:best.r,gain:best.r.net-cur.net,
      out:hands.filter(h=>!best.r.hands.some(x=>key(x)===key(h))),build:best.r.hands.filter(h=>!hands.some(x=>key(x)===key(h)))};
  }
  return null;
}
/* راه از چیدمان بازیکن تا بهترین، حداکثر چند قدم */
function path(hands,cards,best,samples,dealer=0,max=4){
  const steps=[],W=table(samples);let cur=hands;
  while(steps.length<max){const s=improve(cur,cards,samples,dealer,W);if(!s)break;steps.push(s);cur=s.after.hands}
  const now=evaluate(cur,samples,dealer);
  if(best.net-now.net>=.3){const s={before:now,after:best,gain:best.net-now.net,out:now.hands.filter(h=>!best.hands.some(x=>key(x)===key(h))),build:best.hands.filter(h=>!now.hands.some(x=>key(x)===key(h)))};if(steps.length>=max)steps[max-1]={...s,before:steps[max-1].before,out:steps[max-1].before.hands.filter(h=>!best.hands.some(x=>key(x)===key(h))),build:best.hands.filter(h=>!steps[max-1].before.hands.some(x=>key(x)===key(h))),gain:best.net-steps[max-1].before.net};else steps.push(s)}
  return steps;
}
return {triples,sampler,table,search,evaluate,solve,method,improve,path};
});
