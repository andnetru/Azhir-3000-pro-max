"""Split the remapped distribution or a named dev build into two Fabric jars."""
import sys,json,zipfile
from pathlib import Path
src=Path(sys.argv[1])
dest=Path(sys.argv[2])
dest.mkdir(exist_ok=True,parents=True)
base=set("activator deactivator wing carton large_carton half_carton wing_bucket wing_carton feast burger lure azhir_hat ritual_hat witch_felt".split())
extras=set("ExtraItems ExtraScene Grove NightBloom Sanctuary Orchard Swarm RitePose RiteClient Rituals RelicMixin DrinkMixin".split())
def addon(name):
    p=Path(name)
    if name.endswith('.class'):return p.stem.split('$')[0] in extras
    if name.startswith('data/'):
        if '/recipes/' in name:return p.stem not in base
        return '/damage_type/' not in name and '/tags/items/fresh_food' not in name
    if '/textures/block/paint' in name:return False
    if '/item/' in name:return p.stem not in base
    return any(s in name for s in ['/block/','/blockstates/','/shaders/','/mob_effect/','/textures/ritual.png','/sounds/help.','/sounds/barn.'])
def enc(obj):return json.dumps(obj,ensure_ascii=False,indent=2).encode()
with zipfile.ZipFile(src) as z:
    meta=json.loads(z.read('fabric.mod.json'))
    v=meta['version']
    add={'schemaVersion':1,'id':'dusk_relics','version':v,'name':'Сумеречные реликвии','mixins':['relics.mixins.json'],'environment':'*','depends':{'duskgarden':'='+v,'minecraft':'1.20.4','java':'>=17'}}
    for extra in [False,True]:
        path=dest/(('DuskRelics-' if extra else 'Vines-')+v+'.jar')
        with zipfile.ZipFile(path,'w',zipfile.ZIP_DEFLATED) as out:
            for n in z.namelist():
                if n.endswith('/'):continue
                data=z.read(n)
                if n=='fabric.mod.json':
                    if extra:data=enc(add)
                elif n=='garden.mixins.json':
                    cfg=json.loads(data)
                    cfg['mixins']=[m for m in cfg['mixins'] if (m in extras)==extra]
                    if extra:
                        n='relics.mixins.json'
                        cfg['client']=[]
                    data=enc(cfg)
                elif '/lang/' in n or n.endswith('/sounds.json'):
                    def separate(k):
                        if n.endswith('/sounds.json'):return k in ('help','barn')
                        return not (k.startswith('key.') or k.split('.')[-1] in base|{'azura_haste'})
                    data=enc({k:d for k,d in json.loads(data).items() if separate(k)==extra})
                elif addon(n)!=extra:continue
                out.writestr(n,data)
        with zipfile.ZipFile(path) as check:
            assert check.testzip() is None
            files=set(check.namelist())
            for key in ['garden/Rituals.class','garden/Orchard.class','garden/RitePose.class','data/duskgarden/structures/swarm_temple.nbt','assets/duskgarden/models/item/dagger.json']:
                assert (key in files)==extra,key
            for key in ['garden/Guardian.class','garden/Garden.class','data/duskgarden/recipes/azhir_hat.json']:
                assert (key in files)!=extra,key
            for n in files:
                if n.endswith('.json'):json.loads(check.read(n))
            print(path,len(files),'entries')

