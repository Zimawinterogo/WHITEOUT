"""Mansard repairs and snowbound grounds, applied exclusively to a disposable map."""
from session02 import Path, plot, block, states, prop, name, update, save, air, np
import random

def improve(out):
 out=Path(out)
 assert 'saves' not in out.resolve().parts and not (out/'session.lock').exists()
 a,be=plot(out,7776,8240,80,96)
 t=a.copy()
 def at(x,y,z):return t[y,z-8240,x-7776]
 def put(x,y,z,v,old='air'):
  assert 7780<=x<=7853 and 64<=y<=98 and 8246<=z<=8322
  assert (x,y,z) not in be and name(at(x,y,z))==old,(x,y,z,name(at(x,y,z)),old)
  t[y,z-8240,x-7776]=v
 def b(s,**props):return block('minecraft:'+s,**props)
 def snow(k):return b('snow',layers=str(k))
 def log(axis='y'):return b('spruce_log',axis=axis)
 leaf=b('spruce_leaves',distance='7',persistent='true',waterlogged='false')
 pane=b('light_gray_stained_glass_pane')
 rng=random.Random(8285)
 # Separate lantern bracket from the unsupported masonry extension.
 for y in range(70,75):put(7826,y,8285,air,{70:'lantern',74:'stone_brick_slab'}.get(y,'chain'))
 put(7827,74,8285,air,'stone_brick_stairs')
 for y in range(64,70):put(7824,y,8285,log() if y>64 else b('cobblestone'))
 for x in (7825,7826):put(x,69,8285,log('x'))
 for x in range(7824,7827):put(x,70,8285,snow(2))
 put(7825,68,8285,b('spruce_stairs',facing='west',half='top',shape='straight',waterlogged='false'))
 put(7826,68,8285,b('chain',axis='y',waterlogged='false'))
 put(7826,67,8285,b('lantern',hanging='true',waterlogged='false'))
 for x in range(7828,7844):
  for z in range(8279,8292):
   for y in range(64,75):
    i=at(x,y,z);n=name(i)
    if n=='glass_pane':
     put(x,y,z,prop(pane,**{k:str(v) for k,v in states[i]['Properties'].items()}),n)
    if n=='oak_leaves':
     put(x,y,z,leaf,n)
     if not at(x,y+1,z):put(x,y+1,z,snow(rng.randint(1,4)))
    if y==64 and n in ('dirt','grass_block','black_concrete') and (x<=7830 or x>=7841 or z<=8281 or z>=8288):
     put(x,y,z,b(rng.choice(['andesite','stone_bricks','cracked_stone_bricks'])),n)
    if y==74 and n=='stone_brick_slab' and name(at(x,73,z))=='spruce_planks':
     put(x,y,z,snow(rng.randint(4,6)),n)
 for x,z in [(7830,8280),(7836,8280),(7841,8280),(7838,8290),(7840,8290)]:
  if not at(x,68,z):put(x,68,z,b('light_blue_stained_glass_pane',north='false',south='false',west='false',east='false',waterlogged='false'))
 # A stack of split timber and a low windbreak fence with an open front.
 for z in range(8284,8289):
  for y in range(64,66+(8285<=z<=8287)):put(7845,y,z,log('x'))
  put(7845,y+1,z,snow(3))
 for x0,x1 in [(7817,7829),(7837,7848)]:
  for x in range(x0,x1+1):
   if x in (x0,x1) or (x-x0)%4==0:
    for y in [64,65]:put(x,y,8271,log())
    put(x,66,8271,snow(2))
   else:put(x,64,8271,b('spruce_fence',east='true',west='true',north='false',south='false',waterlogged='false'))
 # Vary canopy width, missing branches and snow loads. Keep the walk to the porch open.
 for x,z,h in [(7817,8276,10),(7818,8287,13),(7821,8295,8),(7827,8299,12),(7834,8297,9),
                (7842,8301,13),(7848,8295,10),(7850,8282,12),(7847,8275,7),(7822,8266,9),(7845,8263,11)]:
  for y in range(64,64+h):put(x,y,z,log())
  for y in range(64+h,66,-1):
   r=min(3,(64+h-y+1)//2)
   for u in range(x-r,x+r+1):
    for v in range(z-r,z+r+1):
     if at(u,y,v) or abs(u-x)+abs(v-z)>r+int(r>1) or (r and rng.random()<.17):continue
     put(u,y,v,leaf)
     if not at(u,y+1,v) and rng.random()<.66:put(u,y+1,v,snow(rng.randint(1,3)))
  for u in range(x-3,x+4):
   for v in range(z-3,z+4):
    k=6-abs(u-x)-abs(v-z)+rng.randint(-2,1)
    if k>0 and not at(u,64,v):put(u,64,v,snow(k))
 for x in range(7823,7847):
  for z in range(8273,8296):
   if (7830<=x<=7835 and z<=8281) or (7828<=x<=7843 and 8280<=z<=8290):continue
   k=5-max(0,7829-x,x-7842)-max(0,8280-z,z-8290)+rng.randint(-2,1)
   if k>0 and not at(x,64,z):put(x,64,z,snow(k))
 # Neither the spawn aisle nor any part of the six-block menu can change.
 aisle=np.s_[66:69,43:48,55:65]
 assert np.array_equal(t[aisle],a[aisle])
 board=np.isin(a,[i for i in np.unique(a) if name(i)=='whiteout:story_board'])
 assert np.count_nonzero(board)==6 and np.array_equal(t[board],a[board])
 changes={}
 update(out,a,t,be,be,7776,8240,changes)
 save(out,changes)
 assert np.array_equal(plot(out,7776,8240,80,96)[0],t)
 print('Mansard readback',np.count_nonzero(a!=t),'edits',len(changes),'chunks')
