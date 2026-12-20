"""Apply to a disposable copy only. Re-read every plot after writing."""
from session02 import *

def brace(t):
 # Connect isolated tops to grounded trees at canopy height, never across a path below.
 wood=[k for k in range(len(states)) if name(k)=='spruce_log']
 axes={str(states[k]['Properties']['axis']):k for k in wood}
 mask=np.isin(t,wood)
 roots=set()
 def component(start):
  points={start};todo=[start];ground=False
  while todo:
   h,z,x=todo.pop()
   for p in ((h-1,z,x),(h+1,z,x),(h,z-1,x),(h,z+1,x),(h,z,x-1),(h,z,x+1)):
    if not (0<=p[1]<256 and 0<=p[2]<256):continue
    if mask[p]:
     if p not in points:points.add(p);todo.append(p)
    elif p[0]<h and name(t[p]) not in ('air','snow','spruce_leaves'):ground=True
  return points,ground
 loose=np.isin(t,[axes['y']])&(np.roll(t,1,axis=0)==air)&np.roll(mask,-1,axis=0)&np.roll(mask,-2,axis=0)
 for start in zip(*np.where(loose)):
  if start in roots:continue
  group,ground=component(start)
  if ground:roots.update(group);continue
  todo=collections.deque((p,[]) for p in sorted(group,reverse=True) if 76<=p[0]<125)
  seen=set(group)
  while todo:
   (h,z,x),path=todo.popleft()
   for p,axis in (((h-1,z,x),"y"),((h+1,z,x),"y"),((h,z,x-1),'x'),((h,z,x+1),'x'),((h,z-1,x),'z'),((h,z+1,x),'z')):
    if p[0]<76 or p in seen or not (0<=p[1]<256 and 0<=p[2]<256):continue
    seen.add(p)
    if mask[p]:
     other,ok=component(p)
     if ok:
      for pos,key in path:t[pos]=axes[key];mask[pos]=True
      roots.update(group);todo.clear();break
    elif len(path)<10 and name(t[p]) in ('spruce_leaves','air'):
     todo.append((p,path+[(p,axis)]))
  assert start in roots,start

def repair(p):
 for i in range(10):
  X,Z=8192+384*(i%3),8192+384*(i//3)
  a,be=plot(p,X,Z)
  t=a.copy()
  names=[name(k) for k in range(len(states))]
  logs=[k for k,v in enumerate(states) if names[k]=='spruce_log' and str(v.get('Properties',{}).get('axis'))=='y']
  wood=np.isin(a,logs)
  unsupported=np.roll(a,1,axis=0)==air
  snow=np.isin(a,[k for k,v in enumerate(names) if v=='snow'])
  for y,z,x in zip(*np.where(snow&unsupported)):
   if names[a[y-2,z,x]] in ('dirt','podzol'):t[y-1,z,x]=a[y,z,x]
   else:assert y in (77,92,98,102),(x,y,z)
   t[y,z,x]=air
  gaps=wood&np.roll(wood,-1,axis=0)&np.roll(wood,-2,axis=0)&unsupported
  for y,z,x in zip(*np.where(gaps)):
   # Preserve road clearances and avoid growing trunks through roofs.
   if names[a[y-2,z,x]] in ('dirt','podzol','spruce_log'):
    t[y-1,z,x]=a[y,z,x]
   elif y>=76 and a[y-2,z,x]==air and names[a[y-3,z,x]]=='dirt':
    t[y-2:y,z,x]=a[y,z,x]
  brace(t)
  assert not any(pos in be for pos in coords(t!=a,X,Z))
  changes={}
  update(p,a,t,be,be,X,Z,changes)
  save(p,changes)
  v,other=plot(p,X,Z)
  assert np.array_equal(t,v) and other==be
  print(i+1,int((t!=a).sum()),flush=True)

if __name__=='__main__':
 candidate=Path(sys.argv[1])
 assert candidate.name=='WHITEOUT_SESSION045' and not (candidate/'session.lock').exists()
 repair(candidate)
