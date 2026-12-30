'use strict';
/* پایه، ترفندها، استادی؛ هر مرحله باید حل شود */
const Lessons=(()=>{
const {R,C,FA,num,signed,pct,face,mini,name,order,byRank,H,deck,toast,page,alive,samples,store}=U;
/* پیشرفت نسخه قبل با شماره ذخیره می‌شد؛ به شناسه برگردانده می‌شود */
const OLD=['what','rank','hunt','points','five','fourth','break','minus','exam'];
const passed=()=>(store.get().passed||[]).map(x=>typeof x==='number'?OLD[x]:x);
function pass(i){const p=passed(),id=LIST[i].id;if(!p.includes(id))store.set('passed',[...p,id])}
function frame(i,body){
  const v=page(LIST[i].t,list,`${FA(i+1)} از ${FA(LIST.length)}`);
  v.innerHTML=`${LIST[i].trick?'':`<p>${LIST[i].why}</p>`}<div id="work"></div><div id="after"></div>`;
  body(v.querySelector('#work'),msg=>finish(i,v.querySelector('#after'),msg));
}
function finish(i,el,msg){
  pass(i);
  el.innerHTML=`<p class="tip good">${msg||'مرحله تمام شد.'}</p><div class="row" style="margin-top:10px"><button data-r>دوباره</button><button class="main" data-n>${i+1<LIST.length?'مرحله بعد':'فهرست درس‌ها'}</button></div>`;
  el.querySelector('[data-r]').onclick=()=>open(i);
  el.querySelector('[data-n]').onclick=()=>i+1<LIST.length?open(i+1):list();
  el.scrollIntoView({block:'nearest'});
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
  el.innerHTML=`<div id="bd"></div><button class="main" style="width:100%;margin-top:8px" id="chk">بررسی کن</button><p class="tip info" id="fb" hidden style="margin-top:8px"></p>`;
  const b=Builder(el.querySelector('#bd'),cards,{hint,change:()=>{const f=el.querySelector('#fb');if(f)f.hidden=true}});
  el.querySelector('#chk').onclick=()=>{const r=judge(b.hands());const f=el.querySelector('#fb');f.hidden=false;f.className='tip'+(r.ok?' good':'');f.textContent=r.msg;if(r.ok){b.lock();el.querySelector('#chk').hidden=true;done(r.msg)}else f.scrollIntoView({block:'end'})};
}
const fiveDeal=()=>{for(;;){const c=deck().slice(0,17);if(C.method(c).length===5)return c}};

const LIST=[
{id:'what',s:'a',t:'دست چیست؟',why:'هر دست <b>دقیقاً سه کارت</b> است و باید یکی از این‌ها باشد: جفت، هم‌خال (سه کارت یک خال)، ردیف (سه عدد پشت هم)، سه‌تایی (سه عدد برابر) یا رامجی (۵-۳-۲). سه کارت بی‌ربط دست نیست.',
 run:(el,done)=>quiz(el,done,6,()=>{const h=R.shuffle(some(R.rand(2)?6:undefined)),ok=R.power(h)>0;return {ask:'این سه کارت دست است؟',show:`<div class="pick">${h.map(c=>face(c)).join('')}</div>`,options:['بله، دست است','نه، دست نیست'],answer:ok?0:1,why:ok?`این «${name(h)}» است.`:'نه جفت دارد، نه ردیف است و نه هم‌خال.'}},'حالا دست را می‌شناسی.')},
{id:'rank',s:'a',t:'کدام دست قوی‌تر است؟',why:'از قوی به ضعیف: <b>سه‌تایی ← ردیف هم‌خال ← رامجی ۵-۳-۲ ← ردیف ← هم‌خال ← جفت</b>. در ردیف‌ها: A-K-Q اول، بعد A-3-2، بعد K-Q-J. دام بزرگ: رامجی با کارت‌های ریز از A-K-Q هم قوی‌تر است.',
 run:(el,done)=>quiz(el,done,8,n=>{let a,b;const traps=[['5s 3h 2d','As Kh Qd'],['As 2h 3d','Ks Qh Jd'],['As Ks 9s','4s 5h 6d'],['2s 2h 2d','As Ks Qs']];
   if(n%3===0){[a,b]=traps[R.rand(traps.length)].map(H)}else for(;;){a=some(R.rand(6));b=some(R.rand(6));if(R.power(a)!==R.power(b)&&R.power(a)&&R.power(b)&&!a.some(c=>b.includes(c)))break}
   if(R.rand(2))[a,b]=[b,a];const w=R.power(a)>R.power(b)?0:1,hs=[a,b];return {ask:'کدام دست می‌برد؟',options:hs.map(mini),answer:w,why:`${name(hs[w])} از ${name(hs[1-w])}${name(a)===name(b)?' دیگر (با کارت بزرگ‌تر)':''} قوی‌تر است.`}},'ترتیب قدرت را بلدی.')},
{id:'hunt',s:'a',t:'دست پنهان را پیدا کن',why:'بیشتر امتیازها از دست‌هایی می‌رود که دیده نمی‌شوند. عادت کن هر بار به این ترتیب بگردی: <b>۵-۳-۲، سه‌تایی، ردیف هم‌خال، ردیف</b>. سه کارتی را لمس کن که قوی‌ترین دست ممکن را می‌سازد.',
 run:(el,done)=>{let found=0;const next=()=>{let cards,top;for(;;){cards=deck().slice(0,9);const T=C.triples(cards);if(!T.length)continue;top=T[0];const want=[p=>p===40000,p=>p>=50000&&p<60000,p=>p===30013.5||p===40000,p=>p>=50000&&p<60000][found];if(want(top.p))break}
   let sel=[],wrong=0;const draw=(lit=[])=>{el.innerHTML=`<p class="sub">پیدا شده: ${FA(found)} از ۴</p><div class="pick" style="margin-top:16px">${byRank(cards).map(c=>U.tap(c,sel.includes(c),lit.includes(c))).join('')}</div><p class="say"></p>`};
   draw();el.onclick=e=>{const c=e.target.closest('[data-c]');if(!c||sel.length===3)return;const n=+c.dataset.c;sel=sel.includes(n)?sel.filter(x=>x!==n):[...sel,n];draw();
     if(sel.length<3)return;const s=el.querySelector('.say');
     if(R.power(sel)===top.p){found++;s.textContent=`آفرین: ${name(sel)}`;el.onclick=null;if(found===4)done('چشم تو حالا دست‌های پنهان را می‌بیند.');else setTimeout(()=>el.isConnected&&next(),1100)}
     else{wrong++;const msg=R.power(sel)?`این ${name(sel)} است، ولی قوی‌تر از آن هم هست.`:'این دست نیست.';sel=[];draw(wrong>=2?top.h.slice(0,wrong-1):[]);el.querySelector('.say').textContent=msg+(wrong>=2?' کارت روشن کمکت می‌کند.':'')}}};next()}},
{id:'points',s:'a',t:'امتیاز کجاست؟',why:'نوبت اول ۱ امتیاز دارد و نوبت پنجم ۵ امتیاز. <b>نوبت چهارم و پنجم با هم ۹ امتیاز از ۱۵ امتیاز</b> است. پس چیدمانی که «دست اول قوی» دارد اغلب بازنده است. دو چیدمان از یک دست می‌بینی؛ پرسودتر را انتخاب کن.',
 run:async(el,done)=>{const live=alive();let right=0;
   const next=async()=>{el.innerHTML='<p class="sub">در حال ساختن یک مثال واقعی…</p>';let cards,S,a,b;
     for(;;){cards=deck().slice(0,17);S=await samples(cards,null,'normal',250);const r=C.solve(cards,S,{dealer:0});a=r.best;b=C.evaluate(R.arrange(cards),S,0);if(a.net-b.net>2.5)break;await new Promise(r=>setTimeout(r,20))}
     if(!live())return;const swap=R.rand(2),two=swap?[b,a]:[a,b],ans=swap?1:0;let answered=false;
     el.innerHTML=`<p class="sub">پاسخ درست: ${FA(right)} از ۳</p>${two.map((x,k)=>`<button class="opt" data-o="${k}" style="margin-top:8px"><b>چیدمان ${k?'دوم':'اول'}</b>${x.hands.map((h,i)=>`<div class="cmp"><b>${FA(i+1)}</b>${mini(h)}<span class="n">${name(h)}</span></div>`).join('')}</button>`).join('')}<div class="x"></div>`;
     el.onclick=e=>{const o=e.target.closest('[data-o]');if(!o||answered)return;answered=true;const ok=+o.dataset.o===ans;if(ok)right++;el.querySelectorAll('[data-o]')[ans].classList.add('right');if(!ok)o.classList.add('wrong');
       const x=el.querySelector('.x');x.innerHTML=`<p class="tip${ok?' good':''}" style="margin:10px 0">${ok?'درست. ':'نه. '}خالص چیدمان بهتر ${signed(a.net)} و دیگری ${signed(b.net)} است. شانس بردن نوبت چهارم: ${pct(a.win[3])} در برابر ${pct(b.win[3])}؛ نوبت پنجم: ${pct(a.win[4])} در برابر ${pct(b.win[4])}.</p>`+(right<3?'<button class="main" style="width:100%">مثال بعد</button>':'');
       if(right>=3){el.onclick=null;done('حالا می‌دانی که امتیاز در دست‌های آخر است.')}else x.querySelector('button').onclick=ev=>{ev.stopPropagation();next()};x.scrollIntoView({block:'end'})}};
   next()}},
...Tricks.LIST.map(x=>({id:x.id,s:'b',t:x.t,trick:x,run:(el,done)=>trick(el,done,x)})),
{id:'five',s:'c',t:'قانون اول: پنج دست کامل',why:'دست خالی یعنی آن نوبت را مفت داده‌ای. این ۱۷ کارت پنج دست می‌دهد. <b>اول ردیف‌ها و هم‌خال‌ها را بشمار</b> و کارت دستی را خرج نکن که دو دست دیگر را خراب می‌کند.',
 run:(el,done)=>building(el,done,fiveDeal(),h=>h.length===5?{ok:1,msg:'هر پنج دست را ساختی.'}:{msg:`${FA(h.length)} دست ساختی؛ پنج دست ممکن است. جفت‌ها را بشکن و دنبال ردیف و هم‌خال بگرد.`},'هدف: هر پنج خانه پر شود.')},
{id:'fourth',s:'c',t:'قانون طلایی: دست چهارم',why:'بعد از پنج دست، <b>دست چهارم را تا می‌توانی قوی کن، بعد دست پنجم را</b>. حتی اگر دست اول و دوم ضعیف شوند. همین قانون ساده در شبیه‌سازی حدود ۲ امتیاز در هر دور بیشتر از «اول قوی‌ترین دست» آورد.',
 run:(el,done)=>{let cards,m;for(;;){cards=fiveDeal();m=C.method(cards);const g=R.arrange(cards);if(!g[3]||R.power(m[3])>R.power(g[3])+100)break}
   building(el,done,cards,h=>{if(h.length<5)return {msg:'اول هر پنج دست را بساز.'};const p=R.power(h[3]),t=R.power(m[3]);if(p>=t)return {ok:1,msg:`عالی. دست چهارم تو «${name(h[3])}» است و قوی‌تر از آن با پنج دست ممکن نیست.`};return {msg:`دست چهارم تو «${name(h[3])}» است. می‌شود آن را «${name(m[3])}» کرد. یکی از دست‌های اول یا دوم را باز کن و کارت‌هایش را به دست چهارم بده.`}},'دست چهارم را هرچه قوی‌تر کن.')}},
{id:'break',s:'c',t:'شکستن دست قوی',why:'سخت‌ترین ترفند: <b>سه‌تایی یا بهترین دست را عمداً بشکن</b>. این دست سه تا ۲ دارد. اگر سه‌تایی‌شان کنی، خالص تو −۵٫۸ است. چیدمانی بساز که دست‌های چهارم و پنجم آن بسیار قوی باشد.',
 run:(el,done)=>{const cards=[29,26,11,1,0,37,18,48,35,14,51,20,8,47,39,10,45];
   building(el,done,cards,h=>{if(h.length<5)return {msg:'هر پنج دست را بساز.'};const ok=R.power(h[3])>=30000&&R.power(h[4])>=20000&&!h.some(x=>x.every(c=>R.V(c)===2));
     return ok?{ok:1,msg:'درست. ۲ها را پخش کردی و دست‌های آخر قوی شد.'}:{msg:'هنوز نه. ۲ها را جدا کن: یکی با ۵ و ۳ رامجی می‌شود و یکی با A و ۳ ردیف. سومی در یک هم‌خال می‌نشیند. دست چهارم باید ردیف و پنجم دست‌کم هم‌خال شود.'}},'سه‌تایی ۲ را نساز.')}},
{id:'minus',s:'c',t:'منفی بزنم یا بازی کنم؟',why:'با منفی ۳ امتیاز می‌دهی (بار بعد ۵، بعد ۷) و <b>دو حریف هیچ امتیازی نمی‌گیرند</b>. منفی وقتی درست است که انتظار داری از میانگین حریف‌ها بیش از ۳ امتیاز عقب بمانی، و هنوز کسی «آماده» نزده است.',
 run:(el,done)=>{let right=0,used=new Set();
   const next=()=>{const want=R.rand(2);let k;do k=R.rand(MINUS.length);while(used.has(k)||(MINUS[k][1]<-3?1:0)!==want);used.add(k);if(used.size>30)used=new Set([k]);
     const [hands,net]=MINUS[k],ans=net<-3?1:0;let answered=false;
     el.innerHTML=`<p class="sub">پاسخ درست: ${FA(right)} از ۴ (حریف قوی، منفی اول: ۳ امتیاز)</p><p>بهترین چیدمان این دست:</p>${hands.map((h,i)=>`<div class="cmp" style="margin-top:4px"><b>${FA(i+1)}</b>${mini(h)}<span class="n">${name(h)}</span></div>`).join('')}<div class="row" style="margin-top:10px"><button data-o="0">بازی می‌کنم</button><button data-o="1">منفی می‌زنم</button></div><div class="x"></div>`;
     el.onclick=e=>{const o=e.target.closest('[data-o]');if(!o||answered)return;answered=true;const ok=+o.dataset.o===ans;if(ok)right++;
       const x=el.querySelector('.x');x.innerHTML=`<p class="tip${ok?' good':''}" style="margin:10px 0">${ok?'درست. ':'نه. '}خالص مورد انتظار با بازی ${signed(net)} است و با منفی −۳. ${ans?'منفی بهتر است.':'بازی بهتر است.'}</p>`+(right<4?'<button class="main" style="width:100%">دست بعد</button>':'');
       if(right>=4){el.onclick=null;done('وقت منفی را می‌شناسی.')}else x.querySelector('button').onclick=ev=>{ev.stopPropagation();next()};x.scrollIntoView({block:'end'})}};
   next()}},
{id:'exam',s:'c',t:'امتحان استادی',why:'یک دست کامل، بدون کمک، در ۵ دقیقه مثل بازی واقعی. برای قبولی باید به چیدمان کامپیوتر <b>کمتر از ۱ امتیاز</b> فاصله داشته باشی.',
 run:(el,done)=>Practice.hand(el,{exam:true,onPass:()=>done('استاد رامجی شدی.')})},
];
function open(i){frame(i,(el,done)=>LIST[i].run(el,done))}
function list(){
  const P=passed(),v=page('درس‌ها',App.home,`${FA(P.length)} از ${FA(LIST.length)}`);
  v.innerHTML=[['a','پایه'],['b','ترفندهای جور کردن'],['c','استادی']].map(([s,t])=>{const L=LIST.filter(l=>l.s===s);
    return `<div class="sec"><h2>${t}</h2><span class="sub">${FA(L.filter(l=>P.includes(l.id)).length)} از ${FA(L.length)}</span></div><div class="path">${L.map((l,k)=>`<button data-l="${LIST.indexOf(l)}" class="${P.includes(l.id)?'done':''}"><i>${P.includes(l.id)?'✓':FA(k+1)}</i><span>${l.t}</span></button>`).join('')}</div>`}).join('')+'<button class="main" data-mix>گشت ترفندها: تمرین درهم</button>';
  v.onclick=e=>{const b=e.target.closest('[data-l]');if(b)open(+b.dataset.l);else if(e.target.closest('[data-mix]'))mix()};
}
const byId=id=>open(LIST.findIndex(l=>l.id===id));

/* ---------- ترفند: نشانه و نمونه، بعد سه تمرین روی میز کوچک ---------- */
const group=h=>`<div class="g">${mini(h)}<span>${name(h)}</span></div>`;
function beforeAfter(cards,bad,good,t1='چیدن معمول',t2='با ترفند'){
  const rest=hs=>cards.filter(c=>!hs.flat().includes(c)), left=l=>l.length?`<div class="g left"><span class="cs">${l.slice(0,4).map(c=>face(c,1)).join('')}</span><span>بیرون ماند</span></div>`:'';
  return `<div class="ba"><div class="no"><h3>${t1}</h3>${bad.map(group).join('')}${left(rest(bad))}</div><div class="yes"><h3>${t2}</h3>${good.map(group).join('')}${left(rest(good))}</div></div>`;
}
const card=x=>`<dl class="rule"><dt>نشانه</dt><dd>${x.sign}</dd><dt>کار</dt><dd><b>${x.act}</b></dd><dt>چرا</dt><dd>${x.why}</dd></dl>`;
function trick(el,done,x){
  const T=Tricks,h=l=>l.map(T.H);
  el.innerHTML=`${card(x)}${beforeAfter(T.H(x.cards),h(x.bad),h(x.good))}<button class="main" data-s>حالا خودت: ۳ تمرین</button>`;
  el.querySelector('[data-s]').onclick=()=>{let ok=0;const next=()=>{scrollTo(0,0);puzzle(el,x,x.gen(),{dots:[ok,3],reveal:true,done:()=>{ok++;if(ok>=3)done(`«${x.t}» را یاد گرفتی.`);else setTimeout(()=>el.isConnected&&next(),1300)}})};next()};
}
/* یک تمرین: با پر شدن خانه‌ها خودش بررسی می‌کند */
function puzzle(el,x,z,o){
  const T=Tricks;let solved=false,hints=0,clean=true;
  el.innerHTML=`${o.dots?`<div class="dots">${Array.from({length:o.dots[1]},(_,i)=>`<i class="${i<o.dots[0]?'on':''}"></i>`).join('')}</div>`:''}<h2>${z.goal}</h2>${z.start?'<p class="sub">چیدمان آغازین بد است. دستی را باز کن و درستش کن.</p>':''}<div id="bd"></div><p class="tip info" id="fb" role="status">${o.reveal?x.act:'کدام ترفند این‌جا جواب می‌دهد؟'}</p><button data-h>راهنمایی</button>`;
  const fb=el.querySelector('#fb'),tell=(t,good)=>{fb.className='tip'+(good?' good':' bad');fb.innerHTML=t};
  const check=hs=>{
    if(solved||hs.length<z.k||!armed)return;
    if(T.passes(z,hs)){solved=true;b.lock();b.light([]);b.talk('');el.querySelector('[data-h]').hidden=true;tell(`آفرین! ${hs.map(name).join(' و ')}${o.reveal?'':`. ترفند: ${x.t}`}`,1);o.done(clean);return}
    const w=T.weak(hs);tell(w>=z.min?'نزدیک شدی، ولی هدف بالا هنوز کامل نیست.':`ضعیف‌ترین دست تو «${T.CAT[w]}» است و باید دست‌کم «${T.CAT[z.min]}» شود. یک دست را باز کن.`);clean=false;
  };
  let armed=false;const b=Builder(el.querySelector('#bd'),z.cards,{slots:z.k,hint:'کارت را لمس کنید یا بکشید',change:hs=>check(hs)});
  if(z.start)b.set(z.start);
  armed=true;
  el.querySelector('[data-h]').onclick=()=>{clean=false;hints++;const s=order(z.sol);
    if(hints===1){b.light(s[s.length-1]);tell(`${o.reveal?'':`ترفند: «${x.t}». `}کارت‌های روشن با هم «${name(s[s.length-1])}» می‌شوند.`)}
    else{b.light([]);b.set(s)}};
}
/* گشت: نام ترفند گفته نمی‌شود؛ ترفندهای ضعیف بیشتر می‌آید */
function mix(){
  let run=0,last='';
  const next=()=>{const v=page('گشت ترفندها',list,`پشت سر هم: ${FA(run)}`);v.innerHTML='<div id="work"></div><button class="main" id="nx" hidden>بعدی</button>';
    const miss=store.get().miss||{},bag=Tricks.LIST.filter(x=>x.id!==last).flatMap(x=>Array(1+Math.min(4,miss[x.id]||0)).fill(x)),x=bag[R.rand(bag.length)];last=x.id;
    puzzle(v.querySelector('#work'),x,x.gen(),{done:clean=>{run=clean?run+1:0;note(x.id,clean?-1:1);$side(run);const n=v.querySelector('#nx');n.hidden=false;n.onclick=next;n.scrollIntoView({block:'nearest'})}})};
  next();
}
const $side=n=>{U.$('side').textContent=`پشت سر هم: ${FA(n)}`};
/* شمارش ضعف‌ها: کارنامه و گشت آن را پر می‌کنند */
function note(id,d){const m={...(store.get().miss||{})};m[id]=Math.max(0,Math.min(9,(m[id]||0)+d));store.set('miss',m)}
const worst=()=>{const m=store.get().miss||{};return Object.keys(m).filter(k=>m[k]>1&&Tricks.get(k)).sort((a,b)=>m[b]-m[a])[0]};
return {list,open,byId,mix,note,worst,passed,group,beforeAfter,LIST,count:LIST.length};
})();
