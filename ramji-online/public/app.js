'use strict';
{
const R=Ramji,$=i=>document.getElementById(i), fa=n=>lang==='fa'?String(n).replace(/\d/g,d=>'۰۱۲۳۴۵۶۷۸۹'[d]):String(n);
const LS={get(k){try{return JSON.parse(localStorage.getItem(k))}catch(e){return null}},set(k,v){try{localStorage.setItem(k,JSON.stringify(v))}catch(e){}},del(k){try{localStorage.removeItem(k)}catch(e){}}};
const calm=matchMedia('(prefers-reduced-motion: reduce)').matches;
/* داخل اپ نیتیو (?app=me): فقط بخش‌های حساب من (لیول، سکه، ماموریت، چهره، جایزه و فروشگاه) از همین سایت، تا برای تغییرشان اپ نو لازم نشود */
const QS=new URLSearchParams(location.search), FULL=QS.get('app')==='full', APP=FULL||QS.get('app')==='me', APPG=FULL&&QS.has('g'), NAT=FULL&&QS.has('n'), /* «من» در خود اپ ساخته می‌شود و این‌جا تنها صفحه‌های آن است */ APPPAGES=['acct','level','gifts','quest','hist','learn','blk','panel','reps','cloud'], toApp=k=>{location.href='ramji-app://'+k};
let appReady=false;
/* S آخرین وضعیت میز از سرور (یا از موتور داخل گوشی). شماره محلی ۰ همیشه خود من است */
let AC=null; /* پخش‌کننده صدا، با نخستین لمس ساخته می‌شود */
let WATCH=0; /* شماره تماشاچی، اگر خودم فقط تماشا می‌کنم */
let PEEK=0, saidPeek=0; /* مالک از پنل ادمین میز را آرام می‌بیند: دیده نمی‌شود، صدا نمی‌شنود */
let S=null, skew=0, cr=0, src=null, me=LS.get('ramji-me');
const now=()=>Date.now()+skew, loc=i=>(i-S.you+3)%3, srv=p=>(p+S.you)%3, mapped=l=>[0,1,2].map(p=>l[srv(p)]);
const stale=()=>S&&cr&&S.rid>cr; /* دیگران به دور بعد رفته‌اند: حرکت‌های مانده بدون معطلی تمام می‌شود */
/* ساعت سرور: هر پاسخ یک بازه می‌دهد که ساعت درست حتماً در آن است؛ نمونه‌ای که کم‌ترین معطلی را داشته بهترین است */
let CK=null; const tell=(n,a,b)=>{const r=b-a;if(!(r>=0)||!Number.isFinite(n))return;if(!CK||r<=CK.r*1.1||skew<n-b-5||skew>n-a+5||b-CK.t>120000||b<CK.t){skew=Math.round(n-(a+b)/2);CK={r,t:b}}};
/* خط زمانی مشترک: هر حرکت سر وقت سرور آغاز می‌شود، نه پس از پایان حرکت پیشین در این گوشی. پس گوشی کند یا دیررسیده جا نمی‌ماند؛ خودش را می‌رساند */
const LEAD=900; let BT=0, RT=1, OWN=0; const mark=x=>{BT=src.solo?now():x;RT=1;OWN=0}, lag=()=>!BT||src.solo?0:Math.max(0,now()-BT);
const beat=ms=>{if(REC){REC.t+=ms;return Promise.resolve()}if(stale()||src.solo&&calm)return wait(ms);if(src.solo){BT=Math.max(BT,now()-250)+ms;return new Promise(r=>setTimeout(r,Math.max(0,BT-now())))}
  /* گوشی‌ای که خبر دیرتر به آن رسیده نمی‌پرد: همه حرکت‌ها را کمی تندتر، ولی روان و کامل نشان می‌دهد تا آرام به دیگران برسد */
  const g=lag(), n=now(); BT+=ms; RT=g<=80?1:g>5000?.2:Math.max(.5,1-g/2000); OWN=Math.max(BT,(n-OWN<400?OWN:n)+ms*RT); return new Promise(r=>setTimeout(r,Math.max(0,OWN-n)))};
/* ---------- فیلم حرکت کارت‌ها ----------
   پیش‌تر هر حرکت را یک تایمر جدا آغاز می‌کرد؛ گوشی که لحظه‌ای مشغول می‌شد، حرکت‌ها نامنظم و پرشی می‌شد.
   اکنون همه راه هر کارت از پیش حساب و یک‌جا به بخش نمایش گوشی سپرده می‌شود؛ آن بخش جدا از کد بازی کار می‌کند، پس مشغول شدن کد به حرکت دست نمی‌زند.
   گوشی دیررسیده همان فیلم را با یک سرعت ثابت کمی تندتر می‌بیند و همزمان با دیگران تمام می‌کند */
let REC=null; const cue=f=>{if(!REC)return f();REC.q.push([REC.t,f])};
const BEZ=(()=>{const N=100,t=[0],q=(a,b,u)=>3*a*u*(1-u)**2+3*b*u*u*(1-u)+u**3;let j=0;for(let i=1;i<=N;i++){while(j<1&&q(.22,.3,j)<i/N)j+=.002;t.push(Math.min(1,q(.8,1,j)))}t[N]=1;return u=>{const x=Math.max(0,Math.min(1,u))*N,i=Math.min(N-1,Math.floor(x));return t[i]+(t[i+1]-t[i])*(x-i)}})();
const TF=p=>`translate(${p.x.toFixed(2)}px,${p.y.toFixed(2)}px) rotate(${p.a.toFixed(2)}deg) scale(${p.k.toFixed(3)})`;
function shoot(c,x,y,o){
  const {k=1,a=0,z=10,ms=380,up=false,late=0,fl=0}=o, to={x,y,a,k}; let m=REC.m.get(c); if(!m)REC.m.set(c,m={from:{x:c.x||0,y:c.y||0,a:c.a||0,k:c.k||1},l:[],up:c.el.classList.contains('up')});
  m.l.push({s:REC.t+late,d:ms,to,hop:ms>300&&Math.hypot(x-c.x,y-c.y)>70});
  const turn=up!==m.up; m.up=up; cue(()=>{c.el.style.zIndex=z;if(!turn)return;const F=ms?300/RT1:0,w=fl/RT1;c.el.style.setProperty('--fl',w+F/2+'ms');c.el.classList.toggle('up',!!up);if(F)c.el.firstChild.animate([{transform:'scaleX(1)'},{transform:'scaleX(.03)',offset:.5},{transform:'scaleX(1)'}],{duration:F,delay:w,easing:'ease-in-out'})});
  Object.assign(c,{x,y,k,a,z});
}
/* فیلم نیمه‌کاره یا تمام‌شده را به جای واقعی کارت می‌سپارد */
function land(c,end){const a=c.an;c.an=null;const T=end?TF(c):getComputedStyle(c.el).transform;c.el.style.transition='none';c.el.style.transform=T;a.onfinish=null;a.cancel();if(!end)void c.el.offsetWidth}
let RT1=1;
async function film(fn){
  if(calm||REC||stale()||!document.body.animate)return fn();
  const r=REC={t:0,q:[],m:new Map()}; let out; try{out=await fn()}finally{REC=null}
  const all=r.t, lite=document.body.classList.contains('lite'); let end=all; for(const m of r.m.values()){m.l.sort((a,b)=>a.s-b.s);for(const s of m.l)end=Math.max(end,s.s+s.d)}
  const made=[]; for(const [c,m] of r.m){
    const K=[]; let p=m.from, last=0; const add=(t,q)=>{last=Math.max(last,Math.min(1,t/end));K.push({offset:last,transform:TF(q)})}; add(0,p);
    m.l.forEach((s,i)=>{const e=Math.max(s.s,Math.min(s.s+s.d,i+1<m.l.length?m.l[i+1].s:1e9)), f=p; add(s.s,f); const n=s.d?Math.max(1,Math.ceil((e-s.s)/45)):1;
      for(let j=1;j<=n;j++){const u=s.d?(e-s.s)*j/n/s.d:1,v=BEZ(u),h=s.hop&&!lite?1+.17*Math.sin(Math.PI*Math.min(1,u)**.66):1;p={x:f.x+(s.to.x-f.x)*v,y:f.y+(s.to.y-f.y)*v,a:f.a+(s.to.a-f.a)*v,k:(f.k+(s.to.k-f.k)*v)*h};add(s.s+(e-s.s)*j/n,p)}});
    add(end,p); made.push([c,K]);
  }
  /* همه چیز آماده است؛ حالا سر وقت مشترک آغاز می‌شود. دیررسیده کمی تندتر پیش می‌رود و همین که به دیگران رسید، سرعت عادی می‌شود */
  if(BT>now())await new Promise(o=>setTimeout(o,BT-now()));
  const g=lag(), p0=g>=all?all:Math.max(0,g-2500), late=g-p0, fast=late>60&&p0<all; let rate=fast?Math.min(1.7,Math.max(1.2,1+late/3000)):1, t0=performance.now(), pp=p0; RT1=rate; BT+=all;
  const A=made.map(([c,K])=>{if(c.an)land(c);const a=c.an=c.el.animate(K,{duration:end,fill:'both'});a.playbackRate=rate;a.currentTime=p0;a.onfinish=()=>{if(c.an===a)land(c,true)};return a});
  const act=f=>{try{f()}catch(e){console.error(e)}}; /* عیب یک جلوه نباید بازی را نگه دارد */
  const at=()=>pp+(performance.now()-t0)*rate, even=fast?t0+late/(rate-1):0; r.q.push([all,()=>{}]); let i=0, ev=!fast;
  let sp=0; const ahead=()=>{const T=at();while(sp<r.q.length&&r.q[sp][0]<=T+450*rate){const q=r.q[sp++],f=q[1].snd&&q[1];if(f&&q[0]>=T-120){q[1]=()=>{};act(()=>f(Math.max(0,(q[0]-T)/rate/1000)))}else if(f)q[1]=()=>{}}}; /* صدا از پیش به ساعت بلندگو سپرده می‌شود؛ دیرتر از ۰٫۱۲ ثانیه دیگر پخش نمی‌شود */
  while(i<r.q.length){
    if(stale()){for(;i<r.q.length;i++)act(r.q[i][1]);for(const c of r.m.keys())if(c.an)land(c,true);break}
    if(!ev&&performance.now()>=even){pp=at();t0=performance.now();rate=RT1=1;ev=true;for(const a of A)if(a.playState==='running')a.updatePlaybackRate?a.updatePlaybackRate(1):a.playbackRate=1}
    ahead(); while(i<r.q.length&&r.q[i][0]<=at()+4)act(r.q[i++][1]); if(i<r.q.length)await new Promise(o=>setTimeout(o,Math.max(4,Math.min(250,(r.q[i][0]-at())/rate,ev?250:even-performance.now()))));
  }
  return out;
}
const wait=ms=>REC?beat(ms):new Promise(r=>setTimeout(r,stale()?0:calm?Math.min(ms,ms>900?ms:60):ms));
const SU=['♠','♥','♣','♦'], RK={11:'J',12:'Q',13:'K',14:'A'}, NAMES=['','',''];
/* ===== زبان‌ها: پیش‌فرض انگلیسی. همه نوشته‌های بازی فقط همین‌جاست ===== */
const T={
en:{name:'Ramji',lead:'Three players, one table, first to 100',yourName:'Your name',
 
 empty:'Empty seat',pc:'Computer',fullT:'Table full, starting the game',
 
 you:n=>`${n} (you)`,and:' and ',
 scores:'Scores',listT:'Score sheet',listP:'Tap a round to see who won each hand.',close:'Close',quit:'Leave table',sure:'Are you sure?',time:'Time left',voice:'Voice',emoji:'Emoji',chat:'Chat',emojiFor:'Send emoji to',all:'Everyone',msgs:'Messages',write:'Write a message',send:'Send',
 fast:['Well played!','Please hurry','What a hand!','Better luck next time','One minute, please'],
 pts:n=>`${n<0?'−'+-n:n} ${Math.abs(n)===1?'point':'points'}`,inRound:n=>`${n} this round`,hand:n=>`Hand ${n+1}`,round:n=>`Round ${n}`,live:'In play',noneYet:'No hand has been played yet.',noHands:'This round ended without playing the hands.',noRounds:'No round has finished yet.',noHand:'No hand',sum:'Total of 100',
 shuffling:'Shuffling the cards',dealing:p=>p?`${NAMES[p]} is dealing`:'You are dealing',dealer:'Dealer',field:'Field card',fieldTo:p=>p?`goes to ${NAMES[p]}`:'goes to you',four:'Four 4s',fourP:p=>`${NAMES[p]} ${p?'scores':'score'} 15 points`,
 arranging:'Arranging',arrangeMe:'Arrange your hands',readyWith:n=>`Ready, ${n} hands`,byRank:'Sort by rank',bySuit:'Sort by suit',clear:'Start over',bad:n=>`Hand ${n+1} is not valid`,badTip:'Not a set, sequence, flush or pair',need:n=>`Place ${n} more ${n===1?'card':'cards'}`,part:n=>`Fill or empty hand ${n+1}`,go:n=>`Ready with ${n} hands`,
 moved:'Hands reordered, strongest first',optional:'Hands 4 and 5 are optional',extra:n=>`${n} spare cards go to the field`,tip:'Tap a card or drag it',minus:n=>`Minus ${n}`,minusTip:n=>`The round ends and you lose ${n} points`,minusOff:'Minus closed',minusShut:n=>`${n} dropped spare cards, so minus is closed`,
 minusNote:'Minus',waiting:'Waiting for the others',timeUp:'Time is up',kept:n=>`Your ${n} valid hands were kept`,allReady:'Everyone is ready',waitFor:l=>`Waiting for ${l}`,ready:'ready',
 opens:p=>p?`${NAMES[p]} opens first`:'You open first',nobody:'Nobody has a hand',folded:'Folded',gets:p=>`The points go to ${p?NAMES[p]:'you'}`,tie:p=>`Tie: ${p?NAMES[p]:'you'} played last and ${p?'wins':'win'}`,won:p=>p?`${NAMES[p]} wins`:'You win',
 hammer:'Hammer',hammerP:p=>`${NAMES[p]} won all five hands: 20 points`,over:n=>`Round ${n} is over`,winner:(l,many)=>`${l} ${many||l===NAMES[0]?'win':'wins'} the game`,again:'Ready for a new game',next:'Ready for the next round',other:'فارسی'},
fa:{name:'رامجی',lead:'سه بازیکن، یک میز، تا ۱۰۰ امتیاز',yourName:'نام شما',
 
 empty:'جای خالی',pc:'کامپیوتر',fullT:'میز تکمیل شد؛ بازی آغاز می‌شود',
 
 you:n=>`${n} (شما)`,and:' و ',
 scores:'امتیازها',listT:'جدول امتیازها',listP:'برای دیدن برنده هر دست، روی دور آن بزنید.',close:'بستن',quit:'ترک میز',sure:'مطمئن هستید؟',time:'زمان باقی‌مانده',voice:'صدا',emoji:'ایموجی',chat:'پیام',emojiFor:'ارسال ایموجی به',all:'همه',msgs:'پیام‌ها',write:'پیام خود را بنویسید',send:'ارسال',
 fast:['آفرین!','لطفاً سریع‌تر','چه دست خوبی!','این بار بخت یارت نبود','لطفاً یک دقیقه صبر کنید'],
 pts:n=>n<0?`منفی ${fa(-n)}`:`${fa(n)} امتیاز`,inRound:n=>`${fa(n)} در این دور`,hand:n=>`دست ${ORD[n]}`,round:n=>`دور ${fa(n)}`,live:'در جریان',noneYet:'هنوز دستی بازی نشده است.',noHands:'این دور بدون بازی دست‌ها پایان یافت.',noRounds:'هنوز دوری پایان نیافته است.',noHand:'بدون دست',sum:'مجموع از ۱۰۰',
 shuffling:'در حال بُر زدن کارت‌ها',dealing:p=>p?`${NAMES[p]} کارت‌ها را توزیع می‌کند`:'شما کارت‌ها را توزیع می‌کنید',dealer:'توزیع‌کننده',field:'کارت میدان',fieldTo:p=>p?`به ${NAMES[p]} رسید`:'به شما رسید',four:'چهاروالی',fourP:p=>`${NAMES[p]} ۱۵ امتیاز ${p?'گرفت':'گرفتید'}`,
 arranging:'در حال چیدن',arrangeMe:'دست‌ها را بچینید',readyWith:n=>`آماده، ${fa(n)} دست`,byRank:'ترتیب عددی',bySuit:'ترتیب خال',clear:'چیدن دوباره',bad:n=>`دست ${ORD[n]} معتبر نیست`,badTip:'این سه کارت، ترکیب معتبری نیست',need:n=>`${fa(n)} کارت دیگر بچینید`,part:n=>`دست ${ORD[n]} را کامل یا خالی کنید`,go:n=>`آماده‌ام با ${fa(n)} دست`,
 moved:'دست‌ها از قوی به ضعیف مرتب شد',optional:'دست چهارم و پنجم اختیاری است',extra:n=>`${fa(n)} کارت اضافه به میدان می‌رود`,tip:'روی کارت بزنید یا آن را بکشید',minus:n=>`منفی ${fa(n)}`,minusTip:n=>`دور پایان می‌یابد و ${fa(n)} امتیاز از شما کم می‌شود`,minusOff:'منفی بسته شد',minusShut:n=>`${n} کارت‌های اضافه را گذاشت؛ منفی بسته شد`,
 minusNote:'منفی',waiting:'در انتظار دیگران',timeUp:'زمان به پایان رسید',kept:n=>`${fa(n)} دست معتبر شما پذیرفته شد`,allReady:'هر سه آماده‌اند',waitFor:l=>`در انتظار ${l}`,ready:'آماده',
 opens:p=>p?`${NAMES[p]} نخست کارت‌ها را نشان می‌دهد`:'شما نخست کارت‌ها را نشان می‌دهید',nobody:'هیچ‌کس دستی ندارد',folded:'بدون دست',gets:p=>`امتیاز به ${NAMES[p]} رسید`,tie:p=>`مساوی؛ ${NAMES[p]} آخر بازی ${p?'کرد و برد':'کردید و بردید'}`,won:p=>`${NAMES[p]} ${p?'برد':'بردید'}`,
 hammer:'چکش',hammerP:p=>`${NAMES[p]} هر پنج دست را ${p?'برد':'بردید'}: ۲۰ امتیاز`,over:n=>`دور ${fa(n)} پایان یافت`,winner:(l,many)=>`${l} برنده ${many?'شدند':l===NAMES[0]?'شدید':'شد'}`,again:'آماده‌ام، بازی تازه',next:'آماده‌ام، دور بعدی',other:'English'}};
Object.assign(T.en,{awayT:n=>`${n} lost the connection. Tap their picture to let the computer play.`,subAsk:n=>`Tap again: the computer plays until ${n} returns.`,subbed:n=>`The computer plays until ${n} returns.`,cameBack:n=>`${n} is back.`,kept:n=>n===1?'Your one valid hand was kept':`Your ${n} valid hands were kept`,hello:'Start playing',helloP:'No account needed. Asked only once on this phone.',invitedBy:'You are invited to a Ramji table.',joinT:'Join the table',needName:'Enter your name first',meN:'You',bot:n=>`Computer ${n}`,guestL:'Guest',rename:'Edit',save:'Save',
 newT:'Play with friends',newP:'Open a table and send its link',solo:'Play the computer',backP:'Connecting to your table. It opens by itself when the internet is back.',netBack:'The internet is back',opts:'Options',lostH:'Connection lost',lostP:'Your place is kept for 2 minutes. If the internet returns in time, the game continues by itself. What would you like to do?',backQ:'Your table with friends is still open. What would you like to do?',askWait:'Wait and continue the game',askPc:'Play the computer offline',askOut:'Leave the table',askBack:'Return to the table',askStay:'Continue with the computer',ver:v=>`Version ${v}`,verNew:v=>`Updated to version ${v}`,verWait:'A new version is ready. It opens after this game.',offMode:'No internet. You are playing the computer.',out:'You were away too long, so the computer took your place at the table.',outT:n=>`${n} ran out of time and left the table. The computer takes over.`,lastMin:'Last minute: press the button, or you leave the table.',soloP:'Works without internet',soloGo:'Continue or start a new game',pcQ:a=>`You have an unfinished game. You have ${a[0]} points, the computers ${a[1]} and ${a[2]}.`,pcOld:'Continue the previous game',pcNew:'New game',pcNo:'Back',soloNew:'Start a new game with the computer',install:'Install Ramji on this phone',iosP:'In Safari, tap Share, then “Add to Home Screen”.',
 tableT:'Your table',lobbyP:'The game starts when three players are seated.',share:'Send table link',shareP:'Anyone with this link can take a seat',shareX:'Join my Ramji table:',copied:'Table link copied. Send it to your friends.',seated:n=>`${n} of 3 seated`,unpc:'Remove',
 gone:'This table is no longer open.',seat:'You are no longer at this table.',full:'This table already has three players.',netE:'No internet connection. Please try again.',slow:'Too many tries. Please wait a few minutes.',lost:'Reconnecting…',away:'Offline',left:n=>`${n} left. The computer plays on.`,
 minusT:(p,n)=>p?`Minus ${n} for ${NAMES[p]}`:`Minus ${n} for you`,minusP:p=>p?`${NAMES[p]} ended the round. Nobody else scores.`:'The others score 0 this round',lockedE:'Someone was faster, so minus is closed',
 micOn:'Your voice is on',micOff:'Your voice is off',micNo:'The microphone is blocked. Allow it in your browser settings.',sound:'Game sounds',sndOn:'Game sounds are on',sndOff:'Game sounds are off',tapHear:n=>`Tap the screen to hear ${n}.`});
Object.assign(T.fa,{awayT:n=>`اتصال ${n} قطع شد. برای بازی کردن کامپیوتر به جای او، روی عکسش بزنید.`,subAsk:n=>`دوباره بزنید: تا برگشت ${n} کامپیوتر بازی می‌کند.`,subbed:n=>`تا برگشت ${n}، کامپیوتر به جای او بازی می‌کند.`,cameBack:n=>`${n} برگشت.`,hello:'شروع بازی',helloP:'به حساب نیاز نیست. در این گوشی فقط یک بار پرسیده می‌شود.',invitedBy:'شما به یک میز رامجی دعوت شده‌اید.',joinT:'نشستن سر میز',needName:'نخست نام خود را بنویسید',meN:'شما',bot:n=>`کامپیوتر ${fa(n)}`,guestL:'مهمان',rename:'ویرایش',save:'ذخیره',
 newT:'بازی با دوستان',newP:'میز باز کنید و لینک آن را بفرستید',solo:'بازی با کامپیوتر',backP:'در حال اتصال به میز شما. با آمدن انترنت خودش باز می‌شود.',netBack:'انترنت برگشت',opts:'گزینه‌ها',lostH:'انترنت قطع شد',lostP:'جای شما ۲ دقیقه نگه داشته می‌شود. اگر انترنت تا آن وقت برگردد، بازی خودش ادامه می‌یابد. چه می‌خواهید؟',backQ:'میز شما با دوستان هنوز باز است. چه می‌خواهید؟',askWait:'صبر می‌کنم و ادامه می‌دهم',askPc:'بازی آفلاین با کامپیوتر',askOut:'خروج از میز',askBack:'بازگشت به میز',askStay:'ادامه بازی با کامپیوتر',ver:v=>`نسخه ${fa(v)}`,verNew:v=>`به نسخه ${fa(v)} نو شد`,verWait:'نسخه نو آماده است؛ پس از این بازی باز می‌شود.',offMode:'انترنت نیست. با کامپیوتر بازی می‌کنید.',out:'مهلت شما تمام شد و کامپیوتر جای شما را سر میز گرفت.',outT:n=>`مهلت ${n} تمام شد و از میز خارج شد. کامپیوتر به جای او بازی می‌کند.`,lastMin:'یک دقیقه آخر: دکمه را بزنید، وگرنه از میز خارج می‌شوید.',soloP:'بدون اینترنت هم کار می‌کند',soloGo:'ادامه یا بازی جدید',pcQ:a=>`یک بازی نیمه‌کاره دارید. امتیاز شما ${fa(a[0])} است و کامپیوترها ${fa(a[1])} و ${fa(a[2])}.`,pcOld:'ادامه بازی قبلی',pcNew:'بازی جدید',pcNo:'بازگشت',soloNew:'شروع بازی تازه با کامپیوتر',install:'نصب رامجی در این گوشی',iosP:'در سافاری دکمه اشتراک‌گذاری و سپس «Add to Home Screen» را بزنید.',
 tableT:'میز شما',lobbyP:'با حضور سه بازیکن، بازی آغاز می‌شود.',share:'ارسال لینک میز',shareP:'هر کس این لینک را داشته باشد می‌تواند سر میز بنشیند',shareX:'به میز رامجی من بیایید:',copied:'لینک میز کاپی شد. آن را برای دوستان خود بفرستید.',seated:n=>`${fa(n)} از ۳ بازیکن`,unpc:'برداشتن',
 gone:'این میز دیگر باز نیست.',seat:'شما دیگر سر این میز نیستید.',full:'این میز سه بازیکن دارد و پر است.',netE:'اینترنت وصل نیست. دوباره تلاش کنید.',slow:'تلاش‌ها زیاد شد. چند دقیقه صبر کنید.',lost:'در حال اتصال دوباره…',away:'آفلاین',left:n=>`${n} رفت؛ کامپیوتر به جای او بازی می‌کند.`,
 minusT:(p,n)=>p?`منفی ${fa(n)} برای ${NAMES[p]}`:`منفی ${fa(n)} برای شما`,minusP:p=>p?`${NAMES[p]} دور را پایان داد؛ دیگران امتیازی نگرفتند`:'دیگران در این دور امتیازی نگرفتند',lockedE:'دیگری زودتر آماده شد؛ منفی بسته شد',
 micOn:'صدای شما روشن است',micOff:'صدای شما خاموش است',micNo:'میکروفون اجازه ندارد. در تنظیمات مرورگر اجازه دهید.',sound:'صدای بازی',sndOn:'صدای بازی روشن است',sndOff:'صدای بازی خاموش است',tapHear:n=>`برای شنیدن ${n} صفحه را لمس کنید.`});
Object.assign(T.en,{aId:'Your ID',aCopyId:'Copy your ID',aIdOk:'ID copied.',aFind:'Find a friend by ID',aFindP:'8-digit ID',aFindB:'Search',aBadId:'An ID has 8 digits.',aNoOne:'Nobody has this ID. Check the digits.',aSelf:'This is your own ID',aFr:'Friend',aSent2b:'Sent',aAddB:'Add friend',aG:'Continue with Google',aF:'Continue with Facebook',aWhy:'Optional: keeps your friends and shows your photo.',aPriv:'Privacy',aTitle:'Account',aWith:p=>`Signed in with ${p}`,aOwn:()=>'Your own photo',aAuto:p=>`Photo from ${p}`,aDrawn:()=>'Avatar',aLooks:'Or choose an avatar',aLook:n=>`Avatar ${n}`,aPick:'Change photo',aBack:'Use account photo',aFriends:'Friends',aLink:'Send my friend link',aLinkX:'Be my friend on Ramji:',aCopied:'Friend link copied.',aOut:'Sign out',aDel:'Delete my account',aDel2:'Tap again to delete everything',aGone:'Your account has been deleted.',aMenu:'Back',aConn:p=>`Also connect ${p}`,
 aIn:'You are signed in.',aErr:'Sign-in did not work. Please try again.',aNo:'Sign-in was cancelled.',aNeed:'Sign in to become friends.',aSaved:'Saved.',aBad:'This photo could not be used. Choose another one.',aEmpty:'No friends yet. Send your friend link.',aReqs:'Friend requests',aReq:'Wants to be your friend',aYes:'Accept',aNoB:'Decline',aUn:'Remove',aOn:'Online',aTable:'At a table',aOff:'Offline',
 aCall:'Invite online friends',aInvite:'Invite',aSent2:'Invited',aInv:'Invites you to a table',aJoin:'Join',aInvT:n=>`${n} invites you to a table.`,aReqT:n=>`${n} wants to be your friend.`,aNow:n=>`You and ${n} are now friends.`,aNow1:'You are now friends.',aAlready:'You are already friends.',aNone:'This friend link does not work.',aSent:'Friend request sent',aAdd:n=>`Add ${n} as a friend`,aAcc:n=>`Accept ${n} as a friend`,aIs:n=>`${n} is your friend`});
Object.assign(T.fa,{aId:'شناسه شما',aCopyId:'کاپی شناسه',aIdOk:'شناسه کاپی شد.',aFind:'یافتن دوست با شناسه',aFindP:'شناسه ۸ رقمی',aFindB:'جستجو',aBadId:'شناسه ۸ رقم دارد.',aNoOne:'کسی با این شناسه یافت نشد. رقم‌ها را بررسی کنید.',aSelf:'این شناسه خود شماست',aFr:'دوست شماست',aSent2b:'فرستاده شد',aAddB:'افزودن دوست',aG:'ادامه با گوگل',aF:'ادامه با فیسبوک',aWhy:'اختیاری: دوستان شما را نگه می‌دارد و عکس شما را نشان می‌دهد.',aPriv:'حریم خصوصی',aTitle:'حساب',aWith:p=>`وارد شده با ${p==='Google'?'گوگل':'فیسبوک'}`,aOwn:()=>'عکس انتخابی شما',aAuto:p=>`عکس از ${p==='Google'?'گوگل':'فیسبوک'}`,aDrawn:()=>'آواتار',aLooks:'یا یک آواتار انتخاب کنید',aLook:n=>`آواتار ${fa(n)}`,aPick:'تغییر عکس',aBack:'استفاده از عکس حساب',aFriends:'دوستان',aLink:'ارسال لینک دوستی من',aLinkX:'در رامجی دوست من شوید:',aCopied:'لینک دوستی کاپی شد.',aOut:'خروج',aDel:'حذف حساب من',aDel2:'برای حذف همه چیز دوباره بزنید',aGone:'حساب شما حذف شد.',aMenu:'بازگشت',aConn:p=>`اتصال ${p==='Google'?'گوگل':'فیسبوک'} هم`,
 aIn:'وارد شدید.',aErr:'ورود انجام نشد. دوباره تلاش کنید.',aNo:'ورود لغو شد.',aNeed:'برای دوست شدن وارد حساب شوید.',aSaved:'ذخیره شد.',aBad:'این عکس قابل استفاده نیست. عکس دیگری انتخاب کنید.',aEmpty:'هنوز دوستی ندارید. لینک دوستی خود را بفرستید.',aReqs:'درخواست‌های دوستی',aReq:'می‌خواهد دوست شما شود',aYes:'پذیرفتن',aNoB:'رد کردن',aUn:'حذف',aOn:'آنلاین',aTable:'سر میز',aOff:'آفلاین',
 aCall:'دعوت دوستان آنلاین',aInvite:'دعوت',aSent2:'دعوت شد',aInv:'شما را به میز دعوت می‌کند',aJoin:'نشستن',aInvT:n=>`${n} شما را به میز دعوت می‌کند.`,aReqT:n=>`${n} می‌خواهد دوست شما شود.`,aNow:n=>`شما و ${n} اکنون دوست هستید.`,aNow1:'اکنون دوست هستید.',aAlready:'از پیش دوست هستید.',aNone:'این لینک دوستی کار نمی‌کند.',aSent:'درخواست دوستی فرستاده شد',aAdd:n=>`درخواست دوستی برای ${n}`,aAcc:n=>`پذیرفتن دوستی ${n}`,aIs:n=>`${n} دوست شماست`});
/* ---------- نوشته‌های منو ---------- */
Object.assign(T.en,{fhB:'How do I add a friend?',fhN:(a,b)=>`${a} of ${b}`,fhEnd:'I understand',fhMe:'On your phone',fhThem:'On your friend’s phone',fhTop:'At the top of the Friends page',fhName:'Sara',fhDone:'You are friends now',fhS:[
  ['Way 1: send your link','Tap <b>Friend link</b> at the top of the Friends page.','Send it on WhatsApp, Messenger or SMS.','Your friend opens it and signs in with Google.'],
  ['Way 2: by ID number','Ask your friend for their 8-digit ID. It is on their <b>Me</b> page.','Write it in the box on the Friends page and tap <b>Search</b>.','Tap <b>Add friend</b>.'],
  ['Way 3: at the game table','While you are at a table, tap the player’s photo.','On the card that opens, tap <b>Add as a friend</b>.'],
  ['Last step: accept','A request appears at the top of the Friends page.','Whoever receives it taps the green <b>✓</b>.','Then you can see when your friend is online and invite them.']]});
Object.assign(T.fa,{fhB:'چطور دوست اضافه کنم؟',fhN:(a,b)=>`${fa(a)} از ${fa(b)}`,fhEnd:'فهمیدم',fhMe:'در گوشی شما',fhThem:'در گوشی دوست شما',fhTop:'بالای صفحه دوستان',fhName:'سارا',fhDone:'حالا دوست هستید',fhS:[
  ['راه اول: لینک خود را بفرستید','بالای صفحه دوستان روی <b>لینک دوستی</b> بزنید.','آن را در واتساپ، مسنجر یا پیامک بفرستید.','دوست شما لینک را باز می‌کند و با گوگل وارد می‌شود.'],
  ['راه دوم: با شماره شناسه','شناسه ۸ رقمی دوست خود را بپرسید. در صفحه <b>من</b> او نوشته است.','آن را در خانه جستجوی صفحه دوستان بنویسید و <b>جستجو</b> را بزنید.','روی <b>افزودن دوست</b> بزنید.'],
  ['راه سوم: سر میز بازی','وقتی سر یک میز هستید، روی عکس بازیکن بزنید.','در کارتی که باز می‌شود، دکمه <b>درخواست دوستی</b> را بزنید.'],
  ['قدم آخر: قبول کردن','درخواست بالای صفحه دوستان دیده می‌شود.','کسی که درخواست را گرفته، <b>✓</b> سبز را می‌زند.','بعد می‌بینید دوست‌تان کی آنلاین است و او را به بازی دعوت می‌کنید.']]});
Object.assign(T.en,{lG:'Sign in with Google',lM:'Play as a guest',lWhy:'With Google you have friends and your own ID.',guestN:n=>`Guest ${n}`,nGame:'Play',nMe:'Me',onlH:'Who is online?',onlP:'Tap to seat them',fLink:'Friend link',fFindP:'Friend’s ID',fMine:'My ID',mFace:'Change picture',mGifts:'Rewards',mLang:'Language',mGoog:'Google account',mGoogOn:'Connected',mInst:'Install on this phone',mInstB:'Install',gOut:'Leave guest',seatE:'Empty seat',newN:'Open and invite',pcB:'Computer',pcGo:'Continue',
 LVN:['Jori','Flush','Wand','Ramji','Roghan Ramji','Afril'],TIT:['Newcomer','Player','Skilled','Master','Champion','Legend'],lvN:n=>`Level ${n}`,pt:n=>`${n} points`,toGo:(n,x)=>`${n} points to ${x}`,topLv:'Highest level reached',lvFrom:n=>`from ${n} points`,here:'You are here',tLv:'Levels',tFr:'Friends',tPc:'Computer',nG:'Games',nW:'Wins',nP:'Win rate',nH:'Hammers',pcPt:'Computer points',pcWhy:'Only you see these. They do not raise your level.',noFrB:'Your friends’ points appear here.',
 gT:{fr:'Frame',ch:'Chair',tb:'Table',bk:'Cards',ti:'Title'},use:'Use this',used:'In use',shopS:'Special',shopT:'Opens in the coin shop, coming soon',SPN:['Rose','Pearl','Amethyst','Emerald'],lockT:n=>`Opens at level ${n}`,inv1:'Invite to a table',un1:'Remove friend',un2:'Tap again to remove',wins:(n,m)=>m?`${n} win!`:`${n} wins!`,winMe:'You win!',score:n=>`Score ${n}`,plusP:n=>`+${n} points`,noP:'No points',lnW:'Winning the game',lnS:'Second place',lnH:'Hammer',lnF:'Four of a kind',newLv:n=>`New level: ${n}`,gotG:'New rewards',wMenu:'Menu',wGuest:'Sign in with Google to collect points and levels.',wAlone:'Points need at least two people at the table.',wPc:'computer points',offH:'Offline',onH:'Online'});
Object.assign(T.fa,{lG:'ورود با گوگل',lM:'ورود به عنوان مهمان',lWhy:'با گوگل، دوستان و شناسه خود را دارید.',guestN:n=>`مهمان ${fa(n)}`,nGame:'بازی',nMe:'من',onlH:'چه کسی آنلاین است؟',onlP:'بزنید تا بنشیند',fLink:'لینک دوستی',fFindP:'شناسه دوست',fMine:'شناسه من',mFace:'تغییر چهره',mGifts:'جایزه‌ها',mLang:'زبان',mGoog:'حساب گوگل',mGoogOn:'وصل است',mInst:'نصب برنامه در گوشی',mInstB:'نصب',gOut:'خروج از مهمان',seatE:'جای خالی',newN:'باز کردن و دعوت',pcB:'با کامپیوتر',pcGo:'ادامه بازی',
 LVN:['جوری','فلاش','وند','رامجی','روغن رامجی','افریل'],TIT:['تازه‌کار','بازیکن','ماهر','استاد','قهرمان','افسانه'],lvN:n=>`لیول ${fa(n)}`,pt:n=>`${fa(n)} پوینت`,toGo:(n,x)=>`${fa(n)} پوینت تا ${x}`,topLv:'به بالاترین لیول رسیدید',lvFrom:n=>`از ${fa(n)} پوینت`,here:'شما اینجا',tLv:'لیول‌ها',tFr:'دوستان',tPc:'با کامپیوتر',nG:'بازی',nW:'برد',nP:'درصد برد',nH:'چکش',pcPt:'پوینت کامپیوتر',pcWhy:'فقط خود شما می‌بینید. لیول را بالا نمی‌برد.',noFrB:'پوینت دوستان شما اینجا می‌آید.',
 gT:{fr:'قالب',ch:'چوکی',tb:'میز',bk:'کارت',ti:'عنوان'},use:'استفاده از این',used:'در حال استفاده',shopS:'ویژه',shopT:'به زودی در فروشگاه سکه',SPN:['گلاب','مروارید','یاقوت بنفش','زمرد سیاه'],lockT:n=>`در لیول ${fa(n)} باز می‌شود`,inv1:'دعوت به میز',un1:'حذف از دوستان',un2:'برای حذف دوباره بزنید',wins:(n,m)=>m?`${n} بردند!`:`${n} برد!`,winMe:'شما بردید!',score:n=>`امتیاز بازی ${fa(n)}`,plusP:n=>`${fa(n)}+ پوینت`,noP:'بدون پوینت',lnW:'برد بازی',lnS:'مقام دوم',lnH:'چکش',lnF:'چهاروالی',newLv:n=>`لیول نو: ${fa(n)}`,gotG:'جایزه‌های نو',wMenu:'منو',wGuest:'برای گرفتن پوینت و لیول، با گوگل وارد شوید.',wAlone:'برای پوینت، دست‌کم دو آدم باید سر میز باشند.',wPc:'پوینت کامپیوتر',offH:'آفلاین',onH:'آنلاین'});
Object.assign(T.en,{nrB:'Friends, no internet',nrP:'On one hotspot, each with their own phone',nrSteps:['One phone turns on its hotspot. The others join its Wi-Fi. If you are all on the same Wi-Fi already, that works too.','The hotspot phone taps “I am the host”. The others tap “I am a guest”.','The guest scans the host’s code, then the host scans the guest’s code.'],nrHost:'I am the host',nrGuest:'I am a guest',nrNo:'No points or coins in this game. The cards stay private: each phone gets only its own hand.',nrNeed:'Open the game once with internet first, then it works without it.',nrGo:n=>`Continue the table with ${n}`,nrGo0:'Continue the last table',
artsN:(a,b)=>`Designs saved on this phone: ${a} of ${b}`,artsOk:'All designs are saved on this phone.',nrH1:'1. Your friend scans this code',nrH1p:'When your friend’s phone shows its own code, tap below.',nrScan:'Scan the friend’s code',nrH2:'2. Scan the friend’s code',nrG1:'1. Scan the host’s code',nrG2:'2. Show this code to the host',nrG2p:'Keep this page open until it connects.',nrPrep:'Making the code…',nrAim:'Point the camera at the code. If it is blurry, try another camera.',nrBack:'Back',nrUltra:'Wide',nrTele:'Zoom',nrFront:'Front',nrCamNo:'That camera did not open.',nrWrong:'This code is not for this step.',nrCon:'Connecting…',nrCamH:'The camera did not open',nrCam:'Allow the camera for this game and try again. It only reads the code; no picture is kept.',nrAgain:'Try again',nrFail:'Did not connect',nrFailP:'All phones must be on the same hotspot. Check that and try again.',nrOld:'One phone has an older version. Open the game with internet once on every phone.',nrFull:'This table is full.',nrOther:'That was another table. Please join again.',
nrIn:n=>`${n} is connected`,nrWait:'Connected. The host starts the game.',nrAdd:'Connect a friend',nrOff:n=>`${n} is not connected`,nrOffH:n=>`The host ${n} is not connected`,nrRe:'Connect again',nrQuit:'If the host leaves, the game ends for everyone.',nrEnd:'The host closed the table.',nrWin:'A game without internet has no points or coins.'});
Object.assign(T.fa,{nrB:'با دوستان، بدون انترنت',nrP:'روی یک هات‌سپات، هر کس با گوشی خودش',nrSteps:['یک گوشی هات‌سپات را روشن کند و دیگران به وای‌فای آن وصل شوند. اگر همه از قبل روی یک وای‌فای هستید، همان هم کار می‌کند.','گوشی هات‌سپات‌دار «من میزبان هستم» را بزند و دیگران «من مهمان هستم» را.','مهمان کد میزبان را بخواند، بعد میزبان کد مهمان را.'],nrHost:'من میزبان هستم',nrGuest:'من مهمان هستم',nrNo:'این بازی پوینت و سکه ندارد. کارت‌ها پنهان می‌ماند: به هر گوشی فقط دست خودش می‌رسد.',nrNeed:'اول یک بار با انترنت بازی را باز کنید، بعد بدون انترنت کار می‌کند.',nrGo:n=>`ادامه میز با ${n}`,nrGo0:'ادامه میز قبلی',
artsN:(a,b)=>`طرح‌های آماده در این گوشی: ${fa(a)} از ${fa(b)}`,artsOk:'همه طرح‌ها در این گوشی آماده است.',nrH1:'۱. دوست شما این کد را بخواند',nrH1p:'وقتی گوشی دوست شما کد خودش را نشان داد، دکمه پایین را بزنید.',nrScan:'خواندن کد دوست',nrH2:'۲. کد دوست را بخوانید',nrG1:'۱. کد میزبان را بخوانید',nrG2:'۲. این کد را به میزبان نشان دهید',nrG2p:'همین صفحه را باز نگه دارید تا وصل شود.',nrPrep:'کد ساخته می‌شود…',nrAim:'دوربین را برابر کد بگیرید. اگر تار است، دوربین دیگری را بزنید.',nrBack:'پشت',nrUltra:'پهن',nrTele:'زوم',nrFront:'جلو',nrCamNo:'آن دوربین باز نشد.',nrWrong:'این کد برای این قدم نیست.',nrCon:'در حال وصل شدن…',nrCamH:'دوربین باز نشد',nrCam:'اجازه دوربین را به بازی بدهید و دوباره بزنید. دوربین فقط کد را می‌خواند و تصویری نگه داشته نمی‌شود.',nrAgain:'دوباره',nrFail:'وصل نشد',nrFailP:'همه گوشی‌ها باید روی همان هات‌سپات باشند. این را ببینید و دوباره امتحان کنید.',nrOld:'یکی از گوشی‌ها نسخه قدیمی دارد. بازی را در هر گوشی یک بار با انترنت باز کنید.',nrFull:'این میز پر است.',nrOther:'آن میز دیگری بود. لطفاً دوباره وصل شوید.',
nrIn:n=>`${n} وصل شد`,nrWait:'وصل شدید. میزبان بازی را آغاز می‌کند.',nrAdd:'وصل کردن یک دوست',nrOff:n=>`${n} وصل نیست`,nrOffH:n=>`میزبان، ${n}، وصل نیست`,nrRe:'وصل دوباره',nrQuit:'اگر میزبان برود، بازی برای همه تمام می‌شود.',nrEnd:'میزبان میز را بست.',nrWin:'بازی بدون انترنت پوینت و سکه ندارد.'});
Object.assign(T.en,{prof1:'Player',nL:'Losses',pcCard:'Computer player',gCard:'Playing as a guest. No statistics.',nowTb:'Active table',nowCh:'Active chair',opCh:'Opened chairs',shwT:'Show my opened chairs to others',emoTo:n=>`Send an emoji to ${n}`,cardL:'Loading…',cardE:'The statistics did not load. Check the internet and tap the player again.'});
Object.assign(T.fa,{prof1:'بازیکن',nL:'باخت',pcCard:'بازیکن کامپیوتری',gCard:'مهمان است و آمار ندارد.',nowTb:'میز فعال',nowCh:'چوکی فعال',opCh:'چوکی‌های باز',shwT:'چوکی‌های بازم را به دیگران نشان بده',emoTo:n=>`ایموجی برای ${n}`,cardL:'در حال آوردن…',cardE:'آمار نیامد. انترنت را ببینید و دوباره روی بازیکن بزنید.'});
Object.assign(T.en,{szT:'Card size',szS:'Small',szB:'Large'});
Object.assign(T.fa,{szT:'اندازه کارت‌ها',szS:'کوچک',szB:'بزرگ'});
Object.assign(T.en,{dvT:'Backup in Google Drive',dvP:'Once a day a copy of the game database goes to the folder “Ramji backup” in your own Drive. The game sees only the files it made there. Copies older than 30 days are deleted.',dvC:'Connect my Google Drive',dvOn:'Connected',dvLast:(d,h,kb)=>`Last copy: ${d}, ${h} (${kb} KB)`,dvWait:'The first copy is on its way…',dvNow:'Send a copy now',dvOff:'Disconnect',dvSure:'Tap again to disconnect',dvOffP:'After disconnecting, the copies already in your Drive stay there.',dOk:'Google Drive is connected.',dNo:'Google Drive was not connected. On the Google page, allow access to the files Ramji makes.',dWho:'Choose the same Google account you use to sign in to Ramji.',
 dvE:{auth:'Google no longer accepts the connection. Connect again.',api:'The Google Drive API is off in your Google Cloud project. Turn it on, wait a few minutes, then send a copy.',full:'Your Google Drive is full.',net:'The last copy did not arrive. The game tries again every 10 minutes.'}});
Object.assign(T.fa,{dvT:'پشتیبان در گوگل درایو',dvP:'روزی یک بار، یک کپی از پایگاه داده بازی به پوشه «Ramji backup» در درایو خود شما می‌رود. بازی فقط فایل‌هایی را می‌بیند که خودش آنجا ساخته است. کپی‌های کهنه‌تر از ۳۰ روز پاک می‌شود.',dvC:'وصل کردن گوگل درایو من',dvOn:'وصل است',dvLast:(d,h,kb)=>`آخرین کپی: ${d}، ${h} (${fa(kb)} کیلوبایت)`,dvWait:'اولین کپی در راه است…',dvNow:'همین حالا یک کپی بفرست',dvOff:'قطع کردن',dvSure:'برای قطع کردن دوباره بزنید',dvOffP:'پس از قطع کردن، کپی‌هایی که در درایو شماست همان‌جا می‌ماند.',dOk:'گوگل درایو وصل شد.',dNo:'گوگل درایو وصل نشد. در صفحه گوگل، دسترسی به فایل‌هایی را که رامجی می‌سازد اجازه بدهید.',dWho:'همان حساب گوگلی را انتخاب کنید که با آن وارد رامجی می‌شوید.',
 dvE:{auth:'گوگل این اتصال را دیگر نمی‌پذیرد. دوباره وصل کنید.',api:'سرویس Google Drive API در پروژه گوگل شما خاموش است. آن را روشن کنید، چند دقیقه صبر کنید و بعد یک کپی بفرستید.',full:'گوگل درایو شما پر است.',net:'آخرین کپی نرسید. بازی هر ۱۰ دقیقه دوباره امتحان می‌کند.'}});
Object.assign(T.en,{fast:['Well played!','Please hurry','What a hand!','Better luck next time','One minute, please','Hello!','Good luck!','Thank you','Sorry','I am ready','One more game?','That was close!','I will be right back','Goodbye!'],
 histT:'My last games',noHist:'Your online games appear here after they end.',rounds:n=>`${n} round${n>1?'s':''}`,dAgo:n=>n?n===1?'Yesterday':`${n} days ago`:'Today',goneN:'Deleted account',four2:'Four of a kind',rk:{show:'Hands opened',hammer:'Hammer',four:'Four of a kind',minus:'Minus'},
 pushT:'Invitation alerts',pushS:'Know when a friend invites you, even when the game is closed',pushB:'Turn on',pushOk:'Alerts are on for this phone.',pushOff:'Alerts are off for this phone.',pushNo:'Your phone blocks alerts from this site. Allow notifications in the browser settings.',pushIos:'On iPhone, first add Ramji to the Home Screen, then turn this on.',pushErr:'This browser could not turn alerts on.',
 blkT:'Blocked players',noBlk:'You have not blocked anyone.',unblk:'Unblock',repB:'Report or block',repH:n=>`Report or block ${n}`,repW:'What is wrong?',why:{talk:'Rude messages or voice',name:'Bad name',photo:'Bad photo',cheat:'Cheating'},repOk:'Thank you. The report was sent.',blkB:n=>`Block ${n}`,blkP:'You are no longer friends, cannot invite each other, and you do not see or hear this player. They are not told.',blkOk:n=>`${n} is blocked.`,blkSure:'Tap again to block',
 repsT:'Reports',noReps:'No open reports.',repBy:(n,k)=>`From ${n}, ${k} player${k>1?'s':''} in total`,jOk:'Nothing wrong',jClean:'Remove name and photo',jBan:'No online play for 7 days',ban:n=>`Online play is closed for you for ${n}. You can play with the computer.`,
 learnT:'How to play',learnS:'New here? Learn in one minute',lNext:'Next',lPrev:'Back',lPlay:'Play with the computer',qWhich:'Which hand is stronger?',qYes:'Correct!',qNo:'Not this one. Look at the order again.',
 LS1:[['The goal','Three players get 17 cards each and make up to five hands of three cards. The first to reach 100 points wins; in a short game, 50.'],['The field card','One card lies open on the table. Whoever holds the 2 of the same suit takes it. If the card itself is a 2, the ace of that suit takes it.'],['Hands, weakest to strongest','If all three cards of a Wand have the same suit, it beats Ramji.'],['Opening the hands','The player after the dealer opens hand 1. The strongest hand wins and its owner opens the next one. In a tie, the last player wins. Hand 1 gives 1 point, hand 5 gives 5.'],['Special points','']],
 LSX:[['Hammer','You win all five hands','+20'],['Four of a kind','You were dealt all four 4s, or all four cards of two other ranks, like four aces and four 5s','+15'],['Minus','Your cards are bad and you give up the round','−3, −5, −7'],['At least three','You need three hands or more, within 5 minutes','']]});
Object.assign(T.fa,{fast:['آفرین!','لطفاً سریع‌تر','چه دست خوبی!','این بار بخت یارت نبود','لطفاً یک دقیقه صبر کنید','سلام!','موفق باشید!','تشکر','ببخشید','من آماده‌ام','یک بازی دیگر؟','خیلی نزدیک بود!','همین حالا برمی‌گردم','خدا حافظ!'],
 histT:'بازی‌های آخر من',noHist:'بازی‌های آنلاین شما پس از پایان اینجا می‌آید.',rounds:n=>`${fa(n)} دور`,dAgo:n=>n?n===1?'دیروز':`${fa(n)} روز پیش`:'امروز',goneN:'حساب حذف‌شده',four2:'چهاروالی',rk:{show:'باز کردن دست‌ها',hammer:'چکش',four:'چهاروالی',minus:'منفی'},
 pushT:'خبر دعوت',pushS:'وقتی دوستی شما را دعوت کند خبر شوید، حتی اگر بازی بسته باشد',pushB:'روشن',pushOk:'خبر دعوت در این گوشی روشن شد.',pushOff:'خبر دعوت در این گوشی خاموش شد.',pushNo:'گوشی شما اجازه خبر را به این سایت نمی‌دهد. در تنظیمات مرورگر، اعلان‌ها را اجازه بدهید.',pushIos:'در آیفون، اول رامجی را به صفحه اصلی اضافه کنید، سپس این را روشن کنید.',pushErr:'این مرورگر نتوانست خبر را روشن کند.',
 blkT:'مسدودشده‌ها',noBlk:'کسی را مسدود نکرده‌اید.',unblk:'رفع مسدودی',repB:'گزارش یا مسدود کردن',repH:n=>`گزارش یا مسدود کردن ${n}`,repW:'مشکل چیست؟',why:{talk:'پیام یا صدای زشت',name:'نام نامناسب',photo:'عکس نامناسب',cheat:'تقلب'},repOk:'تشکر. گزارش فرستاده شد.',blkB:n=>`مسدود کردن ${n}`,blkP:'دیگر دوست نیستید، یکدیگر را دعوت نمی‌توانید و پیام و صدایش به شما نمی‌رسد. به او خبر داده نمی‌شود.',blkOk:n=>`${n} مسدود شد.`,blkSure:'برای مسدود کردن دوباره بزنید',
 repsT:'گزارش‌ها',noReps:'گزارش بازی نیست.',repBy:(n,k)=>`از طرف ${n}، در کل ${fa(k)} نفر`,jOk:'مشکلی نیست',jClean:'حذف نام و عکس',jBan:'۷ روز بدون بازی آنلاین',ban:n=>`بازی آنلاین برای شما ${n} بسته است. با کامپیوتر می‌توانید بازی کنید.`,
 learnT:'آموزش بازی',learnS:'تازه آمده‌اید؟ در یک دقیقه یاد بگیرید',lNext:'بعدی',lPrev:'قبلی',lPlay:'بازی با کامپیوتر',qWhich:'کدام دست قوی‌تر است؟',qYes:'درست است!',qNo:'این نیست. یک بار دیگر ترتیب را ببینید.',
 LS1:[['هدف بازی','سه نفر هر کدام ۱۷ کارت می‌گیرند و تا پنج دست سه‌کارتی می‌سازند. هر کس اول به ۱۰۰ امتیاز برسد، برنده است.'],['کارت میدان','یک کارت روی میز باز است. کسی که ۲ همان خال را دارد، آن را می‌گیرد. اگر خود کارت ۲ باشد، آس همان خال آن را می‌گیرد.'],['دست‌ها، از ضعیف به قوی','اگر هر سه کارت وند از یک خال باشد، از رامجی قوی‌تر است.'],['باز کردن دست‌ها','نفر بعد از تقسیم‌کننده دست اول را باز می‌کند. قوی‌ترین دست می‌برد و صاحبش دست بعدی را باز می‌کند. در دست مساوی، آخرین نفر می‌برد. دست اول ۱ امتیاز و دست پنجم ۵ امتیاز دارد.'],['امتیازهای ویژه','']],
 LSX:[['چکش','هر پنج دست را ببرید','۲۰+'],['چهاروالی','هر چهار کارت ۴ به شما برسد، یا هر چهار کارت دو نمرهٔ دیگر، مثل چهار آس و چهار ۵','۱۵+'],['منفی','کارت شما خراب است و از دور می‌گذرید','<bdi>منفی ۳، ۵، ۷</bdi>'],['دست‌کم سه دست','باید در ۵ دقیقه سه دست یا بیشتر بسازید','']]});
const money=n=>fa(String(n).replace(/\B(?=(\d{3})+$)/g,lang==='fa'?'٬':',')), COINP='<img class="ci" src="/i/coin.webp" alt="">';
Object.assign(T.en,{secL:'From levels',secS:'Special, with coins',shop:'Shop',mGifts:'Rewards & shop',mQuest:'Missions',SPN:['Rose','Pearl','Amethyst','Emerald','Diamond','Peacock'],coins:n=>`${money(n)} coins`,forever:'Keep forever',days:n=>`${n} days`,left:x=>`${x} left`,sureBuy:'Tap again to buy',poor:n=>`${money(n)} more coins needed`,bought:'It is yours. You are wearing it now.',stale:'Your coins just changed. Look again and tap once more.',rentS:x=>`Yours for ${x} more`,mineS:'Yours forever',
 today:'Today’s missions',tW:'This week',tM:'30-day challenge',tS:'Days in a row',capS:(a,b)=>`Coins today: ${money(a)} of ${money(b)}`,qgm:n=>`Finish ${n} online game${n>1?'s':''}`,qwn:n=>`Win ${n} online game${n>1?'s':''}`,qhm:n=>n>1?`Make ${n} hammers`:'Make a hammer',qst:n=>`Play ${n} days in a row`,forD:(g,s,n)=>`${s} ${g.toLowerCase()}, ${n} days`,howC:'Coins come from the daily gift (100), missions, tables with friends (first 200, second 100; half in a 50-point game), coin arenas and new friends you invite. They can never be bought with money.',ends:x=>`ends in ${x}`,dH:(d,h)=>d?`${d} day${d>1?'s':''}`:h?`${h} hour${h>1?'s':''}`:'less than an hour',lnC:'Coins',lnQ:'Missions',capF:'You reached today’s coin limit.',wonG:(g,s,n)=>`Challenge won: ${s} ${g.toLowerCase()} for ${n} days`,misL:(a,b)=>`Today’s missions: ${a} of ${b}`,frW:'This week',frA:'All time',weekP:'Starts again every Saturday'});
Object.assign(T.fa,{secL:'با لیول',secS:'ویژه، با سکه',shop:'فروشگاه',mGifts:'جایزه‌ها و فروشگاه',mQuest:'ماموریت‌ها',SPN:['گلاب','مروارید','یاقوت بنفش','زمرد سیاه','الماس','طاووس'],coins:n=>`${money(n)} سکه`,forever:'برای همیشه',days:n=>`${fa(n)} روز`,left:x=>`${x} مانده`,sureBuy:'برای خرید دوباره بزنید',poor:n=>`${money(n)} سکه دیگر لازم است`,bought:'از شما شد و همین حالا استفاده می‌شود.',stale:'سکه شما همین حالا تغییر کرد. ببینید و دوباره بزنید.',rentS:x=>`${x} دیگر از شماست`,mineS:'برای همیشه از شماست',
 today:'ماموریت‌های امروز',tW:'چالش هفته',tM:'چالش ۳۰ روزه',tS:'روزهای پشت سر هم',capS:(a,b)=>`سکه امروز: ${money(a)} از ${money(b)}`,qgm:n=>`${fa(n)} بازی آنلاین را تمام کنید`,qwn:n=>n>1?`${fa(n)} بازی آنلاین ببرید`:'یک بازی آنلاین ببرید',qhm:n=>n>1?`${fa(n)} چکش بزنید`:'یک چکش بزنید',qst:n=>`${fa(n)} روز پشت سر هم بازی کنید`,forD:(g,s,n)=>`${g} ${s}، ${fa(n)} روز`,howC:'سکه از جایزه روز (۱۰۰)، ماموریت‌ها، میز دوستان (اول ۲۰۰ و دوم ۱۰۰؛ در بازی ۵۰ امتیازی نصف)، میدان‌های سکه و دعوت دوست نو می‌آید. سکه هیچ‌وقت با پول خریده نمی‌شود.',ends:x=>`${x} تا پایان`,dH:(d,h)=>d?`${fa(d)} روز`:h?`${fa(h)} ساعت`:'کمتر از یک ساعت',lnC:'سکه',lnQ:'ماموریت‌ها',capF:'به سقف سکه امروز رسیدید.',wonG:(g,s,n)=>`چالش را بردید: ${g} ${s} برای ${fa(n)} روز`,misL:(a,b)=>`ماموریت‌های امروز: ${fa(a)} از ${fa(b)}`,frW:'این هفته',frA:'همه وقت',weekP:'هر شنبه از نو آغاز می‌شود'});
Object.assign(T.en,{seatT:'Table',watch:'Watch',watching:'Watching',openW:'Friends may watch',openP:'Friends of the players, up to five. They never see hidden cards.',mixW:'Everyone talks together',mixP:'Off: watchers talk only among themselves.',noW:'Nobody is watching',crowdT:n=>`Watching: ${n}`,seatHim:'Give a seat',seatOff:'Cancel seat',seatNo:'No free seat',nextSit:'Sits down next round',micY:'Allow voice',micN:'Stop voice',kickB:'Send out',muteB:n=>`Mute ${n} for me`,unmuteB:n=>`Unmute ${n}`,giveB:n=>`Make ${n} the leader`,giveS:n=>`Asked ${n}. The answer comes within 30 seconds.`,giveQ:n=>`${n} wants to make you the leader of the table.`,leadIs:n=>`${n} leads the table.`,leadMe:'You lead the table now.',leader:'Leader',askSeat:'I want to play',askMic:'Let me talk',askS:'Sent to the leader.',askW:'Please wait a little before asking again.',askF:'There is no free seat now.',qSeat:n=>`${n} wants to play.`,qMic:n=>`${n} wants to talk.`,micOk:'You may talk now. Tap the microphone.',micOffd:'The leader closed your voice.',micAsk:'The leader has to allow your voice. Tap again to ask.',sitSoon:'You take a seat when the next round starts.',come:n=>`${n} is watching.`,goneW:n=>`${n} stopped watching.`,free:n=>`${n}’s seat is free. Tap the eye to seat a watcher.`,kicked:'The leader ended your watching.',closed:'This table is closed for watching.',crowd:'Five people are already watching.',faded:'The connection was lost, so watching ended.',outW:'Stop watching',yesB:'Yes',noB:'No'});
Object.assign(T.fa,{seatT:'میز',watch:'تماشا',watching:'در حال تماشا',openW:'دوستان تماشا کنند',openP:'دوستان بازیکن‌ها، تا پنج نفر. کارت پنهان را نمی‌بینند.',mixW:'همه با هم گپ بزنند',mixP:'خاموش: تماشاچی‌ها فقط میان خود گپ می‌زنند.',noW:'هنوز کسی تماشا نمی‌کند',crowdT:n=>`تماشاچی‌ها: ${fa(n)}`,seatHim:'بنشیند',seatOff:'لغو نشستن',seatNo:'جای خالی نیست',nextSit:'از دور بعد می‌نشیند',micY:'اجازه صدا',micN:'بستن صدا',kickB:'بیرون کردن',muteB:n=>`صدای ${n} را نشنوم`,unmuteB:n=>`صدای ${n} را بشنوم`,giveB:n=>`لیدری را به ${n} بدهید`,giveS:n=>`از ${n} پرسیده شد. تا ۳۰ ثانیه جواب می‌آید.`,giveQ:n=>`${n} می‌خواهد لیدری میز را به شما بدهد.`,leadIs:n=>`لیدر میز اکنون ${n} است.`,leadMe:'اکنون شما لیدر میز هستید.',leader:'لیدر',askSeat:'می‌خواهم بازی کنم',askMic:'می‌خواهم گپ بزنم',askS:'به لیدر فرستاده شد.',askW:'کمی صبر کنید و بعد دوباره بپرسید.',askF:'اکنون جای خالی نیست.',qSeat:n=>`${n} می‌خواهد بازی کند.`,qMic:n=>`${n} می‌خواهد گپ بزند.`,micOk:'اجازه صدا دارید. میکروفون را بزنید.',micOffd:'لیدر صدای شما را بست.',micAsk:'لیدر باید اجازه صدا بدهد. برای درخواست دوباره بزنید.',sitSoon:'با آغاز دور بعد سر میز می‌نشینید.',come:n=>`${n} تماشا می‌کند.`,goneW:n=>`${n} از تماشا رفت.`,free:n=>`جای ${n} خالی شد. با دکمه چشم، یک تماشاچی را بنشانید.`,kicked:'لیدر تماشای شما را پایان داد.',closed:'تماشای این میز بسته است.',crowd:'پنج نفر این میز را تماشا می‌کنند و جا نیست.',faded:'انترنت قطع شد و تماشا پایان یافت.',outW:'پایان تماشا',yesB:'بله',noB:'نه'});
const ORD=['اول','دوم','سوم','چهارم','پنجم'];
let lang=(APP&&QS.get('lang')||LS.get('ramji-lang'))==='fa'?'fa':'en';
const SEATK=new Set(['dealing','fieldTo','fourP','minusP','hammerP','minusT','opens','gets','tie','won']);
const t=(k,...a)=>{if(WATCH){if(a[0]===0&&SEATK.has(k))a[0]=-1;if(k==='winner')a[0]='\u2068'+a[0]+'\u2069'} const v=T[lang][k];return typeof v==='function'?v(...a):v};
const CX=206, CY=378;
const SPOT=[[206,556],[294,250],[118,250]];
const lines=(n,a,b)=>`<svg viewBox="-100 -100 200 200" aria-hidden="true">${Array.from({length:n},(_,i)=>`<ellipse rx="${a}" ry="${b}" transform="rotate(${i*180/n})"/>`).join('')}</svg>`;
 


let total=[0,0,0]; const num=n=>t('pts',n); let round=0;
const pw=h=>R.power(h.map(c=>c.id)), next=R.next, tidy=h=>R.tidy(h.map(c=>c.id)).map(i=>cards[i]);
const cards=[];
for(let s=0;s<4;s++)for(let r=2;r<15;r++){
  const el=document.createElement('div'); el.className='c';
  el.innerHTML=`<div><div class="f ${s%2?'red':''}${r>10&&r<14?' hi':''}"><b>${RK[r]||r}</b><i>${SU[s]}\uFE0E</i><u>${SU[s]}\uFE0E</u></div><div class="k"></div></div>`;
  $('shaker').append(el); cards.push({s,r,el});
}
function put(c,x,y,o={}){
  if(REC)return shoot(c,x,y,o);
  if(c.an)land(c);
  const {k=1,a=0,z=10,ms=380,up=false,late:l0=0,fl=0}=o, d=calm?0:ms*RT, late=l0*RT, lite=document.body.classList.contains('lite');
  c.el.style.transition=`transform ${d}ms cubic-bezier(.22,.8,.3,1) ${calm?0:late}ms`;
  c.el.style.zIndex=z; if(up!==c.el.classList.contains('up')){const F=calm||!ms?0:300*RT,w=calm?0:fl*RT;c.el.style.setProperty('--fl',w+F/2+'ms');c.el.classList.toggle('up',up);if(F)c.el.firstChild.animate([{transform:'scaleX(1)'},{transform:'scaleX(.03)',offset:.5},{transform:'scaleX(1)'}],{duration:F,delay:w,easing:'ease-in-out'})}
  c.el.style.transform=`translate(${x}px,${y}px) rotate(${a}deg) scale(${k})`;
  if(d>300&&!lite&&c.x!==undefined&&Math.hypot(x-c.x,y-c.y)>70)c.el.firstChild.animate([{scale:1},{scale:1.2,offset:.35},{scale:1}],{duration:d,delay:late,easing:'ease-out'}); /* در راه کمی بلند می‌شود */
  c.x=x; c.y=y; c.k=k; c.a=a; c.z=z;
}

cards.forEach((c,i)=>c.id=i);
/* چهره‌ها: تصویر آماده؛ عکس خود بازیکن روی آن، و قالب لیول روی همه */
const pic1=(n,p,f)=>`<span class="av${p?' ph':''}${f?' fr1 f'+f:''}"><img src="/i/ava${n}.webp" alt="">${p?`<img src="${p.startsWith('data:')?p:'/g/p/'+p}" alt="">`:''}${f?`<img class="fm" src="/i/frame${f}.webp" alt="">`:''}</span>`;
const face=(look,pic,f)=>pic1((look>=0&&look<R.LOOKS?look:0)+1,pic,f), avatar=s=>s.bot?pic1(s.bot===2?14:13):face(s.look,s.pic,s.fr), framed=s=>s.bot?pic1(s.bot===2?14:13,'',s.bot):face(s.look,s.pic,s.fr||1), nameOf=s=>s.bot?t('bot',s.bot):s.name;
const mood=(i,m)=>{if(REC)return cue(()=>mood(i,m));const e=$('s'+i);e.classList.remove('joy','sad','act');void e.offsetWidth;e.classList.add(m)};
function burst(x,y,n=16,pow=1,cols=['#ecd8b4','#ff6a55','#fff']){
  if(REC)return cue(()=>burst(x,y,n,pow,cols));
  if(calm)return; if(document.body.classList.contains('lite'))n=Math.ceil(n/3); for(let i=0;i<n;i++){
    const e=document.createElement('div'),a=Math.random()*7,d=(50+Math.random()*95)*pow,u=x+Math.cos(a)*d,v=y+Math.sin(a)*d; e.className='spark'+(i%3?'':' bar'); e.style.background=cols[i%cols.length]; $('shaker').append(e);
    e.animate([{transform:`translate(${x}px,${y}px) scale(.3)`,opacity:1},{transform:`translate(${u}px,${v}px) rotate(${a*90}deg) scale(1)`,opacity:1,offset:.55,easing:'ease-in'},{transform:`translate(${u}px,${v+70*pow}px) rotate(${a*200}deg) scale(.4)`,opacity:0}],{duration:900+Math.random()*600,easing:'cubic-bezier(.1,.8,.3,1)'}).onfinish=()=>e.remove();
  }
}
const quake=()=>{if(calm)return;$('stage').classList.add('shake');setTimeout(()=>$('stage').classList.remove('shake'),520)};
const ring=()=>{if(calm)return;const g=document.createElement('div');g.className='ring';$('shaker').append(g);g.animate([{transform:'scale(.2)',opacity:1},{transform:'scale(4.2)',opacity:0}],{duration:800,easing:'ease-out'}).onfinish=()=>g.remove()};
function slam(text,ms,top=212){ /* نام بزرگ روی میز کوبیده می‌شود و تا ms می‌ماند */
  const b=$('big'); b.textContent=text; b.hidden=false; b.style.fontSize=''; b.style.top=top+'px';
  const g=document.createRange(); g.selectNodeContents(b); const w=g.getBoundingClientRect().width/$('stage').getBoundingClientRect().width*412; if(w>350)b.style.fontSize=110*350/w+'px';
  b.animate(calm?[{opacity:1},{opacity:1}]:[{transform:'scale(3.4)',opacity:0,easing:'cubic-bezier(.7,0,1,.6)'},{transform:'scale(1)',opacity:1,offset:.09,easing:'ease-out'},{transform:'scale(1.05)',opacity:1,offset:.92},{transform:'scale(.9)',opacity:0}],{duration:ms}).onfinish=()=>b.hidden=true;
}
/* چکش از بالا می‌آید و روی میز می‌کوبد */
async function strike(){
  if(calm)return; const h=document.createElement('div'); h.id='ham';
  h.innerHTML='<svg viewBox="0 0 120 200" width="120" height="200" aria-hidden="true"><rect x="52" y="44" width="16" height="152" rx="8" fill="#c98d64"/><rect x="60" y="44" width="8" height="152" rx="4" fill="#00000026"/><rect x="50" y="150" width="20" height="46" rx="9" fill="#ff6a55"/><rect x="12" y="10" width="96" height="52" rx="10" fill="#ecd8b4"/><path d="M12 38h96v14a10 10 0 0 1-10 10H22a10 10 0 0 1-10-10z" fill="#00000021"/><rect x="4" y="5" width="20" height="62" rx="7" fill="#f8f4ed"/><rect x="96" y="5" width="20" height="62" rx="7" fill="#c9ab7a"/></svg>';
  $('shaker').append(h);
  h.animate([{transform:'translate(90px,30px) rotate(30deg)',opacity:0,easing:'ease-out'},{transform:'rotate(22deg)',opacity:1,offset:.32,easing:'cubic-bezier(.7,0,1,.7)'},{transform:'rotate(-76deg)',opacity:1,offset:.5,easing:'ease-out'},{transform:'rotate(-58deg)',opacity:1,offset:.64,easing:'ease-in'},{transform:'rotate(-74deg)',opacity:1,offset:.76},{transform:'translate(120px,30px) rotate(-40deg)',opacity:0}],{duration:1250}).onfinish=()=>h.remove();
  await beat(610);
}
/* عدد امتیاز می‌شمارد، بعد به طرف برنده پرواز می‌کند */
async function count(from,to,who,y=458){
  const c=$('coin'), at=(x,y,k)=>`translate(${x-64}px,${y-64}px) scale(${k})`, x=CX,[hx,hy]=[[206,650],[343,46],[69,46]][who];
  c.textContent=fa(from); c.style.transform=at(x,y,1); c.hidden=false;
  if(!calm)c.animate([{transform:at(x,y,0)},{transform:at(x,y,1.15),offset:.7},{transform:at(x,y,1)}],{duration:320,easing:'ease-out'});
  await beat(420);
  const step=Math.min(130,650/Math.max(1,to-from));
  for(let n=from+1;n<=to;n++){c.textContent=fa(n);sfx('count');await beat(step)}
  if(!calm)c.animate([{transform:at(x,y,1)},{transform:at(x,y,1.32),offset:.35},{transform:at(x,y,1)}],{duration:380,easing:'ease-out'});
  burst(x,y,30,1.3); state(who,t('inRound',to),'lead'); mood(who,'joy'); await beat(1150);
  if(!calm)c.animate([{transform:at(x,y,1),opacity:1},{transform:at((x+hx)/2+(who?26:40),(y+hy)/2,.8),opacity:1,offset:.6},{transform:at(hx,hy+20,.22),opacity:0}],{duration:520,easing:'ease-in'}); await beat(490); c.hidden=true; burst(hx,hy+16,14); await beat(220);
}

const CROWN='<img src="/i/lead.webp" alt="">';
const MICI='<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/></svg>';
[0,1,2].forEach(i=>$('s'+i).innerHTML=`<img class="chr" alt=""><span class="av"></span><span class="st"></span><span class="sm">${MICI}</span><span class="crn">${CROWN}</span><div class="tag"><b></b><span></span></div>`);
const state=(i,t,cls='')=>{if(REC)return cue(()=>state(i,t,cls));const e=$('s'+i);e.classList.remove('ok','lead');if(cls)e.classList.add(cls);e.querySelector('.tag span').textContent=t};
const scores=()=>NAMES.forEach((_,i)=>state(i,num(total[i])));
const say=(b,t='')=>{if(REC)return cue(()=>say(b,t));$('msg').innerHTML=`<b>${b}</b>${t}`};
const button=(t,on)=>{if(REC)return cue(()=>button(t,on));$('go').textContent=t;$('go').disabled=!on};
const press=()=>new Promise(r=>$('go').addEventListener('click',r,{once:true}));
const pile=(l,x,y,o={})=>l.forEach((c,i)=>put(c,x-i*.12,y-i*.22,{z:20+i,...o,late:(o.gap||0)*i}));
/* صدای کارت‌ها: خاموش و روشن در گوشی می‌ماند. پیش از نخستین لمس، گوشی اجازه پخش نمی‌دهد */
/* کارت‌های دست هنگام چیدن: دو ردیف، یا سه ردیف با کارت بزرگ (تنظیمات «من») */
let BIG=!!LS.get('ramji-big');
let quiet0=APP?QS.has('q'):!!LS.get('ramji-mute'), bus=null; /* در اپ، دکمه صدای خود اپ تعیین می‌کند */
function sfx(name,late=0,n=0){
  if(REC)return cue(Object.assign((w=0)=>sfx(name,late+w,n),{snd:1}));
  if(quiet0||!AC||AC.state!=='running'||document.hidden||stale()||lag()>2000)return;
  try{if(!bus)bus=RamjiSfx.out(AC);RamjiSfx.play(AC,bus,name,AC.currentTime+.005+late,n)}catch(e){}
}
const sndUi=()=>{$('snd').classList.toggle('off',quiet0);$('snd').setAttribute('aria-pressed',String(!quiet0))};
{const b=document.createElement('button');b.className='ic';b.id='snd';b.dataset.a='sound';b.style.left='72px';b.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 9.500v5h3.500L12 18.500v-13L7.500 9.500z"/><path class="w" d="M15.500 9a4.200 4.200 0 0 1 0 6M18 6.500a7.800 7.800 0 0 1 0 11"/><path class="m" d="M16 9.500l5 5M21 9.500l-5 5"/></svg>';$('mic').after(b);
b.addEventListener('click',()=>{quiet0=!quiet0;LS.set('ramji-mute',quiet0?1:0);sndUi();toast(t(quiet0?'sndOff':'sndOn'));setTimeout(()=>sfx('flip'),60)});sndUi()}
let toastT=0; const toast=x=>{let e=$('toast');if(!e){e=document.createElement('div');e.id='toast';e.setAttribute('role','status');$('shaker').append(e)}e.textContent=x;e.hidden=false;clearTimeout(toastT);toastT=setTimeout(()=>e.hidden=true,4200)};
function fit(){if(document.activeElement&&document.activeElement.id==='text')return;const k=Math.min(innerWidth/412,innerHeight/800,1.35);$('stage').style.transform=`scale(${k}) translate(-50%,-50%)`}
/* بخش میز بالای صفحه به اندازه گوشی کوچک می‌شود تا دکمه‌ها بی‌اسکرول دیده شوند */
function fitTop(){const H=innerHeight,k=(id,b,below)=>{const e=$(id);if(e)e.style.setProperty('--h',Math.max(id==='menu'?.4:.56,Math.min(1,(H-below)/b)).toFixed(3))};k('login',492,310);{const m=$('menu'),h=m.querySelector('.hero');if(!m.hidden){const need=g=>[...m.children].reduce((n,e)=>e===h||!e.offsetHeight?n:n+e.offsetHeight+g,108);m.classList.toggle('tight',!$('onl').hidden);if(H-need(12)<492*.56)m.classList.add('tight');k('menu',492,need(m.classList.contains('tight')?10:12))}} k('win',412,330)}
addEventListener('resize',()=>{fit();fitTop()}); fit();
async function mix(deck){
  say('',''); const ribbon=(l,up,o)=>l.forEach((c,i)=>{const t=i/51-.5;put(c,CX+t*318,CY+Math.sin(t*6.28)*34,{z:20+i,a:Math.cos(t*6.28)*9+3,k:.82,up,...o(i)})});
  if(round%2){ /* فیته: دسته به ترتیب پهن می‌شود، موج‌وار رو و پشت می‌شود، بعد گد می‌شود */
    ribbon(cards,false,i=>({ms:460,late:i*7})); sfx('spread'); await beat(880); ribbon(cards,true,i=>({ms:200,late:0,fl:i*9})); sfx('wave',.1); await beat(1000); ribbon(cards,false,i=>({ms:200,fl:i*9})); sfx('wave',.1); await beat(850);
  }
  pile(deck,CX,CY,{ms:420,gap:6}); sfx('gather',.12); sfx('tap',.6); await beat(780);
  for(let t=0;t<2;t++){
    deck.forEach((c,i)=>{const l=i<26,n=i%26;put(c,CX+(l?-62:62),CY-n*.4,{z:20+n,a:l?-9:9,ms:260})});
    sfx('cut',.02,t); await beat(330); sfx('riffle',0,t);
    deck.forEach((c,i)=>{const n=i%26,q=n*2+(i<26?0:1);put(c,CX,CY-q*.22,{z:20+q,ms:230,late:n*15})});
    await beat(700);
  }
  if(round%2===0){ /* گل: دو حلقه باز می‌شود، می‌چرخد و جمع می‌شود */
    const petal=(spin,big,o)=>deck.forEach((c,i)=>{const out=i%2,g=i/52*360+spin*(out?1:-1),t=g*Math.PI/180,R=(out?132:78)*big;put(c,CX+Math.sin(t)*R,CY+10-Math.cos(t)*R,{z:20+i,a:g,k:.72,...o(i)})});
    petal(0,1,i=>({ms:480,late:i*8})); sfx('bloom',.05); await beat(900); petal(75,1.06,()=>({ms:620})); sfx('swirl'); await beat(620); petal(150,.5,()=>({ms:460})); await beat(430);
    pile([...deck].reverse(),CX,CY,{ms:380,gap:3}); sfx('bridge',.02); sfx('tap',.5); await beat(640);
  }
}

const backFan=(p,i,n)=>{const x=SPOT[p][0],y=216;return [x+(i-(n-1)/2)*5.2,y+Math.abs(i-(n-1)/2)*.9,(i-(n-1)/2)*2.2]};
const myFan=(i,n)=>[CX+(i-(n-1)/2)*(300/17),534+((i-(n-1)/2)**2)*.32,(i-(n-1)/2)*1.7];
const slot=(l,p,n)=>l.forEach((c,i)=>{ if(p){const [x,y,a]=backFan(p,i,n||l.length);put(c,x,y,{a,k:.52,z:40+i,ms:300})}
  else{const [x,y,a]=myFan(i,n||l.length);put(c,x,y,{a,z:40+i,up:!WATCH,ms:300})} });

const packs=p=>D.pl[p].hands.forEach((h,n)=>h.forEach((c,i)=>put(c,SPOT[p][0]+(n-2)*(p?25:31)+i*2,(p?222:590)+i,{k:p?.33:.4,z:30+i,ms:360})));
/* چیدن دستی */
let TP=[]; const TK=.66;
$('trays').innerHTML=ORD.map((_,i)=>`<button class="tray" id="t${i}"></button>`).join('')+'<button class="tool" id="sortb"></button><button class="tool" id="clear" data-t="clear"></button>';
let lockMinus=()=>{}, timeUp=()=>{}, stopBuild=()=>{}, hook=()=>{}, KEEP=null, tick=0;
/* ساعت از زمان سرور می‌خواند، نه از ساعت گوشی */
function clock(end,secs,over){
  clearInterval(tick); $('clock').hidden=!end; if(!end)return; let done=false;
  let was=-1; const show=()=>{const s=Math.max(0,Math.ceil((end()-now())/1000)),v=Math.min(s,secs);
    $('clock').textContent=`${fa(Math.floor(v/60))}:${fa(String(v%60).padStart(2,'0'))}`; $('clock').className=s<=30?'hot':''; $('clock').style.setProperty('--left',v/secs);
    if(s!==was){if(s&&s<=10&&was>0)sfx('tick',0,s);was=s}
    if(!s&&!done){done=true;clearInterval(tick);sfx('timeup');over()}};
  show(); if(!done)tick=setInterval(show,250);
}
/* جدول امتیازها: L همان لیست سرور است؛ دوری که هنوز در حال نمایش است تا پایان نمایش پنهان می‌ماند */
let L=[], G=0, cur=null, shown=-1;
const NOTE={four:'four',hammer:'hammer',minus:'minusNote'};
const sign=n=>n<0?`<bdi dir="ltr">−${fa(-n)}</bdi>`:fa(n);
function table(){const l=L.slice(0,cur?round-1:L.length).map(g=>({s:mapped(g.s),note:NOTE[g.k]?t(NOTE[g.k]):'',hands:g.h.map(h=>({w:loc(h.w),c:h.c.map(i=>cards[i])}))}));if(cur)l.push(cur);return l}
function drawList(){
  if($('list').hidden||!S)return; const log=table();
  $('rows').innerHTML=log.map((g,i)=>`<button class="ro rd" data-i="${i}" aria-expanded="${i===shown}"><span>${t('round',i+1)}${g.live?`<small>${t('live')}</small>`:g.note?`<small>${g.note}</small>`:''}</span>${g.s.map(n=>`<span class="${n<0?'mi':n?'':'z'}">${sign(n)}</span>`).join('')}</button>`+
    (i===shown?`<div class="dt">${g.hands.map((h,n)=>`<div><span>${t('hand',n)}</span><b>${NAMES[h.w]}</b><bdi>${h.c.map(c=>`<i class="${c.s%2?'red':''}">${RK[c.r]||c.r}${SU[c.s]}\uFE0E</i>`).join('')||t('noHand')}</bdi><span>${t('pts',n+1)}</span></div>`).join('')||`<div style="display:block">${t(g.live?'noneYet':'noHands')}</div>`}</div>`:'')).join('')||`<p style="text-align:center">${t('noRounds')}</p>`;
  $('sum').innerHTML=`<span>${t('sum')}</span>${total.map((x,i)=>`<span>${sign(x+(cur?cur.s[i]:0))}</span>`).join('')}`;
}
let sureQuit=0;
$('quit').addEventListener('click',()=>{if(sureQuit||src.solo)return leave();$('quit').textContent=t('sure');if(S.bet&&!WATCH&&!(S.res&&S.res.over))toast(t('quitB'));if(src.near&&src.host)toast(t('nrQuit'));sureQuit=setTimeout(()=>{sureQuit=0;$('quit').textContent=t('quit')},4000)});
const shut=()=>{$('list').hidden=true;$('open').focus()};
$('open').addEventListener('click',()=>{$('list').hidden=false;shown=table().length-1;drawList();$('rows').scrollTop=1e6;$('shut').focus()});
$('shut').addEventListener('click',shut);
$('list').addEventListener('click',e=>{if(e.target===$('list'))shut()});
addEventListener('keydown',e=>{if(e.key==='Escape'&&!$('list').hidden)shut()});
$('rows').addEventListener('click',e=>{const b=e.target.closest('.rd');if(b){const i=+b.dataset.i;shown=shown===i?-1:i;drawList()}});
/* چیدن نیمه‌کاره می‌ماند: اگر صفحه بسته و باز شود، کارت‌ها همان‌جا است */
const stash=B=>LS.set('ramji-hand',{id:src.id+'/'+S.rid+'/'+S.r.at,b:B.map(h=>h.map(c=>c?c.id:-1))});
const unstash=mine=>{const x=LS.get('ramji-hand');if(!x||x.id!==src.id+'/'+S.rid+'/'+S.r.at||!Array.isArray(x.b)||x.b.length!==5)return null;return x.b.map(h=>h.map(i=>{const c=cards[i];return c&&mine.includes(c)?c:null}))};
function build(cards,keep){return new Promise(done=>{
  const B=keep||TP.map(()=>[null,null,null]), home=new Map(); let had=B.filter(h=>h.every(Boolean)&&pw(h)).length, now=0,bySuit=false,drag=null;
  const at=c=>{for(let h=0;h<5;h++){const i=B[h].indexOf(c);if(i>=0)return [h,i]}return null};
  const spot=c=>{const p=at(c);return p?[TP[p[0]][0]+(p[1]-1)*23,TP[p[0]][1]+(p[1]===1?0:1.5),.74,(p[1]-1)*7]:[home.get(c)[0],home.get(c)[1],home.get(c)[4],home.get(c)[2]]};
  const sort=()=>{const l=[...cards].sort((a,b)=>bySuit?a.s-b.s||b.r-a.r:b.r-a.r||a.s-b.s);l.forEach((c,i)=>home.set(c,BIG?(w=>(d=>[CX+d*(w>1&&l.length>17?48:60),520+w*56+d*d*.9,d*1.4,i,1.35])(i-w*6-(w<2?2.5:(l.length-13)/2)))(Math.min(2,i/6|0)):(d=>[CX+d*39.5,(i<9?508:594)+d*d*.55,d*1.6,i,1.06])(i<9?i-4:i-(l.length+8)/2)));$('sortb').textContent=t(bySuit?'byRank':'bySuit')};
  const tip=x=>{$('msg').className='low';$('msg').textContent=x};
  /* دست‌های کاملِ جور خودشان از قوی به ضعیف جابه‌جا می‌شوند؛ دست نیمه‌کاره سر جایش می‌ماند */
  const settle=()=>{
    B.forEach((h,i)=>B[i]=[...tidy(h.filter(Boolean)),null,null,null].slice(0,3));
    const at=B.map((h,i)=>i).filter(i=>B[i].every(Boolean)&&pw(B[i])), l=at.map(i=>B[i]), o=[...l].sort((a,b)=>pw(b)-pw(a));
    at.forEach((i,k)=>B[i]=o[k]); return o.some((h,k)=>h!==l[k]);
  };
  const draw=skip=>{
    const moved=settle(); KEEP=B; stash(B);
    cards.forEach((c,i)=>{if(c!==skip){const [x,y,k,a]=spot(c),q=at(c);put(c,x,y,{k,a,z:40+(q?q[1]:home.get(c)[3]),up:true,ms:240})}});
    if(B[now].every(Boolean)){const n=B.findIndex(h=>h.includes(null));if(n>=0)now=n}
    const full=B.map(h=>h.every(Boolean)), n=full.filter(Boolean).length, fine=B.filter((h,i)=>full[i]&&pw(h)).length; if(fine>had)sfx('valid',.1); had=fine; if(moved)sfx('cut',.08); const wrong=B.findIndex((h,i)=>full[i]&&!pw(h));
    const part=B.findIndex((h,i)=>!full[i]&&h.some(Boolean)), need=9-B.map(h=>h.filter(Boolean).length).sort((a,b)=>b-a).slice(0,3).reduce((a,b)=>a+b);
    B.forEach((h,i)=>$('t'+i).className='tray'+(h.some(Boolean)?' has':'')+(full[i]?pw(h)?' full':' bad':i===now?' now':''));
    const ok=n>2&&wrong<0&&part<0;
    button(wrong>=0?t('bad',wrong):need?t('need',need):part>=0?t('part',part):t('go',n),ok);
    tip(wrong>=0?t('badTip'):moved?t('moved'):ok&&n<5?t('optional'):ok?t('extra',cards.length-15):t('tip'));
  };
  const drop=c=>{const p=at(c);if(p)B[p[0]][p[1]]=null};
  const xy=e=>{const b=$('stage').getBoundingClientRect(),k=b.width/412;return [(e.clientX-b.left)/k,(e.clientY-b.top)/k]};
  /* پر را از روی جای نهایی‌اش می‌یابیم، نه از روی پری که هنوز در حرکت است و از آنجا می‌گذرد */
  const pick=(x,y)=>{let b=null,m=1;if(BIG){for(const c of cards){if(at(c))continue;const [cx,cy,k]=spot(c);if(Math.abs(x-cx)<=29*k&&Math.abs(y-cy)<=40*k&&(!b||home.get(c)[3]>home.get(b)[3]))b=c}if(b)return b}for(const c of cards){const [cx,cy,k]=spot(c),d=Math.max(Math.abs(x-cx)/(29*k+2),Math.abs(y-cy)/(40*k+2));if(d<m){m=d;b=c}}return b};
  const down=e=>{e.preventDefault();if(drag)return;const [x,y]=xy(e),c=pick(x,y);if(!c)return;drag={c,x,y,id:e.pointerId,go:false};e.currentTarget.setPointerCapture(e.pointerId)};
  const move=e=>{if(!drag||e.pointerId!==drag.id)return;const [x,y]=xy(e);if(!drag.go&&Math.hypot(x-drag.x,y-drag.y)<8)return;drag.go=true;put(drag.c,x,y-22,{k:.95,z:600,up:true,ms:0})};
  const up=e=>{
    if(!drag||e.pointerId!==drag.id)return; const {c,go}=drag; drag=null;
    if(e.type==='pointercancel')return draw();
    if(!go){if(at(c)){now=at(c)[0];drop(c);sfx('pick')}else{const i=B[now].indexOf(null);if(i>=0){B[now][i]=c;sfx('place')}}return draw()}
    const [x,y0]=xy(e),y=y0-22,q=TP.findIndex(p=>Math.abs(p[0]-x)<61&&Math.abs(p[1]-y)<43);
    sfx(q<0?'pick':'place'); if(q<0)drop(c);
    else{const from=at(c);let i=Math.max(0,Math.min(2,Math.round((x-TP[q][0])/39)+1));
      if(B[q][i]&&B[q].includes(null)&&!(from&&from[0]===q))i=B[q].indexOf(null);
      const old=B[q][i];drop(c);B[q][i]=c;if(old&&old!==c&&from)B[from[0]][from[1]]=old}
    draw();
  };
  const close=()=>{ac.abort();cards.forEach(c=>c.el.classList.remove('mine'));$('trays').className='';$('msg').className='';$('neg').hidden=true;$('stage').className=''};
  const N=$('neg'),amount=R.minus(S.negs[S.you]); let sure=0; N.hidden=false; N.disabled=false; N.className=''; N.textContent=t('minus',amount); $('stage').className='two';
  const ac=new AbortController(),on=(el,ev,fn)=>el.addEventListener(ev,fn,{signal:ac.signal});
  cards.forEach(c=>{c.el.classList.add('mine');on(c.el,'pointerdown',down);on(c.el,'pointermove',move);on(c.el,'pointerup',up);on(c.el,'pointercancel',up)});
  B.forEach((_,i)=>on($('t'+i),'click',()=>{now=i;draw()}));
  on($('sortb'),'click',()=>{bySuit=!bySuit;sort();sfx('sort');draw()});
  on($('clear'),'click',()=>{sfx('clear');B.forEach(h=>h.fill(null));now=0;draw()});
  on(N,'click',()=>{
    if(!sure){N.className='sure';N.textContent=t('sure');tip(t('minusTip',amount));sure=setTimeout(()=>{sure=0;if(!ac.signal.aborted&&!N.disabled){N.className='';N.textContent=t('minus',amount);draw()}},4000);return}
    clearTimeout(sure);close();done(null);
  });
  on($('go'),'click',()=>{
    if($('go').disabled)return;
    const H=B.filter(h=>h.every(Boolean));
    clearTimeout(sure);close();
    done({hands:H.map(tidy),extra:cards.filter(c=>!at(c))});
  });
  /* با اولین پر اضافه در میدان، منفی برای همه بسته می‌شود */
  lockMinus=name=>{if(ac.signal.aborted||N.disabled)return;clearTimeout(sure);sure=0;N.disabled=true;N.className='';N.textContent=t('minusOff');tip(t('minusShut',name))};
  /* وقت خلاص: دست‌های جور می‌ماند، باقی پرها به میدان می‌رود */
  timeUp=()=>{
    if(ac.signal.aborted)return; drag=null; clearTimeout(sure); close();
    const H=B.filter(h=>h.every(Boolean)&&pw(h)).sort((a,b)=>pw(b)-pw(a)), used=H.flat();
    done({hands:H.map(tidy),extra:cards.filter(c=>!used.includes(c)),late:true});
  };
  stopBuild=()=>{if(ac.signal.aborted)return;clearTimeout(sure);close();done('stop')};
  sort();$('trays').className='on';draw();hook();
})}



/* ---------- وضعیت میز ---------- */
let W=[]; const until=f=>f()?Promise.resolve():new Promise(r=>W.push({f,r}));
let M=-1;
function take(v){
  const ver=parseInt(v.k,10); if(S&&ver<S.ver)return; v.ver=ver;
  if(v.g!==G||v.log.n>L.length){L=[];G=v.g} L.length=v.log.n; L.push(...v.log.l);
  const old=S; if(old&&(old.me&&!v.me||old.phase!=='lobby'&&v.phase==='lobby')){LS.set('ramji-chair',1);location.reload();return} WATCH=v.me||0; S=v; PEEK=!!(src&&src.peek); document.body.classList.toggle('peek',PEEK); if(PEEK){if(!saidPeek){saidPeek=1;setTimeout(()=>toast(t('pnPeekT')),700)}}else saidPeek=0; if(!old||old.tb!==v.tb||old.bk!==v.bk)dress(); warm(); people(old); if(old&&!WATCH&&!src.solo){const q=x=>x.seats.filter(s=>s&&!s.bot).length,a=q(old),b=q(v);if(a!==b)sfx(b>a?'seat':'leave')} circle(old); events(v,!old); mesh(); if(!$('lobby').hidden)lobby(); if(page==='find')find(); pot(); hook();
  for(const w of [...W])if(w.f()){W.splice(W.indexOf(w),1);w.r()}
}
/* سکه روی میز؛ در بازی کوتاه، «تا ۵۰» هم */
function pot(){let e=$('pot');if(!e){e=document.createElement('div');e.id='pot';$('clock').after(e)}const x=S.bet?S.bet*3:0,g=S.goal===50;e.hidden=S.phase==='lobby'||!x&&!g;html(e,(x?COINS(x):'')+(g?`<span>${t('to50')}</span>`:''))}
const KEYS=['','',''];
/* عکس، قالب و چوکی با هم و پس از آماده شدن عوض می‌شود */
function sitOn(p,k,s){
  const e=$('s'+p), ch=`/i/chair${s.bot?s.bot:s.ch||1}.webp`, put1=()=>{if(KEYS[p]!==k)return;e.querySelector('.av').outerHTML=framed(s);e.querySelector('.chr').src=ch;e.dataset.on=1;rings()}; if(!e.dataset.on)return put1();
  const l=[ch]; framed(s).replace(/ src="([^"]+)"/g,(m,u)=>{l.push(u.replace(/&amp;/g,'&'));return m}); let done=false; const go1=()=>{if(!done){done=true;put1()}}; Promise.all(l.map(pic0)).then(go1); setTimeout(go1,6000);
}
/* حلقه زمان دور عکس: ۲ دقیقه برای کسی که قطع است؛ دقیقه آخر برای کسی که میان دو دور آماده نشده */
function rings(){
  if(!S||S.phase==='lobby')return;
  for(let p=0;p<3;p++){
    const i=srv(p),s=S.seats[i],e=$('s'+p); if(!s||!e.firstChild)continue; let end=0,all=R.KICK;
    if(!s.bot&&S.gone&&S.gone[i]&&(p||WATCH))end=S.gone[i]; else if(!s.bot&&S.kick&&!S.next[i]&&now()>=S.kick-R.LAST){end=S.kick;all=R.LAST}
    let o=e.querySelector('.tm'); if(!end){if(o)o.remove();if(p||WATCH)e.querySelector('.st').textContent=t('away');continue}
    if(!o){o=document.createElement('div');o.className='tm';o.innerHTML='<svg viewBox="0 0 92 92" aria-hidden="true"><circle cx="46" cy="46" r="42"/><circle class="arc" cx="46" cy="46" r="42" pathLength="100"/></svg><b></b>';e.append(o)}
    const left=Math.max(0,end-now()),z=Math.ceil(left/1000); o.classList.toggle('hot',z<=30||all===R.LAST); o.querySelector('.arc').style.strokeDashoffset=100-100*Math.min(1,left/all);
    o.querySelector('b').textContent=`${fa(Math.floor(z/60))}:${fa(String(z%60).padStart(2,'0'))}`;
  }
}
setInterval(()=>{if(!document.hidden)rings()},500);
function people(old){
  for(let p=0;p<3;p++){
    const s=S.seats[srv(p)]; if(!s)continue; const e=$('s'+p), k=[s.name,s.bot,s.look,s.pic,s.ch,s.fr,lang,WATCH].join('|');
    if(k!==KEYS[p]){
      const was=old&&old.phase!=='lobby'&&old.seats[srv(p)]; if(was&&!was.bot&&s.bot)toast(S.lead===S.you&&!WATCH&&!src.solo&&S.sp&&S.sp.length&&!s.name?t('free',was.name):t(s.name?'subbed':!was.on||old.kick?'outT':'left',was.name));if(was&&was.bot&&!s.bot)toast(t('cameBack',s.name));
      KEYS[p]=k; NAMES[p]=p||WATCH?R.cleanName(nameOf(s)):t('meN'); if(!p)NAMES[-1]=NAMES[0]; sitOn(p,k,s); e.querySelector('.tag b').textContent=p||WATCH?NAMES[p]:t('you',s.name); $('h'+p).textContent=NAMES[p]; e.querySelector('.st').textContent=t('away');
    }
    const gone=(!!p||!!WATCH)&&!s.on; e.classList.toggle('boss',!src.solo&&S.lead===srv(p)); if(gone&&!e.classList.contains('off')&&S.phase!=='lobby'&&old)toast(t(S.bet?'awayB':'awayT',NAMES[p])); e.classList.toggle('off',gone); e.classList.toggle('mic',(!!p||!!WATCH)&&!!s.mic); if(p&&!WATCH)hear1(p);
  }
  rings(); const alone=[1,2].every(p=>{const s=S.seats[srv(p)];return s&&s.bot}); const quiet=!WATCH&&alone&&!(S.mix&&S.sp&&S.sp.length); $('chat').hidden=quiet; $('mic').hidden=quiet||!!src.near; $('face').hidden=!!WATCH; if(quiet&&mic)micOff();
}
function events(v,first){
  if(M<0){M=0} for(const e of v.ev){if(e.i<=M)continue;M=e.i;const p=e.f>2?e.f:loc(e.f);if(muted(e.f)&&e.k!=='s')continue;
    if(e.k==='m')message(p,e.q>=0&&t('fast')[e.q]||e.x,first,WATCH?e.f===WATCH:!p); else if(first)continue;
    else if(e.k==='e'){const to=e.to<0?[0,1,2].filter(q=>q!==p):[loc(e.to)];setTimeout(()=>to.forEach(q=>throwFace(e.x,p,q)),e.d||0)}
    else if(e.k==='s')signal(p,e.x)}
  if(first&&!src.solo&&!src.near&&!WATCH){if(v.seats[v.you].mic)src.act('mic',{on:0})}
}
let lostAt=0; const net=ok=>{if(ok)lostAt=0;else lostAt=lostAt||Date.now();$('net').hidden=ok||!S}; /* پیش از رسیدن میز، منو خودش می‌گوید */
/* محافظ هاست گاهی پیش از جواب، صفحه «ربات نیستید» می‌دهد: همان صفحه باز می‌شود و بعد بازی از همان‌جا ادامه دارد */
const api=async(path,o)=>{
  const ac=new AbortController(),tm=setTimeout(()=>ac.abort(),12000),a=Date.now(); let r; try{r=await fetch(path,{cache:'no-store',signal:ac.signal,...o});r.a=a;r.b=Date.now()}finally{clearTimeout(tm)} /* AbortSignal.timeout در آیفون‌های قدیمی نیست */
  if(!/json/.test(r.headers.get('content-type')||'')){if(r.status===403&&path!=='/g/me'&&Date.now()-(LS.get('ramji-chk')||0)>30000){LS.set('ramji-chk',Date.now());location.href='/g/ok'}throw new Error('gate')}
  return r;
};
/* میز آنلاین */
const ENDS=['seat','out','kicked','closed','faded','none','moved'];
/* دیدن آرام میز از پنل ادمین: فقط خواندن از /g/peek، بی نشان، بی صدا، بی هیچ دکمه‌ای که بفرستد */
function peek(code){
  let k='',timer=0,busy=false,stop=false,fails=0;
  const out=(say)=>{if(stop)return;stop=true;clearTimeout(timer);LS.set('ramji-to','panel');if(say)LS.set('ramji-say',say);location.reload()};
  const poll=async()=>{
    if(stop||busy)return; clearTimeout(timer); busy=true; let w=2500;
    try{
      const r=await api(`/g/peek?c=${code}&k=${k}&g=${G}&n=${L.length}&m=${Math.max(0,M)}`), v=await r.json();
      if(stop)return;
      if(r.status===404)return out('gone'); if(r.status===403)return out(); if(!r.ok)throw 0;
      fails=0; net(true); tell(v.now,r.a,r.b); if(!v.same){k=v.k;take(v)} w=v.w||2500; if(v.d<w)w=Math.max(200,v.d);
    }catch(e){fails++;if(fails>1)net(false);w=Math.min(8000,800*2**fails)}
    finally{busy=false;if(!stop)timer=setTimeout(poll,document.hidden?Math.max(w,6000):w)}
  };
  return {id:code,peek:1,start:poll,stop(){stop=true;clearTimeout(timer)},poke(){},act:async()=>''};
}
function goPeek(code){ if(going||src)return; going=true; S=null; M=-1; L=[]; G=0; WATCH=0; sit(peek(code)); }
function peekOut(){ LS.set('ramji-to','panel'); location.reload(); }
function online(c,tok){
  let k='',timer=0,fails=0,busy=false,stop=false,again=false,poke1=false; const H={authorization:'Bearer '+tok};
  const kick=e=>{stop=true;LS.del('ramji-table');LS.set('ramji-say',e);if(e==='none')LS.set('ramji-to','arena');location.replace('/')};
  const poll=async()=>{
    if(stop||busy)return; clearTimeout(timer); busy=true; const poked=poke1; poke1=false; let w=2000;
    try{
      const r=await api(`/g/s?c=${c}&k=${k}&g=${G}&n=${L.length}&m=${Math.max(0,M)}`,{headers:H}), v=await r.json();
      if(stop)return; if(r.status===404||r.status===403)return kick(ENDS.includes(v.e)?v.e:'gone'); if(!r.ok)throw 0;
      fails=0; net(true); tell(v.now,r.a,r.b); if(v.same)mesh(); else{k=v.k;take(v);if(!poked)nudge()} w=linked()?2600:v.w||2000; if(v.d<w)w=Math.max(120,v.d);
    }catch(e){if(e instanceof TypeError&&!/fetch|network|load/i.test(e.message))console.error(e);fails++;if(fails>1)net(false);w=Math.min(8000,600*2**fails)}
    finally{busy=false;if(!stop)timer=setTimeout(poll,again?40:document.hidden?Math.max(w,5000):w);again=false}
  };
  document.addEventListener('visibilitychange',()=>{if(!document.hidden&&!stop){if(longAway()&&canOpen()){stop=true;clearTimeout(timer);quitTable({c,t:tok});return location.replace('/')}clearTimeout(timer);poll()}}); addEventListener('online',()=>{clearTimeout(timer);poll()});
  return {id:c,tok,start:poll,stop(){stop=true;clearTimeout(timer)},poke(){poke1=true;if(busy)again=true;else{clearTimeout(timer);timer=setTimeout(poll,20)}},
    async act(a,d,tries=1){
      for(let i=0;i<tries;i++){
        try{
          const r=await api('/g/act',{method:'POST',headers:{...H,'content-type':'application/json'},body:JSON.stringify({c,k:a,d,u:{g:G,n:L.length,m:Math.max(0,M)}})}), v=await r.json();
          if(r.status===404||r.status===403){kick(ENDS.includes(v.e)?v.e:'gone');return 'gone'} if(r.status===429)return 'slow'; if(!r.ok)throw 0;
          if(v.k){tell(v.now,r.a,r.b);k=v.k;take(v)} if(!v.e&&a!=='sig')nudge(); net(true); return v.e||'';
        }catch(e){if(i+1<tries){net(false);await new Promise(r=>setTimeout(r,Math.min(6000,800*2**i)))}}
      }
      return 'net';
    }};
}
/* بازی با کامپیوتر: همان موتور، داخل گوشی و بدون انترنت. با بستن برنامه ذخیره می‌شود و ساعتش می‌ایستد */
/* بازی نیمه‌کاره می‌ماند، چه از میز بیرون شوند چه برنامه بسته شود؛ کارت «بازی با کامپیوتر» می‌پرسد: ادامه یا بازی جدید. بازی تمام‌شده نمی‌ماند */
const kept=()=>{const x=LS.get('ramji-solo');if(x&&x.r&&x.r.phase!=='lobby'&&!(x.r.res&&x.r.res.over))return x;LS.del('ramji-solo');return null};
/* کسی که ۱۰ دقیقه بیرون بوده، از مینو آغاز می‌کند. میز دوستان که هنوز شروع نشده می‌ماند، چون شاید لینکش را می‌فرستاده */
const REST=600000, seen=()=>{if(src)LS.set('ramji-seen',{at:Date.now(),w:!!(S&&S.phase==='lobby')})}, longAway=()=>{const x=LS.get('ramji-seen');return !!x&&!x.w&&Date.now()-x.at>=REST};
/* گزارش بازی با کامپیوتر برای پنل صاحب بازی: پس از هر دور در یک صف روی گوشی می‌ماند و وقتی انترنت بود فرستاده می‌شود. بازی خودش بدون انترنت کار می‌کند */
const pcq=()=>LS.get('ramji-pcq')||{}; let pcBusy=false;
function pcNote(r){
  if(!r.pk)r.pk=Array.from(crypto.getRandomValues(new Uint8Array(12)),b=>b.toString(16).padStart(2,'0')).join('');
  const k=r.pk+'.'+r.g, mark=k+'.'+r.log.length; if(!r.log.length||r.pn===mark)return; r.pn=mark;
  const q=pcq(); q[k]={k,at:Date.now(),g:r.goal||100,n:r.log.length,t:r.tot.slice(),o:r.res.over?1:0,h:(r.ham||[])[0]|0,f:(r.fo||[])[0]|0,u:ACC.u?ACC.u.id:''};
  for(const x of Object.keys(q).slice(0,-60))delete q[x]; LS.set('ramji-pcq',q); setTimeout(pcSend,0);
}
async function pcSend(){
  if(pcBusy||navigator.onLine===false)return; const l=Object.values(pcq()).slice(0,30); if(!l.length)return; pcBusy=true; let ok=false;
  try{const r=await fetch('/g/pc',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({l})});ok=r.ok&&/json/.test(r.headers.get('content-type')||'')}catch(e){}
  pcBusy=false; if(!ok)return; const q=pcq(); for(const x of l)if(q[x.k]&&q[x.k].n===x.n)delete q[x.k]; LS.set('ramji-pcq',q); if(l.length===30)pcSend();
}
function solo(again){
  let x=again?null:kept(), ver=1, timer=0, hid=0, dead=false;
  const shift=(r,d)=>{for(const k of ['startAt','roundAt','buildEnd','showAt','restEnd'])if(r[k])r[k]+=d;r.bot=r.bot.map(b=>b&&b+d)};
  let r=x&&x.r; if(r){shift(r,Math.max(0,Date.now()-x.at));Object.assign(r.seats[0],{name:me.name,look:me.look},ACC.u?{pic:ACC.u.pic,fr:my('fr'),ch:my('ch'),lv:myLv()}:{pic:'',fr:0,ch:0})}
  else{r=R.room();R.sit(r,0,{name:me.name,want:me.look,...(ACC.u?{pic:ACC.u.pic,fr:my('fr'),ch:my('ch'),lv:myLv(),fix:1}:{})});R.addBot(r,1,Date.now());R.addBot(r,2,Date.now());r.startAt=Date.now()+200}
  const save=()=>{if(!dead)LS.set('ramji-solo',{at:hid||Date.now(),r})}, push=()=>{ver++;if(r.phase==='rest'&&r.res)pcNote(r);save();take({k:ver+'.111',...R.view(r,0,Date.now(),{g:G,n:L.length,m:Math.max(0,M)})})};
  const run=()=>{clearTimeout(timer);if(hid)return;if(R.advance(r,Date.now()))push();const d=R.due(r);timer=setTimeout(run,Math.max(60,Math.min(5000,d-Date.now())));};
  setInterval(()=>{if(!hid)save()},5000);
  document.addEventListener('visibilitychange',()=>{if(document.hidden){hid=Date.now();save()}else if(hid){if(Date.now()-hid>=REST&&canOpen()){dead=true;return location.replace('/')}shift(r,Date.now()-hid);hid=0;push();run()}});
  return {id:'solo',solo:true,start(){skew=0;push();run()},stop(){clearTimeout(timer)},quit(){save();dead=true;clearTimeout(timer)},async act(a,d){const e=R.act(r,0,a,d,Date.now());if(!e){push();run()}return e}};
}
function quitTable(x){if(x)LS.set('ramji-left',[...(LS.get('ramji-left')||[]).slice(-4),x]);LS.del('ramji-table')}
async function leave(){micOff(true);if(src.near){src.quit();await wait(350);return location.replace('/')}if(!src.solo){const x=LS.get('ramji-table');if(await src.act('leave',{},2)==='net')quitTable(x);LS.del('ramji-table')}else src.quit();src.stop();location.replace('/')}

/* گوشی ضعیف: اگر هنگام بر زدن قاب‌ها دیر می‌رسد، زینت‌های سنگین برای یک هفته خاموش می‌شود. حرکت‌ها همان است */
const frames=()=>{let n=0,bad=0,p=0,on=true;const f=x=>{if(p){n++;if(x-p>34)bad++}p=x;if(on)requestAnimationFrame(f)};requestAnimationFrame(f);return()=>{on=false;if(n>40&&bad/n>.2&&!document.hidden){LS.set('ramji-lite',Date.now());document.body.classList.add('lite')}}};
if(Date.now()-(LS.get('ramji-lite')||0)<6048e5)document.body.classList.add('lite');
/* ---------- یک دور ---------- */
const THEM=()=>WATCH?[0,1,2]:[1,2]; /* کسانی که کارت‌شان را نمی‌بینم */
let D;
/* کارت دیگران را نمی‌دانیم: تا پایان، پشت کارت‌ها نشان داده می‌شود و روی آن‌ها کارت‌های تصادفی است */
function lay(r){
  const own=r.got||[], fours=r.four?r.four.c:[], owner=loc(r.owner), got=[[...own],[],[]];
  const free=R.shuffle(cards.map(c=>c.id).filter(i=>i!==r.field&&!own.includes(i)));
  const give=(p,i)=>{const k=free.indexOf(i);if((p||WATCH)&&k>=0){free.splice(k,1);got[p].push(i)}};
  give(owner,r.key); if(r.four)fours.forEach(i=>give(loc(r.four.p),i));
  for(const p of THEM()){while(got[p].length<17)got[p].push(free.pop());R.shuffle(got[p])}
  const g=got.map(l=>l.map(i=>cards[i])), field=cards[r.field], first=next(loc(r.dealer));
  return {field,owner,ownerCard:cards[r.key],got:g,all:g.map((l,p)=>p===owner?[...l,field]:l),deck:[field,...Array.from({length:51},(_,i)=>g[(first+i)%3][Math.floor(i/3)])],pl:[null,null,null]};
}
const mine=l=>l.sort((a,b)=>b.r-a.r||a.s-b.s);
async function finish(note='',title=''){
  const rid=cr; BT=0; if(S.rid!==rid)return; cur=null; total=mapped(S.tot); drawList(); scores();
  const m=Math.max(...total), over=S.res.over, top=NAMES.filter((_,i)=>total[i]===m).join(t('and')), many=total.filter(x=>x===m).length>1;
  say(over?t('winner',top,many):title||t('over',round),over?num(m):note);
  if(over){sfx('end',.25);if(S.pay&&(S.pay[S.you]||{}).z)sfx('prize',1.6);for(let i=0;i<6;i++)setTimeout(()=>burst(60+Math.random()*292,150+Math.random()*330,26,1.5,['#ecd8b4','#ff6a55','#8fe6d2','#fff']),i*320);total.forEach((x,i)=>{if(x===m)mood(i,'joy')})}
  const seen=[0,0,0]; let sent=false, rested=false, shown=false;
  const rc=()=>{if(S.rid!==rid)return;const last=now()>=S.restEnd;if(last&&!S.kick){rested=true;return clock()}if(last)shown=true;clock(()=>S.rid===rid?(last?S.kick:S.restEnd):0,(last?R.LAST:R.REST)/1000,()=>{if(last)return;rested=true;if(!WATCH&&S.kick&&!S.next[S.you])toast(t('lastMin'));rc()})};
  hook=()=>{if(S.rid!==rid||!S.next)return;const n=mapped(S.next);n.forEach((x,i)=>{if(x&&!seen[i]){seen[i]=1;sfx('ready');mood(i,'act');state(i,`${num(total[i])}${lang==='fa'?'، ':', '}${t('ready')}`,'ok')}});
    if(rested&&S.kick&&!shown){shown=true;rc();if(!n[0]&&!WATCH)toast(t('lastMin'))}
    if(sent||n[0]||WATCH){const l=NAMES.filter((_,i)=>!n[i]);button(l.length?t('waitFor',l.join(t('and'))):t('allReady'),false)}};
  const nxt=over?S.ar||S.bet&&!S.seats.some(s=>s.bot)?t('agC',money(S.bet)):t('again'):t('next'); button(nxt,true); hook();
  rc(); if(over)setTimeout(()=>{if(S.rid===rid)winPage()},calm?300:2600);
  while(!WATCH&&S.rid===rid&&!S.next[S.you]){
    await Promise.race([press(),until(()=>S.rid!==rid||S.next[S.you])]);
    if(S.rid!==rid||S.next[S.you])break; if(over&&S.ar){button(t('waiting'),false);return rearena()} sent=true; hook(); const e=await src.act('next',{rid},4); if(e==='net'||e==='poor'||e==='busy'){sent=false;toast(t(e==='net'?'netE':e==='poor'?'poor1':'busy'));button(nxt,true);await wait(1500)}
  }
  await until(()=>S.rid!==rid); winOff(); clock(); hook=()=>{};
}
async function play(){
  cr=S.rid; BT=0; const rid=cr, r=S.r, live=()=>S.rid===rid, done=S.phase==='rest', fresh=now()-r.at<6000, dealer=loc(r.dealer);
  total=mapped(S.tot).map((x,p)=>done?x-S.res.s[srv(p)]:x); round=L.length+(done?0:1); cur={s:[0,0,0],hands:[],live:true,note:''}; drawList(); scores(); clock();
  D=lay(r); say(''); cards.forEach(c=>c.el.classList.remove('win','dim','mine'));
  if(!fresh){ /* صفحه وسط دور باز شد: حرکت‌های گذشته را تکرار نمی‌کند */
    button(t('waiting'),false);
    if(done){pile(D.deck,CX,CY,{k:.7,ms:0});const x=S.res,p=loc(x.p<0?0:x.p);return finish(x.k==='minus'?t('minusP',p):x.k==='four'?t('fourP',p):x.k==='hammer'?t('hammerP',p):'',x.k==='minus'?t('minusT',p,x.m):'')}
    [1,2].forEach(p=>slot(D.all[p],p)); slot(mine([...D.all[0]]),0); await wait(250);
  }else{
    button(t('shuffling'),false); mark(r.at+LEAD); document.body.classList.add('moving'); const seen1=frames(); setTimeout(seen1,6000); await film(async()=>{
    pile(D.deck,CX,CY,{k:.82,ms:460}); await mix(D.deck);
    button(t('dealing',dealer),false); state(dealer,t('dealer'),'lead');
    pile(D.deck.slice(1).reverse(),CX-50,CY,{ms:350}); put(D.field,CX+36,CY,{z:90,up:true,ms:450}); sfx('cut',0,1); sfx('flip',.22);
    say(t('field')); await beat(1000);
    for(let i=0;i<51;i++){
      const p=(next(dealer)+i)%3,n=Math.floor(i/3),c=D.got[p][n],[x,y,a]=p?backFan(p,n,17):myFan(n,17);
      put(c,x,y,{a,k:p?.52:1,z:100+i,up:!p&&!WATCH,ms:330}); sfx('deal',.02,p); await beat(i<9?150:82);
    }
    await beat(350); scores();
    slot(mine([...D.got[0]]),0); await beat(500);
    const o=D.owner,q=D.ownerCard; say(t('field'),t('fieldTo',o));
    put(q,CX-36,CY,{z:95,up:true,ms:420}); sfx('flip',.1); sfx('owner',.4); cue(()=>{[q,D.field].forEach(c=>c.el.classList.add('win'));mood(o,'joy');burst(CX,CY,16)}); await beat(1500);
    cue(()=>[q,D.field].forEach(c=>c.el.classList.remove('win')));
    slot(o?D.all[o]:mine([...D.all[0]]),o); await beat(500); });
  }
  document.body.classList.remove('moving'); if(!live())return;
  if(r.four){
    /* چهار کارت ۴ در یک ردیف؛ دو چهارتایی دیگر در دو ردیف */
    const four=loc(r.four.p), F=r.four.c.map(i=>cards[i]), two=F.length>4, nm=t(two?'four2':'four'), X=i=>i%4-1.5, Y=i=>two?(i<4?-1:1):0, st=360/F.length; button(nm,false); say('');
    for(const [i,c] of F.entries()){c.el.classList.add('win');put(c,CX+X(i)*78,CY+Y(i)*50,{z:320+i,up:true,k:1.1,ms:380});sfx('flip',.1);await beat(two?200:300);burst(CX+X(i)*78,CY+Y(i)*50,7,.6)}
    pile(D.deck.filter(c=>!F.includes(c)),CX,CY,{k:.7,ms:460,gap:4}); await beat(420);
    if(!calm)for(let n=0;n<=8;n++){const q=n===8?0:two?108:96;F.forEach((c,i)=>{const g=(i*st+n*45)*Math.PI/180;put(c,CX+Math.sin(g)*q,CY-Math.cos(g)*q,{z:320+i,up:true,k:n===8?.7:1,a:n===8?0:n*45+i*st-(i*st+n*45>=360?360:0),ms:150})});await beat(118)}
    await beat(130); F.forEach((c,i)=>put(c,CX+X(i)*62,372+Y(i)*43+Math.abs(X(i))*7,{z:320+i,up:true,k:1,a:X(i)*9,ms:200}));
    slam(nm,3700,two?142:166); sfx('four'); quake(); ring(); burst(CX,CY,54,2); [0,1,2].forEach(i=>i!==four&&mood(i,'sad')); await beat(800);
    await count(0,15,four,two?556:496); await beat(300);
    F.forEach(c=>c.el.classList.remove('win')); pile(D.deck,CX,CY,{k:.7,ms:420});
    return finish(t('fourP',four));
  }
  BT=0; /* جور کردن */
  if(S.phase==='build')NAMES.forEach((_,i)=>state(i,t(i||WATCH?'arranging':'arrangeMe')));
  const packed=[0,0,0], laid=p=>{packed[p]=1;packs(p);D.pl[p].extra.forEach((c,i)=>put(c,CX+(i%3-1)*5,222,{k:.4,z:6+i}));state(p,t('readyWith',D.pl[p].hands.length),'ok');sfx('gather',0,p);sfx('ready',.12,p);mood(p,'act')};
  const others=()=>{if(!live())return;const n=mapped(S.ready);THEM().forEach(p=>{if(n[p]>=0&&!packed[p]){const l=D.all[p];D.pl[p]={hands:Array.from({length:n[p]},(_,i)=>l.slice(i*3,i*3+3)),extra:l.slice(n[p]*3)};laid(p)}})};
  hook=()=>{others();if(!live()||S.phase!=='build'||S.ready[S.you]>=0)stopBuild();else if(S.lock>=0&&loc(S.lock))lockMinus(NAMES[loc(S.lock)])};
  if(live()&&S.phase==='build')clock(()=>live()?S.r.buildEnd:0,R.BUILD/1000,()=>timeUp());
  KEEP=unstash(D.all[0]); let late=null;
  if(WATCH){hook();if(S.phase==='build')button(t('watching'),false)}
  while(!WATCH&&live()&&S.phase==='build'&&S.ready[S.you]<0){
    const x=await build(D.all[0],KEEP); if(x==='stop')break; let e;
    button(t('waiting'),false);
    if(!x){e=await src.act('minus',{rid},5);if(e==='locked')toast(t('lockedE'))}
    else{e=await src.act('ready',{rid,h:x.hands.map(h=>h.map(c=>c.id))},6);if(!e&&x.late)late=x}
    if(e&&e!=='locked'&&e!=='old'&&e!=='done'){toast(t('netE'));await wait(1200)}
  }
  if(live()&&S.mine){const id=l=>l.map(i=>cards[i]);D.pl[0]={hands:S.mine.h.map(id),extra:id(S.mine.x)};if(!packed[0])laid(0)}
  stopBuild(); if(!WATCH&&S.phase==='build'&&live()){button(t('waiting'),false);say(t(late?'timeUp':'waiting'),late?t('kept',late.hands.length):'')}
  await until(()=>!live()||S.phase!=='build'); clock(); others(); hook=()=>{}; LS.del('ramji-hand'); if(!live())return;
  const res=S.res;
  if(res.k==='minus'){
    const p=loc(res.p); cur.s=mapped(res.s); $('flash').animate([{opacity:.9},{opacity:0}],{duration:900}); mood(p,'sad'); sfx('minus'); state(p,num(total[p]-res.m),'lead');
    pile(D.deck,CX,CY,{k:.7,ms:420}); return finish(t('minusP',p),t('minusT',p,res.m));
  }
  const H=mapped(res.h).map(h=>h.map(l=>l.map(i=>cards[i]))), X=mapped(res.x).map(l=>l.map(i=>cards[i]));
  mark(S.showAt+LEAD-400);
  if(!packed[0]){D.pl[0]={hands:H[0],extra:X[0]};laid(0)} await beat(420);
  /* حالا کارت واقعی دیگران رسید: بی‌صدا جای کارت‌های پشت‌رو می‌نشیند */
  const geo=THEM().flatMap(p=>{const l=[...D.pl[p].hands.flat(),...D.pl[p].extra];return [...H[p].flat(),...X[p]].map((c,i)=>{const q=l[i];return [c,q.x,q.y,{k:q.k,a:q.a,z:q.z,ms:0}]})}); geo.forEach(g=>put(...g));
  D.pl=H.map((h,p)=>({hands:h,extra:X[p]})); await beat(60);
  const got=[0,0,0], gone=D.pl.flatMap(p=>p.extra); 
  let lead=next(dealer);
  await film(async()=>{ D.pl.forEach(p=>pile(p.extra,CX,CY,{k:.7})); button(t('waiting'),false); say(t('allReady')); await beat(900); NAMES.forEach((_,i)=>state(i,t('inRound',0)));
  for(let n=0;n<5;n++){
    const order=[0,1,2].map(i=>(lead+i)%3), pow=D.pl.map(p=>p.hands[n]?pw(p.hands[n]):-1), open=order.filter(i=>pow[i]>0);
    button(t('hand',n),false); say(t('hand',n),open.length?t('opens',open[0]):t('nobody'));
    order.forEach(i=>{if(pow[i]<0)state(i,t('folded'))}); await beat(500);
    let best=-1;
    for(const i of open){
      mood(i,'act');
      D.pl[i].hands[n].forEach((c,j)=>put(c,SPOT[i][0]+(j-1)*(i?30:42),SPOT[i][1]+Math.abs(j-1)*(i?3:4),{a:(j-1)*8,k:i?1.05:1.3,z:120+j,up:true,ms:380,late:j*70})); [0,1,2].forEach(j=>sfx('flip',.06+j*.07,i));
      await beat(620); if(best<0||pow[i]>=pow[best])best=i;
      {const b=best;cue(()=>open.forEach(q=>D.pl[q].hands[n].forEach(c=>{const up=order.indexOf(q)<=order.indexOf(i);c.el.classList.toggle('win',up&&q===b);c.el.classList.toggle('dim',up&&q!==b)})))}
      await beat(480);
    }
    const w=loc(res.w[n]), P=$('pts'), same=open.filter(i=>pow[i]===pow[w]).length>1; got[w]+=n+1;
    {const s=[...got];cue(()=>{cur.hands.push({w,c:D.pl[w].hands[n]||[]});cur.s=s;drawList()})}
    state(w,t('inRound',got[w]),'lead');
    say(t('hand',n),t(open.length<2?'gets':same?'tie':'won',w));
    const px=SPOT[w][0],py=SPOT[w][1]-(w?-46:66),[hx,hy]=HEAD[w],pos=(x,y,k)=>`translate(${x}px,${y}px) translate(-50%,-50%) scale(${k})`;
    cue(()=>{P.textContent=t('pts',n+1); P.style.transform=pos(px,py,1); P.style.opacity=1;}); mood(w,'joy'); sfx(!WATCH&&w&&open.includes(0)?'lose':'win',0,n); open.forEach(i=>{if(i!==w)mood(i,'sad')}); burst(...SPOT[w],8+n*5,.8+n*.12);
    if(!calm)cue(()=>P.animate([{transform:pos(px,py,.2)},{transform:pos(px,py-6,1.25),offset:.6},{transform:pos(px,py,1)}],{duration:460,easing:'ease-out'}));
    await beat(1250);
    cue(()=>{if(!calm)P.animate([{transform:pos(px,py,1),opacity:1},{transform:pos((px+hx)/2+24,(py+hy)/2,1.1),opacity:1,offset:.6},{transform:pos(hx,hy+20,.35),opacity:0}],{duration:450,easing:'ease-in'}); P.style.opacity=0}); await beat(450);
    D.pl.forEach(p=>(p.hands[n]||[]).forEach(c=>{cue(()=>c.el.classList.remove('win','dim'));gone.push(c)}));
    pile(gone,CX,CY,{k:.7,ms:420}); sfx('gather',.05); order.forEach(i=>state(i,t('inRound',got[i]))); lead=w; await beat(480);
  }});
  if(!live())return;
  const ham=res.k==='hammer'?loc(res.p):-1; if(ham>=0){cur.s=mapped(res.s);say('');button(t('hammer'),false);await strike();sfx('hammer');sfx('cheer',.15);slam(t('hammer'),3300);quake();ring();burst(CX,300,46,1.9);[0,1,2].forEach(i=>i!==ham&&mood(i,'sad'));await beat(620);await count(15,20,ham)}
  return finish(ham>=0?t('hammerP',ham):'');
}
/* ---------- ایموجی، پیام، صدا ---------- */
const FACES=R.FACES, HEAD=[[206,702],[322,64],[90,64]];
let to=1, unread=0; const say1=[0,0,0];
function throwFace(e,from,dest){
  const el=document.createElement('div'); el.className='fly'; el.textContent=e; $('shaker').append(el); sfx('emoji');
  const [a,b]=HEAD[from],[x,y]=HEAD[dest], at=(u,v,k)=>`translate(${u}px,${v}px) translate(-50%,-50%) scale(${k})`, my=(b+y)/2;
  el.animate(calm?[{transform:at(x,y+10,1)},{transform:at(x,y+10,1)}]:[{transform:at(a,b,.4),offset:0},{transform:at((a+x)/2+30,my,1.35),offset:.22},{transform:at(x,y+10,1.15),offset:.42},{transform:at(x,y+2,1.3),offset:.55},{transform:at(x,y+10,1.1),offset:.7},{transform:at(x,y+10,1.1),opacity:1,offset:.9},{transform:at(x,y-14,.8),opacity:0,offset:1}],{duration:2300,easing:'ease-out'}).onfinish=()=>el.remove();
}
const nameP=p=>p>2?((S.sp||[]).find(s=>s.n===p)||{}).name||t('watching'):NAMES[p];
/* پیام چند ثانیه نزد عکس گوینده دیده می‌شود و در فهرست پیام‌ها می‌ماند */
function bubble(i,x){const s=$('b'+i);if(!s)return;s.textContent=x;s.dir='auto';s.hidden=true;s.offsetWidth;s.hidden=false;clearTimeout(say1[i]);say1[i]=setTimeout(()=>s.hidden=true,Math.min(9000,4500+x.length*45))}
function message(i,x,quiet,own){
  const d=document.createElement('div'),b=document.createElement('b'),s=document.createElement('span'); b.textContent=own&&WATCH?t('meN'):nameP(i); s.textContent=x; s.dir='auto'; d.append(b,s); if(own)d.className='me';else if(i>2)d.className='sp';
  $('msgs').append(d); while($('msgs').children.length>100)$('msgs').firstChild.remove(); $('msgs').scrollTop=1e6;
  if(quiet)return; bubble(i,x); if(own)return; sfx('message');
  if($('talk').hidden){$('new').hidden=false;$('new').textContent=fa(++unread)} if(i>2)toast(nameP(i)+': '+x);
}
const targets=()=>{$('who').innerHTML=[t('all'),NAMES[1],NAMES[2]].map((n,i)=>`<button data-i="${i}" aria-pressed="${i===to}">${n}</button>`).join('')};
const panel=(id,on)=>{for(const p of ['emo','talk','room','rep','card'])$(p).hidden=!(on&&p===id); if(on&&id==='room')table2(); if(on&&id==='talk'){unread=0;$('new').hidden=true;$('msgs').scrollTop=1e6}};
const faceTo=i=>{to=i;targets();panel('emo',true)};
$('faces').innerHTML=FACES.map(e=>`<button>${e}</button>`).join('');
$('face').addEventListener('click',()=>$('emo').hidden?faceTo(to):panel());
$('chat').addEventListener('click',()=>panel('talk',$('talk').hidden));
let subAt=0; [1,2].forEach(i=>$('s'+i).addEventListener('click',async()=>{
  if(WATCH||!$('s'+i).classList.contains('off'))return openCard(i);
  if(S.bet)return toast(t('awayB',NAMES[i]));
  if(Date.now()-subAt>6000){subAt=Date.now();return toast(t('subAsk',NAMES[i]))} subAt=0; const e=await src.act('sub',{i:srv(i)},2); if(e==='net')toast(t('netE'));
}));
document.querySelectorAll('.x').forEach(b=>b.addEventListener('click',()=>panel()));
$('who').addEventListener('click',e=>{const b=e.target.closest('button');if(b){to=+b.dataset.i;targets()}});
$('faces').addEventListener('click',async e=>{const b=e.target.closest('button');if(!b)return;panel();const x=await src.act('emo',{x:b.textContent,to:to?srv(to):-1});if(x)toast(t(x==='slow'?'slow':'netE'))});
const send=async(x,q)=>{x=x.trim();if(!x)return true;const e=await src.act('msg',{x,q},2);if(e)toast(t(e==='slow'?'slow':'netE'));return !e};
$('form').addEventListener('submit',async e=>{e.preventDefault();const x=$('text').value;$('text').value='';if(!x.trim())return;$('text').blur();panel();if(!await send(x)){$('text').value=x;panel('talk',true)}});
$('fast').addEventListener('click',e=>{const b=e.target.closest('button');if(!b)return;panel();send(b.textContent,[...$('fast').children].indexOf(b))});
$('text').addEventListener('blur',()=>setTimeout(fit,250));
addEventListener('keydown',e=>{if(e.key==='Escape')panel()});
/* صدا: مستقیم بین گوشی‌ها می‌رود، از سرور ما نمی‌گذرد. فقط کسی که میکروفون را روشن کند صدایش می‌رود؛ دیگران می‌شنوند */
const RTC={iceServers:[{urls:['stun:stun.cloudflare.com:3478','stun:stun.l.google.com:19302']}]};
let mic=null; const peers=[null,null,null], aud=[null,null,null]; const eight=()=>[0,0,0,0,0,0,0,0,0,0,0,0];
const human=p=>{const s=S&&S.seats[srv(p)];return s&&!s.bot};
const gathered=pc=>pc.iceGatheringState==='complete'?0:new Promise(r=>{const f=()=>{if(pc.iceGatheringState==='complete')r()};pc.addEventListener('icegatheringstatechange',f);pc.addEventListener('icecandidate',e=>{if(e.candidate&&/ (srflx|relay) /.test(e.candidate.candidate))setTimeout(r,/ relay /.test(e.candidate.candidate)?120:ICE&&ICE.turn?1500:300)});setTimeout(r,5000)});
function hush(p){const a=aud[p];if(a&&a.srcObject){a.pause();a.srcObject=null}}
/* گوشی‌ها پخش صدا را فقط پس از لمس اجازه می‌دهند: با هر لمس، پخش‌های بندمانده باز می‌شود */
const wake=()=>{try{if(!AC){AC=new (window.AudioContext||window.webkitAudioContext)();RamjiSfx.load(AC)}if(AC.state!=='running')AC.resume().catch(()=>{})}catch(e){} for(const a of aud)if(a&&a.srcObject&&a.paused)a.play().catch(()=>{})};
for(const e of ['touchend','click'])addEventListener(e,()=>wake(),{capture:true,passive:true});
/* ---- راه دوم صدا، از سرور: ۸ کیلوهرتز، ۴ بیت (حدود ۴ کیلوبایت در ثانیه، فقط هنگام حرف زدن) ---- */
const IDX=[-1,-1,-1,-1,2,4,6,8], STEP=[7,8,9,10,11,12,13,14,16,17,19,21,23,25,28,31,34,37,41,45,50,55,60,66,73,80,88,97,107,118,130,143,157,173,190,209,230,253,279,307,337,371,408,449,494,544,598,658,724,796,876,963,1060,1166,1282,1411,1552,1707,1878,2066,2272,2499,2749,3024,3327,3660,4026,4428,4871,5358,5894,6484,7132,7845,8630,9493,10442,11487,12635,13899,15289,16818,18500,20350,22385,24623,27086,29794,32767];
const RATE=8000, PART=2400, lim=(x,a,b)=>x<a?a:x>b?b:x;
function step(st,c){const s=STEP[st.i];let d=s>>3;if(c&4)d+=s;if(c&2)d+=s>>1;if(c&1)d+=s>>2;st.p=lim(st.p+(c&8?-d:d),-32768,32767);st.i=lim(st.i+IDX[c&7],0,88);return st.p}
let packI=30;
function pack(f){const st={p:Math.round(f[0]*32767)|0,i:packI},o=new Uint8Array(4+(f.length>>1));o[0]=st.p&255;o[1]=st.p>>8&255;o[2]=st.i;
  for(let k=0;k<f.length;k++){const x=lim(Math.round(f[k]*32767),-32768,32767),s=STEP[st.i];let d=x-st.p,c=0;if(d<0){c=8;d=-d}if(d>=s){c|=4;d-=s}if(d>=s>>1){c|=2;d-=s>>1}if(d>=s>>2)c|=1;step(st,c);o[4+(k>>1)]|=k&1?c<<4:c}
  packI=st.i;return o}
function unpack(b){const st={p:(b[0]|b[1]<<8)<<16>>16,i:Math.min(b[2],88)},f=new Float32Array((b.length-4)*2);for(let k=0;k<f.length;k++){const y=b[4+(k>>1)];f[k]=step(st,k&1?y>>4:y&15)/32768}return f}
const direct=p=>!!peers[p]&&peers[p].pc.connectionState==='connected';
const needRelay=()=>WATCH||S.mix&&S.sp.length||[1,2].some(p=>human(p)&&S.seats[srv(p)].on&&!direct(p));
let tap=null, sending=0;
function relayOn(){ /* میکروفون -> تکه‌های ۰٫۳ ثانیه‌ای */
  relayOff(); if(!AC||!mic)return; const from=AC.createMediaStreamSource(mic),low=AC.createBiquadFilter(),sp=AC.createScriptProcessor(2048,1,1); low.type='lowpass';low.frequency.value=3400;low.Q.value=.7;
  let buf=new Float32Array(PART),n=0,pos=0,sum=0,cnt=0,quiet=9; const ratio=AC.sampleRate/RATE;
  sp.onaudioprocess=e=>{const x=e.inputBuffer.getChannelData(0); if(!needRelay()){n=0;pos=0;sum=cnt=0;return}
    for(let i=0;i<x.length;i++){sum+=x[i];cnt++;if(++pos>=ratio){pos-=ratio;buf[n++]=sum/cnt;sum=cnt=0;
      if(n===PART){n=0;let r=0;for(const v of buf)r+=v*v;quiet=Math.sqrt(r/PART)>.006?0:quiet+1;if(quiet<3&&sending<5)push(pack(buf))}}}};
  from.connect(low);low.connect(sp);sp.connect(AC.destination);tap=[from,low,sp];
}
function relayOff(){if(tap){tap[2].onaudioprocess=null;tap.forEach(x=>x.disconnect());tap=null}}
async function push(b){sending++;const ac=new AbortController(),z=setTimeout(()=>ac.abort(),4000);try{await fetch('/g/v?c='+src.id,{method:'POST',headers:{authorization:'Bearer '+src.tok,'content-type':'application/octet-stream'},body:b,signal:ac.signal})}catch(e){}finally{clearTimeout(z);sending--}}
const at=eight(), jb=eight().map(()=>.14); let heard=0, last=0, hint=0;
function play1(p,f){ /* به ۲۴ کیلوهرتز، چون بعضی گوشی‌ها ۸ را نمی‌پذیرند */
  if(!AC||AC.state!=='running'){if(Date.now()-hint>15000){hint=Date.now();toast(t('tapHear',nameP(p)))}return} const o=AC.createBuffer(1,f.length*3,RATE*3),d=o.getChannelData(0);for(let i=0;i<f.length;i++){const a=f[i],b=i+1<f.length?f[i+1]:a;d[i*3]=a;d[i*3+1]=a+(b-a)/3;d[i*3+2]=a+(b-a)*2/3}
  const n=AC.currentTime; if(at[p]<n+.01){if(at[p]>n-.6)jb[p]=Math.min(.45,jb[p]+.06);else jb[p]=Math.max(.14,jb[p]-.04);at[p]=n+jb[p]} if(at[p]>n+.9)return; /* عقب‌ماندگی جمع نمی‌شود */ const s=AC.createBufferSource();s.buffer=o;s.connect(AC.destination);s.start(at[p]);at[p]+=o.duration;
}
(async function listen(){for(;;){
  let gap=700; try{
    if(src&&!PEEK&&!src.solo&&!src.near&&S&&(((!WATCH||S.mix)&&THEM().some(p=>{const s=S.seats[srv(p)];return s&&!s.bot&&s.mic&&!direct(p)}))||((WATCH||S.mix)&&(S.sp||[]).some(s=>s.on&&s.n!==WATCH)))){
      if(!mic&&navigator.audioSession)try{navigator.audioSession.type='playback'}catch(e){}
      const ac=new AbortController(),z=setTimeout(()=>ac.abort(),5000); let r; try{r=await fetch('/g/v?c='+src.id+'&a='+last,{cache:'no-store',headers:{authorization:'Bearer '+src.tok},signal:ac.signal});
      if(r.status===200&&/octet/.test(r.headers.get('content-type')||'')){const b=new Uint8Array(await r.arrayBuffer());heard=Date.now();for(let i=0;i+7<=b.length;){const v=new DataView(b.buffer,i,7),len=v.getUint16(5,true),p=b[i+4]>2?b[i+4]:loc(b[i+4]);last=v.getUint32(0,true);if(!direct(p)&&!muted(b[i+4]))play1(p,unpack(b.subarray(i+7,i+7+len)));i+=7+len}}}finally{clearTimeout(z)}
      gap=Date.now()-heard<4000?220:600;
    }
  }catch(e){gap=1500} await new Promise(r=>setTimeout(r,gap));
}})();
/* اتصال مستقیم گوشی به گوشی: از آغاز میز برقرار می‌شود، نه هنگام روشن شدن میکروفون. پس صدا بی‌درنگ می‌رود و خبر هر حرکت هم از همین راه می‌رسد.
   از هر دو نفر، آن که شماره جایش کوچک‌تر است پیشنهاد می‌دهد */
let ICE=null, iceAt=0; const tryAt=[0,0,0], tries=[0,0,0], RETRY=[6000,9000,20000,45000];
async function ice(){if(ICE&&Date.now()-iceAt<3600000)return;try{const r=await api('/g/ice?c='+src.id,{headers:{authorization:'Bearer '+src.tok}});if(r.ok){const v=await r.json();ICE={iceServers:v.l,turn:v.t};iceAt=Date.now()}}catch(e){}}
const cut=p=>{const q=peers[p];if(!q)return;peers[p]=null;q.pc.onconnectionstatechange=q.pc.ontrack=null;q.pc.close();hush(p)};
const keyOf=p=>{const s=S.seats[srv(p)];return !WATCH&&s&&!s.bot&&s.on?s.name+'|'+(s.uid||''):''};
/* همه آدم‌های میز مستقیم وصل‌اند و خبرها را به هم می‌دهند: پرسیدن تند از سرور لازم نیست */
const linked=()=>!WATCH&&!!S&&S.phase!=='lobby'&&!(S.sp&&S.sp.length)&&[1,2].some(p=>keyOf(p))&&[1,2].every(p=>!human(p)||direct(p)&&!!peers[p].dc&&peers[p].dc.readyState==='open');
const nudge=()=>peers.forEach(q=>{if(q&&q.dc&&q.dc.readyState==='open')try{q.dc.send('p')}catch(e){}});
function mesh(){
  if(!src||!src.poke||!S||S.ar&&S.phase==='lobby')return; const n=Date.now();
  for(const p of [1,2]){
    const q=peers[p], k=keyOf(p); if(q&&(q.key!==k||q.bad&&n-q.bad>6000||!direct(p)&&!q.bad&&n-q.at>20000)){if(q.key!==k)tries[p]=0;cut(p);if(q.key!==k)tryAt[p]=0}
    if(!k||peers[p]){if(!k)tryAt[p]=0;continue} const first=!tryAt[p]; if(n<tryAt[p])continue;
    if(first&&S.you>srv(p)){tryAt[p]=n+2500;continue} tryAt[p]=n+RETRY[Math.min(3,tries[p]++)]; if(S.you<srv(p))offer(p); else src.act('sig',{to:srv(p),x:'{"r2":1}',d:0});
  }
}
function peer(p){
  const pc=new RTCPeerConnection(ICE||RTC), q=peers[p]={pc,key:keyOf(p),at:Date.now(),bad:0,tx:null,dc:null,st:null};
  pc.ontrack=e=>{q.st=new MediaStream([e.track]);hear1(p)};
  pc.onconnectionstatechange=()=>{if(peers[p]!==q)return;const c=pc.connectionState;if(c==='connected'){tries[p]=0;q.bad=0;at[p]=0}else if(c==='failed'){cut(p);mesh()}else if(c==='disconnected')q.bad=Date.now()};
  return q;
}
const chan=(q,dc)=>{q.dc=dc;dc.onmessage=e=>{if(e.data==='p'&&src&&src.poke)src.poke()}};
const feed=q=>q.tx.sender.replaceTrack(mic?mic.getAudioTracks()[0]:null).catch(()=>{});
const thin=x=>x.replace('useinbandfec=1','useinbandfec=1;usedtx=1'); /* هنگام سکوت تقریباً هیچ نمی‌فرستد */
const slim=q=>{try{const o=q.tx.sender.getParameters();if(o.encodings&&o.encodings[0]){o.encodings[0].maxBitrate=24000;q.tx.sender.setParameters(o).catch(()=>{})}}catch(e){}};
async function offer(p){
  await ice(); if(peers[p]||!keyOf(p))return; const q=peer(p),pc=q.pc;
  try{chan(q,pc.createDataChannel('g'));q.tx=pc.addTransceiver('audio',{direction:'sendrecv'});feed(q);await pc.setLocalDescription(await pc.createOffer());await gathered(pc);if(peers[p]===q)src.act('sig',{to:srv(p),x:JSON.stringify({o2:pc.localDescription.sdp}),d:0},3)}catch(e){console.warn('voice',e&&e.name);if(peers[p]===q)cut(p)}
}
async function signal(p,x){
  if(!src.poke||WATCH||p>2)return; let q;
  try{
    const m=JSON.parse(x);
    if(m.r2){q=peers[p];if(S.you<srv(p)&&!(q&&!direct(p)&&Date.now()-q.at<4000)){cut(p);tryAt[p]=Date.now()+RETRY[0];await offer(p)}return}
    if(m.a2){q=peers[p];if(q&&q.pc.signalingState==='have-local-offer'){await q.pc.setRemoteDescription({type:'answer',sdp:thin(m.a2)});slim(q)}return}
    if(!m.o2||S.you<srv(p))return; await ice(); if(!keyOf(p))return; cut(p); q=peer(p); const pc=q.pc; tryAt[p]=Date.now()+15000;
    pc.ondatachannel=e=>chan(q,e.channel); await pc.setRemoteDescription({type:'offer',sdp:thin(m.o2)}); q.tx=pc.getTransceivers()[0]; q.tx.direction='sendrecv'; feed(q);
    await pc.setLocalDescription(await pc.createAnswer()); await gathered(pc); if(peers[p]!==q)return; slim(q); src.act('sig',{to:srv(p),x:JSON.stringify({a2:pc.localDescription.sdp}),d:1},3);
  }catch(e){console.warn('voice',e&&e.name);if(q&&peers[p]===q)cut(p)}
}
/* پخش فقط وقتی میکروفون طرف روشن است، تا موسیقی خود گوشی بی‌جا قطع نشود */
function hear1(p){
  const q=peers[p],s=S&&S.seats[srv(p)]; if(!q||!q.st||!s||!s.mic)return hush(p); const a=aud[p]||(aud[p]=new Audio()); a.muted=muted(srv(p)); if(a.srcObject===q.st)return;
  if(!mic&&navigator.audioSession)try{navigator.audioSession.type='playback'}catch(e){} a.autoplay=true; a.srcObject=q.st; a.play().catch(e=>{if(e.name==='NotAllowedError'&&Date.now()-hint>15000){hint=Date.now();toast(t('tapHear',nameP(p)))}});
}
setInterval(()=>{if(!document.hidden)mesh()},1000);
addEventListener('online',()=>{tries.fill(0);tryAt.fill(0)});
function micOff(quiet){if(!mic)return;mic.getTracks().forEach(x=>x.stop());mic=null;peers.forEach(q=>q&&q.tx&&feed(q));relayOff();$('mic').classList.remove('on');$('mic').setAttribute('aria-pressed','false');if(!quiet){src.act('mic',{on:0},3);toast(t('micOff'))}}
let asking=false;
$('mic').addEventListener('click',async()=>{
  if(asking)return; if(mic)return micOff(); if(WATCH&&!(mySp()||{}).mic)return askMic(); asking=true; wake(); if(navigator.audioSession)try{navigator.audioSession.type='play-and-record'}catch(e){}
  try{mic=await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:true,noiseSuppression:true,autoGainControl:true}})}catch(e){toast(t('micNo'));return}finally{asking=false}
  mic.getAudioTracks().forEach(x=>x.onended=()=>{if(mic)micOff()}); /* زنگ تلفن میکروفون را می‌گیرد: دکمه راست بگوید */
  mic.getAudioTracks()[0].onended=()=>micOff(); $('mic').classList.add('on'); $('mic').setAttribute('aria-pressed','true'); toast(t('micOn')); relayOn(); peers.forEach((q,p)=>{if(q&&q.tx)feed(q);if(p&&!direct(p)){cut(p);tries[p]=tryAt[p]=0}}); await src.act('mic',{on:1},3); mesh();
});

/* ---------- لیدر و تماشاچی ---------- */
const boss=()=>S&&!src.solo&&!src.near&&!WATCH&&S.lead===S.you, mySp=()=>S&&WATCH?(S.sp||[]).find(s=>s.n===WATCH):null;
const MUTES=new Set(Array.isArray(LS.get('ramji-mutes'))?LS.get('ramji-mutes'):[]), whoAt=i=>S&&(i>2?(S.sp||[]).find(s=>s.n===i):S.seats[i]), muteKey=s=>s.uid||'g:'+s.name;
const muted=i=>{const s=whoAt(i);return !!s&&!s.bot&&(MUTES.has(muteKey(s))||!!s.uid&&!!ACC.u&&(ACC.u.blk||[]).some(b=>b.id===s.uid))};
/* بی‌صدا کردن فقط در همین گوشی است و کسی از آن خبر نمی‌شود */
function mute(i){const s=whoAt(i);if(!s)return;const k=muteKey(s);if(!MUTES.delete(k))MUTES.add(k);LS.set('ramji-mutes',[...MUTES].slice(-200));[1,2].forEach(p=>{if(aud[p])aud[p].muted=muted(srv(p))})}
const EYE='<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2.500 12S6 5.500 12 5.500 21.500 12 21.500 12 18 18.500 12 18.500 2.500 12 2.500 12z"/><circle cx="12" cy="12" r="3"/><path class="no" d="M4 4l16 16"/></svg>';
{const b=document.createElement('button');b.id='eye';b.hidden=true;b.dataset.a='seatT';b.innerHTML=EYE+'<b></b>';$('open').after(b);b.addEventListener('click',()=>panel('room',$('room').hidden))}
const swRow=(k,h,p)=>`<button class="swr" role="switch" data-set="${k}" aria-checked="${!!S[k]}"><span><b>${t(h)}</b><small>${t(p)}</small></span><u></u></button>`;
const freeS=()=>S.seats.some((s,i)=>s&&s.bot&&!s.name&&!(S.sp||[]).some(x=>x.to===i));
function table2(){
  if(!S||$('room').hidden)return; const l=S.sp||[], b=boss(), m=mySp(), free=freeS();
  const L=S.lead>=0&&S.seats[S.lead];
  html($('roomb'),(L?`<div class="ldr"><i>${CROWN}</i><span>${t('leader')}: <b>${R.cleanName(L.name)}</b></span></div>`:'')+(b?swRow('open','openW','openP')+swRow('mix','mixW','mixP'):'')+
    `<h3>${l.length?t('crowdT',l.length):t('noW')}</h3>`+l.map(s=>{const n=R.cleanName(s.name),mine=s.n===WATCH;return `<div class="wr"><div>${face(s.look,s.pic)}<span><b>${mine?t('you',n):n}</b>${s.to!==undefined?`<small>${t('nextSit')}</small>`:''}</span>${s.on?`<i class="mk">${MICI}</i>`:''}</div>${mine?'':`<p>${b?(s.to!==undefined?`<button data-w="unseat" data-n="${s.n}">${t('seatOff')}</button>`:`<button data-w="seat" data-n="${s.n}"${free?'':' disabled'}>${t(free?'seatHim':'seatNo')}</button>`)+`<button data-w="mic" data-n="${s.n}" data-on="${s.mic?0:1}">${t(s.mic?'micN':'micY')}</button>`:''}${ACC.u&&s.uid&&s.uid!==ACC.u.id?`<button data-w="rep" data-n="${s.n}">${t('repB')}</button>`:''}<button data-w="mute" data-n="${s.n}">${muted(s.n)?t('unmuteB',n):t('muteB',n)}</button>${b?`<button class="red" data-w="kick" data-n="${s.n}">${t('kickB')}</button>`:''}</p>`}</div>`}).join('')+
    (m?`<div class="wa">${m.to===undefined?`<button class="ink" data-w="req" data-x="seat"${free?'':' disabled'}>${t(free?'askSeat':'askF')}</button>`:''}${m.mic?'':`<button data-w="req" data-x="mic">${t('askMic')}</button>`}<button class="red" data-w="leave">${t('outW')}</button></div>`:''));
}
const setT=async k=>{const x=await src.act('set',{[k]:S[k]?0:1},2);if(x==='net')(document.body.classList.contains('play')?toast:note)(t('netE'))};
$('lopt').addEventListener('click',e=>{const b=e.target.closest('[data-set]');if(b)setT(b.dataset.set)});
async function ask1(x){const e=await src.act('req',{x},2);toast(t(!e?'askS':e==='wait'?'askW':e==='full'?'askF':e==='net'?'netE':'askS'))}
let micAt=0; const askMic=()=>{if(Date.now()-micAt<6000){micAt=0;return ask1('mic')}micAt=Date.now();toast(t('micAsk'))};
$('roomb').addEventListener('click',async e=>{
  const b=e.target.closest('button'); if(!b)return; const d=b.dataset, n=+d.n; if(d.set)return setT(d.set);
  if(d.w==='mute'){mute(n);return table2()} if(d.w==='rep'){const s=whoAt(n);return s&&openRep(s.uid,s.name,src.id)} if(d.w==='leave')return leave(); if(d.w==='req'){panel();return ask1(d.x)}
  b.disabled=true; const x=d.w==='mic'?await src.act('smic',{n,on:+d.on},2):d.w==='kick'?await src.act('kick',{n},2):await src.act('seat',d.w==='seat'?{n}:{n,off:1},2); if(x)toast(t(x==='net'?'netE':'seatNo')); $('roomb')._h='';table2();
});
/* کارت پرسش: درخواست تماشاچی برای لیدر، یا پیشنهاد لیدری */
let card1=''; const cardUi=()=>{
  let q=null; if(S&&!src.solo&&!src.near){const live=a=>now()-a<R.ASK, g=S.give; if(g&&g.to===S.you&&!WATCH&&live(g.at))q={k:'g'+g.at,s:S.seats[S.lead],x:'giveQ',yes:()=>src.act('take',{y:1},2),no:()=>src.act('take',{y:0},2)};
    else if(boss()){const s=(S.sp||[]).find(s=>s.q&&live(s.q.at)&&!DONE.has(s.n+'.'+s.q.at));if(s)q={k:s.n+'.'+s.q.at,s,x:s.q.x==='mic'?'qMic':'qSeat',yes:()=>src.act('ans',{n:s.n,y:1},2),no:()=>src.act('ans',{n:s.n,y:0},2)}}
    if(q&&DONE.has(q.k))q=null}
  const k=q?q.k+lang:''; if(k===card1)return; card1=k; $('reqc').hidden=!q; if(!q)return; sfx('request');
  $('reqc').innerHTML=`${face(q.s.look,q.s.pic)}<p>${t(q.x,R.cleanName(q.s.name))}</p><button class="ink">${t('yesB')}</button><button>${t('noB')}</button>`; const [y,n]=$('reqc').querySelectorAll('button');
  const end=async f=>{DONE.add(q.k);cardUi();const e=await f();if(e)toast(t(e==='net'?'netE':e==='full'?'seatNo':'netE'))}; y.onclick=()=>end(q.yes); n.onclick=()=>end(q.no);
}; const DONE=new Set(); setInterval(()=>{if(S&&!document.hidden)cardUi()},1000);
/* خبر آمدن و رفتن تماشاچی، لیدر نو، اجازه صدا */
function circle(old){
  if(src.solo||src.near||!S.sp)return; const l=S.sp, e=$('eye'), m=mySp();
  e.hidden=!(boss()||WATCH||l.length)||S.phase==='lobby'; e.classList.toggle('shut',!S.open&&!l.length); e.querySelector('b').textContent=l.length?fa(l.length):'';
  $('mic').classList.toggle('lk',!!WATCH&&!(m&&m.mic)); document.body.classList.toggle('watch',!!WATCH);
  if(m&&!m.mic&&mic)micOff(true);
  if(old&&old.sp&&S.phase!=='lobby'){
    const a=l.find(s=>s.n!==WATCH&&!old.sp.some(o=>o.n===s.n&&o.name===s.name)), g=old.sp.find(s=>s.n!==WATCH&&!l.some(o=>o.n===s.n)&&!S.seats.some(x=>x&&x.name===s.name));
    const was=m&&old.sp.find(s=>s.n===WATCH);
    if(old.lead!==S.lead&&S.lead>=0)toast(boss()?t('leadMe'):t('leadIs',R.cleanName(S.seats[S.lead].name))); else if(was&&was.mic!==m.mic)toast(t(m.mic?'micOk':'micOffd')); else if(m&&m.to!==undefined&&was&&was.to===undefined)toast(t('sitSoon')); else if(a)toast(t('come',R.cleanName(a.name))); else if(g)toast(t('goneW',R.cleanName(g.name)));
  }else if(!old&&m&&m.to!==undefined)setTimeout(()=>toast(t('sitSoon')),1500);
  table2(); cardUi(); if(!$('card').hidden)befriend();
}

/* ---------- حساب، عکس، دوستان، دعوت ---------- */
if(/[?&]fb=1\b/.test(location.search)){LS.set('ramji-fb',1);history.replaceState(null,'',location.pathname)} const FBT=!!LS.get('ramji-fb');
let ACC=LS.get('ramji-acc')||{p:['google'],u:null}, sureDel=0; if(!Array.isArray(ACC.p)||!ACC.p.length)ACC={p:['google'],u:ACC.u||null}; /* دکمه گوگل منتظر جواب سرور نمی‌ماند */
const LOGO={google:'<svg viewBox="0 0 48 48" aria-hidden="true"><path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"/><path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"/><path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"/><path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"/></svg>',
facebook:'<svg viewBox="0 0 24 24" aria-hidden="true"><path fill="#fff" d="M24 12.073c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.99 4.388 10.954 10.125 11.854v-8.385H7.078v-3.47h3.047V9.43c0-3.007 1.792-4.669 4.533-4.669 1.312 0 2.686.235 2.686.235v2.953H15.83c-1.491 0-1.956.925-1.956 1.874v2.25h3.328l-.532 3.47h-2.796v8.385C19.612 23.027 24 18.062 24 12.073z"/></svg>'};
document.querySelectorAll('[data-in] i').forEach(e=>e.innerHTML=LOGO[e.parentNode.dataset.in]);
/* ---------- ورود، منو، میز انتظار ---------- */
cards.forEach((c,i)=>put(c,CX,CY,{ms:0,z:20+i}));
let noteT=0; const note=x=>{$('note').textContent=x;$('note').hidden=false;clearTimeout(noteT);noteT=setTimeout(()=>$('note').hidden=true,5500)};
const PAGES=['login','menu','friends','acct','level','gifts','quest','hist','blk','panel','reps','cloud','learn','prof','lobby','arena','find','bet'], TABS=['menu','friends','acct'], UP={level:'acct',gifts:'acct',quest:'menu',hist:'acct',blk:'acct',panel:'acct',reps:'acct',cloud:'acct',learn:'menu',prof:'friends',arena:'menu',bet:'menu'};
const html=(e,h)=>{if(e._h!==h){e._h=h;e.innerHTML=h}};
let page='', deep=false;
/* دکمه بازگشت گوشی: از صفحه‌های داخلی به منو برمی‌گردد، نه بیرون از برنامه */
const screen=id=>{page=id;for(const x of PAGES)$(x).hidden=x!==id;$('nav').hidden=!TABS.includes(id);$('nav').querySelectorAll('button').forEach(b=>b.dataset.go===id?b.setAttribute('aria-current','page'):b.removeAttribute('aria-current'));$('home').scrollTop=0;$('note').hidden=true;
  if(!deep&&['friends','acct','level','gifts','quest','hist','blk','panel','reps','cloud','learn','prof','arena','bet'].includes(id)){deep=true;history.pushState(1,'')}};
addEventListener('popstate',()=>{if(!$('fhelp').hidden){$('fhelp').hidden=true;history.pushState(1,'');return} deep=false;if(TABS.includes(page)||UP[page])go(UP[page]||'menu')});
let from='menu';
const IC={bars:'<path d="M4 20h16M7 16v-5M12 16V5M17 16V9"/>',cloud:'<path d="M7 18.500a4.500 4.500 0 0 1-.500-8.970A6 6 0 0 1 18 10.500a4 4 0 0 1-.500 8zM12 16v-5M9.800 12.800L12 10.600l2.200 2.200"/>',chair:'<path d="M7 11V6.500A2.500 2.500 0 0 1 9.500 4h5A2.500 2.500 0 0 1 17 6.500V11M5 11.500a1.800 1.800 0 0 1 1.800 1.800V15h10.400v-1.700a1.800 1.800 0 1 1 1.800 1.700V18H5v-3a1.800 1.800 0 0 1 0-3.500zM7 18v2.500M17 18v2.500"/>',bell:'<path d="M6 16.500V11a6 6 0 0 1 12 0v5.500l1.500 1.500h-15zM10 20.500a2.200 2.200 0 0 0 4 0"/>',clock:'<circle cx="12" cy="12" r="8.500"/><path d="M12 7.500V12l3 2"/>',book:'<path d="M12 6.500C9.500 4.500 6.500 4.500 4 5v13.500c2.500-.5 5.500-.5 8 1.500 2.500-2 5.500-2 8-1.500V5c-2.500-.5-5.500-.5-8 1.500zM12 6.500V20"/>',stop:'<circle cx="12" cy="12" r="8.500"/><path d="M6 6l12 12"/>',flag:'<path d="M6 21V4M6 5c4-2.500 7 2 12 0v9c-5 2-8-2.500-12 0"/>',cards:'<rect x="4" y="5" width="10" height="15" rx="2" transform="rotate(-8 9 12)"/><path d="M14 5l4.500 1a2 2 0 0 1 1.500 2.400l-2.300 9.800a2 2 0 0 1-2.400 1.500l-1.300-.3"/>',two:'<circle cx="9" cy="8" r="3.500"/><path d="M2.500 20a6.500 6.500 0 0 1 13 0M16 4.800a3.500 3.500 0 0 1 0 6.400M18 14.200a6.500 6.500 0 0 1 3.500 5.800"/>',me:'<circle cx="12" cy="8" r="4"/><path d="M4.500 20.500a7.500 7.500 0 0 1 15 0"/>',link:'<path d="M10 14a4 4 0 0 0 5.700 0l3-3A4 4 0 0 0 13 5.300l-1 1M14 10a4 4 0 0 0-5.700 0l-3 3a4 4 0 0 0 5.700 5.700l1-1"/>',find:'<circle cx="11" cy="11" r="6.500"/><path d="M16 16l4.500 4.500"/>',pen:'<path d="M4 20l1-4L16.500 4.500a2 2 0 0 1 3 3L8 19z"/>',copy:'<rect x="8.500" y="8.500" width="11.500" height="11.500" rx="2.500"/><path d="M15.500 8.500V6A2.500 2.500 0 0 0 13 3.500H6.500A2.500 2.500 0 0 0 4 6v6.500A2.500 2.500 0 0 0 6.500 15h2"/>',gift:'<rect x="4" y="10.500" width="16" height="10" rx="1.500"/><path d="M3 7.500h18v3H3zM12 7.500v13M12 7.500C9 7.500 7 6 7.500 4.300S11 3 12 7.500c1-4.500 4-4.900 4.500-3.200S15 7.500 12 7.500z"/>',down:'<path d="M6 9.500l6 6 6-6"/>',fwd:'<path d="M9.500 5.500l6.500 6.500-6.500 6.500"/>',globe:'<circle cx="12" cy="12" r="8.500"/><path d="M3.500 12h17M12 3.500c5 5 5 12 0 17M12 3.500c-5 5-5 12 0 17"/>',snd:'<path d="M4 9.500v5h3.500L12 18.500v-13L7.500 9.500zM15.500 9a4.200 4.200 0 0 1 0 6M18 6.500a7.800 7.800 0 0 1 0 11"/>',down2:'<path d="M12 4v11M7.500 11l4.500 4.500 4.500-4.500M4.500 20h15"/>',plus:'<path d="M12 5v14M5 12h14"/>',lock:'<rect x="5" y="10.500" width="14" height="9.500" rx="2.500"/><path d="M8 10.500V8a4 4 0 0 1 8 0v2.500"/>',ok:'<path d="M5 12.500l4.500 4.500L19 7.500"/>',x:'<path d="M6.500 6.500l11 11M17.500 6.500l-11 11"/>'};
const ico=k=>`<svg viewBox="0 0 24 24" aria-hidden="true">${IC[k]}</svg>`;
document.querySelectorAll('[data-i]').forEach(e=>e.innerHTML=e.dataset.i==='goog'?LOGO.google:ico(e.dataset.i));
document.querySelectorAll('.lang2').forEach(e=>e.innerHTML='<button type="button" data-l="en" lang="en">English</button><button type="button" data-l="fa" lang="fa">فارسی</button>');
/* میز و پشت کارت بازی: همانی که خود شخص پوشیده */
/* طرح نو نخست در گوشی آماده می‌شود، سپس یک‌باره جای طرح پیشین می‌نشیند؛ میز و چوکی هیچ‌گاه گم نمی‌شود */
const RDY=new Map(); function pic0(u){let p=RDY.get(u);if(p){RDY.delete(u);RDY.set(u,p);return p} const i=new Image();i.src=u; p=(i.decode?i.decode():new Promise((o,x)=>{i.onload=o;i.onerror=x})).then(()=>i,()=>{RDY.delete(u);return null}); RDY.set(u,p); if(RDY.size>36)RDY.delete(RDY.keys().next().value); return p}
const swap1=(e,u)=>{if(e.dataset.w===u)return;e.dataset.w=u;if(!e.getAttribute('src')){e.src=u;return}pic0(u).then(()=>{if(e.dataset.w===u)e.src=u})};
let DR='', drN=0;
async function dress(){
  const u=S&&src&&!src.solo&&S.tb?{tb:S.tb,bk:S.bk}:ACC.u&&{tb:my('tb'),bk:my('bk')}, a=`/i/tall${u?u.tb:1}.webp`, b=`/i/back${u?u.bk:1}.webp`; if(DR===a+b)return; DR=a+b;
  const n=++drN, r=document.documentElement.style, f=$('felt'); let l;
  for(let i=0;;i++){l=await Promise.all([pic0(a),pic0(b)]);if(n!==drN)return;if(l.every(Boolean))break;if(i>5){DR='';return}await new Promise(r=>setTimeout(r,1000*(i+1)));if(n!==drN)return}
  const old=f.querySelectorAll('img'), top=l[0].cloneNode(); top.alt=''; f.append(top); if(!calm&&document.body.classList.contains('play'))top.animate([{opacity:0},{opacity:1}],{duration:320,easing:'ease-out'});
  r.setProperty('--back',`url(${b})`); setTimeout(()=>{r.setProperty('--felt',`url(${a})`);old.forEach(x=>x.remove());setTimeout(()=>top.remove(),900)},360);
}
/* طرح همه کسانی که سر میزند از پیش آماده می‌شود: اگر لیدری به هر کدام برسد، میزش حاضر است */
let WK=''; function warm(){const l=S.seats.filter(s=>s&&!s.bot).flatMap(s=>[s.tb&&`/i/tall${s.tb}.webp`,s.bk&&`/i/back${s.bk}.webp`,s.tb&&`/i/table${s.tb}.webp`,s.ch&&`/i/chair${s.ch}.webp`,s.fr&&`/i/frame${s.fr}.webp`]).filter(Boolean),k=l.join();if(k===WK)return;WK=k;l.forEach(pic0)}
/* همه طرح‌ها یک بار در گوشی دانلود می‌شود و می‌ماند */
const ARTS=[...Array.from({length:14},(_,i)=>'ava'+(i+1)),...['chair','frame','tall','back','table'].flatMap(k=>Array.from({length:12},(_,i)=>k+(i+1))),...[1,2,3,4,5,6].map(i=>'hand'+i),'coin','lead',...[1,2,3,4,5,6,7,8].flatMap(i=>['talla'+i,'tablea'+i])].map(x=>`/i/${x}.webp`); if(!APP)ARTS.unshift('/i/snd-a4.flac','/i/snd-b3.mp3');
let artN=-1, artOn=false; const artUi=()=>{const e=$('arts');if(e)e.textContent=artN<0?'':artN<ARTS.length?t('artsN',artN,ARTS.length):t('artsOk')};
async function fillArt(){
  if(APP&&!NAT||artOn||!window.caches||artN===ARTS.length)return; artOn=true;
  try{
    const c=await caches.open('ramji-art-1'), has=new Set((await c.keys()).map(r=>new URL(r.url).pathname)), miss=ARTS.filter(u=>!has.has(u)); artN=ARTS.length-miss.length; artUi();
    await Promise.all([0,1,2].map(async()=>{while(miss.length){const u=miss.shift(),r=await fetch(u,{priority:'low'});if(!r.ok||!/^(image|audio)/.test(r.headers.get('content-type')||''))throw 0;await c.put(u,r);artN++;artUi()}}));
  }catch(e){} artOn=false; if(artN!==ARTS.length)setTimeout(fillArt,30000);
}
if(!APP||NAT)setTimeout(fillArt,NAT?6000:2500); addEventListener('online',()=>fillArt());
const myLv=()=>ACC.u?R.level(ACC.u.pts||0):1, my=k=>ACC.u&&ACC.u[k]||1, myFace=(f=my('fr'))=>face(me?me.look:0,ACC.u&&ACC.u.pic,ACC.u?f:0);
const inPage=()=>!$('home').hidden&&!$('home').classList.contains('bye');
function menu(){if(APP){screen('acct');return paint()} $('backs').hidden=!src; if(!me)return screen('login'); screen('menu'); paint()}
function go(id){
  if(FULL&&(id==='menu'||id==='friends'))return toApp(id);
  if(APP&&!APPPAGES.includes(id))id='acct';
  if(NAT&&id==='acct'){screen('acct');return toApp('acct')}
  if(['gifts','quest','learn'].includes(id)&&TABS.includes(page)){from=page;UP.gifts=UP.quest=UP.learn=page;document.querySelectorAll('#gifts .bk,#quest .bk,#learn .bk').forEach(b=>b.dataset.back=page)}
  if(!me)return screen('login'); if(!['menu','acct','learn','arena','bet'].includes(id)&&!ACC.u)id='menu'; if(id==='menu')return menu();
  if(id==='acct'){$('aform').hidden=true;$('faceb').hidden=true;$('pick').setAttribute('aria-expanded','false')} if(id==='friends'){$('fres').innerHTML='';$('fpid').value=''}
  screen(id); paint(); if(id==='arena'||id==='bet'){const g=LS.get(goalK());ag=g===50||g===100?g:id==='bet'?100:50;id==='bet'?betUi():arena();look()} if(id==='gifts')gifts(); if(id==='learn'){lst=0;learn()} if(id==='hist')hist(); if(id==='blk')blk(); if(id==='panel'){pn.q='';pn.f='all';pn.p=0;pn.r=null;$('pnq').value='';admin()} if(id==='reps')reps(); if(id==='cloud'){dvs=0;cloud();look()} if(id==='quest'){quest();look()} if(TABS.includes(id))look(); if(id==='friends')fhFirst();
}
let toCloud=0, toPanel=0; const RET={in:'aIn',login:'aErr',nologin:'aNo',dok:'dOk',dno:'dNo',dwho:'dWho'}, PN={google:'Google',facebook:'Facebook'};
let fl=(location.pathname.match(/^\/f\/([\w-]{12})$/)||[])[1]||LS.get('ramji-fl')||''; LS.del('ramji-fl');
/* ---------- رهنمای تصویری دوست شدن: برای هر حساب یک بار خودش باز می‌شود، و همیشه با دکمه بالای صفحه دوستان ---------- */
let fhi=0;
const fhTap='<span class="tap"><svg viewBox="0 0 24 24" width="34" height="34"><path fill="#f8f4ed" stroke="#04161c" stroke-width="1.4" stroke-linejoin="round" d="M9 11V4.5a1.75 1.75 0 0 1 3.5 0V10l5.1 1c1.3.3 2.1 1.5 1.9 2.8l-.8 5.4a3 3 0 0 1-3 2.6h-4.2a3 3 0 0 1-2.4-1.2L4.6 15.300a1.700 1.700 0 0 1 2.5-2.3L9 14.800z"/></svg></span>';
const fhNext='<i class="fhd">↓</i>', fhWho=k=>`<small class="fhw1">${t(k)}</small>`, fhFr=(look,name,tail)=>`<div class="fhrow"><span class="fp">${face(look,'')}</span><b>${name}</b>${tail}</div>`;
const FHPIC=[
  ()=>`${fhWho('fhMe')}<span class="pill gold fhm">${ico('link')}${t('fLink')}${fhTap}</span>${fhNext}${fhWho('fhThem')}<div class="fhchat"><span>${t('aLinkX')}</span><bdi dir="ltr">${location.host}/f/…</bdi>${fhTap}</div>`,
  ()=>`${fhWho('fhThem')}<div class="fhid"><small>${t('fMine')}</small><bdi dir="ltr">1234 5678</bdi>${ico('copy')}</div>${fhNext}${fhWho('fhMe')}<div class="fhfind">${ico('find')}<bdi dir="ltr">1234 5678</bdi><span class="pill">${t('aFindB')}</span></div>${fhFr(3,t('fhName'),`<span class="pill gold fhm">${t('aAddB')}${fhTap}</span>`)}`,
  ()=>`<div class="fhtable"><span class="fp">${face(1,'')}</span><span class="fp on">${face(3,'')}${fhTap}</span><span class="fp">${face(5,'')}</span></div>${fhNext}<div class="fhcard"><span class="fp">${face(3,'')}</span><b>${t('fhName')}</b><span class="pill gold fhm">${t('aAdd',t('fhName'))}${fhTap}</span></div>`,
  ()=>`${fhWho('fhTop')}${fhFr(3,t('fhName'),`<span class="rd1 yes fhm">${ico('ok')}${fhTap}</span><span class="rd1">${ico('x')}</span>`)}${fhNext}<div class="fhok">${ico('ok')}<b>${t('fhDone')}</b></div>`];
function fhShow(){
  const s=t('fhS')[fhi], n=FHPIC.length; $('fhn').textContent=t('fhN',fhi+1,n); $('fhh').textContent=s[0]; html($('fhpic'),FHPIC[fhi]()); html($('fhs'),s.slice(1).map(x=>`<li>${x}</li>`).join(''));
  $('fhp').textContent=t('pnPrev'); $('fhp').disabled=!fhi; $('fhq').textContent=t(fhi<n-1?'pnNext':'fhEnd'); $('fhelp').scrollTop=0;
}
function fhOpen(){fhi=0;$('fhelp').hidden=false;fhShow();$('fhh').focus({preventScroll:true})}
function fhClose(){$('fhelp').hidden=true}
function fhFirst(){const id=ACC.u&&ACC.u.id, l=Array.isArray(LS.get('ramji-fhelp'))?LS.get('ramji-fhelp'):[];if(!id||l.includes(id))return;LS.set('ramji-fhelp',[...l,id].slice(-20));fhOpen()}
$('fhow').addEventListener('click',fhOpen); $('fhx').addEventListener('click',fhClose);
$('fhp').addEventListener('click',()=>{if(fhi){fhi--;fhShow()}}); $('fhq').addEventListener('click',()=>{if(fhi<FHPIC.length-1){fhi++;fhShow()}else fhClose()});
addEventListener('keydown',e=>{if(e.key==='Escape'&&!$('fhelp').hidden)fhClose()});
const onDot=x=>`<i class="dot${x.on?' on':''}"></i>`, row=(x,sub,btn)=>`<div class="fr"><span class="fp">${face(x.look,x.pic)}${x.plain?'':onDot(x)}</span><div><b>${R.cleanName(x.name)}</b><small>${sub}</small></div>${btn}</div>`;
const status=x=>t(x.on===2?'aTable':x.on?'aOn':'aOff');
function got(v){
  if(APP&&appReady&&!v.u)toApp('signout');
  const was=ACC.u, x=v.h||[]; ACC={p:[...(v.p||[]),...(FBT?x:[])],u:v.u||null}; LS.set('ramji-acc',ACC); const u=ACC.u;
  if(u){
    if(!me||!me.g||me.name!==u.name||me.look!==u.look){me={name:u.name,look:u.look,g:1};LS.set('ramji-me',me)}
    if(was&&was.id===u.id){
      const ids=l=>new Set(l.map(x=>x.id)), q=ids(was.reqs), f=ids(was.friends), i=new Set(was.inv.map(x=>x.id+x.c)), tell=x=>src&&document.body.classList.contains('play')?toast(x):note(x);
      const a=u.reqs.find(x=>!q.has(x.id)), b=u.friends.find(x=>!f.has(x.id)), c=u.inv.find(x=>!i.has(x.id+x.c)); if(c&&!(src&&src.id===c.c))tell(t('aInvT',R.cleanName(c.name)));else if(a)tell(t('aReqT',R.cleanName(a.name)));else if(b)tell(t('aNow',R.cleanName(b.name)));
    }
  }
  else if(me&&(me.g||was)){me=null;LS.del('ramji-me');if(!src)screen('login')} /* حساب بسته شده: باز صفحه ورود */
  if(u&&u.raw)letter(u.raw); NEAR.thumb();
  paint(); if(!$('lobby').hidden&&S)lobbyFriends(); if(!$('card').hidden)befriend();
}
/* گوگل برای کسی که عکس ندارد دایره یک‌رنگ با حرف سفید می‌فرستد: همان بار اول شناخته و آواتار به جایش گذاشته می‌شود */
async function letter(id){
  if(LS.get('ramji-letter')===id)return; LS.set('ramji-letter',id);
  try{
    const m=new Image();m.src='/g/p/'+id;await m.decode();const n=48,c=document.createElement('canvas');c.width=c.height=n;const g=c.getContext('2d');g.drawImage(m,0,0,n,n);const d=g.getImageData(0,0,n,n).data;
    const at=i=>[d[i*4],d[i*4+1],d[i*4+2]],far=(a,b)=>Math.hypot(a[0]-b[0],a[1]-b[1],a[2]-b[2]),k=at(n*4+4),w=far(k,[255,255,255]); if(w<60)return;
    if([n*5-5,n*(n-4)+4,n*(n-3)-5].some(i=>far(at(i),k)>26))return; let bg=0,white=0,odd=0;
    for(let i=0;i<n*n;i++){const p=at(i),q=Math.max(0,Math.min(1,((p[0]-k[0])*(255-k[0])+(p[1]-k[1])*(255-k[1])+(p[2]-k[2])*(255-k[2]))/(w*w)));if(far(p,k.map(v=>v+(255-v)*q))>34)odd++;else if(q<.12)bg++;else if(q>.88)white++}
    const a=n*n; if(bg/a>.55&&white/a>.015&&odd/a<.03)await acc('flat',{x:id});
  }catch(e){LS.del('ramji-letter')}
}
async function look(){try{const r=await api('/g/me');if(r.ok)got(await r.json());return ''}catch(e){return e.message}}
/* فهرست‌هایی که در اپ بی‌انترنت هم باز می‌شود: آخرین پاسخ سرور می‌ماند */
const kept1=(k,o)=>NAT&&['hist','reports','panel'].includes(k)&&!(o&&(o.q||o.p||o.i!==undefined||o.f&&o.f!=='all'))?'ramji-sv-'+k+(o&&o.tab||''):'', saved1=(k,o)=>{const x=kept1(k,o),v=x&&LS.get(x);return v&&ACC.u&&v.u===ACC.u.id?v.r:null};
async function acc(k,o){try{const r=await api('/g/acc',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({k,...o})}),v=await r.json();if(r.status===401){got({p:ACC.p,u:null});if(!src)menu();return 'login'}if(!r.ok){(src?toast:note)(t(v.e==='slow'?'slow':v.e==='pic'?'aBad':'netE'));return 'err'}const old=ACC.u;if(old&&v.u){old.friends=v.u.friends;old.reqs=v.u.reqs}got(v);const x=kept1(k,o);if(x&&v.r&&ACC.u)LS.set(x,{u:ACC.u.id,r:v.r});return v.r||''}catch(e){const s=saved1(k,o);if(s)return s;(src?toast:note)(t('netE'));return 'err'}}
const asked=r=>{const k={none:'aNone',already:'aAlready',friends:'aNow1',asked:'aSent',slow:'slow'}[r];if(k)(src?toast:note)(t(k))};
/* انتخاب آواتار: برای مهمان و برای حساب */
function looks(){const on=ACC.u&&ACC.u.pic?-1:me?me.look:-1,h=Array.from({length:R.LOOKS},(_,i)=>`<button type="button" data-look="${i}" aria-pressed="${i===on}" aria-label="${t('aLook',i+1)}">${face(i)}</button>`).join('');document.querySelectorAll('.looks').forEach(e=>{if(e._h!==h){e._h=h;e.innerHTML=h}})}
/* جستجوی دوست با ID */
const pidOf=x=>x.replace(/[۰-۹]/g,d=>'۰۱۲۳۴۵۶۷۸۹'.indexOf(d)).replace(/[٠-٩]/g,d=>'٠١٢٣٤٥٦٧٨٩'.indexOf(d)).replace(/\D/g,''), nice=p=>p.slice(0,4)+' '+p.slice(4);
$('ffind').addEventListener('submit',async e=>{
  e.preventDefault(); const x=pidOf($('fpid').value); $('fres').innerHTML=''; if(x.length!==8)return note(t('aBadId')); $('fpid').blur();
  const r=await acc('find',{x}); if(r==='none'){$('fres').innerHTML=`<p class="nof">${t('aNoOne')}</p>`;return} if(!r||!r.pid)return;
  const b={self:'',friend:`<button class="pill" disabled>${t('aFr')}</button>`,sent:`<button class="pill" disabled>${t('aSent2b')}</button>`,asked:`<button class="pill gold" data-add="${r.pid}">${t('aYes')}</button>`,new:`<button class="pill gold" data-add="${r.pid}">${t('aAddB')}</button>`}[r.rel];
  $('fres').innerHTML=row({id:r.pid,look:r.look,name:r.name,pic:r.pic,plain:1},r.rel==='self'?t('aSelf'):`<bdi dir="ltr">${nice(r.pid)}</bdi>`,b);
});
$('aid').addEventListener('click',async()=>{try{await navigator.clipboard.writeText(ACC.u.pid);note(t('aIdOk'))}catch(e){getSelection().selectAllChildren($('aid').querySelector('bdi'))}});
/* همه جاهایی که به حساب بسته است */
const badge=(f,lv)=>f.replace(/<\/span>$/,`<u>${fa(lv)}</u></span>`), pid=l=>new Set(l);
let picks=[]; /* دوستانی که پیش از باز کردن میز برگزیده شده‌اند */
function paint(){
  dress();
  document.querySelectorAll('#login [data-in]').forEach(b=>b.hidden=!ACC.p.includes(b.dataset.in));
  const u=ACC.u, lv=myLv(), who=me?R.cleanName(me.name):''; if(!me)return;
  $('home').classList.toggle('guest',!u); document.querySelectorAll('.mytb').forEach(e=>swap1(e,`/i/table${u?my('tb'):1}.webp`));
  /* بازی */
  const on=!!kept(); $('solo').querySelector('b').textContent=t(u?on?'pcGo':'pcB':'solo'); $('solo').querySelector('span').textContent=t(on?'soloGo':'soloP'); $('near').querySelector('b').textContent=t('nrB'); $('near').querySelector('span').textContent=t('nrP');
  html($('myface'),(u?badge(myFace(),lv):myFace())+'<b></b>'); $('myface').lastChild.textContent=who;
  const near=u?u.friends.filter(x=>x.on):[]; picks=picks.filter(id=>near.some(x=>x.id===id));
  [0,1].forEach(k=>{const x=near.find(f=>f.id===picks[k]);html($('p'+(k+1)),x?`<button data-pickf="${x.id}">${face(x.look,x.pic,x.fr)}</button><span></span>`:`<button class="plus" data-seat="1" aria-label="${t('seatE')}">${ico('plus')}</button><span></span>`);$('p'+(k+1)).lastChild.textContent=x?R.cleanName(x.name):t('seatE')});
  $('create').firstChild.textContent=t(picks.length?'newN':'newT'); $('create').lastChild.textContent=t('newP');
  $('onl').hidden=!near.length; html($('onlr'),near.map(x=>`<button data-pickf="${x.id}" aria-pressed="${picks.includes(x.id)}"><span class="fp">${face(x.look,x.pic)}<i class="dot on"></i></span>${R.cleanName(x.name)}</button>`).join(''));
  html($('invs'),(u?u.inv.map(x=>row(x,t('aInv'),`<button class="pill gold" data-join="${x.c}" data-f="${x.id}">${t('aJoin')}</button>`)).join(''):''));
  {const q=u&&u.q,m=$('mis');const fresh=!LS.get('ramji-learn')&&(!u||!u.gm)&&!pcs().gm; m.hidden=!q&&!fresh||!!(u&&u.dn===0&&!fresh); m.dataset.go=fresh?'learn':'quest'; if(fresh)html(m,`<i>${ico('book')}</i><b>${t('learnS')}</b><i>${ico('fwd')}</i>`); else if(q){const n=q.d.filter(x=>x.n>=x.of).length;html(m,`<i>${ico('flag')}</i><b>${t('misL',n,q.d.length)}</b><span class="pips">${q.d.map(x=>`<u class="${x.n>=x.of?'on':''}"></u>`).join('')}</span><i>${ico('fwd')}</i>`)}}
  {const d=u&&u.dn===0,b=$('dly');b.hidden=!d;if(d)html(b,`<img class="ci" src="/i/coin.webp" alt=""><b>${t('dlyT',money(R.DAILY))}</b><span class="pill gold">${t('dlyB')}</span>`)}
  fitTop(); const nb=$('nav').querySelector('b'); nb.hidden=!(u&&u.reqs.length); if(u)nb.textContent=fa(u.reqs.length);
  /* من */
  html($('aface'),myFace()); $('aname').textContent=who; $('atitle').textContent=u?t('TIT')[my('ti')-1]:''; html($('pickf'),myFace(0)); looks();
  $('ggo').hidden=!!u||!ACC.p.includes('google'); $('aid').hidden=!u||!u.pid; if(u&&u.pid)$('aid').querySelector('bdi').textContent=nice(u.pid);
  for(const k of ['lvl','toG','apick','adel'])$(k).hidden=!u; $('grow').hidden=!u||!u.nets.includes('google'); $('aback').hidden=!u||!u.acc||!(u.own||!u.pic);
  $('aout').textContent=t(u?'aOut':'gOut'); document.querySelectorAll('#csz button').forEach(b=>b.setAttribute('aria-pressed',String(!!+b.dataset.z===BIG))); $('msnd').setAttribute('aria-checked',String(!quiet0)); $('srow').hidden=!u; $('shw').setAttribute('aria-checked',String(!!(u&&u.shw)));
  document.querySelectorAll('[data-l]').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.l===lang)));
  document.querySelectorAll('.cn').forEach(e=>{e.hidden=!u;if(u)html(e,COINP+`<b>${money(u.coin||0)}</b>`)}); $('purse').hidden=!u; if(u)$('pcoin').textContent=t('coins',u.coin||0);
  $('lhist').hidden=$('lblk').hidden=!u; $('lreps').hidden=$('lpanel').hidden=!(u&&u.all); $('lcloud').hidden=!(u&&u.dv); if(u&&u.dv)$('lcloud').querySelector('em').textContent=u.dv.on?u.dv.err?'!':'✓':''; if(u){$('lblk').querySelector('em').textContent=(u.blk||[]).length?fa(u.blk.length):'';$('lreps').querySelector('em').textContent=u.rn?fa(u.rn):''} $('prow').hidden=!u||!u.vk; $('psw').setAttribute('aria-checked',String(pushed())); $('pstrip').hidden=!u||!u.vk||!canPush||pushed()||Notification.permission!=='default'||!u.friends.length;
  if(!u){html($('aconn'),'');return}
  html($('lvl'),`<img src="/i/hand${lv}.webp" alt=""><span><span><b>${t('lvN',lv)}${lang==='fa'?'، ':', '}${t('LVN')[lv-1]}</b><em>${t('pt',u.pts)}</em></span><span class="bar"><u style="width:${barOf(u.pts)}%"></u></span></span>`);
  html($('aconn'),ACC.p.filter(x=>!u.nets.includes(x)).map(x=>`<button class="b1 ${x==='facebook'?'fbk':'white'}" data-in="${x}"><i>${LOGO[x]}</i><span>${t('aConn',PN[x])}</span></button>`).join(''));
  /* دوستان */
  html($('areqs'),u.reqs.map(x=>row(x,t('aReq'),`<button class="rd1 yes" data-yes="${x.id}" aria-label="${t('aYes')}">${ico('ok')}</button><button class="rd1" data-no="${x.id}" aria-label="${t('aNoB')}">${ico('x')}</button>`)).join(''));
  const off=u.friends.filter(x=>!x.on);
  html($('afr'),(near.length?`<h2>${t('onH')}</h2><div class="fg">`+near.map(x=>`<div class="fc"><button data-prof="${x.id}">${badge(face(x.look,x.pic,x.fr),x.lv)}<span><b>${R.cleanName(x.name)}</b><small class="${x.on===2?'at':''}">${status(x)}</small></span></button>${x.w?`<button class="pill gold" data-watch="${x.id}">${t('watch')}</button>`:`<button class="pill" data-call="${x.id}">${t('aInvite')}</button>`}</div>`).join('')+'</div>':'')+(off.length?`<h2 class="off">${t('offH')}</h2><div class="fo">`+off.map(x=>`<button data-prof="${x.id}">${face(x.look,x.pic)}${R.cleanName(x.name)}</button>`).join('')+'</div>':'')||`<p class="nof">${t('aEmpty')}</p>`);
  $('alinkt').textContent=location.host+'/f/'+u.link;
  if(page==='arena')arena(); if(page==='bet'&&document.activeElement.id!=='btn')betUi(); if(page==='level')level(); if(page==='prof')prof(); if(page==='quest')quest(); if(page==='blk')blk(); if(page==='cloud')cloud();
}
/* ---------- لیول ---------- */
const barOf=p=>{const l=R.level(p),a=R.LV[l-1],b=R.LV[l];return b?Math.max(2,Math.round((p-a)/(b-a)*100)):100};
const nums=(l)=>l.map(([n,k])=>`<div><b>${n}</b><span>${t(k)}</span></div>`).join(''), pct=(w,g)=>lang==='fa'?fa(g?Math.round(w/g*100):0)+'٪':(g?Math.round(w/g*100):0)+'%', pcs=()=>({n:0,gm:0,wn:0,...LS.get('ramji-pc')});
let lvt='tLv', wk=1;
function level(){
  const u=ACC.u; if(!u)return; const lv=myLv(), L1=t('LVN');
  html($('lvtop'),`<img src="/i/hand${lv}.webp" alt=""><h1>${t('lvN',lv)}${lang==='fa'?'، ':', '}${L1[lv-1]}</h1><span class="bar"><u style="width:${barOf(u.pts)}%"></u></span><p><span>${t('pt',u.pts)}</span><span>${lv<6?t('toGo',R.LV[lv]-u.pts,L1[lv]):t('topLv')}</span></p>`);
  html($('lvtab'),['tLv','tFr','tPc'].map(k=>`<button data-lt="${k}" aria-pressed="${k===lvt}">${t(k)}</button>`).join('')); const pc=pcs();
  if(lvt==='tLv')html($('lvb'),L1.map((x,i)=>`<div class="lv ${i+1===lv?'me':i<lv?'ok':'lk'}"><b>${fa(i+1)}</b><img class="h" src="/i/hand${i+1}.webp" alt=""><span>${x}${i+1>lv?`<small>${t('lvFrom',R.LV[i])}</small>`:''}</span>${i+1===lv?`<em>${t('here')}</em>`:`<i>${ico(i<lv?'ok':'lock')}</i>`}</div>`).join(''));
  else if(lvt==='tFr'){const P=x=>wk?x.wp||0:x.pts,l=[...u.friends,{id:u.id,name:u.name,look:u.look,pic:u.pic,fr:my('fr'),lv,pts:u.pts,wp:u.wp}].sort((a,b)=>P(b)-P(a)||b.pts-a.pts);html($('lvb'),`<div class="wkr"><div class="seg">${[1,0].map(k=>`<button data-wk="${k}" aria-pressed="${wk===k}">${t(k?'frW':'frA')}</button>`).join('')}</div>${wk?`<small>${t('weekP')}</small>`:''}</div>`+l.map((x,i)=>`<div class="lv${x.id===u.id?' me':''}"><b>${fa(i+1)}</b>${face(x.look,x.pic,x.fr)}<span>${R.cleanName(x.name)}<small>${L1[x.lv-1]}</small></span><u>${fa(P(x))}</u></div>`).join('')+(l.length<2?`<p class="nof">${t('noFrB')}</p>`:''))}
  else html($('lvb'),`<div class="pcb"><i class="bots"><img src="/i/ava13.webp" alt=""><img src="/i/ava14.webp" alt=""></i><b>${fa(pc.n)}</b><span>${t('pcPt')}</span><p>${t('pcWhy')}</p></div>`);
  html($('lvn'),lvt==='tPc'?nums([[fa(pc.gm),'nG'],[fa(pc.wn),'nW'],[pct(pc.wn,pc.gm),'nP']]):nums([[fa(u.gm),'nG'],[fa(u.wn),'nW'],[pct(u.wn,u.gm),'nP'],[fa(u.hm),'nH']]));
}
/* ---------- جایزه‌ها ---------- */
let gk='fr', gs={}; const mineOf=(k,i)=>((ACC.u&&ACC.u.has)||[]).find(o=>o.k===k&&o.x===i), can=i=>ACC.u&&(ACC.u.all||i<=myLv()||i>=R.FIRST&&!!mineOf(gk,i));
const span=ms=>t('dH',Math.floor(ms/R.DAY),Math.floor(ms%R.DAY/36e5)), nameD=i=>i>=R.FIRST?t('SPN')[i-R.FIRST]:t('LVN')[i-1], picD=(k,i)=>k==='fr'?face(me.look,ACC.u&&ACC.u.pic,i):`<img class="${{ch:'h',tb:'t',bk:'cb'}[k]}" src="/i/${{ch:'chair',tb:'table',bk:'back'}[k]}${i}.webp" alt="">`;
let gsp=0, sureB='', sureT=0; const unsure=()=>{sureB='';clearTimeout(sureT)};
function gifts(keep){
  const u=ACC.u; if(!u)return; if(!keep)gs={fr:my('fr'),ch:my('ch'),tb:my('tb'),bk:my('bk'),ti:my('ti')}; if(!keep)gsp=my(gk)>=R.FIRST?1:0; const lv=myLv(), G=t('gT');
  swap1($('gtb'),`/i/table${gs.tb}.webp`); document.querySelectorAll('.gb').forEach(e=>swap1(e,`/i/back${gs.bk}.webp`)); html($('gface'),myFace(gs.fr)+'<span></span><small></small>'); if(gk==='ch')html($('gface'),`<span class="sitc"><img src="/i/chair${gs.ch}.webp" alt="">${face(me.look,u.pic)}</span><span></span><small></small>`); $('gface').children[1].textContent=u.name; $('gface').children[2].textContent=t('TIT')[gs.ti-1];
  html($('gtab'),Object.keys(G).map(k=>`<button data-gk="${k}" aria-pressed="${k===gk}">${G[k]}</button>`).join(''));
  $('gsec').hidden=gk==='ti'; html($('gsec'),[0,1].map(k=>`<button data-gsp="${k}" aria-pressed="${gsp===k}">${t(k?'secS':'secL')}</button>`).join(''));
  html($('gl'),[1,2,3,4,5,6].map(i=>gk!=='ti'&&gsp?i+R.FIRST-1:i).map(i=>{const lk=!can(i),on=my(gk)===i,sp=i>=R.FIRST,o=sp&&mineOf(gk,i);return `<button data-g="${i}" class="${lk&&!sp?'lk':on?'on':''}" aria-pressed="${gs[gk]===i}"><span class="pv1">${gk==='ti'?t('TIT')[i-1]:picD(gk,i)}</span><span>${lk&&!sp?`<i>${ico('lock')}</i>`:on?`<i>${ico('ok')}</i>`:''}${nameD(i)}</span>${sp?`<small>${o?o.t?t('left',span(o.t)):t('mineS'):COINP+money(R.PRICE[gk])}</small>`:''}</button>`}).join(''));
  const x=gs[gk], o=mineOf(gk,x), c=u.coin||0, sell=x>=R.FIRST&&!(o&&!o.t)&&!u.all, p=R.PRICE[gk], r=sell&&R.rent(gk), B=(e,k,n,l)=>{e.hidden=!sell;if(!sell)return;e.disabled=c<n;html(e,sureB===k?`<b>${t('sureBuy')}</b>`:`<b>${l}</b><span>${COINP}${money(n)}</span>`)};
  $('guse').hidden=sell&&(!can(x)||my(gk)===x); $('guse').disabled=!can(x)||my(gk)===x; $('guse').textContent=!can(x)?t('lockT',x):t(my(gk)===x?'used':'use');
  B($('gfor'),'gfor',p,t('forever')); B($('grent'),'grent',r,t('days',R.RENT)); $('gsay').textContent=o?o.t?t('rentS',span(o.t)):'':sell&&c<r?t('poor',r-c):sell&&c<p?t('poor',p-c)+(lang==='fa'?'، برای همیشه':' to keep it forever'):'';
}
for(const k of ['gfor','grent'])$(k).addEventListener('click',async()=>{
  if(sureB!==k){unsure();sureB=k;sureT=setTimeout(()=>{unsure();gifts(true)},5000);return gifts(true)}
  unsure(); $('gfor').disabled=$('grent').disabled=true; const r=await acc('buy',{w:gk,x:gs[gk],d:k==='grent'?R.RENT:0,c:ACC.u.coin||0}); if(r==='bought'){sfx('buy');note(t('bought'))}else if(r==='stale')note(t('stale')); gifts(true);
});
/* ---------- میدان‌های سکه ---------- */
Object.assign(T.en,{arT:'Coin arenas',arP:'Play with coins and win coins',arH:'Arenas',arN:['Classic','Turquoise','Emerald','Royal','Black Gold','Prestige','Diamond','Emperor'],arM:['Red carpet and walnut','Turquoise tile and gold','Emerald and silver','Lapis, gold and ruby','Black stone, gold sun and turquoise','White marble, ruby and gold','Diamond and platinum','Gold, velvet and every jewel'],
 toP:n=>`To ${n} points`,arS:n=>n===50?'Short, 15 level points':'Full, 30 level points',arE:'Entry',arF:'First place gets',arNote:'Second place gets the entry back, third gets nothing. If you leave during the game, your coins are lost.',arLog:'Coin games need a Google account. Your account starts with 1,000 coins.',
 arNm:n=>`${n} arena`,arL:n=>`Looking for players… ${n}`,arL0:'Looking for players…',arAll:'Everyone is here. The game is starting.',arI:(g,n)=>`To ${g} points, entry ${n} coins`,arPc:'If no one comes in time, the computer takes the empty seats.',arNoPc:'Only real players here. If three do not gather, your coins come back.',arX:'Cancel and take the coins back',arQ:'Empty seat',arQ2:'Searching',arR:'Ready',
 none:'Three players did not gather. Your coins are back.',moved:'You started a search somewhere else.',backC:'Your coins are back.',busy:'You have coins on another table. Finish that game or leave that table first.',busy1:'All tables are full now. Please try again later.',needC:n=>`You do not have enough coins. ${n} more needed.`,poor1:'You do not have enough coins.',reT:'Your unfinished coin game has been opened.',login1:'This table is played with coins. Sign in with Google first.',
 dlyT:n=>`Today’s gift: ${n} coins`,dlyB:'Take it',dlyOk:'100 coins are yours. The next gift comes in 24 hours.',btH:'Table with friends',btL:'Game length',btC:'Coins',bt0:'Without stake',bt1:'With stake',btW:n=>`Gift from us: first ${n[0]}, second ${n[1]} coins. At most 1,000 coins a day.`,btA:'How many coins does each player put in? Type the amount.',bt2:'Second place takes back',btMk:'Make the table',btG:'Playing for coins needs a Google account.',btR:(a,b)=>`Between ${a} and ${b} coins`,
 lbS:(g,n)=>`To ${g} points, each player puts in ${n} coins`,lbF:g=>`To ${g} points, without stake`,lbY:n=>`I accept, ${n} coins`,lbOk:'You accepted. If you leave before the start, your coins come back.',lbA:'Accepted',lbN:'Not yet',agC:n=>`Play again, entry ${n}`,wPl:['You came first','You came second','You came third'],wGone:'Left',wSc:(a,b)=>`${a} points${b?`, ${b} level points`:''}`,wPcs:'Against computers only: coins, but no level points.',quitB:'If you leave, your coins are lost.',awayB:n=>`${n} lost the connection. They have 2 minutes to return.`,to50:'To 50',
 refP:'A new friend signs in through your link and finishes 3 online games: you get 2,000 coins and they get 500. Up to 5 friends a day.',pnX:'Many coins from the same person (7 days)',pnXl:(a,b,c,n)=>`${a} won ${n} coins from ${b} in ${c} games`,minus1:'Less',plus1:'More'});
Object.assign(T.fa,{arT:'میدان‌های سکه',arP:'با سکه بازی کنید و سکه ببرید',arH:'میدان‌ها',arN:['کلاسیک','فیروزه','زمرد','رویال','بلک گلد','پرستیژ','دایموند','امپراتور'],arM:['قالین سرخ و چوب چهارمغز','کاشی فیروزه‌ای و طلا','زمرد و نقره','لاجورد، طلا و لعل','سنگ سیاه، آفتاب طلا و فیروزه','مرمر سفید، یاقوت و طلا','الماس و پلاتین','طلا، مخمل و همه جواهرات'],
 toP:n=>`${fa(n)} امتیازی`,arS:n=>n===50?'بازی کوتاه، ۱۵ پوینت':'بازی کامل، ۳۰ پوینت',arE:'ورودی',arF:'نفر اول می‌گیرد',arNote:'نفر دوم ورودی خود را پس می‌گیرد و نفر سوم چیزی نمی‌گیرد. اگر در میان بازی بیرون شوید، سکه شما برنمی‌گردد.',arLog:'بازی با سکه حساب گوگل می‌خواهد. حساب شما با ۱٬۰۰۰ سکه آغاز می‌شود.',
 arNm:n=>`میدان ${n}`,arL:n=>`در جستجوی بازیکن… ${n}`,arL0:'در جستجوی بازیکن…',arAll:'همه رسیدند. بازی آغاز می‌شود.',arI:(g,n)=>`${g} امتیازی، ورودی ${n} سکه`,arPc:'اگر تا پایان زمان کسی نیاید، کمپیوتر جای خالی را می‌گیرد.',arNoPc:'اینجا فقط بازیکن واقعی می‌نشیند. اگر سه نفر جمع نشود، سکه شما برمی‌گردد.',arX:'لغو و پس گرفتن سکه',arQ:'جای خالی',arQ2:'در جستجو',arR:'آماده',
 none:'سه بازیکن جمع نشد. سکه شما برگشت.',moved:'جستجو را در جای دیگر آغاز کردید.',backC:'سکه شما برگشت.',busy:'سکه شما روی میز دیگری است. نخست آن بازی را تمام کنید یا از آن میز بیرون شوید.',busy1:'اکنون همه میزها پر است. کمی بعد دوباره کوشش کنید.',needC:n=>`سکه شما کافی نیست. ${n} سکه دیگر لازم است.`,poor1:'سکه شما کافی نیست.',reT:'بازی سکه‌ای ناتمام شما باز شد.',login1:'این میز با سکه بازی می‌شود. نخست با گوگل وارد شوید.',
 dlyT:n=>`جایزه امروز: ${n} سکه`,dlyB:'بگیرید',dlyOk:'۱۰۰ سکه از شما شد. جایزه بعدی ۲۴ ساعت بعد است.',btH:'میز با دوستان',btL:'طول بازی',btC:'سکه',bt0:'بدون شرط',bt1:'با شرط',btW:n=>`جایزه از طرف ما: نفر اول ${n[0]} و نفر دوم ${n[1]} سکه. در روز تا ۱٬۰۰۰ سکه.`,btA:'هر نفر چند سکه بگذارد؟ خودتان بنویسید.',bt2:'نفر دوم پس می‌گیرد',btMk:'ساختن میز',btG:'بازی با سکه حساب گوگل می‌خواهد.',btR:(a,b)=>`از ${a} تا ${b} سکه`,
 lbS:(g,n)=>`${g} امتیازی، هر نفر ${n} سکه می‌گذارد`,lbF:g=>`${g} امتیازی، بدون شرط`,lbY:n=>`قبول می‌کنم، ${n} سکه`,lbOk:'قبول کردید. اگر پیش از آغاز بیرون شوید، سکه شما برمی‌گردد.',lbA:'قبول کرد',lbN:'هنوز نه',agC:n=>`بازی دوباره، ورودی ${n}`,wPl:['شما اول شدید','شما دوم شدید','شما سوم شدید'],wGone:'بیرون شد',wSc:(a,b)=>`${a} امتیاز${b?`، ${b} پوینت`:''}`,wPcs:'همه حریفان کمپیوتر بودند: سکه می‌گیرید، ولی پوینت نه.',quitB:'اگر بیرون شوید، سکه شما برنمی‌گردد.',awayB:n=>`اتصال ${n} قطع شد. تا ۲ دقیقه فرصت دارد برگردد.`,to50:'تا ۵۰',
 refP:'دوست نوی که با لینک شما وارد شود و ۳ بازی آنلاین را تمام کند: ۲٬۰۰۰ سکه برای شما و ۵۰۰ سکه برای او. در روز تا ۵ دوست.',pnX:'سکه زیاد از یک نفر (۷ روز)',pnXl:(a,b,c,n)=>`${a} در ${fa(c)} بازی ${n} سکه از ${b} برده است`,minus1:'کمتر',plus1:'بیشتر'});
const COINS=n=>COINP+`<b>${money(n)}</b>`, PCS=n=>`${money(n)} ${COINP}`; let ag=50; const goalK=()=>page==='bet'?'ramji-goalf':'ramji-goal';
const goals=k=>`<div class="seg wide gsz">${[50,100].map(g=>`<button type="button" data-ag="${g}" aria-pressed="${g===ag}"><span>${t('toP',g)}</span>${k?`<small>${t('arS',g)}</small>`:''}</button>`).join('')}</div>`;
function arena(){
  const u=ACC.u, c=u?u.coin||0:0;
  html($('arb'),(u?`<span class="cn2">${COINS(c)}</span>`:`<p class="nof">${t('arLog')}</p><button class="b1 white" data-in="google"><i>${LOGO.google}</i><span>${t('lG')}</span></button>`)+goals(1)+R.ARENA.map(a=>`<button class="ar${u&&a.e>c?' no':''}" data-ar="${a.n}"><span class="tx"><b>${t('arN')[a.n-1]}</b><small>${t('arM')[a.n-1]}</small><span class="pr"><span>${t('arE')}<b>${PCS(a.e)}</b></span><span>${t('arF')}<b>${PCS(a.e*2)}</b></span></span></span><span class="im"><img src="/i/tablea${a.n}.webp" alt="" loading="lazy"></span></button>`).join('')+`<p class="nof">${t('arNote')}</p>`);
}
$('arb').addEventListener('click',e=>{const b=e.target.closest('[data-ar]');if(!b)return;const a=R.ARENA[b.dataset.ar-1],u=ACC.u;if(!u)return note(t('arLog'));if((u.coin||0)<a.e)return note(t('needC',money(a.e-(u.coin||0))));enter('/g/arena',{a:a.n,goal:ag}).then(()=>{if(src&&!src.solo)sfx('bet')})});
document.addEventListener('click',e=>{const b=e.target.closest&&e.target.closest('[data-ag]');if(!b)return;ag=+b.dataset.ag;LS.set(goalK(),ag);if(page==='arena')arena();if(page==='bet')betUi()});
/* جستجو: همان میز، پیش از آغاز. ساعت از سرور است */
function find(){
  if(!S||!S.ar)return; const n=S.ar-1, all3=S.seats.every(Boolean), l=Math.max(0,Math.ceil((S.till-now())/1000)); swap1($('fdt'),`/i/tablea${S.ar}.webp`); $('fdh').textContent=t('arNm',t('arN')[n]);
  html($('fdb'),`<h2 role="status">${all3?t('arAll'):l?t('arL',l>59?`<bdi dir="ltr">${fa(Math.floor(l/60))}:${fa(String(l%60).padStart(2,'0'))}</bdi>`:fa(l)):t('arL0')}</h2><p>${t('arI',fa(S.goal),money(S.bet))}</p><div class="se">${[0,1,2].map(p=>{const s=S.seats[srv(p)];return s?`<div>${framed(s)}<b>${p?R.cleanName(nameOf(s)):t('meN')}</b><small>${t('arR')}</small></div>`:`<div><i class="q">?</i><b>${t('arQ')}</b><small>${t('arQ2')}</small></div>`}).join('')}</div><p>${t(R.ARENA[n].pc?'arPc':'arNoPc')}</p>`);
  $('fdx').hidden=all3&&!!S.startAt&&S.startAt-now()<700;
}
setInterval(()=>{if(page==='find'&&!$('find').hidden)find()},500);
$('fdx').addEventListener('click',async()=>{$('fdx').disabled=true;LS.set('ramji-say','backC');LS.set('ramji-to','arena');sfx('refund');await leave()});
/* ساختن میز دوستان: طول بازی و شرط */
let bon=0, bn=LS.get('ramji-bet'); if(!Number.isInteger(bn)||bn<R.BET[0]||bn>R.BET[1])bn=100;
const num1=x=>+String(x).replace(/[۰-۹]/g,d=>d.charCodeAt(0)-1776).replace(/[٠-٩]/g,d=>d.charCodeAt(0)-1632).replace(/\D/g,'')||0;
function betUi(){
  const u=ACC.u; if(!u)bon=0; const P=R.COIN[ag].map(money);
  html($('btb'),(u?`<span class="cn2">${COINS(u.coin||0)}</span>`:'')+`<section class="bx2"><h2>${t('btL')}</h2>${goals(1)}</section><section class="bx2"><h2>${t('btC')}</h2><div class="seg wide">${[0,1].map(k=>`<button type="button" data-bon="${k}" aria-pressed="${bon===k}"${k&&!u?' disabled':''}>${t('bt'+k)}</button>`).join('')}</div>${bon?`<p>${t('btA')}</p><div class="in2"><button type="button" data-bs="-1" aria-label="${t('minus1')}">−</button><label>${COINP}<input id="btn" inputmode="numeric" autocomplete="off" maxlength="12" aria-label="${t('btA')}"></label><button type="button" data-bs="1" aria-label="${t('plus1')}">+</button></div><div class="ro"><span>${t('arF')}</span><b id="bt1st"></b></div><div class="ro"><span>${t('bt2')}</span><b id="bt2nd"></b></div>`:`<p>${u?t('btW',P):t('btG')}</p>`}</section>`);
  if(bon){$('btn').value=money(bn);betN()} else $('mk').disabled=false;
}
function betN(){const ok=bn>=R.BET[0]&&bn<=R.BET[1]&&bn<=(ACC.u.coin||0);html($('bt1st'),PCS(bn*2));html($('bt2nd'),PCS(bn));$('mk').disabled=!ok}
$('btb').addEventListener('click',e=>{const a=e.target.closest('[data-bon]'),b=e.target.closest('[data-bs]');if(a){bon=+a.dataset.bon;return betUi()}if(b){const s=bn>=20000?5000:bn>=2000?500:50;bn=Math.min(R.BET[1],Math.max(R.BET[0],+b.dataset.bs>0?(Math.floor(bn/s)+1)*s:(Math.ceil(bn/s)-1)*s));$('btn').value=money(bn);betN();betSay()}});
$('btb').addEventListener('input',e=>{if(e.target.id!=='btn')return;bn=num1(e.target.value);e.target.value=bn?money(bn):'';betN()}); $('btb').addEventListener('change',e=>{if(e.target.id==='btn')betSay()});
const betSay=()=>{if(bn<R.BET[0]||bn>R.BET[1])note(t('btR',money(R.BET[0]),money(R.BET[1])));else if(bn>(ACC.u.coin||0))note(t('needC',money(bn-(ACC.u.coin||0))))};
$('mk').addEventListener('click',()=>{if(bon)LS.set('ramji-bet',bn);make1()});
$('dly').addEventListener('click',async()=>{const b=$('dly');if(b.disabled)return;b.disabled=true;const r=await acc('daily');b.disabled=false;if(r==='got'){sfx('gift');note(t('dlyOk'))}});
/* بازی دوباره در همان میدان: ورودی تازه، جستجوی تازه */
async function rearena(){LS.set('ramji-ar',{a:S.ar,goal:S.goal});await leave()}
/* پایان بازی سکه‌ای: هر کس چند سکه گرفت */
function winBet(){
  const P=mapped(S.pay||[null,null,null]), m=P[0], ord=[0,1,2].sort((a,b)=>(P[b]?P[b].z:-1)-(P[a]?P[a].z:-1)||total[b]-total[a]); swap1($('wtb'),S.ar?`/i/tablea${S.ar}.webp`:`/i/table${S.tb||1}.webp`);
  if(m)$('wh').textContent=t('wPl')[m.pl];
  html($('wbet'),(m?`<p class="big"><bdi dir="ltr">${m.z?'+':''}${money(m.z||0)}</bdi>${COINP}</p>`:'')+`<div class="bx2">${ord.map(p=>{const s=CAM(p),x=P[p];return `<div class="ro">${face(s.look,s.pic).replace('class="av','class="av sq')}<span>${p||WATCH?NAMES[p]:t('meN')}<small>${t('wSc',fa(total[p]),x&&x.n?fa(x.n):'')}</small></span><b>${x?money(x.z):''}</b></div>`}).join('')}</div>`+(m&&m.one?`<p class="nof">${t('wPcs')}</p>`:''));
}
/* ---------- ماموریت‌ها و چالش‌ها ---------- */
function quest(){
  const u=ACC.u, q=u&&u.q; if(!q)return; const G=t('gT'), bar=x=>`<span class="bar"><u style="width:${Math.round(x.n/x.of*100)}%"></u></span>`, frac=x=>`<em>${x.n>=x.of?`<i>${ico('ok')}</i>`:`${fa(x.n)} / ${fa(x.of)}`}</em>`;
  html($('qtop'),`<img src="/i/coin.webp" alt=""><h1>${money(u.coin)}</h1><span class="bar"><u style="width:${Math.min(100,u.day/R.CAP*100)}%"></u></span><p>${t('capS',u.day,R.CAP)}</p>`);
  const head=(k,e)=>`<div class="hh"><h2>${t(k)}</h2>${e?`<small>${t('ends',span(e))}</small>`:''}</div>`, big=(x,s)=>`<div class="qc${x.n>=x.of?' ok':''}"><span class="qp">${picD(x.w,x.x)}</span><div><b>${s}</b><small>${t('forD',G[x.w],nameD(x.x),x.d)}</small>${bar(x)}</div>${frac(x)}</div>`;
  html($('qb'),head('today',q.ed)+q.d.map(x=>`<div class="qc${x.n>=x.of?' ok':''}"><span class="qn">${COINP}<b>${fa(x.c)}</b></span><div><b>${t('q'+x.k,x.of)}</b>${bar(x)}</div>${frac(x)}</div>`).join('')+head('tS')+big(q.s,t('qst',q.s.of))+head('tW',q.ew)+q.w.map(x=>big(x,t('q'+x.k,x.of))).join('')+head('tM',q.em)+q.m.map(x=>big(x,t('q'+x.k,x.of))).join('')+`<p class="nof">${t('howC')}</p><button class="b1 gold" data-go="gifts">${t('shop')}</button>`);
}
$('guse').addEventListener('click',async()=>{const w=gk,x=gs[gk];$('guse').disabled=true;if(!await acc('wear',{w,x}))sfx('wear');gifts(true)});
/* ---------- صفحه دوست ---------- */
let pf='', un=0;
function prof(){
  const x=ACC.u&&ACC.u.friends.find(f=>f.id===pf); if(!x)return go('friends'); swap1($('ptb'),`/i/table${x.lv}.webp`);
  html($('pbody'),`<div class="ptop">${badge(face(x.look,x.pic,x.fr),x.lv)}<h1>${R.cleanName(x.name)}</h1><span><em>${t('TIT')[x.ti-1]}</em><small>${status(x)}</small></span></div><div class="box"><img src="/i/hand${x.lv}.webp" alt=""><div><small>${t('lvN',x.lv)}</small><b>${t('LVN')[x.lv-1]}</b><small>${t('pt',x.pts)}</small></div></div><div class="nums">${nums([[fa(x.gm),'nG'],[fa(x.wn),'nW'],[pct(x.wn,x.gm),'nP'],[fa(x.hm),'nH']])}</div><div class="pend">${x.w?`<button class="b1 gold" data-watch="${x.id}">${t('watch')}</button>`:''}<button class="b1 ${x.w?'teal':'gold'}" data-call="${x.id}">${t('inv1')}</button><button class="b1 line" data-un="${x.id}">${t('un1')}</button><button class="b1 line" data-rep="${x.id}">${t('repB')}</button></div>`);
}
/* ---------- تاریخچه ---------- */
let games=null;
async function hist(){
  const show=()=>{const l=games; html($('histb'),l&&!l.length?`<p class="nof">${t('noHist')}</p>`:(l||[]).map(g=>{const D=x=>R.dayOf(x),d=new Date(g.at),pl=R.place(g.t),nm=s=>s.b?t('bot',s.b):s.x?t('goneN'):R.cleanName(s.name),ord=[0,1,2].sort((a,b)=>g.t[b]-g.t[a]),mi=g.l.findIndex(s=>s.me),me1=g.l[mi]||{};
    return `<details class="hg${pl[mi]?'':' won'}"><summary><p><b>${t('dAgo',D(Date.now())-D(g.at))}، ${fa(String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0'))}</b><small>${t('rounds',g.g.length)}</small><span>${me1.c?COINP+money(me1.c):''}</span></p>${ord.map(i=>`<div class="hr${i===mi?' me':''}"><u>${fa(pl[i]+1)}</u>${g.l[i].b?pic1(g.l[i].b===2?14:13):face(g.l[i].look,g.l[i].pic)}<b>${nm(g.l[i])}</b><em>${fa(g.t[i])}</em></div>`).join('')}</summary><table><tr><th></th>${ord.map(i=>`<th>${nm(g.l[i])}</th>`).join('')}</tr>${g.g.map(([k,x],n)=>`<tr><td>${fa(n+1)}. ${t('rk')[k]||''}</td>${ord.map(i=>`<td dir="ltr">${x[i]>0?'+':''}${fa(x[i]).replace('-','−')}</td>`).join('')}</tr>`).join('')}</table></details>`}).join('').replace(/،/g,lang==='fa'?'،':','))};
  games=games||saved1('hist'); show(); const r=await acc('hist'); if(Array.isArray(r)){games=r;if(page==='hist')show()}
}
/* ---------- گزارش و مسدود کردن ---------- */
let bad1=null, sureBl=0;
const blk=()=>{const l=(ACC.u&&ACC.u.blk)||[];html($('blkb'),l.map(x=>`<div class="fr">${face(x.look)}<div><b>${R.cleanName(x.name)}</b></div><button class="pill" data-ublk="${x.id}">${t('unblk')}</button></div>`).join('')||`<p class="nof">${t('noBlk')}</p>`)};
function openRep(id,name,c){bad1={id,name:R.cleanName(name),c}; sureBl=0; admin(); $('rep').querySelector('h2').textContent=t('repH',bad1.name); html($('repb'),`<p>${t('repW')}</p><div class="wys">${Object.entries(t('why')).map(([k,x])=>`<button data-why="${k}">${x}</button>`).join('')}</div><hr><button class="red" data-blk="1">${t('blkB',bad1.name)}</button><p>${t('blkP')}</p>`); $('rep').hidden=false}
const tell1=x=>src?toast(x):note(x);
$('rep').addEventListener('click',async e=>{
  const b=e.target.closest('button'); if(!b||!bad1)return; const {id,name,c}=bad1; if(b.className==='x'){$('rep').hidden=true;return}
  if(b.dataset.why){b.disabled=true;const r=await acc('report',{id,why:b.dataset.why,c});if(r==='done'){html($('repb').querySelector('.wys'),`<p class="okp">${t('repOk')}</p>`)}else b.disabled=false;return}
  if(b.dataset.blk){if(!sureBl){sureBl=1;b.textContent=t('blkSure');return}b.disabled=true;if(await acc('block',{id})===''){$('rep').hidden=true;tell1(t('blkOk',name));[1,2].forEach(p=>{if(aud[p])aud[p].muted=muted(srv(p))});if(page==='prof'&&!src)go('friends')}else b.disabled=false}
});
let repl=null;
async function reps(x){const show=()=>html($('repsb'),repl&&!repl.length?`<p class="nof">${t('noReps')}</p>`:(repl||[]).map(r=>`<div class="rp"><div class="fr">${face(r.t.look,r.t.pic)}<div><b>${R.cleanName(r.t.name)}</b><small>${t('why')[r.why]} · <bdi dir="ltr">${nice(r.t.pid)}</bdi></small></div></div><small>${t('repBy',R.cleanName(r.f)||'?',r.n)}، ${t('dAgo',R.dayOf(Date.now())-R.dayOf(r.at))}</small>${r.said.map(s=>`<q dir="auto">${R.clean(s)}</q>`).join('')}<div class="row2"><button class="pill" data-j="ok" data-i="${r.i}">${t('jOk')}</button><button class="pill" data-j="clean" data-i="${r.i}">${t('jClean')}</button><button class="pill" data-j="ban" data-i="${r.i}">${t('jBan')}</button></div></div>`).join('')); show(); const r=await acc(x?'judge':'reports',x); if(Array.isArray(r)){repl=r;if(page==='reps')show()}}
/* ---------- پنل مدیر، فقط برای صاحب بازی. سرور هم جدا بررسی می‌کند ---------- */
Object.assign(T.en,{pnT:'Admin panel',pnTab:'Active tables',pnAcc:'Accounts',pnQ:'Name, ID or email',pnF:{all:'All',on:'Online',off:'Offline'},pnS:{on:'Online now',play:'At a table',tabs:'Active tables',all:'Accounts',new1:'New today',act1:'Players today',gm1:'Games today',new7:'New in 7 days',act7:'Players in 7 days',gm7:'Games in 7 days',guests:'Guests at tables'},pnNoT:'No table is open now.',pnNo:'Nobody found.',pnC:n=>`${n} account${n===1?'':'s'}`,pnTn:n=>`Table ${n}`,pnGo:'Playing',pnWt:'Waiting',pnW:n=>`${n} watching`,pnG:'guest',pnE:'Free seat',pnNoG:'Email comes with the next Google sign-in',pnNoF:'Facebook: no email',pnSeen:x=>`Last online: ${x}`,pnMade:x=>`Joined: ${x}`,pnGm:(l,g,w)=>`Level ${l} · ${g} games · ${w} wins`,pnBan:'closed',pnPrev:'Previous',pnNext:'Next',pnPg:(a,b)=>`${a} of ${b}`,pnM:n=>n<1?'just now':`${n} min ago`,pnH:n=>`${n} h ago`,pnTabs:{on:'Online',pc:'Computer games'},pcS:{g1:'Games today',g7:'Games, 7 days',all:'All games',r1:'Rounds today',p7:'Players, 7 days',u7:'Guest games, 7 days',f7:'Finished, 7 days',win:'Finished games won by the player'},pcC:n=>`Latest games · ${n}`,pcNone:'No game against the computer has arrived yet. A phone sends it when it is online.',pcOpen:'Not finished',pcPl:['Won','Second','Third'],pcSc:(a,b,c)=>`Player ${a} · computers ${b}, ${c}`,pcR:(n,g)=>`${n} round${n>1?'s':''} · to ${g} points`,pnPc:(g,w)=>`Against computer: ${g} game${g>1?'s':''} · ${w} won`,pnView:'View table',pnBack:'Back to panel',pnPeekT:'Quiet view — the players do not see you, and you hear no voice.'});
Object.assign(T.fa,{pnT:'پنل مدیر',pnTab:'میزهای فعال',pnAcc:'حساب‌ها',pnQ:'نام، شناسه یا ایمیل',pnF:{all:'همه',on:'آنلاین',off:'آفلاین'},pnS:{on:'آنلاین حالا',play:'سر میز',tabs:'میز فعال',all:'همه حساب‌ها',new1:'عضو نو امروز',act1:'بازیکن امروز',gm1:'بازی امروز',new7:'عضو نو ۷ روز',act7:'بازیکن ۷ روز',gm7:'بازی ۷ روز',guests:'مهمان سر میز'},pnNoT:'حالا هیچ میزی باز نیست.',pnNo:'کسی پیدا نشد.',pnC:n=>`${fa(n)} حساب`,pnTn:n=>`میز ${fa(n)}`,pnGo:'در حال بازی',pnWt:'منتظر بازیکن',pnW:n=>`${fa(n)} تماشاچی`,pnG:'مهمان',pnE:'جای خالی',pnNoG:'ایمیل با ورود بعدی با گوگل می‌آید',pnNoF:'فیسبوک: بدون ایمیل',pnSeen:x=>`آخرین بار آنلاین: ${x}`,pnMade:x=>`عضویت: ${x}`,pnGm:(l,g,w)=>`لیول ${fa(l)} · ${fa(g)} بازی · ${fa(w)} برد`,pnBan:'بسته',pnPrev:'قبلی',pnNext:'بعدی',pnPg:(a,b)=>`${fa(a)} از ${fa(b)}`,pnM:n=>n<1?'همین حالا':`${fa(n)} دقیقه پیش`,pnH:n=>`${fa(n)} ساعت پیش`,pnTabs:{on:'آنلاین',pc:'بازی با کامپیوتر'},pcS:{g1:'بازی امروز',g7:'بازی ۷ روز',all:'همه بازی‌ها',r1:'دور امروز',p7:'بازیکن ۷ روز',u7:'بازی مهمان‌ها، ۷ روز',f7:'ختم‌شده، ۷ روز',win:'از بازی‌های ختم‌شده را بازیکن برده'},pcC:n=>`بازی‌های آخر · ${fa(n)}`,pcNone:'هنوز هیچ بازی با کامپیوتر نرسیده است. گوشی وقتی انترنت داشته باشد آن را می‌فرستد.',pcOpen:'ختم نشده',pcPl:['برنده','دوم','سوم'],pcSc:(a,b,c)=>`بازیکن ${a} · کامپیوترها ${b}، ${c}`,pcR:(n,g)=>`${fa(n)} دور · تا ${fa(g)} امتیاز`,pnPc:(g,w)=>`با کامپیوتر: ${fa(g)} بازی · ${fa(w)} برد`,pnView:'دیدن میز',pnBack:'برگشت به پنل',pnPeekT:'دیدن آرام — بازیکنان شما را نمی‌بینند و صدایی نمی‌شنوید.'});
const pn={q:'',f:'all',p:0,r:null,n:0,tab:'on'}; let pnt1=0;
const esc=x=>String(x).replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';'), ago=(x,now)=>{const m=Math.max(0,Math.floor((now-x)/6e4)),D=R.dayOf(now)-R.dayOf(x);return m<60?t('pnM',m):m<720||!D?t('pnH',Math.floor(m/60)):t('dAgo',D)};
function panelShow(){
  html($('pntab'),Object.entries(t('pnTabs')).map(([k,n])=>`<button type="button" data-pt="${k}" aria-pressed="${k===pn.tab}">${n}</button>`).join('')); const pc=pn.tab==='pc'; $('pnon').hidden=pc; $('pnpc').hidden=!pc; if(pc)return pcShow();
  const r=pn.r&&!pn.r.tab?pn.r:null; html($('pnseg'),Object.entries(t('pnF')).map(([k,n])=>`<button type="button" data-pf="${k}" aria-pressed="${k===pn.f}">${n}</button>`).join('')); if(!r){for(const k of ['pns','pnt','pnl','pnp'])html($(k),'');$('pnc').textContent='';return}
  html($('pns'),Object.entries(t('pnS')).map(([k,n],i)=>`<div class="${i<4?'big':''}"><b>${fa(r.s[k])}</b><span>${n}</span></div>`).join(''));
  html($('pnt'),r.T.length?r.T.map((x,i)=>`<div class="pt"><p><b>${t('pnTn',i+1)}</b><em class="${x.s?'on':''}">${t(x.s?'pnGo':'pnWt')}</em>${x.ar?`<small>${t('arNm',t('arN')[x.ar-1])}</small>`:x.bet?`<small>${t('coins',x.bet)}</small>`:''}${x.w?`<small>${t('pnW',x.w)}</small>`:''}${x.c&&x.s?`<button type="button" class="pvw" data-peek="${x.c}">${t('pnView')}</button>`:''}</p>${x.p.map(p=>p?`<div><i class="dot${p.on?' on':''}"></i><span>${p.b?t('bot',p.b):R.cleanName(p.n)}${p.g?` <small>${t('pnG')}</small>`:''}</span>${x.s?`<b dir="ltr">${fa(p.t)}</b>`:''}</div>`:`<div class="em"><i class="dot"></i><span>${t('pnE')}</span></div>`).join('')}</div>`).join(''):`<p class="nof">${t('pnNoT')}</p>`);
  html($('pnx'),(r.X||[]).length?`<h2>${t('pnX')}</h2>`+r.X.map(x=>`<p>${t('pnXl',`<b>${R.cleanName(x.w.n)}</b> <bdi dir="ltr">${nice(x.w.p)}</bdi>`,`<b>${R.cleanName(x.l.n)}</b> <bdi dir="ltr">${nice(x.l.p)}</bdi>`,x.c,money(x.n))}</p>`).join(''):'');
  $('pnc').textContent=t('pnC',r.c);
  html($('pnl'),r.L.length?r.L.map(u=>`<div class="pu"><div class="fp">${face(u.look,u.pic)}<i class="dot${u.on?' on':''}"></i></div><div><b>${R.cleanName(u.name)}</b><em class="${u.on?'on':''}">${status(u)}${u.ban?' · '+t('pnBan'):''}</em><p><bdi dir="ltr">${nice(u.pid)}</bdi></p><p>${u.em?`<bdi dir="ltr">${esc(u.em)}</bdi>`:`<i>${t(u.nets.includes('google')?'pnNoG':'pnNoF')}</i>`}</p><small>${t('pnGm',u.lv,u.gm,u.wn)}</small>${u.pc&&u.pc.g?`<small>${t('pnPc',u.pc.g,u.pc.w)}</small>`:''}${u.on?'':`<small>${t('pnSeen',ago(u.at,r.now))}</small>`}<small>${t('pnMade',ago(u.made,r.now))}</small></div></div>`).join(''):`<p class="nof">${t('pnNo')}</p>`);
  const N=Math.max(1,Math.ceil(r.c/r.pp)); html($('pnp'),N<2?'':`<button class="pill" data-pp="-1"${r.p?'':' disabled'}>${t('pnPrev')}</button><span>${t('pnPg',r.p+1,N)}</span><button class="pill" data-pp="1"${r.p<N-1?'':' disabled'}>${t('pnNext')}</button>`);
}
function pcShow(){
  const r=pn.r&&pn.r.tab==='pc'?pn.r:null; if(!r){for(const k of ['pcs','pcl','pnp'])html($(k),'');$('pcc').textContent='';return}
  html($('pcs'),Object.entries(t('pcS')).map(([k,n],i)=>`<div class="${i<4?'big':''}"><b>${fa(r.s[k])}${k==='win'?(lang==='fa'?'٪':'%'):''}</b><span>${n}</span></div>`).join(''));
  $('pcc').textContent=t('pcC',r.c);
  html($('pcl'),r.L.length?r.L.map(g=>`<div class="pu"><div class="fp">${face(g.look,g.pic)}</div><div><b>${g.name===null?t('pnG'):R.cleanName(g.name)}</b><em class="${g.done?'on':''}">${g.done?t('pcPl')[g.pl]:t('pcOpen')}</em>${g.pid?`<p><bdi dir="ltr">${nice(g.pid)}</bdi></p>`:''}<small>${t('pcSc',fa(g.t[0]),fa(g.t[1]),fa(g.t[2]))}</small><small>${t('pcR',g.n,g.goal)}</small><small>${ago(g.at,r.now)}</small></div></div>`).join(''):`<p class="nof">${t('pcNone')}</p>`);
  const N=Math.max(1,Math.ceil(r.c/r.pp)); html($('pnp'),N<2?'':`<button class="pill" data-pp="-1"${r.p?'':' disabled'}>${t('pnPrev')}</button><span>${t('pnPg',r.p+1,N)}</span><button class="pill" data-pp="1"${r.p<N-1?'':' disabled'}>${t('pnNext')}</button>`);
}
async function admin(){
  clearTimeout(pnt1); if(!pn.r)pn.r=saved1('panel',{q:pn.q,f:pn.f,p:pn.p,tab:pn.tab}); panelShow(); const n=++pn.n; if(!document.hidden){const r=await acc('panel',{q:pn.q,f:pn.f,p:pn.p,tab:pn.tab}); if(n!==pn.n||page!=='panel')return; if(r&&r.s){pn.r=r;if(pn.p&&!r.L.length){pn.p=0;return admin()}panelShow()}}
  pnt1=setTimeout(()=>{if(page==='panel')admin()},10000); /* تا وقتی صفحه باز است هر ۱۰ ثانیه تازه می‌شود */
}
$('pnf').addEventListener('submit',e=>{e.preventDefault();$('pnq').blur()});
$('peekout').addEventListener('click',peekOut);
$('pnq').addEventListener('input',()=>{clearTimeout(pnt1);pn.n++;pnt1=setTimeout(()=>{const x=$('pnq').value.trim(),y=pidOf(x);pn.q=/^[\d\s۰-۹٠-٩]+$/.test(x)?y:x;pn.p=0;if(page==='panel')admin()},400)});
$('panel').addEventListener('click',e=>{const g=e.target.closest('[data-peek]');if(g)return goPeek(g.dataset.peek);const f=e.target.closest('[data-pf]'),p=e.target.closest('[data-pp]'),w=e.target.closest('[data-pt]');if(w){if(pn.tab!==w.dataset.pt){pn.tab=w.dataset.pt;pn.p=0;pn.r=null;admin()}}else if(f){pn.f=f.dataset.pf;pn.p=0;admin()}else if(p){pn.p=Math.max(0,pn.p+ +p.dataset.pp);admin().then(()=>$(pn.tab==='pc'?'pcl':'pnseg').scrollIntoView({block:pn.tab==='pc'?'start':'center'}))}});
/* ---------- پشتیبان در گوگل درایو، فقط برای صاحب بازی ---------- */
let dvs=0, dvt=0;
function cloud(){
  const v=ACC.u&&ACC.u.dv; if(!v)return go('acct'); const D=R.dayOf(Date.now())-R.dayOf(v.at||0),d=new Date(v.at||0); clearTimeout(dvt);
  html($('cloudb'),`<p>${t('dvP')}</p>`+(!v.on?`<button class="b1 white" data-dv="go"><i>${LOGO.google}</i><span>${t('dvC')}</span></button>`:`<div class="dvs${v.err?' er':''}"><b>${v.err?'':'✓ '+t('dvOn')}</b>${v.err?`<span>${t('dvE')[v.err]||t('dvE').net}</span>`:''}${v.at?`<span>${t('dvLast',t('dAgo',D),fa(String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0')),Math.max(1,Math.round(v.size/1024)))}</span>`:v.err?'':`<span>${t('dvWait')}</span>`}</div>${v.err==='auth'?`<button class="b1 white" data-dv="go"><i>${LOGO.google}</i><span>${t('dvC')}</span></button>`:`<button class="b1 teal" data-dv="now">${t('dvNow')}</button>`}<button class="b1 line" data-dv="off">${t(dvs?'dvSure':'dvOff')}</button><p>${t('dvOffP')}</p>`));
  if(v.on&&!v.at&&!v.err)dvt=setTimeout(()=>{if(page==='cloud')look()},2500);
}
$('cloudb').addEventListener('click',async e=>{const b=e.target.closest('[data-dv]');if(!b)return;const k=b.dataset.dv;if(k==='go')return signIn('drive');if(k==='off'&&!dvs){dvs=1;return cloud()}b.disabled=true;if(k==='off'){dvs=0;await acc('dvoff')}else{await acc('dvnow');await new Promise(r=>setTimeout(r,3500));await look()}cloud()});
/* ---------- آموزش ---------- */
let lst=0, qz={};
const mc=c=>`<span class="mc"><span class="f ${R.S(c)%2?'red':''}${R.V(c)>10&&R.V(c)<14?' hi':''}"><b>${RK[R.V(c)]||R.V(c)}</b><i>${SU[R.S(c)]}\uFE0E</i><u>${SU[R.S(c)]}\uFE0E</u></span></span>`, cd=(v,s)=>s*13+v-2, QZ=[[[cd(9,2),cd(9,3),cd(13,0)],[cd(5,0),cd(3,1),cd(2,3)]],[[cd(14,1),cd(11,1),cd(4,1)],[cd(8,0),cd(7,3),cd(6,2)]],[[cd(7,2),cd(7,1),cd(7,3)],[cd(5,3),cd(3,3),cd(2,3)]]];
const hand3=h=>`<span class="h3">${h.map(mc).join('')}</span>`;
function learn(){
  const N=5+QZ.length, x=t('LS1')[lst], dots=`<div class="pips">${Array.from({length:N},(_,i)=>`<u class="${i<=lst?'on':''}"></u>`).join('')}</div>`; let b='';
  if(lst<5){const pics=[()=>`<img class="tb0" src="/i/table1.webp" alt=""><div class="thr"><img src="/i/ava13.webp" alt=""><img src="/i/ava14.webp" alt=""></div>${hand3(QZ[0][1])}`,()=>`<div class="fld">${mc(cd(9,1))}<i>${ico('fwd')}</i>${mc(cd(2,1))}</div>`,()=>'',()=>`<div class="steps">${[1,2,3,4,5].map(n=>`<u style="height:${34+n*18}px">${fa(n)}</u>`).join('')}</div>`,()=>''][lst]();
    b=`${pics?`<div class="lp p${lst}">${pics}</div>`:''}<h2>${x[0]}</h2>${lst===2?`<div class="lad">${t('LVN').map((n,i)=>`<div><b>${fa(i+1)}</b><img src="/i/hand${i+1}.webp" alt=""><span>${n}</span></div>`).join('')}</div>`:''}${lst===4?`<div class="lsx">${t('LSX').map(([a,c,d])=>`<div><div><b>${a}</b><span>${c}</span></div><em>${d}</em></div>`).join('')}</div>`:''}${x[1]?`<p>${x[1]}</p>`:''}`}
  else{const q=QZ[lst-5],win=R.power(q[0])>R.power(q[1])?0:1,a=qz[lst];b=`<h2>${t('qWhich')}</h2><div class="qz">${q.map((h,i)=>`<button data-q="${i}" class="${a===undefined?'':i===win&&a===win?'yes':i===a?'no':''}">${hand3(h)}</button>`).join('')}</div><p role="status">${a===undefined?'':t(a===win?'qYes':'qNo')}</p>`}
  html($('learnb'),dots+b); $('lprev').textContent=t('lPrev'); $('lprev').hidden=!lst; const end=lst===N-1; $('lnext').textContent=t(end?'lPlay':'lNext'); $('lnext').disabled=lst>4&&qz[lst]!==(R.power(QZ[lst-5][0])>R.power(QZ[lst-5][1])?0:1);
}
$('lprev').addEventListener('click',()=>{lst--;learn()});
$('lnext').addEventListener('click',()=>{if(lst<4+QZ.length){lst++;$('home').scrollTop=0;return learn()}LS.set('ramji-learn',1);qz={};if(src)return go(UP.learn);if(APP)return toApp('play');$('solo').click()});
$('learnb').addEventListener('click',e=>{const b=e.target.closest('[data-q]');if(!b)return;qz[lst]=+b.dataset.q;const w=R.power(QZ[lst-5][0])>R.power(QZ[lst-5][1])?0:1;if(qz[lst]===w)sfx('valid');learn()});
/* ---------- خبر روی گوشی ---------- */
const canPush='PushManager'in window&&'Notification'in window&&'serviceWorker'in navigator, pushed=()=>canPush&&!!ACC.u&&LS.get('ramji-push')===ACC.u.id&&Notification.permission==='granted';
const u8=s=>Uint8Array.from(atob(s.replace(/-/g,'+').replace(/_/g,'/')),c=>c.charCodeAt(0));
async function subs(){
  const r=await navigator.serviceWorker.ready, k=u8(ACC.u.vk); let s=await r.pushManager.getSubscription();
  if(s&&s.options.applicationServerKey&&String(new Uint8Array(s.options.applicationServerKey))!==String(k)){await s.unsubscribe();s=null} return s||r.pushManager.subscribe({userVisibleOnly:true,applicationServerKey:k});
}
async function pushOn(){
  if(!canPush)return note(t(/iPhone|iPad|iPod/.test(navigator.userAgent)?'pushIos':'pushErr')); if(await Notification.requestPermission()!=='granted'){paint();return note(t('pushNo'))}
  try{const s=await subs();if(await acc('push',{x:s.toJSON(),l:lang})===''){LS.set('ramji-push',ACC.u.id);LS.set('ramji-pushat',Date.now()+lang);paint();note(t('pushOk'))}}catch(e){console.warn('push',e.name);note(t('pushErr'))}
}
async function pushStop(quiet){LS.del('ramji-push');let ep='';try{const r=await navigator.serviceWorker.getRegistration(),s=r&&await r.pushManager.getSubscription();if(s){ep=s.endpoint;await s.unsubscribe()}}catch(e){}if(!quiet){if(ep)await acc('unpush',{x:ep});paint();note(t('pushOff'))}return ep}
/* روزی یک بار، و با عوض شدن زبان، نشانی گوشی تازه می‌شود */
async function pushSync(){const a=String(LS.get('ramji-pushat')||'');if(!pushed()||a.endsWith(lang)&&Date.now()-parseInt(a)<864e5)return;try{const s=await subs();if(await acc('push',{x:s.toJSON(),l:lang})==='')LS.set('ramji-pushat',Date.now()+lang)}catch(e){}}
$('psw').addEventListener('click',()=>pushed()?pushStop():pushOn()); $('pstrip').addEventListener('click',pushOn);
if('serviceWorker'in navigator)navigator.serviceWorker.addEventListener('message',e=>{const m=e.data&&/^\/t\/([a-z2-9]{10})$/.exec(e.data.open||'');if(!m)return look();if(!src&&me&&ACC.u)enter('/g/join',{c:m[1]});else look()});
/* ---------- پایان بازی ---------- */
let winOn=false;
function winPage(){
  const pay=S.pay&&!src.near?mapped(S.pay):null, ord=[0,1,2].sort((a,b)=>total[b]-total[a]), pl=R.place(total), m=Math.max(...total), top=[0,1,2].filter(i=>total[i]===m), alone=[1,2].every(p=>CAM(p).bot);
  let mine0=pay&&pay[0], pcn=0;
  if(src.solo){pcn=[5,2,0][pl[0]];const p=pcs();if(p.at!==S.r.at)LS.set('ramji-pc',{n:p.n+pcn,gm:p.gm+1,wn:p.wn+(pl[0]?0:1),at:S.r.at})}
  const nm=p=>p||WATCH?NAMES[p]:R.cleanName(me.name); swap1($('wtb'),`/i/table${!src.solo&&S.tb||(ACC.u?my('tb'):1)}.webp`); $('wh').textContent=top.length===1&&!top[0]&&!WATCH?t('winMe'):t('wins',top.map(nm).join(t('and')),top.length>1); $('win').classList.toggle('cb',!!S.bet); $('wbet').hidden=!S.bet; if(S.bet)winBet();
  $('wp').innerHTML=[ord[1],ord[0],ord[2]].map(p=>{const s=CAM(p),n=pay&&pay[p]?pay[p].n:0;return `<div>${badge(framed(s),pl[p]+1)}<b>${nm(p)}</b><span>${t('score',total[p])}</span>${src.solo||src.near?'':`<em>${pay&&pay[p]&&pay[p].uid&&n?t('plusP',n):t('noP')}</em>`}</div>`}).join('');
  const w=$('wcard'); w.innerHTML=''; const ln=(k,n)=>n?`<div class="ln"><span>${t(k)}</span><b>+${fa(n)}</b></div>`:'';
  if(src.solo)w.innerHTML=ACC.u?`<div><div class="ln"><span>${t('wPc')}</span><b>+${fa(pcn)}</b></div></div>`:'';
  else if(src.near)w.innerHTML=`<div>${t('nrWin')}</div>`;
  else if(WATCH)w.innerHTML='';
  else if(!ACC.u)w.innerHTML=`<div>${t('wGuest')}</div>`;
  else if(!pay)w.innerHTML=`<div>${t('wAlone')}</div>`;
  else if(mine0&&mine0.one)w.innerHTML='';
  else if(mine0&&mine0.b>=0){const a=R.level(mine0.a),b=R.level(mine0.b),x=mine0; ACC.u.pts=Math.max(ACC.u.pts,x.b);
    w.innerHTML=`<div>${b>a?`<div class="wl">${face(me.look,ACC.u.pic,b)}<div><span>${t('newLv',b)}</span><b>${t('LVN')[b-1]}</b></div></div>`:''}${ln(x.pl?'lnS':'lnW',x.w)}${ln('lnH',x.h)}${ln('lnF',x.f)}${x.c||x.q||x.full?`<div class="cw">${x.c||x.q?`${COINP}<b>+${fa((x.c||0)+(x.q||0))}</b>`:''}<span>${[x.q?`${t('lnQ')} +${fa(x.q)}`:'',x.full?t('capF'):''].filter(Boolean).join(' · ')}</span></div>`:''}${(x.got||[]).map(g=>`<div class="gw"><span>${picD(g.w,g.x)}</span><em>${t('wonG',t('gT')[g.w],nameD(g.x),g.d)}</em></div>`).join('')}<span class="bar"><u style="width:${barOf(x.b)}%"></u></span><div class="ln"><span>${t('pt',x.b)}</span><span>${b<6?t('toGo',R.LV[b]-x.b,t('LVN')[b]):t('topLv')}</span></div>${b>a?`<div class="gw"><span><img src="/i/table${b}.webp" alt=""><img src="/i/back${b}.webp" alt="">${t('gotG')}</span><em>${t('TIT')[b-1]}</em></div>`:''}</div>`}
  $('win').hidden=false; winOn=true; $('win').scrollTop=0; wsync(); if(ACC.u&&!src.solo&&!src.near)look();
}
function wsync(){if(!winOn)return;const g=$('go'),b=$('wgo');if(b.textContent!==g.textContent)b.textContent=g.textContent;b.disabled=g.disabled;$('wclk').textContent=$('clock').hidden?'':$('clock').textContent}
const winOff=()=>{winOn=false;$('win').hidden=true};
setInterval(wsync,200); $('wgo').addEventListener('click',()=>{$('go').click();wsync()}); $('wmenu').addEventListener('click',()=>{$('wmenu').disabled=true;leave()});
const sentTo=new Map();
function lobbyFriends(){
  const l=ACC.u?ACC.u.friends.filter(x=>x.on&&!S.seats.some(s=>s&&s.uid===x.id)):[]; const h=l.length?`<h2>${t('aCall')}</h2>`+l.map(x=>row(x,status(x),`<button class="pill" data-inv="${x.id}"${Date.now()-(sentTo.get(x.id)||0)<30000?' disabled':''}>${t(sentTo.has(x.id)?'aSent2':'aInvite')}</button>`)).join(''):'';
  if($('lf')._h!==h){$('lf')._h=h;$('lf').innerHTML=h}
}
/* در پنجره ایموجی: دوست شدن با همان کسی که انتخاب شده */
const addB=document.createElement('button'); addB.id='addf'; addB.hidden=true; $('cact').before(addB);
const acts2=document.createElement('div'); acts2.id='acts2'; $('cact').append(acts2);
acts2.addEventListener('click',async e=>{const b=e.target.closest('button');if(!b)return;const i=srv(to);if(b.dataset.m){mute(i);return befriend()} if(b.dataset.rp)return openRep(S.seats[i].uid,S.seats[i].name,src.id);const n=NAMES[to];panel();const x=await src.act('give',{i},2);toast(x?t('netE'):t('giveS',n))});
/* ---------- کارت بازیکن: با زدن روی عکس ---------- */
let cd1=0, facts=null;
function cardBody(){
  const s=S&&S.seats[srv(to)]; if(!s)return panel(); const n=to||WATCH?NAMES[to]:R.cleanName(s.name)||t('meN'), f=facts, lv=f&&f.lv||s.lv;
  html($('cbody'),`<div class="cfa">${s.bot?`<span class="av"><img src="/i/ava${s.bot===2?14:13}.webp" alt=""></span>`:face(s.look,s.pic,s.fr)}<div><h2>${n}</h2>${lv?`<b>${t('TIT')[(f&&f.ti||s.ti||1)-1]}</b><small>${t('lvN',lv)}، ${t('LVN')[lv-1]}</small>`:`<small>${t(s.bot?'pcCard':'gCard')}</small>`}</div>${lv?`<img class="chd" src="/i/hand${lv}.webp" alt="">`:''}</div>`.replace('،',lang==='fa'?'،':',')+
    (f===undefined?`<p>${t('cardL')}</p>`:f===0?`<p>${t('cardE')}</p>`:f?`<div class="cnums">${nums([[fa(f.gm),'nG'],[fa(f.wn),'nW'],[fa(Math.max(0,f.gm-f.wn)),'nL'],[pct(f.wn,f.gm),'nP'],[fa(f.hm),'nH']])}</div><p class="cpt">${t('pt',f.pts)}</p><div class="cact2"><figure><img alt="" src="/i/table${f.tb}.webp"><figcaption>${t('nowTb')}</figcaption></figure><figure><img alt="" src="/i/chair${f.ch}.webp"><figcaption>${t('nowCh')}</figcaption></figure></div>${f.chs?`<h3>${t('opCh')}</h3><div class="strip">${f.chs.map(x=>`<img alt="" src="/i/chair${x}.webp">`).join('')}</div>`:''}`:''));
  $('cemo').hidden=!to&&!WATCH||!!WATCH; $('cemt').textContent=t('emoTo',n); befriend();
}
async function openCard(i){
  to=i; const s=S&&S.seats[srv(i)]; if(!s)return; const seq=++cd1; facts=s.bot||!s.uid?null:undefined; /* در بازی بی‌انترنت آمار از گوشی خودشان آمده */ panel('card',true); $('card').scrollTop=0; if(src.near)facts=src.facts()[srv(i)]||null; cardBody(); if(facts===null||src.near)return;
  if(src.solo){const u=ACC.u;facts=u?{lv:myLv(),ti:my('ti'),pts:u.pts,gm:u.gm,wn:u.wn,hm:u.hm,ch:my('ch'),tb:my('tb')}:null;return cardBody()}
  let f=0; try{const r=await api('/g/card',{method:'POST',headers:{authorization:'Bearer '+src.tok,'content-type':'application/json'},body:JSON.stringify({c:src.id,i:srv(i)})});f=r.ok?await r.json():r.status===404?null:0}catch(e){} if(seq!==cd1||$('card').hidden)return; facts=f; cardBody();
}
$('s0').addEventListener('click',()=>openCard(0));
$('cfaces').innerHTML=FACES.map(e=>`<button>${e}</button>`).join('');
$('cfaces').addEventListener('click',async e=>{const b=e.target.closest('button');if(!b)return;const i=srv(to);panel();const x=await src.act('emo',{x:b.textContent,to:i});if(x)toast(t(x==='slow'?'slow':'netE'))});
function befriend(){
  {const s=S&&(to||WATCH)&&!src.solo&&S.seats[srv(to)];html(acts2,s&&!s.bot?`<button data-m="1">${t(muted(srv(to))?'unmuteB':'muteB',NAMES[to])}</button>${boss()&&s.on?`<button data-g="1">${t('giveB',NAMES[to])}</button>`:''}${ACC.u&&s.uid&&s.uid!==ACC.u.id?`<button data-rp="1">${t('repB')}</button>`:''}`:'')}
  const s=S&&(to||WATCH)&&S.seats[srv(to)], u=ACC.u; addB.hidden=!(u&&s&&!s.bot&&s.uid&&s.uid!==u.id); if(addB.hidden)return;
  const f=u.friends.some(x=>x.id===s.uid), o=u.out.includes(s.uid); addB.disabled=f||o; addB.textContent=t(f?'aIs':o?'aSent':u.reqs.some(x=>x.id===s.uid)?'aAcc':'aAdd',NAMES[to]);
}
addB.addEventListener('click',async()=>{const i=srv(to);addB.disabled=true;asked(await acc('seat',{c:src.id,i}));befriend()});
/* نام و چهره مهمان را اپ نگه می‌دارد: چهره.نام به شانزده‌شانزدهی */
const guestApp=()=>{if(APPG)toApp('guest?'+me.look+'.'+[...new TextEncoder().encode(me.name)].map(b=>b.toString(16).padStart(2,'0')).join(''))};
const signIn=p=>{if(APP)return toApp(p==='drive'?'drive':'signin');if(navigator.onLine===false)return note(t('netE'));if(inv)LS.set('ramji-inv',inv);if(fl)LS.set('ramji-fl',fl);location.href='/g/auth/'+p};
document.addEventListener('click',async e=>{
  const b=e.target.closest&&e.target.closest('#home button'); if(!b)return; const d=b.dataset;
  if(d.in)return signIn(d.in);
  if(d.look){const x=+d.look;if(ACC.u){if(await acc('look',{x}))return}else{me={...me,look:x};LS.set('ramji-me',me);guestApp()}$('faceb').hidden=true;$('pick').setAttribute('aria-expanded','false');paint();return note(t('aSaved'))}
  if(d.go||d.back)return go(d.go||d.back); if(d.l){if(d.l!==lang){LS.set('ramji-lang',d.l);speak(d.l);if(FULL)toApp('lang-'+d.l)}return}
  if(d.wk){wk=+d.wk;return level()} if(d.lt){lvt=d.lt;return level()} if(d.gk){unsure();gk=d.gk;return gifts(true)} if(d.gsp){unsure();gsp=+d.gsp;gs[gk]=gsp?(my(gk)>=R.FIRST?my(gk):R.FIRST):(my(gk)<R.FIRST?my(gk):myLv());return gifts(true)} if(d.g){unsure();gs[gk]=+d.g;return gifts(true)} if(d.prof){pf=d.prof;go('prof');return prof()}
  if(d.seat){const x=ACC.u&&ACC.u.friends.find(f=>f.on&&!picks.includes(f.id));if(x){picks.push(x.id);return paint()}return $('create').click()}
  if(d.pickf){picks=picks.includes(d.pickf)?picks.filter(x=>x!==d.pickf):[...picks.slice(-1),d.pickf];return paint()}
  if(d.rep){const x=ACC.u.friends.find(f=>f.id===d.rep);return x&&openRep(x.id,x.name)} if(d.ublk){b.disabled=true;await acc('unblock',{id:d.ublk});return blk()} if(d.j){b.disabled=true;return reps({i:+d.i,x:d.j})}
  if(d.call){picks=[d.call];return open1()}
  if(d.watch)return enter('/g/watch',{id:d.watch});
  if(d.join){acc('uninv',{id:d.f});return enter('/g/join',{c:d.join})}
  if(d.add){b.disabled=true;const r=await acc('add',{x:d.add});asked(r);if(r==='err')b.disabled=false;else b.textContent=t(r==='friends'||r==='already'?'aFr':'aSent2b');return}
  if(d.yes){b.disabled=true;return acc('yes',{id:d.yes})} if(d.no){b.disabled=true;return acc('no',{id:d.no})}
  if(d.inv){b.disabled=true;sentTo.set(d.inv,Date.now());if(await acc('invite',{id:d.inv,c:src.id})==='err')sentTo.delete(d.inv);return lobbyFriends()}
  if(d.un&&b.closest('#prof')){if(!un){b.textContent=t('un2');un=setTimeout(()=>{un=0;b.textContent=t('un1')},4000);return}clearTimeout(un);un=0;if(await acc('unfriend',{id:d.un})==='')go('friends');return}
});
$('pick').addEventListener('click',()=>{const o=$('faceb').hidden;$('faceb').hidden=!o;$('pick').setAttribute('aria-expanded',String(o))}); $('lvl').addEventListener('click',()=>{lvt='tLv';go('level')}); $('toG').addEventListener('click',()=>go('gifts'));
$('nameb').addEventListener('click',()=>{const f=$('aform');f.hidden=!f.hidden;if(!f.hidden){$('ainp').value=me.name;$('ainp').focus()}}); $('shw').addEventListener('click',async()=>{const b=$('shw');if(b.disabled)return;b.disabled=true;await acc('show',{x:ACC.u&&ACC.u.shw?0:1});b.disabled=false;paint()}); $('csz').addEventListener('click',e=>{const b=e.target.closest('button');if(!b)return;BIG=!!+b.dataset.z;LS.set('ramji-big',BIG?1:0);paint()}); $('msnd').addEventListener('click',()=>{$('snd').click();paint()});
$('aform').addEventListener('submit',async e=>{e.preventDefault();const x=R.cleanName($('ainp').value);if(!x)return note(t('needName'));$('ainp').blur();if(ACC.u){if(await acc('name',{x}))return}else{me={...me,name:x};LS.set('ramji-me',me);LS.set('ramji-gn',x);guestApp()}$('aform').hidden=true;paint();note(t('aSaved'))});
$('apick').addEventListener('click',()=>$('afile').click());
$('afile').addEventListener('change',async()=>{
  const f=$('afile').files[0]; $('afile').value=''; if(!f)return;
  try{const m=await createImageBitmap(f),k=Math.min(m.width,m.height),c=document.createElement('canvas');c.width=c.height=192;const g=c.getContext('2d');g.fillStyle='#fff';g.fillRect(0,0,192,192);g.drawImage(m,(m.width-k)/2,(m.height-k)/2,k,k,0,0,192,192);if(!await acc('photo',{x:c.toDataURL('image/jpeg',.82)}))note(t('aSaved'))}catch(e){note(t('aBad'))}
});
$('aback').addEventListener('click',()=>acc('unphoto'));
$('alink').addEventListener('click',async()=>{const url=location.origin+'/f/'+ACC.u.link;$('alinkt').hidden=false;if(navigator.share&&matchMedia('(pointer:coarse)').matches){try{await navigator.share({title:t('name'),text:t('aLinkX'),url});return}catch(e){if(e.name==='AbortError')return}}try{await navigator.clipboard.writeText(url);note(t('aCopied'))}catch(e){getSelection().selectAllChildren($('alinkt'))}});
const bye=()=>{if(FULL)return toApp('signout');me=null;picks=[];LS.del('ramji-me');screen('login')};
$('aout').addEventListener('click',async()=>{if(!ACC.u||await acc('out',{x:await pushStop(true)})==='')bye()});
$('adel').addEventListener('click',async()=>{if(!sureDel){$('adel').textContent=t('aDel2');sureDel=setTimeout(()=>{sureDel=0;$('adel').textContent=t('aDel')},5000);return}clearTimeout(sureDel);sureDel=0;$('adel').textContent=t('aDel');if(await acc('delete')===''){bye();note(t('aGone'))}});
/* نخستین بار پس از باز شدن، و سپس آرام: در منو هر ۲۰ ثانیه، سر میز هر ۶۰ ثانیه، فقط برای کسی که حساب دارد */
async function first(){
  const e=await look(), u=ACC.u;
  if(ret==='in'&&(e||!u)){ /* وارد شده ولی خبرش نرسیده: محافظ هاست را باز می‌کند یا راست می‌گوید که نشد */
    if(e==='gate'&&Date.now()-(LS.get('ramji-chk')||0)>30000){LS.set('ramji-chk',Date.now());LS.set('ramji-say','aIn');location.href='/g/ok';return}
    if(!u)note(t(e?'netE':'aErr'));
  }
  if(!u){if(fl&&ACC.p.length)note(t('aNeed'));return}
  if(toPanel&&ACC.u&&ACC.u.all&&!src){toPanel=0;go('panel')} if(toCloud&&ACC.u&&ACC.u.dv&&!src){toCloud=0;go('cloud')} pushSync(); if(fl){const x=fl;fl='';asked(await acc('link',{x}))}
  if(src&&!src.solo&&!src.near){await until(()=>S);if(src.solo)return;const s=S.seats[S.you];if(s&&s.uid!==u.id)src.act('acc',{})}
  else if(!src&&!$('login').hidden){if(inv){const c=inv;inv='';enter('/g/join',{c})}else menu()}
}
let seenAt=Date.now(); setInterval(()=>{if(!ACC.u||document.hidden||Date.now()-seenAt<(src&&$('lobby').hidden?60000:20000)-500)return;seenAt=Date.now();if(!(src&&(src.solo||src.near)))look()},5000);
document.addEventListener('visibilitychange',()=>{if(!document.hidden&&ACC.u&&Date.now()-seenAt>8000){seenAt=Date.now();look()}});
const CAM=p=>S.seats[srv(p)];
function lobby(){
  html($('seats'),[1,0,2].map(p=>{const s=CAM(p);return s?`<div class="${S.lead===srv(p)?'boss':''}">${framed(s)}<span class="crn">${CROWN}</span><b></b>${s.bot||p&&!s.on?`<button class="pc" data-un="${srv(p)}">${t('unpc')}</button>`:S.bet?`<em class="acc${s.pd?' ok':''}">${t(s.pd?'lbA':'lbN')}</em>`:''}</div>`:`<div><i class="plus">${ico('plus')}</i><b>${t('empty')}</b>${S.bet?'':`<button class="pc" data-pc="${srv(p)}">${t('pc')}</button>`}</div>`}).join(''));
  [1,0,2].forEach((p,k)=>{const s=CAM(p);if(s)$('seats').children[k].querySelector('b').textContent=p?nameOf(s):t('you',s.name)});
  html($('lbet'),src.near?'':`<p>${S.bet?t('lbS',fa(S.goal),money(S.bet)):t('lbF',fa(S.goal))}</p>`+(S.bet&&S.seats.filter(Boolean).length<3?`<small>${t('seated',S.seats.filter(Boolean).length)}</small>`:'')+(!S.bet?'':S.seats[S.you].pd?`<small>${t('lbOk')}</small>`:`<button class="b1 gold" data-yb="1">${t('lbY',money(S.bet))}</button>`));
  html($('lopt'),S.lead===S.you&&!src.near?swRow('open','openW','openP'):''); const n=S.seats.filter(Boolean).length; $('nadd').hidden=!(src.near&&src.host&&src.room()); if(src.near){$('count').textContent=src.host?n<3?t('seated',n):t('fullT'):t('nrWait');$('share').hidden=$('link').hidden=$('lf').hidden=true;if(!src.host)$('seats').querySelectorAll('.pc').forEach(b=>b.remove());return} $('count').textContent=S.bet?'':n<3?t('seated',n):t('fullT'); $('share').hidden=$('link').hidden=n>2; $('lf').hidden=n>2; lobbyFriends();
}
async function sit(x){
  if(src)src.stop(); src=x; src.start(); await until(()=>S); if(src!==x)return; /* در این میان بازی دیگری برگزیده شد */
  if(S.phase==='lobby'&&!src.solo){$('link').textContent=src.near?'':location.host+'/t/'+src.id;if(S.ar){screen('find');find()}else{screen('lobby');lobby()}}
  await until(()=>S.phase!=='lobby');
  document.body.classList.add('play'); $('home').classList.add('bye'); setTimeout(()=>$('home').hidden=true,calm?0:600); [0,1,2].forEach(p=>KEYS[p]=''); people(null);
  for(;;){const id=S.rid;await play();await until(()=>S.rid!==id)}
}
LS.del('ramji-back'); /* کسی که خودش از میز رفته، دیگر پیشنهاد بازگشت نمی‌بیند */
let going=false;
async function enter(path,body){ /* میز نو یا نشستن سر میز دوست */
  if(going)return; going=true; const old=src; if(old){old.stop();src=null}
  try{
    const r=await api(path,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({name:me.name,look:me.look,...body})}), v=await r.json();
    if(!r.ok&&v.e==='full'&&ACC.u&&path==='/g/join'){const q=await api('/g/watch',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({c:body.c})}),x=await q.json();if(q.ok){LS.set('ramji-table',{c:x.c,t:x.t});sit(online(x.c,x.t));return}}
    if(!r.ok){if(old)resume();menu();note(v.e==='ban'?t('ban',(b=>span(b>864e5?b+864e5-6e4:b))(ACC.u&&ACC.u.ban||0)):t(['full','closed','crowd','busy','busy1','login1'].includes(v.e)?v.e:v.e==='poor'?'poor1':v.e==='login'?'arLog':v.e==='gone'?'gone':v.e==='slow'?'slow':'netE'));return}
    LS.set('ramji-table',{c:v.c,t:v.t}); if(v.re)setTimeout(()=>toast(t('reT')),1500); sit(online(v.c,v.t)); look();
  }catch(e){if(e.message==='gate'&&body.c)LS.set('ramji-inv',body.c);if(old)resume();menu();note(t('netE'))}finally{going=false}
}
let inv=(location.pathname.match(/^\/t\/([a-z2-9]{10})$/)||[])[1]||LS.get('ramji-inv')||''; LS.del('ramji-inv');
$('gbtn').addEventListener('click',()=>{
  let n=LS.get('ramji-gn'); if(typeof n!=='string'||!R.cleanName(n)){n=t('guestN',100+R.rand(900));LS.set('ramji-gn',n)}
  me={name:R.cleanName(n),look:R.rand(R.LOOKS)}; LS.set('ramji-me',me); try{navigator.storage.persist()}catch(e){} if(inv){const c=inv;inv='';menu();enter('/g/join',{c})}else menu();
});
/* میز باز می‌شود و دوستان برگزیده همان دم دعوت می‌شوند */
function open1(){go('bet')}
async function make1(){const l=picks;await enter('/g/create',{goal:ag,bet:bon?bn:0});if(!src||src.solo)return;if(bon)sfx('bet');picks=[];for(const id of l){sentTo.set(id,Date.now());if(await acc('invite',{id,c:src.id})==='err')sentTo.delete(id)}if(S&&!$('lobby').hidden)lobbyFriends()}
$('create').addEventListener('click',()=>go('bet'));
$('solo').addEventListener('click',()=>{if(going)return;if(kept())return choose('pc');going=true;sit(solo())});
$('away').addEventListener('click',()=>leave());
$('lbet').addEventListener('click',async e=>{const b=e.target.closest('[data-yb]');if(!b)return;b.disabled=true;const x=await src.act('bet',{},2);if(!x)sfx('bet');if(x)note(t(x==='poor'?'poor1':x==='busy'?'busy':'netE'));$('lbet')._h='';lobby();look()});
$('share').addEventListener('click',async()=>{
  const url=location.origin+'/t/'+src.id; if(navigator.share&&matchMedia('(pointer:coarse)').matches){try{await navigator.share({title:t('name'),text:t('shareX'),url});return}catch(e){if(e.name==='AbortError')return}}
  try{await navigator.clipboard.writeText(url);note(t('copied'))}catch(e){getSelection().selectAllChildren($('link'))}
});
$('seats').addEventListener('click',async e=>{const b=e.target.closest('button');if(!b)return;b.disabled=true;const x=b.dataset.pc?await src.act('bot',{i:+b.dataset.pc}):await src.act('unbot',{i:+b.dataset.un});if(x==='net')note(t('netE'));$('seats')._h='';lobby()});
let ask=null; addEventListener('beforeinstallprompt',e=>{e.preventDefault();ask=e;$('install').hidden=false}); addEventListener('appinstalled',()=>$('install').hidden=true);
const ios=/iPhone|iPad|iPod/.test(navigator.userAgent)&&!navigator.standalone; if(ios)$('install').hidden=false;
$('instb').addEventListener('click',()=>{if(ask){ask.prompt();ask=null;$('install').hidden=true}else note(t('iosP'))});
const vers=()=>document.querySelectorAll('.ver').forEach(e=>{if(e.dataset.v)e.textContent=t('ver',e.dataset.v)});
function speak(l){
  lang=l; const fl=l==='fa', h=document.documentElement; h.lang=l; h.dir=fl?'rtl':'ltr';
  document.querySelectorAll('[data-t]').forEach(e=>e.textContent=t(e.dataset.t)); document.querySelectorAll('[data-p]').forEach(e=>e.placeholder=t(e.dataset.p)); document.querySelectorAll('[data-a]').forEach(e=>e.setAttribute('aria-label',t(e.dataset.a)));
  TP=[[102,306],[206,306],[310,306],[154,402],[258,402]].map(([x,y])=>[fl?412-x:x,y]); TP.forEach(([x,y],i)=>{const e=$('t'+i);e.style.left=x+'px';e.style.top=y+'px';e.textContent=t('hand',i)});
  $('fast').innerHTML=t('fast').map(x=>`<button type="button">${x}</button>`).join(''); $('lead').textContent=inv&&!me?t('invitedBy'):''; document.querySelectorAll('[data-l]').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.l===l)));
  vers(); if(S){people(null);if(!$('lobby').hidden)lobby()}else paint(); if(page==='gifts')gifts(true); if(page==='arena')arena(); if(page==='bet')betUi(); if(page==='find'&&S)find(); if(page==='quest')quest(); if(page==='learn')learn(); if(page==='hist')hist(); if(page==='panel')panelShow(); if(page==='reps')reps(); if(page==='cloud')cloud(); if(winOn)winPage();
}
/* ---------- بازی بدون انترنت با دوستان ----------
   گوشی میزبان همان موتور بازی را مثل سرور اجرا می‌کند و به هر مهمان فقط آنچه حق دیدنش را دارد می‌فرستد (R.view).
   اتصال: WebRTC روی همان هات‌سپات یا وای‌فای. مشخصات با دو کد QR رد و بدل می‌شود، پس هیچ سروری در کار نیست */
const NEAR=(()=>{
const PROTO=1, DEADT=7000, KEEPN=1800000, SPARES=2, ARTN='ramji-near-1', ALLOW=['emo','msg','next','minus','ready'];
const el=(tag,x,c)=>{const e=document.createElement(tag);if(x!==undefined)e.textContent=x;if(c)e.className=c;return e}, btn=(x,c,f)=>{const b=el('button',x,'b1 '+c);b.type='button';b.addEventListener('click',f);return b};
const fill=(...l)=>{$('pairb').replaceChildren(...l.filter(Boolean));$('pair').hidden=false;$('pair').scrollTop=0}, rid=n=>[...crypto.getRandomValues(new Uint8Array(n))].map(b=>(b%36).toString(36)).join('');
const myId=()=>{let x=LS.get('ramji-gid');if(typeof x!=='string'||!/^\w{12}$/.test(x)){x=rid(12);LS.set('ramji-gid',x)}return x};
const saved1=()=>{const x=LS.get('ramji-near');if(x&&x.r&&x.r.phase!=='lobby'&&Math.abs(Date.now()-x.at)<KEEPN)return x;LS.del('ramji-near');return null};

/* ---- کد کوتاه: فقط چیزهای لازم SDP، تا QR درشت و خوانا بماند ---- */
const b64=b=>btoa(String.fromCharCode(...b)).replace(/\+/g,'-').replace(/\//g,'_').replace(/=/g,''), un64=s=>Uint8Array.from(atob(s.replace(/-/g,'+').replace(/_/g,'/')),c=>c.charCodeAt(0));
const rank=a=>/^\d+\./.test(a)?/^(192\.168|172\.|10\.)/.test(a)?0:1:/\.local~/.test(a)?2:3;
function code(sdp,k,id){
  const g=r=>(r.exec(sdp)||[])[1]||'', fp=g(/a=fingerprint:sha-256 ([0-9A-F:]+)/i).split(':').map(h=>parseInt(h,16)), seen=new Set();
  for(const m of sdp.matchAll(/a=candidate:\S+ 1 udp \d+ (\S+) (\d+) typ host/gi))seen.add(m[1]+'~'+m[2]);
  return ['RL1',k,id,g(/a=ice-ufrag:(\S+)/),g(/a=ice-pwd:(\S+)/),b64(fp),[...seen].sort((a,b)=>rank(a)-rank(b)).slice(0,5).join(',')].join('|');
}
function parse(s){
  const p=String(s).split('|'); if(p.length!==7||p[0]!=='RL1'||!/^[oa]$/.test(p[1])||!/^\w{4}$/.test(p[2])||!/^[\w+/=-]{4,256}$/.test(p[3])||!/^[\w+/=-]{22,256}$/.test(p[4])||!/^[\w-]{43}$/.test(p[5]))return null;
  return {k:p[1],id:p[2],u:p[3],w:p[4],f:p[5],c:p[6].split(',').map(x=>x.split('~')).filter(x=>/^[\w.:-]{3,64}$/.test(x[0])&&+x[1]>0&&+x[1]<65536)};
}
const line=([a,p],i)=>`candidate:${i+1} 1 udp ${2122260223-i*1000} ${a} ${p} typ host`;
const sdpOf=(o,cand)=>['v=0','o=- 1 2 IN IP4 127.0.0.1','s=-','t=0 0','a=group:BUNDLE 0','m=application 9 UDP/DTLS/SCTP webrtc-datachannel','c=IN IP4 0.0.0.0','a=ice-ufrag:'+o.u,'a=ice-pwd:'+o.w,'a=fingerprint:sha-256 '+[...un64(o.f)].map(b=>b.toString(16).padStart(2,'0').toUpperCase()).join(':'),'a=setup:'+(o.k==='o'?'actpass':'active'),'a=mid:0','a=sctp-port:5000','a=max-message-size:262144',...(cand?o.c.map((x,i)=>'a='+line(x,i)):[]),''].join('\r\n');
const draw=s=>{const q=qrcode(0,'L');q.addData(s);q.make();const N=q.getModuleCount(),k=6,c=el('canvas');c.width=c.height=(N+8)*k;const x=c.getContext('2d');x.fillStyle='#fff';x.fillRect(0,0,c.width,c.width);x.fillStyle='#000';for(let i=0;i<N;i++)for(let j=0;j<N;j++)if(q.isDark(i,j))x.fillRect((j+4)*k,(i+4)*k,k,k);const d=el('div',undefined,'qr');d.append(c);NEAR.code=s;return d};
let lib=null; const load=()=>lib||(lib=new Promise((ok,no)=>{const s=el('script');s.src='/qr.js';s.onload=ok;s.onerror=()=>{lib=null;no(new Error('qr'))};document.head.append(s)}));

/* ---- دوربین: پیش از ساختن اتصال باز می‌شود؛ با این اجازه مرورگر نشانی واقعی وای‌فای را می‌دهد، نه نام .local ---- */
let cam=null, reader=0; const shut=()=>{reader++;stopCam()};
let camId=''; const SIZE={width:{ideal:1280},height:{ideal:720}}, stopCam=()=>{if(cam)cam.getTracks().forEach(x=>x.stop());cam=null};
const grab=async(id)=>{const c=await navigator.mediaDevices.getUserMedia({audio:false,video:id?{deviceId:{exact:id},...SIZE}:{facingMode:'environment',...SIZE}}),x=c.getVideoTracks()[0];camId=id||(x&&x.getSettings&&x.getSettings().deviceId)||'';return c};
/* دوربینی که بار پیش برگزیده شده؛ اگر دیگر نیست، دوربین پشت */
const eye=async()=>{if(cam&&cam.active)return true;const w=LS.get('ramji-cam');if(typeof w==='string'&&w)try{cam=await grab(w);return true}catch(e){LS.del('ramji-cam')}try{cam=await grab('');return true}catch(e){return false}};
/* گوشی‌های چند دوربینه: هر دوربین یک دکمه. نام از خود گوشی می‌آید و پس از اجازه دوربین معلوم می‌شود */
async function lenses(box,v,my){
  let l=[]; try{l=(await navigator.mediaDevices.enumerateDevices()).filter(d=>d.kind==='videoinput'&&d.deviceId)}catch(e){} if(my!==reader||l.length<2)return;
  const kind=d=>/front|user|selfie|facetime|جلو/i.test(d.label)?'nrFront':/ultra/i.test(d.label)?'nrUltra':/tele/i.test(d.label)?'nrTele':'nrBack', order=['nrBack','nrUltra','nrTele','nrFront']; l=l.map(d=>({id:d.deviceId,k:kind(d)})).sort((a,b)=>order.indexOf(a.k)-order.indexOf(b.k));
  const all={}, seen={}; l.forEach(d=>all[d.k]=(all[d.k]||0)+1); let busy=false;
  const mark=()=>[...box.children].forEach((b,i)=>b.setAttribute('aria-pressed',String(l[i].id===camId)));
  box.replaceChildren(...l.map(d=>{const n=seen[d.k]=(seen[d.k]||0)+1,b=el('button',t(d.k)+(all[d.k]>1?' '+fa(n):''));b.type='button';b.addEventListener('click',async()=>{
    if(busy||d.id===camId||my!==reader)return; busy=true; const was=camId; box.classList.add('wait'); stopCam(); v.srcObject=null; /* گوشی دو دوربین را با هم باز نمی‌کند */
    let c=null; try{c=await grab(d.id);LS.set('ramji-cam',d.id)}catch(e){try{c=await grab(was)}catch(x){try{c=await grab('')}catch(y){}}toast1(t('nrCamNo'))}
    busy=false; box.classList.remove('wait'); if(my!==reader){if(c)c.getTracks().forEach(x=>x.stop());return} if(!c)return askCam(); cam=c; v.srcObject=c; v.play().catch(()=>{}); mark();
  });return b})); if(!l.some(d=>d.id===camId)&&l.length)camId=l[0].id; mark();
}
function scan(title,want,id,cb){
  const v=el('video'),s=el('p',t('nrAim')); v.playsInline=true; v.muted=true; v.srcObject=cam; v.play().catch(()=>{}); const box=el('div',undefined,'lens'); fill(el('h1',title),v,box,s);
  const c=el('canvas'),x=c.getContext('2d',{willReadFrequently:true}),my=++reader; lenses(box,v,my);
  const take1=d=>{const o=parse(d);if(!o||o.k!==want||id&&o.id!==id){s.textContent=t('nrWrong');s.className='bad';return false}reader++;cb(o);return true}; NEAR.read=take1;
  (function see(){if(my!==reader)return;if(v.videoWidth){const m=Math.min(v.videoWidth,v.videoHeight),k=Math.min(640,m);c.width=c.height=k;x.drawImage(v,(v.videoWidth-m)/2,(v.videoHeight-m)/2,m,m,0,0,k,k);const r=jsQR(x.getImageData(0,0,k,k).data,k,k,{inversionAttempts:'dontInvert'});if(r&&r.data.startsWith('RL1')&&take1(r.data))return}setTimeout(see,120)})();
}

/* ---- یک اتصال ---- */
const gathered=pc=>pc.iceGatheringState==='complete'?Promise.resolve():new Promise(r=>{pc.addEventListener('icegatheringstatechange',()=>pc.iceGatheringState==='complete'&&r());setTimeout(r,4000)});
const newPc=()=>new RTCPeerConnection({iceServers:[]});
const conn=pc=>({pc,dc:null,at:0,i:-1,gid:'',u:{},ips:[],sp:[],asks:new Map(),in:new Map(),dead:false});
const put=(p,o)=>{if(!p||!p.dc||p.dc.readyState!=='open')return false;try{p.dc.send(JSON.stringify(o));return true}catch(e){return false}};
const kill=p=>{if(!p||p.dead)return;p.dead=true;clearTimeout(p.to);p.sp.forEach(s=>s.pc.close());p.pc.close()};
const live=p=>!!p&&!p.dead&&!!p.dc&&p.dc.readyState==='open'&&Date.now()-p.at<DEADT;
function wire(p,dc,hear,up){
  p.dc=dc; const go1=()=>{if(p.dead||p.up)return;p.up=true;p.at=Date.now();clearTimeout(p.to);up(p)}; dc.onopen=go1; if(dc.readyState==='open')go1();
  dc.onmessage=e=>{if(p.dead||typeof e.data!=='string'||e.data.length>200000)return;let d;try{d=JSON.parse(e.data)}catch(x){return}if(!d||typeof d!=='object')return;p.at=Date.now();try{if(!pics(p,d))hear(p,d)}catch(x){console.error(x)}};
}

/* ---- تصویرهای ویژه (چوکی، قالب، میز) که گوشی دیگر ندارد: بی‌انترنت، از گوشی به گوشی ---- */
const ART1=/^\/i\/(chair|frame|tall|back|table)([1-9]|1[0-2])\.webp$/, artOk=l=>Array.isArray(l)?[...new Set(l.filter(u=>typeof u==='string'&&ART1.test(u)))].slice(0,20):[];
const have=async u=>{try{return await caches.match(u,{ignoreVary:true})}catch(e){return undefined}};
const artOf=(s,lead)=>s&&!s.bot?artOk([s.ch&&`/i/chair${s.ch}.webp`,s.fr&&`/i/frame${s.fr}.webp`,s.tb&&`/i/table${s.tb}.webp`,...(lead?[`/i/tall${s.tb||1}.webp`,`/i/back${s.bk||1}.webp`]:[])]):[];
async function ask(p,l){ /* آنچه ندارم می‌خواهم؛ حداکثر ۶ ثانیه */
  const miss=[]; for(const u of artOk(l))if(!await have(u))miss.push(u); if(!miss.length)return;
  await Promise.all(miss.map(u=>new Promise(r=>{p.asks.set(u,r);setTimeout(()=>{p.asks.delete(u);r()},6000);if(!put(p,{k:'want',u}))r()})));
}
function pics(p,d){
  if(d.k==='want'){if(ART1.test(d.u))(async()=>{const r=await have(d.u);if(!r)return put(p,{k:'img',u:d.u,of:0});const b=new Uint8Array(await r.arrayBuffer()),N=12000,of=Math.ceil(b.length/N);for(let i=0;i<of;i++){while(p.dc&&p.dc.bufferedAmount>1e6)await wait(20);if(!put(p,{k:'img',u:d.u,n:i,of,b:b64(b.subarray(i*N,i*N+N))}))return}})();return true}
  if(d.k!=='img')return false; const done=p.asks.get(d.u); if(!done)return true; if(!d.of||d.of>60){p.asks.delete(d.u);done();return true}
  const l=p.in.get(d.u)||[]; p.in.set(d.u,l); if(typeof d.b==='string'&&Number.isInteger(d.n)&&d.n>=0&&d.n<d.of)l[d.n]=un64(d.b);
  if(Object.keys(l).length===d.of){p.in.delete(d.u);const b=new Blob(l,{type:'image/webp'});createImageBitmap(b).then(()=>caches.open(ARTN)).then(c=>c.put(d.u,new Response(b,{headers:{'Content-Type':'image/webp'}}))).catch(()=>{}).then(()=>{p.asks.delete(d.u);done()})}
  return true;
}

/* ---- خود من و آنچه از گوشی دیگر پذیرفته می‌شود (همه چیز بررسی می‌شود) ---- */
const PIC=/^data:image\/jpeg;base64,[A-Za-z0-9+/=]{20,24000}$/, int=(x,a,b)=>Number.isInteger(x)&&x>=a&&x<=b?x:0;
const mine1=()=>{const u=ACC.u,w=u&&LS.get('ramji-thumb');return {name:R.cleanName(me.name),look:me.look,...(u?{pic:u.pic&&w&&w.id===u.pic?w.d:'',fr:my('fr'),ch:my('ch'),tb:my('tb'),bk:my('bk'),ti:my('ti'),lv:myLv(),f:{lv:myLv(),ti:my('ti'),pts:u.pts,gm:u.gm,wn:u.wn,hm:u.hm,ch:my('ch'),tb:my('tb')}}:{})}};
const cleanF=f=>f&&typeof f==='object'?{lv:int(f.lv,1,6)||1,ti:int(f.ti,1,6)||1,pts:int(f.pts,0,1e9),gm:int(f.gm,0,1e9),wn:int(f.wn,0,1e9),hm:int(f.hm,0,1e9),ch:int(f.ch,1,12)||1,tb:int(f.tb,1,12)||1}:null;
const cleanS=s=>({name:R.cleanName(s.name),look:int(s.look,0,R.LOOKS-1),pic:PIC.test(s.pic)?s.pic:'',lv:int(s.lv,1,6),fr:int(s.fr,1,12),ch:int(s.ch,1,12),tb:int(s.tb,1,12),bk:int(s.bk,1,12),ti:int(s.ti,1,6)});
function cleanV(v){
  if(!v||typeof v!=='object'||!Array.isArray(v.seats)||v.seats.length!==3||!v.log||!Array.isArray(v.log.l)||!Array.isArray(v.ev))return null;
  v.seats=v.seats.map(s=>s&&{...cleanS(s),bot:int(s.bot,1,3),uid:'',mic:0,on:s.on?1:0}); v.tb=int(v.tb,1,12)||1; v.bk=int(v.bk,1,12)||1; v.sp=[]; delete v.me; delete v.give; delete v.pay;
  v.ev=v.ev.filter(e=>e&&int(e.f,0,2)===e.f&&(e.k==='m'?typeof e.x==='string':e.k==='e'&&R.FACES.includes(e.x))).map(e=>e.k==='m'?{...e,x:R.clean(e.x).slice(0,240)}:e); return v;
}

/* ---- میزبان ---- */
let H=null, pend=null;
function table(x){
  const r=x?x.r:R.room(), ps=[null,null,null]; let ver=x?x.ver+1000:1, timer=0, last=Date.now(), over=false;
  const shift=(d)=>{for(const k of ['startAt','roundAt','buildEnd','showAt','restEnd'])if(r[k])r[k]+=d;r.bot=r.bot.map(b=>b&&b+d);if(r.gone)r.gone=r.gone.map(b=>b&&b+d)};
  const m0=mine1(), {f,...w}=m0;
  if(x){shift(Math.max(0,Date.now()-x.at));Object.assign(r.seats[0],{pic:'',fr:0,ch:0},w);R.wake(r,Date.now())} else{r.id=rid(8);r.ids=[myId(),'',''];r.facts=[null,null,null];r.lead=0;R.sit(r,0,{...w,want:w.look,fix:1})}
  r.facts[0]=cleanF(f);
  const on=()=>[1,live(ps[1])?1:0,live(ps[2])?1:0], save=()=>{if(!over)LS.set('ramji-near',{at:Date.now(),ver,r})};
  const push=()=>{ver++;r.firstAt=0;r.owe=[];save();const o=on(),n=Date.now(),k=ver+'.1';ps.forEach((p,i)=>{if(p&&live(p)&&put(p,{k:'v',v:{k,...R.view(r,i,n,{...p.u,on:o})}}))p.u={g:r.g,n:r.log.length,m:r.evn}});take({k,...R.view(r,0,n,{g:G,n:L.length,m:Math.max(0,M),on:o})})};
  let was='';
  const run=()=>{
    clearTimeout(timer); if(over)return; const n=Date.now(); if(n-last>9000)shift(n-last-1000); last=n; /* گوشی میزبان خواب بود: ساعت بازی هم خواب بوده */
    const o=on(), a=R.watch(r,o,n), b=R.advance(r,n), k=o.join(); if(a||b||k!==was){was=k;push()}
    timer=setTimeout(run,Math.max(60,Math.min(1000,(R.due(r)||n+1000)-Date.now())));
  };
  const sendF=()=>ps.forEach(p=>put(p,{k:'f',l:r.facts}));
  /* جای کسی که می‌آید: جای خودش، جای خالی، یا جای کامپیوتر */
  const place=g=>{const i=r.ids.indexOf(g,1);if(i>0)return i;const e=[1,2].find(i=>!r.seats[i]);if(e)return e;return [1,2].find(i=>r.seats[i].bot&&!r.ids[i])||[1,2].find(i=>r.seats[i].bot)||-1};
  const seat=(i,w,n)=>{const old=r.seats[i];if(old&&!old.bot){Object.assign(old,w);return}r.seats[i]=null;if(r.gone)r.gone[i]=0;r.bot[i]=0;R.sit(r,i,{...w,want:w.look,fix:1});R.seated(r,n)};
  async function admit(p,d){
    if(d.p!==PROTO){put(p,{k:'no',e:'nrOld'});return setTimeout(()=>kill(p),800)}
    if(typeof d.gid!=='string'||!/^\w{12}$/.test(d.gid)||d.gid===r.ids[0]||!d.who||typeof d.who!=='object')return kill(p);
    const w=cleanS(d.who), i=place(d.gid); if(!w.name||i<0){put(p,{k:'no',e:'nrFull'});return setTimeout(()=>kill(p),800)}
    p.gid=d.gid; p.who=w; r.ids[i]=d.gid; if(ps[i]&&ps[i]!==p)kill(ps[i]); ps[i]=p; p.i=i; p.ok=false; r.facts[i]=cleanF(d.who.f);
    const pics1=artOf(w); await ask(p,pics1); await Promise.all(ps.filter(q=>q&&q!==p&&q.ok&&live(q)).map(q=>new Promise(o=>{q.more=o;setTimeout(o,5000);if(!put(q,{k:'more',l:pics1}))o()})));
    if(p.dead||over)return; const u=d.u||{}; p.u={g:int(u.g,0,1e9),n:int(u.n,0,1e6),m:int(u.m,0,1e9)}; seat(i,w,Date.now());
    if(!put(p,{k:'ok',id:r.id,f:r.facts,l:r.seats.flatMap((s,j)=>j===i?[]:artOf(s,!j))}))return; p.ok=true; sendF(); if(p===pend||pend&&pend.dead){pend=null} shut(); if(!$('pair').hidden)$('pair').hidden=true; toast1(t('nrIn',w.name)); push(); run(); spares(p);
  }
  function hear(p,d){
    if(d.k==='h'){if(Number.isFinite(d.t))put(p,{k:'t',t:d.t,n:Date.now()});return}
    if(d.k==='hi')return void admit(p,d); if(p.i<0||ps[p.i]!==p)return; const i=p.i,n=Date.now();
    if(d.k==='got'){if(p.more)p.more();return}
    if(d.k==='sa'){const s=p.sp.find(s=>s.id===d.id);if(s&&typeof d.s==='string')s.a=d.s;return}
    if(!p.ok)return; if(r.seats[i]&&r.seats[i].bot){seat(i,p.who,n);push()} /* بیشتر از دو دقیقه نبود و کامپیوتر جایش را گرفته بود */
    if(d.k==='bye'){p.ok=false;ps[i]=null;r.ids[i]='';r.facts[i]=null;R.act(r,i,'leave',{},n);setTimeout(()=>kill(p),500);sendF();push();return run()}
    if(d.k==='a'){const e=ALLOW.includes(d.a)?R.act(r,i,d.a,d.d,n):'bad';if(!e){push();run()}put(p,{k:'r',n:d.n,e})}
  }
  /* یدک: تا اتصال برقرار است، مشخصات دو اتصال دیگر رد و بدل می‌شود. اگر این یکی قطع شد، بی‌کد دوباره وصل می‌شود */
  async function spares(p){
    while(p.sp.length<SPARES&&live(p)&&!over){const pc=newPc(),dc=pc.createDataChannel('r'),s={id:rid(4),pc,dc};p.sp.push(s);try{await pc.setLocalDescription(await pc.createOffer());await gathered(pc);put(p,{k:'so',id:s.id,s:pc.localDescription.sdp})}catch(e){pc.close();return}}
  }
  function rescue(p){
    const s=p.sp.find(s=>s.a); if(!s||p.next&&Date.now()-p.next<25000)return; p.next=Date.now(); p.sp=p.sp.filter(x=>x!==s); if(p.try1)kill(p.try1);
    const n=p.try1=conn(s.pc); n.ips=p.ips; wire(n,s.dc,hear,()=>{});
    const a=s.a.replace(/(a=candidate:\S+ \d+ udp \d+ )(\S+\.local)( )/gi,(m,x,h,z)=>x+(p.ips[0]||h)+z); s.pc.setRemoteDescription({type:'answer',sdp:a}).catch(()=>{});
  }
  const beat=setInterval(()=>{ps.forEach(p=>{if(!p)return;put(p,{k:'h'});if(!live(p)&&!p.dead)rescue(p)})},2000);
  addEventListener('pagehide',save);
  return {id:r.id,near:true,host:true,r,hear,facts:()=>r.facts,names:()=>[1,2].filter(i=>r.seats[i]&&!r.seats[i].bot&&!live(ps[i])).map(i=>R.cleanName(r.seats[i].name)),
    room:()=>[1,2].some(i=>!r.seats[i]||r.seats[i].bot||!live(ps[i])),fix:()=>invite(),start(){skew=0;push();run()},stop(){clearTimeout(timer)},
    quit(){over=true;clearInterval(beat);LS.del('ramji-near');ps.forEach(p=>put(p,{k:'end'}))},
    async act(a,d){const e=R.act(r,0,a,d,Date.now());if(!e){if(a==='unbot'){const p=ps[d.i|0];ps[d.i|0]=null;r.ids[d.i|0]='';r.facts[d.i|0]=null;kill(p)}push();run()}return e}};
}
const toast1=x=>(document.body.classList.contains('play')?toast:note)(x);
async function ready1(){try{await load()}catch(e){stop1();note(t('nrNeed'));return false} if(!await eye()){askCam();return false} return true}
const askCam=()=>fill(el('h1',t('nrCamH')),el('p',t('nrCam')),btn(t('nrAgain'),'gold',()=>src&&src.near?src.fix():home()));
async function host(x){
  if(going)return; if(!await ready1())return; if(going)return shut(); going=true; H=table(x); sit(H); invite();
}
async function invite(){
  if(!H||!await ready1())return; if(pend)kill(pend); const p=pend=conn(newPc()), id=rid(4); wire(p,p.pc.createDataChannel('r'),H.hear,()=>fill(el('h1',t('nrCon'))));
  await p.pc.setLocalDescription(await p.pc.createOffer()); await gathered(p.pc); if(p!==pend||p.dead||!cam)return;
  fill(el('h1',t('nrH1')),draw(code(p.pc.localDescription.sdp,'o',id)),el('p',t('nrH1p')),btn(t('nrScan'),'gold',()=>scan(t('nrH2'),'a',id,async o=>{
    fill(el('h1',t('nrCon'))); p.ips=o.c.map(x=>x[0]).filter(a=>/^\d+\./.test(a)); p.to=setTimeout(()=>{if(!p.up)failed(p)},30000);
    try{await p.pc.setRemoteDescription({type:'answer',sdp:sdpOf(o,true)})}catch(e){failed(p)}
  })));
}
function failed(p){if(p!==pend)return;kill(p);pend=null;shut();fill(el('h1',t('nrFail')),el('p',t('nrFailP')),btn(t('nrAgain'),'gold',()=>src&&src.near?src.fix():home()))}

/* ---- مهمان ---- */
let link=null, guest=null, buf=[];
function guestT(id){
  let n=0; const wait1=new Map();
  return {id,near:true,host:false,wait1,F:[null,null,null],facts(){return this.F},names:()=>live(link)?[]:[R.cleanName((S&&S.seats[0]||{}).name||'')],fix:()=>join(),start(){buf.forEach(take);buf=[]},stop(){},quit(){put(link,{k:'bye'})},
    act(a,d){return new Promise(ok=>{const k=++n;wait1.set(k,ok);setTimeout(()=>{if(wait1.delete(k))ok('net')},5000);if(!put(link,{k:'a',n:k,a,d})){wait1.delete(k);setTimeout(()=>ok('net'),300)}})}};
}
const hi=p=>{const w=mine1();put(p,{k:'hi',p:PROTO,gid:myId(),who:w,u:guest&&S?{g:G,n:L.length,m:Math.max(0,M)}:{}})};
const bye=e=>{LS.set('ramji-say',e);shut();setTimeout(()=>location.replace('/'),100)};
async function hearG(p,d){
  if(d.k==='t'){if(p===link)tell(d.n,d.t,Date.now());return}
  if(d.k==='no'){kill(p);if(guest)return;pend=null;shut();fill(el('h1',t('nrFail')),el('p',t(['nrOld','nrFull'].includes(d.e)?d.e:'nrFailP')),btn(t('nrAgain'),'gold',home));return}
  if(d.k==='ok'){
    if(typeof d.id!=='string'||!/^\w{8}$/.test(d.id))return kill(p); if(guest&&guest.id!==d.id){kill(p);LS.set('ramji-say','nrOther');return location.replace('/')}
    if(link&&link!==p)kill(link); link=p; pend=null; spare1=spare1.filter(q=>q!==p); p.wait=[]; await ask(p,d.l); const f=Array.isArray(d.f)?[0,1,2].map(i=>cleanF(d.f[i])):[null,null,null], first=!guest;
    if(first){if(going)return kill(p);going=true;guest=guestT(d.id)} guest.F=f; const l=p.wait; p.wait=null; if(first){buf=l;sit(guest)}else l.forEach(take);
    shut(); $('pair').hidden=true; setInterval1(); return;
  }
  if(d.k==='so'&&typeof d.s==='string'){ /* یدک: بدون نشانی میزبان می‌ماند تا روزی که او سراغش بیاید */
    const pc=newPc(), q=conn(pc); pc.ondatachannel=e=>wire(q,e.channel,hearG,hi); 
    try{await pc.setRemoteDescription({type:'offer',sdp:d.s.replace(/a=candidate:.*\r\n/g,'')});await pc.setLocalDescription(await pc.createAnswer());await gathered(pc);put(p,{k:'sa',id:d.id,s:pc.localDescription.sdp})}catch(e){} spare1.push(q); while(spare1.length>4)kill(spare1.shift()); return;
  }
  if(p!==link)return;
  if(d.k==='v'){const v=cleanV(d.v);if(!v)return;{const n=Date.now();if(!CK||Math.abs(v.now-n-skew)>1500)tell(v.now,n-60,n)}if(p.wait)return void p.wait.push(v);if(guest)take(v);return}
  if(d.k==='r'&&guest){const f=guest.wait1.get(d.n);if(f){guest.wait1.delete(d.n);f(typeof d.e==='string'?d.e:'')}return}
  if(d.k==='f'&&guest&&Array.isArray(d.l)){guest.F=[0,1,2].map(i=>cleanF(d.l[i]));return}
  if(d.k==='more'){await ask(p,d.l);put(p,{k:'got'});return}
  if(d.k==='end')bye('nrEnd');
}
let spare1=[], beat1=0; const setInterval1=()=>{if(!beat1)beat1=setInterval(pulse,2000);[0,120,300].forEach(x=>setTimeout(pulse,x))}, pulse=()=>put(link,{k:'h',t:Date.now()});
async function join(){
  if(going&&!guest||!await ready1())return;
  scan(t('nrG1'),'o','',async o=>{
    if(pend)kill(pend); const p=pend=conn(newPc()); p.pc.ondatachannel=e=>wire(p,e.channel,hearG,q=>{fill(el('h1',t('nrCon')));hi(q)}); fill(el('h1',t('nrPrep')));
    try{await p.pc.setRemoteDescription({type:'offer',sdp:sdpOf(o,false)});await p.pc.setLocalDescription(await p.pc.createAnswer());await gathered(p.pc)}catch(e){return failed(p)}
    if(p!==pend)return; fill(el('h1',t('nrG2')),draw(code(p.pc.localDescription.sdp,'a',o.id)),el('p',t('nrG2p')));
    /* نشانی میزبان دیرتر داده می‌شود، چون جستجو پیش از خواندن کد دوم تمام می‌شود */
    p.to=setTimeout(()=>{if(!p.up)o.c.forEach((x,i)=>p.pc.addIceCandidate({candidate:line(x,i),sdpMid:'0'}).catch(()=>{}))},12000);
  });
}

/* ---- صفحه آغاز ---- */
function stop1(){shut();if(pend){kill(pend);pend=null}$('pair').hidden=true}
function home(){
  shut(); const x=saved1(), o=el('ol'); t('nrSteps').forEach(s=>o.append(el('li',s)));
  const names=x?x.r.seats.slice(1).filter(s=>s&&!s.bot).map(s=>R.cleanName(s.name)).join(t('and')):'', ok=navigator.serviceWorker&&navigator.serviceWorker.controller;
  fill(el('h1',t('nrB')),ok?null:el('p',t('nrNeed'),'bad'),o,x?btn(names?t('nrGo',names):t('nrGo0'),'gold',()=>host(x)):null,btn(t('nrHost'),x?'teal':'gold',()=>{LS.del('ramji-near');host()}),btn(t('nrGuest'),'teal',join),el('p',t('nrNo'),'sm')); load().catch(()=>{});
}
$('pairx').addEventListener('click',stop1); $('near').addEventListener('click',()=>{if(!going)home()});
$('nadd').addEventListener('click',()=>H&&H.fix()); $('nadd2').addEventListener('click',()=>{$('list').hidden=true;if(H)H.fix()});
document.addEventListener('visibilitychange',()=>{if(document.hidden&&cam&&!src)stop1()});
/* نوار بالا: چه کسی قطع است، و دکمه وصل دوباره */
let barAt=0; setInterval(()=>{if(!src||!src.near)return; const l=S?src.names():[], n=$('net'); if(!l.length){barAt=0;n.hidden=true}else{barAt=barAt||Date.now();n.firstChild.textContent=t(src.host?'nrOff':'nrOffH',l.join(t('and')));$('netpc').textContent=t('nrRe');n.hidden=Date.now()-barAt<4000||!$('pair').hidden} $('nadd2').hidden=!(src.host&&src.room())},1000);
/* عکس خودم برای وقت بی‌انترنتی، کوچک و در گوشی خودم */
async function thumb(){
  const u=ACC.u, w=LS.get('ramji-thumb'); if(!u||!u.pic){if(w)LS.del('ramji-thumb');return} if(w&&w.id===u.pic||thumb.on)return; thumb.on=true;
  try{const m=new Image();m.src='/g/p/'+u.pic;await m.decode();const n=120,c=el('canvas');c.width=c.height=n;const k=Math.min(m.naturalWidth,m.naturalHeight);c.getContext('2d').drawImage(m,(m.naturalWidth-k)/2,(m.naturalHeight-k)/2,k,k,0,0,n,n);const d=c.toDataURL('image/jpeg',.8);if(PIC.test(d))LS.set('ramji-thumb',{id:u.pic,d})}catch(e){} thumb.on=false;
}
try{caches.delete(ARTN)}catch(e){}
window.nearTest={read:x=>NEAR.read(x),drop(){if(link)link.pc.close()}}; /* برای آزمایش‌ها */
return {home,thumb,code:'',read:null};
})();

/* شروع: نام یک بار پرسیده می‌شود؛ میز باز و بازی نیمه‌کاره خودش برمی‌گردد */
if(me&&!(typeof me.name==='string'&&R.cleanName(me.name)))me=null;
const saved=LS.get('ramji-table'), said=LS.get('ramji-say'); LS.del('ramji-say');
speak(lang); fitTop(); if(inv)history.replaceState(null,'','/');
const ret=new URLSearchParams(location.search).get('e'); if(ret||fl)history.replaceState(null,'','/');
/* میز آنلاین در پس‌زمینه جسته می‌شود؛ تا نرسیده، منو باز است و بازی با کامپیوتر بی‌انترنت هم کار می‌کند */
function resume(){sit(online(saved.c,saved.t))}
const alone=LS.get('ramji-alone'); LS.del('ramji-alone');
/* خروج از میز بدون انترنت هم ممکن است: خبرش با آمدن انترنت به سرور می‌رسد */
async function flush(){for(const x of LS.get('ramji-left')||[])try{const r=await api('/g/act',{method:'POST',headers:{authorization:'Bearer '+x.t,'content-type':'application/json'},body:JSON.stringify({c:x.c,k:'leave',d:{},u:{g:0,n:0,m:0}})});if(r.status<500&&r.status!==429)LS.set('ramji-left',(LS.get('ramji-left')||[]).filter(y=>y.t!==x.t))}catch(e){}}
/* سر میز، صفحه گوشی خاموش نمی‌شود. بیرون از بازی، یا پس از ۱۰ دقیقه بی‌لمس، تایمر خود گوشی دوباره کار می‌کند */
let lamp=null, lit=false, touch=Date.now();
async function light(){
  const want=!!S&&!!src&&!document.hidden&&Date.now()-touch<600000;
  if(!want){if(lamp){const l=lamp;lamp=null;l.release().catch(()=>{})}return}
  if(lamp||lit||!navigator.wakeLock)return; lit=true;
  try{const l=await navigator.wakeLock.request('screen');lamp=l;l.addEventListener('release',()=>{if(lamp===l)lamp=null})}catch(e){}finally{lit=false}
}
for(const e of ['pointerdown','keydown'])addEventListener(e,()=>{touch=Date.now();light()},{capture:true,passive:true});
document.addEventListener('visibilitychange',()=>{if(!document.hidden)touch=Date.now();light()}); setInterval(light,3000);
const canOpen=()=>navigator.onLine!==false||!!(navigator.serviceWorker&&navigator.serviceWorker.controller);
/* پرسش: قطع شد -> صبر، کامپیوتر، خروج. انترنت برگشت -> میز، کامپیوتر، خروج */
let asking2='', waits=false, told=false;
const ASKS={lost:['lostH','lostP','askWait','askPc','askOut'],back:['netBack','backQ','askBack','askStay','askOut'],pc:['solo','pcQ','pcOld','pcNew','pcNo']};
function choose(k){asking2=k;$('ask').hidden=!k;$('ask').classList.toggle('pc',k==='pc');if(!k)return;['askh','askp','ask1','ask2','ask3'].forEach((e,i)=>$(e).textContent=t(ASKS[k][i],k==='pc'&&i===1?kept().r.tot:0));$('ask1').focus({preventScroll:true})}
$('netpc').addEventListener('click',()=>src&&src.near?src.fix():choose('lost'));
const pcGame=n=>{if(!going){going=true;sit(solo(n))}};
$('ask1').addEventListener('click',()=>{const k=asking2;choose('');if(k==='pc')return pcGame();if(k==='lost')waits=true;else location.replace('/')});
$('ask2').addEventListener('click',()=>{const k=asking2;choose('');if(k==='pc')return pcGame(1);if(k!=='lost')return;if(!S){going=true;return sit(solo())}if(!canOpen())return toast(t('netE'));LS.set('ramji-alone',1);location.replace('/')});
$('ask3').addEventListener('click',()=>{const k=asking2;choose('');if(k==='pc')return;quitTable(LS.get('ramji-table'));flush();if(src.solo)return;src.stop();if(S&&canOpen())return location.replace('/');src=null;menu()});
setInterval(async()=>{
  if(document.hidden||!src||src.near)return;
  if(!src.solo){if(!lostAt){waits=false;if(asking2==='lost')choose('')}else if(!waits&&!asking2&&!going&&!WATCH&&Date.now()-lostAt>7000)choose('lost');return}
  const x=LS.get('ramji-table'); if(!x||told||navigator.onLine===false||Date.now()-tried<20000)return; tried=Date.now();
  try{const r=await api(`/g/s?c=${x.c}&k=&g=0&n=0&m=0`,{headers:{authorization:'Bearer '+x.t}});if(r.status===404||r.status===403){const v=await r.json();LS.del('ramji-table');toast(t(v.e==='out'?'out':'gone'));return}if(r.ok&&!told){told=true;choose('back')}}catch(e){}
},700);
let tried=0; addEventListener('online',()=>{tried=0;flush();pcSend()}); if(navigator.onLine!==false)flush(); setTimeout(pcSend,1500);
document.addEventListener('visibilitychange',()=>{if(!document.hidden){if(lostAt)lostAt=Date.now();if(AC)wake()}});
const rested=!!saved&&inv!==saved.c&&longAway(); if(rested){quitTable(saved);if(navigator.onLine!==false)flush()}
const mineT=!rested&&me&&saved&&saved.c&&saved.t&&(!inv||inv===saved.c);
/* آخرین لحظه‌ای که سر میز پیش چشم بود */
for(const [o,e] of [[document,'visibilitychange'],[window,'pagehide']])o.addEventListener(e,()=>{if(e==='pagehide'||document.hidden)seen()}); setInterval(()=>{if(!document.hidden)seen()},5000);
/* بیرون از میز هم: پس از ۱۰ دقیقه، مینو */
{let h=0;document.addEventListener('visibilitychange',()=>{if(document.hidden){h=Date.now();return}if(h&&Date.now()-h>=REST&&!src&&me&&!APP&&page!=='menu')menu();h=0})}
/* دکمه بازگشت گوشی را اپ می‌فرستد: true یعنی همین‌جا یک صفحه عقب رفت، false یعنی اپ این صفحه را ببندد */
if(APP){
  document.body.classList.add(FULL?'infull':'inapp','wait'); LS.set('ramji-lang',lang); window.ramjiBack=()=>{if(PEEK){peekOut();return true}if(page==='acct'||!APPPAGES.includes(page))return false;if(NAT&&(UP[page]||'acct')!=='gifts'&&(UP[page]||'acct')!=='quest'){screen('acct');return false}go(UP[page]||'acct');return true};
  screen('acct');
  const start=()=>{const p=QS.get('p');document.body.classList.remove('wait');if(NAT&&LS.get('ramji-to')==='panel'){LS.del('ramji-to');return go('panel')}if(p&&APPPAGES.includes(p)&&p!=='acct'){go(p);UP[p]='menu';document.querySelectorAll('#'+p+' .bk').forEach(b=>b.dataset.back='menu')}};
  /* اپ صفحه‌ای را می‌خواهد: true یعنی همین حالا باز است؛ false یعنی هنوز آماده نیست و اپ دوباره می‌پرسد */
  window.ramjiOpen=(p,l,q)=>{if(q!==undefined)quiet0=!!q;if(l&&l!==lang){LS.set('ramji-lang',l);speak(l)}if(document.body.classList.contains('wait'))return false;$('home').scrollTop=0;go(p);return page===p};
  const store=async()=>{for(const [k,o] of [['hist'],...(ACC.u&&ACC.u.all?[['reports'],['panel',{q:'',f:'all',p:0,tab:'on'}]]:[])])await acc(k,o)};
  if(APPG&&NAT){for(const k of ['ramji-acc','ramji-sv-hist','ramji-sv-reports','ramji-sv-panelon','ramji-sv-panelpc'])LS.del(k);if(window.caches)caches.delete('ramji-pic-1').catch(()=>{})}
  if(APPG){const m=location.hash.match(/^#(\d{1,2})\.((?:[\da-f]{2})+)$/);ACC={p:ACC.p,u:null};me={name:R.cleanName(m?new TextDecoder().decode(new Uint8Array(m[2].match(/../g).map(x=>parseInt(x,16)))):'')||t('guestL'),look:m?+m[1]%R.LOOKS:0};LS.set('ramji-me',me);screen('acct');paint();start();look()}
  /* آخرین حال ذخیره‌شده همین کس فوری نشان داده می‌شود؛ تازه‌اش پس از آن می‌رسد */
  let shown=false; if(NAT&&!APPG&&ACC.u&&ACC.u.id===QS.get('n')){const u=ACC.u;shown=true;me={name:u.name,look:u.look,g:1};screen('acct');paint();start()}else if(NAT)ACC={p:ACC.p||[],u:null};
  const boot=async()=>{const e=await look(), u=ACC.u; if(shown){if(e)setTimeout(boot,15000);else if(!u)toApp('signout');else{appReady=true;store()}return} if(u){appReady=true;me={name:u.name,look:u.look};screen('acct');paint();start();if(NAT)store()}else if(!e)toApp('signout');else{note(t('netE'));setTimeout(boot,4000)}};
  if(!APPG)boot();
}
else if(me&&(alone||mineT&&navigator.onLine===false)){inv='';going=true;if(!alone)toast(t('offMode'));sit(solo())}
else if(mineT){inv='';lostAt=Date.now()-3500;resume();setTimeout(()=>{if(!S&&!going&&src)menu()},1500)}
else if(!me)screen('login');
else{menu();if(location.pathname==='/lan'){history.replaceState(null,'','/');NEAR.home()}if(inv){const c=inv;inv='';enter('/g/join',{c})}}
{const x=LS.get('ramji-ar'),y=LS.get('ramji-to');LS.del('ramji-ar');LS.del('ramji-to');toPanel=y==='panel';if(!src&&me){if(x&&ACC.u)enter('/g/arena',x);else if(y==='arena')go('arena')}}
LS.del('ramji-chair'); if(said&&T.en[said])note(t(said)); if(ret&&RET[ret]){note(t(RET[ret]));if(ret[0]==='d')toCloud=1}
if(APP){}else if(navigator.onLine!==false)first();else addEventListener('online',()=>first(),{once:true}); paint();
/* نسخه نو: با همان یک بار باز کردن می‌نشیند. وسط بازی کسی را معطل نمی‌کند؛ با برگشتن به برنامه یا منو عوض می‌شود */
const VER='2.9.16', was=LS.get('ramji-ver'); LS.set('ramji-ver',VER);
document.querySelectorAll('.ver').forEach(e=>e.dataset.v=VER); vers(); artUi();
if(was&&was!==VER&&!NAT){const x=()=>t('verNew',VER);if(src&&$('home').hidden)toast(x());else if($('note').hidden)note(x())}
if('serviceWorker'in navigator&&(!APP||NAT)){
  const sw=navigator.serviceWorker, had=!!sw.controller, born=performance.now(); let reg=null, asked=0, newer=false, gone=false;
  const swap=()=>{if(!newer||gone||NAT&&page!=='acct'||going&&!(src&&src.solo)||mic||document.activeElement.tagName==='INPUT')return;gone=true;if(src&&src.solo)LS.set('ramji-alone',1);location.reload()};
  const look4=()=>{if(reg&&navigator.onLine!==false&&Date.now()-asked>60000){asked=Date.now();reg.update().catch(()=>{})}};
  sw.addEventListener('controllerchange',()=>{if(!had)return;newer=true;if(!src||performance.now()-born<15000)swap();else if(!NAT)toast(t('verWait'))});
  sw.register('/sw.js',{updateViaCache:'none'}).then(r=>{reg=r;look4()}).catch(()=>{});
  document.addEventListener('visibilitychange',()=>{if(!document.hidden){swap();look4()}}); setInterval(()=>{if(!document.hidden){if(!src)swap();if(Date.now()-asked>1800000)look4()}},5000);
}
}
