"""Bind the worn hat to the same textile as the ritual hat."""
from pathlib import Path
import json

def fabric(assets):
    path=assets/'models/item/azhir_hat.json'
    hat=json.loads(path.read_text(encoding="utf-8"))
    hat["textures"]={"particle":"duskgarden:item/azhir_hat","cloth":"duskgarden:item/witch_felt"}
    # Discard the old raised pink cubes. Both front and rear views use the fabric UVs.
    parts=hat["elements"][:44]
    assert len(parts)==44 and parts[33]["from"][1]==2
    bounds=[137,127,123,101,70,55,43,32,24,17,10,3]
    for i,part in enumerate(parts):
        x,y,z=part["from"]
        X,Y,Z=part["to"]
        for side,face in part["faces"].items():
            face['texture']='#cloth'
            if i<33:
                uv=[72+(x+5)*4,150+(z+3)*1.8,72+(X+5)*4,150+(Z+3)*1.8] if side=='up' else [10,193,90,201]
            else:
                j=i-33
                l,r={'south':(5,73),'north':(78,178),'east':(179,216),'west':(217,255)}.get(side,(15,69))
                uv=[l,bounds[j+1],r,bounds[j]]
            face['uv']=[round(a/16,4) for a in uv]
    hat["display"]["head"]["scale"]=[1.0,1.17,1.0]
    hat["display"]["head"]["translation"]=[0,15,0]
    hat["elements"]=parts
    path.write_text(json.dumps(hat,indent=1)+'\n',encoding="utf-8")

if __name__=="__main__":
    fabric(Path("src/main/resources/assets/duskgarden"))
