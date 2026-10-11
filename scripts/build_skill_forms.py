"""Build the shipped, editable form catalog. No runtime generation or network fetches."""
import json, re
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'src/main/resources/data/mirror_moon_engine/rpg/skills/forms'
RIG = re.search(r'ID="([a-f0-9]{64})"',(ROOT/'src/main/java/com/ultimate_kevin/mirror_moon_engine/rpg/client/HumanoidRig.java').read_text()).group(1)
def fx(kind='DAMAGE', amount=12, **kw):
    return dict(type=kind, amount=amount, coefficient=0, canCrit=False, **kw)
def hit(kind, amount, source=0, **kw):
    return fx(kind, amount, trigger='ON_HIT', source=source, **kw)
# Every row defines a recognizable form, rather than a renamed numeric variant.
ROWS = [
 ('jade_crescent','破风斩','剑气','CRESCENT','挥剑送出一片宽阔月牙，沿前方飞行；命中迸出碎光。',dict(width=5,length=20,speed=20,trajectory='FORWARD'),[fx('PROJECTILE',18)]),
 ('cross_blades','十字剑气','剑气','CROSS_SLASH','两道交叉剑气飞向前方，形成醒目的十字切面。',dict(width=4,length=18,speed=18,rotation=45,trajectory='FORWARD'),[fx('PROJECTILE',20)]),
 ('triple_crescent','三叠浪','剑气','CRESCENT','同时扇出三片剑气，分别检测命中；扩散角可调。',dict(width=2,count=3,spread=18,length=18,trajectory='FORWARD'),[fx('PROJECTILE',9)]),
 ('arc_blade','挑月斩','剑气','CRESCENT','剑气沿抛物线越过地面，升起后落下。',dict(width=4,arcHeight=2.5,length=16,trajectory='ARC'),[fx('PROJECTILE',16)]),
 ('return_blade','回风刃','剑气','CRESCENT','穿透剑气飞出后折返；同一目标每片只命中一次。',dict(width=4,length=12,speed=18,lifeTicks=32,piercing=True,trajectory='RETURN'),[fx('PROJECTILE',15)]),
 ('sword_thrust','贯虹','剑术','THRUST','一束细长剑锋向前贯穿，适合狭窄通道。',dict(width=.8,length=24,speed=32,piercing=True,trajectory='FORWARD'),[fx('PROJECTILE',16)]),
 ('sword_rain','万剑落','剑术','SWORD_RAIN','在选定落点展开剑阵，三轮光剑从空中落下。',dict(count=8,width=6,lifeTicks=48),[fx(at=8,repeatFor=36,interval=12,visual='SWORD_RAIN')]),
 ('orbit_swords','御剑环','剑术','ORBIT','光剑围绕自身旋转，多次打击身边敌人。',dict(count=6,width=6,spin=120,lifeTicks=60),[fx(at=4,repeatFor=50,interval=10,visual='ORBIT')]),
 ('double_cut','双燕斩','剑术','CROSS_SLASH','先横斩再竖斩，两次切割拥有独立时机。',dict(width=5,lifeTicks=24),[fx(at=4,visual='CRESCENT'),fx(at=16,visual='CROSS_SLASH')]),
 ('sword_execution','落星剑','剑术','SWORD_RAIN','一柄巨型光剑落下，命中后形成扩散冲击波。',dict(count=1,width=4,scale=1.5,endScale=1.5,lifeTicks=30),[fx(at=14,visual='SWORD_RAIN'),hit('PARTICLE',0,visual='SHOCKWAVE',duration=16)]),
 ('thunder_strike','天雷引','雷电','LIGHTNING','一道分叉雷霆从天空击中锁定目标。',dict(width=2,length=8,lifeTicks=14,material='ARCANE'),[fx(at=6,visual='LIGHTNING')]),
 ('chain_lightning','连锁雷','雷电','CHAIN','命中目标后向周围敌人扩散一次电击。',dict(width=4,lifeTicks=18,material='ARCANE'),[fx(at=4,visual='LIGHTNING'),hit('DAMAGE',8,area=4,visual='CHAIN')]),
 ('thunder_beam','雷光贯','雷电','BEAM','一道持续电流打击前方直线上的敌人。',dict(width=1,length=20,lifeTicks=40,material='ARCANE'),[fx(at=2,repeatFor=30,interval=10,visual='BEAM')]),
 ('thunder_seal','雷印禁足','雷电','RUNE','雷印命中后使敌人短暂眩晕，并亮起符环。',dict(width=3,lifeTicks=30,material='ARCANE'),[fx(at=8,visual='LIGHTNING'),hit('STUN',0,duration=30),hit('PARTICLE',0,visual='RUNE',duration=24)]),
 ('thunder_storm','雷暴领域','雷电','LIGHTNING','落点范围内周期性落雷；先显示符环再劈下雷霆。',dict(count=5,width=8,lifeTicks=70,material='ARCANE'),[fx('PARTICLE',0,visual='RUNE',duration=70),fx(at=12,repeatFor=50,interval=10,visual='LIGHTNING')]),
 ('fire_orb','炎火弹','火焰','FIREBALL','火球飞向目标；触碰后爆出火花并造成伤害。',dict(width=1.2,length=24,speed=16,trajectory='SEEK',material='FIRE'),[fx('PROJECTILE',18)]),
 ('flame_wall','烈焰推波','火焰','FLAME_WAVE','一片宽阔火浪向前推进并穿透敌人。',dict(width=7,length=18,speed=12,piercing=True,trajectory='FORWARD',material='FIRE'),[fx('PROJECTILE',15),hit('DOT',3,duration=60,interval=20,key='burn')]),
 ('meteor_drop','陨火','火焰','METEOR','落点上方降下陨火，延迟爆炸；落点和伤害范围一致。',dict(width=7,arcHeight=8,lifeTicks=40,material='FIRE'),[fx('PARTICLE',0,visual='RUNE',duration=24),fx(at=24,visual='BURST')]),
 ('flame_bloom','焚莲','火焰','LOTUS','火莲在地面绽放，连续灼烧范围内的敌人。',dict(width=6,scale=.5,endScale=1.2,lifeTicks=60,material='FIRE'),[fx(at=8,repeatFor=48,interval=12,visual='FLAME_WAVE')]),
 ('fire_burst','炎爆','火焰','BURST','以目标为中心爆开火焰，并击退命中的敌人。',dict(width=5,lifeTicks=20,material='FIRE'),[fx(at=5,visual='BURST'),hit('KNOCKBACK',1.2)]),
 ('ice_lance','寒冰枪','寒冰','ICE_SPIKE','冰枪向前刺出，命中后附带减速。',dict(width=1,length=22,speed=24,trajectory='FORWARD',material='FROST'),[fx('PROJECTILE',14),hit('SLOW',.4,duration=60)]),
 ('frost_nova','霜环','寒冰','FROST_NOVA','冰霜冲击从自身扩散，伤害并减速身边的敌人。',dict(width=8,scale=.3,endScale=1.3,lifeTicks=26,material='FROST'),[fx(at=8,visual='FROST_NOVA'),hit('SLOW',.5,duration=40)]),
 ('ice_blade','碎冰斩','寒冰','CRESCENT','厚重冰刃向前飞行，命中后冰晶炸开。',dict(width=5,thickness=.7,length=18,trajectory='FORWARD',material='FROST'),[fx('PROJECTILE',16),hit('PARTICLE',0,visual='ICE_SPIKE',duration=18)]),
 ('ice_prison','冰牢','寒冰','ICE_SPIKE','冰柱从目标脚下升起，并短暂封住目标行动。',dict(count=8,width=4,endScale=1.2,lifeTicks=36,material='FROST'),[fx(at=8,visual='ICE_SPIKE'),hit('STUN',0,duration=40)]),
 ('blizzard','风雪域','寒冰','RING','寒霜领域持续打击，范围内敌人受到减速。',dict(width=8,count=8,spin=40,lifeTicks=80,material='FROST'),[fx(at=8,repeatFor=60,interval=15,visual='FROST_NOVA'),fx('SLOW',.3,at=8,duration=80)]),
 ('wind_tornado','龙卷','风','TORNADO','旋转气柱从地面升起，连续伤害范围内敌人。',dict(width=5,length=5,spin=240,lifeTicks=60),[fx(at=8,repeatFor=48,interval=12,visual='TORNADO')]),
 ('wind_vortex','回旋风','风','VORTEX','三层气刃围绕自身回旋，命中后击退敌人。',dict(width=7,spin=160,lifeTicks=40),[fx(at=6,repeatFor=24,interval=12,visual='VORTEX'),hit('KNOCKBACK',.6)]),
 ('wind_pulse','气震','风','SHOCKWAVE','一圈薄而明亮的气浪扩散，推开附近敌人。',dict(width=8,scale=.2,endScale=1.4,lifeTicks=24),[fx(at=8,visual='SHOCKWAVE'),hit('KNOCKBACK',1)]),
 ('wind_dart','风针','风','THRUST','快速而细小的风针飞向目标，适合制作远程连发。',dict(width=.5,length=28,speed=40,trajectory='SEEK'),[fx('PROJECTILE',9)]),
 ('wind_fan','千叶风','风','CRESCENT','五道窄风刃呈扇形飞出，覆盖前方区域。',dict(width=1.4,count=5,spread=14,length=16,speed=24,trajectory='FORWARD'),[fx('PROJECTILE',7)]),
 ('earth_spire','地刺','岩土','ROCK_SPIRE','尖锐岩柱从选定地面升起，延迟击伤敌人。',dict(width=5,count=5,endScale=1.6,lifeTicks=36),[fx(at=12,visual='ROCK_SPIRE')]),
 ('earth_quake','震地','岩土','SHOCKWAVE','三次地震冲击向外扩散，短暂击倒命中的目标。',dict(width=8,lifeTicks=55),[fx(at=6,repeatFor=36,interval=12,visual='SHOCKWAVE'),hit('KNOCKDOWN',0,duration=12,once=True)]),
 ('stone_guard','岩壁护身','岩土','DOME','岩土护罩在周围合拢，赋予自身护盾和减伤。',dict(width=4,lifeTicks=60),[fx('SHIELD',25,recipient='CASTER',duration=100),fx('RESISTANCE',.25,recipient='CASTER',duration=100)]),
 ('earth_seal','镇岳印','岩土','RUNE','地面符印亮起后爆开，并使敌人易伤。',dict(width=7,lifeTicks=40),[fx(at=16,visual='SHOCKWAVE'),hit('VULNERABILITY',.2,duration=80)]),
 ('rock_fall','碎星坠','岩土','METEOR','五枚光岩从空中坠落，产生范围冲击。',dict(width=8,count=5,arcHeight=7,lifeTicks=40),[fx(at=22,visual='ROCK_SPIRE')]),
 ('arcane_circle','星阵','领域','RUNE','旋转的多重符环铺在落点，周期性造成伤害。',dict(width=8,spin=30,lifeTicks=80,material='ARCANE'),[fx(at=8,repeatFor=64,interval=16,visual='RUNE')]),
 ('poison_pool','蚀心域','领域','RING','绿色气场在地面流动，给范围内敌人施加毒伤。',dict(width=7,lifeTicks=80),[fx('DOT',3,at=6,duration=100,interval=20,key='poison')]),
 ('lotus_field','清莲阵','领域','LOTUS','莲花领域连续治疗友方；可改为伤害、护盾或资源。',dict(width=7,lifeTicks=80),[fx('HEAL',8,at=6,repeatFor=64,interval=16,visual='LOTUS')]),
 ('void_gate','虚空门','领域','PORTAL','一座旋转光门在落点张开，持续伤害周边敌人。',dict(width=5,spin=70,lifeTicks=60,material='ARCANE'),[fx(at=12,repeatFor=40,interval=10,visual='PORTAL')]),
 ('binding_tether','缚灵丝','领域','TETHER','能量丝束缠住目标，封住技能并降低移动速度。',dict(width=3,count=4,lifeTicks=50,material='ARCANE'),[fx('SILENCE',0,duration=60),fx('SLOW',.5,duration=60)]),
 ('healing_wisps','回春萤','辅助','HEAL_WISP','流光萤火向上盘旋，立即治疗自身。',dict(width=3,count=6,lifeTicks=32),[fx('HEAL',20,recipient='CASTER',visual='HEAL_WISP')]),
 ('healing_lotus','莲心生','辅助','LOTUS','莲瓣逐层舒展，给予自身持续治疗。',dict(width=4,scale=.4,endScale=1.2,lifeTicks=50),[fx('HOT',4,recipient='CASTER',duration=100,interval=20)]),
 ('jade_dome','玉穹','辅助','DOME','半透明玉罩从地面升起，吸收伤害。',dict(width=3,lifeTicks=60),[fx('SHIELD',30,recipient='CASTER',duration=120)]),
 ('cleanse_aura','净心光','辅助','SHIELD','玉光沿身体流动，提供免控和少量减伤。',dict(width=3,lifeTicks=50),[fx('CONTROL_IMMUNITY',0,recipient='CASTER',duration=80),fx('RESISTANCE',.15,recipient='CASTER',duration=80)]),
 ('spirit_stream','灵泉','辅助','HEAL_WISP','流光汇入自身，恢复内力并提升移动速度。',dict(width=3,count=8,lifeTicks=40),[fx('RESOURCE',20,recipient='CASTER',key='mana'),fx('SPEED',.3,recipient='CASTER',duration=100)]),
 ('jade_dash','踏光','身法','TRAIL','沿面向冲刺六格，拖出逐渐消散的玉色残影。',dict(width=2,lifeTicks=22),[fx('DASH',6,recipient='CASTER')]),
 ('blink_gate','穿云','身法','PORTAL','光门张开后位移，短暂抵挡一次伤害。',dict(width=3,lifeTicks=24),[fx('DASH',8,recipient='CASTER',at=4),fx('INVULNERABLE',1,recipient='CASTER',at=4,duration=20)]),
 ('dash_cut','掠影斩','身法','CRESCENT','先冲向前方，再横斩附近敌人。',dict(width=5,lifeTicks=26),[fx('DASH',5,recipient='CASTER'),fx(at=6,visual='CRESCENT')]),
 ('retreat_guard','流风护步','身法','VORTEX','按角色面向位移，同时获得护盾；可自由改变距离。',dict(width=4,lifeTicks=30),[fx('SHIELD',15,recipient='CASTER',duration=60),fx('DASH',4,recipient='CASTER',at=2)]),
 ('swift_orbit','御风行','身法','ORBIT','玉环围绕自身旋转，赋予持续加速和免控。',dict(width=4,count=4,spin=140,lifeTicks=50),[fx('SPEED',.5,recipient='CASTER',duration=100),fx('CONTROL_IMMUNITY',0,recipient='CASTER',duration=40)]),
]
PALETTES={'剑气':('7FFFE0','FFF3C9','JADE'),'剑术':('ADE9FF','FFF4CF','JADE'),'雷电':('AD9DFF','E5FAFF','ARCANE'),'火焰':('FF702D','FFE8A1','FIRE'),'寒冰':('63CFFF','EFFAFF','FROST'),'风':('A0FFDF','EDFFF1','JADE'),'岩土':('D2AF69','FFF0B2','JADE'),'领域':('B197FF','EAD8FF','ARCANE'),'辅助':('65E8A9','EFFFF0','JADE'),'身法':('80EFDE','FFFFFF','JADE')}
GROUND={'sword_rain','sword_execution','thunder_storm','meteor_drop','flame_bloom','ice_prison','blizzard','wind_tornado','earth_spire','earth_seal','rock_fall','arcane_circle','poison_pool','lotus_field','void_gate'}
SELF={'orbit_swords','double_cut','frost_nova','wind_vortex','wind_pulse','earth_quake','stone_guard'}
ENEMY={'thunder_strike','chain_lightning','thunder_seal','fire_burst','binding_tether'}
SUPPORT={'stone_guard','healing_wisps','healing_lotus','jade_dome','cleanse_aura','spirit_stream','swift_orbit','retreat_guard'}
def build(row):
    key,name,cat,shape,description,params,effects=row
    color,accent,material=PALETTES[cat]
    style=dict(shape=shape,color=color,accent=accent,material=material,width=4,length=16,speed=20,scale=1,endScale=1,lifeTicks=30,trajectory='STATIC',sound='minecraft:entity.player.attack.sweep')
    style.update(params)
    target='GROUND' if key in GROUND else 'SELF' if key in SELF or cat=='辅助' or key in SUPPORT else 'ENEMY' if key in ENEMY or style['trajectory']=='SEEK' else 'DIRECTION'
    radius=style['width']/2
    if cat=='雷电': style['sound']='minecraft:entity.lightning_bolt.thunder'
    if cat=='辅助': style['sound']='minecraft:block.amethyst_block.chime'
    duration=max(style['lifeTicks'],max(e.get('at',0)+e.get('repeatFor',0)+1 for e in effects))
    for e in effects:
        if e['type']=='PROJECTILE': e.setdefault('visual',shape)
        if e['type']=='DASH': e['movement']=dict(mode='TRAVEL',timing='SPEED',speed=32,curve='LINEAR',ticks=5,arcHeight=0,matchAnimation=True)
    if key=='dash_cut': effects[1].update(trigger='ON_ARRIVE',source=0,at=0)
    skill=dict(id='mirror_moon_engine:forms/'+key,name=name,category=cat,description=description+' 可复制创作；表现参数与战斗数值分别编辑。',targetMode=target,shape='SPHERE' if target in {'GROUND','SELF','ENEMY'} else 'CONE',range=32,radius=radius,angle=110,maxTargets=12,durationTicks=duration,cooldownTicks=60,participatesInGcd=True,costs={'mana':5},allowMovement=True,visual=style,effects=effects,iconIndex=list(PALETTES).index(cat)%16)
    if cat not in {'辅助','领域'}:skill['motion']=dict(asset=RIG,animation='animation.mirror.sword',speed=1.3,upperBodyOnly=True)
    return skill
OUT.mkdir(parents=True,exist_ok=True)
skills=[build(r) for r in ROWS]
# Three learning recipes use the exact same modules and triggers that the editor exposes.
s=json.loads(json.dumps(skills[0]));s.update(id='mirror_moon_engine:forms/slash_thunder_heal',name='剑气 · 落雷 · 回春',category='组合示例',description='起手挥剑 → 剑气真实命中 → 命中者落雷 → 自身回血。未命中不触发后续；点击每个事件可改触发来源、延迟和数值。')
light=dict(shape='LIGHTNING',color='B3A3FF',accent='FFFFFF',material='ARCANE',width=2,length=8,lifeTicks=14,sound='minecraft:entity.lightning_bolt.thunder')
s['effects'] += [hit('DAMAGE',10,at=2,visual='LIGHTNING',style=light),hit('HEAL',8,recipient='CASTER',at=3,visual='HEAL_WISP',style=dict(shape='HEAL_WISP',color='65E8A9',accent='FFFFFF',width=3,lifeTicks=22))];skills.append(s)
s=json.loads(json.dumps(skills[20]));s.update(id='mirror_moon_engine:forms/ice_shatter',name='冰枪 · 冻结 · 碎裂',category='组合示例',description='冰枪命中 → 短暂冻结 → 延迟碎裂造成周围伤害。可把冻结改成其他状态。');s['effects'] += [hit('STUN',0,duration=25),hit('DAMAGE',10,at=20,area=3,visual='FROST_NOVA')];skills.append(s)
s=json.loads(json.dumps(skills[45]));s.update(id='mirror_moon_engine:forms/dash_flame_guard',name='冲刺 · 火环 · 护盾',category='组合示例',description='向前位移 → 落脚火环 → 自身护盾。时间轴事件可以与命中事件混合编排。',shape='SPHERE',targetMode='SELF',radius=3,durationTicks=40);s['effects'] += [fx(at=6,visual='FLAME_WAVE',style=dict(shape='FLAME_WAVE',color='FF702D',accent='FFE8A1',material='FIRE',width=6,lifeTicks=20)),fx('SHIELD',15,recipient='CASTER',at=8,duration=80)];skills.append(s)
for s in skills:
 if s['id'].endswith('/dash_flame_guard'):
  for effect in s['effects'][1:]:effect.update(trigger='ON_ARRIVE',source=0,at=0)
 (OUT/(s['id'].split('/')[-1]+'.json')).write_text(json.dumps(s,ensure_ascii=False,indent=2)+'\n')
manifest=ROOT/'src/main/resources/assets/mirror_moon_engine/workshop/forms.json';manifest.write_text(json.dumps([s['id'].split(':')[1] for s in skills],indent=2)+'\n')
assert len(ROWS)==50
print(f'Built {len(ROWS)} forms and {len(skills)-len(ROWS)} combination recipes')
