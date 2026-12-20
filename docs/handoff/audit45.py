from session02 import *
def materials(p):
 import zipfile
 with zipfile.ZipFile(p/'resources.zip') as pack:
  assert pack.testzip() is None
  for wood in ('spruce','oak','dark_oak','birch','jungle','warped'):
   ref='block/north/'+wood+'_planks'
   assert pack.read('assets/minecraft/textures/'+ref+'.png').startswith(b'\x89PNG')
   for part in ('stairs','stairs_inner','stairs_outer','slab','slab_top','fence_post','fence_side','fence_inventory','fence_gate','fence_gate_open','fence_gate_wall','fence_gate_wall_open'):
    model=json.loads(pack.read(f'assets/minecraft/models/block/{wood}_{part}.json'))
    assert set(model['textures'].values())=={'minecraft:'+ref},(wood,part)
 print('72 wooden models OK')

def audit(p,old):
 materials(p)
 sites=json.loads((p/'whiteout-signal-sites.json').read_bytes())
 notes=[tuple(map(int,line.split('=')[1].split(','))) for line in (p/'whiteout-correspondence-anchors.properties').read_text().splitlines()]
 b0,_=plot(old)
 for n in range(1,11):
  x,y,z=sites[str(n)]['exit'];X=x-128;Z=z-234
  a,be=plot(p,X,Z);b,prior=plot(old,X,Z)
  assert set(be)==set(prior)
  names=[name(i) for i in range(len(states))]
  def match(k):return np.isin(a,[i for i,v in enumerate(names) if v==k])
  assert coords(match("whiteout:folded_note"),X,Z)==([] if n==1 else [notes[n-2]])
  diff=(a!=b)
  unique=(b!=b0)
  print("changed original differences",coords(diff&unique,X,Z)[:6],flush=True)
  protected=[i for i,v in enumerate(names) if v.startswith('whiteout:') or 'door' in v]
  assert not np.isin(b[diff],protected).any()
  # Empty columns down to Y64 and snow layers with no support.
  holes=(a[64:75]==air).all(axis=0)
  below=np.roll(a,1,axis=0)
  snow=match('snow')
  floating=coords(snow&(below==air),X,Z)
  tech=coords(snow&np.isin(below,protected),X,Z)
  assert not holes.any() and not floating and not tech
  wood=np.isin(a,[i for i,v in enumerate(names) if v in ('spruce_log','stripped_spruce_log') and str(states[i].get('Properties',{}).get('axis'))=='y'])
  loose=coords(wood&np.roll(wood,-1,axis=0)&np.roll(wood,-2,axis=0)&(below==air),X,Z)
  print(n,len(be),int(unique.sum()),int(holes.sum()),len(floating),len(tech),len(loose),floating[:2],tech[:2],loose[:2],flush=True)
  if n==1:
   assert any(int(item['Slot'])==4 and str(item['id'])=='whiteout:fuel_canister' for item in be[8402,71,8388]['Items'])
   for key in ('whiteout:story_thermos','whiteout:old_generator','whiteout:old_telephone','whiteout:forest_wall_map','whiteout:radio_receiver','whiteout:fuse_panel'):
    print(key,coords(match(key),X,Z)[:4],flush=True)
 a,_=plot(p,7776,8240,80,96);b,_=plot(old,7776,8240,80,96)
 changes=coords(a!=b,7776,8240)
 assert all(7828<=x<=7843 and 8279<=z<=8291 or x in (7826,7827) and z==8285 for x,y,z in changes)
 print("Lobby OK")
if __name__=='__main__':audit(*map(Path,sys.argv[1:]))
