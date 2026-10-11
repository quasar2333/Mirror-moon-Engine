"""Original player clips and editable lightfoot/targeting examples; no external game artwork."""
import hashlib,json,pathlib,re,struct,zipfile

root=pathlib.Path(__file__).resolve().parents[1]
assets=root/'src/main/resources/assets/mirror_moon_engine/workshop'
base_id=re.search(r'ID="([a-f0-9]+)"',(root/'src/main/java/com/ultimate_kevin/mirror_moon_engine/rpg/client/HumanoidRig.java').read_text()).group(1)
data=(assets/(base_id+'.mma')).read_bytes();pos=4;fields=[]
for _ in range(4):
    size=struct.unpack_from('>I',data,pos)[0];pos+=4;fields.append(data[pos:pos+size]);pos+=size
parts=['head','body','right_arm','left_arm','right_leg','left_leg']
def clip(poses,length=1,loop=False):
    return dict(animation_length=length,loop=loop,bones={part:dict(rotation={str(t):dict(post=pose[i],lerp_mode='catmullrom') for t,pose in poses}) for i,part in enumerate(parts)})
neutral=[[0,0,0] for _ in parts]
rise=[[-12,0,0],[-15,0,0],[-65,0,18],[-65,0,-18],[65,0,6],[-30,0,-6]]
soar=[[-8,0,0],[22,0,-12],[-75,0,38],[-50,0,-60],[35,0,5],[50,0,-5]]
glide=[[-20,0,0],[38,0,0],[-38,0,72],[-38,0,-72],[-12,0,0],[-8,0,0]]
run_a=[[-5,0,0],[12,0,0],[25,0,8],[-25,0,-8],[35,0,0],[-35,0,0]]
run_b=[[-5,0,0],[12,0,0],[-25,0,8],[25,0,-8],[-35,0,0],[35,0,0]]
clips={'animation.mirror.lightfoot_run':clip([(0,run_a),(.3,run_b),(.6,run_a)],.6,True)}
for name,pose in [('rise',rise),('soar',soar),('glide',glide)]:
    clips['animation.mirror.lightfoot_'+name]=clip([(0,neutral),(.12,pose),(.78,pose),(1,neutral)])
    riding=[list(p) for p in pose];riding[1]=[pose[1][0]*.45,0,0];riding[4]=riding[5]=[0,0,0]
    clips['animation.mirror.mounted_'+name]=clip([(0,neutral),(.12,riding),(.8,riding),(1,neutral)])
sustain=[list(v) for v in glide];relaxed=[list(v) for v in glide];relaxed[1][0]+=3;relaxed[2][2]-=4;relaxed[3][2]+=4
clips['animation.mirror.lightfoot_sustain']=clip([(0,sustain),(.6,relaxed),(1.2,sustain)],1.2,True)
riding=[list(v) for v in sustain];riding[1]=[15,0,0];riding[4]=riding[5]=[0,0,0]
relaxed_riding=[list(v) for v in riding];relaxed_riding[1][0]+=2
clips['animation.mirror.mounted_sustain']=clip([(0,riding),(.6,relaxed_riding),(1.2,riding)],1.2,True)
climb=[[-25,0,0],[-22,0,0],[-145,0,14],[-145,0,-14],[48,0,5],[18,0,-5]]
surge=[[-16,0,0],[52,0,0],[35,0,16],[35,0,-16],[-18,0,4],[32,0,-4]]
for name,pose in [('climb',climb),('surge',surge)]:
    clips['animation.mirror.lightfoot_'+name]=clip([(0,neutral),(.10,pose),(.72,pose),(1,neutral)])
    riding=[list(v) for v in pose];riding[1]=[pose[1][0]*.4,0,0];riding[4]=riding[5]=[0,0,0]
    clips['animation.mirror.mounted_'+name]=clip([(0,neutral),(.10,riding),(.72,riding),(1,neutral)])
seated=[[-3,0,0],[8,0,0],[-40,0,5],[-40,0,-5],[-65,20,0],[-65,-20,0]]
swing=[[-8,0,0],[24,0,12],[-70,0,15],[-20,0,-15],[-80,0,48],[30,0,-12]]
clips['animation.mirror.mount_up']=clip([(0,neutral),(.25,swing),(.65,seated),(.9,seated)],.9)
clips['animation.mirror.mount_leave']=clip([(0,seated),(.25,swing),(.7,neutral)],.7)
animation=json.dumps(dict(format_version='1.8.0',animations=clips),separators=(',',':')).encode()
package_fields=['镜月·大轻功人物动作'.encode(),fields[1],animation,fields[3]]
package=struct.pack('>I',0x4d4d4101)+b''.join(struct.pack('>I',len(v))+v for v in package_fields)
asset_id=hashlib.sha256(package).hexdigest();(assets/(asset_id+'.mma')).write_bytes(package)
out=root/'examples/workshop/lightfoot_actor';out.mkdir(parents=True,exist_ok=True)
for name,content in [('lightfoot.geo.json',fields[1]),('lightfoot.animation.json',animation),('lightfoot.png',fields[3])]: (out/name).write_bytes(content)
with zipfile.ZipFile(out.parent/'lightfoot-actor.zip','w',zipfile.ZIP_DEFLATED) as z:
    for p in out.iterdir():z.write(p,p.name)
skills=root/'src/main/resources/data/mirror_moon_engine/rpg/skills'
def write(name,skill): (skills/(name+'.json')).write_text(json.dumps(skill,ensure_ascii=False,indent=2)+'\n')
run=dict(id='mirror_moon_engine:lightfoot_run',name='大轻功 · 疾跑',category='大轻功',description='双击前进并保持，消耗气力进入疾跑；空格接续空中段。速度、消耗和人物动作可自行修改。',targetMode='SELF',castMode='INSTANT',participatesInGcd=False,cooldownTicks=0,durationTicks=24,costs={'stamina':8},motion=dict(asset=asset_id,animation='animation.mirror.lightfoot_run',upperBodyOnly=False),visual=dict(shape='TRAIL',anchor='CASTER',color='74EBD1',accent='E4F4D0',opacity=.7,glow=1.2,width=.25,lifeTicks=24,sound=''),effects=[dict(type='SPEED',recipient='CASTER',key='lightfoot_sprint',amount=.75,coefficient=0,duration=25)])
write('lightfoot_run',run)
for mounted in [False,True]:
    for i,(name,title,distance,speed,height,cost) in enumerate([('rise','起势',10,24,5,18),('soar','凌空',15,32,4,22),('glide','御风',22,38,-2,16)]):
        key=('mounted_' if mounted else 'lightfoot_')+name
        skill=dict(id='mirror_moon_engine:'+key,name=('坐骑轻功' if mounted else '大轻功')+' · '+title,category='大轻功',description='空格释放第 '+str(i+1)+' 段；保持前进，空中可再按空格接下一段。落地后恢复连段。轨迹、人物动画、气力消耗和效果均可在工坊中编辑。',targetMode='DIRECTION',castMode='INSTANT',mountPolicy='MOUNTED' if mounted else 'ON_FOOT',participatesInGcd=False,cooldownTicks=0,durationTicks=1,costs={'stamina':cost},iconIndex=5,motion=dict(asset=asset_id,animation='animation.mirror.'+key,upperBodyOnly=mounted),visual=dict(shape='TRAIL',anchor='CASTER',color=['87EACF','79C7FF','DFC7FF'][i],accent='F8E5B0',width=.65 if mounted else .42,thickness=.16,opacity=.9,glow=2,lifeTicks=30,material='JADE' if i==0 else 'FROST' if i==1 else 'ARCANE',sound='minecraft:item.trident.riptide_1'),effects=[dict(type='DASH',recipient='CASTER',amount=distance,coefficient=0,movement=dict(mode='TRAVEL',timing='SPEED',direction='TARGET',curve='LINEAR',speed=speed,ticks=20,verticalOffset=height,arcHeight=0,chain=True,matchAnimation=True))])
        write(key,skill)
for mounted in [False,True]:
    key=('mounted_' if mounted else 'lightfoot_')+'sustain'
    write(key,dict(id='mirror_moon_engine:'+key,name=('坐骑轻功' if mounted else '大轻功')+' · 持续滑翔',category='大轻功',description='离地后保持前进，连段结束自动接入滑翔；镜头转向引导飞行，松开前进结束。持续时间、下沉速度、转向、气力消耗和循环人物动画均可自行编辑。',targetMode='DIRECTION',castMode='INSTANT',mountPolicy='MOUNTED' if mounted else 'ON_FOOT',participatesInGcd=False,cooldownTicks=0,durationTicks=1,costs={},iconIndex=5,motion=dict(asset=asset_id,animation='animation.mirror.'+key,upperBodyOnly=mounted),visual=dict(shape='TRAIL',anchor='CASTER',color='BEE9FF',accent='F3D9AE',width=.6 if mounted else .4,thickness=.12,opacity=.85,glow=1.5,lifeTicks=24,material='FROST',sound=''),effects=[dict(type='DASH',recipient='CASTER',amount=0,coefficient=0,movement=dict(mode='GLIDE',speed=18,ticks=1200,sinkSpeed=1.2,turnRate=160,upkeepResource='stamina',upkeepCost=8,requireForward=True,chain=True,matchAnimation=True,faceTravel=True))]))
for mounted in [False,True]:
    for name,title,distance,height,speed,cost in [('climb','快速爬升',2,9,38,20),('surge','空中突进',12,0,42,15)]:
        key=('mounted_' if mounted else 'lightfoot_')+name
        write(key,dict(id='mirror_moon_engine:'+key,name=('坐骑轻功' if mounted else '大轻功')+' · '+title,category='大轻功',description='轻功状态下的按键分支示例。爬升默认绑定 Shift，空中突进默认绑定双击 W。可以自由改变触发段数、按键、路径、人物动作和特效。',targetMode='DIRECTION',castMode='INSTANT',mountPolicy='MOUNTED' if mounted else 'ON_FOOT',participatesInGcd=False,cooldownTicks=10,durationTicks=1,costs={'stamina':cost},iconIndex=5,motion=dict(asset=asset_id,animation='animation.mirror.'+key,upperBodyOnly=mounted),visual=dict(shape='TRAIL',anchor='CASTER',color='A1F6DF' if name=='climb' else 'B8DEFF',accent='FFF0BB',width=.65 if mounted else .46,thickness=.18,opacity=.94,glow=2.2,lifeTicks=22,material='JADE' if name=='climb' else 'FROST',sound='minecraft:item.trident.riptide_1'),effects=[dict(type='DASH',recipient='CASTER',amount=distance,coefficient=0,movement=dict(mode='TRAVEL',timing='SPEED',direction='HORIZONTAL',speed=speed,verticalOffset=height,arcHeight=0,chain=True,matchAnimation=True,faceTravel=True))]))
for key,title,action,animation,length in [('mount_call','召唤坐骑','SUMMON','mount_up',18),('mount_leave','下坐骑','DISMOUNT','mount_leave',14)]:
    write(key,dict(id='mirror_moon_engine:'+key,name=title,category='坐骑',description='骑乘效果可以在时间轴中编辑。召唤并骑上自己的坐骑，或骑上附近空闲坐骑、下坐骑。骑乘状态自动维护，可用作技能和事件的条件。',targetMode='SELF',castMode='INSTANT',participatesInGcd=False,cooldownTicks=20,durationTicks=length,iconIndex=6,motion=dict(asset=asset_id,animation='animation.mirror.'+animation),visual=dict(shape='RING',anchor='CASTER',color='BDEDD7',accent='F8DF9A',scale=.8,width=2,opacity=.8,glow=1.4,lifeTicks=16,sound='minecraft:entity.horse.armor'),effects=[dict(type='MOUNT',recipient='CASTER',amount=0,coefficient=0,visual='RING',mount=dict(action=action,entity='minecraft:horse',name='江湖坐骑',radius=6,lifetimeTicks=12000,requireGround=True))]))
charge=json.loads((skills/'charge.json').read_text());charge['effects'][0]['movement']['direction']='TARGET';charge['description']='直线冲向选定敌人，自动适应目标高度；碰到障碍停止，抵达后伤害与眩晕。可在位移编辑器选择水平、三维目标或视线方向。';write('charge',charge)
quick=json.loads((skills/'taiji_field.json').read_text());quick.update(id='mirror_moon_engine:target_field',name='目标气场 · 快捷施法',groundCast='TARGET_FEET',description='选中目标后按技能，直接在目标脚下释放气场，不需要再次确认地面。编辑器可切回手动选点。');write('target_field',quick)
cone=dict(id='mirror_moon_engine:rear_fan',name='回身剑 · 背后扇形',category='范围示例',description='面向不变，攻击背后 100° 扇形；范围旋转 180° 与扇形开口独立调整。',targetMode='DIRECTION',shape='CONE',radius=5,angle=100,angleOffset=180,durationTicks=20,cooldownTicks=40,visual=dict(shape='CRESCENT',color='C7EEDF',accent='F4D99A',rotation=180,width=5,scale=1.2),motion=charge['motion'],effects=[dict(type='DAMAGE',amount=6,coefficient=.5,at=4)])
write('rear_fan',cone)
print('lightfoot asset:',asset_id,'; 15 lightfoot/mount definitions + targeting examples')
