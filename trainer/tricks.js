'use strict';
/* ترفندهای جور کردن: هر کدام نشانه، کار، نمونه قبل و بعد، و سازنده تمرین دارد. منطق خالص، بدون صفحه */
const Tricks=(root=>{
const node=typeof module==='object'&&module.exports,R=node?require('./engine.js'):root.Ramji,rnd=R.rand;
const K=(v,s)=>s*13+v-2, V=R.V, S=R.S, ANY=()=>rnd(4), uniq=l=>new Set(l).size===l.length;
const cat=h=>{const p=h?R.power(h):0;return p>=60000?6:p>=50000?5:p===40000?4:p>=30000?3:p>=20000?2:p>0?1:0};
const H=s=>s.split(' ').map(x=>K({J:11,Q:12,K:13,A:14}[x.slice(0,-1)]||+x.slice(0,-1),'shcd'.indexOf(x.slice(-1))));
const weak=hs=>hs.length?Math.min(...hs.map(cat)):0;
/* بهترین k دست: اول ضعیف‌ترین دست قوی شود، بعد مجموع */
function solve(cards,k,score){
  const T=[];for(let a=0;a<cards.length;a++)for(let b=a+1;b<cards.length;b++)for(let c=b+1;c<cards.length;c++){const h=[cards[a],cards[b],cards[c]];if(cat(h))T.push({h,m:1<<a|1<<b|1<<c})}
  let best=null,bs=-1;(function go(i,m,l){if(l.length===k){const hs=l.map(t=>t.h),s=score?score(hs):weak(hs)*1e6+hs.reduce((n,h)=>n+R.power(h),0);if(s>bs){bs=s;best=hs}return}for(;i<T.length;i++)if(!(T[i].m&m))go(i+1,m|T[i].m,[...l,T[i]])})(0,0,[]);
  return best||[];
}
const greedy=(c,k)=>R.arrange(c).slice(0,k);
const others=(used,n)=>R.shuffle([...Array(52).keys()].filter(c=>!used.includes(c))).slice(0,n);
const run=(v,n=3)=>Array.from({length:n},(_,i)=>K(v+i,ANY()));
const until=f=>{for(let i=0;i<200000;i++){const x=f();if(x)return x}throw new Error('puzzle')};
const CAT=['','جفت','هم‌خال','ردیف','رامجی','ردیف هم‌خال','سه‌تایی'], N=['','یک','دو','سه'];
/* تمرین: cards کارت‌ها، k تعداد دست، min حداقل قدرت ضعیف‌ترین دست، start چیدمان آغازین */
const make=(cards,k,o={})=>{const sol=o.sol||solve(cards,k);const min=o.min||Math.min(3,weak(sol));return {cards,k,min,start:o.start||null,sol,also:o.also,goal:o.goal||`${N[k]} دست بساز که هر کدام دست‌کم «${CAT[min]}» باشد.`}};
const passes=(z,hs)=>hs.length===z.k&&weak(hs)>=z.min&&(!z.also||z.also(hs));

const LIST=[
{id:'trail',t:'سه‌تایی را پخش کن',sign:'سه کارت برابر داری و دور هر کدام همسایه هست.',act:'سه‌تایی را نساز. هر کارت آن را پایه یک دست جدا کن.',why:'سه‌تایی یک نوبت را می‌برد، ولی سه ردیف می‌تواند سه نوبت را ببرد.',
 cards:'8s 8h 8d 7c 9s 9c 10h 6h 7s',bad:['8s 8h 8d','10h 9s 9c'],good:['8s 9s 10h','8h 9c 7c','8d 7s 6h'],
 gen:()=>until(()=>{const v=5+rnd(8),s=R.shuffle([0,1,2,3]),c=[0,1,2].flatMap(i=>{const a=Math.max(2,Math.min(12,v-rnd(3)));return [0,1,2].map(j=>a+j===v?K(v,s[i]):K(a+j,ANY()))});if(!uniq(c))return;const g=greedy(c,3),z=solve(c,3);if(g.some(h=>cat(h)===6)&&weak(z)>=3&&(g.length<3||weak(g)<3))return make(c,3,{sol:z})})},
{id:'sf',t:'ردیف هم‌خال را بشکن',sign:'یک ردیف هم‌خال داری، ولی کارت‌های مانده به درد نمی‌خورند.',act:'ردیف هم‌خال را باز کن و کارت‌هایش را بین دو دست تقسیم کن.',why:'یک دست عالی و یک دست خراب، از دو دست خوب بدتر است.',
 cards:'7s 8s 9s 2s 9h 10d',bad:['7s 8s 9s'],good:['8s 9h 10d','9s 7s 2s'],
 gen:()=>until(()=>{const s=ANY(),v=3+rnd(9),f=[K(v,s),K(v+1,s),K(v+2,s)],c=[...f,...others(f,3)],g=greedy(c,2),z=solve(c,2);if(cat(g[0])===5&&weak(z)>=2&&!z.some(h=>cat(h)>=5)&&(g.length<2||weak(g)<weak(z)))return make(c,2,{sol:z})})},
{id:'end',t:'سرِ درست ردیف را رها کن',sign:'چهار عدد پشت هم داری، مثلاً ۶-۷-۸-۹.',act:'پیش از ساختن بپرس: کدام سر، بالا یا پایین، به دست دیگر کمک می‌کند؟ همان را رها کن.',why:'ردیفِ یک شماره کوچک‌تر کمی ضعیف‌تر است، ولی کارت آزادشده یک دست تازه می‌سازد.',
 cards:'6s 7h 8d 9c Kc 4c',bad:['7h 8d 9c'],good:['6s 7h 8d','9c Kc 4c'],
 gen:()=>until(()=>{const r=run(2+rnd(10),4),c=[...r,...others(r,2)],g=greedy(c,2),z=solve(c,2);if(cat(g[0])===3&&weak(z)>=2&&z.some(h=>cat(h)===3&&h.every(x=>r.includes(x)))&&(g.length<2||weak(g)<2))return make(c,2,{sol:z})})},
{id:'ace',t:'آس را پایین خرج کن',sign:'A، K، Q، J و همراهش ۲ و ۳ داری، ولی فقط یک آس.',act:'A-K-Q نساز. K-Q-J و A-3-2 بساز.',why:'A-3-2 دومین ردیف قوی است و K-Q-J سومین. با یک آس دو دست عالی می‌گیری.',
 cards:'As Kh Qd Jc 3h 2d',bad:['As Kh Qd'],good:['Kh Qd Jc','As 3h 2d'],
 gen:()=>until(()=>{const c=[14,13,12,11,3,2].map(v=>K(v,ANY())),x=run(4+rnd(5)),a=[...c,...x];const g=greedy(a,3),z=solve(a,3);if(uniq(a)&&weak(z)>=3&&(g.length<3||weak(g)<3)&&z.some(h=>h.map(V).sort((p,q)=>p-q).join()==='2,3,14'))return make(a,3,{sol:z})})},
{id:'low',t:'گنج کارت‌های ریز',sign:'۲ و ۳ و ۵ می‌بینی، به‌ویژه اگر دو تا ۲ یا دو تا ۳ باشد.',act:'اول ۵-۳-۲ (رامجی) را بردار، بعد با ۲ و ۳ مانده دنبال آس بگرد.',why:'رامجی از A-K-Q بالاتر است. کارت‌هایی که دیگران بی‌ارزش می‌دانند دو دست بالا می‌سازد.',
 cards:'5h 3s 2d Ac 3d 2s',bad:['3s 3d Ac','2d 2s 5h'],good:['5h 3s 2d','Ac 3d 2s'],
 gen:()=>until(()=>{const c=[14,5,3,3,2,2].map(v=>K(v,ANY()));if(!uniq(c))return;const x=others(c,2);if(x.some(q=>V(q)<7||V(q)===14))return;const a=[...c,...x],ok=hs=>hs.some(h=>[4,5].includes(cat(h))&&h.map(V).sort((p,q)=>p-q).join()==='2,3,5'),z=solve(a,2,hs=>ok(hs)?weak(hs)*1e6+1:0);if(weak(z)>=3&&ok(z))return make(a,2,{sol:z,also:ok,min:3,goal:'یک رامجی ۵-۳-۲ و یک ردیف A-3-2 بساز.'})})},
{id:'same',t:'هم‌عددها را عوض کن',sign:'از یک عدد دو تا داری، مثلاً ۹♠ و ۹♥، و یکی در ردیف نشسته است.',act:'در ردیف جای آن دو را عوض کن. ردیف همان می‌ماند، ولی خالِ درست آزاد می‌شود.',why:'در ردیف معمولی خال مهم نیست، پس این تعویض مجانی است و دست دیگر را زنده می‌کند.',
 cards:'9s 10h Jd 9h Ks 4s',bad:['9s 10h Jd'],good:['9h 10h Jd','9s Ks 4s'],
 gen:()=>until(()=>{const s=ANY(),o=(s+1+rnd(3))%4,v=4+rnd(9),r=run(Math.max(2,Math.min(12,v-rnd(3)))),i=r.findIndex(c=>V(c)===v);if(i<0)return;r[i]=K(v,s);const x=others(r,40).filter(c=>S(c)===s).slice(0,2),tw=K(v,o),c=[...r,tw,...x];if(x.length<2||!uniq(c)||cat(r)!==3||cat([tw,...x]))return;const good=[r.map(q=>q===r[i]?tw:q),[r[i],...x]];if(cat(good[0])===3&&cat(good[1])===2)return make(c,2,{sol:good,start:[r]})})},
{id:'small',t:'هم‌خال را با کارت کوچک بساز',sign:'چهار کارت یک خال داری و بزرگ‌ترینش به ردیف هم می‌خورد.',act:'کارت بزرگ را به ردیف بده و هم‌خال را با سه کارت کوچک‌تر بساز.',why:'هم‌خال به هر حال از ردیف پایین‌تر است. کارت بزرگ در ردیف یک دست کامل اضافه می‌سازد.',
 cards:'Ks 9s 6s 3s Ah Qd',bad:['Ks 9s 6s'],good:['Ah Ks Qd','9s 6s 3s'],
 gen:()=>until(()=>{const s=ANY(),f=others([],52).filter(c=>S(c)===s).slice(0,4).sort((a,b)=>V(b)-V(a)),h=V(f[0]);if(h>13||h<8)return;const c=[...f,K(h+1,(s+1+rnd(3))%4),K(h-1,(s+1+rnd(3))%4)],bad=[f[0],f[1],f[2]];if(!uniq(c)||cat(bad)!==2||cat([f[1],f[2],f[3]])!==2||cat([f[3],c[4],c[5]]))return;return make(c,2,{start:[bad],min:2,sol:[[f[0],c[4],c[5]],[f[1],f[2],f[3]]]})})},
{id:'six',t:'شش هم‌خال، دو دست',sign:'شش کارت از یک خال داری که ردیف نمی‌شود.',act:'بزرگ‌ترین کارت را در یک دست و دومین کارت بزرگ را در دست دیگر بگذار.',why:'هم‌خال اول با کارت بزرگش سنجیده می‌شود. A و K را کنار هم بگذاری، دست دوم بی‌سر می‌ماند.',
 cards:'Ac Kc 10c 8c 6c 4c',bad:['Ac Kc 10c','8c 6c 4c'],good:['Ac 6c 4c','Kc 10c 8c'],
 gen:()=>until(()=>{const s=ANY(),c=others([],52).filter(x=>S(x)===s).slice(0,6).sort((a,b)=>V(b)-V(a));for(let a=0;a<6;a++)for(let b=a+1;b<6;b++)for(let d=b+1;d<6;d++)if(cat([c[a],c[b],c[d]])!==2)return;const top=h=>Math.max(...h.map(V)),ok=hs=>Math.min(...hs.map(top))===V(c[1]);return make(c,2,{min:2,also:ok,sol:[[c[0],c[4],c[5]],[c[1],c[2],c[3]]],goal:'دو هم‌خال بساز که ضعیف‌ترشان هم تا حد ممکن قوی باشد.'})})},
{id:'pair',t:'جفت‌ها را باز کن',sign:'دو جفت پشت هم داری، مثلاً ۸-۸ و ۹-۹.',act:'جفت را باز کن و هر کارتش را به یک ردیف یا هم‌خال جدا بده.',why:'جفت ضعیف‌ترین دست است. اگر عددهای کناری را هم داری، همان کارت‌ها دو ردیف می‌دهند.',
 cards:'8s 8d 9h 9c 7h 10s',bad:['8s 8d 7h','9h 9c 10s'],good:['7h 8s 9h','8d 9c 10s'],
 gen:()=>until(()=>{const v=2+rnd(10),c=[v,v+1,v+1,v+2,v+2,v+3].map(x=>K(x,ANY()));if(!uniq(c))return;const start=[[c[1],c[2],c[0]],[c[3],c[4],c[5]]];return make(c,2,{start,min:3})})},
{id:'spare',t:'آخرین نگاه به کارت‌های اضافه',sign:'دست‌ها را چیده‌ای و دو یا سه کارت بیرون مانده است.',act:'هر کارت اضافه را با تک‌تک دست‌های ضعیف بسنج: جای یکی را بگیرد، دست بالا می‌رود؟',why:'گاهی یک کارت اضافه، جفت را به ردیف یا هم‌خال تبدیل می‌کند.',
 cards:'6h 7s 7d Jc Qd Ks 8c 2h',bad:['Ks Qd Jc','7s 7d 6h'],good:['Ks Qd Jc','6h 7s 8c'],
 gen:()=>until(()=>{const v=2+rnd(10),a=run(v),b=run(2+rnd(11)),i=rnd(3),t=K(V(a[(i+1)%3]),ANY()),c=[...a,...b,t];if(!uniq(c))return;const bad=a.map((q,j)=>j===i?t:q),x=others(c,1),all=[...c,...x];if(cat(bad)!==1||cat(a)<3||cat(b)<3)return;return make(all,2,{start:[b,bad],min:3,sol:[a,b]})})},
{id:'last',t:'دست آخر جفت نماند',sign:'دست‌های اول زیبا شده‌اند و برای آخری فقط یک جفت یا هیچ مانده است.',act:'از آخر به اول فکر کن: برای دست ضعیف سه کارت هم‌خال یا ردیف کنار بگذار، بعد بقیه را بساز.',why:'دست آخر بیشترین امتیاز را دارد. هم‌خال با آس در نوبت پنجم حدود ۷۰٪ می‌برد و جفت آس فقط ۳۱٪.',
 cards:'Qs Js 10s Qh Qd 9h 6h Jd 10c',bad:['Qs Js 10s','Qh Qd Jd'],good:['Qs Js 10c','Qd Jd 10s','Qh 9h 6h'],
 gen:()=>until(()=>{const c=others([],9),g=greedy(c,3),z=solve(c,3);if(weak(z)>=2&&(g.length<3||weak(g)<2))return make(c,3,{sol:z})})},
];
const get=id=>LIST.find(x=>x.id===id);

/* نام ترفندی که از old به now رسیده است */
function label(old,now){
  const sig=h=>h.map(V).sort((a,b)=>a-b).join(), has=(l,f)=>l.some(f), key=h=>[...h].sort((a,b)=>a-b).join();
  const o=old.filter(h=>!now.some(x=>key(x)===key(h))), n=now.filter(h=>!old.some(x=>key(x)===key(h))), a32='2,3,14', ram='2,3,5';
  const usedOld=o.flat(), fresh=n.flat().filter(c=>!usedOld.includes(c));
  if(has(o,h=>cat(h)===6)&&!has(n,h=>cat(h)===6))return 'trail';
  if(has(n,h=>sig(h)===a32)&&has(o,h=>sig(h)==='12,13,14')&&!has(o,h=>sig(h)===a32))return 'ace';
  if(has(n,h=>sig(h)===ram||sig(h)===a32)&&!has(o,h=>sig(h)===ram||sig(h)===a32))return 'low';
  if(has(o,h=>cat(h)===5)&&!has(n,h=>cat(h)===5))return 'sf';
  if(has(n,h=>cat(h)>=3&&has(o,x=>sig(x)===sig(h))))return 'same';
  if(o.length===1&&fresh.length)return 'spare';
  if(has(o,h=>cat(h)===1)&&!has(n,h=>cat(h)===1))return 'pair';
  if(has(o,h=>cat(h)===2)&&has(n,h=>cat(h)===2)&&n.length>1){return n.every(h=>cat(h)===2)?'six':'small'}
  if(fresh.length)return 'spare';
  if(has(o,h=>cat(h)===3)&&has(n,h=>cat(h)===3))return 'end';
  return 'last';
}
const api={LIST,get,cat,weak,solve,passes,label,H,CAT};
if(node)module.exports=api; return api;
})(typeof self==='object'?self:this);
