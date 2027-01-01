/* موتور رامجی: قانون‌ها و جریان بازی. در سرور برای میز آنلاین و در گوشی برای بازی آفلاین، همین یک فایل کار می‌کند.
   کارت یک عدد ۰ تا ۵۱ است: خال = تقسیم بر ۱۳، ارزش = باقیمانده + ۲ (آس = ۱۴). */
(function(root,make){const E=make();if(typeof module==='object'&&module.exports)module.exports=E;else root.Ramji=E})(typeof self==='object'?self:this,function(){
'use strict';
const S=c=>Math.floor(c/13), V=c=>c%13+2, next=p=>(p+1)%3;
const BUILD=300000, REST=120000, DEAL=15000, GRACE=10000, OFFLINE=40000, KICK=120000, LAST=60000;

function rand(n){const lim=4294967296-4294967296%n,u=new Uint32Array(1);do globalThis.crypto.getRandomValues(u);while(u[0]>=lim);return u[0]%n}
function shuffle(a){for(let i=a.length-1;i>0;i--){const j=rand(i+1);[a[i],a[j]]=[a[j],a[i]]}return a}

/* قدرت سه کارت؛ صفر یعنی ترکیب معتبر نیست */
function power(h){
  const r=h.map(V).sort((a,b)=>b-a), same=S(h[0])===S(h[1])&&S(h[1])===S(h[2]);
  const run=r[0]-r[1]===1&&r[1]-r[2]===1, vand=r[0]===14&&r[1]===3&&r[2]===2, ramji=r[0]===5&&r[1]===3&&r[2]===2;
  if(r[0]===r[2])return 60000+r[0];
  if(same&&(ramji||run||vand))return 50000+(ramji?20:vand?13.5:r[0]);
  if(ramji)return 40000;
  if(run)return 30000+r[0];
  if(vand)return 30013.5;
  if(same)return 20000+r[0]*225+r[1]*15+r[2];
  if(r[0]===r[1]||r[1]===r[2])return 10000+r[1]*15+(r[0]===r[1]?r[2]:r[0]);
  return 0;
}
/* در دست مساوی آخرین کسی که بازی کرده می‌برد؛ اگر هیچ‌کس دستی ندارد، نفر آخر نوبت */
function winner(pw,order){let w=-1;for(const p of order)if(pw[p]>0&&(w<0||pw[p]>=pw[w]))w=p;return w<0?order[2]:w}
const minus=n=>[3,5,7][Math.min(n,2)];
/* ترتیب نمایش از چپ به راست: جفت اول، سپس بزرگ به کوچک؛ در ۳ ۲ A آس آخر می‌آید */
const tidy=h=>{const low=h.length===3&&[14,3,2].every(v=>h.some(c=>V(c)===v)),W=c=>low&&V(c)===14?1:V(c),N=c=>h.filter(d=>V(d)===V(c)).length;return [...h].sort((a,b)=>N(b)-N(a)||W(b)-W(a)||S(a)-S(b))};
function arrange(cards){
  let left=[...cards]; const hands=[];
  for(let n=0;n<5;n++){
    let best=null,bp=0;
    for(let i=0;i<left.length;i++)for(let j=i+1;j<left.length;j++)for(let k=j+1;k<left.length;k++){const h=[left[i],left[j],left[k]],p=power(h);if(p>bp){bp=p;best=h}}
    if(!bp)break;
    hands.push(tidy(best)); left=left.filter(c=>!best.includes(c));
  }
  return hands;
}
/* کامپیوتر میدان‌های سکه: فقط کارت‌های خودش را می‌بیند، ولی دست‌ها را بهتر تقسیم می‌کند. دست‌های آخر ارزش بیشتر دارد، پس همه زور را در دست اول نمی‌گذارد.
   ODDS: قدرت دست هر نوبت در بازی معمول، از ۵ تا ۹۵ درصد (با شبیه‌سازی به دست آمده) */
const ODDS=/*ODDS*/[[50008,50013,50020,60003,60004,60005,60006,60007,60008,60009,60009,60010,60011,60011,60012,60012,60013,60014,60014],[30012,30014,30014,40000,40000,50005,50007,50009,50011,50013,50014,50020,60002,60003,60005,60006,60007,60008,60010],[30004,30007,30008,30009,30010,30011,30012,30013,30013.5,30014,30014,30014,40000,40000,50005,50008,50011,50014,60003],[22359,22633,23019,23098,23289,23337,30004,30005,30006,30007,30008,30009,30009,30010,30011,30012,30013,30014,40000],[0,0,0,10059,10074,10104,10134,10175,10209,21428,22117,22376,22616,22859,23082,23276,23355,30006,30008]]/*END*/;
const odds=(n,p)=>{const l=ODDS[n];let i=0;while(i<l.length&&p>=l[i])i++;return (i+.5)/(l.length+1)};
function arrange2(cards){
  const T=[]; for(let i=0;i<cards.length;i++)for(let j=i+1;j<cards.length;j++)for(let k=j+1;k<cards.length;k++){const p=power([cards[i],cards[j],cards[k]]);if(p)T.push({p,m:1<<i|1<<j|1<<k,o:[0,1,2,3,4].map(n=>(n+1)*odds(n,p)**2)})}
  T.sort((a,b)=>b.p-a.p); let beam=[{m:0,v:0,i:0,l:[]}], best=beam[0];
  for(let n=0;n<5;n++){
    const nx=new Map(); for(const b of beam)for(let i=b.i;i<T.length;i++){const t=T[i];if(b.m&t.m)continue;const v=b.v+t.o[n],m=b.m|t.m,k=m*1024+i,q=nx.get(k);if(!q||q.v<v)nx.set(k,{m,v,i:i+1,l:[...b.l,i]})}
    if(!nx.size)break; beam=[...nx.values()].sort((a,b)=>b.v-a.v).slice(0,150); if(n>1||!best.l.length)best=beam[0];
  }
  return best.l.length<3?arrange(cards):best.l.map(i=>tidy(cards.filter((c,j)=>T[i].m>>j&1)));
}
/* چهاروالی: هر چهار کارت ۴، یا هر چهار کارت دو نمره دیگر در یک دست. کارت‌های آن برمی‌گردد؛ خالی یعنی نیست */
function fours(g){
  const q=[14,13,12,11,10,9,8,7,6,5,4,3,2].filter(v=>g.filter(c=>V(c)===v).length===4), l=q.includes(4)?[4]:q.length>1?q.slice(0,2):[];
  return l.flatMap(v=>g.filter(c=>V(c)===v).sort((a,b)=>S(a)-S(b)));
}
/* اگر دو نفر با هم داشته باشند (بسیار کمیاب): اول کسی که چهار کارت ۴ دارد، بعد کسی که زودتر کارت گرفته */
function fourOf(all,dealer){const o=[1,2,3].map(k=>(dealer+k)%3), f=all.map(fours), a=o.find(i=>f[i].length===4);return a!==undefined?a:[...o.filter(i=>f[i].length),-1][0]}
function deal(dealer){
  const deck=shuffle(Array.from({length:52},(_,i)=>i)), field=deck[0], got=[[],[],[]];
  for(let i=1;i<52;i++)got[(next(dealer)+i-1)%3].push(deck[i]);
  const key=S(field)*13+(V(field)===2?12:0), owner=got.findIndex(g=>g.includes(key));
  const all=got.map((g,i)=>i===owner?[...g,field]:g);
  return {dealer,field,got,all,owner,key,four:fourOf(all,dealer)};
}
/* نتیجه کامل پنج دست */
function score(hands,dealer){
  const got=[0,0,0], w=[]; let lead=next(dealer);
  for(let n=0;n<5;n++){const pw=hands.map(h=>h[n]?power(h[n]):-1);lead=winner(pw,[0,1,2].map(i=>(lead+i)%3));got[lead]+=n+1;w.push(lead)}
  const hammer=got.indexOf(15); if(hammer>=0)got[hammer]=20;
  return {got,w,lead,hammer};
}

/* ---------- پوینت و لیول ---------- */
const LV=[0,300,1200,4000,12000,30000], level=p=>{let n=1;while(n<6&&p>=LV[n])n++;return n};
const place=tot=>tot.map(x=>tot.filter(y=>y>x).length);
/* سکه: فقط از بازی آنلاین، جدا از پوینت. هیچ‌وقت با پول خریده نمی‌شود. قیمت‌ها و سقف روزانه همین‌جاست */
const COIN={100:[200,100,0],50:[100,50,0]}, PTS={100:[30,10,0],50:[15,5,0]}, CAP=1000, START=1000, DAILY=100, PRICE={bk:10000,fr:15000,ch:25000,tb:40000}, SETS=12, FIRST=7 /* طرح‌های ویژه از شماره ۷ */, RENT=7, rent=k=>PRICE[k]/10;
/* میدان‌های سکه: e ورودی هر نفر. اول دو برابر می‌گیرد، دوم ورودی خود را پس می‌گیرد. pc: اگر آدم نبود کامپیوتر می‌نشیند؛ در میدان‌های بزرگ هرگز */
const ARENA=[100,200,500,1000,10000,50000,100000,200000].map((e,i)=>({n:i+1,e,pc:e<=1000?1:0})), FIND=30000, SEEK=120000, BET=[10,1000000];
/* روز از نیمه‌شب کابل و هفته از شنبه آغاز می‌شود */
const DAY=864e5, dayOf=now=>Math.floor((now+162e5)/DAY), weekOf=d=>Math.floor((d-2)/7), monthOf=d=>Math.floor(d/30);
/* ماموریت روز: سکه؛ چالش هفته و ۳۰ روز: طرح ویژه برای مدت کوتاه */
const daily=d=>[{k:'gm',of:2,c:20},{k:'wn',of:1,c:20},[{k:'wn',of:3,c:40},{k:'gm',of:5,c:40},{k:'hm',of:1,c:40}][d%3]];
const WEEK=[{k:'wn',of:5,w:'ch',d:7},{k:'gm',of:12,w:'bk',d:7}], MONTH=[{k:'wn',of:20,w:'tb',d:30}], STREAK={of:7,w:'fr',d:7};
/* پایان بازی: اول ۳۰، دوم ۱۰، سوم ۰؛ هر چکش ۱۰ و هر چهاروالی ۵. فقط وقتی دست‌کم دو آدم سر میزند؛ جای خالی‌شده و کامپیوتر چیزی نمی‌گیرد */
function pay(r){
  const some=humans(r)>1, z=r.bet?prizes(r):null, g=r.goal||100; if(!some&&!z)return null; const pl=z?z.pl:place(r.tot);
  return {l:r.seats.map((s,i)=>{if(s.bot)return null;const n=r.log.length,late=(n-(s.in||0))*2<n,w=late||!some?0:PTS[g][pl[i]]/* نیمه‌راه آمده: کمتر از نیم بازی، پوینت مقام ندارد */,h=some?r.ham[i]*10:0,f=some?r.fo[i]*5:0;return {uid:s.uid||'',pl:pl[i],w,h,f,n:w+h+f,hm:some?r.ham[i]:0,c:late||z?0:COIN[g][pl[i]],...(z?{z:z.z[i],e:r.bet}:{}),...(some?{}:{one:1})}}),...(z?{bet:r.bet,ar:r.ar||0,fled:r.seats.filter(s=>s.was&&s.was.uid).map(s=>s.was.uid)}:{})};
}
/* تقسیم سکه: اول ۲ برابر، دوم ۱ برابر، سوم صفر. مساوی‌ها جایزه‌های خود را برابر تقسیم می‌کنند. کسی که رفته، در ردیف حساب نمی‌شود */
function prizes(r){
  const stay=[0,1,2].filter(i=>!r.seats[i].was), pl=[2,2,2], z=[0,0,0]; for(const i of stay)pl[i]=stay.filter(j=>r.tot[j]>r.tot[i]).length;
  for(const i of stay){const k=stay.filter(j=>pl[j]===pl[i]).length;let n=0;for(let q=pl[i];q<pl[i]+k;q++)n+=[2,1,0][q]*r.bet;z[i]=Math.floor(n/k)} return {pl,z};
}

/* ---------- میز ---------- */
function room(opt={}){return {g:1,rid:0,phase:'lobby',seats:[null,null,null],tot:[0,0,0],negs:[0,0,0],dealer:opt.dealer===undefined?rand(3):opt.dealer,goal:opt.goal===50?50:100,bet:opt.bet||0,ar:opt.ar||0,till:0,log:[],ev:[],evn:0,startAt:0,D:null,ready:[null,null,null],lock:-1,next:[0,0,0],res:null,roundAt:0,buildEnd:0,showAt:0,restEnd:0,bot:[0,0,0],ham:[0,0,0],fo:[0,0,0],pay:null,owe:[]}}
const clean=x=>String(x==null?'':x).normalize('NFC').replace(/[\u0000-\u001f\u007f<>&"'`\\\u200e\u200f\u202a-\u202e\u2066-\u2069]/g,'').replace(/\s+/g,' ').trim();
const cleanName=x=>[...clean(x)].slice(0,14).join('').trim();
const LOOKS=12; /* شمار آواتارهای کشیده‌شده */
function sit(r,i,who){
  const used=r.seats.filter(Boolean).map(s=>s.look), free=[...Array(LOOKS).keys()].filter(l=>!used.includes(l));
  const {want,fix,...w}=who; r.seats[i]={look:fix||free.includes(want)?want:free[rand(free.length)],...w};
}
const full=r=>r.seats.every(Boolean);
/* میز سکه‌ای وقتی آغاز می‌شود که سکه هر سه نفر کنار گذاشته شده باشد (pd) */
function seated(r,now){if(r.phase==='lobby')r.startAt=full(r)&&(!r.bet||r.seats.every(s=>s.bot||s.pd))?now+2200:0}
/* سکه کنارگذاشته: back یعنی پس داده شود، lost یعنی از دست رفت. خود سرور همان دم حسابش می‌کند */
const pays=(r,s,k)=>{if(s&&s.pd){r[k]=[...(r[k]||[]),s.uid];s.pd=0}}, ended=r=>r.phase==='rest'&&!!r.res&&r.res.over;
/* میدان: نفر نخست جستجو را آغاز می‌کند. در میدان بزرگ با آمدن نفر دوم مهلت تازه می‌شود */
function seek(r,now){const a=ARENA[r.ar-1];if(!r.till||!a.pc)r.till=now+(a.pc?FIND:SEEK)}
function unseat(r,i,now,e){const s=r.seats[i];pays(r,s,'back');if(e&&s.tok)r.xo=[...(r.xo||[]).slice(-9),{t:s.tok,e}];r.seats[i]=null;seated(r,now)}
/* میز شرطی دوستان: یکی رفت، پس همان میز دوباره منتظر نفر سوم و قبول همه می‌ماند */
function relobby(r,now){r.seats.forEach(s=>pays(r,s,'back'));Object.assign(r,{g:r.g+1,phase:'lobby',tot:[0,0,0],negs:[0,0,0],log:[],ham:[0,0,0],fo:[0,0,0],pay:null,D:null,res:null,ready:[null,null,null],next:[0,0,0],startAt:0,firstAt:0,gone:[0,0,0],seats:r.seats.map(s=>s.bot?null:{...s,in:0})})}
function begin(r,now){
  enterNext(r);
  r.rid++; r.D=deal(r.dealer); r.ready=[null,null,null]; r.lock=-1; r.next=[0,0,0]; r.res=null; r.startAt=0; r.firstAt=0; r.roundAt=now; r.bot=[0,0,0];
  if(r.D.four>=0){r.showAt=now;const s=[0,0,0];s[r.D.four]=15;return settle(r,{k:'four',p:r.D.four},s,now+DEAL+8500)}
  r.phase='build'; r.buildEnd=now+DEAL+BUILD;
  r.seats.forEach((s,i)=>{if(s.bot)r.bot[i]=now+DEAL+14000+rand(15000)});
}
function settle(r,res,s,seen){
  r.tot=r.tot.map((x,i)=>x+s[i]); r.log.push({k:res.k,s,h:res.h?res.w.map((w,n)=>({w,c:res.h[w][n]||[]})):[]});
  const m=Math.max(...r.tot); r.ham=r.ham||[0,0,0]; r.fo=r.fo||[0,0,0]; if(res.p>=0&&!r.seats[res.p].bot){if(res.k==='hammer')r.ham[res.p]++;if(res.k==='four')r.fo[res.p]++}
  res.s=s; res.over=m>=(r.goal||100); r.pay=res.over?pay(r):null; if(r.pay)Object.assign(r.pay,{t:[...r.tot],g:r.log.map(x=>[x.k,x.s])}); if(r.pay)r.owe=[...(r.owe||[]),r.pay]; if(res.over)r.seats.forEach(x=>{if(x.pd)x.pd=0}); r.res=res; r.phase='rest'; r.restEnd=seen+REST;
  r.seats.forEach((x,i)=>{if(x.bot)r.bot[i]=seen+1200+rand(3500)});
}
function show(r,now){
  const h=r.ready.map(x=>x.h), z=score(h,r.D.dealer), hands=h.reduce((a,x)=>a+x.length,0);
  r.showAt=now; r.dealer=z.lead;
  settle(r,{k:z.hammer>=0?'hammer':'show',p:z.hammer,h,x:r.ready.map(x=>x.x),w:z.w},z.got,now+2500+5*2900+hands*1100+(z.hammer>=0?4500:0));
}
function lay(r,i,h,now){
  const flat=h.flat(); r.ready[i]={h:h.map(tidy),x:r.D.all[i].filter(c=>!flat.includes(c))}; if(r.lock<0)r.lock=i;
  /* وقتی همه آدم‌ها آماده شدند، کامپیوتر معطل نمی‌کند */
  if(r.seats.every((s,k)=>s.bot||r.ready[k])){let d=1100;r.seats.forEach((s,k)=>{if(s.bot&&!r.ready[k]){r.bot[k]=Math.min(r.bot[k],now+d);d+=1100}})}
  if(r.ready.every(Boolean))show(r,now);
}
function goNext(r,now){
  if(!r.next.every(Boolean)||r.ar&&ended(r))return; if(r.bet&&ended(r)&&r.seats.some(s=>s.bot))return relobby(r,now);
  if(r.res&&r.res.over){r.g++;r.tot=[0,0,0];r.negs=[0,0,0];r.log=[];r.ham=[0,0,0];r.fo=[0,0,0];r.pay=null;r.seats.forEach(s=>s.in=0)}
  begin(r,now);
}
/* جمله آماده با شماره می‌رود تا هر کس آن را به زبان خودش بخواند */
const FAST=14, ready1=q=>Number.isInteger(q)&&q>=0&&q<FAST?{q}:{};
const say=(r,e,now)=>{r.ev.push({i:++r.evn,at:now,...e});if(r.ev.length>40)r.ev.splice(0,r.ev.length-40)};
/* قاعده بیرون رفتن: میان دو دور، پس از ۲ دقیقه یک دقیقه آخر داده می‌شود؛ تا کسی آماده نشده، کسی بیرون نمی‌رود.
   کسی که اتصالش قطع است ۲ دقیقه مهلت دارد. جای بیرون‌رفته را کامپیوتر می‌گیرد تا بازی دیگران نماند */
const humans=r=>r.seats.filter(s=>s&&!s.bot).length;
const kickAt=r=>r.phase==='rest'&&!(r.ar&&ended(r))&&humans(r)>1&&r.firstAt&&r.seats.some((s,i)=>!s.bot&&!r.next[i])?Math.max(r.restEnd,r.firstAt)+LAST:0;
const lose=(r,i)=>{if(r.ham){r.ham[i]=0;r.fo[i]=0}};
/* جای کسی که رفت: کامپیوتر می‌نشیند و نشانی او می‌ماند تا بتواند برگردد. تا یک دقیقه کارت‌هایش دست‌نخورده است، مگر همه آدم‌های دیگر آماده باشند */
const wasOf=(r,i)=>{const s=r.seats[i];return {uid:s.uid||'',name:s.name,g:r.g,l:r.log.length,in:s.in||0,h:(r.ham||[])[i]||0,f:(r.fo||[])[i]||0}};
const soon=(r,now)=>now+(r.phase!=='build'?1500:humans(r)&&r.seats.every((s,k)=>s.bot||r.ready[k])?4000:60000);
function vacate(r,i,now){const s=r.seats[i];pays(r,s,ended(r)?'back':'lost');r.seats[i]={look:s.look,bot:freeBot(r),was:wasOf(r,i)};if(r.gone)r.gone[i]=0;lose(r,i);r.bot[i]=soon(r,now)}
function out(r,i,now){const s=r.seats[i];if(s.tok)r.outs=[...(r.outs||[]).slice(-5),s.tok];vacate(r,i,now)}
/* همان آدم برمی‌گردد: همان لحظه سر جای خودش. دورهایی که نبود از سهمش کم می‌شود */
function retake(r,i,who){
  const w=r.seats[i].was, same=w.g===r.g; [...crowd(r)].forEach(x=>{if(x.to===i)delete x.to;if(who.uid&&x.uid===who.uid)dismiss(r,x)});
  sit(r,i,who); r.seats[i].in=same?w.in+r.log.length-w.l:r.log.length; if(same&&r.ham){r.ham[i]=w.h;r.fo[i]=w.f} if(r.gone)r.gone[i]=0;
}
function watch(r,on,now){
  if(r.phase==='lobby')return false; let ch=false; const g=r.gone=r.gone||[0,0,0];
  r.seats.forEach((s,i)=>{const away=!s.bot&&!on[i];if(away&&!g[i]){g[i]=now;ch=true}else if(!away&&g[i]){g[i]=0;ch=true}else if(away&&now>=g[i]+KICK){out(r,i,now);ch=true}});
  return ch;
}
/* هیچ‌کس سر میز نبود (مثلاً برق همه رفت): مهلت‌ها از برگشتن نخستین نفر دوباره آغاز می‌شود */
function wake(r,now){r.gone=[0,0,0];if(r.phase==='rest'){r.restEnd=Math.max(r.restEnd,now);if(r.firstAt)r.firstAt=now}}
/* کاری که فقط با گذشت زمان می‌شود؛ true یعنی میز تغییر کرد */
function advance(r,now,online=()=>true){
  let ch=false;
  for(let guard=0;guard<12;guard++){
    if(r.phase==='lobby'){if(r.startAt&&now>=r.startAt&&full(r)){begin(r,now);ch=true;continue}
      if(r.ar&&r.till&&now>=r.till&&!full(r)&&humans(r)){ch=true;if(ARENA[r.ar-1].pc)[0,1,2].forEach(j=>{if(!r.seats[j])addBot(r,j,now)});else r.seats.forEach((s,j)=>{if(s)unseat(r,j,now,'none')})} break}
    if(r.ar&&ended(r))break;
    if(r.phase==='build'){
      const b=r.seats.findIndex((s,i)=>s.bot&&!r.ready[i]&&now>=r.bot[i]); if(b>=0){lay(r,b,(r.ar?arrange2:arrange)(r.D.all[b]),now);ch=true;continue}
      if(now>=r.buildEnd+GRACE){const i=r.ready.findIndex(x=>!x);lay(r,i,arrange(r.D.all[i]),now);ch=true;continue} /* گوشی‌اش قطع است: کامپیوتر می‌چیند */
      break;
    }
    const b=r.next.findIndex((x,i)=>!x&&(r.seats[i].bot?now>=r.bot[i]:humans(r)<2&&now>=r.restEnd));
    if(b>=0){r.next[b]=1;ch=true;goNext(r,now);continue}
    const k=kickAt(r); if(k&&now>=k){r.seats.forEach((s,i)=>{if(!s.bot&&!r.next[i])out(r,i,now)});ch=true;continue}
    break;
  }
  return ch;
}
/* نزدیک‌ترین زمانی که باید advance صدا زده شود */
function due(r){
  if(r.phase==='lobby')return r.startAt||(r.ar&&humans(r)?r.till:0)||0; if(r.ar&&ended(r))return 0;
  const l=r.phase==='build'?[r.buildEnd+GRACE,...r.bot.filter((_,i)=>r.seats[i].bot&&!r.ready[i])]:[humans(r)<2?r.restEnd:kickAt(r),...r.bot.filter((_,i)=>r.seats[i].bot&&!r.next[i])].filter(Boolean);
  return l.length?Math.min(...l):0;
}
/* کسی که قطع شده: کامپیوتر موقت بازی می‌کند؛ جا و نامش می‌ماند و با برگشتن دوباره خودش بازی می‌کند */
const freeBot=r=>[1,2,3].find(n=>!r.seats.some(s=>s&&s.bot===n));
function back(r,i){const s=r.seats[i];if(!s||!s.bot||!s.tok)return false;delete s.bot;return true}
function act(r,i,k,d,now,on=[1,1,1]){
  const me=r.seats[i]; if(!me||me.bot)return 'seat'; d=d||{};
  if(k==='bot'){const j=d.i|0;if(r.bet||r.phase!=='lobby'||j<0||j>2||r.seats[j])return 'no';addBot(r,j,now);return ''}
  if(k==='unbot'){const j=d.i|0;if(r.ar||r.phase!=='lobby'||j===i||!r.seats[j]||!(r.seats[j].bot||!on[j]))return 'no';unseat(r,j,now);return ''}
  if(k==='sub'){const j=d.i|0,s=r.seats[j];if(r.bet||r.phase==='lobby'||j===i||!s||s.bot||on[j])return 'no';s.bot=freeBot(r);s.mic=0;r.bot[j]=now+(r.phase==='build'?3000:1200);return ''}
  if(k==='leave'){
    if(r.phase==='lobby'){unseat(r,i,now);return ''}
    vacate(r,i,now); return '';
  }
  if(k==='emo'){if(typeof d.x!=='string'||!FACES.includes(d.x))return 'bad';const to=d.to===-1?-1:d.to|0;if(to===i||to>2||to<-1)return 'bad';say(r,{k:'e',f:i,to,x:d.x},now);
    const b=r.seats.map((s,j)=>s&&s.bot&&j!==i&&(to<0||to===j)?j:-1).filter(j=>j>=0); if(b.length)say(r,{k:'e',f:b[rand(b.length)],to:i,x:FACES[rand(FACES.length)],d:2600},now); return ''}
  if(k==='msg'){const x=[...clean(d.x)].slice(0,120).join('');if(!x)return 'bad';say(r,{k:'m',f:i,x,w:r.mix?2:0,...ready1(d.q)},now);return ''}
  if(k==='take'){const g=r.give;r.give=null;if(!g||g.to!==i||now-g.at>ASK)return 'old';if(d.y)r.lead=i;return ''}
  if(BOSS.includes(k))return boss(r,i,k,d,now,on);
  if(k==='mic'){me.mic=d.on?1:0;return ''}
  if(k==='sig'){const to=d.to|0,x=d.x;if(to===i||!r.seats[to]||r.seats[to].bot||typeof x!=='string'||x.length>9000)return 'bad';
    r.ev=r.ev.filter(e=>!(e.k==='s'&&(now-e.at>20000||(e.f===i&&e.to===to&&e.d===(d.d?1:0)))));say(r,{k:'s',f:i,to,x,d:d.d?1:0},now);return ''}
  if(k==='next'){if(r.phase!=='rest'||d.rid!==r.rid||r.ar&&ended(r))return 'old';r.next[i]=1;r.firstAt=r.firstAt||now;goNext(r,now);return ''}
  if(k==='minus'){
    if(r.phase!=='build'||d.rid!==r.rid)return 'old'; if(r.lock>=0)return 'locked'; if(now>r.buildEnd)return 'late';
    const m=minus(r.negs[i]++), s=[0,0,0]; s[i]=-m; r.showAt=now; settle(r,{k:'minus',p:i,m},s,now+2000); return '';
  }
  if(k==='ready'){
    if(r.phase!=='build'||d.rid!==r.rid)return 'old'; if(r.ready[i])return 'done';
    const h=d.h, all=r.D.all[i];
    if(!Array.isArray(h)||h.length>5||!h.every(x=>Array.isArray(x)&&x.length===3&&x.every(c=>Number.isInteger(c)&&all.includes(c))))return 'bad';
    const flat=h.flat(); if(new Set(flat).size!==flat.length||!h.every(power))return 'bad';
    if(h.length<3&&now<r.buildEnd-3000)return 'few';
    lay(r,i,[...h].sort((a,b)=>power(b)-power(a)),now); return '';
  }
  return 'bad';
}
function addBot(r,j,now){const n=[1,2,3].find(n=>!r.seats.some(s=>s&&s.bot===n));sit(r,j,{bot:n});seated(r,now)}
/* ---------- لیدر و تماشاچی ----------
   لیدر کسی است که میز را باز کرده؛ با رفتنش به قدیمی‌ترین آدم سر میز می‌رسد. تماشاچی شماره ۳ تا ۷ دارد و هرگز کارت پنهان کسی به گوشی‌اش نمی‌رود */
const SPMAX=5, ASK=30000, AGAIN=120000, FADE=60000, BOSS=['set','smic','kick','seat','ans','give'];
const person=(r,i)=>!!(r.seats[i]&&!r.seats[i].bot);
const leadOf=r=>person(r,r.lead)?r.lead:[0,1,2].filter(i=>person(r,i)).sort((a,b)=>(r.seats[a].at||0)-(r.seats[b].at||0)||a-b).concat(-1)[0];
const crowd=r=>r.sp||(r.sp=[]), spec=(r,n)=>crowd(r).find(s=>s.n===n);
const freeSeat=(r,i)=>!!(!r.bet&&r.phase!=='lobby'&&r.seats[i]&&r.seats[i].bot&&!r.seats[i].tok), taken=(r,i)=>crowd(r).some(s=>s.to===i);
/* پس از هر تغییر: لیدر درست باشد؛ اگر هیچ آدمی سر میز نماند، تماشا هم تمام می‌شود */
function order(r){
  let ch=false; const l=leadOf(r); if(l!==(r.lead===undefined?-2:r.lead)){r.lead=l;r.give=null;ch=true}
  if(r.phase!=='lobby'&&l<0&&crowd(r).length&&!r.sp.some(s=>s.to!==undefined)){[...r.sp].forEach(s=>dismiss(r,s,'closed'));ch=true} return ch;
}
function dismiss(r,s,e){r.sp=r.sp.filter(x=>x!==s);if(e)r.xo=[...(r.xo||[]).slice(-9),{t:s.tok,e}]}
function watchIn(r,who,v,now,to){
  const l=crowd(r); if(l.length>=SPMAX+(to===undefined?0:3))return -1; let n=3; while(l.some(s=>s.n===n))n++;
  const {want,fix,...w}=who, s={look:want>=0&&want<LOOKS?want:0,...w,n,v,at:now,mic:0,on:0}; if(to!==undefined){l.forEach(x=>{if(x.to===to)delete x.to});s.to=to} l.push(s); return n;
}
/* آغاز دور نو: کسی که برگشته یا لیدر برگزیده، جای کامپیوتر را می‌گیرد */
function enterNext(r){
  for(const s of [...crowd(r)]){const i=s.to;if(i===undefined)continue;if(!(r.seats[i]&&r.seats[i].bot&&!r.seats[i].tok)){delete s.to;continue}
    dismiss(r,s);const {n,v,mic,on,to,q,w,...who}=s;r.seats[i]={...who,mic:0,in:r.log.length};lose(r,i)}
}
const fading=(r,seen,now)=>crowd(r).filter(s=>now-Math.max(s.at,seen[s.n]||0)>FADE);
function boss(r,i,k,d,now,on){
  if(r.ar)return 'no'; if(leadOf(r)!==i)return 'lead'; const s=spec(r,d.n|0);
  if(k==='set'){if('open' in d){r.open=d.open?1:0;if(!r.open)[...crowd(r)].forEach(x=>{if(x.to===undefined)dismiss(r,x,'closed')})}if('mix' in d)r.mix=d.mix?1:0;return ''}
  if(k==='give'){const j=d.i|0;if(j===i||!person(r,j)||!on[j])return 'no';r.give={to:j,at:now};return ''}
  if(!s)return 'no';
  if(k==='smic'){s.mic=d.on?1:0;if(!s.mic)s.on=0;return ''}
  if(k==='kick'){if(s.uid)r.ban=[...(r.ban||[]).slice(-19),s.uid];dismiss(r,s,'kicked');return ''}
  const place1=j=>{if(!freeSeat(r,j)||taken(r,j)&&s.to!==j)return 'full';s.to=j;return ''};
  if(k==='seat'){if(d.off){delete s.to;return ''}return place1(Number.isInteger(d.i)?d.i:[0,1,2].findIndex(j=>freeSeat(r,j)&&!taken(r,j)))}
  /* جواب درخواست */
  const q=s.q; delete s.q; if(!q||now-q.at>ASK+3000)return 'old'; if(!d.y)return ''; s.w={...s.w,[q.x]:0};
  if(q.x==='mic'){s.mic=1;return ''} return place1([0,1,2].findIndex(j=>freeSeat(r,j)&&!taken(r,j)));
}
/* کارهای خود تماشاچی */
function actS(r,n,k,d,now){
  const s=spec(r,n); if(!s)return 'seat'; d=d||{};
  if(k==='leave'){dismiss(r,s);return ''}
  if(k==='msg'){const x=[...clean(d.x)].slice(0,120).join('');if(!x)return 'bad';say(r,{k:'m',f:n,x,w:r.mix?2:1,...ready1(d.q)},now);return ''}
  if(k==='mic'){if(d.on&&!s.mic)return 'no';s.on=d.on?1:0;return ''}
  if(k==='req'){const x=d.x==='mic'?'mic':'seat';if(s.q&&now-s.q.at<ASK||now-((s.w||{})[x]||0)<AGAIN)return 'wait';if(x==='mic'?s.mic:s.to!==undefined)return 'done';
    if(x==='seat'&&![0,1,2].some(j=>freeSeat(r,j)&&!taken(r,j)))return 'full';s.q={x,at:now};s.w={...s.w,[x]:now};return ''}
  return 'bad';
}
/* صدا: هر گروه صدای خودش را می‌شنود؛ با اجازه لیدر همه با هم */
const hears=(r,to,from)=>(from<3||!!(spec(r,from)||{}).mic)&&(!!r.mix||(to<3)===(from<3));
/* آنچه یک بازیکن اجازه دارد ببیند. کارت دیگران فقط بعد از آماده شدن هر سه نفر می‌آید */
function view(r,i0,now,o={}){
  const ghost=o.ghost, w=ghost?null:(i0>2?spec(r,i0):null), i=ghost?0:(w?w.v:i0), L=leadOf(r), boss1=L>=0&&r.seats[L]||{};
  const D=r.D, n=o.g===r.g?Math.min(o.n|0,r.log.length):0, on=o.on||[1,1,1];
  const v={now,you:i,g:r.g,rid:r.rid,phase:r.phase,startAt:r.startAt,seats:r.seats.map((s,k)=>s&&{name:s.name||'',bot:s.bot||0,look:s.look,uid:s.uid||'',pic:s.pic||'',lv:s.lv||0,fr:s.fr||0,ch:s.ch||0,ti:s.ti||0,tb:s.tb||0,bk:s.bk||0,mic:s.mic||0,on:s.bot||on[k]?1:0,pd:s.pd?1:0}),tot:r.tot,negs:r.negs,log:{n,l:r.log.slice(n)},ev:r.ev.filter(e=>e.i>(o.m|0)&&(e.k!=='s'||!ghost&&!w&&e.to===i)&&(e.k!=='m'||!e.w&&!w||e.w===2||e.w===1&&!!w)),evn:r.evn,
    lead:r.ar?-1:L,goal:r.goal||100,bet:r.bet||0,ar:r.ar||0,till:r.till||0,tb:r.ar?'a'+r.ar:boss1.tb||1,bk:boss1.bk||1,open:r.open?1:0,mix:r.mix?1:0,sp:crowd(r).map(s=>({n:s.n,name:s.name,look:s.look,uid:s.uid||'',pic:s.pic||'',lv:s.lv||0,mic:s.mic,on:s.on,to:s.to,q:s.q&&(!w&&!ghost&&i===L||w===s)?s.q:undefined}))};
  if(w)v.me=w.n; else if(ghost)v.me=-1; else if(r.give&&(r.give.to===i||i===L))v.give=r.give;
  if(D&&r.phase!=='lobby'){
    v.r={dealer:D.dealer,field:D.field,owner:D.owner,key:D.key,got:(w||ghost)?[]:D.got[i],at:r.roundAt,buildEnd:r.buildEnd,four:D.four>=0?{p:D.four,c:fours(D.all[D.four])}:null};
    v.ready=r.ready.map(x=>x?x.h.length:-1); v.lock=r.lock; v.next=r.next; v.res=r.res; if(r.res&&r.res.over&&r.pay)v.pay=r.pay.l; v.showAt=r.showAt; v.restEnd=r.restEnd; v.kick=kickAt(r); v.gone=(r.gone||[0,0,0]).map(x=>x&&x+KICK);
    if(!w&&!ghost&&r.ready[i])v.mine=r.ready[i];
  }
  return v;
}
const FACES=['😂','👏','😍','😎','🔥','👍','😢','😡','🤔','😴','🎉','🌹'];
return {arrange2,PTS,START,DAILY,ARENA,FIND,SEEK,BET,seek,unseat,ended,retake,FAST,COIN,CAP,PRICE,SETS,FIRST,RENT,rent,DAY,dayOf,weekOf,monthOf,daily,WEEK,MONTH,STREAK,SPMAX,ASK,AGAIN,leadOf,crowd,spec,freeSeat,order,watchIn,fading,dismiss,actS,hears,LV,level,place,LOOKS,KICK,LAST,watch,wake,back,S,V,next,rand,shuffle,power,winner,minus,tidy,arrange,fours,fourOf,deal,score,room,sit,seated,addBot,advance,due,act,view,clean,cleanName,FACES,BUILD,REST,DEAL,GRACE,OFFLINE};
});
