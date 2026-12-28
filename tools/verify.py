"""Run after Gradle build. No Minecraft install or third party dependencies required."""
from pathlib import Path
import gzip,json,zipfile
version=next(x.split('=')[1] for x in Path('gradle.properties').read_text(encoding='utf8').splitlines() if x.startswith('mod_version='))
with zipfile.ZipFile('build/libs/Vines-'+version+'.jar') as z:
 files=set(z.namelist())
 assert z.testzip() is None
 assert all('TrialCamera' not in path and '/Trial.class' not in path for path in files)
 docs={k:json.loads(z.read(k)) for k in files if k.endswith('.json') and k.startswith(('data/','assets/','fabric.mod'))}
 assert docs['fabric.mod.json']['version']==version
 deps=docs["fabric.mod.json"]["depends"]
 assert deps["minecraft"]=="1.20.4" and deps["java"]==">=17"
 assert json.loads(z.read("garden.mixins.json"))["compatibilityLevel"]=="JAVA_17"
 classes=[k for k in files if k.startswith("garden/") and k.endswith(".class")]
 assert classes and all(int.from_bytes(z.read(k)[6:8],"big")==61 for k in classes)
 print('Java 17:',len(classes),'classes, Minecraft',deps['minecraft'])
 base='data/duskgarden/'
 assets='assets/duskgarden/'
 recipes=[x for x in docs if x.startswith(base+'recipes/')]
 assert len(recipes)==21
 fresh=docs[base+'tags/items/fresh_food.json']['values']
 assert {'minecraft:carrot','minecraft:apple','minecraft:beetroot'}<=set(fresh)
 assert all(x.startswith('minecraft:') for x in fresh)
 assert {'garden/GearMesh.class','garden/RitePose.class'}<=files
 for name,size in [('gear',(256,64)),('ritual',(384,128))]:
  raw=z.read(assets+'textures/'+name+'.png')
  assert raw[:8]==b'\x89PNG\r\n\x1a\n'
  assert (int.from_bytes(raw[16:20],'big'),int.from_bytes(raw[20:24],'big'))==size
 assert base+'recipes/dagger.json' not in files
 for k in recipes:
  result=docs[k]['result']['item'].split(':')[1]
  assert assets+'models/item/'+result+'.json' in files,result
 for k,v in docs.items():
  if not k.startswith(assets+'models/'):continue
  for path in v.get('textures',{}).values():
   if path.startswith('duskgarden:'):
    t=assets+'textures/'+path.split(':')[1]+'.png'
    assert t in files,t
 for path in ["textures/item/witch_felt.png","textures/sentinel.png","textures/item/skull.png","textures/item/dagger.png"]:
  assert z.read(assets+path).startswith(b'\x89PNG')
 for ext in ["fsh","vsh","json"]:
  assert assets+"shaders/core/poison."+ext in files
 for v in ['help','barn']:
  assert z.read(assets+'sounds/'+v+'.ogg').startswith(b'OggS')
 for name in ['swarm_temple','barn']:
  template=gzip.decompress(z.read(base+'structures/'+name+'.nbt'))
  assert template.startswith(b'\x0a') and b'palette' in template
  if name=='swarm_temple':assert b'duskgarden:sealed' in template and b'duskgarden:swarm_altar' in template
 print('OK',version,len(docs),'JSON documents,',len(recipes),'recipes, templates, sounds, textures and test isolation')
