"""100 editable authoring recipes, with independent server acceptance expectations.

Recipes ship as local workshop documents, never occupy the server's library until
published. All behavior is described by the same fields exposed by the editor.
"""
import copy
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
FORMS = RES / 'data/mirror_moon_engine/rpg/skills/forms'
OUT = RES / 'assets/mirror_moon_engine/workshop/recipes'
CASES = []

def form(key):
    return json.loads((FORMS / (key + '.json')).read_text())

def fx(kind='DAMAGE', amount=10, **values):
    return dict(type=kind, amount=amount, coefficient=0, fixedCoefficient=0, canCrit=False, **values)

def hit(kind='DAMAGE', amount=5, source=0, **values):
    return fx(kind, amount, trigger='ON_HIT', source=source, **values)

def query(policy, radius=8, **values):
    return dict(policy=policy, shape='SPHERE', range=24, radius=radius, maxTargets=6, **values)

def cond(**values):
    return values

def style(key, **values):
    result = copy.deepcopy(form(key)['visual'])
    result.update(values)
    return result

def add(name, category, request, effects=None, expected=None, template='jade_crescent', **values):
    n = len(CASES) + 1
    s = form(template)
    s.update(id=f'mirror_moon_engine:recipes/r{n:03d}', name=name,
             category=category, description=request,
             targetMode='ENEMY', shape='SINGLE', range=24, radius=3,
             durationTicks=100, cooldownTicks=60, participatesInGcd=False,
             maxTargets=6, costs={}, allowMovement=True,
             effects=copy.deepcopy(effects if effects is not None else [fx()]))
    s.update(values)
    check = {'targetHealth': 90}
    if expected is not None:
        check = expected
    CASES.append(dict(number=n, name=name, request=request, skill=s,
                      expected=check, wait=90))
    return CASES[-1]

# 01–10: independently editable recipient queries.
add('只打选中者', '配方 · 目标', '攻击锁定的敌人，旁边的人不受伤。')
add('自身近圈', '配方 · 目标', '以自己为中心攻击四格以内敌人。',
    [fx(selection=query('CENTER_CASTER', 4.2))], {'targetHealth':90,'sideHealth':100,'farHealth':100}, targetMode='SELF')
add('落点扩散', '配方 · 目标', '以命中者为中心同时伤害三格内敌人。',
    [fx(selection=query('CENTER_HIT',3.2))], {'targetHealth':90,'sideHealth':90,'farHealth':100})
add('前方窄扇', '配方 · 目标', '只攻击前方窄扇形，身后的敌人不受伤。',
    [fx(selection=dict(policy='CENTER_CASTER',shape='CONE',radius=6,range=24,angle=40,maxTargets=6))],
    {'targetHealth':90,'sideHealth':100,'behindHealth':100}, targetMode='DIRECTION')['behind']=True
add('前方直线', '配方 · 目标', '沿面向攻击一条八格长的窄线，侧面不受伤。',
    [fx(selection=dict(policy='CENTER_CASTER',shape='LINE',radius=.6,range=8,angle=90,maxTargets=6))],
    {'targetHealth':90,'sideHealth':100,'farHealth':90}, targetMode='DIRECTION')
add('自动选敌', '配方 · 目标', '不用锁定，攻击范围内最近的敌人。',
    [fx(selection=query('NEAREST_ENEMY'))], {'targetHealth':90,'sideHealth':100,'farHealth':100}, targetMode='SELF')
add('跳过主目标', '配方 · 目标', '打中主目标后，只炸它附近的其他敌人。',
    [fx(),hit(selection=query('CENTER_HIT',3.2,excludePrimary=True))],
    {'targetHealth':90,'sideHealth':95,'farHealth':100})
add('只挑一个', '配方 · 目标', '范围里有多个敌人，也只伤害距离中心最近的一个。',
    [fx(selection=dict(policy='CENTER_HIT',shape='SINGLE',range=24,radius=8,maxTargets=6))],
    {'targetHealth':90,'sideHealth':100,'farHealth':100})
add('圈内最多两人', '配方 · 目标', '范围攻击最多两名敌人，按距离排序。',
    [fx(selection=dict(policy='CENTER_HIT',shape='SPHERE',range=24,radius=8,maxTargets=2))],
    {'targetHealth':90,'sideHealth':90,'farHealth':100})
add('隔墙查询', '配方 · 目标', '自动查找时不能攻击石墙后的人。',
    [fx(selection=query('NEAREST_ENEMY',4.5))], {'targetHealth':100}, targetMode='SELF')['wall']=True

# 11–20: trajectories, collision, delays and pulse timing.
add('飞到才伤害', '配方 · 轨迹', '剑气有飞行时间，真实碰到敌人才造成伤害。',
    [fx('PROJECTILE',10,visual='CRESCENT')], targetMode='DIRECTION',
    visual=style('jade_crescent',speed=8,width=1,length=10,lifeTicks=40))['earlyTargetHealth']=100
add('高速细针', '配方 · 轨迹', '一格宽的高速细针不能漏过路径上的目标。',
    [fx('PROJECTILE',10,visual='THRUST')], template='wind_dart',targetMode='DIRECTION',
    visual=style('wind_dart',speed=64,width=.3,length=12,lifeTicks=20,trajectory='FORWARD'))
add('穿过两人', '配方 · 轨迹', '穿透剑气能继续击中前后两人，每人每片只受伤一次。',
    [fx('PROJECTILE',10,visual='CRESCENT')], {'targetHealth':90,'farHealth':90}, targetMode='DIRECTION',
    visual=style('jade_crescent',piercing=True,width=1,length=12,lifeTicks=30))
add('首次接触停下', '配方 · 轨迹', '不穿透的火球在第一个敌人处停下。',
    [fx('PROJECTILE',10,visual='FIREBALL')], {'targetHealth':90,'farHealth':100},template='fire_orb',targetMode='DIRECTION',
    visual=style('fire_orb',width=1,length=12,lifeTicks=30,trajectory='FORWARD'))
add('三道散射', '配方 · 轨迹', '扇出三道细剑气，中央一片命中正前方。',
    [fx('PROJECTILE',10,visual='CRESCENT')],targetMode='DIRECTION',
    visual=style('triple_crescent',width=.25,count=3,spread=50,length=10,lifeTicks=30))
add('飞行中长大', '配方 · 轨迹', '剑气飞行中逐渐变宽，碰撞也随大小变化。',
    [fx('PROJECTILE',10,visual='CRESCENT')],{'targetHealth':90,'sideHealth':90},targetMode='DIRECTION',
    visual=style('jade_crescent',scale=.2,endScale=12,width=1,piercing=True,length=10,speed=8,lifeTicks=20))
add('碰墙停下', '配方 · 轨迹', '飞行物碰到石墙后停下，不能伤害墙后敌人。',
    [fx('PROJECTILE',10,visual='CRESCENT')],{'targetHealth':100},targetMode='DIRECTION',
    visual=style('jade_crescent',width=.4,length=12,lifeTicks=30))['wall']=True
add('三次斩击', '配方 · 轨迹', '每隔半秒斩一次，共斩三次，每次七点伤害。',
    [fx(amount=7,at=2,repeatFor=30,interval=10)], {'targetHealth':79},template='double_cut')
add('读条后落雷', '配方 · 轨迹', '先读条一秒，结束后才落雷造成伤害。',
    [fx(at=0,visual='LIGHTNING')],template='thunder_strike',castMode='CAST',castTicks=20)['earlyTargetHealth']=100
add('结束后爆炸', '配方 · 轨迹', '时间轴结束后等半秒再爆炸。',
    [fx(trigger='ON_END',at=10,visual='BURST')],template='fire_burst',durationTicks=30)['earlyTargetHealth']=100

# 21–30: hit graph, event scope and critical reactions.
add('斩中接落雷', '配方 · 连锁', '斩击命中后等一小段时间，再劈落雷。',
    [fx(),hit(at=4,visual='LIGHTNING',style=style('thunder_strike'))],{'targetHealth':85})
add('斩中给自己回血', '配方 · 连锁', '命中敌人后给施法者回复六点生命。',
    [fx(),hit('HEAL',6,recipient='CASTER',visual='HEAL_WISP',style=style('healing_wisps'))],{'targetHealth':90,'casterHealth':16})
add('失手不回血', '配方 · 连锁', '飞行物没有命中，就不能触发回血。',
    [fx('PROJECTILE',10,visual='CRESCENT'),hit('HEAL',6,recipient='CASTER')],{'targetHealth':100,'casterHealth':10},targetMode='DIRECTION',
    visual=style('jade_crescent',width=.2,length=2,lifeTicks=15))
add('命中后连响三次', '配方 · 连锁', '首次命中后每隔六帧爆两点伤害，共三次。',
    [fx(),hit(amount=2,at=2,repeatFor=18,interval=6)],{'targetHealth':84})
add('雷接冰裂', '配方 · 连锁', '第一下接落雷，落雷命中再接冰裂。',
    [fx(),hit(amount=5,at=3,visual='LIGHTNING',style=style('thunder_strike')),
     hit(amount=3,source=1,at=3,visual='FROST_NOVA',style=style('frost_nova'))],{'targetHealth':82})
add('任意斩中可回血', '配方 · 连锁', '两次斩击各命中一次，任意前置命中都可回复两点生命。',
    [fx(at=0),fx(amount=6,at=12),hit('HEAL',2,source=-1,recipient='CASTER')],{'targetHealth':84,'casterHealth':14})
add('连击只奖励一次', '配方 · 连锁', '连续三下都命中，整招仍然只奖励一次回血。',
    [fx(at=2,repeatFor=30,interval=10),hit('HEAL',3,recipient='CASTER',once=True)],{'targetHealth':70,'casterHealth':13})
add('会心时才回血', '配方 · 连锁', '只有会心伤害才能触发自身回血。',
    [dict(fx(),canCrit=True),fx('HEAL',3,trigger='ON_CRIT',source=0,recipient='CASTER')],{'targetHealth':82.5,'casterHealth':13})['critical']=True
add('普通命中不触发会心链', '配方 · 连锁', '普通命中不会触发会心后的治疗事件。',
    [fx(),fx('HEAL',3,trigger='ON_CRIT',source=0,recipient='CASTER')],{'targetHealth':90,'casterHealth':10})
add('打完再回战意', '配方 · 连锁', '命中后恢复一点战意，整招结束后再恢复一点。',
    [fx(),hit('RESOURCE',1,recipient='CASTER',key='energy'),fx('RESOURCE',1,recipient='CASTER',key='energy',trigger='ON_END')],{'targetHealth':90,'energy':4},durationTicks=30)

# 31–40: persistent state mechanics, with observable probes.
for name,kind,value in [('眩晕封招','STUN',0),('击倒封招','KNOCKDOWN',0),('缴械封招','DISARM',0)]:
    add(name,'配方 · 状态',f'命中后施加{ name[:2] }，目标不能普通攻击。',
        [fx(),hit(kind,value,duration=200,key='case_control')],{'targetHealth':90,'blocksAttack':True})
add('灼烧四跳', '配方 · 状态', '先打一击，再附加每半秒两点、四跳的灼烧。',
    [fx(),hit('DOT',2,duration=40,interval=10,key='case_burn')],{'targetHealth':82},template='fire_orb')
add('持续回春', '配方 · 状态', '自身每半秒回复两点生命，一共四跳。',
    [fx('HOT',2,recipient='CASTER',duration=40,interval=10,key='case_hot')],{'targetHealth':100,'casterHealth':18},template='healing_lotus',targetMode='SELF')
add('护盾吸收', '配方 · 状态', '给目标一层十二点护盾，测试伤害先由护盾吸收。',
    [fx('SHIELD',12,duration=200)],{'targetHealth':100,'mitigateTarget':8},template='jade_dome')
add('减伤四成', '配方 · 状态', '给目标四成减伤，二十点测试伤害剩十二点。',
    [fx('RESISTANCE',.4,duration=200)],{'targetHealth':100,'mitigateTarget':12},template='stone_guard')
add('易伤放大后续', '配方 · 状态', '先给敌人四分之一易伤，再打十点基础伤害。',
    [fx('VULNERABILITY',.25,duration=200),fx(at=4)],{'targetHealth':87.5},template='earth_seal')
add('减少治疗', '配方 · 状态', '施加一半减疗，十点治疗只剩五点。',
    [fx('HEALING_REDUCTION',.5,duration=200)],{'targetHealth':100,'reduceHealingTarget':5})
add('免控挡住眩晕', '配方 · 状态', '给目标免控，再施加眩晕，控制应该被挡住。',
    [fx('CONTROL_IMMUNITY',0,duration=200),fx('STUN',0,at=3,duration=200)],{'targetHealth':100,'blocksAttack':False},template='cleanse_aura')

# 41–50: AND predicates and mutually exclusive choices.
add('残血才自疗', '配方 · 条件', '施法者生命低于六成才回复六点。',
    [fx('HEAL',6,recipient='CASTER',condition=cond(subject='CASTER',healthMax=.6))],{'targetHealth':100,'casterHealth':16},targetMode='SELF',template='healing_wisps')
add('满血分支不误触', '配方 · 条件', '施法者至少六成生命才造成伤害；残血时不执行。',
    [fx(condition=cond(subject='CASTER',healthMin=.6))],{'targetHealth':100})
add('先命中的分支保持', '配方 · 条件', '残血选强治疗，治疗把生命升高后仍不能接着触发同组高血分支。',
    [fx('HEAL',8,recipient='CASTER',condition=cond(subject='CASTER',healthMax=.6,branch='health_choice')),
     fx('HEAL',1,recipient='CASTER',condition=cond(subject='CASTER',healthMin=.6,branch='health_choice'))],{'targetHealth':100,'casterHealth':18},targetMode='SELF')
add('命中者残血爆发', '配方 · 条件', '先打一击，只有命中者低于七成生命时才接额外伤害。',
    [fx(),hit(amount=8,condition=cond(subject='HIT_TARGET',healthMax=.7))],{'targetHealth':42})['targetInitialHealth']=60
add('距离四格内', '配方 · 条件', '目标距离施法者不超过四格才执行。',
    [fx(condition=cond(distanceMax=4))],{'targetHealth':90})
add('距离至少六格', '配方 · 条件', '目标距离不足六格就不执行。',
    [fx(condition=cond(distanceMin=6))],{'targetHealth':100})
add('零概率不会执行', '配方 · 条件', '将触发几率设为零，后续命中事件也不能执行。',
    [fx(condition=cond(chance=0)),hit('HEAL',5,recipient='CASTER')],{'targetHealth':100,'casterHealth':10})
add('战意达到门槛', '配方 · 条件', '施法者至少两点战意才造成伤害。',
    [fx(condition=cond(subject='CASTER',resource='energy',resourceMin=2))],{'targetHealth':90})
add('战意不足跳过', '配方 · 条件', '施法者至少三点战意才造成伤害；资源不足就跳过。',
    [fx(condition=cond(subject='CASTER',resource='energy',resourceMin=3))],{'targetHealth':100})
add('标签限定技能', '配方 · 条件', '只有带 arena_mark 标签的敌人才受伤。',
    [fx(condition=cond(entityTag='arena_mark'))],{'targetHealth':90})['initialTargetTags']=['arena_mark']

# 51–60: allies and support, independently queried from parent selection.
add('锁定治疗', '配方 · 支援', '治疗选中的队友六点生命。',
    [fx('HEAL',6,visual='HEAL_WISP')],{'targetHealth':100,'weakHealth':10},template='healing_wisps',targetMode='ALLY')
add('自动急救', '配方 · 支援', '不用锁定，治疗范围内生命比例最低的队友六点。',
    [fx('HEAL',6,selection=query('LOWEST_HEALTH_ALLY'))],{'targetHealth':100,'weakHealth':10,'allyHealth':16,'casterHealth':10},targetMode='SELF',template='healing_wisps')
add('最近队友', '配方 · 支援', '治疗最近队友，距离相同按实体顺序稳定选择。',
    [fx('HEAL',3,selection=query('NEAREST_ALLY'))],{'targetHealth':100,'allyHealth':19,'weakHealth':4},targetMode='SELF',template='healing_lotus')
add('群体治疗', '配方 · 支援', '自身三格内友方一起回复三点生命。',
    [fx('HEAL',3,selection=query('CENTER_CASTER',3))],{'targetHealth':100,'casterHealth':13,'allyHealth':19,'weakHealth':7},targetMode='SELF',template='lotus_field')
add('只救残血队友', '配方 · 支援', '查询身边友方，但只治疗生命比例不到三成的对象。',
    [fx('HEAL',5,selection=query('CENTER_CASTER',3),condition=cond(healthMax=.3))],{'targetHealth':100,'casterHealth':10,'allyHealth':16,'weakHealth':9},targetMode='SELF',template='healing_wisps')
add('攻击同时援助', '配方 · 支援', '攻击敌人，同时治疗最低生命的队友。',
    [fx(),fx('HEAL',4,at=2,selection=query('LOWEST_HEALTH_ALLY'))],{'targetHealth':90,'weakHealth':8})
add('击中后援助', '配方 · 支援', '真实命中敌人后才治疗最低生命队友。',
    [fx(),hit('HEAL',4,selection=query('LOWEST_HEALTH_ALLY'))],{'targetHealth':90,'weakHealth':8})
add('命中群疗', '配方 · 支援', '命中后以自己为中心回复身边友方两点生命。',
    [fx(),hit('HEAL',2,selection=query('CENTER_CASTER',3))],{'targetHealth':90,'casterHealth':12,'allyHealth':18,'weakHealth':6})
add('回春配护盾', '配方 · 支援', '自身先立即治疗，再套上一层护盾。',
    [fx('HEAL',4,recipient='CASTER'),fx('SHIELD',9,recipient='CASTER',duration=200)],{'targetHealth':100,'casterHealth':14,'mitigateCaster':11},targetMode='SELF',template='jade_dome')
add('持续群疗', '配方 · 支援', '身边友方每半秒回复一点，共三次。',
    [fx('HEAL',1,at=2,repeatFor=30,interval=10,selection=query('CENTER_CASTER',3))],{'targetHealth':100,'casterHealth':13,'allyHealth':19,'weakHealth':7},targetMode='SELF',template='lotus_field')

# 61–70: movement, defensive mechanics and control removal.
add('踏光位移', '配方 · 身法', '按面向向前移动两格。',
    [fx('DASH',2,recipient='CASTER')],{'targetHealth':100,'casterMoveMin':1.7},targetMode='DIRECTION',template='jade_dash')
add('锁定接近', '配方 · 身法', '向锁定敌人靠近，保留一段距离。',
    [fx('DASH',8,recipient='CASTER')],{'targetHealth':100,'casterMoveMin':2.5,'casterMoveMax':3},template='dash_cut')
add('位移接斩击', '配方 · 身法', '先靠近目标，之后再造成伤害。',
    [fx('DASH',2,recipient='CASTER'),fx(trigger='ON_ARRIVE',source=0,at=0)],{'targetHealth':90,'casterMoveMin':1.7},template='dash_cut')
add('位移碰墙停止', '配方 · 身法', '向前位移遇到石墙就停止。',
    [fx('DASH',8,recipient='CASTER')],{'targetHealth':100,'casterMoveMax':1.4},targetMode='DIRECTION',template='jade_dash')['wall']=True
add('位移加护盾', '配方 · 身法', '先位移两格，落脚时给自己八点护盾。',
    [fx('DASH',2,recipient='CASTER'),fx('SHIELD',8,recipient='CASTER',trigger='ON_ARRIVE',source=0,at=0,duration=200)],{'targetHealth':100,'casterMoveMin':1.7,'mitigateCaster':12},targetMode='DIRECTION',template='blink_gate')
add('一次免伤', '配方 · 身法', '给目标一次免伤，第一次测试伤害为零，第二次正常。',
    [fx('INVULNERABLE',1,duration=200)],{'targetHealth':100,'mitigateTarget':0,'secondMitigateTarget':20},template='cleanse_aura')
add('持续免伤', '配方 · 身法', '按持续时间免伤，连续测试两次伤害都为零。',
    [fx('INVULNERABLE',0,duration=200)],{'targetHealth':100,'mitigateTarget':0,'secondMitigateTarget':0},template='cleanse_aura')
add('解除已命名控制', '配方 · 身法', '给目标命名眩晕，再按关联标识移除，恢复攻击。',
    [fx('STUN',0,key='case_stun',duration=200),fx('REMOVE_BUFF',0,key='case_stun',at=3)],{'targetHealth':100,'blocksAttack':False})
add('打断目标读条', '配方 · 身法', '用打断模块停止敌人正在进行的可中断读条。',
    [fx('INTERRUPT',0)],{'targetHealth':100,'interruptStopped':True},template='thunder_seal')['targetCasting']=True
add('伤害击退组合', '配方 · 身法', '造成伤害后击退目标，击退力度可单独调整。',
    [fx(),hit('KNOCKBACK',.8)],{'targetHealth':90,'targetMoveMin':.2},template='wind_pulse')

# 71–80: transient state, tags, resources, multiple simultaneous conditions.
add('创建前置状态', '配方 · 连招', '给自己状态，后面的伤害需要这个状态。',
    [fx('BUFF',1,recipient='CASTER',key='case_ready',duration=200),fx(at=4,condition=cond(subject='CASTER',requiresBuff='case_ready'))])
add('没有状态不能接招', '配方 · 连招', '没有 case_ready 状态就不能触发伤害。',
    [fx(condition=cond(subject='CASTER',requiresBuff='case_ready'))],{'targetHealth':100})
add('有禁用状态就跳过', '配方 · 连招', '先赋予封印状态，之后的伤害在封印期间不能执行。',
    [fx('BUFF',1,recipient='CASTER',key='case_seal',duration=200),fx(at=4,condition=cond(subject='CASTER',forbidsBuff='case_seal'))],{'targetHealth':100})
add('移除状态再判断', '配方 · 连招', '创建状态、移除，再检查需要它的伤害，不能继续触发。',
    [fx('BUFF',1,recipient='CASTER',key='case_ready',duration=200),fx('REMOVE_BUFF',0,recipient='CASTER',key='case_ready',at=3),fx(at=6,condition=cond(subject='CASTER',requiresBuff='case_ready'))],{'targetHealth':100})
add('命中增加战意', '配方 · 连招', '命中敌人后增加一点战意。',
    [fx(),hit('RESOURCE',1,recipient='CASTER',key='energy')],{'targetHealth':90,'energy':3})
add('消耗事件资源', '配方 · 连招', '时间轴里减少一点战意，再攻击敌人。',
    [fx('RESOURCE',-1,recipient='CASTER',key='energy'),fx(at=3)],{'targetHealth':90,'energy':1})
add('资源上限约束', '配方 · 连招', '一次增加一百点战意，但不能超过服务器上限。',
    [fx('RESOURCE',100,recipient='CASTER',key='energy')],{'targetHealth':100,'energy':5},targetMode='SELF')
add('资源不低于零', '配方 · 连招', '一次减少一百点战意，不能扣成负数。',
    [fx('RESOURCE',-100,recipient='CASTER',key='energy')],{'targetHealth':100,'energy':0},targetMode='SELF')
add('命中标记接追击', '配方 · 连招', '命中后添加实体标签，追击要求该标签存在。',
    [fx(),hit('COMMAND',0,command='tag {target} add case_mark'),hit(amount=4,at=3,condition=cond(entityTag='case_mark'))],{'targetHealth':86,'targetTags':['case_mark']})
add('门槛同时满足', '配方 · 连招', '状态、战意、生命和距离四项同时满足才造成伤害。',
    [fx('BUFF',1,recipient='CASTER',key='case_ready',duration=200),fx(at=4,condition=cond(subject='CASTER',requiresBuff='case_ready',resource='energy',resourceMin=2,healthMax=.6,distanceMax=5))])

# 81–90: editable shader/mesh composition and per-event player clips.
for key,title in [('jade_crescent','流光玉剑'),('fire_orb','流焰火球'),('ice_blade','冰晶月刃'),('thunder_strike','灵光落雷')]:
    add(title,'配方 · 表现',f'用{title}的材质与形态打击目标，表现和伤害分别编辑。',
        [fx(visual=form(key)['visual']['shape'],style=style(key))],template=key)
add('RGB 流光斩', '配方 · 表现', '月牙材质使用连续变化的 RGB 流光，仍有独立伤害数值。',
    [fx(visual='CRESCENT',style=style('jade_crescent',material='RAINBOW'))])
add('旋转符印', '配方 · 表现', '符印持续旋转，可修改自转速度而不改伤害。',
    [fx(visual='RUNE',style=style('arcane_circle',spin=120))],template='arcane_circle')
add('扩大霜环', '配方 · 表现', '霜环从小逐渐放大，玩家能修改起止缩放。',
    [fx(visual='FROST_NOVA',style=style('frost_nova',scale=.2,endScale=2))],template='frost_nova')
add('挥剑后施法动作', '配方 · 表现', '起手用挥剑动作，后续落雷事件切换为施法动作。',
    [fx(),hit(at=4,visual='LIGHTNING',style=style('thunder_strike'),motion=form('thunder_strike')['motion'])],{'targetHealth':85})
add('治疗切换自身动作', '配方 · 表现', '先攻击，再播放自身治疗动作并回复生命。',
    [fx(),hit('HEAL',4,recipient='CASTER',motion=form('healing_wisps')['motion'],visual='HEAL_WISP',style=style('healing_wisps'))],{'targetHealth':90,'casterHealth':14})
add('命中者受击动作', '配方 · 表现', '命中后为受影响者播放绑定动作，施法者保持自己的动作。',
    [fx(),hit('ANIMATION',0,motion=form('retreat_guard')['motion'],animateRecipient=True)],{'targetHealth':90})

# 91–100: content binding, commands and complex authoring recipes.
actor=form('jade_crescent')['motion']
add('独立模型事件', '配方 · 扩展', '为特效事件单独绑定已导入模型、动画和大小。',
    [fx(),hit('PARTICLE',0,duration=30,style=style('jade_crescent',asset=actor['asset'],animation=actor['animation'],scale=.7,endScale=1.5))])
add('播放动作事件', '配方 · 扩展', '动作事件驱动人物骨骼，后续命中盒随绑定骨骼移动。',
    [fx('ANIMATION',0,recipient='CASTER',motion=form('sword_thrust')['motion']),fx(at=6,selection=dict(policy='CENTER_CASTER',shape='BONE',range=24,radius=8,maxTargets=6),boneMotion=form('sword_thrust')['motion'],hitbox=dict(bone='body',x=0,y=1,z=2,width=10,height=6,depth=12))])
add('命中执行指令', '配方 · 扩展', '命中后用服务器指令给实际命中者添加标记。',
    [fx(),hit('COMMAND',0,command='tag {target} add case_command')],{'targetHealth':90,'targetTags':['case_command']})
add('标记施法者', '配方 · 扩展', '命中后指令能够引用施法者 UUID，给自己添加标记。',
    [fx(),hit('COMMAND',0,recipient='CASTER',command='tag {caster} add case_caster')],{'targetHealth':90,'casterTags':['case_caster']})
add('声光与伤害分开', '配方 · 扩展', '先播放蓄力声音和符印，再打出可单独调整的伤害。',
    [fx('SOUND',0,at=0),fx('PARTICLE',0,at=0,duration=15,visual='RUNE',style=style('arcane_circle')),fx(at=16)])
add('独立延迟和配色', '配方 · 扩展', '两段打击分别设置延迟、形态和材质。',
    [fx(amount=4,visual='CRESCENT',style=style('jade_crescent')),fx(amount=6,at=12,visual='LIGHTNING',style=style('thunder_strike'))])
add('剑气雷火回春', '配方 · 扩展', '剑气命中接雷、雷命中接火，再为自己回血，所有事件都能独立修改。',
    [fx('PROJECTILE',7,visual='CRESCENT'),hit(amount=5,at=2,visual='LIGHTNING',style=style('thunder_strike')),
     hit(amount=3,source=1,at=2,visual='BURST',style=style('fire_burst')),
     hit('HEAL',4,source=2,recipient='CASTER',motion=form('healing_wisps')['motion'],style=style('healing_wisps'))],
    {'targetHealth':85,'casterHealth':14},targetMode='DIRECTION',visual=style('jade_crescent',width=1,length=10,lifeTicks=30))
add('冰裂只波及旁人', '配方 · 扩展', '主目标中冰枪后冻结，再碎裂攻击附近其他敌人。',
    [fx('PROJECTILE',8,visual='ICE_SPIKE'),hit('STUN',0,duration=200),hit(amount=5,at=10,selection=query('CENTER_HIT',3.2,excludePrimary=True),visual='FROST_NOVA',style=style('frost_nova'))],
    {'targetHealth':92,'sideHealth':95,'blocksAttack':True},targetMode='DIRECTION',template='ice_lance',visual=style('ice_lance',width=1,length=10,lifeTicks=30))
add('进攻和急救分支', '配方 · 扩展', '低血量施法者选择自疗，高血量才攻击；两个分支不能先后都触发。',
    [fx('HEAL',6,recipient='CASTER',condition=cond(subject='CASTER',healthMax=.6,branch='stance')),
     fx(condition=cond(subject='CASTER',healthMin=.6,branch='stance'))],{'targetHealth':100,'casterHealth':16})
add('一招三种中心', '配方 · 扩展', '一招中分别攻击锁定敌人、援助最低生命队友、恢复自己的战意。',
    [fx(selection=query('LOCKED')),fx('HEAL',4,at=4,selection=query('LOWEST_HEALTH_ALLY'),motion=form('healing_wisps')['motion']),
     fx('RESOURCE',1,at=6,recipient='CASTER',key='energy')],{'targetHealth':90,'weakHealth':8,'energy':3},targetMode='SELF')

assert len(CASES)==100, len(CASES)
OUT.mkdir(parents=True,exist_ok=True)
for case in CASES:
    (OUT / f"r{case['number']:03d}.json").write_text(json.dumps(case['skill'],ensure_ascii=False,indent=2)+'\n')
manifest=RES/'assets/mirror_moon_engine/workshop/recipes.json'
manifest.write_text(json.dumps([f"r{c['number']:03d}" for c in CASES],indent=2)+'\n')
evidence=ROOT/'examples/acceptance'
evidence.mkdir(parents=True,exist_ok=True)
meta=[{k:v for k,v in c.items() if k!='skill'} for c in CASES]
(evidence/'cases.json').write_text(json.dumps(meta,ensure_ascii=False,indent=2)+'\n')
print(f'Built {len(CASES)} editable authoring recipes and acceptance cases')
