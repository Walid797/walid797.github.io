// four of a kind: fours, two other ranks, order between two players, how often, view
const R=require('../public/engine.js');let n=0,bad=0;const ck=(c,m)=>{n++;if(!c){bad++;console.log('FAIL',m)}};
const all4=v=>[0,1,2,3].map(s=>s*13+v-2), fill=(l,not,size)=>{const o=[...l];for(const v of [2,3,4,5,6,7,8,9,10,11,12,13,14])for(let s=0;s<3&&o.length<size;s++){const c=s*13+v-2;if(!o.includes(c)&&!not.includes(v))o.push(c)}return o.slice(0,size)};
const vs=l=>l.map(R.V).join();
ck(vs(R.fours(fill(all4(4),[4],17)))==='4,4,4,4','four 4s');
for(let a=2;a<15;a++)for(let b=2;b<a;b++){const h=R.fours(R.shuffle(fill([...all4(a),...all4(b)],[a,b],18)));if(a===4||b===4)ck(vs(h)==='4,4,4,4','with 4s '+a+' '+b);else ck(vs(h)===[a,a,a,a,b,b,b,b].join()&&new Set(h).size===8,'two ranks '+a+' '+b)}
for(let a=2;a<15;a++)if(a!==4)ck(R.fours(fill(all4(a),[a],17)).length===0,'one rank alone is nothing '+a);
ck(R.fours(fill([...all4(14),...all4(5).slice(0,3)],[14,5],17)).length===0,'four and three is nothing');
ck(R.fours(fill([...all4(14),...all4(9),...all4(6)],[14,9,6],17)).length===8,'three ranks: two shown');
const A=fill([...all4(14),...all4(5)],[14,5,4,13,9],14),F=fill(all4(4),[4,14,5,13,9],12),K=[...all4(13),...all4(9)],E=[];
for(let d=0;d<3;d++){ck(R.fourOf([A,F,E],d)===1&&R.fourOf([F,A,E],d)===0&&R.fourOf([E,K,F],d)===2,'four 4s first '+d);const first=[1,2,3].map(k=>(d+k)%3).find(i=>i<2);ck(R.fourOf([A,K,E],d)===first,'then first in turn '+d);ck(R.fourOf([E,E,E],d)===-1&&R.fourOf([E,E,A],d)===2,'none/one '+d)}
// played through a room
let c4=0,c2=0,both=0,N=60000;for(let i=0;i<N;i++){const D=R.deal(i%3),o=D.all.map(g=>R.fours(g).length);if(D.four>=0)o[D.four]===4?c4++:c2++;if(o.filter(Boolean).length>1)both++;const w=D.all.findIndex(g=>g.filter(c=>R.V(c)===4).length===4);ck(w<0?(D.four<0||o[D.four]===8):D.four===w,'same as before for 4s')}
let seen=0;for(let i=0;i<4000000&&seen<12;i++){const r=R.room();R.sit(r,0,{name:'a',tok:'x'});R.sit(r,1,{name:'b',tok:'y'});R.sit(r,2,{name:'c',tok:'z'});R.seated(r,0);R.advance(r,3000);if(r.D.four<0||R.fours(r.D.all[r.D.four]).length!==8)continue;seen++;
 const p=r.D.four;ck(r.phase==='rest'&&r.res.k==='four'&&r.res.p===p&&r.res.s.every((x,k)=>x===(k===p?15:0))&&r.fo[p]===1&&r.tot[p]===15,'round ends, 15 points');
 for(let k=0;k<3;k++){const v=R.view(r,k,3000);ck(v.r.four.p===p&&v.r.four.c.length===8&&v.r.four.c.every(c=>r.D.all[p].includes(c))&&v.r.got.length===17&&!JSON.stringify(v).includes('"all"'),'view shows the eight cards only')}}
ck(seen===12,'found '+seen);
console.log({checks:n,bad,four4s:(c4/N*100).toFixed(2)+'%',twoRanks:(c2/N*100).toFixed(2)+'%',two_players:both+' of '+N});
