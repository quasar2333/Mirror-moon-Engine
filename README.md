> 当前主分支：**2.3.81 / 协议 58**。源码与本版必需的 UI 构建素材一起保存；素材由 Git LFS 管理，构建后全部内置于单个模组 JAR。完整 UI 迁移仍在进行，范围与缺项见 [迁移状态](doc/JX3_MIGRATION_STATUS.md)。

# Mirror Moon Engine

拉取源码前安装 Git LFS；已有克隆先执行 `git lfs install`、`git lfs pull`，再使用 Java 17 运行 `./gradlew build`（Windows 使用 `gradlew.bat build`）。当前素材的 SHA-256 和大小由 [构建清单](handoff/jx3/embedded-ui-reference.json) 锁定，构建时自动校验。安装只需 `build/libs/mirror_moon_engine-2.3.81.jar`，不需要外置资源包；多人服客户端与服务器需同时更新。

[新电脑接手资料](先看这里-新电脑接手.md)保留早期交接记录；其中“不上传素材”的历史说明已由本版 Git LFS 构建输入取代。以下版本说明保留历史内容。

面向第三人称 RPG / MMO 的 Minecraft Java **1.20.1 / Forge** 引擎。包含独立镜头、摇杆 / 传统操作、目标选择、服务器技能判定，以及可导入模型动画的游戏内技能工坊。

**2.3.13** 为工坊、武学、角色、背包和战斗栏统一山水墨青、青玉与暖金样式，保留原有编辑和拖动操作。系统坐骑免受伤害，骑乘生命图标、目标生命条和头顶生命条隐藏；坐骑气力仍独立保留，普通原版马不受影响。轻功用完段数后静默忽略多余空格，落地恢复段数。网络协议为 14，多人服两端同时更新。

**2.3.12** 保留施放消耗界面，获得资源直接填正数；旧版扣除事件仍按原数值执行。敌方单体招式在没有目标时由服务器选择范围内最近的可见有效目标并锁定，已有目标时保留原选择。受到或造成实际伤害进入战斗状态，连续 20 秒无伤害自动退出；战斗期间禁用大轻功，普通战斗冲刺保留。状态不能驱散，切图、重连保留计时。网络协议为 13，多人服两端同时更新。

**2.3.11** 在技能工坊的「服务器」「草稿」列表下方加入删除按钮，确认弹窗显示名称和唯一标识。删除前自动备份；服务器技能删除后同步移除技能栏和 NPC 绑定，重载或重启也不会重新出现。招式库保留为只读范例，草稿删除独立于服务器。网络协议升级为 12，客户端与服务器需同时更新；2.3.10 的资源编辑改进保留。

**2.3.9** 修复原生 Blockbench 模型导入后的骨骼 / 立方体旋转和逐面 / 镜像 UV 方向；旧导入包自动兼容，保留原模型骨架。工坊顶部增加「消耗资源」「获得资源」入口；「动作 → 新建玩家骨架动作」可从六部位空白模板创作，自己的模型也可按名称自动匹配玩家部位。客户端和服务器一起升级，协议仍为 11；单人世界直接使用。

**2.3.8** 修复原生 Blockbench / Bedrock 模型的高清贴图导入：PNG 像素尺寸可与模型 UV 坐标尺寸不同，保留原贴图、骨骼和关键帧。修复练功木人在和平难度下立即消失；`/mirror demo` 与 `/mirror dummy` 均可生成，缺少管理权限或空间不足会显示原因，成功时有屏幕提示。客户端和服务器一起升级，协议仍为 11。

**2.3.7** 骑马时隐藏原版跳跃蓄力条。马上轻功使用独立气力，疾跑、空格连段、按键分支与持续滑翔分别扣取坐骑气力；步行气力单独消耗、恢复并保存。新增可拖动的坐骑气力条，仅骑乘时显示；名称、上限、初始值与恢复速度在能量规则中编辑。旧规则和角色余额自动迁移。客户端和服务器一起升级，协议为 11。

**2.3.6** 快捷施法开关移到 **P → 武学**，选择地面范围招式后，在右侧详情中单独切换。设置自动保存，普通玩家无需创作权限；旧版选择保留，恢复 HUD 布局不会影响技能的施法设置。网络协议仍为 10。

**2.3.5** 新增可编辑的召唤 / 附近骑乘 / 下马效果与真实骑乘状态；大轻功支持 32 段及 Shift / 双击 W 分支，每段直接编辑路径、特效和人物动作。连续移动可添加、拖动 16 个三维路径点，恒速按完整路径长度计算，并沿拐点检查碰撞。所有地面技能的快捷施法由玩家开关：开启时有目标放目标脚下，否则放鼠标落点；关闭时显示指示器，左键确认。新增六个普通示例和匹配的原创人物 / 骑乘动作。客户端和服务器一起升级，协议为 10。

**2.3.4** 修复泥土路到草块等低高差位移；各 HUD 模块可单独允许非编辑状态拖动，能量条与气血 / 内力分离。站立读条可设置起手惯性宽限；大轻功连段结束后保持 W 接续可编辑的持续滑翔，包含原创循环动作与 GLSL 拖尾。修复位移期间的摇杆头身朝向，减少转镜头时重复的目标射线和可见性扫描。

**2.3.3** 新增独立攻击 / 位移公共冷却条、目标脚下快捷施法、扇形独立旋转、可命名能量条与不中断操作的悬浮目标菜单。位移支持三维目标、视线方向与高度变化，坐骑随人物一起位移。提供可在工坊编辑并绑定的疾跑与三段大轻功、对应人物 / 骑乘动作和连续 GLSL 拖尾；双击前进并保持，按空格逐段释放，落地后恢复连段。

**2.3.2** 修复正式 Forge 环境中位移坐标序列化失效的问题。位移新增恒定弹道速度（格/秒），按实际路径长度计算时长，并同步六部位动作和 GLSL 拖尾；旧自定义速度曲线仍可编辑。公共冷却时长改为角色属性，默认四档为 1.5 / 1.4 / 1.3 / 1.2 秒，加速示例阈值 100 / 200 / 400 可修改。攻击与位移独立计时；技能只设置是否参与公冷，不参与的技能可在公冷和冲刺中施放，仍受读条、引导、自身调息及资源限制。保留原版字形、清晰编辑文字与固定屏幕字号的远处头顶信息。

**2.3.0** 新增共享三维预演、组合释放 / 学习 / 事件条件、招式解锁与重数、分层奇穴及五套方案；重做武学、角色、背包、聊天、队伍与目标界面，材质使用局部纹理、流光和叠加辉光。提供 50 种可复用技能形态、53 段可编辑人物动作、100 条可编辑组合配方，以及保留的 14 个剑网3机制教学示例。28 类效果、28 种表现形态、五种动态材质可独立组合；每个事件都能配置目标查询、生命 / 状态 / 资源条件、会心和命中连锁、互斥分支、人物动作与独立模型。支持原生 Blockbench / Bedrock 导入、游戏内骨骼关键帧编辑、人物动作重定向、骨骼命中盒、自定义图标与完整技能包，以及可拖动缩放的双技能栏、目标 / 焦点 / 状态 / 敌方读条。管理员可把已发布招式赋给 NPC，形成可测试的战斗遭遇。先看 [五分钟上手与编辑教程](doc/RPG_WORKSHOP.md) 和 [100 条创作验收需求](doc/AUTHORING_ACCEPTANCE.md)，技术与验证记录见 [测试说明](doc/TESTING.md)。

![游戏内三维预演](doc/images/studio-preview-inspection.png)

默认使用**摇杆模式**：WASD 按当前镜头方向移动，人物往哪走就朝哪边，头部跟随身体平滑转向。站立时左右键拖拽只旋转镜头；按住 W 拖动镜头时，人物随新的前进方向转弯。按 **F6** 切换传统模式，右键拖拽带动人物转向，A / D 横移、S 后退。模式会保存，下次启动继续使用。

## 安装

需要 **Java 17、Minecraft 1.20.1、Forge 47.4.10 或更新的 47.x**。本次验证使用 Forge 47.4.10。将 `mirror_moon_engine-2.3.13.jar` 放进实例的 `mods` 文件夹。

使用 RPG 施法、发布和资源同步时，**客户端与服务器均安装同一版本**；单人游戏已包含服务器端。仅使用相机和原版交互时可只在客户端安装，服务器可以不装。设置入口为「Mods → Mirror Moon Engine → Config」。依赖已改为 Forge 原生接口，不需要 Fabric API、YACL 或 Mod Menu。

迁移现有实例时，保留 `config/mirror_moon_engine.json` 即可延续镜头偏好。Fabric 实例中的其他模组需要使用各自的 Forge 版本，不能把两个加载器的 JAR 混放。角色等级、招式学习与修炼、奇穴和持久余额已包含。任务流程、邀请组队、拍卖及活动自动发奖仍需服务器玩法接入；经济页面用于参数测算。

## 立即试用

1. 新建允许作弊的单人测试世界，执行 `/mirror demo` 生成练功木人并补满资源。
2. 按 F4 开启原有视角，左键短点木人。按 **F7** 打开工坊，选择「破风斩」等形态或可编辑配方。
3. 复制当前招式，改数值、条件、轨迹或人物动作；「从库组合」可添加另一个模块。保存草稿，管理员点击「发布」，再点击「试放」进入真实战斗。
4. 按 **P** 学习、升重和切换奇穴，把已学会的招式拖进主 / 副技能栏；**C** 查看角色，**E** 搜索、整理、拆分或锁定背包物品；按 **Shift+U** 拖动、缩放和保存战斗界面。执行 `/mirror encounter` 可与会施法的守卫对练。
5. 试用 [含 53 段动作的人物包](examples/workshop/form-actor.zip) 或 [青玉剑模型包](examples/workshop/jade-blade.zip)：直接拖入工坊，或在「表现」页点击导入。模型、贴图和关键帧动画均为本项目自制。

技能快捷键可重新绑定。按 **X** 取消运功或地面选点；反引号 **`** 循环可见敌方目标。地面技能默认按快捷键后左键确认、右键取消；**P → 武学 → 选择地面范围招式 → 快捷施法** 开启后，有选中目标直接放目标脚下，无目标直接放鼠标所指地面，不需要再按左键；点击后自动保存，每个招式独立设置，仅影响自己的操作。默认数字键 1–8 用于主技能栏，Shift+1–8 用于副栏；原有 Alt+1–8 仍可使用。Shift+U 可关闭数字键施法，让数字键恢复切换物品栏。

## 两种操作模式

| 行为 | 摇杆模式（默认） | 传统模式 |
| --- | --- | --- |
| W / A / S / D | 相对当前镜头移动，人物朝移动方向转身；S 是转身往画面后方跑 | 相对人物朝向前进、横移、后退；移动本身不转身 |
| 左键 / 中键拖拽 | 站立时只观察；移动时持续采用当前镜头方向 | 自由观察，镜头不带动人物转身 |
| 右键拖拽 | 与左键相同，保持摇杆操作 | 镜头带动人物水平转向，保留横移与后退 |
| 站立时观察 / 选目标 | 不改变人物朝向 | 不改变人物朝向 |
| 攻击与物品使用 | 实际动作保留朝向辅助，选择和悬停本身不转身 | 不自动转向目标，需要先调整面向 |

摇杆模式下，W 始终朝当前镜头的水平前方走，A / D 对应画面两侧，S 对应画面后方。一直按住 W 并转动镜头时，行进方向会连续跟随镜头变化，不必松开 W 重新按；松开拖拽后继续沿当前镜头前方走。停步、换键、左键或右键拖拽都使用同一套规则，不锁存旧方向。人物的转身仍由移动输入触发：没有移动或动作输入时，任意转动镜头都不会让站立人物自动转身。

传统模式的右键转向有短暂过渡，松开后会完成最后一段转向。左右键同时按住时，传统模式由右键控制转向，摇杆模式仍由移动输入决定人物转身；两种模式都不会补发点击。镜头俯仰只调整观察角度，不强迫人物身体倾斜。

摇杆模式保持头身一起转向；传统模式保留原版第三人称的身体摆转、四肢动作和头身相对角度，横移时不再把躯干强制锁死在面向上。设置里的「人物转向速度」可调整移动转身与右键转身的柔和程度；它与鼠标灵敏度、镜头位置的平滑跟随分别控制。

## 按键与手势

| 操作 | 默认输入 |
| --- | --- |
| 开启 / 关闭俯视视角 | F4 |
| 退出俯视视角并继续原版视角切换 | F5 |
| 切换摇杆 / 传统模式并保存 | F6（模组视角中） |
| 移动 | WASD |
| 旋转镜头 | 左键 / 右键拖拽，中键为备用观察键 |
| 拉近 / 拉远镜头 | 滚轮 |
| 切换快捷栏物品 | Shift + 滚轮；关闭数字键施法后也可用数字键 |
| 选中生物；点其他地方清除选择 | 左键短点，松开时生效 |
| 打开玩家 / NPC / 生物目标选项 | 右键短点目标 |
| 攻击选中的生物 | R |
| 挖掘鼠标下的方块（未选中生物时） | R / 按住 R |
| 单次方块交互 / 放置 | 右键短点方块 |
| 使用物品 / 持续放置 / 原版交互 | G / 按住 G |
| 选中鼠标下的生物，再按取消同一目标 | V |
| 取消选择 | Z |
| 打开技能工坊 | F7 |
| 主 / 副技能栏 | 1–8 / Shift+1–8；保留 Alt+1–8 |
| 武学与拖动配招 | P |
| 角色 / 背包 | C / E |
| 设置 / 清除焦点 | H |
| 自定义战斗界面 | Shift+U |
| 取消读条、引导或地面选点 | X |
| 循环可见敌方目标 | 反引号（Esc 下方） |

按下鼠标时不立即执行点击。持续不足 **200 毫秒**且位移不足 **6 个窗口像素**，松开才算短点。超过任一阈值立即进入拖拽；拖回原位也不会恢复为点击。左键拖拽不取消选择，右键拖拽不打开面板或使用物品。拖拽期间捕获光标，可连续旋转而不受窗口边缘限制，结束后恢复光标。

模组按键在「选项 → 控制 → 按键绑定 → 镜月引擎」中修改。左右键固定用于手势，请勿将独立动作重新绑定到这两个键。中键默认用于观察，需要原版拾取方块时可另设按键。原版攻击键若改绑键盘，在模组视角中也只负责选择。关闭模组视角后恢复原版鼠标操作。

F6 切换模式保留镜头位置和已选目标，清除未完成的手势、攻击及挖掘状态；切换后需重新按下动作键。长按 F6 不会受系统键盘连发影响反复切换。

## 目标与交互

**选择目标和执行动作分开。** 鼠标指向 32 格内已加载的可选生物时显示轮廓高亮，不要求人物面向或处于攻击距离内。选择射线可越过中间的方块遮挡，左键可选中其后的目标；隐身、死亡、旁观及范围外的实体不参与选择。左键只改变选择；R 将一次攻击或持续挖掘交给原版处理。G 保留物品使用行为，吃东西、拉弓等使用 G 长按，不占用右键拖拽。

- 选中 A 后把鼠标移到 B，R 仍只尝试攻击 A。没有选择时，鼠标仅悬停在生物上不会攻击它。
- 每次按下 R 固定本次动作意图。目标死亡、取消或改选，不能把这次按住变成挖掘或自动攻击新目标；松开并重新按下才使用新选择。
- 传统模式中，选中目标仍须在人物水平正前方左右各 **60°** 内才允许原版攻击。范围外按 R 提示先面向目标，不旋转人物、不改打鼠标下的其他生物。挖掘和方块使用也检查这一面向范围。RPG 招式另按其距离、范围和「需要面向」配置由服务器判定。
- 传统模式使用物品不会自动对准鼠标或选中目标；投掷物沿人物实际视线发出。镜头俯仰独立于人物视线，当前没有单独的远程瞄准模式。
- 镜头看得到不等于人物够得到。动作从人物眼睛检查触及距离、实体和方块遮挡；失败时不会回退到另一套准星目标。生存实体距离为 3 格，创造为 6 格，方块距离由原版交互管理器决定。
- 挖掘和放置使用同一个可接触方块；俯视镜头看见顶面、人物只能接触侧面时，采用人物实际可接触的表面。
- 原版负责攻击冷却、挖掘进度、蓄力与范围效果。模组不额外增加攻击频率；剑的横扫仍可能波及附近生物。
- 打开界面、失焦或拖拽镜头期间不执行世界攻击。退出视角、死亡、断线或离开人物视角时清理选择；目标死亡、移除、不可见或超过 32 格也会取消。

右键短点目标打开名称、类型、距离和选项面板。可选中目标、取消选择或关闭；生物面板还提供「交互 / 交易」，通过原版接口打开村民交易等已有功能，受实际距离和遮挡限制。点面板外部或按 Esc 只关闭面板，不把点击传给世界。

面板尚未实现组队、好友或玩家间交易。NPC 当前沿用可选生物与其原有交互入口，具体对话由 NPC 自身实现。桶等物品有自己的流体射线，当前光标不单独显示水面目标，以人物视线和物品反馈为准。

## 镜头与设置

通过「Mods → Mirror Moon Engine → Config」打开设置，或关闭游戏后编辑 `config/mirror_moon_engine.json`。

| 配置 | 默认值 | 作用 |
| --- | --- | --- |
| `controlMode` | `JOYSTICK` | `JOYSTICK` 摇杆，`TRADITIONAL` 传统；也可按 F6 切换 |
| `turnSpeed` | `0.4` | 人物转向速度，范围 0.15–0.8；越小越柔和 |
| `onStartup` | `false` | 进入世界时开启模组视角 |
| `force` | `false` | 保持模组视角开启，禁用 F4 / F5 退出；不影响 F6 |
| `scrollWheelZoom` | `true` | 滚轮缩放；关闭则直接切换快捷栏 |
| `dynamicCamera` | `false` | 相机位置平滑跟随 |
| `moveFactor_v3` | `0.5` | 相机跟随速度，范围 0.1–2.0，保留旧键名 |
| `zoomFactor` | `1.0` | 相机距离倍率，范围 1.0–1.5 |
| `ortho` | `false` | 正交投影 |

旧版 `cameraRelative` 开关由完整的操作模式取代。缺少 `controlMode` 的旧配置默认使用摇杆模式，其他镜头偏好保留。

开启视角的镜头俯角为 45°，拖动范围 10°–85°。镜头保留原版墙壁、天花板碰撞检测，不隐藏墙壁或强制穿墙。取消本模式的镜头摇摆、受击倾斜和晕眩画面扭曲，使光标与目标位置一致；退出后恢复原版表现，不改写原版视野设置。

睡眠、死亡、观察其他实体时使用原版相机。鞘翅滑翔时恢复原版鼠标转向，落地后恢复模组视角。

## 开发与验证

使用 Java 17 和 Gradle Wrapper：

```sh
./gradlew test build runGameTestServer
./gradlew runClient
```

Windows 使用 `gradlew.bat`。确保 `JAVA_HOME` 指向 JDK 17。发行文件为 `build/libs/mirror_moon_engine-2.3.13.jar`，不要使用旧版或 `-sources` JAR。开发客户端使用 `run-forge/`，GameTest 使用独立的 `run-gametest/`。自动实机验证可运行 `./gradlew runClient -PrpgPreview=world`，会进入专用测试存档并在 `run-forge/screenshots/` 保存截图；测试驱动不打入发行包。

- `ControlMode`、`MovementReference`：操作模式与当前镜头方向到原版人物局部输入的转换，不保存旧的移动参照。
- `CharacterFacing`、`KeyboardInputMixin`：在人物 tick 的移动阶段更新转向与运动输入；`ClientPlayerEntityMixin` 只在摇杆模式保持头身插值一致，传统模式保留原版身体动画。
- `MouseGestures`、`WorldMouseInput`、`MouseMixin`：短点 / 长按 / 拖拽、光标捕获和镜头旋转。
- `CursorTargeting`、`PrimaryActionState`：分别维护悬停选择与实际动作射线；动作仍检查面向、距离和遮挡，并保存按住动作的意图。
- `TargetContextScreen`、`TargetInteractions`：目标面板和原版生物交互。
- `MinecraftClientMixin`：模式生命周期、选择和原版动作入口。
- `CameraMixin`、`GameRendererMixin`：碰撞、镜头跟随、投影和光标校准。

2.3.13 已通过 147 项单元测试和 127 项 Forge 服务器 GameTest（63 项基础检查与 64 项客户回归），另完成真实客户端的创作、发布、装备、施法、坐骑保护及轻功输入验证。早期版本的 100 条实际配方检查记录仍保留，本批没有重新执行全部配方。详细证据与需要人工检查的输入场景见 [回归检查](doc/TESTING.md)。尚未完成多台电脑、负载和第三方整合包测试，不能用自动测试替代手感验收。

## 作者与许可

Mirror Moon Production Team、究极凯文。

保留 [LICENSE.cdnperspective](LICENSE.cdnperspective)（ChloeCDN，MIT）、[COPYING](COPYING) 和 [COPYING.LESSER](COPYING.LESSER) 原始许可文本，发行包同时包含这些文件。

## English

A third-person RPG control and skill-authoring engine for Minecraft 1.20.1, Forge 47.4.10+, and Java 17. Install on both client and server for RPG gameplay; camera-only use also works without the server mod. Includes 73 default examples, 100 editable recipes, 53 player clips, shared 3D rehearsal, compound cast/learning/event predicates, skill ranks and five talent presets, server-authoritative combat, in-game bone/keyframe editing, Blockbench and Bedrock cube imports, player/NPC motion, animated hitboxes, custom icons, portable skill packages, a movable HUD, and an economy calculator. Character progression and persistent currency balances are included; quest flows, party invitations and automatic market/reward transactions require server gameplay integration.

F4 toggles the camera. F6 switches and saves the control mode. **Joystick** is the default: WASD moves relative to the current camera, and the character turns toward travel. Holding W while orbiting continuously redirects travel toward camera forward, without releasing the key. Left, right and middle drags follow the same rule. Orbiting alone never turns an idle character. No previous movement direction is latched. **Traditional** keeps character-relative strafing and backpedalling; right-drag smoothly steers the character, while left/middle-drag only observes. Joystick keeps head and body together; traditional controls preserve vanilla torso and limb animation when strafing. Character turn speed is configurable independently of mouse sensitivity and camera follow.

Hover highlights and short left-click selection use a separate ray for eligible loaded creatures within 32 blocks, even behind scenery or outside attack range. Short left-click selects a creature or clears the selection. Actual attacks and interactions still require normal reach and an unobstructed path. Short right-click opens target options or uses a block once. Clicks fire only on release within 200 ms and under 6 window pixels of displacement; dragging never produces a click. Drags capture the cursor for unlimited rotation. The wheel zooms; sneak + wheel changes hotbar slots.

R attacks the selected creature or mines the cursor's block with no selection. G handles held item use. Traditional actions never auto-face a target: attacks require the selected target within 60 degrees on either side of character forward, as well as normal reach and visibility. Traditional projectiles use the character's actual look direction; camera pitch is independent and a dedicated ranged aiming mode is not implemented. Selection and action remain separate, and losing a held attack target never starts mining. Vanilla owns cooldowns and mining progress.

Configure through Forge's Mods screen or `config/mirror_moon_engine.json`. F7 opens the workshop; 1–8 (or Alt+1–8) casts the primary bar, and Shift+1–8 casts the secondary bar. P opens the skill book, H sets a focus, Shift+U customizes the HUD, and X cancels casting and ground targeting. Publishing requires operator permission level 2; everyone can edit local drafts. Build with `./gradlew test build runGameTestServer`. See the [workshop guide](doc/RPG_WORKSHOP.md) and [regression checklist](doc/TESTING.md) for supported formats and verification limits.
