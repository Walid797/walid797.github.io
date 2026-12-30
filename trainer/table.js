'use strict';
/* میز چیدن. جای خانه‌ها، جای کارت‌ها و رفتار لمس و کشیدن از تابع build خود بازی رامجی (app.js) برداشته شده است:
   هر کارت لمس‌شده به خانه جاری می‌رود؛ جای هر کارت در دست ثابت است؛ دست‌های کامل از قوی به ضعیف جابه‌جا می‌شوند. */
const Builder=(()=>{
const {R,FA,SUIT,rank,red,order}=U;
const W=412,H=448,CX=206,UP=210; /* UP: فاصله بالای میز اصلی که این‌جا لازم نیست */
const TP=[[102,306],[206,306],[310,306],[154,402],[258,402]].map(([x,y])=>[W-x,y-UP]); /* در فارسی آینه می‌شود: دست اول سمت راست */
const ORD=['اول','دوم','سوم','چهارم','پنجم'];
return function(el,ids,opt={}){
  el.innerHTML=`<div class="boardbox"><div class="board"><div class="topinfo">${opt.top||''}</div>
   ${TP.map(([x,y],i)=>`<button class="tray" data-t="${i}" style="left:${x}px;top:${y}px">دست ${ORD[i]}<small>${FA(i+1)} امتیاز</small></button>`).join('')}
   <button class="tool" data-a="sort" style="left:46px;top:${377-UP}px"></button><button class="tool" data-a="clear" style="left:316px;top:${377-UP}px">چیدن دوباره</button>
   <p class="bmsg" role="status"></p></div></div>`;
  const box=el.querySelector('.boardbox'),board=el.querySelector('.board'),msg=board.querySelector('.bmsg'),sortb=board.querySelector('[data-a=sort]');
  const trays=[...board.querySelectorAll('.tray')];
  let k=1; const fit=()=>{const w=box.clientWidth;if(!w)return;k=Math.min(1.06,w/W);board.style.transform=`scale(${k})`;board.style.marginLeft=(w-W*k)/2+'px';box.style.height=H*k+'px'};
  new ResizeObserver(fit).observe(box); fit();

  const cards=ids.map(id=>{const e=document.createElement('button'),r=R.V(id),s=R.S(id);
    e.className='pc'+(red(id)?' red':'')+(r>10&&r<14?' hi':''); e.dataset.c=id; e.setAttribute('aria-label',rank(id)+SUIT[s]);
    e.innerHTML=`<b>${rank(id)}</b><i>${SUIT[s]}\uFE0E</i><u>${SUIT[s]}\uFE0E</u>`; board.append(e); return {id,r,s,el:e,x:0,y:0}});
  const B=TP.map(()=>[null,null,null]), home=new Map(); let now=0,suit=false,drag=null,locked=false,moved=false;
  const pw=h=>R.power(h.map(c=>c.id)), tidy=h=>R.tidy(h.map(c=>c.id)).map(i=>cards.find(c=>c.id===i));
  const full=h=>h.every(Boolean);
  const at=c=>{for(let h=0;h<5;h++){const i=B[h].indexOf(c);if(i>=0)return [h,i]}return null};
  const spot=c=>{const p=at(c);return p?[TP[p[0]][0]+(p[1]-1)*23,TP[p[0]][1]+(p[1]===1?0:1.5),.74,(p[1]-1)*7]:[home.get(c)[0],home.get(c)[1],1.06,home.get(c)[2]]};
  const put=(c,x,y,o)=>{c.el.style.transition=o.ms?`transform ${o.ms}ms cubic-bezier(.22,.8,.3,1)`:'none';c.el.style.zIndex=o.z;c.el.style.transform=`translate(${x}px,${y}px) rotate(${o.a||0}deg) scale(${o.k})`};
  const sort=()=>{const l=[...cards].sort((a,b)=>suit?a.s-b.s||b.r-a.r:b.r-a.r||a.s-b.s);
    l.forEach((c,i)=>home.set(c,(d=>[CX+d*39.5,(i<9?508-UP:594-UP)+d*d*.55,d*1.6,i])(i<9?i-4:i-(l.length+8)/2)));sortb.textContent=suit?'ترتیب عددی':'ترتیب خال'};
  /* دست‌های کاملِ معتبر خودشان از قوی به ضعیف جابه‌جا می‌شوند؛ دست نیمه‌کاره سر جایش می‌ماند */
  const settle=()=>{
    B.forEach((h,i)=>B[i]=[...tidy(h.filter(Boolean)),null,null,null].slice(0,3));
    const w=B.map((h,i)=>i).filter(i=>full(B[i])&&pw(B[i])),l=w.map(i=>B[i]),o=[...l].sort((a,b)=>pw(b)-pw(a));
    w.forEach((i,n)=>B[i]=o[n]); return o.some((h,n)=>h!==l[n]);
  };
  const hands=()=>order(B.filter(h=>full(h)&&pw(h)).map(h=>h.map(c=>c.id)));
  const say=(t,bad)=>{msg.textContent=t;msg.classList.toggle('bad',!!bad)};
  function draw(skip,quiet){
    moved=settle();
    cards.forEach(c=>{if(c!==skip){const [x,y,sc,a]=spot(c),q=at(c);put(c,x,y,{k:sc,a,z:40+(q?q[1]:home.get(c)[3]),ms:240});c.el.setAttribute('aria-pressed',!!q)}});
    if(full(B[now])){const n=B.findIndex(h=>h.includes(null));if(n>=0)now=n}
    trays.forEach((t,i)=>t.className='tray'+(B[i].some(Boolean)?' has':'')+(full(B[i])?pw(B[i])?' full':' bad':i===now?' now':''));
    const n=B.filter(full).length, wrong=B.findIndex(h=>full(h)&&!pw(h)), part=B.findIndex(h=>!full(h)&&h.some(Boolean));
    const need=9-B.map(h=>h.filter(Boolean).length).sort((a,b)=>b-a).slice(0,3).reduce((a,b)=>a+b);
    const ok=n>2&&wrong<0&&part<0;
    const label=wrong>=0?`دست ${ORD[wrong]} معتبر نیست`:need>0?`${FA(need)} کارت دیگر بچینید`:part>=0?`دست ${ORD[part]} را کامل یا خالی کنید`:`آماده‌ام با ${FA(n)} دست`;
    if(!quiet)say(wrong>=0?'این سه کارت، ترکیب معتبری نیست':moved?'دست‌ها از قوی به ضعیف مرتب شد':ok&&n<5?'دست چهارم و پنجم اختیاری است':ok&&cards.length>15?`${FA(cards.length-15)} کارت اضافه به میدان می‌رود`:'کارت را لمس کنید یا بکشید',wrong>=0);
    if(opt.change)opt.change(hands(),{ok,label});
  }
  const drop=c=>{const p=at(c);if(p)B[p[0]][p[1]]=null};
  const xy=e=>{const b=board.getBoundingClientRect();return [(e.clientX-b.left)/k,(e.clientY-b.top)/k]};
  /* کارت از روی جای نهایی‌اش پیدا می‌شود، نه کارتی که هنوز در حرکت است */
  const pick=(x,y)=>{let best=null,m=1;for(const c of cards){const [cx,cy,sc]=spot(c),d=Math.max(Math.abs(x-cx)/(29*sc+2),Math.abs(y-cy)/(40*sc+2));if(d<m){m=d;best=c}}return best};
  const tapCard=c=>{if(at(c)){now=at(c)[0];drop(c)}else{const i=B[now].indexOf(null);if(i>=0)B[now][i]=c}draw()};
  cards.forEach(card=>{const e=card.el;
    e.addEventListener('pointerdown',ev=>{ev.preventDefault();if(drag||locked)return;const [x,y]=xy(ev),c=pick(x,y);if(!c)return;drag={c,x,y,id:ev.pointerId,go:false};e.setPointerCapture(ev.pointerId)});
    e.addEventListener('pointermove',ev=>{if(!drag||ev.pointerId!==drag.id)return;const [x,y]=xy(ev);if(!drag.go&&Math.hypot(x-drag.x,y-drag.y)<8)return;drag.go=true;put(drag.c,x,y-22,{k:.95,z:600,ms:0})});
    const up=ev=>{
      if(!drag||ev.pointerId!==drag.id)return;const {c,go}=drag;drag=null;
      if(ev.type==='pointercancel')return draw();
      if(!go)return tapCard(c);
      const [x,y0]=xy(ev),y=y0-22,q=TP.findIndex(p=>Math.abs(p[0]-x)<52&&Math.abs(p[1]-y)<46);
      if(q<0)drop(c);
      else{const from=at(c);let i=Math.max(0,Math.min(2,Math.round((x-TP[q][0])/39)+1));
        if(B[q][i]&&B[q].includes(null)&&!(from&&from[0]===q))i=B[q].indexOf(null);
        const old=B[q][i];drop(c);B[q][i]=c;if(old&&old!==c&&from)B[from[0]][from[1]]=old}
      draw();
    };
    e.addEventListener('pointerup',up); e.addEventListener('pointercancel',up);
    /* صفحه‌کلید */
    e.addEventListener('click',ev=>{if(ev.detail===0&&!locked)tapCard(card)});
  });
  board.addEventListener('click',e=>{
    if(locked)return;const t=e.target.closest('.tray'),a=e.target.closest('[data-a]');
    if(t){now=+t.dataset.t;draw()}
    else if(a){if(a.dataset.a==='sort'){suit=!suit;sort()}else{B.forEach(h=>h.fill(null));now=0}draw()}
  });
  sort(); draw(null,true); say(opt.hint||'کارت را لمس کنید یا بکشید');
  return {hands,talk:say,
    set(h){B.forEach(x=>x.fill(null));h.forEach((hand,i)=>hand.forEach((id,j)=>B[i][j]=cards.find(c=>c.id===id)));now=0;draw(null,true)},
    light(x){cards.forEach(c=>c.el.classList.toggle('lit',x.includes(c.id)))},
    lock(){locked=true;board.classList.add('locked')}};
};
})();
