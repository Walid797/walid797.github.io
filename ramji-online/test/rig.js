// prepared solo games: node side builds a legal room state, the page loads it from storage
const R=require('../public/engine.js');
exports.rig=(kind,o={})=>{for(let n=0;n<200000;n++){const now=Date.now(),r=R.room();R.sit(r,0,{name:'Walid',want:1});R.addBot(r,1,now);R.addBot(r,2,now);r.tot=o.tot||[0,0,0];r.dealer=0;
 R.seated(r,now-2200);const D0=r;R.advance(r,now);if(r.phase==='lobby')continue;
 if(kind==='four'&&r.phase==='rest'&&(o.p===undefined||r.D.four===o.p))return r;
 if(kind==='hammer'&&r.phase==='build'){const z=R.score(r.D.all.map(R.arrange),0);if(z.hammer===(o.p||0))return r}
 if(kind==='build'&&r.phase==='build')return r}};
exports.load=async(p,B,r,lang='en')=>{await p.goto(B+'/manifest.webmanifest');await p.evaluate(([r,l])=>{const d=Date.now()-r.roundAt;localStorage.setItem('ramji-me','{"name":"Walid","look":1}');localStorage.setItem('ramji-lang',JSON.stringify(l));localStorage.setItem('ramji-solo',JSON.stringify({at:Date.now()-d,r}))},[r,lang]);await p.goto(B)};
