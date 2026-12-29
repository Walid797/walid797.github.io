'use strict';
/* نه مرحله؛ هر مرحله باید حل شود */
const Lessons=(()=>{
const {R,C,FA,num,signed,pct,face,mini,name,order,byRank,H,deck,toast,page,alive,samples,store}=U;
const passed=()=>store.get().passed||[];
function pass(i){const p=passed();if(!p.includes(i))store.set('passed',[...p,i])}
function frame(i,body){
  const v=page(LIST[i].t,list,`${FA(i+1)} از ${FA(LIST.length)}`);
  v.innerHTML=`<p>${LIST[i].why}</p><div id="work"></div><div id="after"></div>`;
  body(v.querySelector('#work'),msg=>finish(i,v.querySelector('#after'),msg));
}
function finish(i,el,msg){
  pass(i);
  el.innerHTML=`<p class="tip good">${msg||'مرحله تمام شد.'}</p><div class="row" style="margin-top:10px"><button data-r>دوباره</button><button class="main" data-n>${i+1<LIST.length?'مرحله بعد':'فهرست درس‌ها'}</button></div>`;
  el.querySelector('[data-r]').onclick=()=>open(i);
  el.querySelector('[data-n]').onclick=()=>i+1<LIST.length?open(i+1):list();
  el.scrollIntoView({block:'end'});
}
/* پرسش چندگزینه‌ای پشت سر هم؛ با need پاسخ درست تمام می‌شود */
function quiz(el,done,need,make,msg){
  let right=0;
  function next(){
    const q=make(right);
    el.innerHTML=`<p class="sub">پاسخ درست: ${FA(right)} از ${FA(need)}</p><h2>${q.ask}</h2>${q.show||''}<div style="display:flex;flex-direction:column;gap:8px;margin-top:8px">${q.options.map((o,k)=>`<button class="opt" data-o="${k}">${o}</button>`).join('')}</div><div class="x"></div>`;
    let answered=false;
    el.onclick=e=>{const b=e.target.closest('[data-o]');if(!b||answered)return;answered=true;const k=+b.dataset.o,ok=k===q.answer;
      el.querySelectorAll('[data-o]')[q.answer].classList.add('right');if(!ok)b.classList.add('wrong');if(ok)right++;
      const x=el.querySelector('.x');x.innerHTML=`<p class="tip${ok?' good':''}" style="margin:10px 0">${ok?'درست. ':'نه. '}${q.why}</p>`+(right<need?'<button class="main" style="width:100%" data-go>پرسش بعد</button>':'');
      if(right>=need){el.onclick=null;done(msg)}else x.querySelector('[data-go]').onclick=ev=>{ev.stopPropagation();next()};
      x.scrollIntoView({block:'end'})};
  }
  next();
}
const TYPES=[()=>{const s=R.rand(4),v=R.rand(13);return [v,(v+13)].length&&[s*13+v,((s+1)%4)*13+v,((s+2)%4)*13+v]},
 ()=>{const s=R.rand(4),v=R.rand(11);return [s*13+v,s*13+v+1,s*13+v+2]},
 ()=>{const v=R.rand(11),s=R.rand(4);return [s*13+v,((s+1)%4)*13+v+1,((s+2)%4)*13+v+2]},
 ()=>[R.rand(4)*13+3,((R.rand(4)))*13+1,R.rand(4)*13+0],
 ()=>{const d=deck().filter(c=>R.S(c)===0);return d.slice(0,3)},
 ()=>{const v=R.rand(13),o=(v+1+R.rand(12))%13;return [v,13+v,26+o]},
 ()=>deck().slice(0,3)];
const some=t=>TYPES[t===undefined?R.rand(TYPES.length):t]();

/* قاعده دست چهارم و ساختن کامل */
function building(el,done,cards,judge,hint){
  el.innerHTML=`<div id="bd"></div><button class="main" style="width:100%;margin-top:8px" id="chk">بررسی کن</button><p class="tip" id="fb" hidden style="margin-top:8px"></p>`;
  const b=Builder(el.querySelector('#bd'),cards,{hint,change:()=>{const f=el.querySelector('#fb');if(f)f.hidden=true}});
  el.querySelector('#chk').onclick=()=>{const r=judge(b.hands());const f=el.querySelector('#fb');f.hidden=false;f.className='tip'+(r.ok?' good':'');f.textContent=r.msg;if(r.ok){b.lock();el.querySelector('#chk').hidden=true;done(r.msg)}else f.scrollIntoView({block:'end'})};
}
const fiveDeal=()=>{for(;;){const c=deck().slice(0,17);if(C.method(c).length===5)return c}};

const LIST=[
{t:'دست چیست؟',why:'هر دست <b>دقیقاً سه کارت</b> است و باید یکی از این‌ها باشد: جفت، هم‌خال (سه کارت یک خال)، ردیف (سه عدد پشت هم)، سه‌تایی (سه عدد برابر) یا رامجی (۵-۳-۲). سه کارت بی‌ربط دست نیست.',
 run:(el,done)=>quiz(el,done,6,()=>{const h=R.shuffle(some(R.rand(2)?6:undefined)),ok=R.power(h)>0;return {ask:'این سه کارت دست است؟',show:`<div class="pick">${h.map(c=>face(c)).join('')}</div>`,options:['بله، دست است','نه، دست نیست'],answer:ok?0:1,why:ok?`این «${name(h)}» است.`:'نه جفت دارد، نه ردیف است و نه هم‌خال.'}},'حالا دست را می‌شناسی.')},
{t:'کدام دست قوی‌تر است؟',why:'از قوی به ضعیف: <b>سه‌تایی ← ردیف هم‌خال ← رامجی ۵-۳-۲ ← ردیف ← هم‌خال ← جفت</b>. در ردیف‌ها: A-K-Q اول، بعد A-3-2، بعد K-Q-J. دام بزرگ: رامجی با کارت‌های ریز از A-K-Q هم قوی‌تر است.',
 run:(el,done)=>quiz(el,done,8,n=>{let a,b;const traps=[['5s 3h 2d','As Kh Qd'],['As 2h 3d','Ks Qh Jd'],['As Ks 9s','4s 5h 6d'],['2s 2h 2d','As Ks Qs']];
   if(n%3===0){[a,b]=traps[R.rand(traps.length)].map(H)}else for(;;){a=some(R.rand(6));b=some(R.rand(6));if(R.power(a)!==R.power(b)&&R.power(a)&&R.power(b)&&!a.some(c=>b.includes(c)))break}
   if(R.rand(2))[a,b]=[b,a];const w=R.power(a)>R.power(b)?0:1,hs=[a,b];return {ask:'کدام دست می‌برد؟',options:hs.map(mini),answer:w,why:`${name(hs[w])} از ${name(hs[1-w])}${name(a)===name(b)?' دیگر (با کارت بزرگ‌تر)':''} قوی‌تر است.`}},'ترتیب قدرت را بلدی.')},
{t:'دست پنهان را پیدا کن',why:'بیشتر امتیازها از دست‌هایی می‌رود که دیده نمی‌شوند. عادت کن هر بار به این ترتیب بگردی: <b>۵-۳-۲، سه‌تایی، ردیف هم‌خال، ردیف</b>. سه کارتی را لمس کن که قوی‌ترین دست ممکن را می‌سازد.',
 run:(el,done)=>{let found=0;const next=()=>{let cards,top;for(;;){cards=deck().slice(0,9);const T=C.triples(cards);if(!T.length)continue;top=T[0];const want=[p=>p===40000,p=>p>=50000&&p<60000,p=>p===30013.5||p===40000,p=>p>=50000&&p<60000][found];if(want(top.p))break}
   let sel=[],wrong=0;const draw=(lit=[])=>{el.innerHTML=`<p class="sub">پیدا شده: ${FA(found)} از ۴</p><div class="pick" style="margin-top:16px">${byRank(cards).map(c=>U.tap(c,sel.includes(c),lit.includes(c))).join('')}</div><p class="say"></p>`};
   draw();el.onclick=e=>{const c=e.target.closest('[data-c]');if(!c||sel.length===3)return;const n=+c.dataset.c;sel=sel.includes(n)?sel.filter(x=>x!==n):[...sel,n];draw();
     if(sel.length<3)return;const s=el.querySelector('.say');
     if(R.power(sel)===top.p){found++;s.textContent=`آفرین: ${name(sel)}`;el.onclick=null;if(found===4)done('چشم تو حالا دست‌های پنهان را می‌بیند.');else setTimeout(()=>el.isConnected&&next(),1100)}
     else{wrong++;const msg=R.power(sel)?`این ${name(sel)} است، ولی قوی‌تر از آن هم هست.`:'این دست نیست.';sel=[];draw(wrong>=2?top.h.slice(0,wrong-1):[]);el.querySelector('.say').textContent=msg+(wrong>=2?' کارت روشن کمکت می‌کند.':'')}}};next()}},
{t:'امتیاز کجاست؟',why:'نوبت اول ۱ امتیاز دارد و نوبت پنجم ۵ امتیاز. <b>نوبت چهارم و پنجم با هم ۹ امتیاز از ۱۵ امتیاز</b> است. پس چیدمانی که «دست اول قوی» دارد اغلب بازنده است. دو چیدمان از یک دست می‌بینی؛ پرسودتر را انتخاب کن.',
 run:async(el,done)=>{const live=alive();let right=0;
   const next=async()=>{el.innerHTML='<p class="sub">در حال ساختن یک مثال واقعی…</p>';let cards,S,a,b;
     for(;;){cards=deck().slice(0,17);S=await samples(cards,null,'normal',250);const r=C.solve(cards,S,{dealer:0});a=r.best;b=C.evaluate(R.arrange(cards),S,0);if(a.net-b.net>2.5)break;await new Promise(r=>setTimeout(r,20))}
     if(!live())return;const swap=R.rand(2),two=swap?[b,a]:[a,b],ans=swap?1:0;let answered=false;
     el.innerHTML=`<p class="sub">پاسخ درست: ${FA(right)} از ۳</p>${two.map((x,k)=>`<button class="opt" data-o="${k}" style="margin-top:8px"><b>چیدمان ${k?'دوم':'اول'}</b>${x.hands.map((h,i)=>`<div class="cmp"><b>${FA(i+1)}</b>${mini(h)}<span class="n">${name(h)}</span></div>`).join('')}</button>`).join('')}<div class="x"></div>`;
     el.onclick=e=>{const o=e.target.closest('[data-o]');if(!o||answered)return;answered=true;const ok=+o.dataset.o===ans;if(ok)right++;el.querySelectorAll('[data-o]')[ans].classList.add('right');if(!ok)o.classList.add('wrong');
       const x=el.querySelector('.x');x.innerHTML=`<p class="tip${ok?' good':''}" style="margin:10px 0">${ok?'درست. ':'نه. '}خالص چیدمان بهتر ${signed(a.net)} و دیگری ${signed(b.net)} است. شانس بردن نوبت چهارم: ${pct(a.win[3])} در برابر ${pct(b.win[3])}؛ نوبت پنجم: ${pct(a.win[4])} در برابر ${pct(b.win[4])}.</p>`+(right<3?'<button class="main" style="width:100%">مثال بعد</button>':'');
       if(right>=3){el.onclick=null;done('حالا می‌دانی که امتیاز در دست‌های آخر است.')}else x.querySelector('button').onclick=ev=>{ev.stopPropagation();next()};x.scrollIntoView({block:'end'})}};
   next()}},
{t:'قانون اول: پنج دست کامل',why:'دست خالی یعنی آن نوبت را مفت داده‌ای. این ۱۷ کارت پنج دست می‌دهد. <b>اول ردیف‌ها و هم‌خال‌ها را بشمار</b> و کارت دستی را خرج نکن که دو دست دیگر را خراب می‌کند.',
 run:(el,done)=>building(el,done,fiveDeal(),h=>h.length===5?{ok:1,msg:'هر پنج دست را ساختی.'}:{msg:`${FA(h.length)} دست ساختی؛ پنج دست ممکن است. جفت‌ها را بشکن و دنبال ردیف و هم‌خال بگرد.`},'هدف: هر پنج خانه پر شود.')},
{t:'قانون طلایی: دست چهارم',why:'بعد از پنج دست، <b>دست چهارم را تا می‌توانی قوی کن، بعد دست پنجم را</b>. حتی اگر دست اول و دوم ضعیف شوند. همین قانون ساده در شبیه‌سازی حدود ۲ امتیاز در هر دور بیشتر از «اول قوی‌ترین دست» آورد.',
 run:(el,done)=>{let cards,m;for(;;){cards=fiveDeal();m=C.method(cards);const g=R.arrange(cards);if(!g[3]||R.power(m[3])>R.power(g[3])+100)break}
   building(el,done,cards,h=>{if(h.length<5)return {msg:'اول هر پنج دست را بساز.'};const p=R.power(h[3]),t=R.power(m[3]);if(p>=t)return {ok:1,msg:`عالی. دست چهارم تو «${name(h[3])}» است و قوی‌تر از آن با پنج دست ممکن نیست.`};return {msg:`دست چهارم تو «${name(h[3])}» است. می‌شود آن را «${name(m[3])}» کرد. یکی از دست‌های اول یا دوم را باز کن و کارت‌هایش را به دست چهارم بده.`}},'دست چهارم را هرچه قوی‌تر کن.')}},
{t:'شکستن دست قوی',why:'سخت‌ترین ترفند: <b>سه‌تایی یا بهترین دست را عمداً بشکن</b>. این دست سه تا ۲ دارد. اگر سه‌تایی‌شان کنی، خالص تو −۵٫۸ است. چیدمانی بساز که دست‌های چهارم و پنجم آن بسیار قوی باشد.',
 run:(el,done)=>{const cards=[29,26,11,1,0,37,18,48,35,14,51,20,8,47,39,10,45];
   building(el,done,cards,h=>{if(h.length<5)return {msg:'هر پنج دست را بساز.'};const ok=R.power(h[3])>=30000&&R.power(h[4])>=20000&&!h.some(x=>x.every(c=>R.V(c)===2));
     return ok?{ok:1,msg:'درست. ۲ها را پخش کردی و دست‌های آخر قوی شد.'}:{msg:'هنوز نه. ۲ها را جدا کن: یکی با ۵ و ۳ رامجی می‌شود و یکی با A و ۳ ردیف. سومی در یک هم‌خال می‌نشیند. دست چهارم باید ردیف و پنجم دست‌کم هم‌خال شود.'}},'سه‌تایی ۲ را نساز.')}},
{t:'منفی بزنم یا بازی کنم؟',why:'با منفی ۳ امتیاز می‌دهی (بار بعد ۵، بعد ۷) و <b>دو حریف هیچ امتیازی نمی‌گیرند</b>. منفی وقتی درست است که انتظار داری از میانگین حریف‌ها بیش از ۳ امتیاز عقب بمانی، و هنوز کسی «آماده» نزده است.',
 run:(el,done)=>{let right=0,used=new Set();
   const next=()=>{const want=R.rand(2);let k;do k=R.rand(MINUS.length);while(used.has(k)||(MINUS[k][1]<-3?1:0)!==want);used.add(k);if(used.size>30)used=new Set([k]);
     const [hands,net]=MINUS[k],ans=net<-3?1:0;let answered=false;
     el.innerHTML=`<p class="sub">پاسخ درست: ${FA(right)} از ۴ · حریف قوی، منفی اول (۳ امتیاز)</p><p>بهترین چیدمان این دست:</p>${hands.map((h,i)=>`<div class="cmp" style="margin-top:4px"><b>${FA(i+1)}</b>${mini(h)}<span class="n">${name(h)}</span></div>`).join('')}<div class="row" style="margin-top:10px"><button data-o="0">بازی می‌کنم</button><button data-o="1">منفی می‌زنم</button></div><div class="x"></div>`;
     el.onclick=e=>{const o=e.target.closest('[data-o]');if(!o||answered)return;answered=true;const ok=+o.dataset.o===ans;if(ok)right++;
       const x=el.querySelector('.x');x.innerHTML=`<p class="tip${ok?' good':''}" style="margin:10px 0">${ok?'درست. ':'نه. '}خالص مورد انتظار با بازی ${signed(net)} است و با منفی −۳. ${ans?'منفی بهتر است.':'بازی بهتر است.'}</p>`+(right<4?'<button class="main" style="width:100%">دست بعد</button>':'');
       if(right>=4){el.onclick=null;done('وقت منفی را می‌شناسی.')}else x.querySelector('button').onclick=ev=>{ev.stopPropagation();next()};x.scrollIntoView({block:'end'})}};
   next()}},
{t:'امتحان استادی',why:'یک دست کامل، بدون کمک، در ۵ دقیقه مثل بازی واقعی. برای قبولی باید به چیدمان کامپیوتر <b>کمتر از ۱ امتیاز</b> فاصله داشته باشی.',
 run:(el,done)=>Practice.hand(el,{exam:true,onPass:()=>done('استاد رامجی شدی.')})},
];
function open(i){frame(i,(el,done)=>LIST[i].run(el,done))}
function list(){
  const v=page('درس‌ها',App.home,`${FA(passed().length)} از ${FA(LIST.length)}`);
  v.innerHTML=`<div class="path">${LIST.map((l,i)=>`<button data-l="${i}" class="${passed().includes(i)?'done':''}"><i>${passed().includes(i)?'✓':FA(i+1)}</i><span>${l.t}</span></button>`).join('')}</div>`;
  v.onclick=e=>{const b=e.target.closest('[data-l]');if(b)open(+b.dataset.l)};
}
return {list,open,passed,count:LIST.length};
})();
