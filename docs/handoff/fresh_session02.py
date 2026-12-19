"""Create a new play copy from a closed Session 02 snapshot and its clean reference."""
from session02 import *
import shutil
src,ref,out=map(Path,sys.argv[1:])
assert src!=ref and not out.exists() and src not in out.parents and ref not in out.parents
assert not any((ref/k).exists() for k in ['playerdata','stats','advancements','session.lock'])
def read(p,k):return json.loads((p/f'whiteout-{k}.json').read_bytes())
assert not read(ref,'signal-progress')['a'] and not read(ref,'lake-scene')['stage']
assert read(src,'signal-sites')==read(ref,'signal-sites')
shutil.copytree(ref,out)
for folder in ('region','poi'):
 shutil.copytree(src/folder,out/folder,dirs_exist_ok=True)
for k in ('forest-loop','signal-sites','light-switches'):
 shutil.copy2(src/f'whiteout-{k}.json',out)
zones=read(ref,'zones')
zones['zones']=read(src,'zones')['zones']
(out/'whiteout-zones.json').write_text(json.dumps(zones,ensure_ascii=False,indent=2),encoding='utf8')
changes={}
journal={(v['x'],v['y'],v['z']) for v in read(src,'lake-scene')['journal']['changes']}
for n in range(10):
 x=8192+n%3*384;z=8192+n//3*384
 a,be=plot(src,x,z);d,de=plot(ref,x,z)
 t=a.copy();nb=be.copy()
 for X,Y,Z in coords(a!=d,x,z):
  k=Y,Z-z,X-x
  was,now=name(d[k]),name(a[k])
  if (X,Y,Z) in journal or (was=='whiteout:story_thermos' and now=='air') or (was==now and (was.startswith('whiteout:') or was.endswith(('_door','_fence_gate')) or was in ('lever','redstone_lamp','note_block','glass_pane'))):
   t[k]=d[k]
 for k,e in de.items():
  if k in be and str(e['id'])==str(be[k]['id']) and str(e)!=str(be[k]) and str(e['id']) in ('whiteout:power_device','whiteout:emergency_lamp_entity','minecraft:barrel'):
   nb[k]=e
 update(out,a,t,be,nb,x,z,changes)
 print(n+1,'reset',int((a!=t).sum()),'kept',int((t!=d).sum()))
save(out,changes)
for (folder,x,z),c in changes.items():
 r=chunk(out,x,z)
 for s,v in zip(c['sections'],r['sections']):
  if 'block_states' in s:assert np.array_equal(unpack(s['block_states']),unpack(v['block_states']))
# No dropped loot from previous play sessions.
changes={}
for f in (out/'entities').glob('r.*.*.mca'):
 _,rx,rz,_=f.name.split('.')
 for x in range(int(rx)*32,int(rx)*32+32):
  for z in range(int(rz)*32,int(rz)*32+32):
   c=chunk(out,x,z,'entities')
   if not c:continue
   keep=[e for e in c['Entities'] if str(e['id']) not in ('minecraft:item','minecraft:experience_orb') and 'whiteout_signal_echo' not in e.get('Tags',[])]
   if len(keep)!=len(c['Entities']):
    c['Entities']=N.List[N.Compound](keep);changes['entities',x,z]=c
save(out,changes)
n=N.load(out/'level.dat')
assert 'Player' not in n['Data']
n['Data']['LevelName']=N.String('ИГРАТЬ | Whiteout — Сигнал 02 · Новый старт')
n.save()
print('clean',out)
