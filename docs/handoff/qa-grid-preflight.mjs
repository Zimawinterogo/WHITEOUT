import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {pathToFileURL} from 'node:url';

// Read-only audit of authored network topology, not an NBT/block inspection.
export function inspectGrids(main, store) {
  const errors=[],warnings=[],owners=new Map();
  let lamps=0, circuits=0;
  if(!main || !store?.grids || Array.isArray(store.grids)) return {errors:['missing grid map'],warnings,lamps,circuits};
  if(Object.hasOwn(store.grids,'main')) errors.push('named grid shadows main');
  const grids={...store.grids,main};
  for(const id of ['main','circuit_2','circuit_3',...Array.from({length:9},(_,i)=>['home','mill','fish'].map(k=>'plot_'+String(i+2).padStart(2,'0')+'_'+k)).flat()])
    if(!Object.hasOwn(grids,id)) errors.push('missing authored grid '+id);
  for(const [id,g] of Object.entries(grids)){
    circuits++;
    if(!g||!Array.isArray(g.lamps)||typeof g.dimension!=='string'){
      errors.push(id+': invalid configuration');continue;
    }
    const match=/^plot_(\d\d)_/.exec(id);
    const plot=match?Number(match[1]):null;
    if(plot!==null&&(plot<2||plot>15)){errors.push(id+': invalid plot');continue;}
    function claim(dim,x,y,z,kind){
      if(typeof dim!=='string'||![x,y,z].every(Number.isSafeInteger)){
        errors.push(id+'/'+kind+': invalid address');return;
      }
      const key=dim+':'+x+':'+y+':'+z;
      if(owners.has(key))errors.push(key+': '+owners.get(key)+' overlaps '+id+'/'+kind);
      else owners.set(key,id+'/'+kind);
      if(plot!==null){
        const cx=8320+(plot-1)%3*384,cz=8320+Math.floor((plot-1)/3)*384;
        if(dim!=='minecraft:overworld'||Math.abs(x-cx)>=192||Math.abs(z-cz)>=192)
          errors.push(id+'/'+kind+': address belongs outside its plot: '+key);
      }
    }
    if(g.panelBound)claim(g.dimension,g.panelX,g.panelY,g.panelZ,'panel');
    else warnings.push(id+': unbound panel');
    if(g.generatorBound)claim(g.dimension,g.generatorX,g.generatorY,g.generatorZ,'generator');
    else warnings.push(id+': unbound generator');
    for(const l of g.lamps){
      lamps++;
      if(!l){errors.push(id+': missing fixture');continue;}
      claim(l.dimension,l.x,l.y,l.z,'lamp');
    }
    if(!g.lamps.length)warnings.push(id+': no fixtures');
  }
  if(Object.keys(store.deleting??{}).length)warnings.push('pending network deletion journal; finish it before release');
  return {errors,warnings,lamps,circuits};
}
if(process.argv[1]&&import.meta.url===pathToFileURL(resolve(process.argv[1])).href){
  const world=resolve(process.argv[2]??'saves/world');
  const load=name=>JSON.parse(readFileSync(resolve(world,name),'utf8').replace(/^\uFEFF/,''));
  try{
    const r=inspectGrids(load('whiteout-grid.json'),load('whiteout-grid-networks.json'));
    for(const e of r.errors)console.error('ERROR: '+e);
    for(const w of r.warnings)console.warn('WARN: '+w);
    console.log('Grid preflight: '+r.circuits+' networks, '+r.lamps+' fixtures, '+r.errors.length+' error(s), '+r.warnings.length+' warning(s)');
    process.exitCode=r.errors.length?1:0;
  }catch(e){console.error('ERROR: '+e.message);process.exitCode=1;}
}
