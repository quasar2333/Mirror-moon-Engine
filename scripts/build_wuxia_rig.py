"""Reproducible original six-bone authoring rig and numerical teaching clips."""
from pathlib import Path
import json, struct, hashlib, io, zipfile
from PIL import Image, ImageDraw
from dash_animation import dash_clip
root=Path(__file__).resolve().parents[1]
out=root/'examples/workshop/martial-actor';out.mkdir(parents=True,exist_ok=True)
bones=[]
def bone(name,pivot,origin,size,uv):
 bones.append(dict(name=name,pivot=pivot,cubes=[dict(origin=origin,size=size,uv=uv)]))
bone('head',[0,24,0],[-4,24,-4],[8,8,8],[0,0])
bone('body',[0,24,0],[-4,12,-2],[8,12,4],[16,16])
bone('right_arm',[-5,22,0],[-8,12,-2],[4,12,4],[40,16])
bone('left_arm',[5,22,0],[4,12,-2],[4,12,4],[32,48])
bone('right_leg',[-2,12,0],[-4,0,-2],[4,12,4],[0,16])
bone('left_leg',[2,12,0],[0,0,-2],[4,12,4],[16,48])
geo=dict(format_version='1.12.0',**{'minecraft:geometry':[dict(description=dict(identifier='geometry.mirror_moon.martial_actor',texture_width=64,texture_height=64),bones=bones)]})
def keys(*values): return {str(t):dict(post=v,lerp_mode='catmullrom') for t,v in values}
clips={
 'animation.mirror.sword':dict(animation_length=1.2,loop=False,bones={
  'right_arm':dict(rotation=keys((0,[0,0,0]),(.25,[150,-25,15]),(.55,[160,-40,15]),(.65,[-50,35,-30]),(1.2,[0,0,0]))),
  'left_arm':dict(rotation=keys((0,[0,0,0]),(.4,[30,0,-35]),(.7,[-35,0,-15]),(1.2,[0,0,0]))),
  'body':dict(rotation=keys((0,[0,0,0]),(.4,[0,-25,0]),(.7,[10,30,0]),(1.2,[0,0,0])))}),
 'animation.mirror.heal':dict(animation_length=2.0,loop=True,bones={
  'right_arm':dict(rotation=keys((0,[0,0,0]),(.5,[55,-15,45]),(1.2,[75,0,55]),(2,[55,-15,45]))),
  'left_arm':dict(rotation=keys((0,[0,0,0]),(.5,[55,15,-45]),(1.2,[75,0,-55]),(2,[55,15,-45]))),
  'head':dict(rotation=keys((0,[0,0,0]),(1,[12,0,0]),(2,[0,0,0])))}),
 'animation.mirror.whirl':dict(animation_length=1.5,loop=True,bones={
  'right_arm':dict(rotation=keys((0,[60,0,70]),(.5,[90,0,90]),(1,[50,0,70]),(1.5,[60,0,70]))),
  'left_arm':dict(rotation=keys((0,[30,0,-60]),(.5,[40,0,-80]),(1,[25,0,-60]),(1.5,[30,0,-60]))),
  'body':dict(rotation=keys((0,[0,-25,0]),(.75,[0,25,0]),(1.5,[0,-25,0]))),
  'right_leg':dict(rotation=keys((0,[-12,0,5]),(.75,[12,0,5]),(1.5,[-12,0,5]))),
  'left_leg':dict(rotation=keys((0,[12,0,-5]),(.75,[-12,0,-5]),(1.5,[12,0,-5])))}),
 'animation.mirror.dash':dict(animation_length=.8,loop=False,bones={
  'body':dict(rotation=keys((0,[0,0,0]),(.15,[-25,0,0]),(.6,[-25,0,0]),(.8,[0,0,0]))),
  'right_arm':dict(rotation=keys((0,[0,0,0]),(.2,[-70,0,10]),(.7,[-40,0,10]),(.8,[0,0,0]))),
  'left_arm':dict(rotation=keys((0,[0,0,0]),(.2,[-70,0,-10]),(.7,[-40,0,-10]),(.8,[0,0,0]))),
  'right_leg':dict(rotation=keys((0,[0,0,0]),(.2,[65,0,0]),(.5,[-40,0,0]),(.8,[0,0,0]))),
  'left_leg':dict(rotation=keys((0,[0,0,0]),(.2,[-40,0,0]),(.5,[65,0,0]),(.8,[0,0,0])))}),
}
clips['animation.mirror.dash']=dash_clip()
anim=dict(format_version='1.8.0',animations=clips)
# Code-native, original block texture; no external game artwork.
im=Image.new('RGBA',(64,64),(35,70,72,255));d=ImageDraw.Draw(im)
d.rectangle((0,0,31,15),fill=(223,198,163));d.rectangle((0,0,31,7),fill=(38,37,41));d.rectangle((0,8,7,15),fill=(40,36,40));d.rectangle((24,8,31,15),fill=(40,36,40))
d.rectangle((9,10,10,11),fill=(31,53,57));d.rectangle((13,10,14,11),fill=(31,53,57));d.rectangle((11,13,12,13),fill=(183,120,101))
for x,y in [(16,16),(40,16),(32,48)]:
 d.rectangle((x,y,x+15,y+15),fill=(32,102,101));d.line((x,y+3,x+15,y+3),fill=(194,166,103));d.line((x+4,y+4,x+4,y+14),fill=(174,192,170));d.line((x+7,y+4,x+7,y+14),fill=(17,48,53))
for x,y in [(0,16),(16,48)]: d.rectangle((x,y,x+15,y+15),fill=(33,45,51));d.rectangle((x,y+12,x+15,y+15),fill=(17,25,28))
bio=io.BytesIO();im.save(bio,format='PNG');png=bio.getvalue()
geometry=json.dumps(geo,ensure_ascii=False,separators=(',',':'));animation=json.dumps(anim,separators=(',',':'))
(out/'martial_actor.geo.json').write_text(geometry);(out/'martial_actor.animation.json').write_text(animation);(out/'martial_actor.png').write_bytes(png)
fields=['镜月·武学人偶'.encode(),geometry.encode(),animation.encode(),png]
package=struct.pack('>I',0x4d4d4101)+b''.join(struct.pack('>I',len(v))+v for v in fields);asset_id=hashlib.sha256(package).hexdigest()
(root/'src/main/resources/assets/mirror_moon_engine/workshop'/f'{asset_id}.mma').write_bytes(package)
with zipfile.ZipFile(root/'examples/workshop/martial-actor.zip','w',zipfile.ZIP_DEFLATED) as z:
 for p in out.iterdir():z.write(p,p.name)
java=root/'src/main/java/com/ultimate_kevin/mirror_moon_engine/rpg/client/HumanoidRig.java'
java.write_text('package com.ultimate_kevin.mirror_moon_engine.rpg.client;\npublic final class HumanoidRig { public static final String ID="'+asset_id+'"; private HumanoidRig(){} }\n')
for p in (root/'src/main/resources/data/mirror_moon_engine/rpg/skills').glob('*.json'):
 j=json.loads(p.read_text());clip='dash' if p.stem in ['charge','cloud_step'] else 'whirl' if p.stem=='sword_vortex' else 'heal' if p.stem in ['sleeve_heal','healing_dance','flowing_lotus','mind_shield','taiji_field','last_stand'] else 'sword'
 j['motion']=dict(asset=asset_id,animation='animation.mirror.'+clip,upperBodyOnly=clip not in ['dash','whirl']);p.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n')
print(asset_id)
