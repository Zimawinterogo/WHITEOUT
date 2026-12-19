"""Build only into a new directory from a pristine Session 02 Fresh copy."""
from session02 import *
import shutil
notes={2:(8708,73,8315),3:(9151,73,8417),4:(8287,74,8727),5:(8687,74,8755),6:(9174,73,8769),
 7:(8287,74,9111),8:(8719,74,9158),9:(9099,74,9163),10:(8317,74,9583)}
def build(src,out):
 assert not out.exists() and src not in out.parents
 assert not any((src/k).exists() for k in ('session.lock','playerdata','stats','advancements','whiteout-correspondence.properties','whiteout-side-quests.properties'))
 def read(k):return json.loads((src/f'whiteout-{k}.json').read_bytes())
 assert not read('signal-progress')['a'] and not read('lake-scene')['stage'] and not read('zones')['storyLobby']['started']
 shutil.copytree(src,out)
 # Keep forest weather and ambience. Let the story choose the score instead of looping the old plot tracks.
 zones=read('zones')
 for zone in zones['zones']:
  if zone.get('priority')==0 and (zone['name'] in ('Дом','Дом1') or (zone['name'].startswith('Лес · участок ') and 1<=int(zone['name'][-2:])<=10)):
   zone['music']=0
 (out/'whiteout-zones.json').write_text(json.dumps(zones,ensure_ascii=False,indent=2),encoding='utf8')
 changes={};expected={}
 def put(x,y,z,key,**props):
  c=changed(out,'region',x//16,z//16,changes)
  s=next(s for s in c['sections'] if s['Y']==y//16)
  a=unpack(s['block_states']);k=y%16,z%16,x%16
  assert name(a[k])=='air' or (key=='minecraft:stripped_spruce_log' and name(a[k])=='snow'),(x,y,z,name(a[k]))
  v=block(key)
  if props:v=prop(v,**props)
  a[k]=v;expected[x,y,z]=v
  s['block_states']=pack(a);c['isLightOn']=N.Byte(0);c.pop('Heightmaps',None)
 def marker(x,y,z):
  put(x,y,z,'minecraft:stripped_spruce_log',axis='y')
  put(x,y+1,z,'minecraft:white_concrete')
  put(x,y+2,z,'minecraft:lantern',hanging='false',waterlogged='false')
 for n,(x,y,z) in notes.items():
  if n in (4,7,10):put(x,y-1,z,'chipped:crated_spruce_planks')
  put(x,y,z,'whiteout:folded_note')
 # First trail follows the boot prints, leaving the centerline unobstructed.
 for x,y,z in [(8396,72,8380),(8395,72,8390),(8388,72,8398),(8378,72,8397),(8368,72,8399),(8356,72,8397),(8345,72,8399),(8336,72,8401),(8325,72,8401)]:
  marker(x,y if x>=8395 else y-1,z)
 for n in range(10):
  x=8320+n%3*384;z=8405+n//3*384
  for i,j in [(4,0),(-4,6),(4,12),(-2,18)]:marker(x+i,73,z+j)
 save(out,changes)
 for (x,y,z),v in expected.items():
  c=chunk(out,x//16,z//16)
  a=unpack(next(s['block_states'] for s in c['sections'] if s['Y']==y//16))
  assert a[y%16,z%16,x%16]==v
 (out/'whiteout-correspondence-anchors.properties').write_text(''.join(f'cycle_{n}={x},{y},{z}\n' for n,(x,y,z) in notes.items()),encoding='utf8')
 n=N.load(out/'level.dat');d=n['Data']
 assert 'Player' not in d and [d['Spawn'+k] for k in 'XYZ']==[7837,66,8284]
 d['LevelName']=N.String('ИГРАТЬ | Whiteout — Сигнал 03 · Письма')
 d['GameRules']['doMobSpawning']=N.String('false')
 n.save()
 print('Read back',len(expected),'added blocks in',len(changes),'chunks.')
if __name__=='__main__':build(*map(Path,sys.argv[1:]))
