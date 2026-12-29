// پاسخ‌های engine.js (مرجع) را می‌سازد تا آزمایش کاتلین با آن‌ها مقایسه کند.
// اجرا از ریشه ریپو:  node ramji-android/tools/make-vectors.js
'use strict';
const fs = require('fs'), path = require('path');
const R = require('../../ramji-online/public/engine.js');
const out = path.join(__dirname, '../engine/src/jvmTest/resources');
let seed = 20261229;
const rnd = n => { seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0; return Math.floor(seed / 4294967296 * n) };
const shuffled = a => { for (let i = a.length - 1; i > 0; i--) { const j = rnd(i + 1); [a[i], a[j]] = [a[j], a[i]] } return a };
const deck = () => shuffled([...Array(52).keys()]);
const hs = l => l.map(h => h.join(',')).join(';');
const write = (f, l) => { fs.writeFileSync(path.join(out, f), l.join('\n') + '\n'); console.log(f, l.length) };

// همه ۲۲٬۱۰۰ ترکیب سه کارت: قدرت و ترتیب نمایش
const P = [];
for (let a = 0; a < 52; a++) for (let b = a + 1; b < 52; b++) for (let c = b + 1; c < 52; c++)
  P.push(`${a},${b},${c}|${R.power([a, b, c])}|${R.tidy([c, a, b]).join(',')}`);
write('power.txt', P);

// چیدن خودکار
write('arrange.txt', Array.from({ length: 1500 }, (_, i) => { const h = deck().slice(0, 17 + i % 2); return `${h.join(',')}|${hs(R.arrange(h))}` }));

// چهاروالی: دست‌هایی که عمداً یک، دو یا سه نمره کامل دارند
write('fours.txt', Array.from({ length: 3000 }, () => {
  const vals = shuffled([...Array(13).keys()]).slice(0, rnd(4));
  if (rnd(3) === 0 && !vals.includes(2)) vals.push(2);
  const full = vals.flatMap(v => [0, 1, 2, 3].map(s => s * 13 + v)).slice(0, 16);
  const rest = deck().filter(c => !full.includes(c));
  const h = shuffled(full.concat(rest.slice(0, 18 - full.length)));
  return `${h.join(',')}|${R.fours(h).join(',')}`;
}));

// بازی کامل: همان دسته و همان کارِ بازیکن باید همان نتیجه بدهد
const G = [];
for (let n = 0; n < 250; n++) {
  const goal = n % 2 ? 50 : 100, dealer = n % 3, r = R.room({ dealer, goal });
  let now = 1000;
  R.sit(r, 0, { name: 'x', want: 0 }); R.addBot(r, 1, now); R.addBot(r, 2, now);
  G.push(`G|${goal}|${dealer}`);
  now = r.startAt; R.advance(r, now);
  for (let guard = 0; guard < 80; guard++) {
    const D = r.D, dk = [D.field];
    for (let i = 1; i < 52; i++) dk.push(D.got[(R.next(D.dealer) + i - 1) % 3][Math.floor((i - 1) / 3)]);
    let action = 'F';
    if (r.phase === 'build') {
      const x = rnd(10), best = R.arrange(D.all[0]);
      if (x === 0) { action = 'M'; if (R.act(r, 0, 'minus', { rid: r.rid }, now + 1000)) throw new Error('minus') }
      else if (x === 1 || best.length < 3) { action = 'T'; R.advance(r, r.buildEnd + R.GRACE) }
      else {
        const h = shuffled(best.slice()).slice(0, 3 + rnd(best.length - 2));
        const early = x > 5; // گاهی کامپیوترها پیش از شما می‌چینند
        if (early) R.advance(r, r.roundAt + R.DEAL + 40000);
        action = (early ? 'L' : 'R') + hs(h);
        const e = R.act(r, 0, 'ready', { rid: r.rid, h }, now + 41000 + R.DEAL); if (e) throw new Error(e);
        R.advance(r, now + 60000 + R.DEAL);
      }
    }
    if (r.phase !== 'rest') throw new Error('not settled ' + r.phase);
    const res = r.res;
    G.push(`R|${dk.join(',')}|${action}|${res.k}|${res.s.join(',')}|${r.tot.join(',')}|${r.dealer}|${(res.w || []).join(',')}|${res.over ? 1 : 0}`);
    if (res.over) break;
    now = r.restEnd; R.advance(r, now);
  }
}
write('games.txt', G);
