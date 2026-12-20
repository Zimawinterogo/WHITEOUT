"""Transfer only reviewed C1 differences to matching cells of a pristine staged ten-plot map."""
from session02 import *
import shutil

def release(original,preview,dst):
 assert not dst.exists() and 'saves' not in dst.resolve().parts
 assert not (preview/'session.lock').exists()
 shutil.copytree(preview,dst)
 base,_=plot(original)
 art,front=plot(preview)
 sites=json.loads((preview/'whiteout-signal-sites.json').read_bytes())
 notes=[tuple(map(int,row.split('=')[1].split(','))) for row in (preview/'whiteout-correspondence-anchors.properties').read_text().splitlines()]
 assert len(notes)==9
 # The Session 03 checkpoint repair already exists on every plot. A lowered
 # lantern column is the only shared decoration in the repaired strip.
 shared=art!=base
 shared[:,211:240,120:135]=False
 for x,z in [(8324,8405),(8316,8411),(8324,8417),(8318,8423)]:
  shared[71:74,z-8192,x-8192]=True
 for n in range(2,11):
  dx,y,dz=sites[str(n)]['exit']
  dx-=8320;dz-=8426
  assert (dx,dz)==((n-1)%3*384,(n-1)//3*384) and y==71
  X,Z=8192+dx,8192+dz
  a,be=plot(preview,X,Z);before,_=plot(original,X,Z)
  keep=(before!=base)
  allowed=shared & ~keep
  for i in np.unique(a):
   if name(i).startswith('whiteout:') or 'door' in name(i):allowed[a==i]=False
  for x,h,z in be:allowed[h,z-Z,x-X]=False
  for x,h,z in [notes[n-2],*sites[str(n)].values(),*([(8719,74,8774)] if n==5 else [])]:
   if X<=x<X+256 and Z<=z<Z+256:
    allowed[h-1:h+3,max(0,z-Z-1):z-Z+2,max(0,x-X-1):x-X+2]=False
  t=a.copy();t[allowed]=art[allowed]
  assert np.array_equal(a[keep],t[keep])
  nb=dict(be)
  for z in (8390,8391):
   k=(8234+dx,75,z+dz)
   if k not in be:continue
   f=be[k].get('front_text',{})
   if z==8391 and sum('СМЕНЫ:' in v for v in f.get('messages',[]))<2:continue
   if z==8390 and not any('ИГОРЬ' in v for v in f.get('messages',[])):continue
   nb[k]=copy.deepcopy(be[k]);face=nb[k]['front_text']
   face['has_glowing_text']=N.Byte(0);face['color']=N.String('white')
   if z==8391:face['messages']=copy.deepcopy(front[8234,75,z]['front_text']['messages'])
  edits={};update(dst,a,t,be,nb,X,Z,edits);save(dst,edits)
  actual,entities=plot(dst,X,Z)
  assert np.array_equal(actual,t) and entities==nb
  x,h,z=notes[n-2];assert name(actual[h,z-Z,x-X])=='whiteout:folded_note'
  if n==5:assert np.array_equal(actual[73:77,197:200,142:145],a[73:77,197:200,142:145])
  print(n,int(keep.sum()),len(edits),int(allowed.sum()),flush=True)
 d=N.load(dst/'level.dat');data=d['Data']
 assert 'Player' not in data and not (dst/'playerdata').exists()
 assert [data['Spawn'+k] for k in 'XYZ']==[7837,66,8284]
 data['LevelName']=N.String('ИГРАТЬ | Whiteout — Сигнал 04 · Север')
 d.save()
if __name__=='__main__':release(*map(Path,sys.argv[1:]))
