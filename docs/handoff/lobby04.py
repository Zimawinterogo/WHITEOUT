"""Isolated mansard repairs, applied exclusively to a disposable map."""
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
 leaf=b('spruce_leaves',distance='7',persistent='true',waterlogged='false')
 pane=b('light_gray_stained_glass_pane')
 rng=random.Random(8285)
 # Separate lantern bracket from the unsupported masonry extension.
 for y in range(70,75):put(7826,y,8285,air,{70:'lantern',74:'stone_brick_slab'}.get(y,'chain'))
 put(7827,74,8285,air,'stone_brick_stairs')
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
 # Preserve the empty lobby outside the original building.
 outside=np.ones((96,80),dtype=bool)
 outside[39:52,52:68]=False
 outside[45,50:52]=False  # removed cantilever
 assert np.array_equal(t[:,outside],a[:,outside])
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
