'use strict';
/* صداهای بازی: ضبط واقعی (همه با اجازه CC0، از Freesound/FSD50K؛ فهرست در README). a = صداهای کوتاه، b = صداهای دراز.
   تا رسیدن فایل‌ها، یا اگر گوشی نتواند بازشان کند، صدای ساختگی پیشین پخش می‌شود. play(ctx,out,name,t,n) */
const RamjiSfx=(()=>{
  const noise=new WeakMap(), R=(a,b)=>a+Math.random()*(b-a);
  const hiss=c=>{let b=noise.get(c);if(!b){b=c.createBuffer(1,c.sampleRate,c.sampleRate);const d=b.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1;noise.set(c,b)}return b};
  const env=(c,o,t,a,v,len)=>{const g=c.createGain();g.gain.setValueAtTime(.0001,t);g.gain.exponentialRampToValueAtTime(v,t+a);g.gain.exponentialRampToValueAtTime(.0001,t+a+len);g.connect(o);return g};
  /* کشیده شدن کاغذ: نویز از صافی باند می‌گذرد */
  const paper=(c,o,t,{f=2600,to=f,q=.8,a=.004,len=.06,v=.3,type='bandpass'})=>{const s=c.createBufferSource(),b=c.createBiquadFilter();s.buffer=hiss(c);s.loop=true;b.type=type;b.Q.value=q;b.frequency.setValueAtTime(f,t);b.frequency.exponentialRampToValueAtTime(to,t+a+len);s.connect(b);b.connect(env(c,o,t,a,v,len));s.start(t,R(0,.8));s.stop(t+a+len+.02)};
  const tone=(c,o,t,{f,to=f,len=.3,v=.2,a=.004,type='sine'})=>{const s=c.createOscillator();s.type=type;s.frequency.setValueAtTime(f,t);if(to!==f)s.frequency.exponentialRampToValueAtTime(to,t+len);s.connect(env(c,o,t,a,v,len));s.start(t);s.stop(t+a+len+.02)};
  const bell=(c,o,t,f,v=.16,len=.7)=>{tone(c,o,t,{f,v,len});tone(c,o,t,{f:f*2.01,v:v*.35,len:len*.6});tone(c,o,t,{f:f*3.98,v:v*.12,len:len*.3})};
  const SC=[523.25,587.33,659.25,783.99,880];
  const S={
    slide(c,o,t){const k=R(.88,1.14);paper(c,o,t,{f:3400*k,to:1500*k,len:.075,a:.012,v:.34});paper(c,o,t+.062,{f:2100*k,q:1.4,a:.002,len:.022,v:.3})},
    pick(c,o,t){const k=R(.9,1.1);paper(c,o,t,{f:3000*k,to:4600*k,len:.045,a:.008,v:.2})},
    snap(c,o,t){const k=R(.9,1.1);paper(c,o,t,{f:2300*k,q:.9,a:.001,len:.032,v:.62});tone(c,o,t,{f:190*k,to:90,len:.05,v:.3,a:.001})},
    flip(c,o,t){S.slide(c,o,t);S.snap(c,o,t+.085)},
    riffle(c,o,t){for(let i=0;i<26;i++)paper(c,o,t+i*.0155+R(0,.005),{f:R(2400,4200),q:1.6,a:.001,len:.014,v:.16+.16*i/26});S.snap(c,o,t+.47)},
    spread(c,o,t){paper(c,o,t,{f:1500,to:3900,a:.09,len:.42,v:.2});for(let i=0;i<20;i++)paper(c,o,t+.03+i*.021,{f:R(2600,4400),q:2,a:.001,len:.011,v:.09})},
    good(c,o,t){bell(c,o,t,783.99,.07,.28)},
    ready(c,o,t){bell(c,o,t,587.33,.1,.3);bell(c,o,t+.09,880,.1,.4)},
    win(c,o,t,n=0){const f=SC[Math.min(n,4)];bell(c,o,t,f,.15);bell(c,o,t+.085,f*1.5,.13,.8)},
    lose(c,o,t){tone(c,o,t,{f:392,to:370,len:.22,v:.13,type:'triangle'});tone(c,o,t+.2,{f:294,to:262,len:.42,v:.14,type:'triangle'})},
    hammer(c,o,t){tone(c,o,t,{f:130,to:34,len:.75,v:.95,a:.002});paper(c,o,t,{f:900,to:140,q:.5,a:.001,len:.32,v:.7,type:'lowpass'});[523,1187,1741,2630].forEach((f,i)=>tone(c,o,t,{f,len:.9-i*.17,v:.12/(1+i*.5),a:.001}));tone(c,o,t+.19,{f:78,to:36,len:.4,v:.35})},
    four(c,o,t){[523.25,659.25,783.99,1046.5].forEach((f,i)=>bell(c,o,t+i*.13,f,.15,.9));[523.25,659.25,783.99].forEach(f=>tone(c,o,t+.56,{f:f/2,len:1.1,v:.09,a:.03,type:'triangle'}));paper(c,o,t+.52,{f:5200,to:8200,a:.05,len:.7,v:.06})},
    end(c,o,t){[392,523.25,659.25,783.99,1046.5].forEach((f,i)=>bell(c,o,t+[0,.14,.28,.42,.62][i],f,.15,i===4?1.5:.6));[261.6,329.6,392].forEach(f=>tone(c,o,t+.62,{f,len:1.4,v:.08,a:.04,type:'triangle'}))},
    tick(c,o,t){tone(c,o,t,{f:1250,to:900,len:.03,v:.16,a:.001})},
    pop(c,o,t){tone(c,o,t,{f:420,to:820,len:.075,v:.17,a:.004})},
    count(c,o,t){tone(c,o,t,{f:1046.5,len:.07,v:.1,a:.002})}
  };
  /* بلندی هر صدا برای بلندگوی کوچک گوشی */
  const G={slide:3.2,pick:5,snap:2.8,flip:1.5,spread:2.4,good:4.5,ready:1.6,win:1.4,lose:1.6,tick:3.5,pop:3.2,count:4};
  const IX={"cut":[["a",0.03,0.45],["a",0.51,0.41]],"deal":[["a",0.95,0.42],["a",1.4,0.44],["a",1.87,0.43],["a",2.3299,0.42],["a",2.7799,0.4],["a",3.2099,0.36],["a",3.5999,0.34],["a",3.9699,0.37]],"flip":[["a",4.3699,0.43],["a",4.8299,0.38],["a",5.2399,0.34],["a",5.6098,0.34],["a",5.9798,0.37],["a",6.3798,0.31]],"owner":[["a",6.7198,1.01],["a",7.7598,1.51]],"gather":[["a",9.2998,0.53],["a",9.8598,0.54]],"ready":[["a",10.4298,0.48],["a",10.9398,0.47],["a",11.4398,0.49]],"win":[["a",11.9597,0.575],["a",12.5648,0.83],["a",13.4247,0.72],["a",14.1747,1.09]],"minus":[["a",15.2947,1.65]],"four":[["b",0.03,3.85]],"hammer":[["a",16.9747,0.842]],"cheer":[["b",3.91,3.5]],"end":[["b",7.44,5.18]],"prize":[["b",12.65,2.53]],"tick":[["a",17.8467,0.145],["a",18.0217,0.145],["a",18.1967,0.145],["a",18.3717,0.145]],"timeup":[["b",15.21,1.49]],"emoji":[["a",18.5467,0.31]],"message":[["a",18.8867,0.18]],"request":[["b",16.73,1.51]],"seat":[["a",19.0967,0.72]],"leave":[["a",19.8467,0.88]],"bet":[["a",20.7567,0.69]],"refund":[["a",21.4767,0.44]],"gift":[["b",18.27,0.92]],"buy":[["b",19.2199,1.04]],"wear":[["a",21.9467,0.44]],"valid":[["a",22.4167,0.36]],"lose":[["a",22.8067,1.36]],"riffle":[["a",24.1967,0.93],["a",25.1567,0.95],["a",26.1367,0.91],["a",27.0766,0.89],["a",27.9966,0.91]],"place":[["a",28.9366,0.25],["a",29.2166,0.26],["a",29.5066,0.24],["a",29.7766,0.25]],"pick":[["a",30.0566,0.28],["a",30.3666,0.27],["a",30.6665,0.27],["a",30.9665,0.29]],"tap":[["a",31.2865,0.45],["a",31.7665,0.41]],"bridge":[["a",32.2065,0.77],["a",33.0065,0.85],["a",33.8864,0.7]],"spread":[["a",34.6164,1.28]],"wave":[["a",35.9264,0.89],["a",36.8464,0.78]],"bloom":[["a",37.6564,0.82]],"swirl":[["a",38.5064,0.85]],"sort":[["a",39.3864,0.97]],"clear":[["a",40.3864,0.46],["a",40.8764,0.68]],"count":[["a",41.5864,0.19]]};
  const OLD={deal:'slide',place:'snap',tap:'snap',bridge:'riffle',wave:'spread',cut:'slide',bloom:'spread',swirl:'spread',gather:'slide',sort:'spread',clear:'slide',valid:'good',owner:'good',minus:'lose',emoji:'pop',message:'pop',request:'pop',bet:'good',refund:'slide',wear:'good',gift:'good',buy:'good',cheer:'',prize:'',timeup:'ready',seat:'pick',leave:'slide'};
  const BUF={}, turn={}, PAN=[0,.38,-.38]; let asked=false;
  /* کارت‌ها: هر بار نمونه‌ای دیگر با زیر و بمی کمی متفاوت، مثل دست واقعی */
  const CARD=new Set(['deal','flip','place','pick','tap','cut','gather','riffle','bridge','sort','clear']), SIDE=new Set(['deal','flip','gather','ready']), FIX=new Set(['cut','tick']);
  const dec=(c,b)=>new Promise((ok,no)=>{const p=c.decodeAudioData(b,ok,no);if(p&&p.catch)p.catch(no)});
  const load=async c=>{if(asked)return;asked=true;let bad=0;for(const [k,u] of [['a','/i/snd-a3.flac'],['b','/i/snd-b3.mp3']])if(!BUF[k])try{const r=await fetch(u);if(!r.ok)throw 0;BUF[k]=await dec(c,await r.arrayBuffer())}catch(e){bad=1}if(bad){asked=false;setTimeout(()=>load(c),45000)}};
  const rec=(c,o,name,t,n)=>{const l=IX[name];if(!l||!BUF[l[0][0]])return false;
    let i=0;if(l.length>1){i=FIX.has(name)?n%l.length:Math.floor(Math.random()*(l.length-1));if(!FIX.has(name)&&i>=(turn[name]??-1)&&turn[name]!==undefined)i++;i%=l.length;turn[name]=i}
    const [k,at,len]=l[i],s=c.createBufferSource(),g=c.createGain(),card=CARD.has(name);s.buffer=BUF[k];const q=card?R(.95,1.06):1;s.playbackRate.value=q;g.gain.value=(card?R(.82,1.08):1)*VOL*(LV[name]||1);s.connect(g);
    let e=g;if(SIDE.has(name)&&PAN[n]&&c.createStereoPanner){e=c.createStereoPanner();e.pan.value=PAN[n];g.connect(e)}e.connect(o);s.start(t,at,len);return true};
  const VOL=1.17, LV={};
  /* خروجی: فشرده‌ساز نرم و پس از آن سقف نرم؛ چند صدای همزمان هم خش نمی‌اندازد */
  const out=c=>{const b=c.createGain(),z=c.createDynamicsCompressor(),h=c.createGain(),w=c.createWaveShaper(),N=2049,v=new Float32Array(N);z.threshold.value=-5;z.knee.value=4;z.ratio.value=4;z.attack.value=.002;z.release.value=.12;h.gain.value=.25;
    for(let i=0;i<N;i++){const x=(i/(N-1)*2-1)*4*.72,a=Math.abs(x);v[i]=a<.6?x:Math.sign(x)*(.6+.32*Math.tanh((a-.6)/.32))}w.curve=v;b.connect(z);z.connect(h);h.connect(w);w.connect(c.destination);return b};
  return {names:Object.keys(IX),load,out,ready:()=>!!(BUF.a&&BUF.b),play(c,o,name,t,n=0){if(rec(c,o,name,t,n))return 'rec';const m=OLD[name]===undefined?name:OLD[name];if(!S[m])return '';const g=c.createGain();g.gain.value=(G[m]||1)*.8;g.connect(o);S[m](c,g,t,n);return 'made'}};
})();
