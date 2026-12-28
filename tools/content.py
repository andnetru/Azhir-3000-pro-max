from pathlib import Path
import math,random,struct,gzip,json
from PIL import Image,ImageDraw
random.seed(252)
root=Path('src/main/resources')
data=root/'data/duskgarden'
assets=root/'assets/duskgarden'
def dump(p,v):
 p=p.with_suffix('.json')
 p.parent.mkdir(parents=True,exist_ok=True)
 p.write_text(json.dumps(v,ensure_ascii=False,indent=1),encoding='utf8')
def ns(s):return s if ':' in s else 'duskgarden:'+s
def vanilla(s):return ns(s[1:]) if s.startswith('@') else 'minecraft:'+s
def recipe(name,parts,n=1,pat=None,key=None):
 r={'type':'minecraft:crafting_shaped' if pat else 'minecraft:crafting_shapeless','result':{'item':ns(name),'count':n}}
 ids=[{'item':vanilla(x)} for x in parts.split()]
 if pat:r.update(pattern=pat.split('/'),key=dict(zip(key,ids)))
 else:r['ingredients']=ids
 dump(data/'recipes'/name,r)
recipe('wing','cooked_chicken',8)
recipe('carton','paper',1,'P P/PPP','P')
recipe('large_carton','@carton @carton')
for center,result in [('bucket','wing_bucket'),('@carton','wing_carton'),('@large_carton','half_carton'),('@half_carton','feast')]:
 recipe(result,'@wing '+center,1,'WWW/WCW/WWW','WC')
recipe('burger','bread cooked_beef dried_kelp bread')
recipe('lure','fishing_rod @burger')
recipe('gold_key','gold_nugget gold_block gold_ingot')
recipe('azhir_hat','@nightbloom black_wool @feast',1,' F / W /WBW','FWB')
recipe('swarm_charm','amethyst_shard phantom_membrane @essence',1,' A /MEM/ A ','AME')
recipe('petals','@nightbloom',4)
recipe('water_can','copper_ingot bucket iron_ingot',1,'  I/CBC/ CC','CBI')
recipe('pruner','shears amethyst_shard stick')
recipe('dusk_moss','moss_block amethyst_shard @essence',4)
recipe('dusk_sapling','oak_sapling @dusk_moss')
recipe('nightbloom','allium @dusk_moss glow_berries')
def integer(x):return struct.pack('>i',x)
def string(s):
 raw=s.encode();return struct.pack('>H',len(raw))+raw
def tag(t,k,v):return bytes([t])+string(k)+v
def seq(t,arr):return bytes([t])+integer(len(arr))+b''.join(arr)
def vec(arr):return seq(3,[integer(x) for x in arr])
def save(name):
 pal=list(dict.fromkeys(grid.values()))
 lookup={x:i for i,x in enumerate(pal)}
 def entry(s):
  block,_,opts=s.partition('[')
  val=tag(8,'Name',string(block if ':' in block else 'minecraft:'+block))
  if opts:val+=tag(10,'Properties',b''.join(tag(8,k,string(v)) for k,v in (kv.split('=') for kv in opts[:-1].split(',')))+b'\0')
  return val+b'\0'
 blocks=[tag(9,'pos',vec(pos))+tag(3,'state',integer(lookup[t]))+b'\0' for pos,t in sorted(grid.items(),key=lambda x:x[0][1])]
 assert min(min(x) for x in grid)>=0
 size=[max(x[i] for x in grid)+1 for i in range(3)]
 raw=tag(3,'DataVersion',integer(3700))+tag(9,'size',vec(size))+tag(9,'palette',seq(10,list(map(entry,pal))))+tag(9,'blocks',seq(10,blocks))+tag(9,'entities',seq(10,[]))
 (data/'structures').mkdir(exist_ok=True)
 (data/'structures'/(name+'.nbt')).write_bytes(gzip.compress(tag(10,'',raw+b'\0'),mtime=0))
 print(name,size,len(blocks),list(grid.values()).count(ns('sealed')))
def box(x,y,z,X,Y,Z,b):
 for i in range(x,X+1):
  for j in range(y,Y+1):
   for k in range(z,Z+1):grid[i,j,k]=random.choice(b) if type(b)==list else b
grid={}
stone=['deepslate_bricks']*9+['cracked_deepslate_bricks','polished_blackstone_bricks','polished_deepslate']
tile='deepslate_tiles'; band='polished_blackstone';gold='gilded_blackstone';lamp='ochre_froglight'
rim='chiseled_deepslate'; trim='polished_basalt'
purple='amethyst_block';glass='purple_stained_glass'; glow='pearlescent_froglight'
box(0,0,0,56,1,72,stone)
box(0,2,0,56,14,72,'air')
def pier(x,z,h):
 for y in range(2,h+1):
  n=1 if y in (2,3,h,h-1) else 0
  box(x-n,y,z-n,x+n,y,z+n,band if n else trim)
  if y in (3,h-1):
   for dx,dz in [(1,0),(-1,0),(0,1),(0,-1)]:grid[x+dx,y,z+dz]=rim
  if y==4 or y==h-2:grid[x,y,z]=lamp
def lock(x,z,h,base=1):
 box(x,h,z,x,h,z,band)
 box(x,base+3,z,x,h-1,z,'chain[axis=y,waterlogged=false]')
 grid[x,base+2,z]=ns('sealed')
 grid[x,base,z]=glow
 for dx,dz in [(1,0),(-1,0),(0,1),(0,-1)]:grid[x+dx,base,z+dz]=gold
def arch(x,z,r,y,depth):
 for u in range(-r,r+1):
  j=round((abs(u)/r)**2*4)
  box(x+u,y-j,z,x+u,y+1,z+depth-1,stone)
  grid[x+u,y-j,z]=band if u else lamp
  grid[x+u,y-j+1,z]=rim if abs(u)%3==0 else tile
def lantern(x,z,h,drop=3):
 box(x,h-drop+1,z,x,h-1,z,'chain[axis=y]')
 grid[x,h-drop,z]='soul_lantern[hanging=true]'
def floor(x,z,b):grid[x,1,z]=b
# Open arena, eight points and two rings. The radial inlay leaves the fight area clear.
for x in range(57):
 for z in range(73):
  u=x-28;v=z-19
  if abs(u)<=3 or z>36 and (x%8==4 or z%8==4):floor(x,z,tile)
  if abs(u)==4:floor(x,z,gold if z%4==0 else band)
  if z>35:continue
  r=math.hypot(u,v);a=math.atan2(v,u)
  if r<=13:
   floor(x,z,band if r<8.5 else tile)
   if r<11.5 and r>3.5 and abs(math.sin(a*4))<.22:floor(x,z,gold)
   if abs(r-12)<.5:floor(x,z,rim)
   if abs(r-8)<.55:floor(x,z,purple if (x+z)%4 else glow)
   if abs(r-4)<.52:floor(x,z,lamp if abs(u)==abs(v) or u*v==0 else purple)
   if 8<r<12 and (u*v==0 or abs(u)==abs(v)):floor(x,z,glow if r>10 else purple)
   if 1<r<3.6 and abs(math.cos(3*a))<.57:floor(x,z,'crying_obsidian')
floor(28,19,ns('swarm_altar'))
for sx in (1,-1):
 def side(x):return x if sx==1 else 56-x
 for z in range(1,36):
  for x in range(0,2):box(side(x),2,z,side(x),random.randint(2,5),z,stone)
 for z in [3,13,23,33]:
  pier(side(4),z,random.choice([5,6,9,10]))
  pier(side(12),z,11)
 for z in [3,13,23]:
  x=side(12)
  box(x,11,z,x,11,z+10,tile)
  for off in [2,3,7,8]:box(x,9 if off in (2,8) else 10,z+off,x,10,z+off,band)
  lock(x,z+5,11)
  for dx in range(3,10):
   for dz in range(2,9):
    u,v=side(dx),z+dz
    if math.hypot(dx-6,dz-5)<3.3 and grid[u,2,v]=='air':
     floor(u,v,ns('dusk_moss'))
     if random.random()<.23:grid[u,2,v]=ns('nightbloom') if dx%2 else ns('petals')+'[petals=11]'
  for dx,dz in [(6,4),(7,5),(5,5),(6,6)]:grid[side(dx),2,z+dz]=random.choice(['mossy_cobblestone_slab','cobbled_deepslate_slab','air'])
 for x in [18,38]:pier(x,3,12)
 for x in range(1,16):
  if x in (4,12):continue
  box(side(x),2,1,side(x),random.randint(2,4),1,stone)
arch(28,3,9,13,2)
for i in range(-8,9):
 h=15+(8-abs(i))//2
 box(28+i,15,3,28+i,h,4,tile)
 grid[28+i,h,3]=gold
grid[28,16,3]=glow
for x in (22,34):lantern(x,3,12,4)
# Sanctuary: two outer aisles, a vaulted nave, side staircases and an elevated rear walk.
box(0,2,36,56,16,72,'air')
box(0,2,36,56,16,36,stone)
box(0,2,72,56,16,72,stone)
for x in [0,56]:box(x,2,36,x,16,72,stone)
box(0,17,36,56,17,72,tile)
for x in [18,38]:
 box(x,2,37,x,16,71,stone)
 for z in [42,54,66]:
  box(x,2,z-2,x,6,z+2,'air')
  box(x,7,z-1,x,7,z+1,'air')
  box(x,11,z-2,x,14,z+2,'air')
  for dz in (-3,3):
   box(x,2,z+dz,x,16,z+dz,trim)
   for y in (5,13):grid[x,y,z+dz]=lamp
for x in [1,39]:
 box(x,9,37,x+16,9,71,tile)
 for z in [46,59]:
  box(x,2,z,x+16,8,z,stone)
  for u in [4,12]:
   box(x+u-1,2,z,x+u+1,5,z,'air')
   grid[x+u,6,z]=lamp
   box(x+u-1,10,z,x+u+1,13,z,'air')
  box(x,10,z,x+16,16,z,stone)
  box(x+6,10,z,x+10,14,z,'air')
  grid[x+8,15,z]=glow
 for z in [41,65]:
  for dx in [4,12]:lock(x+dx,z,9)
  lock(x+8,z,17,9)
 for z in [50,55]:lock(x+12 if x==1 else x+4,z,9)
 for z in [39,51,57,68]:
  for dx in [2,14]:
   grid[x+dx,8,z]=lamp;grid[x+dx,16,z]=glow
 # Upper gallery can be reached from both ends of the landing
 stair=x+4 if x==1 else x+12
 for i in range(8):
  z=49+i
  box(stair-1,9,z,stair+1,9,z,'air')
  box(stair-1,2,z,stair+1,2+i,z,band)
  box(stair-1,2+i,z,stair+1,2+i,z,'deepslate_brick_stairs[facing=south]')
  for off in [-2,2]:grid[stair+off,10,z]='deepslate_tile_wall'
 for z in range(37,72):
  for dx in [0,16]:grid[x+dx,9,z]=rim if z%3 else gold
# Great arch and stained-glass entrance
box(23,2,36,33,12,36,'air')
for x in [3,10,17,21,35,39,46,53]:
 pier(x,35,17 if x not in (21,35) else 20)
 for y in [6,12]:grid[x,y,34]=lamp
 for y in [7,8,9,10,11]:grid[x,y,34]=gold if y==9 else band
for x in [6,13,43,50]:
 for y in range(4,15):
  for u in range(-1,2):
   grid[x+u,y,36]=glow if u==0 and y%4==0 else glass if (y+u)%3 else 'magenta_stained_glass'
 for z in [35,37]:
  grid[x,15,z]=gold
arch(28,34,6,14,3)
for i in range(7):
 for x in [21+i,35-i]:
  box(x,15+i,34,x,16+i,36,tile)
  grid[x,16+i,34]=rim if i%2 else gold
for z in [41,49,57,65]:
 for x in [21,35]:pier(x,z,16)
 arch(28,z,6,16,1)
 for x in [23,33]:lantern(x,z,13,4)
 for x in [20,36]:grid[x,1,z]=glow
for z in range(37,72):
 for x in [22,34]:floor(x,z,lamp if z%6==0 else gold)
for x in (1,55):
 for z in (41,52,65):box(x,3,z,x,8,z,trim);grid[x,5,z]=glow
# Moth wing mosaic on the back wall
for i in range(-8,9):
 for j in range(-6,7):
  x=28+i;y=9+j
  wing=abs(i)+abs(j)*.85
  if wing<7.6:grid[x,y,71]=band
  if abs(wing-7.5)<.65:grid[x,y,71]=gold
  if 1<abs(i)<7 and abs(j-1-abs(i)*.45)<1.55:grid[x,y,70]=purple if j%2 else glow
  if 1<abs(i)<5 and abs(j+abs(i)*.74)<1.2:grid[x,y,70]='purpur_block'
  if i==0 and abs(j)<5:grid[x,y,70]=lamp if j%2 else gold
for x in [25,31]:
 box(x,2,67,x,4,67,rim);grid[x,5,67]=lamp
for z in [44,60]:
 for x in [24,32]:
  floor(x,z,ns('dusk_moss'));grid[x,2,z]=ns('nightbloom')
for i in range(7):
 box(1+i,18+i,37+i,55-i,18+i,71-i,tile if i%2==0 else band)
for x in (4,52,18,38):
 for z in [38,69]:
  box(x-2,17,z-2,x+2,21,z+2,tile)
  box(x-1,22,z-1,x+1,25,z+1,trim)
  for y in [23,24]:
   for dx,dz in [(0,1),(0,-1),(1,0),(-1,0)]:grid[x+dx,y,z+dz]=glow
  box(x-2,26,z-2,x+2,26,z+2,band)
  box(x-1,27,z-1,x+1,27,z+1,gold)
  box(x,28,z,x,30,z,purple);grid[x,31,z]=lamp
for y in range(8):
 for x in range(-8,9):
  for z in range(-8,9):
   radius=math.hypot(x,z)
   if radius<=8-y*.77:grid[28+x,25+y,54+z]=tile if y%2==0 else band
   if radius<4:grid[28+x,25+y,54+z]=glass
for y in range(18,25):
 for x in range(-3,4):
  for z in range(-3,4):
   if x*x+z*z<12:grid[28+x,y,54+z]='air'
box(26,17,52,30,17,56,glass)
box(28,13,54,28,16,54,'chain[axis=y]')
for dx,dz in [(0,0),(0,1),(0,-1),(1,0),(-1,0)]:
 grid[28+dx,12,54+dz]=glow if dx or dz else gold
grid[28,11,54]=purple
# Verify all locks from the entrance with one-block steps and two blocks of headroom.
def walkable(x,y,z):
 def clear(t):return t in ('air',ns('nightbloom')) or t.startswith(ns('petals'))
 return clear(grid.get((x,y,z),'outside')) and clear(grid.get((x,y+1,z),'outside')) and not clear(grid.get((x,y-1,z),'air'))
front=[(28,2,0)];seen=set(front)
for x,y,z in front:
 for dx,dz in ((1,0),(0,1),(-1,0),(0,-1)):
  for dy in (0,-1,1):
   q=x+dx,y+dy,z+dz
   if q not in seen and walkable(*q):seen.add(q);front.append(q)
locks=[q for q,v in grid.items() if v==ns('sealed')]
assert len(locks)==22
for x,y,z in locks:
 assert grid[x,y+1,z].startswith('chain')
 assert any((x+dx,y-1,z+dz) in seen for dx,dz in [(1,0),(-1,0),(0,1),(0,-1)]),(x,y,z)
print('Access checked:',len(locks), 'chests')
save('swarm_temple')
grid={}
box(0,0,0,12,0,14,'spruce_planks')
for x in [0,12]:
 box(x,1,0,x,5,14,'mangrove_planks')
 for z in [0,4,9,14]:box(x,1,z,x,6,z,'stripped_spruce_log')
 for z in [2,6,11]:box(x,2,z,x,3,z+1,'glass')
for z in [0,14]:
 box(1,1,z,11,5,z,'mangrove_planks')
 for x in [3,9]:box(x,1,z,x,6,z,'spruce_log')
 for i in range(6):box(i+1,6+i,z,11-i,6+i,z,'mangrove_planks')
 grid[6,8,z]='ochre_froglight'
box(4,1,0,8,4,0,'air')
for i in range(7):
 for x in [i,12-i]:box(x,5+i,0,x,5+i,14,'dark_oak_planks')
for z in [3,8,13]:
 box(1,6,z,11,6,z,'spruce_log[axis=x]')
 grid[6,5,z]='ochre_froglight'
for x in [1,10]:
 for z in [1,11]:box(x,1,z,x+1,2,z+1,'hay_block')
for x in [0,12]:
 for z in [0,14]:
  box(x,1,z,x,5,z,'dark_oak_log')
for y in range(1,5):
 for x in [2,10]:
  grid[x,y,0]='stripped_spruce_log'
for z in [0,14]:
 for i in range(6):
  for x in [i,12-i]:grid[x,5+i,z]='spruce_log'
 box(1,5,z,11,5,z,'stripped_spruce_log[axis=x]')
for x in (2,10):
 grid[x,3,1]='lantern[hanging=true]'
 grid[x,4,1]='dark_oak_planks'
for y in (6,7,8):
 for x in (5,6,7):
  grid[x,y,0]='glass' if x!=6 and y!=7 else 'stripped_oak_log'
box(1,6,10,11,6,13,'oak_planks')
box(2,7,11,4,8,12,'hay_block')
grid[6,3,14]='chiseled_stone_bricks'
# Gabled roof, recessed entry lights and a hayloft window.
for i in range(6):
 for x,face in ((i,'east'),(12-i,'west')):
  box(x,6+i,0,x,6+i,14,'dark_oak_stairs[facing='+face+',half=bottom,shape=straight,waterlogged=false]')
for x in (4,8):
 grid[x,4,0]='lantern[hanging=true,waterlogged=false]'
for x in (0,3,9,12):
 for z in (0,14):grid[x,1,z]='stone_bricks'
for x in (2,10):
 grid[x,3,0]='mangrove_planks'
 grid[x,2,0]='mangrove_planks'
 grid[x,4,0]='spruce_log[axis=x]'
 grid[x,1,0]='spruce_log[axis=x]'
for x in (5,6,7):
 grid[x,6,0]='spruce_log[axis=x]'
 grid[x,7,0]='glass'
 grid[x,8,0]='glass'
grid[6,7,0]=grid[6,8,0]='dark_oak_log'
grid[6,9,0]='ochre_froglight'
save('barn')
name=ns('swarm_temple')
dump(data/'worldgen/template_pool/swarm_temple',dict(name=name,fallback='minecraft:empty',elements=[dict(weight=1,element=dict(element_type='minecraft:single_pool_element',location=name,processors='minecraft:empty',projection='rigid'))]))
dump(data/'worldgen/structure/swarm_temple',dict(type='minecraft:jigsaw',biomes='#duskgarden:temple_land',step='surface_structures',spawn_overrides={},terrain_adaptation='beard_thin',start_pool=name,size=1,start_height={'absolute':-1},project_start_to_heightmap='WORLD_SURFACE_WG',max_distance_from_center=80,use_expansion_hack=False))
dump(data/'tags/worldgen/biome/temple_land',dict(values=['minecraft:'+b for b in 'plains sunflower_plains savanna meadow birch_forest forest dark_forest taiga snowy_plains desert'.split()]))
dump(data/'tags/worldgen/structure/temples',dict(values=[name]))
dump(data/'worldgen/structure_set/swarm_temple',dict(structures=[dict(structure=name,weight=1)],placement=dict(type='minecraft:random_spread',spacing=32,separation=13,salt=6713045)))

names="""wing Крылышко KFC
carton Бумажное ведёрко
large_carton Большое ведёрко
half_carton Половина большого ведёрка
wing_bucket Ведро крылышек KFC
wing_carton Ведёрко крылышек KFC
feast Большое ведёрко крылышек KFC
burger Бургер
lure Удочка с бургером
azhir_hat Шляпа Ажира
swarm_charm Талисман комара
royal_sting Королевское жало
gold_key Золотой ключ
water_can Медная лейка
pruner Лунный секатор
death_apple Яблоко смерти
death_sword Меч смерти
nightbloom Ночноцвет
petals Лепестки ночноцвета
swarm_altar Алтарь роя
sealed Сундук на цепи
dusk_moss Сумеречный мох
dusk_log Ствол сумеречного дерева
dusk_leaves Сумеречная крона
dusk_sapling Саженец сумеречного дерева"""
names=dict(x.split(' ',1) for x in names.splitlines())
blocks=list(names)[17:]
for lang in ['ru_ru','en_us']:
 path=assets/'lang'/(lang+'.json')
 values=json.loads(path.read_text(encoding='utf-8-sig'))
 for key,ru in names.items():values[('block' if key in blocks else 'item')+'.duskgarden.'+key]=ru if lang=='ru_ru' else key.replace('_',' ').title()
 values.update({'entity.duskgarden.swarm_king':'Король комаров' if lang=='ru_ru' else 'Mosquito King','entity.duskgarden.stinger':'Комар с кинжалом' if lang=='ru_ru' else 'Dagger mosquito'})
 dump(path,values)
def saveimg(img,n):
 p=assets/'textures'/(n+'.png')
 p.parent.mkdir(parents=True,exist_ok=True)
 img.save(p)
def tint(rgb,v):
 return tuple(max(0,min(255,round(int(rgb[i:i+2],16)*v))) for i in [0,2,4])
def start(n=32):
 global im,d
 im=Image.new('RGBA',(n,n));d=ImageDraw.Draw(im)
def rect(a,c):d.rectangle(a,'#'+c)
def line(a,c,w=1):d.line(a,'#'+c,w)
def poly(a,c):d.polygon(a,'#'+c)
def circle(x,y,r,c):d.ellipse((x-r,y-r,x+r,y+r),'#'+c)
def flower(x,y,k):
 for j in range(6):
  a=j*math.pi/3+.26
  def q(t,r):return (round(x+k*r*math.cos(t)),round(y+k*r*math.sin(t)))
  poly([(x,y),q(a-.51,.6),q(a,1),q(a+.51,.6)],'46157d')
  poly([(x,y),q(a-.3,.65),q(a,.91),q(a+.25,.53)],'9a33eb')
  poly([q(a,.16),q(a-.3,.49),q(a,.71),q(a+.27,.49)],'c470fa')
 circle(x,y,max(1,k//4),'ffb731');circle(x,y,max(0,k//7),'fff7bd')
def border(img):
 out=Image.new('RGBA',img.size)
 for x,y in [(1,0),(-1,0),(0,1),(0,-1)]:out.paste((22,12,34,255),(x,y,x+img.width,y+img.height),img.getchannel('A'))
 out.alpha_composite(img);return out
for name in list(names)[:17]+['nightbloom','petals','dusk_sapling']:
 start()
 if name not in blocks:pass
 elif name=='petals':
  flower(9,12,7);flower(22,19,8);flower(9,23,5)
 else:
  line((16,30,15,10),'52257b',3)
  for y in [27,23,18]:
   for s in [-1,1]:
    poly([(16,y),(16+s*10,y-7),(16+s*7,y)],'5f228b')
    poly([(16,y),(16+s*8,y-5),(16+s*4,y-1)],'8f53c6')
  if name=='nightbloom':flower(15,11,11)
  else:poly([(10,13),(15,1),(21,14)],'9a58ec');line((15,5,15,16),'ecaaff')
 if name in blocks:saveimg(border(im),'item/'+name)
 model={'parent':'minecraft:item/'+('handheld' if name in ['death_sword','pruner','royal_sting','lure'] else 'generated'),'textures':{'layer0':ns('item/'+name)}}
 if name in ('burger','azhir_hat','lure'):
  model['display']={'head':dict(translation=[0,10,-10],scale=[1.6,1.3,1.3])}
 dump(assets/'models/item'/name,model)

def cube(a,b,texture):
 return {'from':a,'to':b,'faces':{s:{'texture':'#'+texture,'uv':[0,0,16,16]} for s in ['north','south','east','west','up','down']}}
for name,c in dict(dusk_moss='7539a7',dusk_log='402456',dusk_leaves='6b28a5',swarm_altar='362049',sealed='552760').items():
 start(16)
 for i in range(16):
  for j in range(16):
   v=random.uniform(.92,1.08)+(.23*math.sin(1.7*i+.26*math.sin(j)) if name=='dusk_log' else 0)
   im.putpixel((i,j),tint(c,v)+(255,))
 if name in ['dusk_moss','dusk_leaves']:
  for _ in range(8):
   x=random.randrange(16);y=random.randrange(16);d.ellipse((x,y,x+3,y+2),random.choice(['#8447ba','#6b349e','#793ca8']))
  if name=='dusk_leaves':
   for _ in range(24):im.putpixel((random.randrange(16),random.randrange(16)),(0,0,0,0))
 if name=='sealed':
  for i in [0,1,14,15]:line((i,0,i,15),'272137')
  for i in [0,5,6,15]:line((0,i,15,i),'150e25')
  for i in [2,11]:
   for j in range(0,16,4):rect((i,j,i+2,j+3),'302337');line((i,j,i,j+2),'b8aac5');line((i+1,j+2,i+2,j+2),'6d6187')
  rect((6,5,9,10),'ffa12d');rect((7,6,8,7),'ffefa2');line((8,8,8,9),'542330')
 if name=='swarm_altar':
  d.ellipse((1,1,14,14),outline='#ebad3e');flower(8,8,6)
 saveimg(im,'block/'+name)
 dump(assets/'models/block'/name,dict(parent='minecraft:block/cube_all',textures={'all':ns('block/'+name)}))
 if name!='sealed':dump(assets/'models/item'/name,dict(parent=ns('block/'+name)))
 dump(assets/'blockstates'/name,dict(variants={'':{'model':ns('block/'+name)}}))
for name in ['nightbloom','dusk_sapling']:
 dump(assets/'models/block'/name,dict(parent='minecraft:block/cross',textures={'cross':ns('item/'+name)}))
 dump(assets/'blockstates'/name,dict(variants={'':{'model':ns('block/'+name)}}))
parts=[]
for i,(x,z) in enumerate([(8,0),(8,8),(0,8),(0,0)]):
 name='petals_'+str(i)
 face=dict(texture='#petals',uv=[0,0,16,16],rotation=90*i)
 dump(assets/'models/block'/name,dict(textures=dict(petals=ns('item/petals'),particle=ns('item/petals')),elements=[{'from':[x,.2,z],'to':[x+8,.2,z+8],'faces':{'up':face,'down':face}}]))
 parts.append(dict(when=dict(petals='|'.join(str(j) for j in range(1,16) if j&(1<<i))),apply=dict(model=ns('block/'+name))))
dump(assets/'blockstates/petals',dict(multipart=parts))
for name in blocks:
 if name in ['sealed','swarm_altar']:continue
 entry=dict(type='minecraft:item',name=ns(name))
 if name=='petals':entry['functions']=[{'function':'minecraft:set_count','count':bin(i).count('1'),'conditions':[dict(condition='minecraft:block_state_property',block=ns(name),properties={'petals':str(i)})]} for i in range(1,16)]
 dump(data/'loot_tables/blocks'/name,dict(type='minecraft:block',pools=[dict(rolls=1,entries=[entry])]))
for tool,tag in [('axe',['dusk_log']),('hoe',['dusk_moss','dusk_leaves'])]:
 dump(root/'data/minecraft/tags/blocks/mineable'/tool,dict(replace=False,values=list(map(ns,tag))))
# Regenerate bloom_atlas.png separately with java tools/BloomMaterial.java

# Layered head equipment and a throwable apple with a raised skull.
colors=['170f2c','37225d','603ba2','ff4bfc','ffaa31','843b1c','94ba30','56262c','fdd05a','ffecd0','783e31','2b7719','67bd19','b4f631','f5fff0']
for i,c in enumerate(colors):
 start(16)
 for x in range(16):
  for y in range(16):im.putpixel((x,y),tint(c,random.uniform(.9,1.08))+(255,))
 saveimg(im,'block/paint'+str(i))
def sculpt(name,parts,head,scale=.48):
 textures={'particle':ns('item/'+name)}
 for a,b,n in parts:textures[str(n)]=ns('block/paint'+str(n))
 display={'head':dict(translation=head,scale=[1.0]*3),'gui':dict(rotation=[22,26,0],scale=[scale]*3),'ground':dict(scale=[.4]*3)}
 for side in ['left','right']:
  display['firstperson_'+side+'hand']=dict(scale=[scale*.75]*3,translation=[0,3,1])
  display['thirdperson_'+side+'hand']=dict(scale=[scale*.7]*3,translation=[0,2,1])
 dump(assets/'models/item'/name,dict(textures=textures,elements=[cube(a,b,str(i)) for a,b,i in parts],display=display))
# Worn model: rolled, slightly irregular brim. The player model applies the extra width.
hat=[]
for dz,width,rise in [(0,13,0),(2,13,0),(4,12,0),(6,11,1),(8,9,1),(10,6,2)]:
 for sign in ([1] if dz==0 else [-1,1]):
  z=8+sign*dz
  hat.append(([8-width,1+rise*.18,z-1],[8+width,2+rise*.18,z+1],0))
  for edge in (-1,1):
   x=8+edge*(width-1)
   hat.append(([x-1,1.85+rise*.18,z-1],[x+1,2.38+rise*.18,z+1],1))
for y,h,w,offset,color in [(2,1.5,7,0,1),(3.5,1,6.6,0,2),(4.5,2,6,0,0),(6.5,3,5.5,0,1),(9.5,2,5,-.4,1),(11.5,2,4.2,0,0),(13.5,2,3.4,1,1),(15.5,1.7,2.4,3,1),(15,1.8,1.7,6,1),(14,1.4,1.3,8.5,0),(14,1,1,10.5,2)]:
 hat.append(([8+offset-w,y,8-w],[8+offset+w,y+h,8+w],color))
for x in (4,9):
 hat.extend([([x,7,13.4],[x+2.6,9,13.78],3),([x+.6,9,13.4],[x+1.9,10,13.67],3)])
for i,h in enumerate([6,5.5,5,4.8,5.2,5,5.6,6]):
 hat.append(([4+i,h,13.94],[5+i,h+.87,14.18],3))
sculpt('azhir_hat',hat,[0,14,0],.52)
rod=[([7,3,0],[9,5,25],5),([7,4,5],[9,8,7],10),([7.7,-9,24],[8.3,4,24.5],0)]
for y,h,c in [(-15,1,4),(-14,2,7),(-12,1,6),(-11,1,4),(-10,1,8)]:rod.append(([3,y,19],[13,y+h,29],c))
sculpt('lure',rod,[0,13,0],.49)
apple=[([3,3,4],[13,12,12],11),([2,6,5],[14,12,11],12),([4,4,3],[12,12,13],12),([4,12,5],[7,13,11],13),([9,12,5],[12,13,11],13),([7,12,7],[8,15,9],5),([8,14,7],[11,15,9],6)]
for z in [2.7,13.01]:
 apple.extend([([5,7,z],[11,11,z+.26],14),([6,6,z],[10,7,z+.26],14)])
 for x in [6,9]:apple.append(([x,8,z-.08],[x+1,9.5,z+.33],0))
sculpt('death_apple',apple,[0,0,0],1.06)
# Equipment sprites have a separate, deterministic build. Keep all floral assets untouched.
import subprocess
from gear import fabric
fabric(assets)
subprocess.run(["java", "-Djava.awt.headless=true", "-Dfile.encoding=UTF-8", "tools/ItemArt.java"],check=True)
