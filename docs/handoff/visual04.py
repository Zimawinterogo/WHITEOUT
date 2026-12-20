"""C1-only winter art. Run on a new staging copy after post04. No output writes by default."""
from session02 import *
import random,math
def improve(p,apply=False):
 p=Path(p).resolve()
 assert 'saves' not in p.parts and not (p/'session.lock').exists()
 a,be=plot(p);t=a.copy();nb=dict(be);rng=random.Random(404)
 def at(x,y,z):return name(t[y,z-8192,x-8192])
 def put(x,y,z,k,**props):
  assert (x,y,z) not in be and 8192<=x<8448 and 8192<=z<8448
  t[y,z-8192,x-8192]=block('minecraft:'+k,**props) if isinstance(k,str) else k
 def swap(x,y,z,k):
  v=copy.deepcopy(states[t[y,z-8192,x-8192]])
  v['Name']=N.String(k if ':' in k else 'minecraft:'+k);put(x,y,z,idx(v))
 def snow(n):return block('minecraft:snow',layers=str(n))
 def log(axis):return block('minecraft:spruce_log',axis=axis)
 # Rebuild only stands rooted in soil. Keep clear of man-made surfaces and props.
 natural={'air','snow','grass_block','dirt','podzol','spruce_log','spruce_leaves','fern','short_grass','dead_bush','large_fern','stone','snow_block','brown_mushroom','red_mushroom'}
 clear=np.isin(a[71:119],[i for i in range(len(states)) if name(i) in natural]).all(axis=0)
 roots=[]
 for z,x in zip(*np.where(a[76]==log('y'))):
  x,z=int(x),int(z)
  if min(x,z,255-x,255-z)<6 or not clear[z-4:z+5,x-4:x+5].all():continue
  y=76
  while y>66 and a[y-1,z,x]==log('y'):y-=1
  if name(a[y-1,z,x]) not in ('dirt','grass_block','podzol','snow_block'):continue
  roots.append((x,y,z))
 forest=np.zeros_like(clear)
 for x,y,z in roots:
  forest[z-3:z+4,x-3:x+4]=True
 # Remove old overhanging branches, not the trunks of neighbouring stands.
 wood=[i for i in range(len(states)) if name(i) in ('spruce_leaves','snow') or (name(i)=='spruce_log' and i!=log('y'))]
 u=t[76:118];u[np.isin(u,wood)&forest]=air
 for x,y,z in roots:
  for h in range(y,118):
   if t[h,z,x]==log('y'):t[h,z,x]=air
 leaves=block('minecraft:spruce_leaves',distance='1',persistent='true',waterlogged='false')
 for x,y,z in roots:
  kind=rng.random();h=rng.randrange(11,22)
  if kind<.09:h=rng.randint(1,4)
  elif kind<.23:h=rng.randrange(5,10)
  elif kind>.93:h=rng.randrange(23,31)
  if math.hypot(x-78,z-87)<10 or math.hypot(x-185,z-42)<9:h=rng.randint(1,3)
  t[y:y+h,z,x]=log('y')
  if h<5:
   t[y+h,z,x]=snow(3)
   if rng.random()<.48 and all(t[y,z+1,x+i] in (air,snow(1),snow(2)) and name(t[y-1,z+1,x+i]) in ('dirt','podzol','grass_block') for i in range(4)):
    t[y,z+1,x:x+4]=log('x')
   continue
  dry=.23<=kind<.29
  for j in range(h-1,max(2,h//5),-2):
   rad=min(4,1+int((h-j)*.23))
   phase=rng.random()*6.28
   for ray in range(6):
    if rng.random()<.19:continue
    angle=phase+ray*math.pi/3
    for r in range(1,rad+1):
     i=x+round(math.cos(angle)*r);k=z+round(math.sin(angle)*r);l=y+j-int(r>=3)
     if dry and r>1:continue
     if t[l,k,i] in (air,leaves) or name(t[l,k,i])=='snow':
      t[l,k,i]=log('x' if abs(i-x)>abs(k-z) else 'z') if dry or r<rad-1 else leaves
      if not dry and not t[l+1,k,i] and rng.random()<.54:t[l+1,k,i]=snow(rng.randint(1,3))
      if not dry and not t[l-1,k,i] and rng.random()<.51:t[l-1,k,i]=leaves
  if not dry:t[y+h:y+h+2,z,x]=leaves
  # Leeward drifts and granite outcrops.
  for dz in range(-2,3):
   for dx in range(-2,3):
    if abs(dx)+abs(dz)>3:continue
    for l in range(y-1,y+2):
     if name(t[l,z+dz,x+dx])!='snow':continue
     if name(t[l-1,z+dz,x+dx]) not in ('grass_block','podzol','dirt'):continue
     t[l,z+dz,x+dx]=snow(min(7,1+max(0,dx+1)+rng.randrange(3)))
     if rng.random()<.018 and not t[l+1,z+dz,x+dx]:
      t[l,z+dz,x+dx]=block('minecraft:'+rng.choice(['andesite','mossy_cobblestone','tuff']))
      t[l+1,z+dz,x+dx]=snow(2)
 # Preserve continuous frozen surface, break up shoreline with snow fingers.
 ice=np.isin(a[70],[i for i in range(len(states)) if name(i) in ('ice','packed_ice')])
 for z,x in zip(*np.where(ice)):
  edge=not ice[z-3:z+4,x-3:x+4].all()
  if name(t[71,z,x]) not in ('air','snow') or t[72,z,x] or abs(x-128)<6:continue
  v=math.sin(x*.25+z*.47)+.6*math.cos(.7*z-.12*x)+rng.random()*.4
  if v>(.35 if edge else 1.52):t[71,z,x]=snow(1+int(edge and v>1))
  if edge and v<-.9:t[70,z,x]=block('minecraft:packed_ice')
 # Dispatch bunkhouse. Timber dado, washed plaster, two work zones and ceiling ties.
 for x in range(8233,8242):
  for z in range(8386,8407):
   for y in range(73,79):
    k=at(x,y,z)
    if k.startswith('waxed_weathered'):
     put(x,y,z,'dark_oak_planks' if y==73 else 'spruce_planks' if y>=76 else 'cyan_terracotta')
    elif k=='red_carpet':put(x,y,z,'gray_carpet' if x in (8236,8237) else 'brown_carpet' if z<8392 or z>8400 else 'light_gray_carpet')
    elif k=='decocraft:single_bed_palm_purple':swap(x,y,z,'decocraft:single_bed_palm_gray')
    elif k=='brown_carpet' and y==78:put(x,y,z,'white_carpet')
    elif y==76 and z in (8388,8393,8399,8404) and k=='air':put(x,y,z,log('x'))
 for pos,v in be.items():
  if 'front_text' not in v:continue
  if sum('СМЕНЫ:' in s for s in v['front_text']['messages'])<2:continue
  nb[pos]=copy.deepcopy(v);f=nb[pos]['front_text'];f['has_glowing_text']=N.Byte(0)
  f['messages']=N.List[N.String]([N.String(json.dumps(s,ensure_ascii=False)) for s in ['','СМЕНЫ','────────','']])
 # The adjoining shift hours are on a separate board. Retain the precise schedule.
 pos=(8234,75,8390)
 nb[pos]=copy.deepcopy(be[pos]);nb[pos]['front_text']['has_glowing_text']=N.Byte(0)
 for pos in [(8234,75,8390),(8234,75,8391)]:
  nb[pos]['front_text']['color']=N.String('white')
 # Records rack, low storage under the windows and a timber divider at the bunks.
 for x,z,k in [(8234,8394,'bookshelf'),(8234,8395,'bookshelf'),(8234,8398,'brown_glazed_terracotta'),(8235,8398,'brown_glazed_terracotta'),(8240,8388,'gray_glazed_terracotta')]:
  assert at(x,73,z)=='red_carpet' or at(x,73,z).endswith('_carpet')
  if at(x,74,z)!='air':continue
  put(x,73,z,k,**({'facing':'east' if x==8234 else 'north'} if k!='bookshelf' else {}))
  if k=='bookshelf':
   put(x,74,z,k)
   if at(x,75,z)=='air':put(x,75,z,'spruce_slab',type='bottom',waterlogged='false')
 for y in range(73,76):
  if at(8234,y,8399) in ('air','light_gray_carpet','brown_carpet'):put(8234,y,8399,log('y'))
 # Road stays legible from both sides. Preserve sign backings and gate fixtures.
 lamps=0
 for x,y,z in coords(a==block('minecraft:white_concrete')):
  if at(x,y-1,z)!='stripped_spruce_log' or at(x,y+1,z)!='lantern':continue
  put(x,y-1,z,'cobbled_deepslate')
  put(x,y,z,'spruce_fence',east='false',west='false',north='false',south='false',waterlogged='false')
  put(x,y+1,z,'soul_lantern',hanging='false',waterlogged='false');lamps+=1
 for x in range(8314,8327):
  if x in (8314,8315,8325,8326):put(x,77,8433,'yellow_glazed_terracotta',facing='north')
  else:put(x,77,8433,'yellow_terracotta' if x in (8316,8324) else 'polished_andesite')
  for z in range(8434,8439):
   if at(x,77,z)=='iron_block':put(x,77,z,'stone_bricks' if x%4 else 'polished_andesite')
  if at(x,76,8434)=='ochre_froglight':put(x,76,8434,'polished_andesite')
  for z in range(8424,8434):
   for y in range(77,83):
    if at(x,y,z) in ('spruce_leaves','snow') and (y>78 or z<8433):put(x,y,z,air)
 for x in (8316,8324):
  if at(x,76,8435)=='air':put(x,76,8435,'lantern',hanging='true',waterlogged='false')
 # A windbreak on the last strip inside the black perimeter. Never replace wall or gate cells.
 for x in range(8312,8331):
  z=8446 if x%3 else 8447
  if x==8323 or at(x,71,z) not in ('air','snow'):continue
  height=rng.randint(6,12) if x%3==0 else rng.randint(2,4)
  for i in range(height):
   if at(x,71+i,z) not in ('air','snow','spruce_leaves'):break
   put(x,71+i,z,log('y') if height>4 else ('tuff' if i else 'andesite'))
   if i>2:
    for dx in [-1,1]:
     if at(x+dx,71+i,z)=='air':put(x+dx,71+i,z,leaves)
  if at(x,71+height,z)=='air':put(x,71+height,z,snow(3))
 # Utility stacks adjacent to existing hardstanding, never over an interaction.
 for x,y,z,k,d in [(8242,72,8387,'gray','east'),(8243,72,8387,'brown','south'),(8242,72,8398,'brown','east'),(8399,71,8384,'brown','north'),(8400,71,8384,'brown','north'),(8376,71,8415,'gray','north'),(8377,71,8415,'brown','north')]:
  if at(x,y,z) not in ('air','snow') or at(x,y-1,z) in ('air','snow') or at(x,y+1,z)!='air':continue
  put(x,y,z,k+'_glazed_terracotta',facing=d)
  if k=='brown' and x%2:put(x,y+1,z,snow(2))
 for x in range(8242,8246):
  if at(x,72,8405) in ('air','snow') and at(x,71,8405) in ('dirt','terracotta','coarse_dirt'):
   put(x,72,8405,log('x'))
 # Repaint the starting house runner, retain exact shapes and furniture.
 for x,y,z in coords(a==block('chipped:windmill_red_carpet')):
  if 8298<x<8326 and 8298<z<8325:put(x,y,z,'brown_carpet' if x%5 else 'gray_carpet')
 for x,y,z in be:
  if 0<=y<160:assert a[y,z-8192,x-8192]==t[y,z-8192,x-8192],(x,y,z)
 changes={};update(p,a,t,be,nb,8192,8192,changes)
 report=dict(trees=len(roots),lamps=lamps,blocks=int((a!=t).sum()),chunks=sorted(changes),signs=[k for k in be if nb[k] is not be[k]])
 print({**report,'chunks':len(changes)})
 if apply:
  save(p,changes)
  after,entities=plot(p)
  assert np.array_equal(t,after) and set(entities)==set(nb)
  (p.parent/'c1-report.json').write_text(json.dumps(report))
if __name__=='__main__':improve(Path(sys.argv[1]),'--apply' in sys.argv)
