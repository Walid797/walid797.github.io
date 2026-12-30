// The host's table of the site (engine.js), step by step, for RoomParityTest. Usage: node tools/make-room.js path/to/engine.js [step to print]
let seed=1; const u32=()=>{seed^=seed<<13;seed^=seed>>>17;seed^=seed<<5;seed>>>=0;return seed};
Object.defineProperty(globalThis,'crypto',{value:{getRandomValues:a=>{for(let i=0;i<a.length;i++)a[i]=u32();return a}},configurable:true});
const R=require(process.argv[2]?require('path').resolve(process.argv[2]):'../../ramji-online/public/engine.js'),fs=require('fs'),show=+process.argv[3]||0,hash=require('node:crypto').createHash;
const canon=v=>Array.isArray(v)?'['+v.map(canon).join(',')+']':v&&typeof v==='object'?'{'+Object.keys(v).filter(k=>v[k]!==undefined).sort().map(k=>JSON.stringify(k)+':'+canon(v[k])).join(',')+'}':JSON.stringify(v);
const out=[]; let step=0;
// the script's own choices use another generator, so both sides draw the same cards
let s2=7; const pick=n=>{s2=(s2*48271)%2147483647;return s2%n};
for(let g=0;g<14;g++){
  seed=1000+g; const r=R.room(); r.lead=0; let now=1e6; const on=[1,1,1];
  const names=['Ali','سارا','Parwiz <b>'],who=i=>({name:R.cleanName(names[i]),look:i*3,pic:'',lv:i+1,fr:i,ch:i+1,tb:i+2,bk:3-i,ti:1});
  const put=(o,ret)=>{step++;const seen=[{},{g:r.g,n:Math.max(0,r.log.length-2),m:Math.max(0,r.evn-1)},{g:r.g-1,n:3,m:0}];
    const v=[0,1,2].map(i=>{const x=JSON.parse(JSON.stringify(R.view(r,i,now,{...seen[i],on})));delete x.pay;return canon(x)});if(step===show)console.log(v.join('\n'));
    out.push(JSON.stringify({...o,now,on:[...on],ret,due:R.due(r),v:hash('sha256').update(v.join('\n')).digest('hex').slice(0,20)}))};
  const sit=i=>{const w=who(i);R.sit(r,i,{...w,want:w.look,fix:1})},act=(i,a,d)=>put({k:'act',i,a,d},R.act(r,i,a,JSON.parse(JSON.stringify(d)),now));
  out.push(JSON.stringify({k:'new',seed:1000+g})); sit(0); put({k:'sit',i:0},'');
  const people=g%3===0?3:g%3===1?2:1;
  for(let i=1;i<3;i++)if(i<people){sit(i);R.seated(r,now);put({k:'sit',i,s:1},'')}else act(0,'bot',{i});
  if(people===2){act(0,'unbot',{i:2});act(0,'unbot',{i:1});act(0,'bot',{i:2});act(0,'bot',{i:2})}
  for(let n=0;n<130;n++){
    if(pick(6)===0){now+=[1000,20000,65000,125000][pick(4)]}
    const next=()=>{now=Math.max(now,R.due(r)||now+500);const a=R.watch(r,on,now),b=R.advance(r,now);put({k:'time'},a||b?'1':'')};
    const human=[0,1,2].filter(i=>r.seats[i]&&!r.seats[i].bot),i=human[pick(human.length)]; if(!human.length)break;
    if(r.phase==='lobby'){next();continue}
    if(n===60&&people>1&&human.length>1){on[1]=0;next();now+=121000;next();on[1]=1;continue}
    if(n===75&&r.seats[1].bot){r.seats[1]=null;r.gone[1]=0;r.bot[1]=0;sit(1);R.seated(r,now);put({k:'sit',i:1,s:1,c:1},'');continue}
    if(n===90&&people===3){act(2,'leave',{});continue}
    const c=pick(12);
    if(c===0)act(i,'emo',{x:R.FACES[pick(12)],to:[-1,0,1,2,5][pick(5)]});
    else if(c===1)act(i,'msg',{x:['hello','  <i>hi</i>  there ','سلام دوستان','','😂'.repeat(130)][pick(5)],...(pick(2)?{q:pick(16)}:{})});
    else if(r.phase==='build'){
      if(c===2)act(i,'minus',{rid:r.rid});
      else if(c===3)act(i,'ready',{rid:r.rid,h:[[0,1,2]]});
      else if(c===4)act(i,'ready',{rid:r.rid-1,h:[]});
      else if(c<10){const h=R.arrange(r.D.all[i]);act(i,'ready',{rid:r.rid,h:pick(5)?h.reverse():h.slice(0,2)})}
      else next();
    }else if(c<8)act(i,'next',{rid:r.rid});
    else if(c===8&&r.firstAt){now=Math.max(r.restEnd,r.firstAt)+60001;next()}
    else next();
    if(pick(25)===0){const d=5000;for(const k of ['startAt','roundAt','buildEnd','showAt','restEnd'])if(r[k])r[k]+=d;r.bot=r.bot.map(b=>b&&b+d);if(r.gone)r.gone=r.gone.map(b=>b&&b+d);now+=d;put({k:'shift',d},'')}
    if(pick(40)===0){R.wake(r,now);put({k:'wake'},'')}
  }
}
if(!show)fs.writeFileSync(__dirname+'/../shared/src/desktopTest/resources/room.txt',out.join('\n')+'\n');console.log(out.length+' steps');
