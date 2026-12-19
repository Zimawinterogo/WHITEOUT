from pathlib import Path
import nbtlib as N, numpy as np,io,zlib,json,sys,collections,copy
from functools import lru_cache
states=[];ids={}
def idx(v):
 k=(str(v['Name']),tuple(sorted((k,str(t)) for k,t in v.get('Properties',{}).items())))
 if k not in ids:ids[k]=len(states);states.append(v)
 return ids[k]
def name(i):return str(states[i]['Name']).removeprefix('minecraft:')
air=idx(N.Compound({'Name':N.String('minecraft:air')}))
def chunk(p,x,z,folder='region'):
 f=p/f'{folder}/r.{x//32}.{z//32}.mca'
 if not f.exists():return
 with f.open('rb') as h:
  h.seek(4*((z%32)*32+x%32));o=int.from_bytes(h.read(3),'big')
  if not o:return
  h.seek(o*4096);n=int.from_bytes(h.read(4),'big');assert h.read(1)==b'\2'
  return N.File.parse(io.BytesIO(zlib.decompress(h.read(n-1))))
def unpack(s):
 pal=np.array([idx(v) for v in s['palette']],dtype='uint16')
 if len(pal)==1:return np.full((16,16,16),pal[0],dtype='uint16')
 b=max(4,(len(pal)-1).bit_length());n=64//b
 return pal[((np.array(s['data'],dtype=np.uint64)[:,None]>>np.arange(0,b*n,b,dtype=np.uint64))&((1<<b)-1)).flatten()[:4096]].reshape(16,16,16)
def plot(p,X=8192,Z=8192,w=256,h=256):
 a=np.zeros((160,h,w),dtype='uint16');be={}
 for x in range(X,X+w,16):
  for z in range(Z,Z+h,16):
   c=chunk(p,x//16,z//16)
   if not c:continue
   for s in c['sections']:
    y=int(s['Y'])*16
    if 0<=y<160 and 'block_states' in s:a[y:y+16,z-Z:z-Z+16,x-X:x-X+16]=unpack(s['block_states'])
   for e in c['block_entities']:be[tuple(int(e[k]) for k in 'xyz')]=e
 return a,be
def coords(mask,X=8192,Z=8192):
 y,z,x=np.where(mask);return list(zip((x+X).tolist(),y.tolist(),(z+Z).tolist()))
def summary(a,X=8192,Z=8192):
 d=collections.defaultdict(list)
 for i,n in zip(*np.unique(a,return_counts=True)):
  if ':' in name(i) or name(i) in ['lectern','barrel','chest','black_concrete','bell','campfire']:
   d[name(i)].extend(coords(a==i,X,Z) if n<150 else [int(n)])
 for k,v in d.items():print(k,len(v),v[:6])

def pack(arr):
 pal,inv=np.unique(arr,return_inverse=True);block=N.Compound({'palette':N.List[N.Compound]([states[i] for i in pal])})
 if len(pal)>1:
  b=max(4,(len(pal)-1).bit_length());n=64//b
  v=np.pad(inv.reshape(-1).astype(np.uint64),(0,-4096%n)).reshape(-1,n)
  block['data']=N.LongArray(np.bitwise_or.reduce(v<<np.arange(0,b*n,b,dtype=np.uint64),axis=1).view(np.int64))
 assert np.array_equal(arr,unpack(block))
 return block
def save(p,changes):
 import struct,time
 groups=collections.defaultdict(dict)
 for (folder,x,z),c in changes.items():
  buf=io.BytesIO();c.write(buf);d=zlib.compress(buf.getvalue())
  groups[p/f'{folder}/r.{x//32}.{z//32}.mca'][x%32+32*(z%32)]=struct.pack('>IB',len(d)+1,2)+d
 for f,edits in groups.items():
  old=f.read_bytes() if f.exists() else bytes(8192);out=bytearray(old[:8192])
  for k in range(1024):
   i=k*4;o=int.from_bytes(old[i:i+3],'big');count=old[i+3]
   if k not in edits and not o:continue
   data=edits.get(k,old[o*4096:(o+count)*4096]);n=(len(data)+4095)//4096
   assert 0<n<256 and len(out)%4096==0
   out[i:i+4]=(len(out)//4096).to_bytes(3,'big')+bytes([n])
   if k in edits:out[i+4096:i+4100]=int(time.time()).to_bytes(4,'big')
   out.extend(data.ljust(n*4096,b'\0'))
  tmp=f.with_suffix('.new');tmp.write_bytes(out);tmp.replace(f)
def changed(p,folder,x,z,changes):
 k=folder,x,z
 if k not in changes:changes[k]=chunk(p,x,z,folder)
 return changes[k]
def shift(e,x,z):
 t=copy.deepcopy(e);t['x']=N.Int(x);t['z']=N.Int(z);return t
def update(p,a,t,be,nb,X,Z,changes):
 touched=set()
 for y,z,x in zip(*np.where(a!=t)):touched.add((int(x)//16,int(z)//16))
 for k in set(be)|set(nb):
  if be.get(k) is not nb.get(k):touched.add(((k[0]-X)//16,(k[2]-Z)//16))
 for u,v in touched:
  x=X//16+u;z=Z//16+v;c=changed(p,'region',x,z,changes)
  for s in c['sections']:
   y=int(s['Y'])*16
   if 0<=y<160:
    sl=np.s_[y:y+16,v*16:v*16+16,u*16:u*16+16]
    if not np.array_equal(a[sl],t[sl]):s['block_states']=pack(t[sl])
  c['block_entities']=N.List[N.Compound]([e for (i,_,j),e in nb.items() if i//16==x and j//16==z])
  c['isLightOn']=N.Byte(0);c.pop('Heightmaps',None)
def prop(i,**kw):
 s=copy.deepcopy(states[i]);s.setdefault('Properties',N.Compound()).update({k:N.String(v) for k,v in kw.items()});return idx(s)
def block(id,**kw):return prop(idx(N.Compound({'Name':N.String(id)})),**kw)
def move(t,nb,dx,dz):
 # Post, service gate, three signs and the southern road lantern.
 old=t.copy()
 for z in range(8405,8421):
  for x in range(8312,8327):
   if z>=8419 and x!=8323:continue
   if z==8419:continue
   i=x-8192;j=z-8192
   for y in range(72,80):
    val=old[y,j,i];nm=name(val)
    if 'leaves' in nm:val=air
    if y==72 and not val:continue
    t[y,j+27,i]=val
    if y>=73:t[y,j,i]=air
    else:t[y,j,i]=block('minecraft:gravel')
   if z<8419:
    t[71,j+27,i]=block('minecraft:gravel')
    t[70,j+27,i]=block('minecraft:stone')
 for k in list(nb):
  x,y,z=k
  if 8312<=x-dx<=8326 and 8405<=z-dz<=8418 and 72<=y<=79:
   dest=x,y,z+27
   assert dest not in nb
   nb[dest]=shift(nb.pop(k),x,z+27)
 for z in range(8419,8432):
  for x in range(8317,8324):
   i=x-8192;j=z-8192
   t[70,j,i]=block('minecraft:stone');t[71:73,j,i]=block('minecraft:gravel');t[73:77,j,i]=air
def config(p):
 for key in ['signal-sites','forest-loop','zones']:
  file=p/f'whiteout-{key}.json';d=json.loads(file.read_text(encoding='utf-8-sig'))
  if key=='signal-sites':
   for n in range(1,11):
    o=d[str(n)];o['exit'][2]=8428+(n-1)//3*384;o['exit'][1]=73
   for k,z in dict(entry=8432,left=8437,right=8437,knock=8441,clue=8437,road=8443).items():o[k][2]=z+1152
  if key=='forest-loop':
   for r in d['routes']:
    if r['id'].startswith('plot_') and r['id'].endswith('_next') and int(r['id'][5:7])<=10:
     n=int(r['id'][5:7]);start=8428+(n-1)//3*384
     r.update(dz=r['dz']+r['z1']-start,z1=start,z2=start+2,x1=8315+(n-1)%3*384,x2=8325+(n-1)%3*384)
  if key=='zones':
   assert not d.get('storyLobby')
   d.update(accessories=[],goggles=[],infiniteBattery=[],charge={},completedEvents=[],playerStory={},storyDeliveries=[],checkpoints={},activeObjective='',objectiveEventSerial=0,objectiveEventType='',objectiveEventId='',objectiveEventText='')
   for zone in d['zones']:
    if zone['name'].lower() in ('лобби','домлобби'):
     zone.update(enabled=True,eerie=False,blizzard=False,cold=0,music=1,delay=0,repeat=False,volume=.60,ambientVolume=.12 if zone['shelter'] else .22,priority=60 if zone['shelter'] else 10)
     for event in zone.values():
      if isinstance(event,dict) and 'enabled' in event:event['enabled']=False
    elif zone.get('shelter') and zone.get('priority')==40:zone['enabled']=True
   d['storyLobby']=dict(card=dict(title='WHITEOUT',description='Сигнал',author='WHITEOUT',duration='',note=''),started=False,revision=1,photos=[],start=dict(dimension='minecraft:overworld',x=8310.5,y=72,z=8309.5))
  file.write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding='utf8')
 (p/'whiteout-solo-lobby-return.json').write_text(json.dumps(dict(x=7837.5,y=66.0625,z=8284.5,yaw=-90,pitch=0)))
 (p/'whiteout-session02-anchors.properties').write_text("radio=8238,73,8245\ntransformer=8238,72,8245\nphone=8238,74,8389\nmug=8236,74,8390\nmap=8235,74,8387\nboard=8234,75,8390\nweather=8391,72,8247\n",encoding='utf8')
 file=p/'whiteout-signal-progress.json';d=json.loads(file.read_text(encoding="utf-8-sig"))
 assert d["cycle"]==1 and d["step"]==0 and not d["ending"]
 d.update(a="",b="",intro=False,people={},events=[],recordings={},clock=0,arrivals=[],delayed={},history=[])
 file.write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding="utf8")
 file=p/'whiteout-lake-scene.json';d=json.loads(file.read_text(encoding="utf-8-sig"))
 assert not d["stage"] and not d["thermosTaken"]
 d["introStarted"]=False
 file.write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding="utf8")
 n=N.load(p/'level.dat');d=n['Data'];d.pop('Player',None)
 d.update(LevelName=N.String("ИГРАТЬ | Whiteout — Сигнал · 02"),SpawnX=N.Int(7837),SpawnY=N.Int(66),SpawnZ=N.Int(8284),SpawnAngle=N.Float(-90),GameType=N.Int(0),allowCommands=N.Byte(0))
 d['GameRules']['spawnRadius']=N.String('0')
 d['GameRules']['doMobSpawning']=N.String('false')
 for k in ['Enabled','Disabled']:
  d['DataPacks'][k]=N.List[N.String]([v for v in d['DataPacks'][k] if str(v) not in ('axiom','malilib','easy_npc_config_ui','mod_chiselsandbits_core')])
 n.save()
def run(src,base,p,apply=False):
 import shutil,uuid
 if apply:
  assert not p.exists() and src not in p.parents and base not in p.parents
  shutil.copytree(src,p,ignore=shutil.ignore_patterns('session.lock','playerdata','advancements','stats','*.bak','level.dat_old','whiteout-*.properties'))
 source,se=plot(src);reference,re=plot(base);delta=source!=reference
 print('source delta',int(delta.sum()))
 changes={};report={}
 for n in range(1,11):
  dx,dz=(n-1)%3*384,(n-1)//3*384;X,Z=8192+dx,8192+dz
  a,be=plot(src,X,Z);t=a.copy();nb=be.copy()
  conflicts=delta&(a!=reference)&(a!=source)
  mask=delta&(a==reference)
  if n>1:
   for x,y,z in be:
    if (x-dx,y,z-dz) not in se:mask[y,z-Z,x-X]=False
   t[mask]=source[mask]
   for (x,y,z),v in se.items():
    k=x+dx,y,z+dz
    if k not in nb and mask[y,z-8192,x-8192]:nb[k]=shift(v,k[0],k[2])
  wall,_=plot(src,X+112,Z+256,32,16)
  assert all(name(i)=='black_concrete' for i in wall[72,0,8:23])
  move(t,nb,dx,dz)
  def pos(x,y,z):return y,z-8192,x-8192
  # Mounted radio in the transformer booth. Preserve the receiver in the weather station.
  assert not t[pos(8238,73,8245)]
  t[pos(8238,73,8245)]=t[pos(8391,72,8247)]
  t[pos(8247,118,8247)]=block('minecraft:redstone_torch',lit='true') if n!=10 else air
  if n==2:t[pos(8236,74,8390)]=prop(t[pos(8236,74,8390)],steaming='true')
  else:t[pos(8236,74,8390)]=air
  if n in (3,9):t[pos(8235,74,8387)]=prop(t[pos(8235,74,8387)],route='route_1' if n==3 else 'route_3')
  if n==6:
   # TWIN is attached to this shelf. The edited common room no longer has one.
   assert name(t[pos(8293,73,8343)])=='air'
   t[pos(8293,73,8343)]=block("minecraft:bookshelf")
   k=(8234+dx,75,8390+dz);nb[k]=copy.deepcopy(nb[k]);nb[k]['front_text']['messages'][0]=N.String('"ИЛЬЯ 10:00"')
  if n==8:
   assert name(t[pos(8236,73,8388)])=='red_carpet'
   t[pos(8236,73,8388)]=t[pos(8237,73,8388)];t[pos(8237,73,8388)]=block('minecraft:red_carpet')
  if n==10:
   for x in range(8234,8241):
    for y in range(73,76):
     for z in range(8387,8392):
      k=(x+dx,y,z+dz);i=pos(x,y,z)
      if name(t[i]).startswith(('decocraft:','whiteout:forest_wall_map','whiteout:old_telephone','whiteout:wall_thermometer','oak_wall_sign')):
       assert not nb.get(k,{}).get('Items');nb.pop(k,None);t[i]=block('minecraft:red_carpet') if y==73 else air
  report[n]=dict(changed=int((a!=t).sum()),protected=coords(conflicts,X,Z),be=len(nb))
  print(n,report[n]['changed'],int(conflicts.sum()),len(nb))
  if not apply:continue
  update(p,a,t,be,nb,X,Z,changes)
  if n>1:
   for z in [8303,8314]:
    ent=chunk(src,8311//16,z//16,'entities')
    for item in (ent or {}).get('Entities',[]):
     if str(item['id'])!='furniture:canvas' or int(item['Pos'][2])!=z:continue
     u,v=(8311+dx)//16,(z+dz)//16
     dest=changed(p,'entities',u,v,changes)
     if dest is None:
      dest=N.File({'DataVersion':ent['DataVersion'],'Position':N.IntArray([u,v]),'Entities':N.List[N.Compound]()})
      changes['entities',u,v]=dest
     if any(str(it['id'])=='furniture:canvas' and int(it['Pos'][2])==z+dz for it in dest['Entities']):continue
     cp=copy.deepcopy(item)
     for key,off,i in [('TileX',dx,0),('TileZ',dz,2)]:
      cp[key]=N.Int(cp[key]+off);cp['Pos'][i]=N.Double(cp['Pos'][i]+off)
     cp['UUID']=N.IntArray(np.frombuffer(uuid.uuid5(uuid.NAMESPACE_URL,f'whiteout/{n}/{z}').bytes,dtype='>i4'))
     dest['Entities'].append(cp)
 if apply:
  l,be=plot(src,7760,8240,128,96);t=l.copy()
  for part in range(6):
   q=67+part//3,44+part%3,80;i=l[q]
   assert name(i)=='whiteout:story_board' and int(str(states[i]['Properties']['part']))==part
   t[q]=prop(i,wide='true')
  update(p,l,t,be,be,7760,8240,changes)
  save(p,changes);config(p)
  for (folder,x,z),c in changes.items():
   saved=chunk(p,x,z,folder)
   def raw(o):
    f=io.BytesIO();o.write(f);return f.getvalue()
   assert raw(saved)==raw(c),(folder,x,z)
  print('verified chunks',len(changes))
 return report
if __name__=='__main__':
 import argparse
 ap=argparse.ArgumentParser()
 for k in ['source','baseline','output','report']:ap.add_argument(k,type=Path)
 ap.add_argument('--apply',action='store_true')
 args=ap.parse_args()
 result=run(args.source,args.baseline,args.output,args.apply)
 args.report.write_text(json.dumps(result,indent=2))
