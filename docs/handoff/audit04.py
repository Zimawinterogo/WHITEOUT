"""Inventory baseline and compare a second ten-plot world without writing either."""
from session02 import *
import hashlib
def audit(p,q):
 for n in range(10):
  X,Z=8192+384*(n%3),8192+384*(n//3)
  a,be=plot(p,X,Z);t,nb=plot(q,X,Z)
  diff=coords(a!=t,X,Z)
  print(n+1,len(be),len(nb),len(diff),collections.Counter((name(a[y,z-Z,x-X]),name(t[y,z-Z,x-X])) for x,y,z in diff).most_common(5),flush=True)
  yield dict(cycle=n+1,origin=[X,Z],baseline=hashlib.sha256(a.tobytes()).hexdigest(),protected=sorted(be),changes=diff)
if __name__=='__main__':
 p,q,r=map(Path,sys.argv[1:])
 r.write_text(json.dumps(list(audit(p,q))))
