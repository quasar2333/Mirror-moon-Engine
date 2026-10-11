"""Original per-form six-bone player animations. All clips are editable Bedrock keyframes."""
import json, struct, hashlib, zipfile, re
from dash_animation import dash_clip
from pathlib import Path
root=Path(__file__).resolve().parents[1]
rig=re.search(r'ID="([a-f0-9]{64})"',(root/'src/main/java/com/ultimate_kevin/mirror_moon_engine/rpg/client/HumanoidRig.java').read_text()).group(1)
base=(root/'src/main/resources/assets/mirror_moon_engine/workshop'/f'{rig}.mma').read_bytes()
pos=4;fields=[]
for _ in range(4):
 n=struct.unpack_from('>I',base,pos)[0];pos+=4;fields.append(base[pos:pos+n]);pos+=n
parts=['head','body','right_arm','left_arm','right_leg','left_leg']
# Anticipation and release poses in authored Bedrock axes; all six parts participate.
POSES={
 'slash':([[0,-15,0],[5,-35,0],[85,-65,60],[20,10,-35],[12,0,8],[-18,0,-8]],[[5,20,0],[14,45,-8],[-65,65,-45],[35,-20,-20],[-22,0,8],[18,0,-8]]),
 'cross':([[0,0,0],[0,-25,0],[115,-20,15],[95,20,-15],[15,0,5],[-15,0,-5]],[[8,0,0],[20,30,0],[-45,45,70],[-45,-45,-70],[-25,0,8],[20,0,-8]]),
 'thrust':([[0,12,0],[0,-30,0],[50,-75,10],[25,10,-25],[30,0,4],[-25,0,-4]],[[0,-10,0],[22,20,0],[90,0,0],[30,0,-45],[-40,0,3],[25,0,-3]]),
 'rain':([[-12,0,0],[-8,0,0],[150,-10,20],[130,10,-20],[8,0,5],[-8,0,-5]],[[18,0,0],[30,0,0],[55,0,30],[65,0,-30],[-22,0,4],[22,0,-4]]),
 'lightning':([[-18,0,0],[-8,-10,0],[165,-15,10],[40,0,-40],[12,0,5],[-12,0,-5]],[[8,10,0],[18,15,0],[80,15,-20],[45,-15,-30],[-18,0,5],[18,0,-5]]),
 'cast':([[0,0,0],[0,-12,0],[65,-40,35],[65,40,-35],[12,0,5],[-12,0,-5]],[[5,0,0],[12,8,0],[100,-5,10],[100,5,-10],[-15,0,5],[15,0,-5]]),
 'frost':([[0,0,0],[-5,0,0],[70,-20,65],[70,20,-65],[15,0,8],[-15,0,-8]],[[8,0,0],[12,0,0],[90,0,15],[90,0,-15],[-18,0,8],[18,0,-8]]),
 'whirl':([[0,-20,0],[0,-60,8],[80,-10,75],[60,10,-65],[25,0,12],[-25,0,-12]],[[0,25,0],[10,70,-8],[70,10,80],[60,-10,-75],[-30,0,12],[30,0,-12]]),
 'earth':([[8,0,0],[12,0,0],[105,-10,10],[95,10,-10],[30,0,10],[20,0,-10]],[[15,0,0],[35,0,0],[-15,5,15],[5,-5,-15],[-35,0,10],[30,0,-10]]),
 'heal':([[-6,0,0],[-3,0,0],[40,-25,35],[40,25,-35],[8,0,4],[-8,0,-4]],[[0,0,0],[0,0,0],[85,-10,60],[85,10,-60],[0,0,5],[0,0,-5]]),
 'guard':([[0,0,0],[0,-10,0],[60,-30,25],[65,30,-25],[15,0,8],[-15,0,-8]],[[0,0,0],[8,0,0],[90,-10,45],[90,10,-45],[-12,0,8],[12,0,-8]]),
 'dash':([[0,0,0],[20,-10,0],[-55,0,15],[40,0,-20],[55,0,0],[-45,0,0]],[[0,0,0],[28,5,0],[-70,0,10],[-65,0,-10],[-40,0,0],[65,0,0]]),
}
paths=sorted((root/'src/main/resources/data/mirror_moon_engine/rpg/skills/forms').glob('*.json'));clips={};skills=[]
for i,path in enumerate(paths):
 s=json.loads(path.read_text());key=path.stem;cat=s['category'];shape=s['visual']['shape']
 mode='slash' if cat=='剑气' else 'lightning' if cat=='雷电' else 'cast' if cat in {'火焰','领域'} else 'frost' if cat=='寒冰' else 'whirl' if cat=='风' else 'earth' if cat=='岩土' else 'heal' if cat=='辅助' else 'dash' if cat=='身法' else 'slash'
 if shape=='THRUST':mode='thrust'
 if shape=='CROSS_SLASH':mode='cross'
 if shape in {'SWORD_RAIN','METEOR'}:mode='rain'
 if key in {'jade_dome','stone_guard','cleanse_aura','retreat_guard','swift_orbit'}:mode='guard'
 if key=='orbit_swords':mode='whirl'
 if key=='slash_thunder_heal':mode='slash'
 if key=='ice_shatter':mode='thrust'
 if key=='dash_flame_guard':mode='dash'
 for effect in s['effects']:
  if effect.get('trigger','TIMELINE')=='TIMELINE' and effect.get('at',0)==0 and effect['type'] not in {'PARTICLE','DASH'}:effect['at']=5
 # Release frame exactly matches the first material event, after a readable anticipation.
 releases=[e.get('at',0) for e in s['effects'] if e.get('trigger','TIMELINE')=='TIMELINE' and e['type']!='PARTICLE']
 release=max(.22,min(1.2,min(releases,default=5)/20))
 if any(e['type']=='PROJECTILE' for e in s['effects']):
  for e in s['effects']:
   if e['type']=='PROJECTILE':e['at']=5
  release=.25
 if mode=='dash':release=.1
 end=max(release+.45,min(2.5,s['durationTicks']/20));prep=release*.6
 before,after=POSES[mode];tracks={}
 # Restrained direction, stance and handedness variations make each clip specific.
 variation=(i%5-2)*4
 for part,a,b in zip(parts,before,after):
  a=a.copy();b=b.copy()
  if part=='body':a[1]+=variation;b[1]-=variation
  if part=='right_arm':a[2]+=variation;b[2]-=variation
  vals=[(0,[0,0,0]),(prep,a),(release,b),(release+.15,[v*.65 for v in b]),(end,[0,0,0])]
  tracks[part]={'rotation':{f'{t:.3f}':{'post':v,'lerp_mode':'catmullrom'} for t,v in vals}}
 name='animation.forms.'+key;clips[name]=dash_clip() if any(e['type']=='DASH' for e in s['effects']) else {'animation_length':round(end,3),'loop':False,'bones':tracks}
 s['motion']={'animation':name,'speed':1,'blendIn':.05,'blendOut':.15,'upperBodyOnly':False}
 s['durationTicks']=max(s['durationTicks'],int(end*20)+1);skills.append((path,s))
assert len(clips)==53
animation=json.dumps({'format_version':'1.8.0','animations':clips},separators=(',',':')).encode()
newfields=['镜月·通用招式动作库'.encode(),fields[1],animation,fields[3]]
pack=struct.pack('>I',0x4d4d4101)+b''.join(struct.pack('>I',len(v))+v for v in newfields);asset=hashlib.sha256(pack).hexdigest()
(root/'src/main/resources/assets/mirror_moon_engine/workshop'/f'{asset}.mma').write_bytes(pack)
for path,s in skills:
 s['motion']['asset']=asset
 for effect in s['effects']:
  if effect['type']=='DASH':effect['motion']=json.loads(json.dumps(s['motion']))
 path.write_text(json.dumps(s,ensure_ascii=False,indent=2)+'\n')
out=root/'examples/workshop/form-actor';out.mkdir(parents=True,exist_ok=True)
(out/'form_actor.geo.json').write_bytes(fields[1]);(out/'form_actor.animation.json').write_bytes(animation);(out/'form_actor.png').write_bytes(fields[3])
with zipfile.ZipFile(root/'examples/workshop/form-actor.zip','w',zipfile.ZIP_DEFLATED) as z:
 for p in sorted(out.iterdir()):z.write(p,p.name)
print(f'Built {len(clips)} player clips, asset {asset}')
