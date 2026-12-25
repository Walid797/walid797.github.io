'use strict';
/* نمونه آزمایشی: آیا گوشی‌ها بدون انترنت، روی یک هات‌سپات، مستقیم به هم وصل می‌شوند؟
   راه: WebRTC. مشخصات اتصال با دو کد QR رد و بدل می‌شود، پس هیچ سروری در کار نیست. فقط اتصال را می‌سنجد؛ بازی هنوز روی آن نیست */
(()=>{
const R=window.Ramji, $=id=>document.getElementById(id), M=$('m'), LS=k=>{try{return JSON.parse(localStorage.getItem(k))}catch(e){return null}}, fa=LS('ramji-lang')!=='en', n=x=>fa?String(x).replace(/\d/g,d=>'۰۱۲۳۴۵۶۷۸۹'[d]):String(x);
document.documentElement.lang=fa?'fa':'en'; document.documentElement.dir=fa?'rtl':'ltr';
const T=fa?{h:'آزمایش بازی بدون انترنت',p:'این صفحه فقط می‌سنجد که گوشی‌های شما بدون انترنت به هم وصل می‌شوند یا نه. بازی هنوز اینجا نیست.',s:['وقتی انترنت دارید، این صفحه را در هر دو گوشی باز کنید تا «آماده است» را ببینید.','در یک گوشی هات‌سپات را روشن کنید. گوشی دیگر به وای‌فای آن وصل شود.','دیتای موبایل را در هر دو گوشی خاموش کنید.','گوشی‌ای که هات‌سپات دارد «میزبان» و گوشی دیگر «مهمان» را بزند.'],rdy:'✓ آماده است؛ بدون انترنت هم باز می‌شود',prep:'در حال آماده شدن…',nrdy:'هنوز آماده نیست. با انترنت یک بار دیگر باز کنید.',host:'من میزبان هستم',guest:'من مهمان هستم',cam:'دوربین باز نشد. اجازه دوربین را بدهید و دوباره بزنید. دوربین فقط برای خواندن کد است و تصویری نگه داشته نمی‌شود.',h1:'۱. مهمان این کد را بخواند',h1p:'وقتی گوشی مهمان کد خودش را نشان داد، دکمه پایین را بزنید.',h2:'۲. کد مهمان را بخوانید',scan:'خواندن کد مهمان',g1:'۱. کد میزبان را بخوانید',g2:'۲. این کد را به میزبان نشان دهید',g2p:'همین صفحه را باز نگه دارید تا وصل شود.',aim:'دوربین را برابر کد بگیرید.',wrong:'این کد برای این قدم نیست.',con:'در حال وصل شدن…',fail:'وصل نشد',failp:'هر دو گوشی باید روی همان هات‌سپات باشند. از این صفحه عکس بگیرید و بفرستید، بعد دوباره امتحان کنید.',on:'✓ وصل شد، بدون سرور',lost:'اتصال قطع شد',ping:(a,b)=>`رفت و برگشت: ${a} هزارم ثانیه · بیشترین: ${b}`,got:(a,b)=>`رسیده: ${a} از ${b} پیام`,time:s=>`زمان: ${s} ثانیه`,send:'یک کارت بفرست',cards:'کارت‌هایی که رسید',good:'نتیجه خوب است: یک دقیقه بدون قطعی کار کرد. از این صفحه عکس بگیرید.',more:'مهمان دوم را هم وصل کن',again:'از اول',back:'برگشت به بازی',peer:i=>`گوشی ${n(i)}`,net:'انترنت'}:
{h:'No-internet play test',p:'This page only checks whether your phones can connect without internet. The game is not here yet.',s:['While you have internet, open this page on both phones until it says “Ready”.','Turn on the hotspot on one phone. Connect the other phone to it.','Turn off mobile data on both phones.','The hotspot phone taps “Host”, the other taps “Guest”.'],rdy:'✓ Ready; opens without internet too',prep:'Getting ready…',nrdy:'Not ready yet. Open it once more with internet.',host:'I am the host',guest:'I am a guest',cam:'The camera did not open. Allow the camera and tap again. It only reads the code; no picture is kept.',h1:'1. The guest scans this code',h1p:'When the guest’s phone shows its own code, tap the button below.',h2:'2. Scan the guest’s code',scan:'Scan the guest’s code',g1:'1. Scan the host’s code',g2:'2. Show this code to the host',g2p:'Keep this page open until it connects.',aim:'Point the camera at the code.',wrong:'This code is not for this step.',con:'Connecting…',fail:'Did not connect',failp:'Both phones must be on the same hotspot. Take a screenshot of this page and send it, then try again.',on:'✓ Connected, without a server',lost:'Connection lost',ping:(a,b)=>`Round trip: ${a} ms · highest: ${b}`,got:(a,b)=>`Arrived: ${a} of ${b} messages`,time:s=>`Time: ${s} s`,send:'Send a card',cards:'Cards that arrived',good:'Good result: one minute without a break. Take a screenshot of this page.',more:'Connect a second guest',again:'Start over',back:'Back to the game',peer:i=>`Phone ${i}`,net:'internet'};
const el=(t,x,c)=>{const e=document.createElement(t);if(x!==undefined)e.textContent=x;if(c)e.className=c;return e}, btn=(x,c,f)=>{const b=el('button',x,c);b.onclick=f;return b}, page=(...l)=>{M.replaceChildren(...l.filter(Boolean));scrollTo(0,0)};
/* ---- کد: فقط چیزهای لازم SDP، تا QR درشت و خوانا بماند ---- */
const b64=b=>btoa(String.fromCharCode(...b)).replace(/\+/g,'-').replace(/\//g,'_').replace(/=/g,''), un=s=>Uint8Array.from(atob(s.replace(/-/g,'+').replace(/_/g,'/')),c=>c.charCodeAt(0));
function pack(sdp,k,id){
  const g=r=>(r.exec(sdp)||[])[1]||'', fp=g(/a=fingerprint:sha-256 ([0-9A-F:]+)/i).split(':').map(h=>parseInt(h,16)), seen=new Set();
  for(const m of sdp.matchAll(/a=candidate:\S+ 1 udp \d+ (\S+) (\d+) typ host/gi))seen.add(m[1]+'~'+m[2]);
  const l=[...seen].sort((a,b)=>rank(a)-rank(b)).slice(0,5); return ['RL1',k,id,g(/a=ice-ufrag:(\S+)/),g(/a=ice-pwd:(\S+)/),b64(fp),l.join(',')].join('|');
}
const rank=a=>/^\d+\./.test(a)?/^(192\.168|172\.|10\.)/.test(a)?0:1:/\.local~/.test(a)?2:3;
function open(s){const p=String(s).split('|');if(p.length!==7||p[0]!=='RL1'||!/^[oa]$/.test(p[1])||!/^[\w+/=-]{4,256}$/.test(p[3])||!/^[\w+/=-]{22,256}$/.test(p[4])||!/^[\w-]{43}$/.test(p[5]))return null;
  const c=p[6].split(',').filter(Boolean).map(x=>x.split('~')).filter(x=>/^[\w.:-]{3,64}$/.test(x[0])&&+x[1]>0&&+x[1]<65536); return {k:p[1],id:p[2],u:p[3],w:p[4],f:p[5],c}}
const sdp=(o,cand)=>['v=0','o=- 1 2 IN IP4 127.0.0.1','s=-','t=0 0','a=group:BUNDLE 0','m=application 9 UDP/DTLS/SCTP webrtc-datachannel','c=IN IP4 0.0.0.0','a=ice-ufrag:'+o.u,'a=ice-pwd:'+o.w,'a=fingerprint:sha-256 '+[...un(o.f)].map(b=>b.toString(16).padStart(2,'0').toUpperCase()).join(':'),'a=setup:'+(o.k==='o'?'actpass':'active'),'a=mid:0','a=sctp-port:5000','a=max-message-size:262144',...(cand?o.c.map(([a,p],i)=>`a=candidate:${i+1} 1 udp ${2122260223-i*1000} ${a} ${p} typ host`):[]),''].join('\r\n');
const drawQr=s=>{const q=qrcode(0,'L');q.addData(s);q.make();const N=q.getModuleCount(),k=6,c=document.createElement('canvas');c.width=c.height=(N+8)*k;const x=c.getContext('2d');x.fillStyle='#fff';x.fillRect(0,0,c.width,c.width);x.fillStyle='#000';for(let i=0;i<N;i++)for(let j=0;j<N;j++)if(q.isDark(i,j))x.fillRect((j+4)*k,(i+4)*k,k,k);const d=el('div',undefined,'qr');d.id='qr';d.append(c);return d};
/* ---- دوربین. پیش از ساختن اتصال باز می‌شود: با این اجازه، مرورگر نشانی واقعی وای‌فای را می‌دهد (نه نام .local که روی هات‌سپات پیدا نمی‌شود) ---- */
let cam=null; const eye=async()=>{if(cam&&cam.active)return cam;return cam=await navigator.mediaDevices.getUserMedia({audio:false,video:{facingMode:'environment',width:{ideal:1280},height:{ideal:720}}})}, shut=()=>{if(cam)cam.getTracks().forEach(t=>t.stop());cam=null};
let reader=0;
function scan(title,want,cb){
  const v=document.createElement('video'),s=el('p',T.aim); v.playsInline=true; v.muted=true; v.srcObject=cam; v.play().catch(()=>{}); page(el('h2',title),v,s,btn(T.again,'l',home));
  const c=document.createElement('canvas'),x=c.getContext('2d',{willReadFrequently:true}),my=++reader;
  const take=t=>{const o=open(t);if(!o||o.k!==want||want==='a'&&o.id!==ID){s.textContent=T.wrong;s.className='bad';return false}reader++;cb(o);return true}; LAN.read=take;
  (function look(){if(my!==reader)return;if(v.videoWidth){const m=Math.min(v.videoWidth,v.videoHeight),k=Math.min(640,m);c.width=c.height=k;x.drawImage(v,(v.videoWidth-m)/2,(v.videoHeight-m)/2,m,m,0,0,k,k);const r=jsQR(x.getImageData(0,0,k,k).data,k,k,{inversionAttempts:'dontInvert'});if(r&&r.data.startsWith('RL1')&&take(r.data))return}setTimeout(look,120)})();
}
/* ---- اتصال ---- */
let ID='', peers=[], role='', t0=0, tick=0, cards=[], lamp=null;
const gathered=pc=>pc.iceGatheringState==='complete'?0:new Promise(r=>{pc.addEventListener('icegatheringstatechange',()=>pc.iceGatheringState==='complete'&&r());setTimeout(r,4000)});
function peer(){const pc=new RTCPeerConnection({iceServers:[]}),p={pc,i:peers.length+(role==='h'?2:1),dc:null,on:false,was:false,rtt:0,max:0,sent:0,back:0,fail:'',info:'',t:0};pc.onconnectionstatechange=()=>{if(pc.connectionState==='failed'&&!p.on){if(role==='h'){p.fail=pc.connectionState;live()}}};return p}
function wire(p,dc){p.dc=dc;dc.onopen=()=>{p.on=p.was=true;p.t=Date.now();clearTimeout(p.to);shut();who(p);live()};dc.onclose=()=>{if(p.on){p.on=false;live()}};
  dc.onmessage=e=>{let d;try{d=JSON.parse(e.data)}catch(_){return}if(d.k==='p')return put(p,{k:'q',a:d.a});if(d.k==='q'){p.back++;p.rtt=Math.round(performance.now()-d.a);p.max=Math.max(p.max,p.rtt);return}if(d.k==='c'&&Number.isInteger(d.c)&&d.c>=0&&d.c<52){cards=[...cards.slice(-11),d.c];if(role==='h')peers.filter(q=>q!==p).forEach(q=>put(q,{k:'c',c:d.c}));live()}}}
const put=(p,o)=>{if(p.dc&&p.dc.readyState==='open')p.dc.send(JSON.stringify(o))};
async function who(p){try{const s=await p.pc.getStats();for(const r of s.values())if(r.type==='candidate-pair'&&r.nominated&&r.state==='succeeded'){const a=s.get(r.localCandidateId)||{},b=s.get(r.remoteCandidateId)||{};p.info=`${a.candidateType||'?'}/${b.candidateType||'?'}`}}catch(e){}live()}
const kinds=c=>c.split('|')[6].split(',').filter(Boolean).map(a=>/\.local~/.test(a)?'mDNS':/^\d/.test(a)?a.split('~')[0].replace(/\.\d+$/,'.x'):'IPv6').join(' ');
async function start(r){
  role=r; try{await eye()}catch(e){return home(T.cam)} if(navigator.wakeLock)navigator.wakeLock.request('screen').then(l=>lamp=l).catch(()=>{}); if(r==='h')invite();else scan(T.g1,'o',join)}
async function invite(){
  try{await eye()}catch(e){return home(T.cam)} const p=peer(); p.pend=true; ID=Math.random().toString(36).slice(2,6); wire(p,p.pc.createDataChannel('r')); await p.pc.setLocalDescription(await p.pc.createOffer()); await gathered(p.pc);
  const code=pack(p.pc.localDescription.sdp,'o',ID); LAN.code=code; p.mine=kinds(code); page(el('h2',T.h1),drawQr(code),el('p',T.h1p),btn(T.scan,'g',()=>scan(T.h2,'a',async o=>{p.theirs=kinds(['','','','','','',o.c.map(x=>x.join('~')).join(',')].join('|'));peers.push(p);wait(p);try{await p.pc.setRemoteDescription({type:'answer',sdp:sdp(o,true)})}catch(e){p.fail=e.name;live()}})),btn(T.again,'l',home));
}
/* مهمان نشانی میزبان را اول به مرورگر نمی‌دهد، چون جستجو پیش از خواندن کد دوم تمام می‌شود. میزبان سراغ مهمان می‌آید و مهمان هم کمی بعد سراغ میزبان */
async function join(o){
  const p=peer(); p.pc.ondatachannel=e=>wire(p,e.channel); peers=[p]; p.theirs=kinds(['','','','','','',o.c.map(x=>x.join('~')).join(',')].join('|'));
  try{await p.pc.setRemoteDescription({type:'offer',sdp:sdp(o,false)});await p.pc.setLocalDescription(await p.pc.createAnswer());await gathered(p.pc)}catch(e){p.fail=e.name;return live()}
  const code=pack(p.pc.localDescription.sdp,'a',o.id); LAN.code=code; p.mine=kinds(code); page(el('h2',T.g2),drawQr(code),el('p',T.g2p),btn(T.again,'l',home));
  p.to=setTimeout(()=>{if(!p.on)o.c.forEach(([a,q],i)=>p.pc.addIceCandidate({candidate:`candidate:${i+1} 1 udp ${2122260223-i*1000} ${a} ${q} typ host`,sdpMid:'0'}).catch(()=>{}))},12000);
}
const wait=p=>{p.to=setTimeout(()=>{if(!p.on){p.fail=p.pc.iceConnectionState;live()}},30000);live()};
function live(){
  if(!t0&&peers.some(p=>p.on)){t0=Date.now();tick=setInterval(()=>{peers.forEach(p=>{if(p.on){p.sent++;put(p,{k:'p',a:performance.now()})}});stat()},1000)}
  const send=btn(T.send,'g',()=>{const c=Math.floor(Math.random()*52);peers.forEach(p=>put(p,{k:'c',c}))}); page(el('h1',T.h),...peers.map(p=>{const d=el('div',undefined,'box');d.dataset.p=p.i;return d}),peers.some(p=>p.on)?send:null,(()=>{const d=el('div',undefined,'box');d.id='cs';d.hidden=!cards.length;const r=el('div',undefined,'cards');for(const c of cards){const v=R.V(c),s=R.S(c),e=el('span',({11:'J',12:'Q',13:'K',14:'A'}[v]||v)+'♠♥♣♦'[s]+'\uFE0E',s%2?'r':'');r.append(e)}d.append(el('b',T.cards),r);return d})(),role==='h'&&peers.length===1&&peers[0].on?btn(T.more,'',invite):null,btn(T.again,'l',home)); stat();
}
function stat(){for(const p of peers){const d=document.querySelector(`[data-p="${p.i}"]`);if(!d)continue;const s=p.t?Math.round((Date.now()-p.t)/1000):0; if(p.on)p.secs=s;
  d.replaceChildren(...[el('b',T.peer(p.i)+': '+(p.on?T.on:p.was?T.lost:p.fail?T.fail:T.con),p.on?'ok':p.fail||p.was?'bad':''),p.was?el('span',T.ping(n(p.rtt),n(p.max))):p.fail?el('span',T.failp):null,p.was?el('span',T.got(n(p.back),n(p.sent))+' · '+T.time(n(p.secs||0))):null,p.on&&s>=60&&p.back>=p.sent-3?el('b',T.good,'ok'):null,el('small',`${p.info||p.fail||''} · ${p.mine||''} → ${p.theirs||''} · ${T.net}: ${navigator.onLine?'?':'0'}`)].filter(Boolean))}}
/* ---- آماده برای بی‌انترنت ---- */
const NEED=['/lan','/lan.css','/lan.js','/lan-qr.js','/engine.js','/f/vazir-la.woff2','/f/vazir-ar.woff2'];
let ready=null; async function prep(){
  try{const c=await caches.open('ramji-lan-1'); if(navigator.onLine!==false)await Promise.all(NEED.map(async u=>{const r=await fetch(u,{cache:'no-cache'});if(!r.ok||r.redirected)throw 0;await c.put(u,r)})).catch(()=>{});
    const reg=await navigator.serviceWorker.register('/sw.js',{updateViaCache:'none'}); await navigator.serviceWorker.ready; ready=(await Promise.all(NEED.map(u=>c.match(u)))).every(Boolean)&&!!reg.active}catch(e){ready=false} paint()}
const paint=()=>{const e=$('rdy');if(e){e.textContent=ready===null?T.prep:ready?T.rdy:T.nrdy;e.className=ready===null?'':ready?'ok':'bad'}};
function home(err){
  reader++; shut(); clearInterval(tick); if(lamp){lamp.release().catch(()=>{});lamp=null} peers.forEach(p=>{clearTimeout(p.to);p.on=false;p.pc.close()}); peers=[]; t0=0; cards=[]; role='';
  const o=el('ol');T.s.forEach(x=>o.append(el('li',x))); const r=el('p');r.id='rdy'; const a=el('a',T.back);a.href='/'; page(el('h1',T.h),el('p',T.p),r,typeof err==='string'?el('p',err,'bad'):null,o,btn(T.host,'g',()=>start('h')),btn(T.guest,'',()=>start('g')),a); paint();
}
const LAN=window.LAN={code:'',read:null}; home(); prep();
})();
