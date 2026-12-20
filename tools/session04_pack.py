"""Build the Session 04 world-local pack and comparison sheets. Requires Pillow.
Usage: python tools/session04_pack.py OUTPUT CLIENT_JAR WORLD_PACK
World resources are preserved. Client textures are used only for the comparison sheet.
"""
import io,sys,json,random,zipfile
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageColor
out=Path(sys.argv[1])
out.mkdir(parents=True,exist_ok=True)
client=zipfile.ZipFile(sys.argv[2])
base=zipfile.ZipFile(sys.argv[3])
r=random.Random(4803)
N=32
rgb=lambda s:ImageColor.getrgb('#'+s)
def shade(s,k):
 return tuple(max(0,min(255,c+k)) for c in rgb(s))
def surface(color,noise=5):
 im=Image.new('RGBA',(N,N))
 for y in range(N):
  for x in range(N):
   im.putpixel((x,y),shade(color,r.randint(-noise,noise)))
 return im
def fleck(im,color,n,w=3,h=1,noise=6):
 d=ImageDraw.Draw(im)
 for _ in range(n):
  x,y=r.randrange(N),r.randrange(N)
  d.rectangle((x,y,x+r.randrange(w),y+r.randrange(h)),shade(color,r.randint(-noise,noise)))
 return im
def boards(c):
 im=surface(c)
 d=ImageDraw.Draw(im)
 for i in range(0,N,8):
  t=r.randint(-5,4)
  for _ in range(28):
   x,y=r.randrange(N),i+r.randrange(1,8)
   d.line((x,y,x+r.randrange(1,10),y),shade(c,t+r.randint(-11,11)))
  d.line((0,i,31,i),shade(c,-29))
  d.line((0,i+1,31,i+1),shade(c,13))
  a=r.randint(5,25)
  d.line((a,i+1,a,i+7),shade(c,-27))
  for k in [2,6]:d.point((a-2,i+k),rgb('37302a'))
  if i%16==0:d.ellipse((a+3,i+3,a+7,i+5),outline=shade(c,-18))
 return fleck(im,c,20,4,1,15)
def leaf():
 im=Image.new('RGBA',(N,N))
 d=ImageDraw.Draw(im)
 for i in range(39):
  a,b=r.randrange(N),r.randrange(N)
  dark=r.choice(['1a3030','2e4240','3f5650','435b54'])
  for j in range(12):
   x=(a+j)%N;y=(b+j//3)%N
   d.point((x,y),shade(dark,-11))
   for k in range(1,r.randint(3,6)):
    d.point(((x-k//2)%N,(y+k)%N),shade(dark,r.randint(-9,9)))
   if i%5==0:
    d.point((x,y),rgb('9caeb2'));d.point((x,(y-1)%N),rgb('cdd9e0'))
 return im
def ice(trans):
 im=fleck(surface('82a0b4' if trans else '98adbf'),'acbece',41,7,2)
 d=ImageDraw.Draw(im)
 for x,y in [(0,14),(16,19),(30,1)]:
  for j in range(12):
   a,b=x+r.randint(-3,4),y+r.randint(1,3)
   d.line((x,y,a,b),rgb('708ca0'))
   d.line((x+1,y,a+1,b),rgb('cad9e1'))
   x,y=a,b
 if trans:im.putalpha(164)
 return im
def glass():
 im=Image.new('RGBA',(N,N));d=ImageDraw.Draw(im)
 for k in range(4):
  for i in range(N):
   d.line((i,0,i,r.choice([0,1,1,2,3,5])),shade('bfd3da',r.randint(-16,18)))
  im=im.rotate(90);d=ImageDraw.Draw(im)
 d.line((6,13,12,7),rgb('c1d5df'));d.line((7,14,8,13),rgb('bfd3da'))
 return im
def cloth(c):
 im=surface(c,7);d=ImageDraw.Draw(im)
 for y in range(N):
  for x in range((y//2)%2,N,4):d.line((x,y,x+1,y),shade(c,r.randint(-16,-3)))
 return fleck(im,c,25,3,2,12)
def cement(c):
 im=fleck(surface(c),c,92,3,3,9)
 return fleck(im,c,25,2,1,19)
def panel(c):
 im=surface(c);d=ImageDraw.Draw(im)
 d.rectangle((0,0,31,31),outline=shade(c,-39))
 d.line((1,1,30,1),shade(c,29))
 for x in (3,28):
  for y in (3,27):
   d.rectangle((x,y,x+1,y+1),shade(c,-31));d.point((x,y),shade(c,31))
 return fleck(im,'754631',8,2,3)
def hazard():
 im=panel('343636');d=ImageDraw.Draw(im)
 for y in range(5,27):
  for x in range(1,31):
   if (x+y)%16<8:d.point((x,y),shade('be8939',r.randint(-9,9)))
 return fleck(fleck(im,'684633',29),'424440',27)
def crate():
 im=boards('826346').rotate(90);d=ImageDraw.Draw(im)
 d.rectangle((1,1,30,30),outline=rgb('402f25'),width=4)
 d.rectangle((0,0,31,31),outline=rgb('9e7e5c'),width=4)
 for i,c in [(5,'432f26'),(4,'907253'),(2,'997859')]:d.line((3,28,28,3),rgb(c),width=i)
 for x in [0,26]:
  for y in [0,26]:
   d.rectangle((x,y,x+5,y+5),rgb('474944'));d.point((x+2,y+2),rgb('959285'))
 return fleck(im,'674833',18)
def cabinet():
 im=panel('566562');d=ImageDraw.Draw(im)
 d.rectangle((4,4,27,28),outline=rgb('25302f'))
 for i in range(7,14,2):
  d.line((9,i,22,i),rgb('899994'));d.line((9,i+1,22,i+1),rgb('24302f'))
 d.rectangle((8,18,16,23),rgb('c5bc94'));d.line((9,20,14,20),rgb('4c4938'))
 d.rectangle((23,16,24,23),rgb('292d2e'));d.point((21,18),rgb('c47b48'))
 return im
textures={'spruce_leaves':leaf(),'oak_leaves':leaf(),'snow':fleck(fleck(surface('dce5eb',3),'ccd9e2',42,5),'eef5fa',20),'ice':ice(True),'packed_ice':ice(False),'glass':glass(),
 'spruce_log':fleck(boards('57483a').rotate(90),'827267',35,1,7),
 'spruce_planks':boards('80674f'),'dark_oak_planks':boards('534135'),'oak_planks':boards('a58b68'),
 'red_wool':cloth('763c37'),'purple_wool':cloth('594957'),'gray_concrete':cement('636769'),
 'yellow_concrete':cement('b18b4c'),'iron_block':panel('888f90'),'weathered_cut_copper':panel('668279'),
 'yellow_glazed_terracotta':hazard(),'brown_glazed_terracotta':crate(),'gray_glazed_terracotta':cabinet()}
pack={}
def add(path,o):
 pack[path+'.json']=json.dumps(o,ensure_ascii=False).encode()
root='assets/minecraft/'
model=root+'models/block/'
def texture(name,im):
 b=io.BytesIO();im.save(b,'PNG');pack[root+'textures/block/'+name+'.png']=b.getvalue()
for k,v in textures.items():
 # Isolate materials referenced by WHITEOUT items by changing the block model instead.
 if k in ('iron_block','gray_concrete','yellow_concrete','spruce_planks','dark_oak_planks','oak_planks') or k.endswith('_leaves'):
  texture('north/'+k,v)
  add(model+k,{'parent':'minecraft:block/cube_all','textures':{'all':'minecraft:block/north/'+k}})
 elif k.endswith('glazed_terracotta'):
  texture('north/'+k,v)
  faces={face:'minecraft:block/north/'+k for face in ('particle','west','east','north','south','up','down')}
  if k.startswith('gray'):
   texture('north/case',panel('566562'))
   for face in ['west','east','north','up','down']:faces[face]='minecraft:block/north/case'
  add(model+k,{'parent':'minecraft:block/cube','textures':faces})
 else:texture(k,v)
def lamp(worn):
 parts=[]
 def box(a,b,t):
  parts.append({'from':a,'to':b,'faces':{f:{'texture':'#'+t,'uv':[0,0,16,16]} for f in ('north','south','west','east','up','down')}})
 box([5,0,5],[11,1,11],'iron')
 box([5.5,1,5.5],[10.5,2,10.5],'rust')
 box([6,2,6],[10,6.5,10],'light')
 for x in [5.5,10]:
  for z in [5.5,10]:box([x,2,z],[x+.5,6.5,z+.5],'iron')
 box([5.9,4,5.9],[10.1,4.35,10.1],'iron')
 box([5,6.5,5],[11,7.25,11],'iron')
 box([5.5,7.25,5.5],[10.5,8,10.5],'rust')
 box([6,8,6],[10,9,10],'snow' if not worn else 'iron')
 return {'ambientocclusion':False,'textures':{'iron':'minecraft:block/north/iron','rust':'minecraft:block/north/rust','light':'minecraft:block/north/'+('amber' if worn else 'warm'),'snow':'minecraft:block/snow','particle':'minecraft:block/north/iron'},'elements':parts}
for key,c in [('iron','373737'),('rust','80513a'),('warm','ffda8c'),('amber','eda353')]:
 im=surface(c,6)
 if key in ('warm','amber'):
  d=ImageDraw.Draw(im)
  for x in range(2,16):d.rectangle((x,x,31-x,31-x),outline=shade(c,x*5))
 texture('north/'+key,im)
for n in range(2):add(model+'north/lantern'+str(n),lamp(n))
add(root+'blockstates/soul_lantern',{'variants':{'hanging=false':[{'model':'minecraft:block/north/lantern'+str(i)} for i in range(2)],'hanging=true':{'model':'minecraft:block/soul_lantern_hanging'}}})
# Match the six timber families present in the map. Keep all vanilla part rotations.
for species,color in {'birch':'b7a383','jungle':'946c53','warped':'476867'}.items():
 key=species+'_planks'
 textures[key]=boards(color)
 texture('north/'+key,textures[key])
 add(model+key,{'parent':'minecraft:block/cube_all','textures':{'all':'minecraft:block/north/'+key}})
for species in ('spruce','oak','dark_oak','birch','jungle','warped'):
 ref='minecraft:block/north/'+species+'_planks'
 for part in ('stairs','stairs_inner','stairs_outer','slab','slab_top','fence_post','fence_side','fence_inventory','fence_gate','fence_gate_open','fence_gate_wall','fence_gate_wall_open'):
  path=model+species+'_'+part
  layout=json.loads(client.read(path+'.json'))
  assert all(v.split('/')[-1]==species+'_planks' for v in layout['textures'].values())
  add(path,{'parent':layout['parent'],'textures':dict.fromkeys(layout['textures'],ref)})
pack['pack.mcmeta']=json.dumps({'pack':{'pack_format':34,'description':'WHITEOUT / North Works   04'}}).encode()
with zipfile.ZipFile(out/'resources.zip','w',zipfile.ZIP_DEFLATED) as z:
 for k in base.namelist():
  if k not in pack:z.writestr(k,base.read(k))
 for k,v in pack.items():z.writestr(k,v)
with zipfile.ZipFile(out/'resources.zip') as z:
 assert z.testzip() is None
 assert set(z.namelist()) == set(base.namelist()) | set(pack)
 for path in set(base.namelist()) - set(pack):
  assert z.read(path)==base.read(path),path
 for variant in (0,1):
  obj=lamp(variant)
  for box in obj['elements']:
   assert all(lo<=a<b<=hi for a,b,lo,hi in zip(box['from'],box['to'],(5,0,5),(11,9,11)))
   assert all(f['texture'][1:] in obj['textures'] for f in box['faces'].values())
 for key in ('spruce_leaves','oak_leaves','ice','glass'):
  assert textures[key].getchannel('A').getextrema()[0]<255
 for path in pack:
  if path.endswith('.json'):
   o=json.loads(z.read(path))
   for ref in o.get('textures',{}).values():
    t=root+'textures/'+ref.split(':')[1]+'.png'
    assert t in pack or t in client.namelist(),t
print('pack',len(pack))

# Local contact sheets; the old column is never embedded into resources.zip.
def sheet(w,h,title,subtitle):
 im=Image.new('RGB',(w,h),'#162029');d=ImageDraw.Draw(im)
 d.text((32,19),title,font=ImageFont.load_default(24),fill='#ebf1f0')
 d.text((32,56),subtitle,font=ImageFont.load_default(15),fill='#cfaa70')
 return im,d
def tile(s,x,y,img,sz):
 t=img.convert('RGBA').resize((sz,sz),0);s.paste(t,(x,y),t)
s,d=sheet(1140,1000,'04   /   WHITEOUT      MATERIAL STUDY','LEFT   Session 03 world     /     RIGHT   Session 04      32 px')
for i,(k,v) in enumerate(textures.items()):
 x=32+(i%4)*275;y=98+(i//4)*150
 p=root+'textures/block/'+k+'.png'
 old=Image.open(io.BytesIO((base if p in base.namelist() else client).read(p)))
 tile(s,x,y,old,114);tile(s,x+120,y,v,114)
 d.text((x,y+119),k,font=ImageFont.load_default(15),fill='#c8d6d9')
s.save(out/'materials04.png')
def project(im,cx,cy,sz,blocks):
 # Parallel projection with a south-facing front, east side and top.
 for a,b,faces in blocks:
  x,y,z=a;X,Y,Z=b
  def face(p,u,v,t,light):
   def uv(pt):
    i,j,k=pt
    return cx+sz*(i-k)*.78,cy+sz*((i+k-16)*.38-j)
   px,py=uv(p);ux,uy=uv(u);vx,vy=uv(v)
   ux-=px;uy-=py;vx-=px;vy-=py;det=ux*vy-uy*vx
   def axis(i,j):
    return tuple(n*t.width/det for n in (i,j,-px*i-py*j))
   from PIL import ImageEnhance
   tmp=ImageEnhance.Brightness(t.convert('RGB')).enhance(light).convert('RGBA')
   layer=tmp.transform(im.size,Image.Transform.AFFINE,axis(vy,-vx)+axis(-uy,ux))
   im.paste(layer,(0,0),layer)
  face((X,Y,Z),(X,Y,z),(X,y,Z),faces[1],.68)
  face((x,Y,Z),(X,Y,Z),(x,y,Z),faces[0],.92)
  face((x,Y,z),(X,Y,z),(x,Y,Z),faces[2],1.10)
s,d=sheet(1270,430,'04   /   WHITEOUT      WORKS YARD','MODEL PROJECTIONS   /   preview only   /   lanterns enlarged')
for i,k in enumerate(['yellow','brown','gray']):
 front=textures[k+'_glazed_terracotta']
 side=Image.open(io.BytesIO(pack[root+'textures/block/north/case.png'])) if k=='gray' else front
 project(s,142+i*244,308,8.5,[((0,0,0),(16,16,16),(front,side,side))])
for n in range(2):
 o=lamp(n)
 def mat(f):
  return Image.open(io.BytesIO(pack[root+'textures/'+o['textures'][f['texture'][1:]].split(':')[1]+'.png']))
 parts=[(el['from'],el['to'],[mat(el['faces'][f]) for f in ('south','east','up')]) for el in o['elements']]
 project(s,882+242*n,333,21,sorted(parts,key=lambda p:sum(p[0])))
for i,label in enumerate(['01   HAZARD','02   CRATE','03   RELAY','04   ROAD / SNOW','05   ROAD / WORN']):
 d.text((142+i*244,385),label,fill='#c8d6d9',anchor='mm',font=ImageFont.load_default(16))
s.save(out/'models04.png')
