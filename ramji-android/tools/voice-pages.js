// real pages of the site at a table with the app; driven line by line by VoiceTest. Needs Playwright.
const fs=require('fs'),os=require('os'),rl=require('readline'),{chromium}=require('playwright');
const phone=async b=>{const c=await b.newContext({viewport:{width:390,height:780},hasTouch:true,isMobile:true,permissions:['clipboard-write','microphone']});c.setDefaultTimeout(9000);const p=await c.newPage();p.on('pageerror',e=>console.log('page error',e.message));return p};
const BASE=process.argv[2],P={},BR=[];
const wav=hz=>{const f=os.tmpdir()+`/ramji-tone-${hz}-${process.pid}.wav`,n=48000*2,w=Buffer.alloc(44+n*2);w.write('RIFF',0);w.writeUInt32LE(36+n*2,4);w.write('WAVEfmt ',8);w.writeUInt32LE(16,16);w.writeUInt16LE(1,20);w.writeUInt16LE(1,22);w.writeUInt32LE(48000,24);w.writeUInt32LE(96000,28);w.writeUInt16LE(2,32);w.writeUInt16LE(16,34);w.write('data',36);w.writeUInt32LE(n*2,40);for(let i=0;i<n;i++)w.writeInt16LE(Math.round(14000*Math.sin(2*Math.PI*hz*i/48000)),44+i*2);fs.writeFileSync(f,w);return f};
const go={
 async open(n,hz,mode){const b=await chromium.launch({args:['--use-fake-device-for-media-stream','--use-fake-ui-for-media-stream','--use-file-for-fake-audio-capture='+wav(+hz),'--autoplay-policy=no-user-gesture-required','--disable-features=WebRtcHideLocalIpsWithMdns']});BR.push(b);const p=P[n]=await phone(b,n);await p.addInitScript(m=>{localStorage.setItem('ramji-lang','"en"');window.PC=[];window.IN={};window.POKE=0;
  const O=RTCPeerConnection;window.RTCPeerConnection=function(c){const x=new O(m==='relay'?{iceServers:[],iceTransportPolicy:'relay'}:c);PC.push(x);x.addEventListener('track',e=>tone(new MediaStream([e.track])));x.addEventListener('datachannel',e=>e.channel.addEventListener('message',()=>POKE++));const d=x.createDataChannel.bind(x);x.createDataChannel=(...a)=>{const c=d(...a);c.addEventListener('message',()=>POKE++);return c};return x};
  const put=(d,sr)=>{let best=0,hz=0,e=0;for(const v of d)e+=v*v;if(Math.sqrt(e/d.length)<.02)return;for(const f of [500,800,1100,1700]){let a=0,b=0;for(let i=0;i<d.length;i++){a+=d[i]*Math.cos(2*Math.PI*f*i/sr);b+=d[i]*Math.sin(2*Math.PI*f*i/sr)}const q=Math.hypot(a,b)*2/d.length;if(q>best){best=q;hz=f}}if(best>.02)IN[hz]=(IN[hz]||0)+1};
  const tone=st=>{const a=new AudioContext(),s=a.createMediaStreamSource(st),n=a.createScriptProcessor(4096,1,1);n.onaudioprocess=e=>put(e.inputBuffer.getChannelData(0),a.sampleRate);s.connect(n);n.connect(a.destination)};
  const g=navigator.mediaDevices.getUserMedia.bind(navigator.mediaDevices);navigator.mediaDevices.getUserMedia=()=>g({audio:{echoCancellation:false,noiseSuppression:false,autoGainControl:false}});
  const st=AudioBufferSourceNode.prototype.start;AudioBufferSourceNode.prototype.start=function(){const b=this.buffer;if(b&&b.sampleRate===24000)put(b.getChannelData(0),24000);return st.apply(this,arguments)}},mode)},
 async create(n){const p=P[n];await p.goto(BASE);await p.click('#gbtn');await p.click('#create');await p.click('#mk');await p.waitForFunction(()=>document.getElementById('link').textContent.includes('/t/'));return (await p.textContent('#link')).split('/t/')[1]},
 async join(n,c){const p=P[n];await p.goto(BASE+'/t/'+c);await p.click('#gbtn')},
 async bot(n){await P[n].click('[data-pc]')},
 async play(n){await P[n].waitForSelector('body.play');await P[n].touchscreen.tap(190,300)},
 async mic(n){await P[n].click('#mic')},
 async info(n){return JSON.stringify(await P[n].evaluate(()=>({pc:PC.map(x=>x.connectionState).join(),hz:IN,poke:POKE,mics:document.querySelectorAll('.seat.mic').length,note:document.getElementById('note')?.textContent})))},
 async clear(n){await P[n].evaluate(()=>{for(const k in IN)delete IN[k];POKE=0})},
 async bye(){for(const b of BR)await b.close();process.exit(0)}};
rl.createInterface({input:process.stdin}).on('line',async l=>{const [c,...a]=l.trim().split(' ');try{console.log('= '+(await go[c](...a)||''))}catch(e){console.log('! '+e.message.replace(/\n/g,' ').slice(0,300))}}).on('close',()=>process.exit(0));
