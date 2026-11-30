// ===== Arrow Drift engine: deterministic generator + exact solver =====
const TOTAL_LEVELS = 1500;
const TIERS = [
  { key: 'easy', label: 'Easy', first: 1, last: 15 },
  { key: 'hard', label: 'Hard', first: 16, last: 750 },
  { key: 'expert', label: 'Expert', first: 751, last: 1500 },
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
const SHAPES = ['rect', 'rounded', 'diamond', 'circle', 'heart', 'plus', 'ring', 'hourglass', 'arch', 'steps', 'blob', 'scatter',
  'star', 'cat', 'house', 'cloud', 'brain', 'apple', 'bunny'];
// Picture shapes come up more often so most boards read as an image.
const PICTURES = ['heart', 'star', 'cat', 'house', 'cloud', 'brain', 'apple', 'bunny', 'diamond', 'circle', 'heart', 'brain', 'bunny', 'blob', 'ring', 'hourglass'];
const SHAPE_NAMES = { rect: 'Square', rounded: 'Tile', diamond: 'Diamond', circle: 'Moon', heart: 'Heart', plus: 'Cross', ring: 'Frame', hourglass: 'Hourglass',
  arch: 'Arch', steps: 'Steps', blob: 'Butterfly', scatter: 'Confetti', star: 'Star', cat: 'Cat', house: 'House', cloud: 'Cloud', brain: 'Brain', apple: 'Apple', bunny: 'Bunny' };
function inPoly(px, py, pts) {
  let c = false;
  for (let i = 0, j = pts.length - 1; i < pts.length; j = i++) {
    const [xi, yi] = pts[i], [xj, yj] = pts[j];
    if ((yi > py) !== (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) c = !c;
  }
  return c;
}
// Rectangle left empty in the middle of 'bunny' boards; the bunny mascot is drawn there.
function bunnyHole(w, h) { const hw = Math.max(3, Math.round(w * 0.36)), hh = Math.max(4, Math.round(h * 0.3)); const x0 = Math.floor((w - hw) / 2), y0 = Math.floor((h - hh) / 2); return { x0, y0, x1: x0 + hw, y1: y0 + hh }; }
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
    default: {
      // Picture silhouettes defined in normalized coords: u,v in [-1,1].
      const U = x => (x - cx) / (cx + 0.5), V = y => (y - cy) / (cy + 0.5);
      const star = []; for (let i = 0; i < 10; i++) { const r = i % 2 ? 0.45 : 1.05, a = -Math.PI / 2 + i * Math.PI / 5; star.push([Math.cos(a) * r, Math.sin(a) * r + 0.08]); }
      const f = {
        star: (u, v) => inPoly(u, v, star),
        cat: (u, v) => Math.hypot(u / 0.95, (v - 0.22) / 0.78) <= 1 || inPoly(u, v, [[-0.95, -0.2], [-0.8, -1], [-0.25, -0.5]]) || inPoly(u, v, [[0.95, -0.2], [0.8, -1], [0.25, -0.5]]),
        house: (u, v) => (v >= -0.15 && Math.abs(u) <= 0.82) || inPoly(u, v, [[-1, -0.1], [0, -1], [1, -0.1]]) || (u > 0.45 && u < 0.75 && v > -0.85 && v < -0.3),
        cloud: (u, v) => Math.hypot((u + 0.45) / 0.55, (v - 0.2) / 0.5) <= 1 || Math.hypot((u - 0.1) / 0.62, (v + 0.2) / 0.62) <= 1 || Math.hypot((u - 0.55) / 0.48, (v - 0.22) / 0.48) <= 1 || (Math.abs(u) < 0.95 && v > 0.05 && v < 0.7),
        brain: (u, v) => {
          const lobe = (cx2) => Math.hypot((u - cx2) / 0.56, v / 0.86) <= 1 + 0.07 * Math.sin(Math.atan2(v, u - cx2) * 7);
          return (lobe(-0.42) || lobe(0.42)) && !(Math.abs(u) < 0.05 && v < -0.45);
        },
        apple: (u, v) => (Math.hypot((u + 0.33) / 0.67, (v - 0.12) / 0.86) <= 1 || Math.hypot((u - 0.33) / 0.67, (v - 0.12) / 0.86) <= 1) && !(Math.abs(u) < 0.14 && v < -0.55) || (u > -0.06 && u < 0.08 && v < -0.6 && v > -1),
        bunny: (u, v) => true,
      }[shape] || (() => true);
      set((x, y) => f(U(x), V(y)));
      if (shape === 'bunny') { const b = bunnyHole(w, h); for (let y = b.y0; y < b.y1; y++) for (let x = b.x0; x < b.x1; x++) m[y * w + x] = 0; }
    }
  }
  return m;
}

// ----- difficulty curve -----
// From level 6 the "danger" ramp starts: boards jump to about 9x12 and keep growing.
const TUTORIAL = 5;
const MAX_W = 20, MAX_H = 28;
const PICTURE_SET = ['heart', 'star', 'cat', 'house', 'cloud', 'brain', 'apple', 'bunny', 'diamond', 'circle', 'blob', 'ring', 'hourglass', 'plus', 'arch'];
const CURVES = {
  easy:   { w: [9, 11],  h: [12, 14], minLen: [3, 4], maxLen: [7, 10],  straight: [0.6, 0.55],  density: [0.9, 0.94], depth: [6, 9],   cand: 5 },
  hard:   { w: [12, 17], h: [16, 23], minLen: [4, 5], maxLen: [11, 19], straight: [0.5, 0.42],  density: [0.94, 1],   depth: [10, 18], cand: 6 },
  expert: { w: [17, 20], h: [24, 28], minLen: [5, 6], maxLen: [18, 28], straight: [0.42, 0.38], density: [0.98, 1],   depth: [17, 26], cand: 7 },
};
// Shuffled once per block; a block never starts with the shape the previous one ended on,
// so neighbouring levels always show different pictures.
// Exact arrow count per level; it never goes down from one level to the next (3..8, then 20 -> 110).
function arrowTarget(n) {
  if (n <= TUTORIAL) return [3, 4, 5, 6, 8][n - 1];
  const f = (n - TUTORIAL - 1) / (TOTAL_LEVELS - TUTORIAL - 1);
  return Math.round(20 + 90 * Math.pow(f, 0.9));
}
// Board size and playable cells for level n drawn as a given shape.
function layout(n, shape) {
  const tier = tierOf(n), c = CURVES[tier.key];
  const first = tier.key === 'easy' ? TUTORIAL + 1 : tier.first;
  const t = (n - first) / (tier.last - first);
  const wave = n % 10 === 0 ? 1 : n % 10 === 1 ? -1 : 0;
  const mix = mulberry32(seedFor(n) ^ 0x9e3779b9);
  const w = Math.min(MAX_W, Math.max(3, Math.round(lerp(c.w, t) + wave * 0.6 + mix() * 0.8 - 0.4)));
  const h = Math.min(MAX_H, Math.max(4, Math.round(lerp(c.h, t) + wave * 0.8 + mix() - 0.5)));
  let W = w, H = h;
  const count = (W2, H2) => { let on = 0; for (const v of shapeMask(shape, W2, H2, mulberry32(1))) on += v; return on; };
  for (let k = 0; k < 6; k++) {
    if (count(W, H) >= w * h * 0.92 || (W >= MAX_W && H >= MAX_H)) break;
    W = Math.min(MAX_W, W + 1); H = Math.min(MAX_H, H + 1);
  }
  const density = Math.min(1, lerp(c.density, t));
  return { w: W, h: H, cells: count(W, H) * density, t, wave, c, density };
}
const fits = (n, shape) => layout(n, shape).cells >= arrowTarget(n) * 3;
// Shuffled per block; never the same picture twice in a row; thin pictures that cannot hold
// the level's arrows are swapped for one that can.
let _pictureSeq = null;
function pictureSeq() {
  if (_pictureSeq) return _pictureSeq;
  const out = []; let block = 0;
  while (out.length < TOTAL_LEVELS - TUTORIAL) {
    const perm = mulberry32(block * 7919 + 17).shuffle(PICTURE_SET);
    for (const sh of perm) {
      if (out.length >= TOTAL_LEVELS - TUTORIAL) break;
      const n = TUTORIAL + 1 + out.length, prev = out[out.length - 1];
      let pick = sh;
      if (pick === prev || !fits(n, pick)) {
        pick = [...perm, ...PICTURE_SET].find(x => x !== prev && fits(n, x))
          || PICTURE_SET.filter(x => x !== prev).sort((a, b2) => layout(n, b2).cells - layout(n, a).cells)[0];
      }
      out.push(pick);
    }
    block++;
  }
  return (_pictureSeq = out);
}
const lerp = (r, t) => r[0] + (r[1] - r[0]) * t;

function seedFor(n) { return (Math.imul(n, 2654435761) ^ 0x5bd1e995) >>> 0; }

function specFor(n) {
  if (n <= TUTORIAL) {
    return { w: 3 + Math.floor((n - 1) / 2), h: 4 + Math.floor((n - 1) / 2), minLen: 2, maxLen: 3 + Math.floor(n / 3), straight: 0.8,
      density: 0.6 + n * 0.04, shape: 'rect', cand: 3, target: 1 + Math.floor(n / 2), targetArrows: arrowTarget(n) };
  }
  const shape = pictureSeq()[n - TUTORIAL - 1], L = layout(n, shape), c = L.c, t = L.t;
  // Arrow lengths follow from the exact arrow count: cells to fill / arrows wanted.
  const targetArrows = arrowTarget(n);
  const avgLen = Math.max(2.2, L.cells / targetArrows);
  const minLen = Math.max(2, Math.floor(avgLen * 0.6)), maxLen = Math.max(minLen + 1, Math.ceil(avgLen * 1.5));
  return { w: L.w, h: L.h, targetArrows, minLen, maxLen, straight: lerp(c.straight, t), density: L.density, shape, cand: c.cand,
    target: Math.max(1, Math.round(lerp(c.depth, t) + L.wave * 1.5)) };
}

// Splits long arrows (more arrows) or joins touching ones (fewer) until the count is exact;
// each change is kept only if the board stays solvable.
function adjustCount(w, h, start, target, maxJoined, rng) {
  const reindex = list => list.map((a, i) => ({ id: i, cells: a.cells, dir: a.dir }));
  const oriented = cells => rng.shuffle([cells, cells.slice().reverse()]).map(c => makeArrow(0, c, w)).filter(a => !selfBlocked(w, h, a));
  const adj = (p, q) => Math.abs(p % w - q % w) + Math.abs(Math.floor(p / w) - Math.floor(q / w)) === 1;
  let cur = start, guard = 0;
  while (cur.length !== target && guard++ < 600) {
    let changed = false;
    if (cur.length < target) {
      const cands = cur.filter(a => a.cells.length >= 4).map(a => [a, a.cells.length + rng.int(0, 3)]).sort((x, y) => y[1] - x[1]).slice(0, 8).map(x => x[0]);
      outer: for (const a of cands) {
        const cut = Math.min(a.cells.length - 2, Math.max(2, (a.cells.length >> 1) + rng.int(-1, 2)));
        for (const p1 of oriented(a.cells.slice(0, cut))) for (const p2 of oriented(a.cells.slice(cut))) {
          const trial = reindex(cur.filter(x => x !== a).concat([p1, p2]));
          if (solve(w, h, trial).solvable) { cur = trial; changed = true; break outer; }
        }
      }
    } else {
      const order = rng.shuffle(cur);
      outer2: for (const a of order) for (const b2 of order) {
        if (a === b2 || a.cells.length + b2.cells.length > maxJoined) continue;
        const A = a.cells, B = b2.cells;
        let joined = null;
        if (adj(A[A.length - 1], B[0])) joined = A.concat(B);
        else if (adj(A[A.length - 1], B[B.length - 1])) joined = A.concat(B.slice().reverse());
        else if (adj(A[0], B[0])) joined = A.slice().reverse().concat(B);
        else continue;
        for (const j of oriented(joined)) {
          const trial = reindex(cur.filter(x => x !== a && x !== b2).concat([j]));
          if (solve(w, h, trial).solvable) { cur = trial; changed = true; break outer2; }
        }
      }
    }
    if (!changed) return null;
  }
  return cur.length === target ? cur : null;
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
  arrows = adjustCount(w, h, arrows, spec.targetArrows, spec.maxLen + 3, rng);
  if (!arrows) return null;
  res = solve(w, h, arrows);
  if (!res.solvable) return null;
  const coverage = arrows.reduce((s, a) => s + a.cells.length, 0) / active.length;
  if (coverage < density * 0.85) return null;
  return { arrows, depth: res.depth, coverage, mask };
}

function generateLevel(n) {
  const spec = specFor(n), rng = mulberry32(seedFor(n));
  let best = null, bestScore = Infinity, attempts = 0, relax = 0;
  while (!best || attempts < spec.cand) {
    attempts++;
    if (!best && attempts % 25 === 0) relax++;
    const b = build(spec, rng, relax);
    if (!b) continue;
    const score = Math.abs(b.depth - spec.target) * 8 - b.coverage * 6;
    if (score < bestScore) { bestScore = score; best = b; }
  }
  return { number: n, w: spec.w, h: spec.h, shape: spec.shape, name: SHAPE_NAMES[spec.shape], hole: spec.shape === 'bunny' ? bunnyHole(spec.w, spec.h) : null, mask: best.mask, arrows: best.arrows, depth: best.depth };
}

const levelCache = new Map();
function getLevel(n) {
  if (!levelCache.has(n)) {
    if (levelCache.size > 12) levelCache.delete(levelCache.keys().next().value);
    levelCache.set(n, generateLevel(n));
  }
  return levelCache.get(n);
}

if (typeof module !== 'undefined') module.exports = { arrowTarget, TUTORIAL, generateLevel, solve, checkLane, selfBlocked, tierOf, TIERS, TOTAL_LEVELS, DX, DY };
