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
  const IX={"cut":[["a",0.03,0.3711],["a",0.4311,0.3695]],"deal":[["a",0.8305,0.2392],["a",1.0997,0.2361],["a",1.3658,0.2422],["a",1.6381,0.2741],["a",1.9422,0.2464],["a",2.2186,0.2243],["a",2.4729,0.2746]],"flip":[["a",2.7775,0.3333],["a",3.1408,0.3534],["a",3.5242,0.3289],["a",3.8832,0.3712]],"owner":[["a",4.2843,1.0457]],"gather":[["a",5.3601,0.5956]],"ready":[["a",5.9857,0.3946]],"win":[["a",6.4103,1.1592]],"minus":[["a",7.5996,0.6501]],"four":[["b",0.03,3.5905]],"hammer":[["a",8.2797,0.8349]],"cheer":[["b",3.6505,3.2108]],"end":[["b",6.8913,5.0836]],"prize":[["b",12.0049,1.9985]],"tick":[["a",9.1446,0.1884],["a",9.363,0.2088]],"timeup":[["b",14.0334,1.6333]],"emoji":[["a",9.6018,0.1615]],"message":[["a",9.7933,0.3282]],"request":[["b",15.6968,1.6631]],"seat":[["a",10.1516,0.6192]],"leave":[["a",10.8007,0.5748]],"bet":[["a",11.4056,0.3348]],"refund":[["a",11.7704,0.6105]],"gift":[["b",17.3898,1.344]],"buy":[["b",18.7639,1.7192]],"wear":[["a",12.4109,0.2511]],"valid":[["a",12.692,0.6415]],"lose":[["a",13.3635,1.0924]],"riffle":[["a",14.4859,0.68],["a",15.1959,0.72]],"place":[["a",15.9459,0.14],["a",16.1159,0.14],["a",16.2859,0.14]],"pick":[["a",16.4559,0.062],["a",16.5479,0.062],["a",16.6399,0.062],["a",16.7319,0.062]],"tap":[["a",16.8239,0.2],["a",17.0539,0.23]],"bridge":[["a",17.3139,0.71],["a",18.0539,0.7],["a",18.7839,0.58]],"spread":[["a",19.3939,0.84]],"wave":[["a",20.2639,0.8069]],"bloom":[["a",21.1008,0.76]],"swirl":[["a",21.8908,0.82]],"sort":[["a",22.7408,0.58]],"clear":[["a",23.3508,0.4]],"count":[["a",23.7808,0.12]]};
  const OLD={deal:'slide',place:'snap',tap:'snap',bridge:'riffle',wave:'spread',cut:'slide',bloom:'spread',swirl:'spread',gather:'slide',sort:'spread',clear:'slide',valid:'good',owner:'good',minus:'lose',emoji:'pop',message:'pop',request:'pop',bet:'good',refund:'slide',wear:'good',gift:'good',buy:'good',cheer:'',prize:'',timeup:'ready',seat:'pick',leave:'slide'};
  const BUF={}, turn={}, STEP=[1,9/8,5/4,3/2,5/3], PAN=[0,.38,-.38]; let asked=false;
  /* کارت‌ها: هر بار نمونه‌ای دیگر با زیر و بمی کمی متفاوت، مثل دست واقعی */
  const CARD=new Set(['deal','flip','place','pick','tap','cut','gather','riffle','bridge','sort','clear']), SIDE=new Set(['deal','flip','gather','ready']), FIX=new Set(['riffle','cut','tick']);
  const dec=(c,b)=>new Promise((ok,no)=>{const p=c.decodeAudioData(b,ok,no);if(p&&p.catch)p.catch(no)});
  const load=async c=>{if(asked)return;asked=true;let bad=0;for(const [k,u] of [['a','/i/snd-a2.flac'],['b','/i/snd-b2.mp3']])if(!BUF[k])try{const r=await fetch(u);if(!r.ok)throw 0;BUF[k]=await dec(c,await r.arrayBuffer())}catch(e){bad=1}if(bad){asked=false;setTimeout(()=>load(c),45000)}};
  const rec=(c,o,name,t,n)=>{const l=IX[name];if(!l||!BUF[l[0][0]])return false;
    let i=0;if(l.length>1){i=FIX.has(name)?n%l.length:Math.floor(Math.random()*(l.length-1));if(!FIX.has(name)&&i>=(turn[name]??-1)&&turn[name]!==undefined)i++;i%=l.length;turn[name]=i}
    const [k,at,len]=l[i],s=c.createBufferSource(),g=c.createGain(),card=CARD.has(name);s.buffer=BUF[k];const q=card?R(.95,1.06):name==='win'?STEP[Math.min(n,4)]:1;s.playbackRate.value=q;g.gain.value=(card?R(.82,1.08):1)*VOL*(LV[name]||1);s.connect(g);
    let e=g;if(SIDE.has(name)&&PAN[n]&&c.createStereoPanner){e=c.createStereoPanner();e.pan.value=PAN[n];g.connect(e)}e.connect(o);s.start(t,at,len);return true};
  const VOL=1.17, LV={tap:1.28,bridge:1.28,wave:1.28,bloom:1.28,swirl:1.28,sort:1.28,clear:1.28,count:2.3,pick:1.92,place:1.66,spread:1.15};
  /* خروجی: فشرده‌ساز نرم و پس از آن سقف نرم؛ چند صدای همزمان هم خش نمی‌اندازد */
  const out=c=>{const b=c.createGain(),z=c.createDynamicsCompressor(),h=c.createGain(),w=c.createWaveShaper(),N=2049,v=new Float32Array(N);z.threshold.value=-5;z.knee.value=4;z.ratio.value=4;z.attack.value=.002;z.release.value=.12;h.gain.value=.25;
    for(let i=0;i<N;i++){const x=(i/(N-1)*2-1)*4*.72,a=Math.abs(x);v[i]=a<.6?x:Math.sign(x)*(.6+.32*Math.tanh((a-.6)/.32))}w.curve=v;b.connect(z);z.connect(h);h.connect(w);w.connect(c.destination);return b};
  return {names:Object.keys(IX),load,out,ready:()=>!!(BUF.a&&BUF.b),play(c,o,name,t,n=0){if(rec(c,o,name,t,n))return 'rec';const m=OLD[name]===undefined?name:OLD[name];if(!S[m])return '';const g=c.createGain();g.gain.value=(G[m]||1)*.8;g.connect(o);S[m](c,g,t,n);return 'made'}};
})();
