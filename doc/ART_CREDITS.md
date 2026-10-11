# 界面与示例素材记录

本次使用 Codex 内置 image_gen 工具生成图标 atlas 与工坊背景，并将实际 PNG 复制进项目。界面控件、HUD、时间轴、骨架、命中盒、剑气、莲花、旋风与范围提示由工程代码渲染；未提取剑网3或 DBE 的图片、模型或代码。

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
