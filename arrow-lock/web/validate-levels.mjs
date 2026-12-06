#!/usr/bin/env node
// Validates all 1500 Arrow Lock levels using the engine embedded in arrow-drift.html.
//
//   node web/validate-levels.mjs                      # validate every level
//   node web/validate-levels.mjs --from 700 --to 800  # a range
//   node web/validate-levels.mjs --fingerprints out.txt
//
// --fingerprints writes "<level> <hash>" lines. The Android unit test compares its own
// generator against app/src/test/resources/level-fingerprints.txt made with this flag, which
// proves both versions build exactly the same boards.
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const html = readFileSync(join(here, 'arrow-drift.html'), 'utf8');
const begin = html.indexOf('/*ENGINE-BEGIN*/');
const end = html.indexOf('/*ENGINE-END*/');
if (begin < 0 || end < 0) {
  console.error('Engine markers not found in arrow-drift.html');
  process.exit(2);
}
const Engine = new Function(html.slice(begin, end) + '\nreturn Engine;')();

const args = process.argv.slice(2);
const opt = (name, def) => {
  const i = args.indexOf(name);
  return i >= 0 ? args[i + 1] : def;
};
const from = Number(opt('--from', 1));
const to = Number(opt('--to', Engine.TOTAL_LEVELS));
const fpOut = opt('--fingerprints', null);

const t0 = Date.now();
let bad = 0;
let prevCount = 0;
let prevShape = null;
const lines = [];
const shapes = {};
for (let n = from; n <= to; n++) {
  const level = Engine.generateLevel(n);
  const errs = Engine.validate(level);
  if (Engine.baseCount(n) < prevCount) errs.push('base arrow count decreased');
  if (n > 6 && level.shape === prevShape) errs.push('same shape as previous level');
  if (errs.length) {
    bad++;
    console.log(`Level ${n} (${level.shape} ${level.W}x${level.H}): ${errs.join('; ')}`);
  }
  prevCount = Engine.baseCount(n);
  prevShape = level.shape;
  shapes[level.shape] = (shapes[level.shape] || 0) + 1;
  lines.push(`${n} ${Engine.fingerprint(level)}`);
  if (n % 250 === 0) console.log(`  ...level ${n}: ${level.shape}, ${level.W}x${level.H}, ${level.arrows.length} arrows, depth ${level.depth}`);
}
if (fpOut) writeFileSync(fpOut, lines.join('\n') + '\n');
console.log('Shapes used:', JSON.stringify(shapes));
console.log(`${to - from + 1} levels checked in ${((Date.now() - t0) / 1000).toFixed(1)} s: ${bad === 0 ? 'all valid, solvable, exact arrow counts' : bad + ' FAILED'}`);
process.exit(bad === 0 ? 0 : 1);
