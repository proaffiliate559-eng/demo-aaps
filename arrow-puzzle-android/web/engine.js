// ===== Arrow Drift engine: deterministic generator + exact solver =====
const TOTAL_LEVELS = 1500;
const TIERS = [
  { key: 'easy', label: 'Easy', first: 1, last: 300 },
  { key: 'normal', label: 'Normal', first: 301, last: 700 },
  { key: 'hard', label: 'Hard', first: 701, last: 1100 },
  { key: 'expert', label: 'Expert', first: 1101, last: 1500 },
];
function tierOf(n) { return TIERS.find(t => n >= t.first && n <= t.last); }

// Up, Right, Down, Left
const DX = [0, 1, 0, -1], DY = [-1, 0, 1, 0];

function mulberry32(seed) {
  let a = seed >>> 0;
  const r = () => {
    a = (a + 0x6D2B79F5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
  r.int = (a, b) => a + Math.floor(r() * (b - a)); // [a, b)
  r.shuffle = arr => { const c = arr.slice(); for (let i = c.length - 1; i > 0; i--) { const j = Math.floor(r() * (i + 1)); [c[i], c[j]] = [c[j], c[i]]; } return c; };
  return r;
}

function makeArrow(id, cells, w) {
  const a = cells[cells.length - 2], b = cells[cells.length - 1];
  const dx = (b % w) - (a % w), dy = Math.floor(b / w) - Math.floor(a / w);
  const dir = DX.findIndex((v, i) => v === dx && DY[i] === dy);
  return { id, cells, dir };
}

// Walk the exit lane. Returns {blocker, free}; blocker -1 = clear.
function checkLane(w, h, occ, ar) {
  const head = ar.cells[ar.cells.length - 1];
  let x = head % w + DX[ar.dir], y = Math.floor(head / w) + DY[ar.dir], free = 0;
  while (x >= 0 && y >= 0 && x < w && y < h) {
    const o = occ[y * w + x];
    if (o !== -1) return { blocker: o, free };
    free++; x += DX[ar.dir]; y += DY[ar.dir];
  }
  return { blocker: -1, free };
}

function selfBlocked(w, h, ar) {
  const body = new Set(ar.cells);
  const head = ar.cells[ar.cells.length - 1];
  let x = head % w + DX[ar.dir], y = Math.floor(head / w) + DY[ar.dir];
  while (x >= 0 && y >= 0 && x < w && y < h) {
    if (body.has(y * w + x)) return true;
    x += DX[ar.dir]; y += DY[ar.dir];
  }
  return false;
}

// Removing arrows only frees lanes, so greedy removal is an exact solver.
function solve(w, h, arrows) {
  const occ = new Int32Array(w * h).fill(-1);
  for (const a of arrows) for (const c of a.cells) occ[c] = a.id;
  let remaining = arrows.slice();
  const order = []; let depth = 0, initiallyFree = -1;
  while (remaining.length) {
    const wave = remaining.filter(a => checkLane(w, h, occ, a).blocker === -1);
    if (initiallyFree < 0) initiallyFree = wave.length;
    if (!wave.length) break;
    depth++;
    for (const a of wave) { for (const c of a.cells) occ[c] = -1; order.push(a.id); }
    const ws = new Set(wave);
    remaining = remaining.filter(a => !ws.has(a));
  }
  return { solvable: remaining.length === 0, order, depth, initiallyFree: Math.max(initiallyFree, 0), stuck: remaining.map(a => a.id) };
}

function freeArrows(level, removed) {
  const { w, h } = level;
  const occ = new Int32Array(w * h).fill(-1);
  const alive = level.arrows.filter(a => !removed.has(a.id));
  for (const a of alive) for (const c of a.cells) occ[c] = a.id;
  return alive.filter(a => checkLane(w, h, occ, a).blocker === -1).map(a => a.id);
}

// ----- silhouettes -----
const SHAPES = ['rect', 'rounded', 'diamond', 'circle', 'heart', 'plus', 'ring', 'hourglass', 'arch', 'steps', 'blob', 'scatter'];
function shapeMask(shape, w, h, rng) {
  const m = new Uint8Array(w * h);
  const cx = (w - 1) / 2, cy = (h - 1) / 2;
  const set = f => { for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) m[y * w + x] = f(x, y) ? 1 : 0; };
  switch (shape) {
    case 'rect': set(() => true); break;
    case 'rounded': set((x, y) => !((x === 0 || x === w - 1) && (y === 0 || y === h - 1))); break;
    case 'diamond': set((x, y) => Math.abs(x - cx) / (cx + 0.6) + Math.abs(y - cy) / (cy + 0.6) <= 1.05); break;
    case 'circle': set((x, y) => Math.hypot((x - cx) / (cx + 0.55), (y - cy) / (cy + 0.55)) <= 1); break;
    case 'heart': set((x, y) => {
      const nx = (x - cx) / (cx + 0.6) * 1.25, ny = -((y - cy) / (cy + 0.6)) * 1.25 + 0.15;
      const a = nx * nx + ny * ny - 1; return a * a * a - nx * nx * ny * ny * ny <= 0;
    }); break;
    case 'plus': {
      const bw = Math.max(2, Math.floor(w * 0.4)), bh = Math.max(2, Math.floor(h * 0.4));
      set((x, y) => Math.abs(x - cx) <= bw / 2 + 0.01 || Math.abs(y - cy) <= bh / 2 + 0.01); break;
    }
    case 'ring': {
      const hw = Math.max(1, Math.floor(w / 4)), hh = Math.max(1, Math.floor(h / 4));
      set((x, y) => !(Math.abs(x - cx) < hw / 2 + 0.3 && Math.abs(y - cy) < hh / 2 + 0.3)); break;
    }
    case 'hourglass': set((x, y) => Math.abs(x - cx) <= (0.3 + 0.7 * (Math.abs(y - cy) / (cy + 0.5))) * (cx + 0.5)); break;
    case 'arch': {
      const legW = Math.max(2, Math.floor(w / 3)), topH = Math.max(2, Math.floor(h / 2));
      set((x, y) => y < topH || x < legW || x >= w - legW); break;
    }
    case 'steps': set((x, y) => { const s = Math.floor((y * w) / h / 2); return x >= s && x <= w - 1 - Math.floor((h - 1 - y) * w / (3 * h)); }); break;
    case 'blob': {
      const half = Math.ceil(w / 2);
      let b = Array.from({ length: half * h }, () => rng() < 0.78);
      for (let k = 0; k < 2; k++) {
        const c = b.slice();
        for (let y = 0; y < h; y++) for (let x = 0; x < half; x++) {
          let n = 0;
          for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
            const nx = x + dx, ny = y + dy;
            if (nx >= 0 && ny >= 0 && nx < half && ny < h && c[ny * half + nx]) n++;
          }
          b[y * half + x] = n >= 5;
        }
      }
      set((x, y) => b[y * half + (x < half ? x : w - 1 - x)]); break;
    }
    case 'scatter': set(() => rng() < 0.86); break;
  }
  return m;
}

// ----- difficulty curve -----
const CURVES = {
  easy:   { w: [5, 9],   h: [6, 12],  minLen: [2, 3], maxLen: [4, 9],   straight: [0.7, 0.55],  density: [0.7, 0.9],   depth: [2, 7],   cand: 4, shapes: ['rect', 'rect', 'rounded', 'diamond', 'circle', 'plus', 'heart'] },
  normal: { w: [9, 13],  h: [12, 17], minLen: [3, 4], maxLen: [8, 15],  straight: [0.55, 0.5],  density: [0.88, 0.96], depth: [6, 12],  cand: 5, shapes: SHAPES },
  hard:   { w: [13, 16], h: [17, 21], minLen: [4, 5], maxLen: [12, 20], straight: [0.5, 0.45],  density: [0.94, 1],    depth: [11, 17], cand: 6, shapes: SHAPES },
  expert: { w: [16, 18], h: [21, 25], minLen: [5, 6], maxLen: [18, 28], straight: [0.45, 0.4], density: [0.97, 1],    depth: [15, 24], cand: 7, shapes: SHAPES },
};
const lerp = (r, t) => r[0] + (r[1] - r[0]) * t;

function seedFor(n) { return (Math.imul(n, 2654435761) ^ 0x5bd1e995) >>> 0; }

function specFor(n) {
  if (n <= 8) {
    return { w: 3 + Math.floor((n - 1) / 2), h: 4 + Math.floor((n - 1) / 2), minLen: 2, maxLen: 3 + Math.floor(n / 3), straight: 0.8,
      density: 0.55 + n * 0.03, shape: 'rect', cand: 3, target: 1 + Math.floor(n / 3) };
  }
  const tier = tierOf(n), c = CURVES[tier.key];
  const t = (n - tier.first) / (tier.last - tier.first);
  const wave = n % 10 === 0 ? 1 : n % 10 === 1 ? -1 : 0;
  const mix = mulberry32(seedFor(n) ^ 0x9e3779b9);
  const w = Math.min(18, Math.max(3, Math.round(lerp(c.w, t) + wave * 0.6 + mix() * 0.8 - 0.4)));
  const h = Math.min(25, Math.max(4, Math.round(lerp(c.h, t) + wave * 0.8 + mix() - 0.5)));
  let shape = (n < 30 || mix() < 0.35) ? 'rect' : c.shapes[Math.floor(mix() * c.shapes.length)];
  // Silhouettes drop cells, so enlarge the box until the playable area matches a full board.
  let W = w, H = h;
  if (shape !== 'rect') {
    for (let k = 0; k < 6; k++) {
      const m = shapeMask(shape, W, H, mulberry32(1));
      let on = 0; for (const v of m) on += v;
      if (on >= w * h * 0.92) break;
      if (W >= 18 && H >= 25) { if (on < w * h * 0.8) { shape = 'rounded'; W = w; H = h; } break; }
      W = Math.min(18, W + 1); H = Math.min(25, H + 1);
    }
  }
  const minLen = Math.round(lerp(c.minLen, t));
  const maxLen = Math.max(minLen + 1, Math.floor(lerp(c.maxLen, t) + wave * 0.5));
  return { w: W, h: H, targetArrows: Math.round(3 + 55 * Math.pow((n - 1) / 1499, 0.8)), minLen, maxLen, straight: lerp(c.straight, t),
    density: Math.min(1, lerp(c.density, t)), shape, cand: c.cand, target: Math.max(1, Math.round(lerp(c.depth, t) + wave * 1.5)) };
}

function build(spec, rng, relax) {
  const { w, h } = spec;
  const mask = shapeMask(spec.shape, w, h, rng);
  const active = []; for (let i = 0; i < w * h; i++) if (mask[i]) active.push(i);
  if (active.length < 6) return null;
  const density = Math.max(0.4, spec.density - relax * 0.05);
  const owner = new Int32Array(w * h).fill(-1);
  const paths = [];
  const target = Math.floor(active.length * density);
  let covered = 0;
  const isFree = (x, y) => x >= 0 && y >= 0 && x < w && y < h && mask[y * w + x] && owner[y * w + x] === -1;
  const pick = (cell, dir) => {
    const x = cell % w, y = Math.floor(cell / w);
    if (isFree(x + DX[dir], y + DY[dir]) && rng() < spec.straight) return [(y + DY[dir]) * w + x + DX[dir], dir];
    const opts = [];
    for (let d = 0; d < 4; d++) if (isFree(x + DX[d], y + DY[d])) opts.push(d);
    if (!opts.length) return null;
    const d = opts[Math.floor(rng() * opts.length)];
    return [(y + DY[d]) * w + x + DX[d], d];
  };
  for (const idx of rng.shuffle(active)) {
    if (covered >= target) break;
    if (owner[idx] !== -1) continue;
    const len = rng.int(spec.minLen, spec.maxLen + 1);
    const path = [idx], pid = paths.length;
    owner[idx] = pid;
    let hd = Math.floor(rng() * 4), td = Math.floor(rng() * 4);
    while (path.length < len) {
      let nx = pick(path[path.length - 1], hd);
      if (nx) { hd = nx[1]; path.push(nx[0]); owner[nx[0]] = pid; continue; }
      nx = pick(path[0], td);
      if (!nx) break;
      td = nx[1]; path.unshift(nx[0]); owner[nx[0]] = pid;
    }
    if (path.length >= 2) { paths.push(path); covered += path.length; } else owner[idx] = -1;
  }
  if (density >= 0.9) {
    for (const idx of active) {
      if (owner[idx] !== -1) continue;
      const x = idx % w, y = Math.floor(idx / w);
      for (const d of rng.shuffle([0, 1, 2, 3])) {
        const nx = x + DX[d], ny = y + DY[d];
        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
        const pid = owner[ny * w + nx]; if (pid < 0) continue;
        const p = paths[pid]; if (p.length > spec.maxLen) continue;
        const n = ny * w + nx;
        if (n === p[p.length - 1]) p.push(idx); else if (n === p[0]) p.unshift(idx); else continue;
        owner[idx] = pid; covered++; break;
      }
    }
  }
  const orient = (cells, out) => {
    const opts = rng.shuffle([cells, cells.slice().reverse()]).map(c => makeArrow(0, c, w)).filter(a => !selfBlocked(w, h, a));
    if (opts.length) out.push(opts[0]);
    else if (cells.length >= 4) { const k = cells.length >> 1; orient(cells.slice(0, k), out); orient(cells.slice(k), out); }
  };
  let arrows = [];
  for (const p of paths) orient(p, arrows);
  const reindex = list => list.map((a, i) => ({ id: i, cells: a.cells, dir: a.dir }));
  arrows = reindex(arrows);
  let res = solve(w, h, arrows), guard = 0, fails = 0;
  while (!res.solvable && guard++ < 400) {
    const vid = res.stuck[Math.floor(rng() * res.stuck.length)];
    const victim = arrows[vid];
    const flipped = makeArrow(vid, victim.cells.slice().reverse(), w);
    let improved = false;
    if (!selfBlocked(w, h, flipped)) {
      const trial = arrows.slice(); trial[vid] = flipped;
      const r = solve(w, h, trial);
      if (r.order.length > res.order.length) { arrows = trial; res = r; improved = true; }
    }
    if (improved) { fails = 0; continue; }
    if (++fails < 3) continue;
    fails = 0;
    const next = arrows.filter((_, i) => i !== vid);
    if (victim.cells.length >= 4) orient(victim.cells.slice(0, victim.cells.length >> 1), next), orient(victim.cells.slice(victim.cells.length >> 1), next);
    arrows = reindex(next);
    res = solve(w, h, arrows);
  }
  if (!res.solvable || arrows.length < 2) return null;
  const coverage = arrows.reduce((s, a) => s + a.cells.length, 0) / active.length;
  if (coverage < density * 0.85) return null;
  return { arrows, depth: res.depth, coverage };
}

function generateLevel(n) {
  const spec = specFor(n), rng = mulberry32(seedFor(n));
  let best = null, bestScore = Infinity, attempts = 0, relax = 0;
  while (!best || attempts < spec.cand) {
    attempts++;
    if (!best && attempts % 25 === 0) relax++;
    const b = build(spec, rng, relax);
    if (!b) continue;
    const score = Math.abs(b.depth - spec.target) * 8 + (spec.targetArrows ? Math.abs(b.arrows.length - spec.targetArrows) * 0.6 : 0) - b.coverage * 6;
    if (score < bestScore) { bestScore = score; best = b; }
  }
  return { number: n, w: spec.w, h: spec.h, shape: spec.shape, arrows: best.arrows, depth: best.depth };
}

const levelCache = new Map();
function getLevel(n) {
  if (!levelCache.has(n)) {
    if (levelCache.size > 12) levelCache.delete(levelCache.keys().next().value);
    levelCache.set(n, generateLevel(n));
  }
  return levelCache.get(n);
}

if (typeof module !== 'undefined') module.exports = { generateLevel, solve, checkLane, selfBlocked, tierOf, TIERS, TOTAL_LEVELS, DX, DY };
