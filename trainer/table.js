'use strict';
/* میز چیدن: همان شکل بازی اصلی. در تمرین، درس‌ها و امتحان به کار می‌رود */
const Builder=(()=>{
const {R,FA,face,tap,mini,name,order,bySuit,byRank,toast}=U;
return function(el,cards,opt={}){
  let hands=[],sel=[],suit=false,lit=[],locked=false;
  el.innerHTML=`<div class="felt">${opt.top?`<div class="top">${opt.top}</div>`:''}<div class="slots"></div><p class="say" role="status"></p><div class="hand"></div></div>
  <div class="row" style="margin-top:10px"><button data-a="sort"></button><button data-a="reset">از نو</button></div>`;
  const slots=el.querySelector('.slots'),say=el.querySelector('.say'),hand=el.querySelector('.hand'),sortb=el.querySelector('[data-a=sort]');
  const talk=(t,bad)=>{say.textContent=t;say.classList.toggle('bad',!!bad)};
  const free=()=>(suit?bySuit:byRank)(cards.filter(c=>!hands.some(h=>h.includes(c))));
  function draw(){
    const L=order(hands);
    slots.innerHTML=[0,1,2,3,4].map(i=>{const h=L[i],next=!h&&i===L.length;
      return `<button class="slot${h?' full':next?' next':''}" data-k="${h?h.join(','):''}" ${h?'':'disabled'}>${h?`${mini(h)}<small>${name(h)}</small><em>دست ${FA(i+1)} · ${FA(i+1)} امتیاز</em>`:next&&sel.length?`<span class="cs">${sel.map(c=>face(c,1)).join('')}</span><em>دست ${FA(i+1)}</em>`:`<small>دست ${FA(i+1)}</small><em>${FA(i+1)} امتیاز</em>`}</button>`}).join('');
    const f=free(),half=f.length>9?Math.ceil(f.length/2):f.length;
    hand.innerHTML=[f.slice(0,half),f.slice(half)].filter(x=>x.length).map(x=>`<div class="line">${x.map(c=>tap(c,sel.includes(c),lit.includes(c))).join('')}</div>`).join('');
    sortb.textContent=suit?'مرتب به عدد':'مرتب به خال';
    if(opt.change)opt.change(order(hands));
  }
  el.addEventListener('click',e=>{
    if(locked)return;
    const a=e.target.closest('[data-a]'),c=e.target.closest('[data-c]'),k=e.target.closest('.slot[data-k]');
    if(a){if(a.dataset.a==='sort')suit=!suit;else{hands=[];sel=[];lit=[];talk('')}draw()}
    else if(c){const n=+c.dataset.c; sel=sel.includes(n)?sel.filter(x=>x!==n):[...sel,n]; talk('');
      if(sel.length===3){
        if(!R.power(sel))talk('این سه کارت دست نمی‌شود. دست‌کم جفت، ردیف یا هم‌خال لازم است.',1);
        else if(hands.length===5)talk('پنج دست پر است. اول یکی را لمس کن تا باز شود.',1);
        else{const h=[...sel];hands.push(h);lit=lit.filter(x=>!h.includes(x));talk(`${name(h)} ساخته شد و دست ${FA(order(hands).indexOf(h)+1)} شد`)}
        sel=[];
      }
      draw()}
    else if(k&&k.dataset.k){hands=hands.filter(h=>h.join(',')!==k.dataset.k);talk('دست باز شد و کارت‌ها برگشت');draw()}
  });
  talk(opt.hint||'سه کارت را لمس کن. دست‌ها خودکار از قوی به ضعیف می‌نشینند.');
  draw();
  return {hands:()=>order(hands),talk,set(h){hands=h.map(x=>[...x]);sel=[];draw()},light(x){lit=x;draw()},lock(){locked=true}};
};
})();
