'use strict';
/* میز چیدن. جای خانه‌ها، جای کارت‌ها و رفتار لمس و کشیدن از تابع build خود بازی رامجی (app.js) برداشته شده است:
   هر کارت لمس‌شده به خانه جاری می‌رود؛ جای هر کارت در دست ثابت است؛ دست‌های کامل از قوی به ضعیف جابه‌جا می‌شوند. */
const Builder=(()=>{
const {R,FA,SUIT,rank,red,order}=U;
const W=412,CX=206,UP=210; /* UP: فاصله بالای میز اصلی که این‌جا لازم نیست */
const TP=[[102,306],[206,306],[310,306],[154,402],[258,402]].map(([x,y])=>[W-x,y-UP]); /* در فارسی آینه می‌شود: دست اول سمت راست */
const ORD=['اول','دوم','سوم','چهارم','پنجم'];
return function(el,ids,opt={}){
  const n0=opt.slots||5, three=n0===3, two=ids.length>9, rowY=n0>3?308:three?222:182, H=rowY+(two?86:0)+58, P=n0===5?TP:Array.from({length:n0},(_,i)=>[W/2+((n0-1)/2-i)*104,64]);
  const toolY=n0===5?167:three?118:39, toolX=[n0===5?46:36,n0===5?316:326];
  el.innerHTML=`<div class="boardbox"><div class="board" style="height:${H}px"><div class="topinfo">${opt.top||''}</div>
   ${P.map(([x,y],i)=>`<button class="tray" data-t="${i}" style="left:${x}px;top:${y}px">دست ${ORD[i]}${n0===5?`<small>${FA(i+1)} امتیاز</small>`:''}</button><span class="badge" style="left:${x}px;top:${y+44}px"></span>`).join('')}
   <button class="tool" data-a="sort" style="left:${toolX[0]}px;top:${toolY}px"></button><button class="tool" data-a="clear" style="left:${toolX[1]}px;top:${toolY}px">چیدن دوباره</button>
   <p class="bmsg" role="status" style="top:${rowY-62}px${three?';left:92px;right:92px':''}"></p></div></div>`;
  const box=el.querySelector('.boardbox'),board=el.querySelector('.board'),msg=board.querySelector('.bmsg'),sortb=board.querySelector('[data-a=sort]');
  const trays=[...board.querySelectorAll('.tray')],badges=[...board.querySelectorAll('.badge')];
  let k=1; const fit=()=>{const w=box.clientWidth;if(!w)return;k=Math.min(1.06,w/W);board.style.transform=`scale(${k})`;board.style.marginLeft=(w-W*k)/2+'px';box.style.height=H*k+'px'};
  new ResizeObserver(fit).observe(box); fit();

  const cards=ids.map(id=>{const e=document.createElement('button'),r=R.V(id),s=R.S(id);
    e.className='pc'+(red(id)?' red':'')+(r>10&&r<14?' hi':''); e.dataset.c=id; e.setAttribute('aria-label',rank(id)+SUIT[s]);
    e.innerHTML=`<b>${rank(id)}</b><i>${SUIT[s]}\uFE0E</i><u>${SUIT[s]}\uFE0E</u>`; board.append(e); return {id,r,s,el:e,x:0,y:0}});
  const B=P.map(()=>[null,null,null]), home=new Map(); let now=0,suit=false,drag=null,locked=false,moved=false;
  const pw=h=>R.power(h.map(c=>c.id)), tidy=h=>R.tidy(h.map(c=>c.id)).map(i=>cards.find(c=>c.id===i));
  const full=h=>h.every(Boolean);
  const at=c=>{for(let h=0;h<n0;h++){const i=B[h].indexOf(c);if(i>=0)return [h,i]}return null};
  const spot=c=>{const p=at(c);return p?[P[p[0]][0]+(p[1]-1)*23,P[p[0]][1]+(p[1]===1?0:1.5),.74,(p[1]-1)*7]:[home.get(c)[0],home.get(c)[1],1.06,home.get(c)[2]]};
  const put=(c,x,y,o)=>{c.el.style.transition=o.ms?`transform ${o.ms}ms cubic-bezier(.22,.8,.3,1)`:'none';c.el.style.zIndex=o.z;c.el.style.transform=`translate(${x}px,${y}px) rotate(${o.a||0}deg) scale(${o.k})`};
  const sort=()=>{const l=[...cards].sort((a,b)=>suit?a.s-b.s||b.r-a.r:b.r-a.r||a.s-b.s);
    const m=Math.min(9,l.length);l.forEach((c,i)=>home.set(c,(d=>[CX+d*(two?39.5:Math.min(46,340/m)),(i<9?rowY:rowY+86)+d*d*.55,d*1.6,i])(i<9?i-(m-1)/2:i-(l.length+8)/2)));sortb.textContent=suit?'ترتیب عددی':'ترتیب خال'};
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
    const least=Math.min(3,n0), need=least*3-B.map(h=>h.filter(Boolean).length).sort((a,b)=>b-a).slice(0,least).reduce((a,b)=>a+b);
    const ok=n>=least&&wrong<0&&part<0;
    const label=wrong>=0?`دست ${ORD[wrong]} معتبر نیست`:need>0?`${FA(need)} کارت دیگر بچینید`:part>=0?`دست ${ORD[part]} را کامل یا خالی کنید`:`آماده‌ام با ${FA(n)} دست`;
    if(!quiet)say(wrong>=0?'این سه کارت، ترکیب معتبری نیست':moved?'دست‌ها از قوی به ضعیف مرتب شد':ok&&n<n0?'هنوز خانه خالی داری؛ اگر می‌توانی پر کن':ok&&n0===5&&cards.length>15?`${FA(cards.length-15)} کارت اضافه به میدان می‌رود`:'کارت را لمس کنید یا بکشید',wrong>=0);
    badge();
    if(opt.change)opt.change(hands(),{ok,label});
  }
  /* زیر هر دست کامل: نام آن و، اگر مربی روشن باشد، شانس بردنش در همان نوبت */
  function badge(){badges.forEach((e,i)=>{const h=B[i];e.textContent=full(h)?pw(h)?U.name(h.map(c=>c.id))+(opt.odds&&opt.odds(i,pw(h))||''):'نامعتبر':'';e.hidden=!e.textContent})}
  const drop=c=>{const p=at(c);if(p)B[p[0]][p[1]]=null};
  const xy=e=>{const b=board.getBoundingClientRect();return [(e.clientX-b.left)/k,(e.clientY-b.top)/k]};
  /* همان کارتی که زیر انگشت دیده می‌شود: بالاترین کارت در جای نهایی‌اش، با حساب چرخش. اگر لمس کمی بیرون بود، نزدیک‌ترین کارت */
  const pick=(x,y,hit)=>{let top=null,z=-1,near=null,m=1;for(const c of cards){
    const [cx,cy,sc,a]=spot(c),r=a*Math.PI/180,dx=x-cx,dy=y-cy,u=Math.abs(dx*Math.cos(r)+dy*Math.sin(r))/sc,v=Math.abs(dy*Math.cos(r)-dx*Math.sin(r))/sc,q=at(c),n=q?q[1]:home.get(c)[3];
    if(c===hit&&u<=31&&v<=42)return c; /* مرورگر همین کارت را زیر انگشت می‌بیند و کارت در حال حرکت هم نیست */
    if(u<=29&&v<=40&&n>z){z=n;top=c}
    const d=Math.max(u/32,v/43);if(d<m){m=d;near=c}}return top||near};
  const tapCard=c=>{if(at(c)){now=at(c)[0];drop(c)}else{const i=B[now].indexOf(null);if(i>=0)B[now][i]=c}draw()};
  cards.forEach(card=>{const e=card.el;
    e.addEventListener('pointerdown',ev=>{ev.preventDefault();if(drag||locked)return;const [x,y]=xy(ev),c=pick(x,y,card);if(!c)return;drag={c,x,y,id:ev.pointerId,go:false};e.setPointerCapture(ev.pointerId)});
    e.addEventListener('pointermove',ev=>{if(!drag||ev.pointerId!==drag.id)return;const [x,y]=xy(ev);if(!drag.go&&Math.hypot(x-drag.x,y-drag.y)<8)return;drag.go=true;put(drag.c,x,y-22,{k:.95,z:600,ms:0})});
    const up=ev=>{
      if(!drag||ev.pointerId!==drag.id)return;const {c,go}=drag;drag=null;
      if(ev.type==='pointercancel')return draw();
      if(!go)return tapCard(c);
      const [x,y0]=xy(ev),y=y0-22,q=P.findIndex(p=>Math.abs(p[0]-x)<52&&Math.abs(p[1]-y)<46);
      if(q<0)drop(c);
      else{const from=at(c);let i=Math.max(0,Math.min(2,Math.round((x-P[q][0])/39)+1));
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
  sort(); draw(null,true); badge(); say(opt.hint||'کارت را لمس کنید یا بکشید');
  return {hands,badge,talk:say,
    all:()=>B.map(h=>h.filter(Boolean).map(c=>c.id)),
    set(h){B.forEach(x=>x.fill(null));h.forEach((hand,i)=>hand.forEach((id,j)=>B[i][j]=cards.find(c=>c.id===id)));now=0;draw(null,true);badge()},
    light(x){cards.forEach(c=>c.el.classList.toggle('lit',x.includes(c.id)))},
    lock(){locked=true;board.classList.add('locked')}};
};
})();
