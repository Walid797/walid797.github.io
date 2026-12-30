'use strict';
const Practice=(()=>{
const {R,C,$,FA,num,signed,pct,face,mini,name,order,toast,sheet,page,alive,samples,store}=U;
const style=()=>store.get().style||'normal';
let timer=0;

/* یک دست تمرین: چیدن، کمک، کارنامه، تماشای بازی */
function hand(el,opt={}){
  clearInterval(timer);
  let D=opt.deal;if(!D)do D=R.deal(R.rand(3));while(D.four>=0);
  const cards=D.all[0], live=alive(), who=D.owner===0?'مال تو':'دست حریف '+(D.owner===1?'اول':'دوم');
  let solved=null,W=null,helped=!!opt.deal;
  const live1=()=>!opt.exam&&store.get().live!==0;
  const solve=()=>{
    if(!solved)solved=(async()=>{const S=await samples(cards,D.owner?{seat:D.owner,card:D.field}:null,style(),style()==='pro'?150:400);await new Promise(r=>setTimeout(r,20));const r=C.solve(cards,S,{dealer:D.dealer});r.samples=S;W=C.table(S);if(live())b.badge();return r})();
    return solved;
  };
  el.innerHTML=`<div id="bd"></div><div class="row" style="margin-top:10px">${opt.exam?'':'<button id="help">مربی</button>'}<button id="end" class="main" style="flex:2"></button></div>${opt.exam?'':'<button class="link" id="lv" style="margin-top:10px"></button>'}`;
  const b=Builder(el.querySelector('#bd'),cards,{
    top:`<span>ورق زمین</span>${face(D.field,1)}<span>${who}</span><span id="clock"></span>`,
    odds:(i,p)=>W&&live1()?' '+pct(W[i](p)):'',
    change:(h,st)=>{const e=el.querySelector('#end');if(e){e.disabled=!st.ok;e.textContent=st.label}}});
  const lv=el.querySelector('#lv');
  if(lv){const show=()=>lv.textContent=live1()?'شانس بردن زیر دست‌ها: روشن':'شانس بردن زیر دست‌ها: خاموش';show();lv.onclick=()=>{store.set('live',live1()?0:1);show();b.badge()}}
  const end=Date.now()+300000, tick=()=>{const c=el.querySelector('#clock');if(!c||!live())return clearInterval(timer);const s=Math.max(0,Math.round((end-Date.now())/1000));c.textContent=`${FA(Math.floor(s/60))}:${FA(String(s%60).padStart(2,'0'))}`};
  timer=setInterval(tick,1000);tick();
  solve();
  const help=el.querySelector('#help');
  if(help)help.onclick=async()=>{
    help.disabled=true;help.textContent='…';const r=await solve();if(!live())return;help.disabled=false;help.textContent='مربی';helped=true;coach(b,cards,r,D);
  };
  el.querySelector('#end').onclick=async()=>{
    const mine=b.hands();b.lock();clearInterval(timer);const e=el.querySelector('#end');e.disabled=true;e.textContent='در حال سنجیدن…';if(help)help.disabled=true;
    const r=await solve();if(!live())return;report(el,D,mine,r,{...opt,helped});
  };
}

const links=id=>`<button class="link" data-trick="${id}">ترفند: ${Tricks.get(id).t}</button>`;
/* مربی میز: به چیدمان همین لحظه نگاه می‌کند و فقط قدم بعدی را می‌گوید */
function coach(b,cards,r,D){
  b.light([]);
  const hands=b.hands(), best=r.best.hands;
  if(hands.length<3){ /* هنوز اول کار: نقشه */
    const kept=hands.filter(h=>best.some(x=>[...x].sort().join()===[...h].sort().join())), todo=best.filter(x=>!kept.some(h=>[...x].sort().join()===[...h].sort().join())), next=todo[todo.length-1];
    const id=Tricks.label(order(R.arrange(cards)),best), plain=C.evaluate(R.arrange(cards),r.samples,D.dealer), worth=r.best.net-plain.net;
    sheet(`<h2>نقشه این دست</h2>
    ${worth>.4?`<p>اگر همیشه قوی‌ترین دست را اول بسازی، این‌جا ${num(worth)} امتیاز می‌بازی.</p><div class="step"><b>${Tricks.get(id).t}</b><p>${Tricks.get(id).act}</p></div>`:'<p>این دست دام ندارد: قوی‌ترین دست‌ها را به ترتیب بساز.</p>'}
    <p>از آخر شروع کن. این سه کارت را برای <b>${name(next)}</b> کنار بگذار:</p><div style="text-align:center">${mini(next)}</div>
    <div class="row"><button id="c1">روی میز روشن کن</button><button class="main" data-close>خودم می‌سازم</button></div>`);
    $('c1').onclick=()=>{sheet();b.light(next);b.talk(`این سه کارت «${name(next)}» می‌شود`)};
    return;
  }
  const s=C.path(hands,cards,r.best,r.samples,D.dealer,3)[0];
  if(!s){sheet('<h2>همین خوب است</h2><p>چیدمان تو عملاً بهترین است. آماده بزن.</p><button class="main" data-close>باشد</button>');return}
  sheet(`<h2>قدم بعد</h2>${stepHTML(s,0)}<div class="row"><button id="c1">برایم بچین</button><button class="main" id="c2">خودم می‌سازم</button></div>`);
  $('c1').onclick=()=>{sheet();b.light([]);b.set(s.after.hands);b.talk(`چیده شد: ${signed(s.gain)} امتیاز`)};
  $('c2').onclick=()=>{sheet();b.light(s.build.flat());b.talk('دست‌های گفته‌شده را باز کن؛ کارت‌های لازم روشن است')};
}
function stepHTML(s,i){
  const id=Tricks.label(s.before.hands,s.after.hands), pool=[...new Set([...s.out.flat(),...s.build.flat()])];
  return `<div class="step"><header><b>${i?`قدم ${FA(i)}: `:''}${Tricks.get(id).t}</b><span class="gain">${signed(s.gain)}</span></header>
  <p>${Tricks.get(id).act}</p>${s.out.length?Lessons.beforeAfter(pool,s.out,s.build,'باز کن','بساز'):`<div style="text-align:center">${s.build.map(Lessons.group).join('')}</div>`}</div>`;
}
const lines=(hands,win)=>[0,1,2,3,4].map(i=>`<div class="cmp"><b>${FA(i+1)}</b>${hands[i]?mini(hands[i]):'<span class="cs">—</span>'}<span class="n">${hands[i]?name(hands[i]):'خالی'}</span><span class="bar"><i style="width:${Math.round(win[i]*100)}%"></i></span><span class="pct">${pct(win[i])}</span></div>`).join('');

function report(el,D,mine,r,opt){
  const cards=D.all[0],m=C.evaluate(mine,r.samples,D.dealer), gap=Math.max(0,r.best.net-m.net), stars=gap<0.4?3:gap<1.5?2:gap<4?1:0;
  const steps=stars===3?[]:C.path(mine,cards,r.best,r.samples,D.dealer,3), ids=steps.map(s=>Tricks.label(s.before.hands,s.after.hands));
  if(!opt.helped){const s=store.get();store.set('n',(s.n||0)+1);store.set('sum',(s.sum||0)+stars);ids.forEach(id=>Lessons.note(id,1))}
  el.innerHTML=`<div class="stars" aria-label="${FA(stars)} ستاره از ۳">${'★'.repeat(stars)}${'☆'.repeat(3-stars)}</div>
  <h2 style="text-align:center">${stars===3?'استادانه چیدی':`${num(gap)} امتیاز جا گذاشتی`}</h2>
  <p style="text-align:center" class="sub">خالص تو ${signed(m.net)}، بهترین ${signed(r.best.net)}</p>
  <div class="stack" style="margin-top:12px">
  ${steps.length?`<h3>چطور به بهترین می‌رسیدی</h3>${steps.map((s,i)=>stepHTML(s,i+1)).join('')}${[...new Set(ids)].map(links).join('')}`:'<p class="tip good">چیدمان تو هم‌ارز بهترین است.</p>'}
  <h3>چیدمان تو و شانس بردن هر نوبت</h3>${lines(mine,m.win)}
  ${stars<3?`<h3>بهترین چیدمان</h3>${lines(r.best.hands,r.best.win)}`:''}
  <div class="row"><button id="watch">تماشای بازی</button><button id="again">همین دست</button></div><button id="next" class="main">دست تازه</button></div>`;
  scrollTo(0,0);
  el.querySelectorAll('[data-trick]').forEach(x=>x.onclick=()=>Lessons.byId(x.dataset.trick));
  el.querySelector('#next').onclick=()=>{scrollTo(0,0);hand(el,{...opt,deal:null,helped:false})};
  el.querySelector('#again').onclick=()=>{scrollTo(0,0);hand(el,{...opt,deal:D})};
  el.querySelector('#watch').onclick=()=>watch(D,mine);
  if(opt.exam&&gap<1&&!opt.deal&&opt.onPass)opt.onPass();
}

/* نوبت‌به‌نوبت با قانون خود بازی */
function watch(D,mine){
  const bot=style()==='pro'?R.arrange2:R.arrange, all=[mine,order(bot(D.all[1])),order(bot(D.all[2]))], who=['تو','حریف اول','حریف دوم'];
  const z=R.score(all,D.dealer);let n=0;const got=[0,0,0];
  const show=()=>{got[z.w[n]]+=n+1;
    sheet(`<h2>نوبت ${FA(n+1)} (${FA(n+1)} امتیاز)</h2>${[0,1,2].map(p=>`<div class="cmp" ${p===z.w[n]?'style="outline:2px solid var(--mint)"':''}><span class="n">${who[p]}</span>${all[p][n]?mini(all[p][n]):'—'}<span style="width:74px">${all[p][n]?name(all[p][n]):'خالی'}</span></div>`).join('')}
    <p>برنده: <b>${who[z.w[n]]}</b></p><p class="sub">${who.map((w,i)=>`${w}: ${FA(n===4?z.got[i]:got[i])}`).join('، ')}${n===4&&z.hammer>=0?`، چکش برای ${who[z.hammer]}`:''}</p>
    ${n<4?'<button class="main" id="nx">نوبت بعد</button>':'<button class="main" data-close>تمام</button>'}`);
    const x=$('nx');if(x)x.onclick=e=>{e.stopPropagation();n++;show()}};
  show();
}

function open(){
  const s=store.get(),v=page('میز تمرین',App.home,s.n?`میانگین ${num(s.sum/s.n)} ★`:'');
  v.innerHTML=`<div class="row" style="align-items:center"><button data-s="normal">حریف معمولی</button><button data-s="pro">حریف قوی</button></div><div id="h"></div>`;
  const mark=()=>v.querySelectorAll('[data-s]').forEach(b=>{const on=b.dataset.s===style();b.setAttribute('aria-pressed',on);b.style.borderColor=on?'var(--champ)':''});mark();
  v.querySelector('.row').onclick=e=>{const b=e.target.closest('[data-s]');if(b&&b.dataset.s!==style()){store.set('style',b.dataset.s);mark();hand(v.querySelector('#h'))}};
  hand(v.querySelector('#h'));
}
return {hand,open};
})();

/* دست دلخواه */
const Mine=(()=>{
const {R,C,FA,signed,pct,SUIT,rank,red,mini,name,page,alive,samples}=U;
function open(){
  const v=page('دست خودم',App.home);let mine=new Set(),field=null,fm=false,job=0;
  v.innerHTML=`<p class="sub">کارت‌هایت را انتخاب کن (۱۷ تا، یا ۱۸ اگر ورق زمین مال توست). برای مرور و تمرین است؛ استفاده وسط بازی زنده در حق دیگران منصفانه نیست.</p><div class="grid"></div><div class="row"><button id="fm">ورق زمین حریف</button><button id="rs">پاک کن</button></div><button class="main" id="go"></button><div id="out"></div>`;
  const q=s=>v.querySelector(s);
  function draw(){
    let h='';for(let s=0;s<4;s++)for(let x=12;x>=0;x--){const c=s*13+x;h+=`<button class="${red(c)?'red':''}${field===c?' field':''}" data-c="${c}" aria-pressed="${mine.has(c)}">${rank(c)}<br>${SUIT[s]}</button>`}
    q('.grid').innerHTML=h;const n=mine.size,ok=n===17||(n===18&&field===null);q('#go').disabled=!ok;q('#go').textContent=ok?'بهترین چیدمان را نشان بده':`${FA(n)} کارت انتخاب شده`;
    q('#fm').textContent=fm?'حالا ورق حریف را لمس کن':'ورق زمین حریف';
  }
  const stale=()=>{job++;q('#out').innerHTML='';draw()};
  v.onclick=async e=>{
    const c=e.target.closest('[data-c]');
    if(c){const n=+c.dataset.c;if(fm){field=field===n?null:n;mine.delete(n);fm=false}else if(mine.has(n))mine.delete(n);else if(mine.size<(field===null?18:17)){mine.add(n);if(field===n)field=null}return stale()}
    if(e.target.id==='fm'){fm=!fm;return draw()}
    if(e.target.id==='rs'){mine=new Set();field=null;fm=false;return stale()}
    if(e.target.id!=='go')return;
    const cards=[...mine],my=++job,live=alive();
    if(R.fours(cards).length){q('#out').innerHTML='<p class="tip good">چهاروالی داری: ۱۵ امتیاز فوری.</p>';return}
    const S=await samples(cards,field===null?null:{seat:1,card:field},'normal',450,p=>{if(my===job)q('#out').innerHTML=`<p class="sub">در حال محاسبه… ${pct(p)}</p>`});
    if(my!==job||!live())return;await new Promise(r=>setTimeout(r,20));const r=C.solve(cards,S,{dealer:0});
    q('#out').innerHTML=r?`<h3>بهترین چیدمان، خالص ${signed(r.best.net)}</h3>${r.best.hands.map((h,i)=>`<div class="cmp" style="margin-top:4px"><b>${FA(i+1)}</b>${mini(h)}<span class="n">${name(h)}</span><span class="bar"><i style="width:${Math.round(r.best.win[i]*100)}%"></i></span><span class="pct">${pct(r.best.win[i])}</span></div>`).join('')}${r.best.net<-3?'<p class="tip" style="margin-top:8px">دست ضعیف است: تا کسی آماده نزده، منفی بهتر است.</p>':''}`:'<p class="tip">هیچ دستی ساخته نمی‌شود. منفی بزن.</p>';
    q('#out').scrollIntoView({block:'nearest'});
  };
  draw();
}
return {open};
})();

const App=(()=>{
const {FA,page,store}=U;
function home(){
  const v=page('مربی رامجی',null),P=Lessons.passed(),L=Lessons.LIST,next=L.findIndex(l=>!P.includes(l.id)),w=Lessons.worst(),tr=L.filter(l=>l.s==='b'&&P.includes(l.id)).length;
  v.innerHTML=`<button class="choice first" data-g="lesson"><b>${next<0?'همه درس‌ها تمام شد':P.length?`ادامه: ${L[next].t}`:'از درس اول شروع کن'}</b><span>${FA(P.length)} از ${FA(L.length)} درس، ${FA(tr)} از ${FA(Tricks.LIST.length)} ترفند</span></button>
  ${w?`<button class="choice" data-g="weak"><b>ضعف تو: ${Tricks.get(w).t}</b><span>در دست‌های اخیرت بیشتر از همه این را ندیدی</span></button>`:''}
  <button class="choice" data-g="play"><b>میز تمرین با مربی</b><span>مثل بازی واقعی؛ مربی هر لحظه قدم بعد را می‌گوید</span></button>
  <button class="choice" data-g="mix"><b>گشت ترفندها</b><span>تمرین‌های کوتاه؛ خودت ترفند را پیدا کن</span></button>
  <div class="row"><button data-g="list">فهرست درس‌ها</button><button data-g="mine">دست خودم</button></div>
  <div class="method"><h3>روش استاد سر میز</h3><ol><li>۵-۳-۲، سه‌تایی، ردیف هم‌خال و کارت‌های هم‌عدد را ببین.</li><li>بشمار: پنج دست درمی‌آید؟ اگر نه، دست قوی را بشکن.</li><li>دست چهارم و پنجم را قوی کن؛ دست اول هرچه شد.</li><li>آخر کار کارت‌های اضافه را یک بار دیگر بسنج.</li></ol></div>`;
  v.onclick=e=>{const b=e.target.closest('[data-g]');if(!b)return;const g=b.dataset.g;
    if(g==='play')Practice.open();else if(g==='mine')Mine.open();else if(g==='mix')Lessons.mix();else if(g==='weak')Lessons.byId(w);else if(g==='list'||next<0)Lessons.list();else Lessons.open(next)};
}
return {home};
})();
App.home();
