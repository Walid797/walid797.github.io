// stand-in for Google and Facebook, for tests only. who = next person who signs in
const http=require('http'),zlib=require('zlib');
const px=c=>{ // tiny valid png, one colour
 const crc=b=>{let c=~0;for(const x of b){c^=x;for(let k=0;k<8;k++)c=c>>>1^(c&1?0xedb88320:0)}return ~c>>>0},ch=(t,d)=>{const l=Buffer.alloc(4),k=Buffer.alloc(4),b=Buffer.concat([Buffer.from(t),d]);l.writeUInt32BE(d.length);k.writeUInt32BE(crc(b));return Buffer.concat([l,b,k])};
 const h=Buffer.from([0,0,0,8,0,0,0,8,8,2,0,0,0]),row=Buffer.concat([Buffer.from([0]),...Array(8).fill(Buffer.from(c))]);return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),ch('IHDR',h),ch('IDAT',zlib.deflateSync(Buffer.concat(Array(8).fill(row)))),ch('IEND',Buffer.alloc(0))])};
const F=exports.F={who:null,deny:false,badNonce:false,pics:{},codes:{},seen:[]};
exports.listen=port=>http.createServer(async(q,s)=>{let b='';for await(const c of q)b+=c;const u=new URL(q.url,'http://x'),me='http://localhost:'+port,j=(o,c=200)=>{s.writeHead(c,{'content-type':'application/json'});s.end(JSON.stringify(o))};F.seen.push(u.pathname);
 if(u.pathname==='/auth'){const r=new URL(u.searchParams.get('redirect_uri'));r.searchParams.set('state',u.searchParams.get('state'));if(F.deny)r.searchParams.set('error','access_denied');else{const c='c'+Math.random();F.codes[c]={w:F.who,n:u.searchParams.get('nonce'),ch:u.searchParams.get('code_challenge')};r.searchParams.set('code',c)}s.writeHead(302,{location:r.href});return s.end()}
 if(u.pathname==='/token'){const p=q.method==='POST'?new URLSearchParams(b):u.searchParams;if(p.get('grant_type')==='refresh_token')return j({access_token:p.get('refresh_token')});const x=F.codes[p.get('code')];delete F.codes[p.get('code')];if(!x||p.get('client_secret')!=='test-secret')return j({},400);
  if(x.ch&&require('crypto').createHash('sha256').update(p.get('code_verifier')||'').digest('base64url')!==x.ch)return j({},400);
  const e=o=>Buffer.from(JSON.stringify(o)).toString('base64url');return j({access_token:x.w.sub,refresh_token:x.w.sub,id_token:'a.'+e({iss:'https://accounts.google.com',aud:'test-id',sub:x.w.sub,given_name:x.w.name,picture:me+'/pic/'+x.w.sub,nonce:F.badNonce?'x':x.n,exp:Date.now()/1000+600})+'.b'})}
 if(u.pathname==='/info'){const id=q.headers.authorization.slice(7);return j({sub:id,given_name:'Changed',picture:me+'/pic/'+id})}
 if(u.pathname==='/fb/me'){const id=u.searchParams.get('access_token');return j({id,first_name:F.names[id],picture:{data:{url:me+'/pic/'+id,is_silhouette:false}}})}
 if(/^\/fb\/.+\/picture$/.test(u.pathname)){F.fbpic=(F.fbpic||0)+1;return j({data:{url:me+'/pic/'+u.pathname.split('/')[2],is_silhouette:false}})}
 if(u.pathname.startsWith('/pic/')){s.writeHead(200,{'content-type':'image/png'});return s.end(px(F.pics[u.pathname.slice(5)]||[200,80,60]))} j({},404)}).listen(port);F.names={};
