from pathlib import Path
from zipfile import ZipFile
import json,math,uuid,copy,struct
ROOT=Path('models/generator-frame-v7');OUT=ROOT/'Whiteout-Generators-Round-Frame-v7'
(OUT/'models').mkdir(parents=True,exist_ok=True);(OUT/'textures').mkdir(exist_ok=True);(OUT/'previews').mkdir(exist_ok=True)
N=32

def tube(name,path,normals,closed=True):
 e={'name':name,'type':'mesh','uuid':str(uuid.uuid4()),'origin':[0,0,0],'rotation':[0,0,0],'visibility':True,'shading':'smooth','vertices':{},'faces':{}}
 ns={}
 for i,(p,n) in enumerate(zip(path,normals)):
  for j in range(N):
   t=j*math.tau/N;v=[math.cos(t),math.sin(t)*n[1],math.sin(t)*n[2]] if n[0]==0 else [0,math.cos(t),math.sin(t)]
   key=f'v{i}_{j}';e['vertices'][key]=[round(p[k]+.43*v[k],6) for k in range(3)];ns[key]=v
 for i in range(len(path) if closed else len(path)-1):
  q=(i+1)%len(path)
  for j in range(N):
   k=(j+1)%N;keys=[f'v{i}_{j}',f'v{q}_{j}',f'v{q}_{k}',f'v{i}_{k}']
   # Enforce outward winding from actual surface normal.
   a,b,c=[e['vertices'][x] for x in keys[:3]];ab=[b[k]-a[k] for k in range(3)];ac=[c[k]-a[k] for k in range(3)]
   cross=[ab[1]*ac[2]-ab[2]*ac[1],ab[2]*ac[0]-ab[0]*ac[2],ab[0]*ac[1]-ab[1]*ac[0]]
   if sum(cross[k]*ns[keys[0]][k] for k in range(3))<0:keys.reverse()
   uv={f'v{i}_{j}':[1+j*30/N,1+i*30/len(path)],f'v{q}_{j}':[1+j*30/N,1+(i+1)*30/len(path)],f'v{q}_{k}':[1+(j+1)*30/N,1+(i+1)*30/len(path)],f'v{i}_{k}':[1+(j+1)*30/N,1+i*30/len(path)]}
   e['faces'][f'f{i}_{j}']={'vertices':keys,'uv':uv,'texture':0}
 return e,ns

def hoop(x):
 path=[];normals=[];R=1.65;z0=1.45;z1=14.45;y0=1.25;y1=14.6
 # Counterclockwise outline in (z,y), rounded four corners.
 for z,y,start,R in [(z1-R,y1-R,0,R),(z0+R,y1-R,90,R),(z0+1.15,y0+1.15,180,1.15),(z1-1.15,y0+1.15,270,1.15)]:
  for i in range(21):
   a=math.radians(start+i*90/20);path.append([x,y+R*math.sin(a),z+R*math.cos(a)]);normals.append([0,math.sin(a),math.cos(a)])
 return tube('Continuous round side hoop',path,normals)

FACE={
'north':lambda a,b:[(a[0],b[1],a[2]),(b[0],b[1],a[2]),(b[0],a[1],a[2]),(a[0],a[1],a[2])],
'south':lambda a,b:[(b[0],b[1],b[2]),(a[0],b[1],b[2]),(a[0],a[1],b[2]),(b[0],a[1],b[2])],
'east':lambda a,b:[(b[0],b[1],a[2]),(b[0],b[1],b[2]),(b[0],a[1],b[2]),(b[0],a[1],a[2])],
'west':lambda a,b:[(a[0],b[1],b[2]),(a[0],b[1],a[2]),(a[0],a[1],a[2]),(a[0],a[1],b[2])],
'up':lambda a,b:[(a[0],b[1],b[2]),(b[0],b[1],b[2]),(b[0],b[1],a[2]),(a[0],b[1],a[2])],
'down':lambda a,b:[(a[0],a[1],a[2]),(b[0],a[1],a[2]),(b[0],a[1],b[2]),(a[0],a[1],b[2])]}
NORMAL={'north':[0,0,-1],'south':[0,0,1],'east':[1,0,0],'west':[-1,0,0],'up':[0,1,0],'down':[0,-1,0]}
with ZipFile(r'F:\Users\burnedout\Downloads\Whiteout-Generators-Blockbench-Models-v6.zip') as z:
 for kind in ('new','old'):
  name=kind+'_generator';original=json.loads(z.read(next(n for n in z.namelist() if n.endswith(name+'.bbmodel'))));d=copy.deepcopy(original)
  group=next(g for g in d['groups'] if g['name'].startswith('01 '));outline=next(g for g in d['outliner'] if g['uuid']==group['uuid']);ids=set(outline['children'])
  removed={e['uuid'] for e in d['elements'] if e['uuid'] in ids and 'foot' not in e['name']}
  d['elements']=[e for e in d['elements'] if e['uuid'] not in removed];outline['children']=[x for x in outline['children'] if x not in removed]
  meshes=[hoop(1.28),hoop(14.71)]
  for y in (1.48,14.6):
   for zz in (3.1,12.8):meshes.append(tube('Round connecting crossbar',[[1.28,y,zz],[14.71,y,zz]],[[1,0,0],[1,0,0]],False))
  vertex_normals={}
  for e,ns in meshes:d['elements'].append(e);outline['children'].append(e['uuid']);vertex_normals[e['uuid']]=ns
  d['meta']['model_format']='free'
  (OUT/'models'/f'{name}.bbmodel').write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding='utf8')
  png=z.read(next(n for n in z.namelist() if n.endswith('/textures/'+name+'_atlas.png')));(OUT/'textures'/f'{name}_atlas.png').write_bytes(png)
  # Compare every untouched element and texture; no regeneration of internals.
  before={e['uuid']:e for e in original['elements'] if e['uuid'] not in removed};after={e['uuid']:e for e in d['elements'] if e['type']=='cube'}
  assert before==after and original['textures']==d['textures'];assert len(removed)==20
  tris=[]
  for e in d['elements']:
   for f,fd in e['faces'].items():
    if e['type']=='cube':
     pts=FACE[f](e['from'],e['to']);u0,v0,u1,v1=fd['uv'];uvs=[[u0,v0],[u1,v0],[u1,v1],[u0,v1]];ns=[NORMAL[f]]*4
    else:
     keys=fd['vertices'];pts=[e['vertices'][k] for k in keys];uvs=[fd['uv'][k] for k in keys];ns=[vertex_normals[e['uuid']][k] for k in keys]
    for idx in ((0,1,2),(0,2,3)):
     for k in idx:tris.extend([*pts[k],*uvs[k],*ns[k]])
  (ROOT/f'{name}.tri').write_bytes(struct.pack('<'+'f'*len(tris),*tris))
  print(name,'preserved',len(before),'elements; replaced 20 frame cubes with',len(meshes),'tube meshes; textures identical')
