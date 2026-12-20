"""Build preview in a new directory. Supply an offline staging backup, pristine S03 and merged pack."""
from session02 import *
import shutil,hashlib
def export(edited,clean,packfile,dst):
 assert not dst.exists() and 'saves' not in dst.resolve().parts
 assert not (edited/'session.lock').exists() and not (clean/'playerdata').exists()
 assert not json.loads((edited/'whiteout-zones.json').read_bytes())['storyLobby']['started']
 assert not json.loads((edited/'whiteout-lake-scene.json').read_bytes())['stage']
 shutil.copytree(clean,dst)
 for folder in ('region','poi'):
  shutil.copytree(edited/folder,dst/folder,dirs_exist_ok=True)
 for k in ('forest-loop','signal-sites'):
  shutil.copyfile(edited/f'whiteout-{k}.json',dst/f'whiteout-{k}.json')
 shutil.copyfile(packfile,dst/'resources.zip')
 data=N.load(dst/'level.dat');d=data['Data']
 assert 'Player' not in d and [d['Spawn'+k] for k in 'XYZ']==[7837,66,8284]
 d['LevelName']=N.String('ПРОСМОТР | Whiteout — Эталон 04')
 data.save()
if __name__=='__main__':
 import post04,lobby04,tower04,visual04,canopy04
 src,clean,packfile,dst=map(Path,sys.argv[1:])
 assert not dst.exists() and not dst.is_relative_to(src)
 temp=dst.with_name(dst.name+'-work')
 assert not temp.exists() and 'saves' not in temp.resolve().parts
 shutil.copytree(src,temp)
 (temp/'session.lock').unlink(missing_ok=True)
 post04.repair(temp);lobby04.improve(temp);tower04.improve(temp);visual04.improve(temp,True);canopy04.improve(temp)
 export(temp,clean,packfile,dst)
