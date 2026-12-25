'use strict';
/* صداهای بازی: همه همین‌جا ساخته می‌شود، هیچ فایل صوتی دانلود نمی‌شود. play(ctx,out,name,t,n) */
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
  return {names:Object.keys(S),play(c,o,name,t,n){const g=c.createGain();g.gain.value=G[name]||1;g.connect(o);S[name](c,g,t,n)}};
})();
