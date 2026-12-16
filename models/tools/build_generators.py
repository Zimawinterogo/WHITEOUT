#!/usr/bin/env python3
"""Create standalone, editable Blockbench generators and Minecraft JSON reference exports.
No whiteout project files are modified.
"""
from __future__ import annotations
import base64, hashlib, json, math, os, random, uuid
from pathlib import Path
from PIL import Image, ImageDraw
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
for d in ('textures','models','previews'): (ROOT/d).mkdir(exist_ok=True)
SIZE=256; TS=32
material_names=[
 'frame','frame_edge','tank','tank_dark','engine','engine_shadow','dark_metal','plastic',
 'starter_red','control_panel','sockets','indicator','off_indicator','safety_yellow','cables','exhaust',
 'rust','rust_shadow','fuel_cap','fan_grille','rubber','bolts','oil','nameplate',
 'soot','tank_worn','steel_scratched','greasy_black','button_red','air_filter','light_steel','aged_strap',
 'grill_dark','paint_highlight','raised_metal','shadow_inset','iron_brown','spring','red_dark','sliver',
 'label_gray','dark_red','dust','rubber_pattern','amber','white_print','tube','metal_copper',
 'steel_side','cage_darken','chrome','panel_shadow','paint_spot','screws','cooling_fins','wear_scratch',
 'handle_black','black_satin','grill_red','metal_plate','copper_brown','deep_soot','brown_dark','red_brick'
]
assert len(material_names)==64
BASE_NEW={
 'frame':'#22292e','frame_edge':'#353b40','tank':'#b92822','tank_dark':'#8d1f1d',
 'engine':'#818580','engine_shadow':'#50595c','dark_metal':'#31373b','plastic':'#1c2125',
 'starter_red':'#b82d26','control_panel':'#898783','sockets':'#1b2328','indicator':'#8eb849',
 'off_indicator':'#474b43','safety_yellow':'#ddaa31','cables':'#242728','exhaust':'#525258',
 'rust':'#925035','rust_shadow':'#683a28','fuel_cap':'#3c4144','fan_grille':'#262b2d',
 'rubber':'#1b1d20','bolts':'#adb2ac','oil':'#241f1c','nameplate':'#c8b8a0',
 'soot':'#151618','tank_worn':'#af3127','steel_scratched':'#a9aca7','greasy_black':'#292725',
 'button_red':'#c22a21','air_filter':'#262d2f','light_steel':'#a0a4a1','aged_strap':'#636667',
 'grill_dark':'#1f262a','paint_highlight':'#cf3930','raised_metal':'#656d6e','shadow_inset':'#191d20',
 'iron_brown':'#756659','spring':'#666d6f','red_dark':'#791d1a','sliver':'#c3bbae',
 'label_gray':'#bbbcb1','dark_red':'#65191a','dust':'#827973','rubber_pattern':'#2b2d2d',
 'amber':'#d5a633','white_print':'#e3e2d8','tube':'#24292c','metal_copper':'#af7153',
 'steel_side':'#878985','cage_darken':'#121b20','chrome':'#cbd1d1','panel_shadow':'#515656',
 'paint_spot':'#cf4b3d','screws':'#a1a8a2','cooling_fins':'#747979','wear_scratch':'#b7ada1',
 'handle_black':'#24262b','black_satin':'#30343a','grill_red':'#77251f','metal_plate':'#636b6e',
 'copper_brown':'#814b32','deep_soot':'#171515','brown_dark':'#362924','red_brick':'#a72b23'
}
BASE_OLD=BASE_NEW.copy()
BASE_OLD.update({'frame':'#49433f','frame_edge':'#63554b','tank':'#8f4237',
 'tank_dark':'#64352e','starter_red':'#7e342a','control_panel':'#736c5f','engine':'#726f62',
 'engine_shadow':'#494741','dark_metal':'#47403a','plastic':'#242220','exhaust':'#39342f',
 'rust':'#995032','rust_shadow':'#502d24','fuel_cap':'#504a44','oil':'#271d16',
 'tank_worn':'#925247','steel_scratched':'#8d8373','aged_strap':'#6b4f3d',
 'raised_metal':'#695e51','red_dark':'#5a2926','light_steel':'#8e857a','greasy_black':'#29231d',
 'paint_highlight':'#b46d61','cage_darken':'#272321','chrome':'#9c9080','panel_shadow':'#494035',
 'paint_spot':'#a9503c','metal_plate':'#665d4f','grill_red':'#572c25','red_brick':'#914035'})


def rgb(h):return tuple(int(h[i:i+2],16) for i in (1,3,5))
def blend(a,b,t):return tuple(int(a[i]*(1-t)+b[i]*t) for i in range(3))
def clamp(c):return tuple(max(0,min(255,int(x))) for x in c)

def atlas(old=False):
    palette=BASE_OLD if old else BASE_NEW
    im=Image.new('RGBA',(SIZE,SIZE),(0,0,0,255)); D=ImageDraw.Draw(im)
    rustiness=0.32 if old else 0.018
    for t,material in enumerate(material_names):
        ox=(t%8)*TS; oy=(t//8)*TS
        base=rgb(palette[material]); rr=random.Random(16013+t+10000*old)
        for j in range(TS):
            for i in range(TS):
                v=rr.randint(-9,9) + (2 if (i//4+j//4)%2==0 else -3)
                # Subtle discrete tile texture and directional shading
                if i < 2 or j < 2: v-=6
                if i==31 or j==31: v+=3
                color=clamp([x+v for x in base]); D.point((ox+i,oy+j),fill=(*color,255))
        # Mechanical paint chips, rust, oily patches, chipped varnish
        metal=('frame','frame_edge','tank','tank_dark','starter_red','control_panel',
               'steel_scratched','light_steel','metal_plate','tank_worn','paint_highlight',
               'aged_strap','dark_metal','engine','raised_metal','red_dark','grill_red')
        if material in metal:
            for _ in range(10 if old else 4):
                x=ox+rr.randrange(1,30);y=oy+rr.randrange(1,30)
                dx=rr.choice((1,2,3,4)); dy=rr.choice((1,1,2))
                if rr.random()<rustiness:
                    col=rgb(palette[rr.choice(('rust','rust_shadow','iron_brown'))])
                else:
                    col=blend(base,rgb(palette['wear_scratch']),rr.uniform(.18,.45))
                D.rectangle((x,y,x+dx,y+dy),fill=(*col,255))
            if old:
                for _ in range(rr.randint(8,19)):
                    x=ox+rr.randrange(2,31);y=oy+rr.randrange(2,30)
                    col=rgb(palette['rust' if rr.random()>.23 else 'rust_shadow'])
                    D.rectangle((x,y,x+rr.randrange(1,4),y+rr.randrange(1,3)),fill=(*col,255))
        if material in ('engine','engine_shadow','cooling_fins','steel_side'):
            for i in range(3,31,5):
                col=blend(base,(19,20,20),.18)
                D.line((ox+i,oy+2,ox+i,oy+30),fill=(*col,255),width=2)
                D.line((ox+i+2,oy+2,ox+i+2,oy+30),fill=(*blend(base,(236,229,213),.15),255))
        if material in ('exhaust','soot','deep_soot','oil','greasy_black'):
            for _ in range(38 if old else 22):
                x=ox+rr.randrange(31);y=oy+rr.randrange(31)
                r=rr.choice((0,1,2));D.ellipse((x,y,x+r,y+r),fill=(*clamp([v-rr.randint(8,28) for v in base]),255))
        if material=='sockets':
            D.rectangle((ox+5,oy+5,ox+26,oy+26),fill=(48,49,48,255),outline=(105,104,100,255),width=2)
            for x in (11,20): D.rectangle((ox+x-1,oy+11,ox+x+1,oy+21),fill=(9,12,13,255))
        if material=='fan_grille' or material=='grill_dark':
            for y in range(5,29,5):
                D.rectangle((ox+4,oy+y,ox+27,oy+y+2),fill=(12,15,16,255))
        if material=='nameplate' or material=='label_gray':
            D.rectangle((ox+3,oy+4,ox+28,oy+27),outline=(63,60,52,255),width=1)
            for j in range(4):D.rectangle((ox+7,oy+9+j*4,ox+rr.randrange(16,27),oy+10+j*4),fill=(68,69,66,255))
        if material=='rubber_pattern':
            for q in range(0,32,4):D.line((ox+q,oy+1,ox+q,oy+30),fill=(18,20,20,255),width=1)
        if material in ('bolts','screws'):
            for x,y in ((6,6),(25,6),(6,25),(25,25)):
                D.rectangle((ox+x-2,oy+y-2,ox+x+2,oy+y+2), fill=(*rgb(palette['steel_scratched']),255))
                D.line((ox+x-1,oy+y,ox+x+1,oy+y),fill=(48,49,45,255))
        if material=='tank_worn' and old:
            for _ in range(25):
                x=ox+rr.randint(0,30); y=oy+rr.randint(0,30)
                D.line((x,y,x+rr.randint(1,5),y),fill=(*rgb(palette['aged_strap']),255))
    return im

class Model:
 def __init__(self,old):
    self.old=old;self.elements=[];self.groups={}
    self.tex_uuid=str(uuid.uuid4());self.name='old_generator' if old else 'new_generator'
 def box(self,group,name,frm,to,mat, faces=None):
    assert all(a<b for a,b in zip(frm,to)),(group,name,frm,to)
    assert all(-.01<=a<=16.01 for a in list(frm)+list(to)),(name,frm,to)
    assert mat in material_names
    uid=str(uuid.uuid4())
    faceobj={}
    for f in ('north','east','south','west','up','down'):
        mt=(faces or {}).get(f,mat)
        if mt is None: continue
        idx=material_names.index(mt)
        u=(idx%8)*32;v=(idx//8)*32
        faceobj[f]={'uv':[u,v,u+32,v+32],'texture':0}
    el={'name':name,'type':'cube','uuid':uid,'from':list(frm),'to':list(to),
        'origin':[(frm[i]+to[i])/2 for i in range(3)],'rotation':[0,0,0],
        'color':1 if self.old else 3,'faces':faceobj,'visibility':True}
    self.elements.append(el)
    if group not in self.groups: self.groups[group]=[]
    self.groups[group].append(uid)
 def write(self,texture):
    tex_b=texture.tobytes()
    from io import BytesIO
    fb=BytesIO();texture.save(fb,format='PNG',optimize=True)
    texture_path=ROOT/'textures'/f'{self.name}_atlas.png';texture_path.write_bytes(fb.getvalue())
    groupdescs=[]; outliner=[]
    for gn,children in self.groups.items():
        u=str(uuid.uuid4());groupdescs.append({'name':gn,'uuid':u,'origin':[8,8,8],'rotation':[0,0,0], 'color':0})
        outliner.append({'uuid':u,'isOpen':False,'children':children})
    bb={'meta':{'format_version':'5.0','model_format':'java_block','box_uv':False,'backup':False},
       'name':self.name,'resolution':{'width':SIZE,'height':SIZE},
       'elements':self.elements,'groups':groupdescs,'outliner':outliner,
       'textures':[{'uuid':self.tex_uuid,'name':f'{self.name}_atlas.png','id':'0',
                    'relative_path':f'../textures/{self.name}_atlas.png',
                    'width':SIZE,'height':SIZE,'uv_width':SIZE,'uv_height':SIZE,
                    'mode':'bitmap','visible':True,'internal':True,'saved':True,
                    'source':'data:image/png;base64,'+base64.b64encode(fb.getvalue()).decode('ascii')}]}
    (ROOT/'models'/f'{self.name}.bbmodel').write_text(json.dumps(bb,ensure_ascii=False,indent=2),encoding='utf-8')
    # Minecraft Java block JSON reference. Texture is resolved once installed into assets/whiteout/textures/block/...
    j={'credit':'Whiteout independent generator visual proposal (not installed)',
       'textures':{'atlas':f'whiteout:block/{self.name}_atlas','particle':f'whiteout:block/{self.name}_atlas'},
       'elements':[]}
    for el in self.elements:
        j['elements'].append({'from':el['from'],'to':el['to'],
          'faces':{face:{'uv':[round(x/16,5) for x in fdata['uv']], 'texture':'#atlas'} for face,fdata in el['faces'].items()}})
    (ROOT/'models'/f'{self.name}_minecraft_reference.json').write_text(json.dumps(j,ensure_ascii=False,indent=2),encoding='utf-8')
    return bb

# Geometry built from groups, within vanilla 16x16x16 one-block footprint

def make_generator(old=False):
  m=Model(old)
  B=m.box
  # LOW FRAME. Heavy steel tube structure, open on all sides.
  frame='frame';edge='frame_edge'
  B('01 • Tubular steel frame','front left foot',(.62,.32,.53),(2.05,1.05,2.1),'rubber')
  B('01 • Tubular steel frame','front right foot',(13.95,.32,.53),(15.38,1.05,2.1),'rubber')
  B('01 • Tubular steel frame','rear left foot',(.62,.32,13.9),(2.05,1.05,15.47),'rubber')
  B('01 • Tubular steel frame','rear right foot',(13.95,.32,13.9),(15.38,1.05,15.47),'rubber')
  for z,label in ((.9,'front'),(14.25,'rear')):
    B('01 • Tubular steel frame',label+' bottom crossbar',(.82,1.0,z),(15.18,1.92,z+.85),frame)
    B('01 • Tubular steel frame',label+' top crossbar',(.82,14.18,z),(15.18,15.02,z+.78),edge)
  for x,label in ((.85,'left'),(14.28,'right')):
    for z,side in ((1.0,'front'),(14.0,'rear')):
      B('01 • Tubular steel frame',f'{side} {label} upright',(x,1.3,z),(x+.86,14.82,z+.92),frame,
        {'north':edge if not old else 'frame_edge','east':edge})
      for yy in (1.25,14.48):
        B('01 • Tubular steel frame',f'{side} {label} reinforced joint at y={yy}',(x-.14,yy,z-.12),(x+1.0,yy+.58,z+1.02),edge)
    B('01 • Tubular steel frame',label+' upper handrail',(x,14.25,1.1),(x+.85,15.03,14.86),frame)
    B('01 • Tubular steel frame',label+' lower rail',(x,1.07,1.2),(x+.85,1.89,14.75),frame)
  # Engine base, rubber feet, mounting screws
  B('02 • Engine assembly','lower mounting cradle',(2.18,1.85,2.0),(13.84,2.42,13.95),'dark_metal')
  for x in (3.35,11.9):
    for z in (4.0,11.9):
      B('02 • Engine assembly',f'vibration isolator {x} {z}',(x,2.35,z),(x+1.2,2.76,z+.95),'rubber')
      B('08 • Fasteners and trim',f'mounting bolt {x} {z}',(x+.43,2.76,z+.3),(x+.78,2.93,z+.63),'bolts')
  B('02 • Engine assembly','engine crankcase main',(4.0,3.05,4.05),(11.18,8.78,12.2),'engine_shadow')
  B('02 • Engine assembly','aluminium ribbed central engine',(4.4,3.1,2.85),(10.65,8.45,12.5),'engine',
     {'north':'engine','south':'cooling_fins','up':'light_steel'})
  # Engine central cooling ribs in front face and right side
  for i in range(6):
    xx=4.75+i*.94
    B('02 • Engine assembly',f'cooling rib front {i}',(xx,4.15,2.55),(xx+.39,7.42,3.1),'light_steel')
  for i in range(6):
    zz=5.2+i*1.05
    B('02 • Engine assembly',f'cooling rib right {i}',(10.7,3.9,zz),(11.06,7.4,zz+.38),'steel_side')
  B('02 • Engine assembly','upper valve housing',(4.38,8.2,5.0),(10.93,9.45,11.55),'dark_metal')
  B('02 • Engine assembly','hot cylinder head',(5.0,8.85,6.0),(9.9,10.02,10.9),'engine_shadow')
  for i in range(5):
    B('02 • Engine assembly',f'cylinder head cooling fin {i}',(5.2,8.9+i*.23,5.65),(9.7,9.03+i*.23,11.15),'light_steel')
  B('02 • Engine assembly','steel alternator body',(10.3,3.4,4.45),(13.14,7.65,11.8),'engine')
  B('02 • Engine assembly','alternator protective plate',(13.02,4.3,5.2),(13.4,7.23,11.03),'metal_plate')
  for i in range(5):
    B('02 • Engine assembly',f'alternator cooling slot {i}',(13.4,4.63,5.65+i*.97),(13.51,6.8,6.0+i*.97),'grill_dark')
  B('03 • Fuel tank','tank lower lip',(2.35,10.34,2.2),(13.6,10.74,13.85),'tank_dark')
  B('03 • Fuel tank','fuel tank main shell',(2.38,10.74,2.25),(13.62,13.35,13.75),'tank_worn' if old else 'tank',
     {'up':'tank','north':'tank','south':'tank','east':'tank_dark'})
  B('03 • Fuel tank','tank upper chamfer 1',(2.62,13.35,2.53),(13.38,13.67,13.47),'tank')
  B('03 • Fuel tank','tank upper chamfer 2',(2.95,13.67,2.87),(13.05,13.88,13.15),'tank')
  B('03 • Fuel tank','tank top seam left',(3.1,13.86,3.0),(3.28,13.94,13.0),'tank_dark')
  B('03 • Fuel tank','tank top seam right',(12.75,13.86,3.0),(12.92,13.94,13.0),'tank_dark')
  # fuel cap octagonal by adding stepped rings
  B('03 • Fuel tank','fuel cap base',(7.22,13.85,7.18),(9.25,14.05,9.15),'dark_metal')
  B('03 • Fuel tank','fuel cap faceted rim',(7.47,14.04,7.0),(9.01,14.32,9.3),'fuel_cap')
  B('03 • Fuel tank','fuel cap top',(7.68,14.30,7.25),(8.85,14.46,9.05),'plastic')
  for zz in (7.25,8.0,8.75):
    B('03 • Fuel tank',f'fuel cap knurl {zz}',(7.43,14.13,zz),(7.63,14.29,zz+.3),'steel_scratched')
  # Face towards negative Z carries instruments and starter
  B('04 • Electrical panel','front panel chassis',(8.75,6.9,1.96),(13.64,9.89,2.55),'plastic')
  B('04 • Electrical panel','faceplate',(8.91,7.02,1.72),(13.52,9.68,2.01),'control_panel',
    {'north':'control_panel'})
  B('04 • Electrical panel','left receptacle housing',(9.74,7.35,1.5),(11.18,8.76,1.77),'sockets')
  B('04 • Electrical panel','right receptacle housing',(11.62,7.35,1.5),(13.09,8.76,1.77),'sockets')
  for xx in (10.14,10.7,12.02,12.61):
    B('04 • Electrical panel',f'socket slot {xx}',(xx,7.82,1.41),(xx+.18,8.31,1.52),'shadow_inset')
  B('04 • Electrical panel','switch bezel',(9.19,7.45,1.47),(9.59,8.48,1.73),'dark_metal')
  B('04 • Electrical panel','main circuit switch',(9.26,7.69,1.30),(9.53,8.2,1.52),'button_red')
  B('04 • Electrical panel','power indicator rim',(9.23,8.81,1.48),(9.63,9.21,1.75),'plastic')
  B('04 • Electrical panel','power indicator lamp',(9.3,8.89,1.34),(9.54,9.13,1.53),'off_indicator' if old else 'indicator')
  # label plate with machined screws at corners
  B('04 • Electrical panel','small rating badge',(11.12,9.10,1.51),(13.18,9.46,1.78),'nameplate')
  for xx in (9.02,13.27):
    for yy in (7.16,9.5):
      B('08 • Fasteners and trim',f'control panel screw {xx}-{yy}',(xx,yy,1.47),(xx+.18,yy+.18,1.75),'bolts')
  # pull starter / engine nose closely matching the reference portable petrol generator
  # red engine shroud first, with a black circular recoil starter mounted on it
  B('05 • Pull-start housing','engine shroud rear body',(2.86,3.42,3.38),(6.84,7.84,6.92),'starter_red' if not old else 'red_dark')
  B('05 • Pull-start housing','engine shroud front body',(2.72,3.12,2.68),(6.62,7.52,3.78),'starter_red' if not old else 'grill_red')
  B('05 • Pull-start housing','engine shroud lower belly',(3.18,3.02,3.18),(5.82,3.82,6.46),'red_dark')
  B('05 • Pull-start housing','engine shroud top shoulder',(3.16,7.28,3.54),(6.28,7.84,6.64),'starter_red' if not old else 'grill_red')
  B('05 • Pull-start housing','engine shroud left cheek',(2.58,3.84,3.42),(3.20,6.94,6.62),'starter_red' if not old else 'grill_red')
  B('05 • Pull-start housing','engine shroud right cheek',(6.32,3.84,3.42),(6.90,6.94,6.62),'starter_red' if not old else 'grill_red')
  # sloped/rounded suggestion with stepped front lip
  B('05 • Pull-start housing','engine shroud front lip',(3.10,3.88,2.52),(6.18,6.88,2.94),'starter_red' if not old else 'grill_red')
  B('05 • Pull-start housing','engine shroud chamfer top',(3.54,6.98,2.46),(5.72,7.38,2.90),'red_dark' if old else 'starter_red')
  B('05 • Pull-start housing','engine shroud chamfer bottom',(3.54,3.40,2.46),(5.72,3.80,2.90),'red_dark' if old else 'starter_red')
  # round black recoil starter, mounted on the red engine cover like in the reference
  # rebuilt to avoid a square outline: octagonal/rounded silhouette with corner cutoffs
  B('05 • Pull-start housing','recoil inner dish',(3.98,4.46,2.04),(5.42,5.92,2.24),'fan_grille')
  B('05 • Pull-start housing','recoil outer arc top',(4.18,6.06,1.92),(5.20,6.42,2.56),'dark_metal')
  B('05 • Pull-start housing','recoil outer arc bottom',(4.18,4.02,1.92),(5.20,4.38,2.56),'dark_metal')
  B('05 • Pull-start housing','recoil outer arc left',(3.42,4.78,1.92),(3.78,5.70,2.56),'dark_metal')
  B('05 • Pull-start housing','recoil outer arc right',(5.62,4.78,1.92),(5.98,5.70,2.56),'dark_metal')
  B('05 • Pull-start housing','recoil corner nw',(3.74,5.64,1.92),(4.20,6.06,2.56),'dark_metal')
  B('05 • Pull-start housing','recoil corner ne',(5.18,5.64,1.92),(5.64,6.06,2.56),'dark_metal')
  B('05 • Pull-start housing','recoil corner sw',(3.74,4.38,1.92),(4.20,4.80,2.56),'dark_metal')
  B('05 • Pull-start housing','recoil corner se',(5.18,4.38,1.92),(5.64,4.80,2.56),'dark_metal')
  # second inner ring for softer rounded feel
  B('05 • Pull-start housing','recoil inner ring top',(4.28,5.92,1.88),(5.10,6.14,2.30),'black_satin')
  B('05 • Pull-start housing','recoil inner ring bottom',(4.28,4.34,1.88),(5.10,4.56,2.30),'black_satin')
  B('05 • Pull-start housing','recoil inner ring left',(3.88,4.74,1.88),(4.10,5.52,2.30),'black_satin')
  B('05 • Pull-start housing','recoil inner ring right',(5.28,4.74,1.88),(5.50,5.52,2.30),'black_satin')
  B('05 • Pull-start housing','recoil center plate',(4.26,4.78,1.84),(5.10,5.60,2.14),'metal_plate')
  B('05 • Pull-start housing','recoil center badge',(4.44,4.96,1.72),(4.92,5.42,1.96),'label_gray')
  # radial vents / slots around the dish
  for i,xx in enumerate((4.12,4.54,4.96)):
    B('05 • Pull-start housing',f'recoil upper vent {i}',(xx,5.66,1.94),(xx+.12,5.88,2.08),'shadow_inset')
    B('05 • Pull-start housing',f'recoil lower vent {i}',(xx,4.48,1.94),(xx+.12,4.70,2.08),'shadow_inset')
  for i,yy in enumerate((4.78,5.14,5.50)):
    B('05 • Pull-start housing',f'recoil left vent {i}',(4.06,yy,1.94),(4.20,yy+.12,2.08),'shadow_inset')
    B('05 • Pull-start housing',f'recoil right vent {i}',(5.16,yy,1.94),(5.30,yy+.12,2.08),'shadow_inset')
  # pull handle protruding to the right-front, closer to the real device
  B('05 • Pull-start housing','starter rope feed',(5.92,5.62,1.70),(6.28,5.98,2.04),'cables')
  B('05 • Pull-start housing','starter rope',(6.12,5.72,1.12),(6.34,5.90,1.76),'cables')
  B('05 • Pull-start housing','pull handle grip',(6.20,5.50,.64),(7.18,6.12,1.22),'handle_black')
  # small silver carburetor glimpse tucked behind the battery box, like on the reference
  B('05 • Pull-start housing','carburetor silver body',(2.80,5.60,6.20),(3.66,7.02,7.10),'light_steel')
  B('05 • Pull-start housing','carburetor lower neck',(3.06,4.90,6.32),(3.54,5.68,6.92),'raised_metal')
  B('05 • Pull-start housing','small fuel tap',(3.10,5.86,6.00),(3.56,6.18,6.28),'metal_copper')
  # Filter to left/back, black body
  B('06 • Air filter and exhaust','rectangular air filter',(2.2,4.75,5.0),(4.3,8.45,10.2),'air_filter')
  B('06 • Air filter and exhaust','air filter lid',(2.07,8.1,4.75),(4.49,8.64,10.38),'plastic')
  for i in range(5):
    zz=5.62+i*.83
    B('06 • Air filter and exhaust',f'air filter ribs {i}',(2.0,5.3,zz),(2.19,7.82,zz+.24),'rubber_pattern')
  # Wide rear muffler and rusted old outlet
  B('06 • Air filter and exhaust','rear muffler chamber',(4.0,7.28,12.13),(7.72,9.41,13.63),'soot' if old else 'exhaust')
  B('06 • Air filter and exhaust','muffler clamp',(4.3,8.93,12.13),(7.43,9.15,13.76),'aged_strap' if old else 'metal_plate')
  B('06 • Air filter and exhaust','rear exhaust stub',(5.28,8.0,13.47),(6.35,8.91,14.19),'deep_soot')
  B('06 • Air filter and exhaust','exhaust pipe dark opening',(5.41,8.13,14.08),(6.19,8.78,14.33),'shadow_inset')
  B('06 • Air filter and exhaust','side oil tank',(11.52,2.75,8.0),(13.41,4.5,11.0),'dark_metal')
  B('06 • Air filter and exhaust','drain cap',(12.1,4.35,8.74),(12.64,4.62,9.3),'safety_yellow')
  # slight differences between the new and the old, not merely recoloring
  if old:
    # Old dented straps across top, old guard and messier coolant/exhaust
    for z in (3.55,11.7):
      B('07 • Age-specific geometry',f'weathered fuel tank strap at z {z}',(2.45,13.34,z),(13.55,13.93,z+.56),'aged_strap')
      B('07 • Age-specific geometry',f'strap left clasp {z}',(2.20,11.92,z),(2.51,13.37,z+.56),'rust')
      B('07 • Age-specific geometry',f'strap right clasp {z}',(13.52,11.92,z),(13.85,13.37,z+.56),'rust')
    B('07 • Age-specific geometry','rusted square heatshield',(10.8,4.65,11.5),(12.8,7.6,12.15),'rust_shadow')
    for i in range(3):
      B('07 • Age-specific geometry',f'heatshield vent {i}',(11.1,5.25+i*.53,11.43),(12.40,5.41+i*.53,11.68),'shadow_inset')
    B('07 • Age-specific geometry','exhaust elbow left',(3.5,8.0,12.82),(4.5,9.3,13.5),'rust_shadow')
    B('07 • Age-specific geometry','sooty exhaust pipe',(3.45,8.65,13.2),(4.42,9.58,14.37),'deep_soot')
    B('07 • Age-specific geometry','oxidized oil spill',(8.2,2.71,4.04),(10.4,2.83,6.95),'oil')
    B('07 • Age-specific geometry','aged protective tube',(3.1,9.57,8.0),(4.1,10.2,12.55),'rust')
    for i in range(5):
       B('07 • Age-specific geometry',f'extra flywheel guard vent {i}',(2.76,3.68+i*.75,3.94),(3.05,3.96+i*.75,4.38),'rust_shadow')
    # More large rivets on rusty frame
    for xx in (1.23,14.67):
      for zz in (1.40,14.4):
        for yy in (2.2,13.35):
          B('08 • Fasteners and trim',f'aged rivet at {xx} {yy} {zz}',(xx-.23,yy,zz-.20),(xx+.23,yy+.39,zz+.25),'bolts')
    # denser old-mechanical interior, rougher and less orderly than the new generator
    B('07b • Dense interior additions','old carburetor cluster',(4.2,7.02,4.14),(5.82,8.96,6.15),'raised_metal')
    B('07b • Dense interior additions','old carb top cap',(4.52,8.84,4.46),(5.22,9.28,5.14),'light_steel')
    B('07b • Dense interior additions','old intake pipe',(5.46,8.02,4.88),(7.24,8.44,5.45),'tube')
    B('07b • Dense interior additions','old fuel line vertical',(4.94,9.0,4.74),(5.28,10.52,5.02),'tube')
    B('07b • Dense interior additions','old wiring loop',(7.94,8.18,4.44),(10.82,8.62,5.12),'cables')
    B('07b • Dense interior additions','service canister left',(2.14,4.44,10.08),(4.05,8.74,12.52),'dark_metal')
    B('07b • Dense interior additions','service canister seam',(2.18,6.35,10.02),(4.01,6.56,12.55),'rust_shadow')
    B('07b • Dense interior additions','old battery/junction block',(8.98,3.05,3.12),(10.44,4.88,4.92),'metal_plate')
    B('07b • Dense interior additions','junction cover plate',(9.18,3.38,2.95),(10.24,4.56,3.28),'aged_strap')
    B('07b • Dense interior additions','front lower toolbox',(7.35,2.52,2.92),(8.86,4.12,4.2),'brown_dark')
    B('07b • Dense interior additions','toolbox handle',(7.84,3.48,2.72),(8.34,3.74,2.96),'light_steel')
    B('07b • Dense interior additions','old exhaust heat box',(11.1,4.14,10.45),(12.94,7.48,12.38),'steel_scratched')
    for i in range(4):
      yy=4.62+i*.63
      B('07b • Dense interior additions',f'old heat box vent {i}',(11.34,yy,10.31),(12.55,yy+.15,10.56),'shadow_inset')
    B('07b • Dense interior additions','messy lower support left',(3.45,2.52,4.08),(4.52,3.22,11.92),'iron_brown')
    B('07b • Dense interior additions','messy lower support right',(10.65,2.52,4.08),(11.82,3.22,11.92),'iron_brown')
    B('07b • Dense interior additions','pipe elbow rear',(6.88,7.92,12.2),(8.05,8.88,13.02),'rust_shadow')
    B('07b • Dense interior additions','pipe tail rear',(7.42,8.34,12.82),(8.16,8.96,14.16),'deep_soot')
    B('07b • Dense interior additions','engine side cover chipped',(10.22,3.64,4.32),(10.92,6.84,9.76),'red_dark')
  else:
    B('07 • Age-specific geometry','bright maker plate',(3.2,11.4,2.02),(6.7,12.11,2.29),'nameplate')
    B('07 • Age-specific geometry','fuel gauge outer',(11.95,12.02,2.05),(13.0,12.68,2.34),'metal_plate')
    B('07 • Age-specific geometry','fuel gauge inner',(12.16,12.18,1.96),(12.81,12.53,2.09),'safety_yellow')
    B('07 • Age-specific geometry','neat vent cover',(3.24,8.22,2.25),(6.82,8.78,3.45),'plastic')
    B('07 • Age-specific geometry','oil fill yellow',(11.53,2.74,4.22),(12.38,3.24,4.97),'safety_yellow')
  # Dense interior additions to avoid empty volume and better match a real portable generator
  B('07b • Dense interior additions','panel inner backing frame',(8.88,6.92,2.02),(13.45,9.62,2.55),'panel_shadow')
  B('07b • Dense interior additions','small digital meter bezel',(10.25,8.26,1.44),(11.16,8.86,1.74),'dark_metal')
  B('07b • Dense interior additions','meter glass',(10.38,8.38,1.32),(11.03,8.72,1.47),'chrome')
  B('07b • Dense interior additions','breaker knob housing',(12.86,7.46,1.37),(13.3,8.24,1.72),'dark_metal')
  B('07b • Dense interior additions','breaker knob',(12.97,7.71,1.22),(13.19,7.95,1.44),'button_red')
  B('07b • Dense interior additions','panel lower service ports',(11.15,7.0,1.38),(12.82,7.28,1.62),'metal_plate')
  for i in range(4):
      xx=11.28+i*.38
      B('07b • Dense interior additions',f'panel port {i}',(xx,7.05,1.23),(xx+.15,7.2,1.39),'shadow_inset')
  B('07b • Dense interior additions','starter left engine shroud',(2.52,3.46,4.15),(4.14,7.15,7.25),'red_brick')
  B('07b • Dense interior additions','starter lower engine shroud',(3.2,3.1,4.0),(5.2,4.32,6.9),'red_dark')
  B('07b • Dense interior additions','carburetor body',(4.18,7.34,3.74),(5.25,8.6,5.18),'metal_plate')
  B('07b • Dense interior additions','carburetor cap',(4.45,8.44,3.98),(4.96,8.82,4.85),'light_steel')
  B('07b • Dense interior additions','fuel line top',(4.72,8.6,4.32),(5.02,10.48,4.58),'tube')
  B('07b • Dense interior additions','fuel line bend',(4.88,10.22,3.82),(6.34,10.5,4.3),'tube')
  B('07b • Dense interior additions','wiring conduit lower',(8.08,3.22,3.08),(8.56,3.68,10.96),'cables')
  B('07b • Dense interior additions','wiring conduit upper',(7.55,8.52,5.28),(11.95,8.96,5.78),'cables')
  B('07b • Dense interior additions','left side battery box',(2.22,4.2,10.3),(4.15,8.65,12.22),'plastic')
  B('07b • Dense interior additions','battery cap 1',(2.56,8.42,10.7),(2.92,8.72,11.05),'dark_metal')
  B('07b • Dense interior additions','battery cap 2',(3.2,8.42,10.7),(3.56,8.72,11.05),'dark_metal')
  B('07b • Dense interior additions','battery cable link',(3.45,8.38,10.86),(4.46,8.63,11.08),'cables')
  B('07b • Dense interior additions','muffler heat box',(11.22,4.0,10.5),(13.06,6.92,12.02),'metal_plate')
  for i in range(3):
      yy=4.45+i*.73
      B('07b • Dense interior additions',f'muffler vent slot {i}',(11.46,yy,10.36),(12.72,yy+.18,10.57),'shadow_inset')
  B('07b • Dense interior additions','base rail left',(3.0,2.48,4.1),(4.1,2.93,11.75),'black_satin')
  B('07b • Dense interior additions','base rail right',(10.92,2.48,4.1),(12.05,2.93,11.75),'black_satin')
  B('07b • Dense interior additions','front bracket left',(4.08,2.48,3.62),(5.02,3.32,4.28),'metal_plate')
  B('07b • Dense interior additions','front bracket right',(10.0,2.48,3.62),(10.94,3.32,4.28),'metal_plate')
  B('07b • Dense interior additions','rear bracket left',(4.08,2.48,11.56),(5.02,3.32,12.18),'metal_plate')
  B('07b • Dense interior additions','rear bracket right',(10.0,2.48,11.56),(10.94,3.32,12.18),'metal_plate')
  # Overall rounded silhouette pass: soften the big inner block so it reads less like a box
  # Central silver body gets stepped chamfers / curved cowling feeling
  B('07c • Rounded silhouette refinement','center body upper crown',(4.72,8.62,3.76),(10.22,9.08,11.64),'light_steel')
  B('07c • Rounded silhouette refinement','center body left chamfer',(4.18,4.06,4.36),(4.82,8.18,11.06),'engine')
  B('07c • Rounded silhouette refinement','center body right chamfer',(10.04,4.06,4.36),(10.68,8.18,11.06),'engine')
  B('07c • Rounded silhouette refinement','center body front shoulder',(4.82,4.36,3.14),(10.10,7.92,4.12),'light_steel')
  B('07c • Rounded silhouette refinement','center body lower belly',(4.86,2.82,4.24),(10.16,3.48,11.18),'engine_shadow')
  # Right alternator / generator side: less blocky, more drum-like with stepped edges
  B('07c • Rounded silhouette refinement','alternator top crown',(10.62,7.32,4.92),(12.84,7.92,11.24),'light_steel')
  B('07c • Rounded silhouette refinement','alternator front chamfer',(10.74,4.56,4.00),(12.92,7.08,4.78),'steel_side')
  B('07c • Rounded silhouette refinement','alternator rear chamfer',(10.74,4.56,11.18),(12.92,7.08,11.98),'steel_side')
  B('07c • Rounded silhouette refinement','alternator lower belly',(10.84,3.14,4.82),(12.80,3.74,11.10),'engine_shadow')
  # Left engine/starter area gets an arched red shroud to match the reference feeling
  B('07c • Rounded silhouette refinement','red shroud upper arch',(2.96,6.88,3.24),(6.28,7.64,6.90),'starter_red' if not old else 'grill_red')
  B('07c • Rounded silhouette refinement','red shroud mid arch',(2.74,5.06,3.02),(6.46,6.02,6.94),'starter_red' if not old else 'grill_red')
  B('07c • Rounded silhouette refinement','red shroud lower taper',(3.28,3.26,3.26),(5.84,3.98,6.72),'red_dark')
  # Small rounded bridge tying starter area to center block
  B('07c • Rounded silhouette refinement','starter-to-engine bridge',(5.88,4.54,3.62),(7.02,7.06,5.42),'raised_metal')
  # Subtle front top black beam cover like on the reference photo
  B('07c • Rounded silhouette refinement','front black beam fairing',(2.44,8.96,2.96),(6.12,9.68,4.12),'black_satin')
  return m

def main():
  for old in (False,True):
    m=make_generator(old); im=atlas(old);m.write(im)
    print(m.name, len(m.elements),'cubes',len(m.groups),'groups', 'texture',im.size)
if __name__=='__main__':main()
