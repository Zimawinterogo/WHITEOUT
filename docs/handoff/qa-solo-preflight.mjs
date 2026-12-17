// Read-only SOLO map preflight for issue #10. Requires Node.js 18+; no dependencies.
// Usage: node docs/handoff/qa-solo-preflight.mjs [path/to/world]
// Validates the reviewed 10-cycle site/route contract, NOT blocks or gameplay.
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

function preflight(sites, loop) {
  const errors = [], warnings = [];
  const object = x => x !== null && typeof x === 'object' && !Array.isArray(x);
  const int = Number.isSafeInteger;
  const pos = x => Array.isArray(x) && x.length === 3 && x.every(int);
  const required = [
    ['start','thermos','exit'],
    ['arrival','exit','house','gate'],
    ['arrival','exit','mill','call','breaker'],
    ['arrival','exit','entry','clue','model'],
    ['arrival','exit','track','entry'],
    ['arrival','exit','light','cabin','window','entry'],
    ['arrival','exit','entry','notice','model','replica'],
    ['arrival','exit','chase','entry'],
    ['arrival','exit','entry','panel','side'],
    ['arrival','exit','entry','left','right','road']
  ];
  const routeId = n => 'plot_' + String(n).padStart(2,'0') + '_next';
  // Mirrors LoopPolicy.plotAt: the authored 3-column, 5-row grid.
  const plotAt = (x,z) => x>=8128 && x<9280 && z>=8128 && z<10048
    ? 1+Math.floor((x-8128)/384)+3*Math.floor((z-8128)/384) : 0;

  const axes = ['x','y','z'];
  const inside = (p,r,translated=false) => axes.every((a,i) => {
    const d = translated ? r['d'+a] : 0;
    return p[i] >= r[a+'1']+d && p[i] <= r[a+'2']+d;
  });
  if (!object(sites)) errors.push('sites: expected an object');
  if (!object(loop) || !Array.isArray(loop.routes)) errors.push('loop: expected an object with routes[]');
  if (errors.length) return {errors,warnings};
  if (loop.enabled !== true) errors.push('loop.enabled must be true');
  if (loop.version !== 1) warnings.push('loop.version differs from the reviewed schema (1)');
  const byId = new Map();
  for (const r of loop.routes) {
    if (!object(r) || typeof r.id !== 'string') {errors.push('route without a valid id');continue;}
    if (byId.has(r.id)) errors.push('duplicate route '+r.id);
    else byId.set(r.id,r);
  }
  for (let c=1;c<=10;c++) {
    const s=sites[String(c)], r=byId.get(routeId(c));
    if (!object(s)) errors.push('missing/invalid cycle '+c);
    else {
      for (const k of required[c-1]) if (!pos(s[k])) errors.push('missing/invalid site '+c+'/'+k);
      for (const [k,v] of Object.entries(s)) if (!pos(v) && !required[c-1].includes(k)) errors.push('invalid optional site '+c+'/'+k);
    }
    if (!r) {errors.push('missing route '+routeId(c));continue;}
    if (r.enabled !== true) errors.push(r.id+': disabled');
    if (r.dimension !== 'minecraft:overworld') errors.push(r.id+': wrong dimension');
    if (r.direction !== 'SOUTH') errors.push(r.id+': direction differs from reviewed SOUTH route');
    if (!axes.every(a=>int(r[a+'1'])&&int(r[a+'2'])&&int(r['d'+a])&&r[a+'1']<=r[a+'2'])) {
      errors.push(r.id+': invalid bounds or offset');continue;
    }
    if (pos(s?.exit) && !inside(s.exit,r)) errors.push(c+'/exit is outside '+r.id);
    if (c<10) {
      const next=sites[String(c+1)]?.arrival;
      if (pos(next) && !inside(next,r,true)) errors.push((c+1)+'/arrival outside translated '+r.id);
      if (pos(next) && plotAt(next[0],next[2])!==c+1) errors.push((c+1)+'/arrival outside authored plot');
      for (const x of [r.x1,r.x2]) for (const z of [r.z1,r.z2]) {
        if (plotAt(x,z)!==c || plotAt(x+r.dx,z+r.dz)!==c+1)
          errors.push(r.id+': route corner crosses an unexpected authored plot');
      }

    }
  }
  if (byId.get(routeId(10))?.enabled === true) warnings.push('plot_10_next is enabled: verify that runtime progression blocks access to plot 11 before the SOLO finale; config alone cannot prove this');
  return {errors,warnings};
}

const world = resolve(process.argv[2] ?? 'saves/world');
const load = name => JSON.parse(readFileSync(resolve(world,name),'utf8').replace(/^\uFEFF/,''));
try {
  const result = preflight(load('whiteout-signal-sites.json'), load('whiteout-forest-loop.json'));
  for (const s of result.errors) console.error('ERROR: '+s);
  for (const s of result.warnings) console.warn('WARN: '+s);
  console.log('SOLO preflight: '+result.errors.length+' error(s), '+result.warnings.length+' warning(s)');
  process.exitCode = result.errors.length ? 1 : 0;
} catch (e) {
  console.error('ERROR: '+e.message);
  process.exitCode = 1;
}
