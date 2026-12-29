'use strict';
(()=>{
const R=Ramji,C=Coach,$=id=>document.getElementById(id),FA=n=>String(n).replace(/\d/g,d=>'۰۱۲۳۴۵۶۷۸۹'[d]);
const num=x=>FA((Math.round(x*10)/10).toString()), signed=x=>(x>0.05?'+':x<-0.05?'−':'')+num(Math.abs(x)), pct=x=>FA(Math.round(x*100))+'٪';
const SUIT=['♠','♥','♦','♣'];
const rank=c=>({10:'10',11:'J',12:'Q',13:'K',14:'A'}[R.V(c)]||String(R.V(c)));
const card=(c,small)=>`<span class="c${small?' sm':''}${R.S(c)===1||R.S(c)===2?' red':''}">${rank(c)}<i>${SUIT[R.S(c)]}</i></span>`;
const cardText=c=>`<bdi dir="ltr">${rank(c)}${SUIT[R.S(c)]}</bdi>`;
function name(h){
  const p=R.power(h);
  if(p>=60000)return 'سه‌تایی (ترِیل)';
  if(p>=50000)return p===50020?'رامجیِ هم‌خال ۵-۳-۲':'ردیف هم‌خال';
  if(p===40000)return 'رامجی ۵-۳-۲';
  if(p>=30000)return 'ردیف';
  if(p>=20000)return 'هم‌خال';
  if(p>=10000)return 'جفت';
  return 'دست نیست';
}
const order=hs=>[...hs].sort((a,b)=>R.power(b)-R.power(a));
const sortCards=cs=>[...cs].sort((a,b)=>R.V(b)-R.V(a)||R.S(a)-R.S(b));
const handRow=(h,i,extra,tag='div',attr='')=>h?`<${tag} class="hand" ${attr}><b>${FA(i+1)}</b><span class="cs">${R.tidy(h).map(c=>card(c,1)).join('')}</span><span>${name(h)}</span><em>${extra||''}</em></${tag}>`:`<div class="hand empty"><b>${FA(i+1)}</b><span>خالی</span><em>${FA(i+1)} امتیاز</em></div>`;

/* ---------- محاسبه ---------- */
const COUNT={normal:500,pro:160};
function samples(cards,known,style,say){
  return new Promise(ok=>{
    const draw=C.sampler(cards,known,style,Math.random),out=[],N=COUNT[style];
    (function step(){const t=performance.now();while(out.length<N&&performance.now()-t<40)out.push(draw());say(out.length/N);out.length<N?setTimeout(step):ok(out)})();
  });
}

/* چرا این چیدمان: دلیل‌ها از خود کارت‌ها بیرون می‌آید */
function reasons(cards,res){
  const best=res.best, greedy=order(R.arrange(cards)), out=[];
  const top=C.triples(cards)[0];
  if(R.power(best.hands[0])<top.p)out.push('قوی‌ترین دست ممکن را عمداً نساخته‌ایم. کارت‌هایش در دست‌های آخر امتیاز بیشتری می‌آورد.');
  const trailBroken=[14,13,12,11,10,9,8,7,6,5,4,3,2].filter(v=>cards.filter(c=>R.V(c)===v).length>=3&&!best.hands.some(h=>h.every(c=>R.V(c)===v)));
  if(trailBroken.length)out.push('سه‌تاییِ '+trailBroken.map(v=>({14:'A',13:'K',12:'Q',11:'J'}[v]||v)).join(' و ')+' شکسته شده تا دو یا چند دستِ بهتر ساخته شود.');
  if(best.hands.some(h=>R.power(h)===40000||R.power(h)===50020))out.push('از رامجی ۵-۳-۲ استفاده کن: کارت‌های ریز است ولی از هر ردیف معمولی (حتی A-K-Q) قوی‌تر است.');
  const g=C.evaluate(greedy,res.samples,res.dealer);
  if(best.net-g.net>0.3)out.push(`اگر فقط «قوی‌ترین دست را اول» می‌ساختی، در هر دور به‌طور متوسط ${num(best.net-g.net)} امتیاز کمتر می‌گرفتی.`);
  else out.push('در این دست، ساده‌ترین راه (قوی‌ترین دست، بعد بعدی) تقریباً همان بهترین راه است.');
  if(best.win[0]<0.15)out.push('دست اول فقط ۱ امتیاز دارد؛ باختن آن مهم نیست.');
  return out;
}
const minusAdvice=(net,cost)=>net<-cost?`<p class="warn">دست ضعیف است (خالص مورد انتظار ${signed(net)}). «منفی» فقط ${FA(cost)} امتیاز هزینه دارد و حریف‌ها هیچ امتیازی نمی‌گیرند. تا کسی «آماده» نزده، منفی بزن.</p>`:'';
function resultHTML(res,cards,cost){
  const b=res.best;
  return `<div class="box won"><h3>بهترین چیدمان</h3>${[0,1,2,3,4].map(i=>handRow(b.hands[i],i,b.hands[i]?'برد '+pct(b.win[i]):'')).join('')}
  <p>امتیاز مورد انتظار تو: <b>${num(b.me)}</b> · هر حریف: <b>${num(b.opp)}</b> · چکش: <b>${pct(b.hammer)}</b></p>
  ${minusAdvice(b.net,cost)}<h3>چرا؟</h3><ul>${reasons(cards,res).map(x=>`<li>${x}</li>`).join('')}</ul></div>`;
}

/* ---------- تمرین ---------- */
let D,hands=[],sel=[],res=null,step=0,busy=false,done=false,negs=0,tot=[0,0,0],job=0;
const free=()=>sortCards(D.all[0].filter(c=>!hands.some(h=>h.includes(c))));
function draw(){
  const list=order(hands);
  $('slots').innerHTML=[0,1,2,3,4].map(i=>handRow(list[i],i,list[i]?(done?'':'لمس: باز کردن'):'',list[i]?'button':'div',list[i]?`data-h="${list[i].join(',')}"`:'')).join('');
  const f=free(); $('left').textContent=`(${FA(f.length)} آزاد)`;
  $('cards').innerHTML=f.map(c=>`<button class="c${R.S(c)===1||R.S(c)===2?' red':''}${sel.includes(c)?' sel':''}" data-c="${c}" aria-pressed="${sel.includes(c)}" aria-label="${rank(c)}${SUIT[R.S(c)]}">${rank(c)}<i>${SUIT[R.S(c)]}</i></button>`).join('');
  $('go').disabled=done||hands.length<3; $('minus').disabled=done; $('hint').disabled=$('best').disabled=busy||D.four>=0;
  $('minus').textContent=`منفی (−${FA(R.minus(negs))})`;
  $('total').textContent=`جمع این تمرین: تو ${FA(tot[0])} · حریف اول ${FA(tot[1])} · حریف دوم ${FA(tot[2])}`;
}
function fresh(){
  D=R.deal(R.rand(3)); hands=[]; sel=[]; res=null; step=0; busy=false; done=false; job++;
  if(Math.max(...tot)>=100){tot=[0,0,0];negs=0}
  $('coach').innerHTML=$('result').innerHTML=''; $('msg').textContent='سه کارت را لمس کن تا یک دست ساخته شود.';
  const who=D.owner===0?'مال توست (۱۸ کارت داری)':'دست حریف '+(D.owner===1?'اول':'دوم')+' است';
  $('info').innerHTML=`ورق زمین: ${cardText(D.field)}، ${who}.`;
  if(D.four>=0){done=true;const s=[0,0,0];s[D.four]=15;tot=tot.map((x,i)=>x+s[i]);$('msg').textContent=`چهاروالی! ${D.four===0?'تو':'یک حریف'} همین حالا ۱۵ امتیاز گرفت. «دست تازه» را بزن.`}
  draw();
}
$('cards').onclick=e=>{
  const b=e.target.closest('[data-c]'); if(!b||done)return; const c=+b.dataset.c;
  sel=sel.includes(c)?sel.filter(x=>x!==c):[...sel,c]; $('msg').textContent='';
  if(sel.length===3){
    if(!R.power(sel))$('msg').textContent='این سه کارت دست نیست. دست‌کم یک جفت، ردیف یا هم‌خال لازم است.';
    else if(hands.length===5)$('msg').textContent='پنج دست داری؛ اول یکی را باز کن.';
    else{hands.push([...sel]);$('msg').textContent=name(sel)+' ساخته شد.'}
    sel=[];
  }
  draw();
};
$('slots').onclick=e=>{const b=e.target.closest('[data-h]');if(!b||done)return;hands=hands.filter(h=>h.join(',')!==b.dataset.h);draw()};
$('clear').onclick=()=>{if(!done){hands=[];sel=[];draw()}};
async function think(){
  if(res)return res; const my=job, style=$('style').value, dealer=D.dealer;
  busy=true; draw();
  const known=D.owner?{seat:D.owner,card:D.field}:null;
  const S=await samples(D.all[0],known,style,p=>{if(my===job)$('coach').innerHTML=`<p class="note">در حال سنجیدن دست‌های احتمالی حریف… ${pct(p)}</p>`});
  if(my!==job)return null;
  await new Promise(r=>setTimeout(r,30));
  res=C.solve(D.all[0],S,{dealer}); res.samples=S; res.dealer=dealer; busy=false; $('coach').innerHTML=''; draw(); return res;
}
$('best').onclick=async()=>{const r=await think();if(!r)return;
  let mine='';
  if(hands.length){const m=C.evaluate(hands,r.samples,r.dealer),d=r.best.net-m.net;
    mine=`<div class="box"><h3>مقایسه با چیدمان تو</h3><p>خالص تو: <b>${signed(m.net)}</b> · خالص بهترین: <b>${signed(r.best.net)}</b></p><p>${d<0.3?'عالی! چیدمان تو عملاً بهترین است.':`هنوز ${num(d)} امتیاز در هر دور جا دارد.`}</p></div>`}
  $('coach').innerHTML=mine+resultHTML(r,D.all[0],R.minus(negs));
};
const STEPS=['دست اول','دست دوم','دست سوم','دست چهارم','دست پنجم'];
$('hint').onclick=async()=>{const r=await think();if(!r)return;
  const h=r.best.hands; step=Math.min(step+1,h.length);
  /* از دست آخر به اول: پرارزش‌ترین‌ها زودتر */
  const rows=[]; for(let k=0;k<step;k++){const i=h.length-1-k;rows.push(handRow(h[i],i,'برد '+pct(r.best.win[i])))}
  $('coach').innerHTML=`<div class="box"><h3>قدم ${FA(step)} از ${FA(h.length)}: ${STEPS[h.length-step]}</h3><p class="note">از دست‌های پرامتیاز شروع می‌کنیم. اول خودت این دست را بساز، بعد قدم بعد را ببین.</p>${rows.join('')}</div>`;
};
$('minus').onclick=()=>{if(done)return;const m=R.minus(negs++);tot[0]-=m;done=true;$('msg').textContent=`منفی زدی: ${FA(m)} امتیاز کم شد و حریف‌ها چیزی نگرفتند.`;draw()};
$('go').onclick=()=>{
  if(done||hands.length<3)return; done=true;
  const bot=$('style').value==='pro'?R.arrange2:R.arrange;
  const all=[order(hands),order(bot(D.all[1])),order(bot(D.all[2]))], z=R.score(all,D.dealer);
  tot=tot.map((x,i)=>x+z.got[i]);
  const who=['تو','حریف اول','حریف دوم'];
  $('result').innerHTML=`<div class="box"><h3>نتیجه</h3>${[0,1,2,3,4].map(n=>`<div class="box${z.w[n]===0?' won':''}"><p>نوبت ${FA(n+1)} (${FA(n+1)} امتیاز): برنده <b>${who[z.w[n]]}</b></p>${[0,1,2].map(p=>`<div class="hand"><span>${who[p]}</span><span class="cs">${all[p][n]?all[p][n].map(c=>card(c,1)).join(''):'—'}</span></div>`).join('')}</div>`).join('')}
  <p>${who.map((w,i)=>`${w}: <b>${FA(z.got[i])}</b>`).join(' · ')}${z.hammer>=0?` · چکش برای ${who[z.hammer]}!`:''}</p></div>`;
  $('msg').textContent='دور تمام شد. «بهترین چیدمان» را بزن تا مرور کنی، یا «دست تازه».';
  draw();
};
$('new').onclick=fresh;
$('style').onchange=()=>{res=null;step=0;job++;busy=false;$('coach').innerHTML='';draw()};

/* ---------- دست خودم ---------- */
let mine=new Set(),field=null,fmode=false,mjob=0;
function grid(){
  let h=''; for(let s=0;s<4;s++)for(let v=12;v>=0;v--){const c=s*13+v;h+=`<button class="c${s===1||s===2?' red':''}${mine.has(c)?' sel':''}${field===c?' field':''}" data-c="${c}" aria-pressed="${mine.has(c)}" aria-label="${rank(c)}${SUIT[s]}">${rank(c)}<i>${SUIT[s]}</i></button>`}
  $('grid').innerHTML=h; $('fieldmode').setAttribute('aria-pressed',fmode);
  $('mmsg').innerHTML=`انتخاب شده: ${FA(mine.size)}${field!==null?' · ورق زمینِ حریف: '+cardText(field):''}`;
}
const mstale=()=>{mjob++;$('mout').innerHTML='';grid()};
$('grid').onclick=e=>{const b=e.target.closest('[data-c]');if(!b)return;const c=+b.dataset.c;
  if(fmode){field=field===c?null:c;mine.delete(c);fmode=false}
  else if(mine.has(c))mine.delete(c);
  else if(mine.size<(field===null?18:17)){mine.add(c);if(field===c)field=null}
  mstale()};
$('fieldmode').onclick=()=>{fmode=!fmode;grid()};
$('mreset').onclick=()=>{mine.clear();field=null;fmode=false;mstale()};
$('msolve').onclick=async()=>{
  const n=mine.size; if(n!==17&&n!==18){$('mmsg').textContent='۱۷ یا ۱۸ کارت لازم است.';return}
  if(n===18&&field!==null){$('mmsg').textContent='وقتی ورق زمین دست حریف است، تو ۱۷ کارت داری.';return}
  const cards=[...mine], my=++mjob;
  if(R.fours(cards).length){$('mout').innerHTML='<div class="box won">چهاروالی داری: ۱۵ امتیاز فوری، چیدن لازم نیست.</div>';return}
  /* اگر معلوم نیست ورق زمین کدام حریف است، فرقی ندارد: دو حریف هم‌ارزند */
  const S=await samples(cards,field===null?null:{seat:1,card:field},'normal',p=>{if(my===mjob)$('mout').innerHTML=`<p class="note">در حال محاسبه… ${pct(p)}</p>`});
  if(my!==mjob)return;
  await new Promise(r=>setTimeout(r,30));
  const r=C.solve(cards,S,{dealer:0}); if(!r){$('mout').innerHTML='<p>هیچ دستی ساخته نمی‌شود.</p>';return}
  r.samples=S; r.dealer=0;
  $('mout').innerHTML=resultHTML(r,cards,3)+r.others.map((o,k)=>`<div class="box"><h3>گزینه ${FA(k+2)} (خالص ${signed(o.net)} در برابر ${signed(r.best.net)})</h3>${o.hands.map((h,i)=>handRow(h,i,'برد '+pct(o.win[i]))).join('')}</div>`).join('');
};

/* ---------- درس‌ها ---------- */
const H=s=>s.split(' ').map(x=>'shdc'.indexOf(x.slice(-1))*13+['2','3','4','5','6','7','8','9','10','J','Q','K','A'].indexOf(x.slice(0,-1)));
const row=(s,note)=>`<div class="hand"><span class="cs">${H(s).map(c=>card(c,1)).join('')}</span><span>${note}</span></div>`;
$('learn').innerHTML=`
<h2>۱) ترتیب قدرت (از قوی به ضعیف)</h2>
${row('Ah Ad Ac','سه‌تایی (ترِیل)')}${row('5s 3s 2s','رامجیِ هم‌خال: قوی‌ترین ردیف هم‌خال')}${row('Ks Qs Js','ردیف هم‌خال (A-3-2 هم‌خال بین A-K-Q و K-Q-J است)')}${row('5s 3h 2d','رامجی: از همه ردیف‌های معمولی بالاتر')}${row('As Kh Qd','ردیف؛ بعد از آن A-3-2 و بعد K-Q-J')}${row('As 9s 4s','هم‌خال')}${row('Ks Kh 4d','جفت')}
<p class="note">سه کارت بی‌ربط اصلاً دست نیست.</p>
<h2>۲) امتیاز</h2>
<ul><li>۵ نوبت؛ برنده نوبت اول ۱ امتیاز، دوم ۲ … پنجم ۵.</li><li>هر پنج نوبت را ببری «چکش» است: ۲۰ امتیاز.</li><li>در دست مساوی، کسی که دیرتر بازی کرده می‌برد. برنده هر نوبت، نوبت بعد را اول بازی می‌کند.</li><li>دست‌ها خودکار از قوی به ضعیف بازی می‌شود. پس تنها انتخاب تو این است که <b>کدام</b> دست‌ها را بسازی.</li></ul>
<h2>۳) هفت ترفند</h2>
<ol>
<li><b>دست‌های ۴ و ۵ بازی را می‌برند.</b> ۹ امتیاز از ۱۵ آن‌جاست. دست اول فقط ۱ امتیاز دارد.</li>
<li><b>همیشه قوی‌ترین دست را اول نساز.</b> در حدود یک دست از هر چهار دست، بهتر است قوی‌ترین ترکیب را بشکنی.</li>
<li><b>پنج دست بساز.</b> در شبیه‌سازی، بهترین چیدمان تقریباً همیشه پنج دست داشت. دست خالی یعنی آن نوبت را داده‌ای.</li>
<li><b>۵-۳-۲ را ببین.</b> کارت‌های ریز و بی‌رنگ، ولی از A-K-Q قوی‌تر. بگرد: یک ۵، یک ۳، یک ۲.</li>
<li><b>۲ و ۳ دور ریختنی نیستند.</b> با A دستِ A-3-2 می‌سازند که فقط از A-K-Q پایین‌تر است.</li>
<li><b>جفت دست پنجم ضعیف است.</b> تا می‌توانی دست پنجم را دست‌کم هم‌خال، و بهتر از آن ردیف کن.</li>
<li><b>منفی و قفل.</b> تا کسی «آماده» نزده، با دست بسیار ضعیف منفی بزن (۳، بعد ۵، بعد ۷): حریف‌ها امتیاز نمی‌گیرند. با دست قوی زود «آماده» بزن تا راه منفی بسته شود.</li>
</ol>
<h2>۴) یک نمونه واقعی</h2>
<p>کارت‌ها: سه تا ۲ داری. راه ساده: آن‌ها را سه‌تایی کنی:</p>
${['2s 2d 2c','Ac Ks Qs','Jc 10s 9h','Kd Jd 5d','3s 3h 10c'].map((h,i)=>row(h,'دست '+FA(i+1))).join('')}
<p>راه درست: سه‌تایی را بشکن:</p>
${['5d 3h 2c','2d 3s Ac','Kd Qs Jd','Jc 10c 9h','Ks 10s 2s'].map((h,i)=>row(h,'دست '+FA(i+1))).join('')}
<p>در شبیه‌سازی، خالص از <b>−۵٫۸</b> به <b>+۳٫۲</b> امتیاز رسید: شانس نوبت چهارم از ۶٪ به ۷۵٪.</p>
<h2>۵) دست تو در هر نوبت چقدر شانس دارد؟</h2>
<p class="note">شانس بردن برابر دو حریف معمولی (۴۰۰۰ دور شبیه‌سازی).</p>
<table><tr><th>دست</th><th>نوبت ۲</th><th>نوبت ۳</th><th>نوبت ۴</th><th>نوبت ۵</th></tr>
${[['سه‌تایی ۲',46,89,99,100],['رامجی ۵-۳-۲',8,55,94,100],['ردیف A-K-Q',3,39,89,100],['ردیف ۹-۸-۷',0,3,48,95],['ردیف ۶-۵-۴',0,1,24,87],['هم‌خال با A',0,0,7,70],['جفت A',0,0,0,31],['جفت ۸',0,0,0,17]].map(r=>`<tr><th>${r[0]}</th>${r.slice(1).map(x=>`<td>${FA(x)}٪</td>`).join('')}</tr>`).join('')}</table>
<h2>۶) روش چیدن در ۵ دقیقه</h2>
<ol><li>اول سه‌تایی‌ها، ردیف‌های هم‌خال و ۵-۳-۲ را پیدا کن.</li><li>بشمار با ردیف‌ها و هم‌خال‌ها چند دست می‌شود. هدف: پنج.</li><li>اگر یک دستِ خیلی قوی کارت دو دست دیگر را گرفته، آن را بشکن.</li><li>دست ۵ و ۴ را تا حد ممکن قوی کن، حتی به قیمت دست ۱.</li></ol>`;

/* ---------- آزمون ---------- */
let qa,qb,right=0,asked=0,answered=false;
function pick(){
  for(;;){const d=R.shuffle([...Array(52).keys()]),T=C.triples(d.slice(0,11));
    if(T.length<2)continue;const a=T[R.rand(T.length)],b=T[R.rand(T.length)];
    if(a.p!==b.p&&Math.abs(a.p-b.p)<22000&&!(a.m&b.m))return [a.h,b.h]}
}
function qdraw(){$('qscore').textContent=`درست: ${FA(right)} از ${FA(asked)}`}
function quiz(){[qa,qb]=pick();answered=false;$('qmsg').textContent='';$('qhands').innerHTML=[qa,qb].map((h,i)=>`<button class="hand" data-q="${i}"><span class="cs">${R.tidy(h).map(c=>card(c)).join('')}</span></button>`).join('');qdraw()}
$('qhands').onclick=e=>{const b=e.target.closest('[data-q]');if(!b||answered)return;answered=true;asked++;const win=R.power(qa)>R.power(qb)?0:1,ok=+b.dataset.q===win;if(ok)right++;
  $('qhands').children[win].classList.add('won');$('qmsg').textContent=`${ok?'درست!':'نه.'} ${name([qa,qb][win])} از ${name([qa,qb][1-win])}${name(qa)===name(qb)?' دیگر (کارت‌های بزرگ‌تر)':''} قوی‌تر است.`;qdraw()};
$('qnext').onclick=quiz;

$('tabs').onclick=e=>{const b=e.target.closest('[data-tab]');if(!b)return;for(const x of $('tabs').children)x.classList.toggle('on',x===b);for(const id of ['play','mine','learn','quiz'])$(id).hidden=id!==b.dataset.tab};
fresh();grid();quiz();
})();
