# Mirror Moon Skill Engine — 技能系统设计规格书 v3.2

> **状态**: 基础设施先行版 + 子系统数据协议补完 + 关键决策确认
> **创建日期**: 2026-03-22
> **最后更新**: 2026-03-23
> **目标**: 将当前项目正式定义为“技能战斗底座”，以现有俯视角、输入接管、自由按钮 HUD、索敌/锁定能力为基础，落地一套服务于技能系统的完整工程规格。
> **v3.1 新增**: 4.30-4.39 补充了 MELEE_SLASH 原型字段、Buff 完整数据协议、角色成长曲线协议、资源条协议、加速值阈值段协议、韧性与控制计算、技能树画布交互规格、角色编辑流程图、视觉载体自定义规格、原版属性映射细则。
> **v3.2 确认**: 技能树前置支持 AND/OR 分组逻辑；GeckoLib 从 V2 提升为 V1 正式依赖；编辑器仅限 OP 操作（10.10.5）。

---

## 零、当前代码基线

本规格书从**当前仓库真实状态**出发，而不是从理想终态倒推。

### 0.1 已存在且成熟的代码资产

当前项目已经具备以下可直接服务技能系统的基础能力：

| 模块 | 当前代码入口 | 已具备能力 |
|------|--------------|------------|
| 俯视角与相机 | `CameraMixin` `GameRendererMixin` `Mod` | 俯视战斗视角、动态/正交相机、滚轮缩放、镜头偏移 |
| 输入接管 | `MouseMixin` `KeyboardMixin` `KeyboardInputMixin` `MinecraftClientMixin` | 鼠标射线、热键拦截、移动方向修正、攻击/使用输入改写 |
| 自由按钮 HUD | `CustomButton` `CustomButtonManager` `ButtonConfigScreen` `InGameHudMixin` | 自由拖拽、尺寸调整、贴图、悬浮提示、快捷键、冷却遮罩、HUD 渲染 |
| 索敌/锁定原型 | `MouseMixin` `MinecraftClientMixin` `Mod.crosshairTarget` `Mod.lockOnTarget` | 鼠标指向实体筛选、锁定目标、目标 outline、高亮反馈 |
| 俯视战斗兼容 | `HotbarClickHandler` `ClientInit` | Hotbar 点击辅助、锁定键、编辑模式键、视角键 |

### 0.2 当前尚未完成的技能运行时

当前 `src/main/java/.../skill/` 目录只存在桥接雏形，不构成完整技能系统。

已存在的雏形：

- `skill.client.ClientCastGateway`
- `skill.client.SkillButtonBridge`
- `skill.network.c2s.CastSkillC2SPacket`

当前缺失的核心对象：

- `ClientSkillData`
- `SkillCaster`
- `SkillPlayerData`
- `ISkillPlayerDataHolder`

### 0.3 当前工程事实必须写进文档

- 当前 `compileJava` 会因为上述缺失类而失败。
- 按钮系统仍然是“本地 JSON + 命令执行 + 客户端冷却”的模型。
- 索敌逻辑仍主要集中在 `MouseMixin` / `MinecraftClientMixin` 中，尚未形成可复用的技能目标上下文。
- 因此本规格书必须采用**基础设施先行**叙事：先把现有成熟代码重构成技能底座，再补齐统一施法运行时。

---

## 一、核心定位与设计原则

### 1.1 需求背景与体验目标

这个项目最初已经积累出一批很有价值的战斗资产：俯视角相机、输入接管、自由拖拽按钮、鼠标索敌与锁定原型。这些能力单独看都能工作，但它们现在仍然像几组互相借力的客户端功能，还没有被解释成一套清晰的技能战斗体验。

本期文档真正要回答的问题不是“怎么再加一个技能子系统”，而是“怎么把现有项目已经做出来的能力，收束成一套以技能为中心的战斗框架”。换句话说，玩家看到的不应该是“有个俯视角模组，再叠几个按钮和几个锁定效果”，而应该是“这个项目天生就是为了俯视角技能战斗而存在的”。玩家在战斗中应该能够稳定地看到目标、稳定地理解按钮状态、稳定地释放技能，而不是在按钮命令、原版操作和半成品锁定逻辑之间来回切换。

因此，本规格书把需求目标定义为三件事：

1. 让现有俯视角、按钮和索敌能力不再分散工作，而是共同服务技能系统
2. 让玩家实际感受到一种“基于目标理解和技能栏操作的俯视战斗体验”
3. 让内容作者能够基于统一技能模型扩展职业、机关、剧情和脚本效果，而不是不断加旁路功能

### 1.2 一句话定位

> Mirror Moon Engine 不再只是俯视角体验模组，而是一个以俯视战斗为默认形态的**技能战斗底座**：现有相机、输入、按钮、索敌和渲染能力都要被正式收编，为技能系统服务。

### 1.3 设计原则

| 原则 | 说明 |
|------|------|
| **基础设施先行** | 先收束按钮、索敌、相机、网络与持久化边界，再落技能运行时 |
| **服务端权威** | 客户端只负责输入、预览和表现；技能成败、命中、伤害、命令执行均由服务端决定 |
| **自由按钮主导** | 保留当前自由拖拽按钮能力，但其语义升级为正式技能栏画布 |
| **目标上下文化** | 软索敌、硬锁定、地面预览统一沉淀为 `TargetingContext`，而不是散落在全局变量 |
| **视觉与判定分离** | 3D shader 目标显示只做读图反馈，不参与命中或技能逻辑 |
| **数据驱动** | 技能、Buff、角色、视觉、命令技能都由数据定义 |
| **原版兼容** | 只接管“对实体的正式战斗伤害入口”，不破坏原版挖掘、交互、生存流程 |

### 1.4 v3 版冻结方向

- 默认战斗视角为**俯视优先**，保留透视/正交双形态
- 按钮系统继续作为正式主 UI，而不是降级为调试工具
- 索敌采用“软索敌候选层 + 硬锁定战斗层 + 地面预览层”
- 命令技能由内容作者配置，发布后玩家按普通技能使用
- 目标显示默认采用“脚下环 + 体积立柱”的 3D world-space shader 方案

### 1.5 本期需求边界

本期并不是要一次性做完“所有 RPG 系统”，也不是把当前仓库立刻扩成完整大型 MMO 框架。当前阶段的需求边界更务实：先把玩家最直接会接触到的战斗链路打通，也就是按钮输入、目标理解、施法请求、服务端确认和战斗反馈这五件事。

这意味着本期重点不是海量职业内容、复杂数值平衡或完整编辑器生态，而是先把“技能系统应该如何接管当前项目”写清楚。只要这一层没有收束，后续再加技能树、Buff、职业分支、剧情技能，都会继续建立在不稳定的按钮命令和索敌散逻辑之上。

---

## 二、系统分层总览

### 2.1 分层结构

```text
UI 编辑层
  角色编辑器 / 技能树编辑器 / 技能编辑器 / 资源发布工具

数据层
  角色定义 / 技能模板 / Buff 定义 / 技能树定义 / 视觉配置

运行时层
  施法状态机 / CD & GCD / Buff 引擎 / 命中节流 / 伤害计算 / 命令执行器

表现层
  HUD / 自由技能栏 / 3D 目标 shader / 技能视觉事件 / 粒子 / 音效

基础设施层
  SkillButtonSurface / TargetingContext / CombatCameraProfile /
  WorldTargetShaderPipeline / 网络同步 / 玩家持久化 / 资源热加载
```

### 2.2 本版新增四个正式底座

| 名称 | 职责 |
|------|------|
| `SkillButtonSurface` | 管理自由技能栏按钮布局、输入映射、按钮运行时显示 |
| `TargetingContext` | 聚合软索敌、硬锁定、地面预览，并向施法系统输出目标快照 |
| `CombatCameraProfile` | 定义俯视优先的透视/正交双形态，并约束索敌半径、预览尺度、HUD 布局 |
| `WorldTargetShaderPipeline` | 统一负责目标脚环、立柱、脉冲、失效提示、命中闪烁等 3D 视觉反馈 |

---

## 三、战斗系统基本规则

### 3.1 需求描述：这是一套技能主导战斗，而不是原版攻击增强

你补充的这批需求说明了一件很关键的事：这个系统不是“在原版左键战斗上加几个技能”，而是要把战斗的主语彻底切换成技能。玩家在正式战斗里做出的主要操作不应该是普通攻击、蓄力攻击和偶发技能穿插，而应该是围绕技能栏、目标理解、资源消耗和释放节奏来组织全部输出、治疗、位移、控制和保命行为。

因此，本章要冻结的不是单个功能点，而是一整套战斗规则前提：正式战斗中的所有有效攻击和大多数关键行为都来自技能释放；原版交互只保留给挖掘、使用方块和一般生存操作；相机、按钮、索敌、资源条和同步链路全部围绕“技能是战斗唯一核心入口”这一前提组织。

### 3.2 输入与普通攻击规则

- 正式战斗中不存在传统意义上的左键普通攻击
- 正式战斗中不存在右键蓄力普通攻击
- 所有攻击、治疗、控制、位移、护盾、打断、减益、增益等战斗行为都通过技能按键触发
- 数字键、额外快捷键、HUD 按钮统一映射到技能槽位请求
- 当某个按键成功被技能系统消费时，必须取消原版 Hotbar 切槽或原版攻击后续处理
- 保留左键挖方块、采集、右键使用方块/物品等原版非技能交互

这条规则的目的，是让玩家始终知道“我当前进行的是原版交互还是技能战斗”，避免两套输入体系抢占同一按键语义。

### 3.3 GCD / CD / 特例规则

技能节奏必须同时支持以下几类情况：

1. 技能本身无独立 CD，但受公共 GCD 限制
2. 技能同时具有独立 CD 与公共 GCD
3. 技能可在公共 GCD 期间释放
4. 技能属于轻功池，受独立轻功 GCD 管理

因此建议冻结以下 `gcd_policy` 语义：

- `NORMAL_GCD`
- `NO_SELF_CD_BUT_GCD`
- `IGNORE_GCD`
- `LIGHTFOOT_GCD`
- `CUSTOM_GCD_POOL`

同步规则不变：

- 技能自身 CD、GCD、充能层数均由服务端权威维护
- HUD 按钮只显示服务端同步结果，不自行推导正式冷却

### 3.4 轻功机制

轻功技能属于独立战斗资源池，通常承载位移、关键保命、快速脱离、位移解控等功能。它们与普通输出技能共用同一施法系统，但不应强行纳入普通 GCD 的频率控制方式。

本节冻结以下需求：

- 轻功技能默认进入独立轻功 GCD
- 轻功 GCD 不受“加速值”减少
- 轻功技能通常属于位移、保命或战术换位技能，但并不限定只能是位移
- 普通 GCD 与轻功 GCD 需允许并行存在

### 3.5 视角与相机

- 俯视角为默认正式战斗视角
- 支持透视/正交两种 `CombatCameraProfile`
- 当前项目中的滚轮缩放、镜头偏移、相机跟随和正交投影均视为**可复用战斗能力**
- 技能预览、目标筛选、地面投影半径和按钮布局都应服从相机配置

### 3.6 技能释放方式

技能释放方式至少要覆盖以下正式模型：

| 类型 | 需求说明 | 关键子规则 |
|------|----------|------------|
| 瞬发 | 按键瞬间生效 | 可绑定锁定、空放、地面点或自身 |
| 正读条 | 读条结束后结算 | 可移动读条或移动打断读条 |
| 逆读条 / 通道 | 读条开始即进入效果期 | 每隔固定时间结算一次效果，可移动或移动打断 |
| 锁定释放 | 必须存在有效目标才能释放 | 目标无效时返回失败码 |
| 空放 | 朝面向方向释放 | 不要求已有目标 |
| 地面释放 | 面向地面点或投影点释放 | 依赖 `groundPreview` |

通道类技能还需要支持：

- 每 tick / 每段时间生效一次
- 可被移动、控制、沉默、缴械、断法等机制中断
- 由服务端维护正式 tick 频率

### 3.7 技能生效与目标判定

技能目标判定至少包括：

- 单体
- 范围
- 范围上限命中数
- 自身
- 锁定目标
- 面向方向
- 地面投点

技能效果类型至少要原生支持：

| 效果类型 | 需求说明 |
|----------|----------|
| 伤害 | 物理、法术、固定伤害等不同乘区 |
| 治疗 | 支持会心治疗 |
| 位移 | 锁定位移撞到目标后停下，空放位移按朝向固定距离移动 |
| 护盾 | 独立于生命值的吸收层 |
| Buff | 各类增益与状态标签 |
| 无敌 | 以持续时间或次数生效 |
| 减伤 / 减抗 | 作用于承伤或抗性 |
| 刷新技能 | 刷新某个技能 CD 或充能 |
| 打断 | 打断敌方读条 |
| 减疗 | 降低治疗收益 |
| 减速 / 加速 | 调整移动或其他速度 |
| 眩晕 | 失去行动能力 |
| 击倒 / 击退 | 位移型控制，可定义是否受韧性影响 |
| 缴械 / 沉默 | 限制部分或全部技能释放 |
| 免疫控制 | 免疫部分控制效果 |
| 韧性 | 减少减速、眩晕等控制持续时间 |

### 3.8 释放限制与底层状态判断

你提到“所有判断均靠独立 buff 实现”的想法，这可以作为一部分底层实现思路，但规格书不建议把所有限制都硬写成可见 Buff。更稳妥的表达是：**所有释放限制都要进入统一状态判定层，而 Buff、隐藏标签、资源状态和运行时标记都是这个判定层的合法数据源。**

至少要原生支持以下限制：

- 能量值限制
- 前置技能 / 连招 / 触发限制
- 充能层数
- 距离限制
- 目标有效性限制
- 视线或地面落点限制
- 沉默 / 缴械 / 读条中 / 被控制等状态限制

资源需求上，角色必须允许定义一条或两条主战斗资源：

- 上限可为 `5`、`100` 或其他自定义值
- 技能可增加、消耗、清空、锁定、转换这些资源

前置技能限制推荐支持这种统一语义：

1. 技能 A 释放成功时添加一个状态标记
2. 技能 B 的条件要求存在该标记
3. 技能 B 成功释放后可消耗该标记

### 3.9 命中节流

- 高频多段技能不得依赖清空原版无敌帧
- 服务端必须维护技能级命中节流器，例如 `SkillHitTracker`
- 严禁通过 `entity.timeUntilRegen = 0` 粗暴复用原版受击逻辑

---

## 四、角色、属性、技能树与技能定义

### 4.1 需求描述：什么是“角色”

这里的“角色”不能只理解为一个属性包，也不能只理解为玩家当前选中的职业名。按照你给出的需求，一个角色应该是一整套可编辑战斗身份：它有名字、有成长、有资源条、有属性换算规则、有技能树、有默认技能库引用、有独立的技能覆写能力，也有与之配套的 HUD、按钮和战斗表现。

为了同时满足“可以自定义 n 个角色”和“每个玩家在游戏里拥有自己的成长状态”这两个需求，规格书必须把角色拆成两层：

1. `RoleDefinition`：内容层的角色定义，描述“这个角色是什么”
2. `PlayerCharacterState`：玩家层的角色进度，描述“这个玩家把这个角色玩到了什么状态”

### 4.2 角色定义与玩家运行时状态

`RoleDefinition` 至少包含：

- `id`
- `name`
- `description`
- `icon`
- 基础属性
- 等级成长曲线
- 主资源条与可选副资源条
- 技能树定义引用
- 默认技能栏装配建议
- 默认 `CombatCameraProfile`
- 可用技能库或技能标签范围

`PlayerCharacterState` 至少包含：

- 当前选中的角色 ID
- 角色等级
- 角色经验
- 已解锁技能树节点
- 当前装配的技能槽位
- 当前资源值
- 当前生命值 / 护盾值等运行时数值
- 角色专属按钮布局引用

### 4.3 角色额外属性建议

在你已经给出的属性之外，规格书建议把以下属性也提升为正式一等公民，因为它们直接关系到“角色到底是什么”：

| 属性 | 需求理由 |
|------|----------|
| `max_health` | 正式生命上限，应由体质与成长共同决定 |
| `current_health` | 运行时生命值，通常要与原版生命同步显示或映射 |
| `max_mana` / `current_mana` | 蓝条系统，作为默认第一主资源 |
| `move_speed` | 角色基础移动速度，需要和原版移动速度建立映射关系 |
| `health_regen` | 脱战或战斗内生命恢复速率 |
| `mana_regen` / `resource_regen` | 蓝条或其他主资源恢复 |
| `heal_power` | 提升治疗技能效能 |
| `received_heal_rate` | 影响被治疗收益 |
| `shield_power` | 影响护盾效果量 |
| `skill_range_bonus` | 影响技能射程或技能投放距离 |

与原版属性的关系建议写死：

- `max_health` 可以映射到原版 `generic.max_health`
- `move_speed` 可以映射到原版 `generic.movement_speed`
- 蓝条与其他自定义资源条不依赖原版属性栏，走独立 HUD

### 4.4 属性体系与转换规则

属性体系建议明确拆成四层：

1. 一级属性：体质、力量、敏捷、智力、精神
2. 二级战斗属性：攻击力、法术强度、防御力、暴击、爆伤、爆伤抵抗、玩家伤害抵抗、破防等
3. 系统属性：加速值、等级、韧性、资源恢复等
4. PVE 专属属性：固定伤害、首领克制等

建议的默认转换关系如下：

| 属性 | 默认作用 |
|------|----------|
| 体质 | 按比例转换为生命值 |
| 力量 | 按比例转换为攻击力与破防 |
| 敏捷 | 按比例转换为暴击 |
| 智力 | 按比例转换为法术强度与破防 |
| 精神 | 默认转换为暴击、治疗相关会心或治疗稳定性加成，具体映射可配置 |
| 攻击力 | 物理伤害基础系数 |
| 法术强度 | 魔法伤害基础系数 |
| 防御力 | 基础承伤减免相关属性 |
| 暴击 | 影响暴击概率，也可作用于会心治疗 |
| 爆伤 | 影响暴击收益 |
| 爆伤抵抗 | 降低承受暴击时的额外伤害 |
| 玩家伤害抵抗 | 面向 PVP 或玩家来源伤害的额外减免 |
| 加速值 | 通过阈值机制减少固定 GCD，并影响 DOT / HOT 跳频 |
| 等级 | 控制成长、伤害数字与版本膨胀 |
| 固定伤害 | 独立于攻强/法强的乘区，不暴击 |
| 首领克制 | 面向 PVE 首领的专属增伤 |
| 韧性 | 减少减速、眩晕等控制持续时间 |

关于加速值，文档应明确：

- 加速采用四个阈值或其他分档机制
- 达到阈值时减少固定量 GCD，而不是无限线性压缩
- 可单独控制 DOT / HOT 的每跳频率
- 不影响轻功 GCD

### 4.5 主资源、副资源与蓝条

角色必须支持：

- 一条默认蓝条资源
- 零到一条额外副资源
- 每条资源独立定义上限、恢复、衰减、获取方式和消耗方式

默认建议：

- 蓝条作为最常见的主资源，用于大多数技能消耗
- 副资源可以是怒气、剑意、连击点、灵力、充能珠等角色专属资源
- 资源上限常见为 `5` 或 `100`，但必须可自定义

### 4.6 技能模板、角色技能实例与角色覆写

技能库里的技能不应直接等于玩家最终使用的技能，而应该区分为：

1. `SkillTemplate`：技能原型，定义“这个技能基本是什么”
2. `RoleSkillVariant`：某个角色对该技能的具体版本
3. `PlayerSkillState`：玩家当前对该技能的解锁、等级、CD、充能和临时状态

这层拆分正好对应你提出的需求：同一个“斩击”技能可以被不同角色引用，但每个角色都能独立修改它的射程、蓝耗、模型、表现和数值。

角色技能实例至少允许覆写：

- 技能射程
- 蓝耗与其他资源消耗
- 命中数上限
- 伤害或治疗系数
- 技能按钮图标与文本
- 目标模式
- 飞行物模型 / 远程体表现
- 命令技能参数

### 4.7 技能树与解锁条件

技能树系统必须是正式可编辑内容，而不是写死在代码里的条件链。

每个角色至少要有一张独立技能树，支持：

- 在画布上自由创建技能节点
- 节点自由摆放
- 节点之间自由连线
- 定义解锁顺序与发展路径
- 经验、技能点、等级、前置节点、前置任务、前置状态等解锁条件

建议把技能树节点拆成两层：

1. `SkillTreeNodeDefinition`：节点在树上的位置、连线和解锁条件
2. `RoleSkillVariant`：节点最终引用的技能实例

### 4.8 基础技能原型与技能库方向

你希望技能系统高度自定义，但又要“简单可用”，那最稳的做法不是让每个技能都从零写起，而是先提供一组足够通用的基础技能原型，让编辑器基于这些原型做参数化配置。

建议第一批基础技能原型至少包括：

| 原型 | 适用需求 |
|------|----------|
| `MELEE_SLASH` | 近战斩击、扇形斩击、前方多段斩 |
| `PROJECTILE` | 剑气、火球、箭矢、法术弹体等远程攻击 |
| `BEAM` | 激光、持续射线、通道光束 |
| `GROUND_AOE` | 地面圆形、扇形、矩形或轨迹区域技能 |
| `DASH` | 冲刺、闪避、位移、贴身接敌 |
| `SHIELD` | 加护盾、转化伤害、短时保命 |
| `BUFF` | 增益、姿态、特殊状态 |
| `SUMMON` | 召唤物、辅助单位、机关物 |
| `COMMAND_SKILL` | 剧情、机关、脚本驱动技能 |

### 4.9 远程攻击、飞行物与激光类技能的统一抽象

你提到的一个关键想法是对的：远程攻击的“数学运算”和“表现载体”应该分开。一个技能是否命中、何时命中、命中谁，不应该被视觉模型强耦合；视觉模型只是把这个过程表现出来。

因此远程技能建议拆成两层：

1. `HitSolver`
   负责数学上的飞行、碰撞、命中、范围和时间
2. `VisualCarrier`
   负责模型、动画、缩放、拖尾、光效和实体外观

这会直接带来几个好处：

- 同一套命中逻辑可以切换不同模型
- 同一个模型也可以服务不同技能
- 激光不必伪装成普通飞行物，可以直接用线段、体积柱或持续命中区域求解
- 飞行距离增大时体积变大、颜色变化、动画切换等视觉行为都可以独立配置

关于动画模型导入，本规格书应写成：

- 核心技能系统原生支持“远程体视觉载体”概念
- V1 不强依赖当前仓库不存在的 GeckoLib
- 若后续引入 GeckoLib 或其他动画实体系统，可通过适配层挂接到 `VisualCarrier`

### 4.10 Buff 与底层判定机制

Buff 系统继续承担：

- 属性增减
- DOT / HOT
- 控制效果
- 施法限制
- 连招标记
- 命令技能上下文辅助标记

但本规格书不要求“所有东西都必须表现成 Buff”。更合理的约束是：

- Buff 负责临时状态和可叠加效果
- 资源系统负责蓝条、怒气、能量等数值
- 技能树负责永久解锁关系
- 运行时状态机负责读条、通道、GCD、轻功 GCD、充能等过程状态

### 4.11 游戏内创建角色与编辑技能树流程

你描述的流程应被正式写进规格书，并作为后续 UI 设计的直接来源：

1. 玩家打开模组主 UI
2. 点击“创建角色”
3. 输入角色名称、说明、基础属性、成长曲线、生命/蓝量/速度等基础设定
4. 进入技能树编辑页面
5. 在画布上创建技能节点
6. 从技能库中选择基础技能或技能原型放入节点
7. 自由连线，定义解锁顺序和分支路径
8. 对该角色下的技能实例做覆写，例如射程、蓝耗、模型、表现、数值
9. 保存角色定义，并将其导出为可持久化内容

这一步很重要：角色编辑器、技能树编辑器和技能编辑器不是三个彼此独立的外挂页面，而是同一套“角色创建流程”的连续步骤。

### 4.12 数值结算需求概述

你补充的属性体系已经说明，这个技能系统不能只停留在“能放技能”，它还必须具备一套正式数值语言。也就是说，攻击力、法术强度、固定伤害、暴击、爆伤、爆伤抵抗、玩家减伤、首领克制、等级压制这些属性，不能只是挂在表里的名字，而要进入统一可解释的结算层。

规格书在这里不强行写死某个最终常数公式，但必须冻结公式结构。之后不管哪个职业、哪个技能、哪个角色，都只能在这套结构里换参数，不能绕开结算体系私自定义另一套伤害逻辑。

### 4.13 伤害、治疗与护盾的公式分层

建议将数值结算拆成以下分层：

1. 技能基础层
2. 属性换算层
3. 技能系数层
4. 暴击 / 会心层
5. 目标减伤 / 抗性层
6. PVE / PVP 场景层
7. 等级压缩与数值控制层

推荐将伤害结算写成两条正式通道：

1. `scaling_damage_lane`
   依赖攻击力、法术强度、技能系数、增伤标签等
2. `fixed_damage_lane`
   依赖固定伤害，不吃攻强/法强，不暴击

建议公式骨架如下：

```text
scaling_damage_base =
  (skill_attack_coeff * attack_power)
  or
  (skill_spell_coeff * spell_power)
  or
  mixed_scaling

scaling_damage_after_skill =
  scaling_damage_base
  + role_variant_flat_bonus
  + template_flat_bonus

critical_layer =
  scaling_damage_after_skill * critical_multiplier_or_1

context_layer =
  critical_layer
  * boss_bonus
  * tag_bonus
  * stance_bonus

mitigated_damage =
  apply_target_defense_and_reduction(context_layer)

fixed_damage_output =
  apply_fixed_damage_policy(fixed_damage_value)

final_damage =
  level_compression(mitigated_damage + fixed_damage_output)
```

治疗与护盾也应使用同样的结构化思路：

- 治疗默认可产生会心治疗
- 护盾不直接等于治疗，但可共享部分系数层
- 减疗应作用于治疗结果层，而不是技能输入层

### 4.14 暴击、爆伤、爆伤抵抗与玩家减伤

这些属性的职责应明确分开：

- `critical_rate`
  决定是否触发暴击 / 会心
- `critical_damage`
  决定暴击命中后的额外倍率
- `critical_damage_resist`
  只削减暴击额外部分，默认不削减基础伤害
- `player_damage_resistance`
  仅对来自玩家或玩家所属技能的伤害生效

建议文档明确：

- 治疗技能可以走会心逻辑
- 固定伤害默认不暴击
- 命令技能不直接进入伤害公式，除非它触发的是正式伤害效果

### 4.15 加速、GCD 与 DOT / HOT 跳频

加速值的目标不是无限堆叠频率，而是把战斗节奏控制在可读、可平衡的范围内。因此本规格书建议：

- 加速值使用分档阈值，而不是线性无限压缩
- 每到一个阈值，就减少固定量普通 GCD
- 同一套阈值还能影响 DOT / HOT / 通道技能的结算频率
- 轻功 GCD 不吃加速
- 是否影响正读条施法时间，应作为可配置策略，而不是默认强绑定

这套设计的好处是：既能让“加速”成为有价值的系统属性，又不会因为堆满加速导致技能频率彻底失控。

### 4.16 固定伤害、首领克制与等级控制

这三个属性是你需求里非常重要、但最容易被文档忽略的系统层规则。

`固定伤害` 的正式定位应为：

- 一个独立于攻强 / 法强的伤害通道
- 不走暴击
- 目的不是取代主属性，而是给低打造或特定技能一个稳定下限
- 是否受最终减伤层影响，应作为配置项冻结

`首领克制` 的正式定位应为：

- 只对带有首领标签或指定 PVE 标签的目标生效
- 不应污染 PVP 结算
- 应晚于技能系数层、早于最终数值展示层结算

`等级` 的正式定位应为：

- 决定角色成长和技能树解锁条件
- 同时参与数值压缩或显示控制，防止版本提升造成伤害数字无限膨胀
- 可以通过等级差、压缩曲线或伤害显示缩放参与最终结果

### 4.17 角色编辑器与技能树编辑器 UI 规格

角色编辑器需要是一个正式内容生产页面，而不是临时配置框。建议拆成以下页面或标签页：

1. `角色列表页`
   用于浏览、创建、复制、删除角色定义
2. `基础信息页`
   设置角色名称、说明、图标、标签、默认相机和基础身份信息
3. `属性与成长页`
   设置一级属性、派生属性、等级成长、生命、蓝量、速度、资源恢复
4. `资源与 HUD 页`
   设置蓝条、副资源条、条形颜色、显示方式和运行时位置
5. `技能树画布页`
   创建节点、摆放节点、缩放画布、拖拽连线、查看分支

技能树画布至少要支持：

- 自由拖拽节点
- 自由连线
- 线条方向或前置关系显示
- 缩放与平移
- 选中节点后在右侧面板编辑属性
- 对节点引用的技能实例进行跳转编辑

### 4.18 技能编辑器与技能库 UI 规格

技能编辑器需要区分“基础技能原型”和“角色内技能变体”两个层次。

建议页面结构：

1. `技能库列表`
   浏览所有基础技能原型
2. `技能基础定义页`
   设置名称、描述、图标、标签、原型类型
3. `施法规则页`
   设置瞬发 / 读条 / 通道、目标模式、GCD 策略、充能、距离等
4. `资源与限制页`
   设置蓝耗、副资源消耗、前置条件、连招条件、职业条件
5. `效果页`
   配置伤害、治疗、位移、护盾、Buff、减疗、打断、控制等效果模块
6. `视觉载体页`
   配置投射物、激光、地面法阵、命中特效、按钮图标与动画
7. `角色覆写页`
   查看同一基础技能在不同角色里的参数差异

这部分必须支持“同一个基础技能，被不同角色二次编辑”：

- 斩击 A：射程 10 格，模型为大剑气
- 斩击 B：射程 2 格，模型为短弧斩
- 斩击 C：仍然引用同一原型，但蓝耗、命中数和特效都不同

### 4.19 运行时角色 HUD 需求

除了编辑器 UI，运行时 HUD 也必须把角色系统正式显示出来。至少要有：

- 生命条
- 蓝条
- 可选副资源条
- 技能按钮与技能冷却
- 读条 / 通道条
- 目标锁定信息
- 关键 Buff / Debuff 显示

其中蓝条必须被正式提升为一等 HUD 元素，而不是以后再补的附属信息。因为一旦技能成本是正式玩法的一部分，玩家就必须随时看到自己的蓝量和其他资源。

### 4.20 技能统一数据协议

为了让技能系统真正可编辑、可导出、可校验，所有技能原型都必须建立在统一的数据协议之上。不同技能原型可以有自己的专属字段，但公共字段必须保持一致，否则角色覆写、技能树引用、编辑器校验和网络同步都会碎掉。

建议每个技能定义至少包含以下公共字段：

| 字段 | 作用 |
|------|------|
| `id` | 技能稳定标识 |
| `name` | 显示名 |
| `description` | 文本说明 |
| `icon` | 图标资源 |
| `base_archetype` | 基础技能原型类型 |
| `tags` | 标签集合 |
| `cast_mode` | 瞬发 / 读条 / 通道 / 被动 / 切换等 |
| `target_mode` | 锁定 / 空放 / 地面 / 自身 / 范围等 |
| `gcd_policy` | GCD 池规则 |
| `cooldown` | 独立 CD |
| `charges` | 充能层数 |
| `range` | 射程或可投放距离 |
| `resource_costs` | 蓝耗与副资源消耗 |
| `conditions` | 释放条件模块列表 |
| `effects` | 技能效果模块列表 |
| `visual_payload` | 表现层配置 |
| `ui_payload` | 按钮 / 悬浮提示 / 施法条展示配置 |

建议通用骨架如下：

```json
{
  "id": "mm:fire_slash",
  "name": "斩焰",
  "base_archetype": "PROJECTILE",
  "cast_mode": "INSTANT",
  "target_mode": "FACING",
  "gcd_policy": "NORMAL_GCD",
  "cooldown": 0,
  "charges": 1,
  "range": 10,
  "resource_costs": [
    {
      "resource_id": "mana",
      "operation": "CONSUME",
      "value": 15
    }
  ],
  "conditions": [],
  "effects": [],
  "visual_payload": {},
  "ui_payload": {}
}
```

### 4.21 条件模块与效果模块白名单

技能编辑器不应允许任意自由拼字符串逻辑，而应提供白名单模块。

推荐第一批条件模块：

- `has_resource`
- `target_required`
- `target_in_range`
- `target_has_tag`
- `requires_buff`
- `forbids_buff`
- `charges_available`
- `combo_window_active`
- `node_unlocked`
- `movement_state_allowed`

推荐第一批效果模块：

- `damage`
- `heal`
- `apply_buff`
- `remove_buff`
- `grant_resource`
- `consume_resource`
- `move_caster`
- `move_target`
- `spawn_projectile`
- `spawn_ground_area`
- `spawn_beam`
- `refresh_skill`
- `interrupt_target`
- `apply_shield`
- `summon_actor`
- `execute_command`

### 4.22 `PROJECTILE` 原型字段规范

`PROJECTILE` 用于剑气、箭矢、法术弹、飞刀、火球等大多数远程飞行技能。

最少字段建议：

| 字段 | 作用 |
|------|------|
| `solver_type` | 固定为 `PROJECTILE` |
| `speed` | 飞行速度 |
| `lifetime_ticks` | 生命周期 |
| `collision_radius` | 碰撞半径 |
| `pierce_count` | 穿透目标数量 |
| `max_hit_targets` | 命中上限 |
| `stop_on_block` | 是否撞地形停止 |
| `homing_policy` | 是否追踪目标 |
| `travel_growth_curve` | 随飞行距离变化的体积或强度曲线 |
| `carrier` | 视觉载体定义 |

建议结构：

```json
{
  "base_archetype": "PROJECTILE",
  "projectile_payload": {
    "speed": 1.2,
    "lifetime_ticks": 20,
    "collision_radius": 0.4,
    "pierce_count": 0,
    "max_hit_targets": 1,
    "stop_on_block": true,
    "homing_policy": "NONE",
    "travel_growth_curve": "linear_small",
    "carrier": {
      "carrier_type": "MODEL",
      "model_id": "mm:projectile/sword_wave_a",
      "animation_profile": "forward_spin",
      "scale_curve": "distance_expand"
    }
  }
}
```

### 4.23 `BEAM` 原型字段规范

`BEAM` 用于激光、持续射线、喷吐型技能、通道光柱。

最少字段建议：

| 字段 | 作用 |
|------|------|
| `startup_ticks` | 前摇时间 |
| `duration_ticks` | 持续时间 |
| `tick_interval` | 每次结算间隔 |
| `beam_length` | 射线长度 |
| `beam_radius` | 射线粗细 |
| `follow_mode` | 是否跟随施法者转向 |
| `stop_on_block` | 是否被地形阻断 |
| `carrier` | 激光的视觉表现 |

建议结构：

```json
{
  "base_archetype": "BEAM",
  "beam_payload": {
    "startup_ticks": 6,
    "duration_ticks": 30,
    "tick_interval": 5,
    "beam_length": 16,
    "beam_radius": 0.8,
    "follow_mode": "FOLLOW_CASTER_YAW",
    "stop_on_block": true,
    "carrier": {
      "carrier_type": "BEAM_VOLUME",
      "material_id": "mm:beam/fire_lance",
      "impact_effect": "mm:vfx/fire_burst"
    }
  }
}
```

### 4.24 `GROUND_AOE` 原型字段规范

`GROUND_AOE` 用于法阵、陷阱、地面圈、扇形区域或延时爆炸区域。

最少字段建议：

| 字段 | 作用 |
|------|------|
| `shape` | `CIRCLE / SECTOR / RECT / LINE` |
| `radius_or_size` | 区域尺寸 |
| `duration_ticks` | 存在时间 |
| `pulse_interval` | 周期结算时间 |
| `preview_style` | 地面预览样式 |
| `max_hit_targets` | 单次结算目标上限 |
| `ground_policy` | 落点合法性判定方式 |

### 4.25 `DASH` 与位移原型字段规范

`DASH` 用于冲刺、闪避、贴身、突进、后撤。

最少字段建议：

| 字段 | 作用 |
|------|------|
| `dash_distance` | 位移距离 |
| `dash_speed` | 位移速度 |
| `move_mode` | 锁目标 / 朝向 / 指定方向 |
| `stop_on_collision` | 碰撞停止 |
| `grant_iframe_ticks` | 是否附带无敌帧 |
| `post_position_policy` | 到点后的落位方式 |

### 4.26 `SHIELD`、`BUFF`、`SUMMON` 与 `COMMAND_SKILL` 扩展字段

建议扩展字段如下：

| 原型 | 关键扩展字段 |
|------|--------------|
| `SHIELD` | `shield_formula` `duration_ticks` `stack_policy` |
| `BUFF` | `buff_list` `duration_ticks` `stack_rule` `dispel_tags` |
| `SUMMON` | `summon_actor_id` `duration_ticks` `inherit_stats_policy` `ai_profile` |
| `COMMAND_SKILL` | `executor` `commands` `arguments` `result_policy` |

### 4.27 角色覆写字段边界

不是所有字段都适合在角色侧覆写。为了避免一个技能模板在不同角色中被改到失去原型意义，规格书应明确：

- 角色允许覆写：射程、蓝耗、数值系数、命中上限、视觉载体、按钮图标、Buff 强度、前置条件
- 角色默认不覆写：技能 `id`、基础原型类型、核心协议结构
- 若角色需要把 `PROJECTILE` 改成 `BEAM`，应视为创建新的技能模板，而不是普通覆写

### 4.28 编辑器字段级规格

为了把编辑器从“页面概念”推进到“可实现规格”，本节给出字段级最低要求。

`角色基础信息页` 至少包含：

- `name`
- `description`
- `icon`
- `tags`
- `default_camera_profile`
- `default_button_layout`

`属性与成长页` 至少包含：

- 一级属性基础值
- 一级属性成长曲线
- 生命值成长曲线
- 蓝量成长曲线
- 速度成长曲线
- 加速、韧性、固定伤害、首领克制等可选成长项

`技能树节点属性面板` 至少包含：

- 节点名称
- 节点位置
- 引用技能
- 前置节点列表
- 解锁等级
- 解锁经验
- 解锁技能点
- 自定义解锁条件

`技能编辑器施法规则页` 至少包含：

- `cast_mode`
- `target_mode`
- `gcd_policy`
- `cooldown`
- `charges`
- `range`
- `cast_time_ticks`
- `channel_tick_interval`

`技能编辑器视觉页` 至少包含：

- 基础原型选择
- 载体类型
- 模型 / 材质引用
- 动画配置
- 命中特效
- 地面预览样式
- 目标 shader 联动标签

### 4.29 编辑器保存与校验规则

编辑器必须在保存时执行正式校验，而不是允许错误数据进入运行时。

至少需要校验：

- 技能 `id` 唯一
- 技能树不存在前置循环
- 角色引用的技能存在
- 角色覆写字段不越界
- `COMMAND_SKILL` 只使用白名单变量
- 原型专属字段与 `base_archetype` 一致
- 资源消耗、射程、命中数等字段在合法范围

### 4.30 `MELEE_SLASH` 原型字段规范

`MELEE_SLASH` 用于近战斩击、扇形挥砍、前方多段斩、横扫、回旋斩等近战物理攻击技能。

最少字段建议：

| 字段 | 作用 |
|------|------|
| `shape` | `ARC / CONE / LINE / CIRCLE` |
| `arc_angle` | 扇形角度（`ARC` / `CONE` 时生效） |
| `sweep_range` | 挥砍范围（水平距离） |
| `vertical_range` | 垂直命中范围 |
| `hit_timing_ticks` | 命中判定发生的 tick 时机 |
| `multi_hit_count` | 多段斩击数（默认 1） |
| `multi_hit_interval` | 多段之间的间隔 |
| `max_hit_targets` | 命中上限 |
| `knockback_strength` | 默认击退强度 |
| `carrier` | 视觉载体定义（挥砍拖尾、武器残影等） |

建议结构：

```json
{
  "base_archetype": "MELEE_SLASH",
  "melee_payload": {
    "shape": "ARC",
    "arc_angle": 120,
    "sweep_range": 3.5,
    "vertical_range": 2.0,
    "hit_timing_ticks": 4,
    "multi_hit_count": 1,
    "multi_hit_interval": 0,
    "max_hit_targets": 5,
    "knockback_strength": 0.4,
    "carrier": {
      "carrier_type": "SWING_TRAIL",
      "trail_texture": "mm:melee/sword_sweep_a",
      "trail_color": "#FFD700",
      "trail_lifetime_ticks": 6
    }
  }
}
```

### 4.31 Buff 系统完整数据协议

Buff 系统是技能效果、状态控制、连招触发和被动能力的核心载体。每个 Buff 都必须有统一的定义格式，以支持编辑器配置、运行时结算和网络同步。

#### 4.31.1 Buff 定义协议

每个 Buff 至少包含以下字段：

| 字段 | 作用 |
|------|------|
| `id` | Buff 稳定标识 |
| `name` | 显示名 |
| `description` | 文本说明 |
| `icon` | 图标资源 |
| `category` | `BUFF / DEBUFF / HIDDEN / SYSTEM` |
| `duration_ticks` | 默认持续时间（-1 为永久） |
| `max_stacks` | 最大堆叠层数 |
| `stack_rule` | 堆叠规则 |
| `tick_interval` | DOT/HOT 结算间隔 |
| `dispel_tags` | 可被哪些驱散标签移除 |
| `exclusion_group` | 互斥组标识 |
| `effects` | 生效效果列表 |
| `visible` | 是否在 HUD 显示 |
| `priority` | 同互斥组内的优先级 |

#### 4.31.2 堆叠规则

`stack_rule` 定义 Buff 重复施加时的行为：

| 堆叠规则 | 说明 |
|----------|------|
| `REFRESH_DURATION` | 刷新持续时间，层数不变 |
| `ADD_STACK` | 增加一层，持续时间刷新 |
| `ADD_STACK_INDEPENDENT` | 增加一层，每层独立计时 |
| `REPLACE` | 覆盖替换 |
| `IGNORE` | 已存在则不叠加 |
| `EXTEND_DURATION` | 延长现有持续时间 |

#### 4.31.3 Buff 效果类型

每个 Buff 可包含一个或多个效果模块：

| 效果 | 说明 |
|------|------|
| `modify_attribute` | 修改属性值（百分比或固定值） |
| `dot` | 持续伤害，受加速影响跳频 |
| `hot` | 持续治疗，受加速影响跳频 |
| `control` | 眩晕 / 沉默 / 缴械 / 定身 / 减速 等 |
| `immunity` | 免疫指定控制类型或伤害类型 |
| `grant_combo_tag` | 添加连招标记 |
| `modify_cooldown` | 减少或重置某技能 CD |
| `on_hit_trigger` | 受击时触发额外效果 |
| `on_cast_trigger` | 施法时触发额外效果 |
| `damage_shield` | 吸收伤害 |

#### 4.31.4 驱散与互斥规则

- 每个 Buff 可携带零个或多个 `dispel_tags`（如 `magic`, `poison`, `curse`）
- 驱散技能通过标签匹配来决定能移除哪些 Buff
- `exclusion_group` 用于定义互斥：同一互斥组内只保留优先级最高的 Buff
- 若优先级相同，后施加的覆盖先施加的

建议结构：

```json
{
  "id": "mm:burning",
  "name": "燃烧",
  "category": "DEBUFF",
  "duration_ticks": 100,
  "max_stacks": 3,
  "stack_rule": "ADD_STACK",
  "tick_interval": 20,
  "dispel_tags": ["magic", "fire"],
  "exclusion_group": null,
  "visible": true,
  "priority": 0,
  "effects": [
    {
      "type": "dot",
      "damage_type": "SPELL",
      "base_value": 5,
      "spell_coeff": 0.1,
      "affected_by_haste": true,
      "per_stack": true
    }
  ]
}
```

#### 4.31.5 DOT / HOT 与加速的交互

- 当 Buff 的 `tick_interval` 标记为 `affected_by_haste: true` 时，该 Buff 的跳频受施法者加速值影响
- 加速通过阈值减少 `tick_interval`，但不低于设定下限（默认 10 tick）
- 跳频加快时总持续时间不变，意味着总跳数增加
- 跳频加快的计算方式应与 GCD 减少共用同一套阈值表

### 4.32 角色成长曲线数据协议

角色属性、生命值、蓝量、速度等数值要支持随等级自定义成长，成长曲线必须有统一的数据协议。

#### 4.32.1 成长曲线类型

| 类型 | 说明 |
|------|------|
| `LINEAR` | 线性增长：`base + per_level * level` |
| `EXPONENTIAL` | 指数增长：`base * (1 + growth_rate) ^ level` |
| `PIECEWISE_LINEAR` | 分段线性：在指定等级区间使用不同斜率 |
| `CUSTOM_TABLE` | 自定义点表：直接指定每级精确值 |
| `POLYNOMIAL` | 多项式：`a * level^2 + b * level + c` |

#### 4.32.2 成长曲线定义结构

```json
{
  "curve_type": "PIECEWISE_LINEAR",
  "base_value": 100,
  "segments": [
    { "from_level": 1, "to_level": 20, "per_level": 10 },
    { "from_level": 21, "to_level": 50, "per_level": 15 },
    { "from_level": 51, "to_level": 80, "per_level": 8 }
  ]
}
```

或自定义点表：

```json
{
  "curve_type": "CUSTOM_TABLE",
  "values": {
    "1": 100,
    "10": 250,
    "20": 500,
    "30": 800,
    "50": 1500
  },
  "interpolation": "LINEAR"
}
```

#### 4.32.3 角色定义中的成长配置

每个 `RoleDefinition` 中的成长字段建议结构为：

```json
{
  "growth": {
    "max_health": { "curve_type": "LINEAR", "base_value": 200, "per_level": 15 },
    "max_mana": { "curve_type": "LINEAR", "base_value": 100, "per_level": 8 },
    "move_speed": { "curve_type": "LINEAR", "base_value": 0.1, "per_level": 0.001 },
    "constitution": { "curve_type": "PIECEWISE_LINEAR", "base_value": 10, "segments": [] },
    "strength": { "curve_type": "LINEAR", "base_value": 5, "per_level": 2 },
    "agility": { "curve_type": "LINEAR", "base_value": 5, "per_level": 1 },
    "intelligence": { "curve_type": "LINEAR", "base_value": 5, "per_level": 2 },
    "spirit": { "curve_type": "LINEAR", "base_value": 5, "per_level": 1 },
    "health_regen": { "curve_type": "LINEAR", "base_value": 1.0, "per_level": 0.2 },
    "mana_regen": { "curve_type": "LINEAR", "base_value": 2.0, "per_level": 0.3 }
  }
}
```

#### 4.32.4 属性从一级到二级的派生公式协议

一级属性到二级战斗属性的派生映射也应可自定义。建议结构：

```json
{
  "attribute_derivation": {
    "attack_power": {
      "sources": [
        { "from": "strength", "ratio": 1.5 }
      ],
      "flat_bonus": 0
    },
    "spell_power": {
      "sources": [
        { "from": "intelligence", "ratio": 1.8 }
      ],
      "flat_bonus": 0
    },
    "critical_rate": {
      "sources": [
        { "from": "agility", "ratio": 0.15 },
        { "from": "spirit", "ratio": 0.1 }
      ],
      "flat_bonus": 5.0,
      "cap": 100.0
    },
    "defense_break": {
      "sources": [
        { "from": "strength", "ratio": 0.5 },
        { "from": "intelligence", "ratio": 0.5 }
      ],
      "flat_bonus": 0
    }
  }
}
```

### 4.33 能量与资源条完整数据协议

每个角色可拥有一条主资源和零到一条副资源。资源条需要统一的定义格式以支持 HUD 显示、消耗结算和编辑器配置。

#### 4.33.1 资源定义结构

```json
{
  "resources": [
    {
      "resource_id": "mana",
      "name": "灵力",
      "category": "PRIMARY",
      "max_value": 100,
      "initial_value": 100,
      "regen_mode": "TICK",
      "regen_rate": 2.0,
      "regen_interval_ticks": 20,
      "regen_in_combat": true,
      "decay_mode": "NONE",
      "hud": {
        "bar_color": "#3399FF",
        "bar_bg_color": "#1A1A2E",
        "bar_border_color": "#5577CC",
        "position": "BELOW_HEALTH",
        "show_number": true,
        "show_max": true
      }
    },
    {
      "resource_id": "sword_intent",
      "name": "剑意",
      "category": "SECONDARY",
      "max_value": 5,
      "initial_value": 0,
      "regen_mode": "NONE",
      "decay_mode": "TIMEOUT",
      "decay_timeout_ticks": 200,
      "decay_rate": 1,
      "hud": {
        "bar_color": "#FFD700",
        "bar_bg_color": "#2A2A1A",
        "bar_border_color": "#AA8800",
        "position": "BELOW_MANA",
        "show_number": true,
        "show_max": true,
        "display_style": "SEGMENTED"
      }
    }
  ]
}
```

#### 4.33.2 资源恢复模式

| 模式 | 说明 |
|------|------|
| `TICK` | 按固定间隔恢复固定值 |
| `PERCENT` | 按固定间隔恢复百分比上限 |
| `ON_HIT` | 命中敌方时恢复 |
| `ON_KILL` | 击杀时恢复 |
| `ON_CAST` | 施法时由技能效果恢复 |
| `NONE` | 不自动恢复，完全由技能和效果驱动 |

#### 4.33.3 资源衰减模式

| 模式 | 说明 |
|------|------|
| `NONE` | 不衰减 |
| `TIMEOUT` | 超过指定时间未获取则逐步衰减 |
| `CONSTANT` | 持续线性衰减 |
| `OUT_OF_COMBAT` | 脱战后衰减至初始值 |

#### 4.33.4 HUD 显示样式

| 样式 | 说明 |
|------|------|
| `CONTINUOUS` | 连续条（适合蓝量等大上限资源） |
| `SEGMENTED` | 分段格（适合 5 格、10 格等小上限资源） |
| `STACKED_ICONS` | 图标堆叠（适合特殊资源如符印） |

### 4.34 加速值阈值段数据协议

加速值通过阈值分档控制 GCD 和 DOT/HOT 跳频，而不是线性无限压缩。

#### 4.34.1 阈值段定义

```json
{
  "haste_thresholds": [
    {
      "threshold_value": 0,
      "gcd_reduction_ticks": 0,
      "dot_interval_reduction_ticks": 0,
      "label": "无加速"
    },
    {
      "threshold_value": 250,
      "gcd_reduction_ticks": 1,
      "dot_interval_reduction_ticks": 1,
      "label": "一段加速"
    },
    {
      "threshold_value": 500,
      "gcd_reduction_ticks": 2,
      "dot_interval_reduction_ticks": 2,
      "label": "二段加速"
    },
    {
      "threshold_value": 875,
      "gcd_reduction_ticks": 3,
      "dot_interval_reduction_ticks": 3,
      "label": "三段加速"
    },
    {
      "threshold_value": 1400,
      "gcd_reduction_ticks": 4,
      "dot_interval_reduction_ticks": 4,
      "label": "四段加速"
    }
  ],
  "base_gcd_ticks": 30,
  "min_gcd_ticks": 20,
  "lightfoot_gcd_affected": false,
  "cast_time_affected": false,
  "cast_time_affected_configurable": true
}
```

#### 4.34.2 加速的作用域

| 作用对象 | 默认是否受加速影响 | 可配置 |
|----------|-------------------|--------|
| 普通 GCD | ✅ 是 | 否（固定受影响） |
| 轻功 GCD | ❌ 否 | 否（固定不受影响） |
| DOT tick_interval | ✅ 是（需标记 `affected_by_haste`） | 是 |
| HOT tick_interval | ✅ 是（需标记 `affected_by_haste`） | 是 |
| 通道技能 tick_interval | ✅ 是 | 是 |
| 正读条施法时间 | ❌ 否（默认） | 是（可在技能定义中开启） |

#### 4.34.3 运行时计算

实际 GCD = `max(base_gcd_ticks - 当前阈值段对应的 gcd_reduction_ticks, min_gcd_ticks)`

实际 DOT interval = `max(base_tick_interval - 当前阈值段对应的 dot_interval_reduction_ticks, min_tick_interval)`

### 4.35 韧性与控制时长计算协议

韧性用于减少减速、眩晕等控制效果的持续时间。需要一套明确的计算结构。

#### 4.35.1 控制效果分类

| 控制类型 | 是否受韧性减免 | 说明 |
|----------|---------------|------|
| `STUN` | ✅ 是 | 眩晕 |
| `SLOW` | ✅ 是 | 减速 |
| `ROOT` | ✅ 是 | 定身 |
| `SILENCE` | ✅ 是 | 沉默 |
| `DISARM` | ✅ 是 | 缴械 |
| `KNOCKBACK` | ❌ 否 | 击退（位移型控制） |
| `KNOCKDOWN` | ❌ 否 | 击倒（位移型控制） |
| `FEAR` | ✅ 是 | 恐惧 |
| `CHARM` | ✅ 是 | 魅惑 |

#### 4.35.2 韧性减免公式

建议公式结构：

```text
effective_control_duration =
  base_duration * max(1.0 - tenacity_reduction_rate, min_duration_rate)

tenacity_reduction_rate =
  tenacity_value / (tenacity_value + tenacity_constant)
```

其中：

- `tenacity_value`：玩家当前韧性值
- `tenacity_constant`：阻尼常数（决定韧性收益递减速度，建议默认 1000）
- `min_duration_rate`：控制效果最短持续比例（建议默认 0.3，即最多减免 70%）

#### 4.35.3 击倒/击退的特殊处理

击倒和击退属于位移型控制，不受韧性减免持续时间。其规则为：

- 击退距离和击倒持续时间固定，不受韧性影响
- 可被免疫控制类 Buff 抵消（如免疫所有控制）
- 可被特定免疫击退/击倒的 Buff 单独抵消

### 4.36 技能树画布交互规格

技能树编辑器的画布是整个角色自定义流程中最关键的交互界面之一。本节给出画布的具体交互规格。

#### 4.36.1 画布基础操作

| 操作 | 触发方式 | 说明 |
|------|----------|------|
| 平移画布 | 鼠标中键拖拽 / 空格+左键拖拽 | 移动视口位置 |
| 缩放画布 | 滚轮 | 支持 50%~200% 缩放范围 |
| 创建节点 | 右键菜单 → 新建节点 | 在鼠标位置创建空节点 |
| 选中节点 | 左键点击节点 | 选中后右侧面板显示属性 |
| 移动节点 | 左键拖拽节点 | 自由摆放位置 |
| 创建连线 | 从节点输出端口拖向另一节点 | 定义前置关系 |
| 删除节点 | 选中后按 Delete / 右键菜单 | 同时清除相关连线 |
| 删除连线 | 选中连线后按 Delete / 右键菜单 | 仅删除连线 |
| 框选多个节点 | 左键拖拽空白区域 | 批量选中 |
| 批量移动 | 拖拽框选区域 | 保持相对位置 |

#### 4.36.2 节点状态显示

画布上的节点应显示以下状态：

| 状态 | 视觉表现 |
|------|----------|
| 空节点（未绑定技能） | 灰色虚线框 |
| 已绑定技能 | 显示技能图标和名称 |
| 根节点（无前置） | 特殊边框标记 |
| 存在校验错误 | 红色边框 + 警告图标 |
| 被选中 | 高亮边框 + 属性面板同步 |

#### 4.36.3 连线语义与前置分组

- 连线方向代表解锁顺序：A -> B 意味着解锁 B 需要先解锁 A
- 连线显示箭头方向
- 不允许循环依赖（保存时校验）

前置逻辑支持自定义的 AND / OR 分组：

- **默认行为**：一个节点的所有前置连线为 AND 逻辑（需全部解锁）
- **OR 分组**：可在节点属性面板中将前置连线分成若干组，组与组之间为 OR 关系（满足任意一组即可解锁），同一组内为 AND 关系
- **混合示例**：节点 D 需要 (A AND B) OR (C)，则将 A、B 放入第一组，C 放入第二组

前置分组数据结构建议：

```json
{
  "node_id": "node_d",
  "prerequisite_logic": "OR_GROUPS",
  "prerequisite_groups": [
    {
      "group_id": 1,
      "logic": "AND",
      "nodes": ["node_a", "node_b"]
    },
    {
      "group_id": 2,
      "logic": "AND",
      "nodes": ["node_c"]
    }
  ]
}
```

当 `prerequisite_logic` 为 `ALL`（默认）时，等价于所有前置为一个 AND 组；当为 `OR_GROUPS` 时，使用分组逻辑。

画布上的视觉表现建议：

- AND 组内的连线用实线箭头
- 不同 OR 组的连线用不同颜色或虚线与实线区分
- 选中节点时，右侧面板显示当前分组配置，并允许拖拽连线调整组归属

#### 4.36.4 右侧属性面板

选中节点后，右侧面板至少显示：

- 节点名称（可编辑）
- 节点位置坐标
- 绑定技能选择器（从技能库选取）
- 前置节点列表（自动填充，显示连线来源）
- 解锁条件编辑：
  - 最低等级
  - 所需经验
  - 所需技能点
  - 自定义条件（条件模块列表）
- 跳转到技能编辑器（直接编辑该角色对此技能的覆写版本）

### 4.37 角色编辑完整流程图

```mermaid
stateDiagram-v2
    [*] --> RoleList: 打开模组主UI

    RoleList --> CreateRole: 点击"创建角色"
    RoleList --> EditRole: 选中已有角色
    RoleList --> DeleteRole: 删除角色
    RoleList --> DuplicateRole: 复制角色

    CreateRole --> BasicInfo: 进入基础信息页

    state EditRole {
        BasicInfo --> AttributeGrowth: 切换到属性与成长页
        AttributeGrowth --> ResourceConfig: 切换到资源与HUD页
        ResourceConfig --> SkillTreeCanvas: 切换到技能树画布
        SkillTreeCanvas --> SkillEditor: 点击节点 → 跳转技能编辑
        SkillEditor --> SkillTreeCanvas: 返回画布

        BasicInfo --> BasicInfo: 编辑名称/描述/图标
        AttributeGrowth --> AttributeGrowth: 编辑成长曲线
        ResourceConfig --> ResourceConfig: 编辑蓝条/副资源
    }

    state SkillTreeCanvas {
        [*] --> CanvasIdle
        CanvasIdle --> CreateNode: 右键新建节点
        CanvasIdle --> SelectNode: 左键点击节点
        CreateNode --> CanvasIdle: 节点创建完成
        SelectNode --> EditNodeProps: 右侧面板编辑
        SelectNode --> DragNode: 拖拽移动节点
        SelectNode --> DrawConnection: 从端口拖出连线
        EditNodeProps --> BindSkill: 从技能库选取技能
        BindSkill --> EditNodeProps: 绑定完成
        DrawConnection --> CanvasIdle: 连线完成
        DragNode --> CanvasIdle: 释放鼠标
    }

    EditRole --> SaveRole: 保存角色定义
    SaveRole --> ValidationCheck: 校验
    ValidationCheck --> RoleList: 校验通过，返回列表
    ValidationCheck --> EditRole: 校验失败，显示错误
```

### 4.38 视觉载体自定义规格

你提到的"远程攻击实体的模型可以自定义导入"、"激光就是一根柱子"这些想法，本质上是要求视觉载体层支持完整的自定义流程。

#### 4.38.1 视觉载体类型枚举

| 载体类型 | 适用场景 | 说明 |
|----------|----------|------|
| `PARTICLE_ONLY` | 简单粒子效果 | 仅使用粒子系统表现，不创建实体 |
| `BUILTIN_MODEL` | 内置预制模型 | 使用模组提供的预制模型库 |
| `CUSTOM_MODEL` | 自定义模型 | 引用外部模型资源 |
| `SWING_TRAIL` | 挥砍拖尾 | 近战斩击的弧形拖尾 |
| `BEAM_VOLUME` | 光柱/射线体积 | 激光类技能的柱状渲染 |
| `GROUND_DECAL` | 地面法阵/圈 | 贴地纹理投影 |
| `ANIMATED_ENTITY` | 带动画的实体 | 需要 GeckoLib 或类似系统 |

#### 4.38.2 载体行为参数

不论载体类型，都可附加以下通用行为参数：

```json
{
  "carrier": {
    "carrier_type": "CUSTOM_MODEL",
    "model_id": "mm:projectile/dragon_breath",
    "animation_profile": "spiral_expand",
    "scale_curve": {
      "type": "distance_based",
      "start_scale": 0.5,
      "end_scale": 2.0,
      "distance_for_full_scale": 15
    },
    "rotation_curve": {
      "type": "constant_spin",
      "degrees_per_tick": 15
    },
    "color_curve": {
      "type": "gradient",
      "start_color": "#FF6600",
      "end_color": "#FF0000",
      "transition_ticks": 20
    },
    "trail_effect": "mm:vfx/fire_trail",
    "impact_effect": "mm:vfx/explosion_small",
    "sound_on_launch": "mm:sounds/fire_cast",
    "sound_on_impact": "mm:sounds/fire_hit"
  }
}
```

#### 4.38.3 飞行物体积随距离变化

你特别提到"随着飞行距离增加体积逐渐变大"这个需求。`scale_curve` 字段正是为此服务的：

| 缩放曲线类型 | 说明 |
|-------------|------|
| `CONSTANT` | 固定大小 |
| `DISTANCE_LINEAR` | 随飞行距离线性增大 |
| `DISTANCE_EASE_IN` | 缓入增大 |
| `DISTANCE_EASE_OUT` | 缓出增大 |
| `TIME_BASED` | 按存在时间变化 |
| `CUSTOM_KEYFRAMES` | 自定义关键帧 |

#### 4.38.4 V1 载体支持范围与 GeckoLib 集成

V1 正式支持以下全部载体类型：

- `PARTICLE_ONLY`、`BUILTIN_MODEL`、`SWING_TRAIL`、`BEAM_VOLUME`、`GROUND_DECAL`
- `CUSTOM_MODEL` 和 `ANIMATED_ENTITY` — 通过引入 GeckoLib 依赖正式支持

GeckoLib 集成方案：

- V1 正式引入 GeckoLib 作为动画实体依赖
- `ANIMATED_ENTITY` 类型的载体通过 GeckoLib 的 `GeoEntity` + `GeoRenderer` 体系实现
- 技能定义中的 `model_id` 和 `animation_profile` 映射到 GeckoLib 的 `.geo.json` 模型和 `.animation.json` 动画
- 视觉载体协议（`carrier` 字段结构）保持不变，GeckoLib 作为 `ANIMATED_ENTITY` 和 `CUSTOM_MODEL` 的底层渲染实现
- 若未来需要迁移到其他动画系统，只需替换渲染适配层，技能定义 JSON 无需变更

资源组织建议：

- GeckoLib 模型文件放置在 `assets/mirror_moon_engine/geo/` 下
- GeckoLib 动画文件放置在 `assets/mirror_moon_engine/animations/` 下
- GeckoLib 纹理文件放置在 `assets/mirror_moon_engine/textures/entity/skill/` 下
- 内容包导出时一并打包模型、动画和纹理资源

### 4.39 原版属性映射细则

角色属性与 Minecraft 原版属性之间的映射必须精确定义，否则会出现"角色面板显示一个数值、实际战斗表现是另一个数值"的不一致问题。

#### 4.39.1 映射表

| 角色属性 | 原版属性 | 映射方式 |
|----------|----------|----------|
| `max_health` | `minecraft:generic.max_health` | 直接写入，角色切换时同步 |
| `move_speed` | `minecraft:generic.movement_speed` | 通过 AttributeModifier 叠加 |
| `attack_power` | `minecraft:generic.attack_damage` | 仅作为 HUD 显示参考，不用于技能伤害计算 |
| `defense` | `minecraft:generic.armor` | 可选映射，技能系统有独立防御计算 |
| `knockback_resistance` | `minecraft:generic.knockback_resistance` | 通过韧性部分映射 |

#### 4.39.2 映射规则

- 角色系统通过 `AttributeModifier` 管理原版属性，而不是直接 `setBaseValue`
- 使用固定的 modifier UUID 标识技能系统的修改，防止与其他模组冲突
- 角色切换时，先清除旧角色的所有 modifier，再应用新角色的
- 蓝量、副资源等非原版属性走独立系统，不映射到原版属性槽
- 原版盔甲、药水、附魔对属性的影响仍然有效，与角色属性叠加计算

#### 4.39.3 生命值同步策略

原版生命值和角色生命值的关系需要明确：

- `max_health` 通过原版属性系统正式设置
- `current_health` 等于原版 `getHealth()`
- 技能伤害走自定义伤害计算后，通过正式 `DamageSource` 链路作用于实体
- 治疗走 `heal()` 或自定义恢复逻辑
- HUD 生命条可以同时显示角色层面的数值和原版生命值，两者应保持一致

---

## 五、自由技能栏与按钮系统重构

### 5.1 目标

将当前 `CustomButton` 系统从“命令按钮系统”重构为“自由技能栏画布”。

保留当前项目最成熟的能力：

- 自由拖拽
- 尺寸调整
- 贴图
- 悬浮提示
- 快捷键绑定
- HUD 渲染
- 冷却遮罩视觉

彻底收束其正式玩法语义：

- 正式玩法中的按钮不再直接执行聊天命令
- 每个按钮必须绑定技能槽位或技能实例
- 按钮点击与快捷键统一进入正式施法请求

### 5.2 正式接口

#### `SkillButtonSurface`

职责：

- 管理按钮位置、大小、图标、视觉风格
- 管理按钮与技能槽位的绑定关系
- 接收输入并转发施法请求
- 渲染运行时状态

#### `SkillButtonBinding`

建议字段：

```json
{
  "button_id": "btn_skill_01",
  "slot_id": 1,
  "skill_id": "mm:fire_slash",
  "input_binding": {
    "keyboard": "KEY_1",
    "mouse": null
  },
  "style": {
    "size": 32,
    "icon": "mm:icons/fire_slash",
    "theme": "default"
  }
}
```

#### `ButtonRuntimeState`

至少包含：

- `available`
- `cooldownRemaining`
- `gcdActive`
- `charges`
- `casting`
- `channeling`
- `targetMissing`
- `targetOutOfRange`

### 5.3 按钮行为约束

- 按钮布局是自由的，技能语义不是自由的
- 所有按钮状态以服务端同步为准
- 本地允许预压下、高亮、预读条，但必须可被服务端结果覆盖
- 编辑模式仍保留，但其编辑对象改为技能栏布局与按钮展示，而不是正式命令逻辑

### 5.4 命令按钮的去正式化

- 正式玩法中移除“任意聊天命令按钮”定位
- 若需要命令行为，应通过 `COMMAND_SKILL` 落地
- 非技能命令按钮仅可保留为开发/测试工具，不进入正式技能规格主链路

---

## 六、索敌 / 锁定系统重构

### 6.1 目标

将当前散落在 `MouseMixin` / `MinecraftClientMixin` 中的目标选择逻辑，收束为正式的 `TargetingContext`。

### 6.2 正式接口

#### `TargetingContext`

```json
{
  "softCandidate": "entity_id_or_null",
  "hardLock": "entity_id_or_null",
  "groundPreview": {
    "x": 0.0,
    "y": 64.0,
    "z": 0.0
  },
  "cameraProfileId": "topdown_default"
}
```

#### `TargetSnapshot`

施法瞬间发送到服务端的目标快照：

```json
{
  "target_entity_id": 123,
  "ground_pos": { "x": 12.5, "y": 64.0, "z": -8.5 },
  "source_mode": "HARD_LOCK",
  "camera_profile_id": "topdown_default",
  "client_tick": 81234
}
```

### 6.3 三层目标模型

#### 软索敌候选层

- 来源于鼠标射线、自定义 raycast、距离、遮挡与敌友过滤
- 作用是提供“当前最有可能的目标”
- 只做候选，不保证稳定

#### 硬锁定战斗层

- 由玩家明确触发锁定
- 优先服务单体技能、持续引导、连招技能、命令技能的定向上下文
- 目标死亡、失效、超距或遮挡可触发断锁

#### 地面预览层

- 服务地面技能、范围技能、命令技能的落点上下文
- 与实体锁定分离
- 其视觉反馈通过地面投影与 shader 副环表现

### 6.4 默认目标规则

- 单体敌方技能：优先硬锁定，没有则回退软索敌
- 地面技能：优先地面预览点
- 自身技能：目标固定为施法者
- 友方技能：复用同一框架，但切换友方过滤器
- 命令技能：目标模式与普通技能一致，只是效果类型不同

### 6.5 目标域

V1 默认支持：

- 敌方实体完整落地
- 友方实体兼容预留
- 地面预览完整落地

---

## 七、3D 目标显示与 Shader 管线

### 7.1 目标

为索敌与锁定显示新增正式 world-space 视觉层，替代单纯依赖原版 outline 的读图方式。

### 7.2 正式底座

#### `WorldTargetShaderPipeline`

职责：

- 绘制脚下主环
- 绘制外圈副环
- 绘制体积立柱
- 绘制脉冲扫光
- 绘制超距、失效、命中、打断等反馈

### 7.3 默认视觉语义

#### 软索敌

- 细主环
- 轻微呼吸脉冲
- 较弱立柱或无立柱

#### 硬锁定

- 双层圆环
- 明显体积立柱
- 稳定高亮
- 锁定切换时有扫光确认

#### 地面预览

- 地面圆盘或法阵投影
- 有效半径可视化
- 与实体锁定显示明确区分

#### 失效/超距/失败

- 主环颜色退化
- 副环闪烁
- 立柱衰减或断裂

### 7.4 约束

- shader 只读目标状态与技能快照
- shader 不参与命中判定
- shader 不决定施法成功与否
- shader 不替代服务端逻辑
- V1 目标 3D 显示按 **Fabric 原生渲染 / 自定义 shader 管线** 设计
- 技能视觉载体中的 `ANIMATED_ENTITY` 和 `CUSTOM_MODEL` 使用 GeckoLib 渲染，与目标显示 shader 管线互不干扰

---

## 八、统一施法链路与服务端权威

### 8.1 正式施法流程

1. 技能按钮点击或快捷键触发
2. 客户端读取 `SkillButtonBinding` 与 `TargetingContext`
3. 生成 `TargetSnapshot`
4. 发送 `C2S_RequestCast`
5. 服务端校验角色状态、技能解锁、CD/GCD、目标有效性
6. 进入统一施法状态机
7. 执行效果：伤害、Buff、位移、命令、视觉事件
8. 同步运行时结果给 HUD 与目标表现层

### 8.2 客户端职责

- 输入采集
- 按钮画布展示
- 软索敌候选生成
- 地面预览
- 3D shader 目标显示
- 本地即时反馈

客户端不负责：

- 技能最终成败
- 命中结果
- 伤害结果
- Buff 结算
- 命令执行

### 8.3 服务端职责

- 技能装配校验
- 技能解锁校验
- CD/GCD/充能维护
- 目标有效性判定
- 施法状态机
- 效果执行器调度
- 权威同步结果回写

### 8.4 正式逻辑通道

| 通道 | 作用 |
|------|------|
| `C2S_RequestCast` | 请求施法 |
| `C2S_SetLockTarget` | 请求锁定 / 取消锁定目标 |
| `S2C_SyncSkillRuntime` | 同步技能栏、CD、GCD、充能、施法状态 |
| `S2C_CastResult` | 返回施法成功 / 失败及失败码 |
| `S2C_TargetFeedback` | 同步目标失效、断锁、确认锁定等反馈 |
| `S2C_PlaySkillVisual` | 广播技能特效和目标视觉事件 |

### 8.5 失败码最小集合

- `NO_CHARACTER`
- `SLOT_EMPTY`
- `SKILL_NOT_UNLOCKED`
- `ON_COOLDOWN`
- `GCD_ACTIVE`
- `INVALID_TARGET`
- `TARGET_OUT_OF_RANGE`
- `NO_LINE_OF_SIGHT`
- `CAST_STATE_BLOCKED`
- `INSUFFICIENT_RESOURCE`

---

## 九、命令技能：`COMMAND_SKILL`

### 9.1 定位

`COMMAND_SKILL` 是技能系统中的正式基础技能原型，与普通伤害技能、治疗技能、位移技能同级。

其特殊之处不在按钮层，而在效果执行器层。

### 9.2 核心规则

- 内容作者 / OP 在编辑与发布阶段配置命令
- 发布后玩家按普通技能使用
- 命令技能照样进入技能树、技能栏、按钮系统、CD、GCD、目标条件、施法状态机
- 技能按钮不会直接发送聊天命令
- 命令效果必须由服务端命令执行器处理

### 9.3 正式效果类型：`execute_command`

```json
{
  "type": "execute_command",
  "phase": "on_cast",
  "executor": "COMMAND_BLOCK",
  "commands": [
    "function mirror_moon:skills/open_gate"
  ],
  "arguments": {
    "caster": true,
    "target": true,
    "ground_point": false,
    "skill_level": true
  }
}
```

### 9.4 上下文变量冻结集合

仅允许使用以下正式上下文：

- `caster.name`
- `caster.uuid`
- `caster.x`
- `caster.y`
- `caster.z`
- `target.name`
- `target.uuid`
- `target.x`
- `target.y`
- `target.z`
- `ground.x`
- `ground.y`
- `ground.z`
- `skill.id`
- `skill.level`
- `slot.id`
- `world.dimension`

不允许未定义的任意上下文注入。

### 9.5 行为边界

- 命令技能不能绕过目标校验
- 命令技能不能绕过 CD/GCD
- 命令技能不能绕过施法状态机
- 命令技能不能退化为“按钮层命令执行”

---

## 十、数据持久化、资源与热加载

### 10.1 需求描述：定义数据与运行时数据必须分仓

你提到像 FTB 一样把数据存到 `config` 里，这个方向适合“可编辑定义数据”，但不适合把玩家运行时状态也一起塞进去。规格书这里必须把两类数据分开，否则后面一定会遇到数据量膨胀、多人联机冲突、世界存档不隔离、角色进度难同步的问题。

建议冻结以下原则：

1. 可编辑的内容定义数据可以放在外部文件中，方便作者用 UI 或文件系统管理
2. 玩家运行时数据必须跟世界 / 玩家存档绑定，不能只依赖全局 config
3. 编辑器可以导出到类似 FTB 的文件夹结构，但最终运行时要有正式加载入口

### 10.2 内容定义数据

适合外部文件化存储的数据包括：

- 角色定义
- 技能模板库
- 角色技能变体
- 技能树节点与连线图
- 投射物 / 激光 / 区域技能视觉配置
- 按钮皮肤、图标和编辑器布局模板

建议形式：

- 使用 `Codec` 驱动的结构化 JSON
- 采用目录化文件组织，而不是一个超大的总配置文件
- 编辑器工作区可位于 `config/mirror_moon_engine/` 下的专属目录
- 正式发布内容可导出为标准资源 / 数据命名空间结构

### 10.3 玩家长期数据

长期玩家数据至少包含：

- 当前角色
- 已创建或已拥有的角色列表
- 角色等级与经验
- 已解锁技能树节点
- 技能点
- 技能栏装配
- 角色专属按钮布局引用
- 相机配置引用

这类数据推荐挂载到 `ServerPlayerEntity` 生命周期，并持久化到世界 / 玩家存档侧。

### 10.4 运行时数据

运行时状态至少包含：

- 当前施法状态
- CD / GCD / 轻功 GCD
- 当前硬锁定目标
- 当前地面预览快照
- 当前技能栏按钮运行时状态
- 当前生命值、蓝量和副资源值
- 当前 Buff / Debuff / 临时状态标记

### 10.5 资源与热加载

- 按钮图标可继续采用当前贴图缓存模式，但正式资源最终应纳入标准资源命名空间
- 目标 shader 与相关材质应按受控资源刷新设计
- 技能、角色、技能树和视觉配置的重新加载需要走正式编辑器 / 资源刷新入口
- 不将 `F3+T` 作为正式链路

### 10.6 建议目录结构

为了兼顾“游戏内可编辑”和“文件可管理”，建议采用工作区目录 + 导出目录双层结构。

工作区目录示例：

```text
config/mirror_moon_engine/workspace/
  roles/
  skill_templates/
  role_skill_variants/
  skill_trees/
  visuals/
  ui_layouts/
  packs/
```

导出目录示例：

```text
config/mirror_moon_engine/packs/<pack_id>/
  manifest.json
  roles/
  skill_templates/
  role_skill_variants/
  skill_trees/
  visuals/
  ui_layouts/
```

### 10.7 内容包清单与版本字段

每个内容包至少应有一个 `manifest`，包含：

- `pack_id`
- `pack_name`
- `schema_version`
- `pack_version`
- `author`
- `dependencies`
- `created_at`
- `updated_at`

每个具体定义文件至少建议包含：

- `schema_version`
- `content_version`
- `source_pack_id`
- `source_pack_version`

### 10.8 导入、导出与发布流程

建议正式流程如下：

1. 编辑器在工作区创建或修改内容
2. 保存时进行字段级校验
3. 通过“导出内容包”生成可发布目录
4. 服务器或单人世界加载内容包
5. 运行时将内容包编译成内存态定义
6. 玩家进度引用加载后的定义，而不是直接读工作区草稿

这样可以避免“草稿文件直接污染正式运行时”的问题。

### 10.9 玩家进度与世界存档绑定规则

定义数据和玩家进度必须分开版本管理：

- 内容定义数据按 `pack_version` 管理
- 玩家角色进度按世界存档和玩家 UUID 管理
- 当内容包升级时，玩家进度通过稳定的 `id` 和迁移规则重映射

如果某个技能树节点、角色技能或技能模板被删除，迁移器必须定义处理策略：

- 保留旧进度但标记为失效
- 自动回退到默认技能
- 返回未分配技能点
- 记录迁移日志

### 10.10 多人服与客户端资源一致性

联机环境下必须假设“服务器是规则权威，客户端是显示端”。

因此规格书应明确：

- 服务器加载正式内容包并决定技能、角色、技能树定义
- 客户端只接收必要的显示与同步信息
- 若客户端缺少某些视觉资源，应提供降级显示，而不是破坏战斗逻辑
- 若服务器检测到关键定义版本不兼容，应阻止进入正式战斗内容

### 10.10.5 编辑器权限控制

角色、技能、技能树和内容包的创建与编辑属于内容生产行为，不是普通玩家的日常操作。因此编辑器必须有明确的权限控制。

权限规则：

- **编辑器访问权限**：仅 OP（permission level >= 2）可以打开角色编辑器、技能编辑器和技能树编辑器
- **内容保存权限**：仅 OP 可以保存、导出和导入内容包
- **运行时使用权限**：所有玩家均可在运行时选择角色、使用已发布的技能、推进技能树进度
- **数据查看权限**：玩家可以查看自己的角色属性、技能树进度和技能详情，但不可编辑定义

实施要求：

- 编辑器相关的 UI 入口需要在打开前检查权限
- 编辑器发送的保存/修改请求在服务端需二次校验 OP 权限
- 客户端无权限时隐藏编辑入口，不是禁用
- 单人世界中默认拥有 OP 权限
- 多人服中由服务器配置决定权限

### 10.11 版本迁移与兼容策略

这是离完整方案最近、也最容易被遗漏的一层。

文档应明确存在以下迁移器：

- `schema_migrator`
  负责旧文件结构到新结构的转换
- `content_migrator`
  负责技能、角色、技能树定义的字段升级
- `player_state_migrator`
  负责已创建角色、已解锁节点、技能栏装配的兼容转换

迁移策略建议：

1. 先迁移定义数据
2. 再迁移玩家状态
3. 最后做一致性校验
4. 若失败，进入只读保护或回滚到上一个稳定版本

### 10.12 封版前仍需保留为可调参数的部分

为了把这份规格推进到 90% 以上，但不伪造最终平衡结论，以下内容建议在规格中标记为“实现后通过测试调优”：

- 具体伤害系数常数
- 具体暴击与爆伤默认值
- 加速阈值的最终数值
- 首领克制和等级压缩曲线的最终参数
- 目标 shader 的最终颜色和节奏参数

---

## 十一、分阶段改造顺序

### Phase 1：当前代码基线与缺口收束

- 将当前代码基线写入文档
- 明确 `skill` 目录仍是桥接雏形
- 明确当前编译缺口

### Phase 2：按钮系统纯技能化

- 将 `CustomButton` 重构为技能按钮模型
- 将命令执行从按钮层移出
- 建立 `SkillButtonSurface`、`SkillButtonBinding`、`ButtonRuntimeState`

### Phase 3：索敌 / 锁定上下文化

- 将 `crosshairTarget` / `lockOnTarget` 升级为 `TargetingContext`
- 建立 `TargetSnapshot`
- 分离软索敌、硬锁定、地面预览

### Phase 4：统一施法状态机与服务端链路

- 补齐技能运行时缺失类
- 建立正式 `C2S_RequestCast` 和服务端施法入口
- 建立失败码和状态同步

### Phase 5：命令技能执行器

- 新增 `COMMAND_SKILL`
- 新增 `execute_command`
- 实现服务端命令执行器与固定上下文注入

### Phase 6：3D 目标显示

- 建立 `WorldTargetShaderPipeline`
- 将目标状态映射为脚环、立柱、脉冲和失败反馈

### Phase 7：编辑器与内容发布接轨

- 技能编辑器支持按钮展示参数与命令技能配置
- 资源发布链路支持图标与目标视觉资源

---

## 十二、测试与验收场景

### 12.1 按钮系统

- 技能按钮拖拽、贴图、快捷键绑定保留
- 按钮触发统一进入正式施法请求
- 数字键触发技能时，不与原版 Hotbar 切槽冲突

### 12.2 索敌与锁定

- 单体技能在“有硬锁定 / 仅软索敌 / 无目标 / 目标超距”四种状态下反馈正确
- 地面技能能稳定消费地面预览点
- 锁定目标死亡、失效、超距或遮挡时，硬锁定正确断开

### 12.3 命令技能

- 命令技能可正常进入技能栏与技能树
- 命令技能受 CD / GCD / 目标检查约束
- 命令技能可正确读取施法者、目标、地面点、技能等级等上下文变量

### 12.4 同步与权威

- 服务端拒绝施法时，客户端按钮状态、读条、目标反馈被权威结果覆盖
- 目标反馈、技能反馈和按钮运行时状态能独立同步

### 12.5 视觉

- 软索敌、硬锁定、地面预览三种 shader 表现可明确区分
- shader 视觉变化不改变技能命中与施法逻辑

### 12.6 文档真实性

- 文档中所有“当前项目已有能力”都能对应真实代码
- 文档中所有“当前缺失能力”都明确标出
- 不再把未实现运行时误写成已落地基础设施

---

## 十三、实施约束与 AI 工程指令

### 13.1 环境基线

- Minecraft `1.20.1`
- Fabric
- Java `17`
- Yarn 1.20.1

### 13.2 底层红线

- 技能伤害必须使用 `DamageType` 正式链路
- 不使用 `new DamageSource(...)`
- 不通过 `entity.timeUntilRegen = 0` 清无敌帧
- 所有复杂技能数据统一走 Mojang `Codec`
- 服务端权威不可破坏

### 13.3 视觉与资源基线

- V1 正式引入 GeckoLib 作为技能视觉载体的动画实体依赖
- V1 目标 3D 显示（脚环、立柱、脉冲等）仍按 Fabric 原生渲染 / 自定义 shader 管线设计，不依赖 GeckoLib
- GeckoLib 仅服务于技能飞行物、近战特效实体、激光载体等 `ANIMATED_ENTITY` / `CUSTOM_MODEL` 类型的视觉载体
- 目标显示与技能载体的渲染职责严格分开

### 13.4 实施顺序

必须坚持：

1. 先数据
2. 后运行时
3. 再表现层
4. 最后编辑器

### 13.5 对当前仓库的直接说明

在补齐 `ClientSkillData`、`SkillCaster`、`SkillPlayerData`、`ISkillPlayerDataHolder` 之前，任何技能运行时相关桥接代码都只能视为待接管对象，不能视为系统已经落地。

---

## 附录：本版与旧版文档的核心差异

- 不再把“按钮系统集成”写成旧命令按钮的简单复用，而是正式重构为自由技能栏
- 不再把“锁定系统集成”写成独立小节，而是提升为 `TargetingContext` 底座
- 明确引入 `COMMAND_SKILL` 与 `execute_command`
- 明确目标显示必须使用 3D shader / 渲染管线，而不是停留在 outline
- 明确记录当前代码基线与编译缺口，避免终态幻觉

---

## 十四、按钮系统实施细则

### 14.0 需求描述：为什么按钮系统必须重构

从玩家感知来看，当前项目里最成熟、最有辨识度的交互资产其实不是技能运行时，而是这套自由按钮 HUD。玩家已经可以拖动按钮、调整位置、绑定快捷键、看到悬浮提示和冷却遮罩。这说明按钮系统不该被抛弃，也不该被视为临时调试工具，相反，它应该被提升为技能系统的正式操作界面。

但当前按钮模型的问题也很明显：它本质上仍然把按钮理解为“本地命令执行器”。这种做法短期看很灵活，长期看却会让正式玩法失去语义边界。按钮到底代表一个技能、一个聊天命令、一个本地冷却还是一个调试动作，在当前模型里是混在一起的。玩家最终感受到的不是稳定的技能栏，而是一组看起来像技能按钮、实际上却可能各自做不同事情的自由控件。

本节重构的真实需求是：保留当前按钮系统最强的自由度和可视化优势，但把它们全部收束到“技能入口”这个单一语义之下。对玩家来说，按钮应该始终表示一个正式技能槽位或技能实例；对内容作者来说，按钮的摆放可以自由，但按钮背后的运行时语义必须统一、可验证、可同步。

### 14.1 `CustomButton` 到新模型的字段迁移

当前 `CustomButton` 具有明显的“命令按钮”遗留结构，重构时必须拆成三类数据：

| 当前字段 | 去向 | 说明 |
|----------|------|------|
| `id` | `SkillButtonBinding.button_id` | 保留为按钮稳定标识 |
| `displayName` | `SkillButtonViewState.display_name` | 仅负责显示，不再承担技能语义 |
| `x` `y` `size` | `SkillButtonLayout` | 纯布局数据 |
| `imagePath` | `SkillButtonStyle.icon_source` | 视为按钮皮肤或图标来源 |
| `keyCode` | `SkillButtonBinding.input_binding` | 转为正式输入映射 |
| `command` | 删除或迁移为调试工具配置 | 正式玩法中不再保留 |
| `cooldownTicks` | 删除 | 正式冷却由服务端运行时维护 |
| `color` `hoverColor` `cooldownColor` | `SkillButtonStyle.theme` | 改为风格层参数 |
| `lastUsedTime` | 删除 | 客户端不再维护正式冷却 |

建议重构后的按钮数据拆分为：

- `SkillButtonBinding`
- `SkillButtonLayout`
- `SkillButtonStyle`
- `ButtonRuntimeState`
- `EditorOnlyButtonDraft`

### 14.2 `SkillButtonBinding` 建议结构

```json
{
  "button_id": "btn_skill_01",
  "slot_id": 1,
  "skill_id": "mm:fire_slash",
  "input_binding": {
    "primary_key": "KEY_1",
    "secondary_key": null,
    "mouse_button": null
  },
  "activation_policy": {
    "allow_click": true,
    "allow_hotkey": true,
    "require_focus_free": true
  }
}
```

字段约束：

- `slot_id` 是正式技能栏语义主键
- `skill_id` 用于装配校验和显示
- `input_binding` 必须可被消费，防止和原版 Hotbar 冲突
- `activation_policy` 决定按钮是否在 UI 打开、编辑模式、聊天框等状态可触发

### 14.3 `ButtonRuntimeState` 建议结构

```json
{
  "available": true,
  "cooldown_remaining_ticks": 0,
  "cooldown_total_ticks": 0,
  "gcd_active": false,
  "charges_current": 2,
  "charges_max": 2,
  "casting": false,
  "channeling": false,
  "target_missing": false,
  "target_out_of_range": false,
  "failure_code": null
}
```

显示优先级建议固定为：

1. `casting/channeling`
2. `failure_code`
3. `target_missing/target_out_of_range`
4. `gcd_active`
5. `cooldown_remaining`
6. `charges_current`
7. `available`

### 14.4 按钮触发链路

按钮系统实施时必须满足以下顺序：

1. 判断当前是否在技能可输入上下文
2. 判断按钮绑定是否有效
3. 采集 `TargetingContext`
4. 生成 `TargetSnapshot`
5. 调用 `ClientCastGateway`
6. 消费原版输入事件
7. 等待服务端回写运行时状态

明确禁止：

- 按钮层直接 `sendChatCommand`
- 按钮层自行决定正式冷却
- 按钮层跳过目标采集直接视为技能成功

### 14.5 编辑模式与正式模式分离

编辑模式保留：

- 拖拽按钮
- 改尺寸
- 改图标
- 改样式
- 绑定快捷键

编辑模式不得保留为正式玩法能力：

- 修改命令体
- 直接写聊天命令
- 直接写正式运行时状态

---

## 十五、索敌 / 锁定实施细则

### 15.0 需求描述：索敌系统要解决什么体验问题

在俯视角战斗里，目标理解不是附属功能，而是核心体验本身。玩家的镜头更高、场面更密、实体更多，原版第一人称那种“我把准星对过去就算瞄准”的交互方式并不适合作为正式技能战斗入口。尤其是在移动、转向、镜头偏移和群体敌人同时出现时，如果没有稳定的索敌体系，玩家会很难判断自己到底会打到谁、当前锁的是谁、地面技能会落在哪里。

当前项目已经有鼠标筛选和锁定原型，这说明需求方向是对的；但它还没有被整理成一种玩家可理解的战斗语言。现在最需要的不是再加更多散逻辑，而是把目标理解正式拆成三个层次：软索敌告诉玩家“系统认为你现在最可能想打谁”，硬锁定告诉玩家“当前单体战斗对象已经被确认”，地面预览告诉玩家“范围技能会落到哪里”。这三层一旦清楚，俯视角战斗才会稳定。

因此，本节的真实需求不是“做一个更复杂的锁定系统”，而是建立一种稳定、可预期、不会因为镜头抖动和输入细节而频繁失真的目标语义。玩家需要的是可靠感，而不是聪明但不稳定的自动瞄准。

### 15.1 候选目标评分规则

软索敌候选层建议按统一评分公式排序：

```text
score =
  distance_weight
+ angle_weight
+ visibility_weight
+ target_type_weight
+ previous_target_bias
```

推荐默认权重：

- 距离最近优先
- 鼠标射线命中优先于仅在范围内
- 未被遮挡优先
- 敌对目标优先于友方扩展目标
- 当前已锁定目标在短时窗口内获得稳定偏置，防止镜头抖动导致候选跳变

### 15.2 硬锁定生命周期

硬锁定应明确具有以下状态：

- `NONE`
- `PENDING_CONFIRM`
- `ACTIVE`
- `LOST`
- `COOLDOWN_BLOCKED`

断锁触发条件默认包括：

- 目标死亡
- 目标离开最大锁定距离
- 目标连续多帧不可见
- 技能/系统显式要求断锁
- 玩家手动取消

### 15.3 地面预览规则

地面预览点必须满足：

- 来源于当前相机 profile 下的世界射线或平面投影
- 可独立于实体锁定存在
- 超出技能允许范围时标记为 `invalid_preview`
- 被遮挡或无法落地时标记为 `no_ground_solution`

### 15.4 目标快照回放规则

服务端收到 `TargetSnapshot` 后必须二次校验：

- 实体是否仍存在
- 实体是否仍满足敌友过滤
- 地面点是否仍在允许范围
- 施法者状态是否允许使用该快照

快照只作为“施法意图”，不作为最终结果。

### 15.5 目标切换与循环锁定

若后续加入循环切目标，推荐规则：

- 同屏可见目标按候选评分排序
- 切换只在当前目标集合中进行
- 切换时保留相机跟随与 shader 确认动画
- 地面技能不参与循环锁定

---

## 十六、`COMMAND_SKILL` 实施细则

### 16.0 需求描述：为什么需要 `COMMAND_SKILL`

当前项目除了常规技能诉求之外，还有一个非常现实的内容生产需求：很多玩法并不是单纯的伤害、治疗或位移，而是需要触发函数、开关机关、切换战斗阶段、召唤单位、推进剧情、触发特效链或与数据包脚本联动。如果这些能力继续停留在“按钮点一下执行一串命令”的层级，它们就永远游离在正式技能系统之外，无法共享冷却、目标条件、施法反馈和服务端权威。

`COMMAND_SKILL` 的需求价值就在这里。它不是为了给玩家一个更强的作弊入口，而是为了给内容作者一个正规的脚本型技能原语。玩家使用它时，感知上它仍然是一个技能；内容作者配置它时，可以借助命令方块级能力组织复杂效果；系统维护它时，又能把它纳入统一的技能约束，不让它绕过目标、CD、GCD、资源和同步链路。

换句话说，本节不是在为“命令按钮合法化”背书，而是在把原本散落在按钮层、调试层和脚本层的能力，正式收编进技能系统。

### 16.1 最小数据结构

```json
{
  "id": "mm:open_gate",
  "name": "开门术",
  "cast_mode": "INSTANT",
  "target_mode": "TARGETED",
  "gcd_policy": "NORMAL",
  "cooldown": 60,
  "conditions": [
    { "type": "target_in_range", "range": 12 }
  ],
  "effects": [
    {
      "type": "execute_command",
      "phase": "on_cast",
      "executor": "COMMAND_BLOCK",
      "commands": [
        "function mirror_moon:skills/open_gate"
      ],
      "arguments": {
        "caster": true,
        "target": true,
        "ground_point": false,
        "skill_level": true
      }
    }
  ]
}
```

### 16.2 `execute_command` 建议字段

| 字段 | 说明 |
|------|------|
| `phase` | 在 `on_cast` / `on_hit` / `on_cast_end` 等时机执行 |
| `executor` | 默认 `COMMAND_BLOCK` |
| `commands` | 顺序执行的命令列表 |
| `arguments` | 上下文变量启用开关 |
| `stop_on_error` | 失败时是否停止后续命令 |
| `result_policy` | 如何将命令失败映射为技能失败或仅记录日志 |

### 16.3 上下文注入格式

建议统一使用模板占位格式，而不是任意字符串求值：

```text
${caster.name}
${caster.x}
${target.uuid}
${ground.z}
${skill.level}
${slot.id}
${world.dimension}
```

处理规则：

- 未声明的变量占位直接报校验错误
- 允许的变量必须在编辑器与校验器中可见
- 变量展开在服务端完成
- 展开后再执行命令

### 16.4 失败处理

命令技能必须区分三层失败：

- 技能前置失败：技能不进入命令执行阶段
- 命令执行失败：技能已释放，但效果执行器失败
- 同步失败：客户端未正确展示结果，但服务端权威结果成立

建议新增或保留以下错误码：

- `COMMAND_CONTEXT_MISSING`
- `COMMAND_EXECUTION_FAILED`
- `COMMAND_TEMPLATE_INVALID`

### 16.5 安全与边界

文档中必须写死以下约束：

- 内容作者负责配置命令体，普通玩家运行时不可编辑
- 命令技能属于正式技能，不是 GM 面板按钮
- 命令技能不能绕过目标模式
- 命令技能不能绕过资源与施法互斥
- 命令技能不能在按钮层退化成任意聊天命令执行

---

## 十七、网络同步详细契约

### 17.0 需求描述：为什么同步不能继续零散

技能战斗一旦进入正式玩法，按钮状态、目标状态、锁定状态、命令执行结果和视觉反馈就不能再各自维护一套“自己觉得对的结果”。客户端当然需要高响应，需要立刻显示按钮被按下、候选目标变化、地面预览刷新和锁定反馈，但这些都只能是响应速度层面的本地表现，不能变成正式规则。

当前仓库里已经能看出这种风险的雏形：按钮曾经自己算冷却、命令执行曾经能走聊天命令旁路、目标与锁定状态也有大量客户端局部判断。如果这些逻辑继续并行增长，玩家最终会遇到最糟糕的体验之一：屏幕上显示“能放”，服务端判定“不能放”；客户端以为已经锁住，服务端却认为目标已失效；命令技能表面成功触发，实际上服务端没有正式记录。

所以本节的真实需求不是“多定义几个包”，而是建立一条唯一可信的施法事实链。客户端负责快，服务端负责准；客户端负责把意图表达完整，服务端负责把结果定义清楚。只有这样，按钮系统、索敌系统和命令技能才可能共享同一套战斗语义。

### 17.1 `C2S_RequestCast`

建议最小载荷：

```json
{
  "skill_id": "mm:fire_slash",
  "slot_id": 1,
  "target_snapshot": {
    "target_entity_id": 123,
    "ground_pos": null,
    "source_mode": "HARD_LOCK",
    "camera_profile_id": "topdown_default",
    "client_tick": 81234
  }
}
```

### 17.2 `S2C_SyncSkillRuntime`

建议用途：

- 同步每个技能槽位运行时状态
- 同步 GCD 池状态
- 同步读条与引导
- 同步命令技能是否处于执行后等待反馈

建议结构：

```json
{
  "gcd": {
    "active": true,
    "remaining_ticks": 12
  },
  "slots": [
    {
      "slot_id": 1,
      "skill_id": "mm:fire_slash",
      "runtime": {
        "available": false,
        "cooldown_remaining_ticks": 20,
        "target_missing": false
      }
    }
  ]
}
```

### 17.3 `S2C_CastResult`

建议结构：

```json
{
  "skill_id": "mm:fire_slash",
  "slot_id": 1,
  "result": "FAILED",
  "failure_code": "TARGET_OUT_OF_RANGE"
}
```

结果类型建议最少包含：

- `SUCCESS`
- `FAILED`
- `INTERRUPTED`
- `REJECTED`

### 17.4 `C2S_SetLockTarget`

最小职责：

- 锁定实体
- 取消锁定
- 服务端确认硬锁定上下文

建议结构：

```json
{
  "target_entity_id": 123,
  "action": "LOCK"
}
```

### 17.5 `S2C_TargetFeedback`

用途：

- 服务端确认锁定成功
- 目标失效断锁
- 目标超距
- 地面预览被判无效

### 17.6 同步频率建议

- 施法结果：事件驱动，立即发送
- 槽位运行时状态：增量同步优先
- 目标反馈：事件驱动
- shader 强反馈：按视觉事件广播，而不是每 tick 全量同步

---

## 十八、3D 目标显示技术细则

### 18.0 需求描述：为什么目标显示必须做成 3D world-space 效果

俯视角战斗最怕的一件事，就是“玩家其实已经选中了目标，但看不清自己当前到底在和谁交互”。原版 outline 或准星高亮在近距离、低密度场景里还能勉强成立，但一旦进入成群敌人、体型差异大、遮挡频繁、镜头有偏移的环境，单纯依赖 outline 很难承担正式战斗反馈。它不能充分表达软索敌、硬锁定和地面预览的差异，也很难在不打断操作的前提下提供稳定读取。

因此，本项目需要的不是单纯“更炫”的特效，而是更可靠的战斗可读性。脚下主环让玩家一眼知道当前战斗对象，副环和脉冲帮助区分候选与确认状态，体积立柱让目标在拥挤场景里仍然能从空间上被看到，失效态和超距态则让玩家知道为什么技能没有按预期生效。这些反馈必须存在于世界空间里，而不是全部堆到 HUD 上，因为玩家的注意力在战场，不在面板。

本节的需求重点是让目标显示承担“战斗语言”的角色。它服务的是判断与操作，不是单独炫技；它必须帮助玩家更快读懂战场，而不是制造额外视觉噪音。

### 18.1 渲染阶段建议

推荐按以下阶段组织：

1. 目标状态采样
2. 世界空间基础几何构建
3. 深度与遮挡处理
4. 主环绘制
5. 副环绘制
6. 体积立柱绘制
7. 脉冲 / 命中 / 断锁等瞬态特效叠加

### 18.2 数据来源

shader 管线只读取：

- `TargetingContext`
- 当前技能按钮对应技能的目标需求
- 服务端回写的施法结果
- 相机 profile 参数

不得直接读取：

- 伤害结果内部计算状态
- 命令执行器内部状态
- 任意未同步的客户端猜测值

### 18.3 遮挡与深度规则

建议默认策略：

- 主环始终贴地
- 立柱受深度测试但允许弱透视衰减
- 被实体或地形遮挡时，不是完全消失，而是降低亮度与饱和度
- 目标超距时不隐藏，只改为失效态

### 18.4 兼容与降级

若 shader 管线不可用，降级顺序建议为：

1. 保留地面主环与简化立柱
2. 退化为简单 world-space quad
3. 最低保底为 outline + HUD 目标框

### 18.5 性能预算建议

文档里应明确以下预算：

- 单玩家同时显示的高优先级目标 ring 数量上限
- 单帧最大目标显示批次数
- 失效目标反馈的最大保留时长
- 地面预览刷新的最大频率

示例建议：

- 同屏硬锁定高亮：1
- 同屏软索敌候选高亮：1~3
- 地面预览：1
- 命中特效保留：6~10 tick

---

## 十九、实施级验收清单

### 19.1 文档层验收

- 是否明确区分当前已存在能力与待实现能力
- 是否给出按钮迁移表
- 是否给出命令技能正式结构
- 是否给出正式同步通道
- 是否给出 shader 职责边界和降级方案

### 19.2 运行时层验收

- 客户端不再以按钮本地时间计算正式冷却
- 技能按钮不再直接执行聊天命令
- 施法请求统一通过正式网关发送
- 命令技能上下文变量受白名单约束

### 19.3 表现层验收

- 软索敌、硬锁定、地面预览三种反馈有清晰视觉差异
- 失败码可映射到按钮与目标显示
- 视觉变化不改变服务端判定

---

## 二十、当前仓库到目标架构的代码映射

本章将前文定义的正式抽象，直接映射到当前仓库已有类、Mixin 与待新增包结构，避免后续实施时再次陷入“概念正确但不知道从哪里下刀”的状态。

### 20.1 核心抽象映射总表

| 正式抽象 | 当前仓库入口 | 当前职责现状 | 重构方向 | 建议最终归属 |
|----------|--------------|--------------|----------|--------------|
| `CombatCameraProfile` | `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/CameraMixin.java` `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/GameRendererMixin.java` `src/main/java/com/ultimate_kevin/mirror_moon_engine/mod/Mod.java` | 相机偏移、俯视角、缩放和若干全局状态混在一起 | 从全局变量抽离为可配置 profile 数据与 profile 解析器 | `skill/camera/` |
| `TargetingContext` | `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/MouseMixin.java` `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/MinecraftClientMixin.java` `src/main/java/com/ultimate_kevin/mirror_moon_engine/mod/Mod.java` | 鼠标射线、候选实体、锁定目标、地面点击上下文混杂在输入逻辑里 | 拆成候选采样、硬锁定维护、地面预览三个子域 | `skill/targeting/` |
| `SkillButtonSurface` | `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButton.java` `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButtonManager.java` `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/InGameHudMixin.java` | 自由按钮 HUD 已成熟，但仍带命令按钮遗留模型 | 保留画布能力，去掉正式玩法中的命令语义 | `skill/ui/` |
| `SkillButtonBinding` | `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButton.java` `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/SkillButtonBridge.java` | 按钮已能绑定技能 ID，但字段边界仍然模糊 | 分裂为绑定、布局、样式、运行时四层数据 | `skill/ui/model/` |
| `ClientCastGateway` | `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/ClientCastGateway.java` | 已存在施法网关雏形，但仍保留 `executeCommand` 旁路 | 变成唯一客户端施法入口，只发送正式施法请求 | `skill/client/` |
| `C2S_RequestCast` | `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/network/c2s/CastSkillC2SPacket.java` | 当前只发送 `skillId`，目标快照与槽位语义缺失 | 升级为正式载荷协议，附带 `slotId` 与 `TargetSnapshot` | `skill/network/c2s/` |
| `WorldTargetShaderPipeline` | 当前仓库无正式实现，仅有 outline / HUD 高亮基础 | 目标高亮仍以现成客户端反馈为主 | 新增独立世界空间渲染入口，消费目标状态快照 | `skill/client/render/` |
| `COMMAND_SKILL` | 当前仓库无正式实现 | 按钮层与客户端网关仍残留聊天命令执行思路 | 迁移到服务端效果执行器，纳入正式施法状态机 | `skill/runtime/effect/` |

### 20.2 当前相机与输入资产的可复用边界

当前代码中，与俯视角战斗最相关的真实入口是：

- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/CameraMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/GameRendererMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/KeyboardMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/KeyboardInputMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/MinecraftClientMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/ClientInit.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mod/Mod.java`

这些代码已证明当前项目具备以下可直接复用能力：

1. 可切换的俯视战斗相机
2. 热键注册与客户端输入拦截
3. 锁定键、取消锁定键、编辑模式键
4. 视角变化下的基础交互改写

但实施时必须明确切分：

- `ClientInit` 保留“输入入口注册”，不再承担技能决策
- `Mod` 中的全局字段应逐步迁移到正式上下文对象
- `MinecraftClientMixin` 不应继续充当技能系统的事实总控制器
- `KeyboardMixin` 与 `KeyboardInputMixin` 只保留输入消费与模式切换，不保留目标判定本体

### 20.3 按钮系统的仓库映射与迁移顺序

当前与按钮系统直接相关的真实文件为：

- `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButton.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButtonManager.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/ButtonConfigScreen.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/InGameHudMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/api/HotbarClickHandler.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/SkillButtonBridge.java`

建议迁移顺序固定为：

1. 先给 `CustomButton` 做字段瘦身，把命令字段降级为编辑器草稿字段
2. 再把 `SkillButtonBridge` 从“自动塞按钮”升级为“同步正式槽位绑定”
3. 再把 `InGameHudMixin` 中的按钮渲染读取源切到 `ButtonRuntimeState`
4. 最后处理 `HotbarClickHandler` 与数字键冲突，让 Hotbar 输入被技能槽位系统一致接管

对应的实施边界应写死如下：

- `CustomButton` 负责“看起来像什么、摆在哪里”
- `SkillButtonBinding` 负责“它到底代表哪个槽位和技能”
- `ButtonRuntimeState` 负责“它现在能不能按、为什么不能按”
- `ButtonConfigScreen` 负责编辑器，不负责正式运行时逻辑

### 20.4 索敌与锁定系统的仓库映射与拆分要求

当前与索敌直接耦合的真实文件为：

- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/MouseMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/MinecraftClientMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mod/Mod.java`

当前状态的主要问题不是“功能没有”，而是“功能耦合方式过重”：

- `MouseMixin` 同时承担射线、目标采样、输入改写、实体筛选、交互判定
- `Mod.crosshairTarget` 与 `Mod.lockOnTarget` 用全局字段持有目标上下文
- 目标候选与正式锁定没有抽象边界
- 地面预览与实体锁定没有统一快照格式

因此实施文档中必须明确拆成至少四个服务：

1. `TargetProbeService`
2. `SoftTargetResolver`
3. `HardLockTracker`
4. `GroundPreviewResolver`

其中：

- `TargetProbeService` 负责从相机和鼠标生成原始候选
- `SoftTargetResolver` 负责评分和排序
- `HardLockTracker` 负责锁定生命周期
- `GroundPreviewResolver` 负责地面技能点位

`MouseMixin` 重构后的理想定位应是“把原版输入转交给目标服务和施法网关”，而不是继续承载所有细节。

### 20.5 网络与技能桥接层的仓库映射

当前技能桥接最关键的文件为：

- `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/ClientCastGateway.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/SkillButtonBridge.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/network/c2s/CastSkillC2SPacket.java`

其中暴露出的真实现状非常重要：

1. `ClientCastGateway.requestCast(String skillId)` 已经存在，证明“统一客户端施法出口”这个方向与现有代码兼容
2. `ClientCastGateway.executeCommand(String command)` 仍然存在，说明当前仓库仍保留客户端命令旁路
3. `CastSkillC2SPacket.create(String skillId)` 只传 `skillId`，证明协议尚未进入正式目标快照阶段
4. `CastSkillC2SPacket` 已经尝试把服务端施法接到 `SkillCaster.tryCast(player, skillId, null)`，说明服务端权威方向已经开始，但核心运行时缺类

文档实施时必须要求：

- 保留 `requestCast`，但扩展为发送 `slotId + TargetSnapshot`
- 删除或隔离 `executeCommand`
- 将 `CastSkillC2SPacket` 升级为正式 `C2S_RequestCast`
- 不允许未来再引入第二个平行施法入口

### 20.6 目标显示渲染入口的仓库落点

当前仓库没有正式 shader 目标显示实现，因此文档必须给出明确新增落点，避免后续实现时把渲染逻辑重新塞回 `InGameHudMixin` 或 `MinecraftClientMixin`。

建议新增包结构：

```text
skill/client/render/
  WorldTargetShaderPipeline.java
  WorldTargetRenderState.java
  TargetRingMeshBuilder.java
  TargetBeamRenderer.java
  TargetFeedbackPalette.java
```

现有文件的关系应为：

- `InGameHudMixin` 继续负责 HUD 层按钮和提示
- 世界空间目标显示单独走渲染事件或世界渲染注入点
- `WorldTargetShaderPipeline` 只消费 `TargetingContext` 和服务端反馈

### 20.7 推荐的新包与类落地清单

建议 V1 重构最先引入以下新包：

```text
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/
  camera/
  targeting/
  ui/
  runtime/
  network/
  client/render/
```

建议最先落地的类：

| 类名 | 作用 | 第一批实施优先级 |
|------|------|------------------|
| `CombatCameraProfile` | 定义俯视优先相机参数 | 高 |
| `TargetingContext` | 聚合软索敌、硬锁定、地面预览 | 高 |
| `TargetSnapshot` | 施法瞬间快照 | 高 |
| `SkillButtonBinding` | 按钮与槽位/技能绑定 | 高 |
| `ButtonRuntimeState` | 统一按钮显示状态 | 高 |
| `C2S_RequestCastPayload` | 正式施法协议载荷 | 高 |
| `HardLockTracker` | 锁定生命周期维护 | 中 |
| `GroundPreviewResolver` | 地面预览点位 | 中 |
| `WorldTargetShaderPipeline` | 3D 目标显示 | 中 |
| `CommandSkillExecutor` | 服务端命令效果执行器 | 中 |

---

## 二十一、关键时序图与状态机

本章给出最少应写进工程文档的关键链路图。若后续实施文档与这里的时序图冲突，以本章链路约束为准。

### 21.1 技能按钮触发正式施法时序

```mermaid
sequenceDiagram
    participant Player as 玩家输入
    participant Button as SkillButtonSurface
    participant Target as TargetingContext
    participant Gateway as ClientCastGateway
    participant Packet as C2S_RequestCast
    participant Server as SkillCastService
    participant Runtime as SkillRuntimeState
    participant Visual as S2C_Feedback

    Player->>Button: 点击按钮 / 按下热键
    Button->>Button: 校验按钮绑定与输入上下文
    Button->>Target: 读取 hardLock / softCandidate / groundPreview
    Target-->>Button: 返回 TargetSnapshot
    Button->>Gateway: requestCast(slotId, skillId, targetSnapshot)
    Gateway->>Packet: 编码正式施法请求
    Packet->>Server: 发送到服务端
    Server->>Server: 校验技能解锁、CD、GCD、目标、资源
    alt 校验成功
        Server->>Runtime: 进入施法状态机
        Runtime-->>Visual: 同步运行时状态与表现事件
        Visual-->>Button: 更新冷却/GCD/读条
        Visual-->>Target: 更新目标反馈与命中确认
    else 校验失败
        Server-->>Visual: 返回 CastResult(failure_code)
        Visual-->>Button: 显示按钮失败态
        Visual-->>Target: 显示目标超距/失效态
    end
```

### 21.2 硬锁定生命周期状态机

```mermaid
stateDiagram-v2
    [*] --> NONE
    NONE --> PENDING_CONFIRM: 玩家请求锁定
    PENDING_CONFIRM --> ACTIVE: 服务端确认
    PENDING_CONFIRM --> NONE: 请求取消 / 校验失败
    ACTIVE --> LOST: 目标死亡 / 超距 / 遮挡过久
    ACTIVE --> NONE: 玩家主动取消
    LOST --> NONE: 清理完成
    ACTIVE --> COOLDOWN_BLOCKED: 系统强制断锁
    COOLDOWN_BLOCKED --> NONE: 阻断结束
```

### 21.3 地面技能预览与施法时序

```mermaid
sequenceDiagram
    participant Camera as CombatCameraProfile
    participant Ground as GroundPreviewResolver
    participant UI as SkillButtonSurface
    participant Gateway as ClientCastGateway
    participant Server as SkillCastService
    participant Shader as WorldTargetShaderPipeline

    Camera->>Ground: 提供当前相机参数与射线
    Ground->>Ground: 解算地面交点
    Ground-->>Shader: 输出预览位置与有效性
    UI->>Ground: 请求当前 groundPreview
    Ground-->>UI: 返回 TargetSnapshot.ground_pos
    UI->>Gateway: 请求施法
    Gateway->>Server: 发送带 ground_pos 的施法请求
    Server->>Server: 二次校验距离、遮挡、落点合法性
    Server-->>Shader: 返回成功/失败反馈
```

### 21.4 `COMMAND_SKILL` 的正式执行链路

```mermaid
sequenceDiagram
    participant Button as SkillButtonSurface
    participant Gateway as ClientCastGateway
    participant Server as SkillCastService
    participant Runtime as SkillRuntimeState
    participant Executor as CommandSkillExecutor
    participant Command as ServerCommandSource
    participant Feedback as S2C_CastResult

    Button->>Gateway: requestCast(slotId, commandSkillId, targetSnapshot)
    Gateway->>Server: C2S_RequestCast
    Server->>Runtime: 校验解锁、目标、资源、CD、GCD
    alt 进入施法
        Runtime->>Executor: 执行 execute_command 效果
        Executor->>Executor: 展开白名单上下文变量
        Executor->>Command: 以服务端命令执行器运行命令列表
        Command-->>Executor: 返回执行结果
        Executor-->>Feedback: 成功或命令执行失败
    else 前置失败
        Server-->>Feedback: failure_code
    end
```

### 21.5 失败码传播链路

```mermaid
flowchart LR
    A["服务端前置校验失败"] --> B["S2C_CastResult(failure_code)"]
    B --> C["ButtonRuntimeState.failure_code"]
    B --> D["TargetFeedbackState"]
    C --> E["按钮变灰 / 遮罩 / 失败闪烁"]
    D --> F["目标超距 / 失效 / 断锁视觉"]
```

### 21.6 时序图约束说明

本章时序图表达的不是“理想参考”，而是实施时不可破坏的约束：

1. 所有正式施法都必须经过 `ClientCastGateway`
2. 所有正式目标判定都必须允许服务端二次校验
3. `WorldTargetShaderPipeline` 只能消费反馈，不能反向决定命中
4. `COMMAND_SKILL` 只能在服务端效果执行阶段触发命令
5. 按钮显示、目标显示、命令技能反馈都必须能被同一份失败码驱动

---

## 二十二、按包和文件切分的实施落点

本章用于把“改造顺序”进一步落到代码包和文件层级，方便后续执行阶段分批实施。

### 22.1 第一批必须改的旧文件

| 文件 | 必改原因 | 改造目标 |
|------|----------|----------|
| `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButton.java` | 字段边界仍是命令按钮模型 | 拆成显示数据与绑定数据 |
| `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/ClientCastGateway.java` | 仍保留聊天命令旁路 | 收敛成唯一施法出口 |
| `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/network/c2s/CastSkillC2SPacket.java` | 协议载荷过薄 | 升级为正式施法请求 |
| `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/MouseMixin.java` | 逻辑过于混杂 | 抽出目标服务与输入消费 |
| `src/main/java/com/ultimate_kevin/mirror_moon_engine/mod/Mod.java` | 目标/相机全局状态过多 | 渐进迁移到上下文对象 |

### 22.2 第一批新增文件建议

```text
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/targeting/TargetingContext.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/targeting/TargetSnapshot.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/targeting/HardLockTracker.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/targeting/GroundPreviewResolver.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/ui/SkillButtonSurface.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/ui/model/SkillButtonBinding.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/ui/model/ButtonRuntimeState.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/render/WorldTargetShaderPipeline.java
src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/runtime/effect/CommandSkillExecutor.java
```

### 22.3 第二批接管文件建议

第二批再处理下列文件，可以降低第一批重构的耦合风险：

- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/InGameHudMixin.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/ButtonConfigScreen.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/api/HotbarClickHandler.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/ClientInit.java`
- `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/MinecraftClientMixin.java`

### 22.4 迁移完成判据

当以下条件全部满足时，才算当前仓库真正完成了“从现有功能到技能底座”的第一轮接管：

1. 按钮点击与数字键不再直接依赖聊天命令
2. `MouseMixin` 中的目标逻辑已迁移到 `skill/targeting/`
3. `CastSkillC2SPacket` 已具备 `TargetSnapshot` 级别载荷
4. 服务端存在正式 `CommandSkillExecutor`
5. 目标 3D 表现已有独立世界空间渲染入口
6. `Mod.lockOnTarget` 与 `Mod.crosshairTarget` 不再是正式技能系统唯一事实来源
