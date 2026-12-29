'use strict';
const Practice=(()=>{
const {R,C,$,FA,num,signed,pct,face,mini,name,order,toast,sheet,page,alive,samples,store}=U;
const style=()=>store.get().style||'normal';
let timer=0;

/* یک دست تمرین: چیدن، کمک، کارنامه، تماشای بازی */
function hand(el,opt={}){
  clearInterval(timer);
  let D;do D=R.deal(R.rand(3));while(D.four>=0);
  const cards=D.all[0], live=alive(), who=D.owner===0?'مال تو':'دست حریف '+(D.owner===1?'اول':'دوم');
  let solved=null,level=0,helped=false;
  const solve=async say=>{
    if(!solved)solved=(async()=>{const S=await samples(cards,D.owner?{seat:D.owner,card:D.field}:null,style(),style()==='pro'?150:450);await new Promise(r=>setTimeout(r,20));const r=C.solve(cards,S,{dealer:D.dealer});r.samples=S;return r})();
    return solved;
  };
  el.innerHTML=`<div id="bd"></div><div class="row" style="margin-top:8px">${opt.exam?'':'<button id="help">کمک</button>'}<button id="end" class="main" style="flex:2"></button></div>`;
  const b=Builder(el.querySelector('#bd'),cards,{
    top:`<span>ورق زمین</span>${face(D.field,1)}<span>${who}</span><span id="clock"></span>`,
    change:h=>{const e=el.querySelector('#end');if(!e)return;const n=cards.length-h.length*3;e.disabled=h.length<3;e.textContent=h.length<3?`دست‌کم ${FA(3-h.length)} دست دیگر بساز`:h.length<5?`ثبت با ${FA(h.length)} دست`:'ثبت و دیدن کارنامه'}});
  const end=Date.now()+300000, tick=()=>{const c=el.querySelector('#clock');if(!c||!live())return clearInterval(timer);const s=Math.max(0,Math.round((end-Date.now())/1000));c.textContent=`⏱ ${FA(Math.floor(s/60))}:${FA(String(s%60).padStart(2,'0'))}`};
  timer=setInterval(tick,1000);tick();
  solve();
  const help=el.querySelector('#help');
  if(help)help.onclick=async()=>{
    help.disabled=true;help.textContent='در حال فکر…';const r=await solve();if(!live())return;help.disabled=false;help.textContent='کمک بیشتر';helped=true;
    const best=r.best.hands,four=best[3]||best[best.length-1];level++;
    if(level===1){const T=C.triples(cards),sp=[];for(const t of T)if(t.p>=40000&&!sp.some(x=>x.m&t.m))sp.push(t);
      if(sp.length){b.light(sp.flatMap(t=>t.h));b.talk(`کمک ۱: دست‌های ویژه‌ات روشن شد (${sp.map(t=>name(t.h)).join('، ')}). همه را الزاماً نساز.`)}
      else b.talk('کمک ۱: دست ویژه‌ای نداری. ردیف‌ها و هم‌خال‌ها را بشمار و پنج دست بساز.')}
    else if(level===2){b.set([]);b.light(four);b.talk(`کمک ۲: این «${name(four)}» را دست چهارم کن. حالا بقیه را دورش بساز.`)}
    else if(level===3){b.set([]);b.light(best[best.length-1].concat(four));b.talk('کمک ۳: کارت‌های دست چهارم و پنجم روشن است.')}
    else{b.set(best);b.talk('بهترین چیدمان را برایت چیدم. «ثبت» را بزن تا دلیلش را ببینی.')}
  };
  el.querySelector('#end').onclick=async()=>{
    const mine=b.hands();b.lock();clearInterval(timer);const e=el.querySelector('#end');e.disabled=true;e.textContent='در حال سنجیدن…';
    const r=await solve();if(!live())return;report(el,D,mine,r,{...opt,helped});
  };
}

/* اشتباه‌ها به زبان ساده، مهم‌ترین اول */
function faults(cards,mine,r,m){
  const out=[],best=r.best;
  if(mine.length<best.hands.length)out.push(`${FA(mine.length)} دست ساختی، در حالی که ${FA(best.hands.length)} دست ممکن بود. هر خانه خالی یک نوبت باخته است.`);
  const p=(h,i)=>h[i]?R.power(h[i]):0;
  if(p(mine,3)<p(best.hands,3))out.push(`دست چهارم تو «${mine[3]?name(mine[3]):'خالی'}» است (شانس برد ${pct(m.win[3])}). می‌شد «${name(best.hands[3])}» باشد (${pct(best.win[3])}).`);
  if(p(mine,4)<p(best.hands,4))out.push(`دست پنجم که ۵ امتیاز دارد ضعیف ماند: «${mine[4]?name(mine[4]):'خالی'}» (${pct(m.win[4])}) به جای «${name(best.hands[4])}» (${pct(best.win[4])}).`);
  if(p(mine,0)>p(best.hands,0))out.push('زور زیادی روی دست اول گذاشتی که فقط ۱ امتیاز دارد. آن کارت‌ها را به دست‌های آخر بده.');
  const ram=h=>h.some(x=>R.power(x)===40000||R.power(x)===50020);
  if(ram(best.hands)&&!ram(mine))out.push('رامجی ۵-۳-۲ داشتی و ندیدی.');
  return out;
}
const lines=(hands,win)=>[0,1,2,3,4].map(i=>`<div class="cmp"><b>${FA(i+1)}</b>${hands[i]?mini(hands[i]):'<span class="cs">—</span>'}<span class="n">${hands[i]?name(hands[i]):'خالی'}</span><span class="bar"><i style="width:${Math.round(win[i]*100)}%"></i></span><span class="pct">${pct(win[i])}</span></div>`).join('');

function report(el,D,mine,r,opt){
  const m=C.evaluate(mine,r.samples,D.dealer), gap=Math.max(0,r.best.net-m.net), stars=gap<0.4?3:gap<1.5?2:gap<4?1:0;
  const f=faults(D.all[0],mine,r,m);
  if(!opt.exam&&!opt.helped){const s=store.get();store.set('n',(s.n||0)+1);store.set('sum',(s.sum||0)+stars)}
  el.innerHTML=`<div class="stars" aria-label="${FA(stars)} ستاره از ۳">${'★'.repeat(stars)}${'☆'.repeat(3-stars)}</div>
  <h2 style="text-align:center">${['باید دوباره کار کنیم','راه افتادی','خیلی خوب','استادانه'][stars]}</h2>
  <p style="text-align:center" class="sub">خالص تو ${signed(m.net)} · بهترین ${signed(r.best.net)} (امتیاز تو منهای میانگین حریف‌ها)</p>
  ${stars===3?'<p class="tip good" style="margin-top:8px">چیدمان تو هم‌ارز بهترین است.</p>':(f.length?f:['ترکیب دست‌ها کمی ضعیف‌تر از بهترین است. دو ستون پایین را مقایسه کن.']).slice(0,3).map(x=>`<p class="tip" style="margin-top:8px">${x}</p>`).join('')}
  <h3 style="margin-top:14px">چیدمان تو · شانس بردن هر نوبت</h3><div style="display:flex;flex-direction:column;gap:4px">${lines(mine,m.win)}</div>
  ${stars<3?`<h3 style="margin-top:12px">بهترین چیدمان</h3><div style="display:flex;flex-direction:column;gap:4px">${lines(r.best.hands,r.best.win)}</div>`:''}
  <div class="row" style="margin-top:14px"><button id="watch">بازی را تماشا کن</button><button id="next" class="main">دست تازه</button></div>`;
  scrollTo(0,0);
  el.querySelector('#next').onclick=()=>hand(el,opt);
  el.querySelector('#watch').onclick=()=>watch(D,mine);
  if(opt.exam&&gap<1&&opt.onPass)opt.onPass();
}

/* نوبت‌به‌نوبت با قانون خود بازی */
function watch(D,mine){
  const bot=style()==='pro'?R.arrange2:R.arrange, all=[mine,order(bot(D.all[1])),order(bot(D.all[2]))], who=['تو','حریف اول','حریف دوم'];
  const z=R.score(all,D.dealer);let n=0;const got=[0,0,0];
  const show=()=>{got[z.w[n]]+=n+1;
    sheet(`<h2>نوبت ${FA(n+1)} · ${FA(n+1)} امتیاز</h2>${[0,1,2].map(p=>`<div class="cmp" ${p===z.w[n]?'style="outline:2px solid var(--mint)"':''}><span class="n">${who[p]}</span>${all[p][n]?mini(all[p][n]):'—'}<span style="width:74px">${all[p][n]?name(all[p][n]):'خالی'}</span></div>`).join('')}
    <p>برنده: <b>${who[z.w[n]]}</b></p><p class="sub">${who.map((w,i)=>`${w}: ${FA(n===4?z.got[i]:got[i])}`).join(' · ')}${n===4&&z.hammer>=0?` · چکش برای ${who[z.hammer]}`:''}</p>
    ${n<4?'<button class="main" id="nx">نوبت بعد</button>':'<button class="main" data-close>تمام</button>'}`);
    const x=$('nx');if(x)x.onclick=e=>{e.stopPropagation();n++;show()}};
  show();
}

function open(){
  const s=store.get(),v=page('تمرین',App.home,s.n?`میانگین ${num(s.sum/s.n)} ★`:'');
  v.innerHTML=`<div class="row" style="align-items:center"><span class="sub">حریف:</span><button data-s="normal">معمولی</button><button data-s="pro">قوی</button></div><div id="h"></div>`;
  const mark=()=>v.querySelectorAll('[data-s]').forEach(b=>b.className=b.dataset.s===style()?'main':'');mark();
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
    q('#out').innerHTML=r?`<h3>بهترین چیدمان · خالص ${signed(r.best.net)}</h3>${r.best.hands.map((h,i)=>`<div class="cmp" style="margin-top:4px"><b>${FA(i+1)}</b>${mini(h)}<span class="n">${name(h)}</span><span class="bar"><i style="width:${Math.round(r.best.win[i]*100)}%"></i></span><span class="pct">${pct(r.best.win[i])}</span></div>`).join('')}${r.best.net<-3?'<p class="tip" style="margin-top:8px">دست ضعیف است: تا کسی آماده نزده، منفی بهتر است.</p>':''}`:'<p class="tip">هیچ دستی ساخته نمی‌شود. منفی بزن.</p>';
    q('#out').scrollIntoView({block:'nearest'});
  };
  draw();
}
return {open};
})();

const App=(()=>{
const {FA,page,store}=U;
function home(){
  const v=page('مربی رامجی',null),done=Lessons.passed().length,next=[...Array(Lessons.count).keys()].find(i=>!Lessons.passed().includes(i));
  v.innerHTML=`<button class="choice first" data-g="lesson"><b>${done?next===undefined?'همه درس‌ها تمام شد':`ادامه: درس ${FA(next+1)}`:'از درس اول شروع کن'}</b><span>${FA(done)} از ${FA(Lessons.count)} مرحله؛ هر مرحله را باید حل کنی</span></button>
  <button class="choice" data-g="play"><b>میز تمرین</b><span>مثل بازی واقعی، با کمک مرحله‌ای و کارنامه هر دست</span></button>
  <button class="choice" data-g="mine"><b>دست خودم</b><span>کارت‌ها را وارد کن و تحلیل بگیر</span></button>
  <button data-g="list">فهرست درس‌ها</button>
  <div class="method"><h3>روش استاد در چهار قدم</h3><ol><li>۵-۳-۲، سه‌تایی و ردیف هم‌خال را پیدا کن.</li><li>پنج دست کامل بساز، حتی اگر دست قوی بشکند.</li><li><b>دست چهارم</b> را تا می‌توانی قوی کن.</li><li>بعد دست پنجم؛ دست اول و دوم هرچه ماند.</li></ol></div>`;
  v.onclick=e=>{const b=e.target.closest('[data-g]');if(!b)return;const g=b.dataset.g;
    if(g==='play')Practice.open();else if(g==='mine')Mine.open();else if(g==='list'||next===undefined)Lessons.list();else Lessons.open(next)};
}
return {home};
})();
App.home();
