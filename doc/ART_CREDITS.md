# 界面与示例素材记录

原工程使用 Codex 内置 image_gen 工具生成图标 atlas 与工坊背景，并将实际 PNG 复制进项目。界面控件、HUD、时间轴、骨架、命中盒、剑气、莲花、旋风与范围提示由工程代码渲染；这些既有素材不是剑网3原始资源。

## 剑网3原资源接入（进行中）

`Jx3UiSkin` 与 `scripts/import_jx3_ui.py` 提供原始图集、透明通道、边框分片和按钮状态的资源包接入。运行用原美术随独立资源包提供；源码保留少量原资源回归样本，不把既有生成素材标记为原资源。导入器逐项保存源文件与输出文件 SHA-256、客户端版本、像素保留验证及布局参考，记录在资源包的 `jx3_provenance.json` 中；具体步骤见 `doc/JX3_UI_IMPORT.txt`。下文阶段记录列出实际版本、资源路径及已测范围；原游戏逐像素对照仍待完成。

## 技能图标

工程文件：[textures/gui/skills.png](../src/main/resources/assets/mirror_moon_engine/textures/gui/skills.png)。实际尺寸 1254 × 1254。图标按 4 × 4 等分采样，16 格。

原始生成提示词：

```text
Use case: stylized-concept. Asset type: one production texture atlas for a Chinese wuxia MMORPG skill bar, 1024x1024 square, exactly 4 columns by 4 rows of equally sized square cells, no gaps. Each cell is a polished painterly skill icon with dark jewel background and a very thin subdued antique gold rim. Readable bold central silhouettes, luminous volumetric brush strokes, fine highlights, dramatic color lighting, actual finished in-game art, inspired by high end Chinese martial arts game UI. Row1 left to right: cyan sword and swirling four elemental runes; purple paired swords crossing; golden martial swordsman silhouette inside a sword tornado; emerald lotus and healing ribbons. Row2: turquoise yin-yang magical ground circle; orange warrior spear charging; icy blue swift cloud dash; indigo meditating figure inside protective golden dome. Row3: red shattered magic seal and interrupting blade; jade lotus breathing healing mist; purple blooming healing flower; crimson bloody spear with a red crescent. Row4: silver white divine sword falling from the sky; gold tiger roar protecting warrior; cyan circular lightning projectile; violet portal with chained enemy silhouette. Consistent aesthetic across all16 cells, colorful differentiated and detailed yet instantly legible at 32px. No text, no lettering, no numbers, no watermark, no photo, no interface screenshot. Keep every subject fully inside its own cell; exact equal grid so code can sample individual tiles.
```

## 工坊背景

工程文件：[textures/gui/workshop.png](../src/main/resources/assets/mirror_moon_engine/textures/gui/workshop.png)。实际尺寸 1672 × 941。

原始生成提示词：

```text
Use case: stylized-concept. Asset type: finished texture used behind a Chinese wuxia MMORPG skill editor at 16:9 landscape. Beautiful restrained dark midnight blue and aged jade silk, subtle hand painted ink mountains only along the bottom eighth, mist and faint cloud filigree along side edges, luminous moon seal faintly in the upper left corner. Antique brushed gold ornamental corner motifs framing the perimeter, elegant flowing Chinese cloud relief, very thin double line border. Central80percent must be nearly flat very dark ink navy with extremely subtle fine fabric and paper grain, usable behind dense bright UI text and property panels. Premium mature Chinese martial arts game aesthetics, rich physical layered materials, tasteful restrained detail, polished bespoke interface texture. No text no typography no labels no icons no controls no boxes no watermark no bright center no photoreal character. Wide16:9 landscape, exactly1920x1080 if possible.
```

## 人物与特效示例

[武学人偶](../examples/workshop/martial-actor/) 的六骨骼立方体模型、64 × 64 贴图和剑式 / 治疗 / 旋风 / 轻功四段数值动作由 [build_wuxia_rig.py](../scripts/build_wuxia_rig.py) 生成。[青玉剑](../examples/workshop/jade-blade/) 同样是项目自制资源；两者保留可编辑的 Bedrock JSON 与 PNG 源文件。

产品设计参考：[剑网3官方操作指南](https://jx3.xoyo.com/zl/new-crjh.html)、[DBE Spark Engine](https://www.curseforge.com/minecraft/mc-mods/dbes-spark-engine)。原生工程转换规则参考 [Blockbench Bedrock 导出实现](https://github.com/JannisX11/blockbench/blob/master/js/formats/bedrock/bedrock.js)。

## 2.2 形态、动作与界面参考

50 个基础形态的连续网格、白色高光、渐变刀片、半透明穹顶、形态图标及五种效果 GLSL 和玉色面板 GLSL 均由项目代码生成。53 段人物动作保留在 [form-actor 源文件](../examples/workshop/form-actor/) 与 [生成脚本](../scripts/build_form_animations.py) 中，可在游戏内继续改帧。100 条配方由 [build_authoring_cases.py](../scripts/build_authoring_cases.py) 生成，只包含与编辑器共用的字段。

[玉色工坊设计参考](design/jade-workshop-reference.png) 使用 image_gen 编辑已有工坊截图生成，只用于设计参考，没有把带字截图当作界面贴图。编辑意图是保持库、施法者 / 目标预演、属性检查器、关联事件卡的结构，增加克制的玉色材质、细金边、流光与清晰分区；这里记录的是编辑意图概述，不是完整原始提示词。实际面板由可缩放控件与程序材质构成。

操作参考包括剑网3官方的 [技能栏与锁定](https://jx3.xoyo.com/show-3776-33-1.html?cid=3726&fid=3605&in=0)、[界面自定义](https://jx3.xoyo.com/show-3776-10-1.html?cid=3673&fid=3604&in=0) 及 [目标面向](https://jx3.xoyo.com/show-3776-40-1.html?cid=3734&fid=3605&in=0)。骨骼碰撞、动作、标签与组合入口参考了上面的 DBE 页面；实现为本项目原生 Forge 代码。

## 2.3 形态技能绘制图标

使用 Codex 内置 image_gen 生成，无 CLI / API 回退。实际 PNG 为 1254 × 1254，按 8 × 8 等分采样；前 53 格对应形态清单，后 11 格为状态与备用图标。工程文件为 [skill-forms-v3.png](../src/main/resources/assets/mirror_moon_engine/textures/gui/skill-forms-v3.png)，完整最终提示词见 [生成提示词](design/skill-forms-v3-prompt.txt)。原始输出保存在 `/Users/quasar2333/.codex/generated_images/01a0f13d-d411-7480-aae9-b1bbb5edf692/exec-b3b5fdf0-6f11-40af-b594-103d9c7a250d.png`，只复制文件并在渲染代码中取格，没有用 Python 修改图片。

五种效果材质使用局部纹理坐标、噪声细节、亮核与流光，并叠加几何辉光层；没有全屏 bloom 后处理。三维预览参考 DBE 官方项目页中的编辑器展示，独立实现公共场景、度量网格、旋转平移缩放与事件时间线。武学等级 / 套路 / 分层奇穴 / 五套方案参考 [剑网3官方武学系统说明](https://jx3.xoyo.com/zl/new-wxxt.html)。未复制上述游戏或模组的源代码及素材。


## 2.3.3 大轻功与骑乘动作

[build_lightfoot.py](../scripts/build_lightfoot.py) 基于项目已有六骨骼人偶生成疾跑、起势、凌空、逐风和三段骑乘上半身关键帧；保留 [可编辑源文件](../examples/workshop/lightfoot_actor/) 和 [导入包](../examples/workshop/lightfoot-actor.zip)。动作和曲面拖尾由本项目编写，未使用游戏原模型、动画或特效素材。玩法参考链接记录在 [工坊教程](RPG_WORKSHOP.md)。

## 2.3.4 持续滑翔

轻功动作生成脚本新增步行与骑乘的循环御风动作，共九段原创轻功关键帧。持续滑翔使用既有曲面网格与 GLSL 材质，保留原有 MMA 包以兼容已经发布的招式，未复制外部游戏素材。


## 2.3.5 坐骑与轻功分支

[build_lightfoot.py](../scripts/build_lightfoot.py) 新增步行 / 骑乘的爬升、突进、上马和下马原创关键帧；旧 MMA 包保留，内置普通招式绑定新资源。路径图由代码绘制，人物动画为本项目六部位骨骼数据，特效使用项目 GLSL 曲面与拖尾；未复制外部游戏模型、贴图或动作文件。


## 剑网三原 UI 迁移（进行中，2026-10-12）

来源为用户安装的剑网三客户端 `1.5.0.9976`。使用稳定的私有 PakV4 快照只读提取，原安装目录的更新继续进行。文件系统接口使用该客户端原有、数字签名有效的金山 DLL；DLL 不进入模组或资源包。API 结构参考 [PakV4-Extract main.cpp](https://github.com/jx3pak/PakV4-Extract/blob/main/main.cpp)，未运行第三方提取器二进制。

当前私有资源包 `jx3-ui-9976-dev9.zip` 包含 107 张原图片、2342 个依据原图集记录的切片、148 份原配置/脚本/图集文件，以及原字体 `fzht_GBK.TTF`。包 SHA256 为 `f9e2ad7f343e5abf6da9481f08706e2fe92a5e36768e3e602c762cdd63ea8990`。原 INI、UITex、Lua 和字体按字节保留；TGA、DDS 仅转换成 Minecraft 可读取的 PNG，检查每个解码 RGBA 像素及透明度相同。字体 SHA256 为 `88bb8b847cddf8b562ccabf5296426f3b1f9f44c270aaecbf82ec8ff8986f38b`。每张原图路径、SHA256、切片坐标和输出 SHA256 位于包内 `ui/jx3_provenance.json`。这些数量是包内容，不代表所有界面已经接入。

实际研究原文件包括 BigBagPanel、Player、Target12、ActionBar、MainBarPanel、ProgressBar、CharacterPanel、CharInfo、CharInfoMore、GetNumberPanel、NewSkillPanel、RaidPanel、RaidPanelItem、Teammate、TeamSwitchBtn 和 Hotkeys。原热键脚本指向实际的 NewSkillPanel；不能依据旧文件名假定存在另一套技能面板。UITex v1/v2 的帧表和状态组经过完整边界、长度及原图尺寸校验。22 张技能图标的逻辑 TGA 引用对应同名原 DDS，现已全部从客户端读取成功，不是仍在下载，也未用替代图片补位。

Lua 5.1 字节码只读取元数据，没有执行。格式参考 [Lua 官方反序列化实现](https://www.lua.org/source/5.1/lundump.c.html) 和 [官方指令定义](https://www.lua.org/source/5.1/lopcodes.h.html)。Java 适配器读取原配置、使用原美术并连接现有服务器技能和物品系统。原脚本依赖剑网三窗口、角色、物品和技能接口，不能声称它们已直接在 Minecraft 引擎中运行。

已运行验证：原资源背包的搜索、排序、堆叠、锁定、指定数量拆分（18 和 7）、原字体/物品说明浮窗、窗口缩放和保存；服务器保留全部 36 个钻石。原角色面板接入 6 个实际装备槽，验证穿脱护甲、武器取回及拒绝错误装备。原 HUD 资源已接入，16 个现有技能栏位的点击位置和服务器施法/冷却已验证，原版快捷栏和血条不再绘制。NewSkillPanel 的真实学习升级、支付、拖放技能、互斥奇穴、两套方案保存与恢复已运行通过。

安装版第05轮使用未经测试夹具修改的常规重混淆模组 JAR，以及独立测试模组，在独立 Forge 47.4.10 安装中运行。原 RaidPanel/RaidPanelItem 的名单、真实血量12→5、附近玩家选中、队友通过服务器技能获得的减速状态、离线防误选、跨世界/远处成员和缩放边界通过。名单依据服务器实际计分板队伍；这一轮玩家含服务器 FakePlayer，不代表两个真实客户端的联机验收。背包位置，以及技能等级、升级支付、奇穴方案、装备招式和角色窗口位置通过完整退出再启动检查。普通 JAR 不包含原 UI 自动验收代码。最新单元测试160项通过，服务器回归88项通过。

剩余工作：部分门派专属背景和头像未在该稳定快照中找到；额外首饰/独立远程装备槽、完整剑网三背包使用和双击行为、完整快捷栏分页、原职业图标映射、选择未加载的远处队友、完整团队管理、聊天等其他主要窗口、原世界标记/范围表现、原窗口动态排版/遮罩/特效等尚未全部迁移。原客户端游戏内截图对照、实体 Windows 鼠标/输入法、两个真实客户端，以及常规模组 JAR 在独立专用服务器中运行仍需逐项验证。项目旧 AI 素材的历史记录保留在上文；新原资源 HUD 的默认图标路径不使用这些 AI 图集，其他旧窗口尚未全部替换。

目标距离暂按 1 个 Minecraft 世界单位显示为 1 尺；需在原客户端内比较确认。现有 16 个技能栏位是阶段实现，不能代表完整剑网三的全部栏位、分页和锁定规则。

原背包点击语义补充：直接识别原 Lua 的闭包定义后确认，DoItemRButtonClick 调用 OnUseItem；装备进入 OnUseEquip、书籍进入 OpenBook。OnItemLButtonDBClick 转交普通左键处理或标题收起操作，不能泛称左键双击使用装备。第05轮常规安装版的原背包右键胸甲装备通过；服务器保留一件胸甲和36个钻石。新增两项服务器测试验证实际装备对象交换、NBT保持、绑定诅咒/携带物品/非法数量拒绝。书籍、消耗品及完整右键菜单仍待适配。35个原 Lua 块共4709个函数原型经过只读元数据检查，没有执行。原 force.lua 的 GetForceImage 引用 Table_GetForceUI 的 target_avatar_image/target_avatar_img_frame，职业图标对应仍待原数据表确认。

第06轮原职业图标阶段：读取原路径/模块注册表以及table_defs.lua定位ForceUI.txt。21项原职业徽记从Target.UITex直接复用，原职业短名/全名/明确别名连接服务器实际职业，未知自定义职业保留文字。第10版资源包107张原图、2363切片、154份原配置/脚本/图集，SHA256 f2e0d85c3cad985f772e6b20a99f63858f2ae5566ef0e84990e06ce901d236dd。安装版第06轮少林→纯阳的服务器变化、原图标切换及既有背包/装备/技能/团队/重启检查通过；14项资源导入测试与162项单元测试通过。服务器没有改动，88项服务器通过记录来自第05轮。原团队当前心法技能图标是不同数据概念，其完整绑定仍待完成。原日志旧的职业待做文字由独立验收说明补充，日志未改写。聊天原脚本/INI已经找到，尚未接入。依赖细节见JX3_SOURCE_DEPENDENCIES.md。

第07阶段原聊天适配：直接复用原ChatPanel_Normal.ini/EditBox.ini、ChatPanel与EditBox的原UITex/Tga及原字体；原Lua与配置按字节保留，原Lua不执行。第11版资源包108张原图、2479切片、168份原配置/脚本/图集，SHA256 a830b6ef25b5222a9dc2d91c2f845189c7c6ccdcadc0d579534dc9bce3ac2358。常规安装版第10/11轮运行通过真实服务器公开/队伍消息、搜索、滚动、文字链接、原生删除、窗口大小/输入保留、发送历史和保存；第11轮完整退出再启动聊天频道/位置/缩放仍保留。165项单元测试、14项导入测试通过，最新88项服务器测试仍为第05阶段记录。完整原频道菜单、表情、语音、全部链接/举报、Windows输入法、两真实客户端与原游戏对照待做。原层级、输入边界和搜索滚动问题已实际发现并修复；具体依赖及适配范围见JX3_SOURCE_DEPENDENCIES.md。以上为阶段结果，早期段落的未完成描述应结合最新记录阅读。
# 第08阶段补充：原目标纹理与引擎资源

原目标括号与30°/60°/90°箭头纹理由剑网三1.5.0.9976快照直接提取，CRN最高分辨率原BC3数据转换为PNG，颜色与透明度核对一致，没有AI重绘。第13版原资源包112张图片、2483切片、184份原配置/脚本/图集/PSS/Mesh/jsondef及原字体；SHA256 `bc84cfd57cb6e31f300980bc8da6f35934317cadfbee8f7cf0df8d34013e51bd`。原二进制脚本、PSS和材质仅保留和静态研究，不执行。

`examples/acceptance/jx3-original-target-brackets.dds` 与 `.pss` 是未改动的小型原资源回归样本；原文件哈希、依赖与适配范围见 `JX3_SOURCE_DEPENDENCIES.md`。当前只接入实际选中实体的原括号图片；箭头仅已提取，完整PSS动画/材质/比例、原连线、范围、头顶血条和原客户端视觉对照尚未完成。

导入工具可选依赖 texture2ddecoder 1.0.6：Copyright (c) 2020 K0lb3，MIT License，源码 https://github.com/K0lb3/texture2ddecoder 。该依赖只用于开发者离线转换，不包含在交付的模组JAR、资源包或源码内。CRN格式研究参考 BinomialLLC/crunch 的公有领域原始头文件。交付的Minecraft模组不包含或装载剑网三引擎DLL；读取原包时在隔离工具进程调用签名原客户端的包文件API，不执行原Lua。

第09阶段原模型研究：第14版开发资源包保存220份原配置/脚本/图集/特效依赖，17个原Mesh以原字节供客户端读取；112原图、2483切片和原字体不变，全部核对一致。原箭头、压缩60°面和未压缩90°面回归样本按原字节保存在examples/acceptance。169项Java、20项资源检查及安装版第16轮读取/基础渲染研究通过；GPU仅验证原箭头与30/60/90纹理，研究比例固定1/80，并未声称技能范围功能完成。原材质/动画/变换、配套光效贴图、完整真实范围绑定及原游戏对照待做。细节见JX3_SOURCE_DEPENDENCIES.md。

2026-10-12新电脑交接修订：用户明确要求不上传剑网三下载资源。此分支只保存适配代码、路径/哈希/切片参考和验收资料；此前所述原样本、图片、字体、原脚本/配置及资源包不随Git上传。五个原测试样本由新电脑本地提取并恢复，Git忽略；缺样本的检查明确跳过。第10阶段吃喝通过真实物品完成效果和服务器事务适配，复用本地原背包/读条资源；第三方开始/每次使用事件、手持动画与原版状态的原图标绑定仍待完成。入口见仓库根目录“先看这里-新电脑接手.md”。
