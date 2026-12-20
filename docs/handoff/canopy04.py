"""Rebuild the continuous upper forest, including crowns straddling a protected stand."""
from session02 import *
import math,random
def improve(p):
 p=Path(p).resolve()
 assert 'saves' not in p.parts and not (p/'session.lock').exists()
 a,be=plot(p);t=a.copy();rng=random.Random(417)
 needle=block('minecraft:spruce_leaves',persistent='true',distance='1',waterlogged='false')
 bark=block('minecraft:spruce_log',axis='y')
 dry=block('minecraft:stripped_spruce_log',axis='y')
 snow=[block('minecraft:snow',layers=str(i)) for i in range(1,4)]
 # Tall trunks cross at least five sections of the canopy belt vertically.
 roots=np.isin(a[81:86],[bark,dry]).all(axis=0)
 y0=86
 wood=[i for i in range(len(states)) if name(i) in ('spruce_leaves','spruce_log','stripped_spruce_log')]
 old=np.isin(a[y0:120],wood)
 u=t[y0:120]
 u[old|((np.isin(u,[i for i in range(len(states)) if name(i)=='snow']))&np.isin(a[y0-1:119],wood))]=air
 # Include short stems where the fork contained a horizontal log.
 roots|=np.isin(t[85],[bark,dry])&np.isin(a[86],[bark,dry])
 for z,x in zip(*np.where(roots)):
  z,x=int(z),int(x)
  height=rng.randint(7,19)+round(3*math.sin(.13*x)*math.cos(.14*z))
  if rng.random()<.14:height=rng.randint(2,6)
  top=y0+height
  if any(v not in (air,needle,*snow) for v in t[y0:top+2,z,x]):continue
  t[y0:top,z,x]=t[85,z,x]
  if t[85,z,x]==dry and rng.random()<.36:
   t[top,z,x]=snow[0];continue
  phase=rng.random()*math.tau
  for y in range(top-1,83,-2):
   radius=min(3.7,1.05+(top-y)*.18)
   phase+=rng.uniform(.4,1.4)
   for ray in range(7):
    angle=phase+ray*math.tau/7
    length=max(1,round(radius*rng.uniform(.62,1.15)))
    for r in range(1,length+1):
     i=x+round(math.cos(angle)*r);j=z+round(math.sin(angle)*r)
     if not (0<=i<256 and 0<=j<256):break
     k=y-(r>=3)
     if t[k,j,i] not in (air,needle,*snow):break
     t[k,j,i]=needle
     if not t[k-1,j,i] and rng.random()<.48:t[k-1,j,i]=needle
     if not t[k+1,j,i] and rng.random()<(.27 if r==length else .54):t[k+1,j,i]=rng.choice(snow)
  t[top:top+2,z,x]=needle
  if not t[top+2,z,x]:t[top+2,z,x]=snow[0]
 # Detached snow left by old sideways boughs.
 s=t[76:120]
 snow_ids=[i for i in range(len(states)) if name(i)=='snow']
 for j in range(76,120):
  t[j][np.isin(t[j],snow_ids)&(t[j-1]==air)]=air
 assert not (np.isin(s,snow_ids)&(t[75:119]==air)).any()
 for x,y,z in be:
  if 0<=y<160:assert a[y,z-8192,x-8192]==t[y,z-8192,x-8192]
 changes={};update(p,a,t,be,be,8192,8192,changes);save(p,changes)
 b,nb=plot(p)
 assert np.array_equal(t,b) and be==nb
 print('Canopy',int(roots.sum()),len(changes),int((a!=t).sum()))
if __name__=='__main__':improve(sys.argv[1])
