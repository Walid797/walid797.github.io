'use strict';
/* ابزارهای مشترک */
const U=(()=>{
const R=Ramji,C=Coach,$=id=>document.getElementById(id);
const FA=n=>String(n).replace(/\d/g,d=>'۰۱۲۳۴۵۶۷۸۹'[d]);
const num=x=>FA(Math.round(Math.abs(x)*10)/10), signed=x=>(x>0.05?'+':x<-0.05?'−':'')+num(x), pct=x=>FA(Math.round(x*100))+'٪';
const SUIT=['♠','♥','♣','♦'], rank=c=>({11:'J',12:'Q',13:'K',14:'A'}[R.V(c)]||String(R.V(c))), red=c=>R.S(c)%2===1; /* ترتیب خال‌ها مثل خود بازی: ♠ ♥ ♣ ♦ */
const face=(c,small,cls='')=>`<span class="card${small?' sm':''}${red(c)?' red':''} ${cls}" aria-label="${rank(c)}${SUIT[R.S(c)]}"><b>${rank(c)}</b><s>${SUIT[R.S(c)]}</s><u>${SUIT[R.S(c)]}</u></span>`;
const tap=(c,on,lit)=>`<button class="card${red(c)?' red':''}${lit?' lit':''}" data-c="${c}" aria-pressed="${!!on}" aria-label="${rank(c)}${SUIT[R.S(c)]}"><b>${rank(c)}</b><s>${SUIT[R.S(c)]}</s><u>${SUIT[R.S(c)]}</u></button>`;
const mini=h=>`<span class="cs">${R.tidy(h).map(c=>face(c,1)).join('')}</span>`;
function name(h){
  const p=h?R.power(h):-1;
  if(p>=60000)return 'سه‌تایی'; if(p===50020)return 'رامجی هم‌خال'; if(p>=50000)return 'ردیف هم‌خال'; if(p===40000)return 'رامجی';
  if(p>=30000)return 'ردیف'; if(p>=20000)return 'هم‌خال'; if(p>=10000)return 'جفت'; return 'دست نیست';
}
const order=hs=>[...hs].sort((a,b)=>R.power(b)-R.power(a));
const bySuit=cs=>[...cs].sort((a,b)=>R.S(a)-R.S(b)||R.V(b)-R.V(a)), byRank=cs=>[...cs].sort((a,b)=>R.V(b)-R.V(a)||R.S(a)-R.S(b));
const H=s=>s.split(' ').map(x=>'shcd'.indexOf(x.slice(-1))*13+['2','3','4','5','6','7','8','9','10','J','Q','K','A'].indexOf(x.slice(0,-1)));
const deck=()=>R.shuffle([...Array(52).keys()]);
let tt; const toast=t=>{const e=$('toast');e.textContent=t;e.classList.add('on');clearTimeout(tt);tt=setTimeout(()=>e.classList.remove('on'),1800)};
const sheet=html=>{const s=$('sheet');s.hidden=!html;$('sheetin').innerHTML=html||''};
$('sheet').addEventListener('click',e=>{if(e.target===$('sheet')||e.target.closest('[data-close]'))sheet()});
/* هر صفحه نسل خودش را دارد تا محاسبه صفحه قبلی روی صفحه تازه ننشیند */
let gen=0; const page=(title,back,side='')=>{gen++;sheet();$('title').textContent=title;$('side').textContent=side;$('back').hidden=!back;$('back').onclick=back;const v=$('view');const n=v.cloneNode(false);v.replaceWith(n);scrollTo(0,0);return n};
const alive=()=>{const g=gen;return ()=>g===gen};
function samples(cards,known,style,count,say){
  const ok0=alive();
  return new Promise(ok=>{const draw=C.sampler(cards,known,style,Math.random),out=[];
    (function step(){if(!ok0())return;const t=performance.now();while(out.length<count&&performance.now()-t<40)out.push(draw());if(say)say(out.length/count);out.length<count?setTimeout(step):ok(out)})()});
}
const store={get(){try{return JSON.parse(localStorage.getItem('ramji-school'))||{}}catch(e){return {}}},set(k,v){const o=this.get();o[k]=v;try{localStorage.setItem('ramji-school',JSON.stringify(o))}catch(e){}}};
return {R,C,$,FA,num,signed,pct,SUIT,rank,red,face,tap,mini,name,order,bySuit,byRank,H,deck,toast,sheet,page,alive,samples,store};
})();
