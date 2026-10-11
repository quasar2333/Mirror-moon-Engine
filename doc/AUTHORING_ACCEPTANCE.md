# 100 条技能创作验收需求

每条需求都有游戏内可打开、复制和修改的配方，路径为 `assets/mirror_moon_engine/workshop/recipes/rNNN.json`。这些配方没有专用运行时分支；它们使用目标查询、条件、事件、模型和动作字段。

实际 Forge 服务器验收直接读取这些文档，在真实实体上检查伤害、治疗、资源、状态、命中、遮挡、位移和指令。视觉与动作资源的合法性另做文档 / 便携包检查；画面质量仍需实机审阅。通过这 100 个需求代表这组配方有验证依据，不代表任意技能均可表达。

上手：F7 → 搜索需求关键词或选择「配方」分类 → 复制 → 修改 → 保存 → 管理员发布 → 试放。「从库组合」也可直接添加配方。

| 编号 | 需求 | 编辑入口 / 配方 |
| --- | --- | --- |
| 001 | 攻击锁定的敌人，旁边的人不受伤。 | [只打选中者](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r001.json) |
| 002 | 以自己为中心攻击四格以内敌人。 | [自身近圈](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r002.json) |
| 003 | 以命中者为中心同时伤害三格内敌人。 | [落点扩散](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r003.json) |
| 004 | 只攻击前方窄扇形，身后的敌人不受伤。 | [前方窄扇](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r004.json) |
| 005 | 沿面向攻击一条八格长的窄线，侧面不受伤。 | [前方直线](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r005.json) |
| 006 | 不用锁定，攻击范围内最近的敌人。 | [自动选敌](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r006.json) |
| 007 | 打中主目标后，只炸它附近的其他敌人。 | [跳过主目标](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r007.json) |
| 008 | 范围里有多个敌人，也只伤害距离中心最近的一个。 | [只挑一个](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r008.json) |
| 009 | 范围攻击最多两名敌人，按距离排序。 | [圈内最多两人](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r009.json) |
| 010 | 自动查找时不能攻击石墙后的人。 | [隔墙查询](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r010.json) |
| 011 | 剑气有飞行时间，真实碰到敌人才造成伤害。 | [飞到才伤害](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r011.json) |
| 012 | 一格宽的高速细针不能漏过路径上的目标。 | [高速细针](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r012.json) |
| 013 | 穿透剑气能继续击中前后两人，每人每片只受伤一次。 | [穿过两人](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r013.json) |
| 014 | 不穿透的火球在第一个敌人处停下。 | [首次接触停下](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r014.json) |
| 015 | 扇出三道细剑气，中央一片命中正前方。 | [三道散射](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r015.json) |
| 016 | 剑气飞行中逐渐变宽，碰撞也随大小变化。 | [飞行中长大](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r016.json) |
| 017 | 飞行物碰到石墙后停下，不能伤害墙后敌人。 | [碰墙停下](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r017.json) |
| 018 | 每隔半秒斩一次，共斩三次，每次七点伤害。 | [三次斩击](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r018.json) |
| 019 | 先读条一秒，结束后才落雷造成伤害。 | [读条后落雷](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r019.json) |
| 020 | 时间轴结束后等半秒再爆炸。 | [结束后爆炸](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r020.json) |
| 021 | 斩击命中后等一小段时间，再劈落雷。 | [斩中接落雷](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r021.json) |
| 022 | 命中敌人后给施法者回复六点生命。 | [斩中给自己回血](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r022.json) |
| 023 | 飞行物没有命中，就不能触发回血。 | [失手不回血](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r023.json) |
| 024 | 首次命中后每隔六帧爆两点伤害，共三次。 | [命中后连响三次](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r024.json) |
| 025 | 第一下接落雷，落雷命中再接冰裂。 | [雷接冰裂](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r025.json) |
| 026 | 两次斩击各命中一次，任意前置命中都可回复两点生命。 | [任意斩中可回血](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r026.json) |
| 027 | 连续三下都命中，整招仍然只奖励一次回血。 | [连击只奖励一次](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r027.json) |
| 028 | 只有会心伤害才能触发自身回血。 | [会心时才回血](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r028.json) |
| 029 | 普通命中不会触发会心后的治疗事件。 | [普通命中不触发会心链](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r029.json) |
| 030 | 命中后恢复一点战意，整招结束后再恢复一点。 | [打完再回战意](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r030.json) |
| 031 | 命中后施加眩晕，目标不能普通攻击。 | [眩晕封招](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r031.json) |
| 032 | 命中后施加击倒，目标不能普通攻击。 | [击倒封招](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r032.json) |
| 033 | 命中后施加缴械，目标不能普通攻击。 | [缴械封招](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r033.json) |
| 034 | 先打一击，再附加每半秒两点、四跳的灼烧。 | [灼烧四跳](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r034.json) |
| 035 | 自身每半秒回复两点生命，一共四跳。 | [持续回春](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r035.json) |
| 036 | 给目标一层十二点护盾，测试伤害先由护盾吸收。 | [护盾吸收](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r036.json) |
| 037 | 给目标四成减伤，二十点测试伤害剩十二点。 | [减伤四成](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r037.json) |
| 038 | 先给敌人四分之一易伤，再打十点基础伤害。 | [易伤放大后续](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r038.json) |
| 039 | 施加一半减疗，十点治疗只剩五点。 | [减少治疗](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r039.json) |
| 040 | 给目标免控，再施加眩晕，控制应该被挡住。 | [免控挡住眩晕](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r040.json) |
| 041 | 施法者生命低于六成才回复六点。 | [残血才自疗](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r041.json) |
| 042 | 施法者至少六成生命才造成伤害；残血时不执行。 | [满血分支不误触](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r042.json) |
| 043 | 残血选强治疗，治疗把生命升高后仍不能接着触发同组高血分支。 | [先命中的分支保持](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r043.json) |
| 044 | 先打一击，只有命中者低于七成生命时才接额外伤害。 | [命中者残血爆发](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r044.json) |
| 045 | 目标距离施法者不超过四格才执行。 | [距离四格内](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r045.json) |
| 046 | 目标距离不足六格就不执行。 | [距离至少六格](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r046.json) |
| 047 | 将触发几率设为零，后续命中事件也不能执行。 | [零概率不会执行](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r047.json) |
| 048 | 施法者至少两点战意才造成伤害。 | [战意达到门槛](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r048.json) |
| 049 | 施法者至少三点战意才造成伤害；资源不足就跳过。 | [战意不足跳过](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r049.json) |
| 050 | 只有带 arena_mark 标签的敌人才受伤。 | [标签限定技能](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r050.json) |
| 051 | 治疗选中的队友六点生命。 | [锁定治疗](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r051.json) |
| 052 | 不用锁定，治疗范围内生命比例最低的队友六点。 | [自动急救](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r052.json) |
| 053 | 治疗最近队友，距离相同按实体顺序稳定选择。 | [最近队友](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r053.json) |
| 054 | 自身三格内友方一起回复三点生命。 | [群体治疗](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r054.json) |
| 055 | 查询身边友方，但只治疗生命比例不到三成的对象。 | [只救残血队友](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r055.json) |
| 056 | 攻击敌人，同时治疗最低生命的队友。 | [攻击同时援助](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r056.json) |
| 057 | 真实命中敌人后才治疗最低生命队友。 | [击中后援助](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r057.json) |
| 058 | 命中后以自己为中心回复身边友方两点生命。 | [命中群疗](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r058.json) |
| 059 | 自身先立即治疗，再套上一层护盾。 | [回春配护盾](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r059.json) |
| 060 | 身边友方每半秒回复一点，共三次。 | [持续群疗](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r060.json) |
| 061 | 按面向向前移动两格。 | [踏光位移](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r061.json) |
| 062 | 向锁定敌人靠近，保留一段距离。 | [锁定接近](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r062.json) |
| 063 | 先靠近目标，之后再造成伤害。 | [位移接斩击](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r063.json) |
| 064 | 向前位移遇到石墙就停止。 | [位移碰墙停止](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r064.json) |
| 065 | 先位移两格，落脚时给自己八点护盾。 | [位移加护盾](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r065.json) |
| 066 | 给目标一次免伤，第一次测试伤害为零，第二次正常。 | [一次免伤](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r066.json) |
| 067 | 按持续时间免伤，连续测试两次伤害都为零。 | [持续免伤](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r067.json) |
| 068 | 给目标命名眩晕，再按关联标识移除，恢复攻击。 | [解除已命名控制](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r068.json) |
| 069 | 用打断模块停止敌人正在进行的可中断读条。 | [打断目标读条](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r069.json) |
| 070 | 造成伤害后击退目标，击退力度可单独调整。 | [伤害击退组合](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r070.json) |
| 071 | 给自己状态，后面的伤害需要这个状态。 | [创建前置状态](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r071.json) |
| 072 | 没有 case_ready 状态就不能触发伤害。 | [没有状态不能接招](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r072.json) |
| 073 | 先赋予封印状态，之后的伤害在封印期间不能执行。 | [有禁用状态就跳过](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r073.json) |
| 074 | 创建状态、移除，再检查需要它的伤害，不能继续触发。 | [移除状态再判断](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r074.json) |
| 075 | 命中敌人后增加一点战意。 | [命中增加战意](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r075.json) |
| 076 | 时间轴里减少一点战意，再攻击敌人。 | [消耗事件资源](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r076.json) |
| 077 | 一次增加一百点战意，但不能超过服务器上限。 | [资源上限约束](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r077.json) |
| 078 | 一次减少一百点战意，不能扣成负数。 | [资源不低于零](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r078.json) |
| 079 | 命中后添加实体标签，追击要求该标签存在。 | [命中标记接追击](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r079.json) |
| 080 | 状态、战意、生命和距离四项同时满足才造成伤害。 | [门槛同时满足](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r080.json) |
| 081 | 用流光玉剑的材质与形态打击目标，表现和伤害分别编辑。 | [流光玉剑](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r081.json) |
| 082 | 用流焰火球的材质与形态打击目标，表现和伤害分别编辑。 | [流焰火球](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r082.json) |
| 083 | 用冰晶月刃的材质与形态打击目标，表现和伤害分别编辑。 | [冰晶月刃](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r083.json) |
| 084 | 用灵光落雷的材质与形态打击目标，表现和伤害分别编辑。 | [灵光落雷](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r084.json) |
| 085 | 月牙材质使用连续变化的 RGB 流光，仍有独立伤害数值。 | [RGB 流光斩](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r085.json) |
| 086 | 符印持续旋转，可修改自转速度而不改伤害。 | [旋转符印](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r086.json) |
| 087 | 霜环从小逐渐放大，玩家能修改起止缩放。 | [扩大霜环](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r087.json) |
| 088 | 起手用挥剑动作，后续落雷事件切换为施法动作。 | [挥剑后施法动作](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r088.json) |
| 089 | 先攻击，再播放自身治疗动作并回复生命。 | [治疗切换自身动作](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r089.json) |
| 090 | 命中后为受影响者播放绑定动作，施法者保持自己的动作。 | [命中者受击动作](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r090.json) |
| 091 | 为特效事件单独绑定已导入模型、动画和大小。 | [独立模型事件](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r091.json) |
| 092 | 动作事件驱动人物骨骼，后续命中盒随绑定骨骼移动。 | [播放动作事件](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r092.json) |
| 093 | 命中后用服务器指令给实际命中者添加标记。 | [命中执行指令](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r093.json) |
| 094 | 命中后指令能够引用施法者 UUID，给自己添加标记。 | [标记施法者](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r094.json) |
| 095 | 先播放蓄力声音和符印，再打出可单独调整的伤害。 | [声光与伤害分开](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r095.json) |
| 096 | 两段打击分别设置延迟、形态和材质。 | [独立延迟和配色](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r096.json) |
| 097 | 剑气命中接雷、雷命中接火，再为自己回血，所有事件都能独立修改。 | [剑气雷火回春](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r097.json) |
| 098 | 主目标中冰枪后冻结，再碎裂攻击附近其他敌人。 | [冰裂只波及旁人](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r098.json) |
| 099 | 低血量施法者选择自疗，高血量才攻击；两个分支不能先后都触发。 | [进攻和急救分支](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r099.json) |
| 100 | 一招中分别攻击锁定敌人、援助最低生命队友、恢复自己的战意。 | [一招三种中心](../src/main/resources/assets/mirror_moon_engine/workshop/recipes/r100.json) |

## 当前边界

系统支持有限事件图、独立目标、条件分支、持续状态、骨骼动作、飞行和管理指令。动态追踪、智能弹射、吸血按实际伤害比例计算、召唤物行为树、击杀 / 格挡 / 闪避监听和区域进入 / 离开事件还没有原生模块；部分效果可以借助管理员指令或现有事件近似，但不能宣称完整还原。这些是后续应增加的通用能力，不能用某一招的专用代码掩盖。

导入格式目前为单贴图 Bedrock 立方体骨骼、数值关键帧及受支持的 Blockbench 工程；任意网格和表达式需要转换或烘焙。普通玩家可本地创作，发布到共享服务器需要管理员授权。
