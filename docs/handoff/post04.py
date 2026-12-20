"""Lower the abandoned checkpoint pad in a disposable Session 03 copy."""
from session02 import Path, json, plot, name, air, block, update, save

def repair(out):
 out=Path(out)
 assert 'saves' not in out.resolve().parts and not (out/'session.lock').exists()
 sites,loops=[out/f'whiteout-{part}.json' for part in ('signal-sites','forest-loop')]
 points=json.loads(sites.read_bytes())
 data=json.loads(loops.read_bytes())
 routes={r['id']:r for r in data['routes']}
 changes={}
 expected=[]
 snow=block('minecraft:snow',layers='1')
 gravel=block('minecraft:gravel')
 for n in range(10):
  dx=n%3*384;dz=n//3*384
  x0,z0=8304+dx,8400+dz
  a,be=plot(out,x0,z0,32,48)
  t=a.copy()
  stairs=a[71,3,12]
  assert name(stairs)=='spruce_stairs'
  for z in range(3,32):
   for x in range(8,23):
    lane=13<=x<=19
    if not lane and name(a[71,z,x]) not in ('gravel','spruce_stairs'):continue
    assert name(a[72,z,x]) in ('air','gravel','spruce_stairs','snow')
    t[70,z,x]=gravel if lane else block('minecraft:dirt')
    t[71,z,x]=air if lane else snow
    t[72,z,x]=air
  for x,z in [(20,5),(12,11),(20,17),(14,23)]:
   assert [name(v) for v in a[73:76,z,x]]==['stripped_spruce_log','white_concrete','lantern']
   t[71:74,z,x]=a[73:76,z,x]
   t[74:76,z,x]=air
  t[71,30,13:20]=stairs
  t[71,31,13:20]=gravel
  t[72,31,13:20]=stairs
  assert not any(a[y,z-z0,x-x0]!=t[y,z-z0,x-x0] for x,y,z in be if 0<=y<160)
  update(out,a,t,be,be,x0,z0,changes)
  expected.append((x0,z0,t[70:76,3:32,8:23].copy()))
  dest=points[str(n+1)]['exit']
  assert dest==[8320+dx,73,8428+dz]
  dest[1:]=[71,8426+dz]
  r=routes[f'plot_{n+1:02}_next']
  assert r['z1']==8428+dz and r['dy']==0
  r.update(z1=8426+dz,z2=8427+dz,x1=8317+dx,x2=8323+dx,dz=r['dz']+2,dy=1)
 save(out,changes)
 for x,z,t in expected:
  assert (plot(out,x,z,32,48)[0][70:76,3:32,8:23]==t).all()
 for f,d in [(sites,points),(loops,data)]:f.write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding='utf8')
 print('Checkpoint geometry read back on 10 plots,',len(changes),'chunks')
