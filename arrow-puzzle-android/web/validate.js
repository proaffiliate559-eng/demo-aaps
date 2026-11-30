const E = require(process.argv[2]);
const t0 = Date.now();
const sigs = new Set();
const stats = {};
let worst = 0;
for (let n = 1; n <= E.TOTAL_LEVELS; n++) {
  const s = Date.now();
  const L = E.generateLevel(n);
  worst = Math.max(worst, Date.now() - s);
  const seen = new Set();
  if (L.arrows.length < 2) throw new Error(`level ${n}: too few arrows`);
  L.arrows.forEach((a, i) => {
    if (a.id !== i) throw new Error(`level ${n}: bad id`);
    for (let k = 1; k < a.cells.length; k++) {
      const p = a.cells[k - 1], q = a.cells[k];
      const d = Math.abs(p % L.w - q % L.w) + Math.abs(Math.floor(p / L.w) - Math.floor(q / L.w));
      if (d !== 1) throw new Error(`level ${n}: arrow ${i} not contiguous`);
    }
    for (const c of a.cells) { if (c < 0 || c >= L.w * L.h || seen.has(c)) throw new Error(`level ${n}: overlap/out of bounds`); seen.add(c); }
    if (E.selfBlocked(L.w, L.h, a)) throw new Error(`level ${n}: self blocked`);
  });
  const r = E.solve(L.w, L.h, L.arrows);
  if (!r.solvable || r.order.length !== L.arrows.length) throw new Error(`level ${n}: NOT solvable`);
  // replay move by move
  const occ = new Int32Array(L.w * L.h).fill(-1);
  for (const a of L.arrows) for (const c of a.cells) occ[c] = a.id;
  for (const id of r.order) {
    if (E.checkLane(L.w, L.h, occ, L.arrows[id]).blocker !== -1) throw new Error(`level ${n}: replay blocked`);
    for (const c of L.arrows[id].cells) occ[c] = -1;
  }
  const sig = L.w + 'x' + L.h + ':' + L.arrows.map(a => a.cells.join(',')).sort().join('|');
  if (sigs.has(sig)) throw new Error(`level ${n}: duplicate layout`);
  sigs.add(sig);
  const t = E.tierOf(n).label;
  stats[t] = stats[t] || { n: 0, arrows: 0, depth: 0, free: 0 };
  stats[t].n++; stats[t].arrows += L.arrows.length; stats[t].depth += L.depth; stats[t].free += r.initiallyFree / L.arrows.length;
}
console.log(`All ${E.TOTAL_LEVELS} levels valid, solvable and unique in ${Date.now() - t0} ms (slowest ${worst} ms)`);
for (const [t, s] of Object.entries(stats)) console.log(t.padEnd(7), 'arrows', (s.arrows / s.n).toFixed(1), 'depth', (s.depth / s.n).toFixed(1), 'freeAtStart', (s.free / s.n).toFixed(2));
// per-band averages to show the difficulty climbing level by level
const E2 = require(process.argv[2]);
for (const n of [1, 10, 50, 150, 300, 400, 550, 700, 800, 950, 1100, 1200, 1350, 1500]) {
  const L = E2.generateLevel(n); const r = E2.solve(L.w, L.h, L.arrows);
  const cells = L.arrows.reduce((s, a) => s + a.cells.length, 0);
  console.log(`L${n}`.padEnd(6), `${L.w}x${L.h}`.padEnd(6), 'arrows', String(L.arrows.length).padEnd(4), 'avgLen', (cells / L.arrows.length).toFixed(1), 'depth', L.depth, 'free@start', r.initiallyFree, L.shape);
}
// New rules: every level after the tutorial is a picture, never the same shape twice in a row.
{
  const E3 = require(process.argv[2]); let prev = null;
  for (let n = E3.TUTORIAL + 1; n <= E3.TOTAL_LEVELS; n++) {
    const L = E3.generateLevel(n);
    if (L.shape === 'rect' || L.shape === 'scatter') throw new Error(`level ${n} is not a picture`);
    if (prev === L.shape) throw new Error(`levels ${n - 1} and ${n} share ${L.shape}`);
    prev = L.shape;
  }
  console.log('shape rules OK; level 5 arrows', E3.generateLevel(5).arrows.length, 'level 6 arrows', E3.generateLevel(6).arrows.length);
}
{
  const E4 = require(process.argv[2]); let prev = 0;
  for (let n = 1; n <= E4.TOTAL_LEVELS; n++) {
    const c = E4.generateLevel(n).arrows.length;
    if (c !== E4.arrowTarget(n)) throw new Error(`level ${n}: ${c} arrows, expected ${E4.arrowTarget(n)}`);
    if (c < prev) throw new Error(`level ${n} has fewer arrows than level ${n - 1}`);
    prev = c;
  }
  console.log('arrow counts exact and never decreasing; L6', E4.arrowTarget(6), 'L1500', E4.arrowTarget(1500));
}
