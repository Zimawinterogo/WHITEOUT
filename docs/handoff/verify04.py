"""Compare final preview vs live-world backup. Only the checkpoint may change outside C1."""
from session02 import *
import zipfile
def verify(src,dst):
 for n in range(10):
  X=8192+n%3*384;Z=8192+n//3*384
  a,old=plot(src,X,Z);t,new=plot(dst,X,Z)
  assert set(old)==set(new)
  for k,v in old.items():
   x,y,z=k
   if k not in ((8234,75,8390),(8234,75,8391)):assert v==new[k],k
   assert a[y,z-Z,x-X]==t[y,z-Z,x-X],k
  for i in np.unique(a[a!=t]):
   assert not name(i).startswith('whiteout:'),name(i)
  if n:
   mask=a!=t;mask[70:76,211:240,120:135]=False
   assert not mask.any(),n
  print(n+1,len(old),int((a!=t).sum()),flush=True)
 data=N.load(dst/'level.dat')['Data']
 assert 'Player' not in data and not (dst/'playerdata').exists()
 assert not json.loads((dst/'whiteout-zones.json').read_bytes())['storyLobby']['started']
 with zipfile.ZipFile(dst/'resources.zip') as z:assert z.testzip() is None
if __name__=='__main__':verify(*map(Path,sys.argv[1:]))
