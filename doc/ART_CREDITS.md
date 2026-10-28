2026-10-18 快捷栏沿用9976 actionbar.lua／Box.lua、jx3_box.xml和原Common/Box.UITex第6帧；静态读取KGUI ImageType5恢复顺时针揭开的冷却遮罩，并采用原44px控件、46px推进与font15／23／235模板。37384份既有资源及v72素材归档字节保持，没有新增或重绘美术／字体；原代码未执行，资源仍内置单模组。见[JX3_ACTION_BOX_UI.md](JX3_ACTION_BOX_UI.md)。

2026-10-18 角色装备格沿用9976原CharacterPanel.ini／lua、jx3_box.xml及既有原品质框、Pressed／MouseOver贴图；按原44装备／34弹药尺寸及半像素父链绘制，原over-text调用采用RIGHT_BOTTOM与方案15。所有37384份资源和v72原素材归档字节保持，未新增／重绘美术或字体，未执行原Lua／游戏；资源内置单模组。来源与边界见[JX3_CHARACTER_BOX_UI.md](JX3_CHARACTER_BOX_UI.md)。

2026-10-18 目标NPC头像直接复用9976 Target.UITex／Target.Tga原图，按Target12.ini和force.lua原帧表、敌对分支及层级绘制。v72仅增加已有图集的十个别名与来源JSON，所有原美术／字体／旧着色器字节保持；新增jx3_image三份着色器为本项目的OpenGL150图片局部物理采样适配。未执行原游戏／Lua。资源继续内置单模组，来源与边界见[JX3_TARGET_PORTRAIT_UI.md](JX3_TARGET_PORTRAIT_UI.md)。

2026-10-18 目标名称沿用9976 Target12.ini / Target.lua、Player.lua及UI/Script/force.lua的原字号/描边、隐式尺寸和正文RGB；读取KGUI RTTI/SetText/FormatAllItemPos作静态依据。未执行原DLL、游戏或Lua，未新增/重绘美术或字体；既有v71与37380份运行资源/着色器逐条保持并继续内置单模组。来源和哈希见[JX3_TARGET_NAME_UI.md](JX3_TARGET_NAME_UI.md)及`handoff/jx3/target-name-9976-reference.json`。

2026-10-18 玩家/目标HUD坐标沿用9976原Player.ini / Player.lua / Target12.ini / Target.lua静态依据与既有图像、字体。玩家恢复Text_Player原方案16及190×17限制；目标隐式名称布局仍待核准。未新增、重绘或修改原美术/字体，内置v71资源逐条保持；原Lua和原游戏均未执行。来源与边界见[JX3_UNIT_HUD_UI.md](JX3_UNIT_HUD_UI.md)及`handoff/jx3/unit-hud-9976-reference.json`。

2026-10-18 字体采样密度修复使用既有四份原TTF与既有FreeType运行库，没有新增或修改美术/字体资源；v71全部37380份运行资源逐字节保持，继续内置单模组。字形按当前屏幕所需密度生成并限制图集尺寸，原loaded advance保持。实现与原字体字节/运行验证索引见[JX3_FONT_DENSITY_UI.md](JX3_FONT_DENSITY_UI.md)。

2026-10-18 背包窗口：v71追加原ExteriorBox3.UITex最大化28–31组/34–37帧、恢复32–35组/39–42帧及Button.UITex未解锁66/67箭头别名；八组最大化/恢复均为单帧100ms，直接复用已内置原PNG。旧图片/字体全保持，原Lua未执行；新增来源JSON与资源继续打入单模组。来源、校验和边界见[JX3_BACKPACK_MAX_UI.md](JX3_BACKPACK_MAX_UI.md)及`handoff/jx3/backpack-max-9976-reference.json`。

普通背包分组阶段沿用9976原BigBagPanel.ini / Lua、String.lua与Button.UITex，v70只添加BAG1原字面量、四个既有帧别名和来源JSON。12789份图片 / 字体保持原字节，容量213 / 数量15方案来自原双参数调用，新增内容为客户端排布与绘制适配；未运行原Lua或剑网三。资源继续内置单模组，来源与边界见 [背包分组记录](JX3_BACKPACK_GROUP_UI.md)。

仓库分组阶段沿用已下载9976原BigBankPanel.ini / Lua、String.lua及KGUI静态证据，v69补入两个原字面量、既有图集帧别名与来源JSON，12789份既有图片 / 字体字节保持，未重绘素材。本阶段未执行原Lua或原游戏；资源继续直接内置单模组。来源、静态地址、负向截图和接受边界见 [仓库分组记录](JX3_BANK_GROUP_UI.md)。

弹窗底层提示阶段未新增、替换或重绘美术 / 字体，沿用9976内置素材和原 MessageBox / RefinePanel / Tip 的静态证据。只修改客户端提示归属与对话框创建时的清理，原37377份资源字节保持。另一次货币公共脚本读取探针在离线容器内加载资源读取 API，初始化失败；未运行原 Lua 或剑网三游戏，使用独立快照 / 前缀副本，未导入新资源。来源、实际验证与未完成边界见 [弹窗记录](JX3_MODAL_TOOLTIP_UI.md)。

原背包物品格阶段直接复用9976内置jx3_box.xml及Common/Box.UITex的MouseOver／NoObjectMouseOver帧3、Pressed帧4。目标尺寸按原Box40／Box_Bag44计算，保持原42／46帧与37377份素材资源字节，未新增或重绘图片／字体。新客户端Mixin为本项目适配代码，原游戏／Lua／DLL本轮仅静态读取。来源、实际验证与未完成边界见 [物品格记录](JX3_INVENTORY_BOX_UI.md)。

银行／商店控件阶段未新增／重绘美术或字体。静态读取同版9976原BigBankPanel.ini／lua、NewShop.ini及既有原模板，恢复父链文字框、动态位置、图片尺寸／alpha及状态字体；原Lua／游戏未执行。v68归档及37377份资源字节保持，资源内置单模组。原字段校验值、验证与未完成范围见 [银行与商店控件记录](JX3_BANK_SHOP_CONTROL_LAYOUT_UI.md)。

本轮背包控件未新增／重绘素材或字体。使用内置9976原BigBagPanel.ini、BigBagPanel.lua／BagBase.lua静态字节与KGUIX64.dll静态函数、既有原Button／Button4／PanelBg／CommonPanel图集，恢复原父链、尺寸、偏移、alpha和状态。原Lua与DLL未执行，内部v68与所有37377份运行资源字节保持，新增内容为客户端适配。来源及接受边界见 [背包控件记录](JX3_BACKPACK_CONTROL_LAYOUT_UI.md)。

字形局部采样适配新增的 jx3_glyph.json／vsh／fsh 为本项目 OpenGL150 代码，沿用 Minecraft 1.20.1 的字形顶点／光照／雾接口；不能称作剑网三当前原 HLSL。原 FreeType 栅格、美术、TTF、布局和内部v68来源资源字节保持，未运行剑网三或原Lua。资源继续内置单模组。来源、负向排查及有限验证范围见 [字形采样记录](JX3_GLYPH_SAMPLING_UI.md)。

2026-10-18 确认框混排：按既有原 String.lua 的方案 2／71、0／196 直接保留每段 FontScheme，复用原行高、颜色、基线、投影／描边和 MessageBox RowSpacing；只修改 Java 排版绘制，37374 份资源和内部 v68 素材归档全部字节不变。原程序／Lua 未执行，资源继续内置单 JAR。来源和范围见 [混排字体记录](JX3_MESSAGE_FONT_RUNS_UI.md)。

2026-10-18 GPU 参数修正：只修正本项目 OpenGL 适配着色器的数组声明与访问，原 9976 图片／TTF／布局／动画及 v68 内部素材归档不变；原 sigma／增益／采样位置保持。没有新增或重绘原美术、字体，也不声称恢复原 HLSL。资源继续内置单 JAR，详见 [GPU 参数记录](JX3_GLASS_UNIFORM_UI.md)。

2026-10-18 奇穴入口费用／确认：v68 补入同版原 String.lua 的四个普通／混选付费和免费字面量与来源记录；原脚本仅静态读取，原图片／TTF／布局／动画／着色器字节保持。沿用原 MessageBox 和原奇穴表，资源继续内置单 JAR。来源、校验值与范围见 [奇穴费用记录](JX3_TALENT_CHANGE_FEES_UI.md) 及 handoff/jx3/talent-change-fees-9976-reference.json。

2026-10-18 组合预设方案：无新增或修改美术／字体，37373份既有assets/data资源与玻璃阶段逐字节相同。继续静态核对9976原ActionBarBind.lua（SHA256 6469bc426bdb9c9b3ec5fea28cb9fa3c4f5fb684dcbd7a89001a1a6f7d266dfd）的等级／预设接口，复用已登记原奇穴表和变化点公式；原Lua与剑网三均未执行。资源仍单JAR内置，范围见 [预设方案记录](JX3_COMBAT_PRESET_TALENTS.md)。

2026-10-18 玻璃适配：继续静态读取同版 KGUIX64／KG3DEngineDX11EX64 的队列、13 点菱形和一维高斯常量；新六份 GLSL／JSON 为本项目 OpenGL 适配代码，不声称恢复原 HLSL。原美术／字体等既有资源字节不变，资源内置单 JAR。旧着色器库和第三方 DXBC 未用于当前 UI；容器／读取虚拟机已停止。范围见 [JX3_GLASS_UI.md](JX3_GLASS_UI.md)。

2026-10-18 MessageBox 普通背景：沿用 v67 原图和字体字节，按原 ImageType10、AutoSize 与原 Lua 的装饰包含检测修正绘制；两个原图集全 RGBA 比较通过。新增静态读取 KG3DEngineDX11EX64.dll（41492920 字节，SHA256 9b499b434259c3e0e88946ebe430edf18294d02a2a3fd6239be6825ad89eaa99）的原 UI 玻璃接口与常量记录，未执行或内嵌该 DLL。完整玻璃合成仍未实现。来源／范围见 handoff/jx3/messagebox-background-9976-reference.json。

原奇穴方案规则的数据准备：从同版 9976 资源 API 读取 settings/skill/TenExtraPoint.tab 和移动分支原表，连同 MainKungfuInfo.tab、GameWorldConstList.ini 按原字节存入模组源码 ui/talents，四份来源均记录 SHA-256。JX3ClientX64.exe 仅作静态反汇编，未执行原游戏或 Lua；没有新增美术。现有运行 JAR 未重建，这些数据尚未接入游戏内方案切换。来源见 handoff/jx3/talent-plan-rules-9976-reference.json。

v67 推荐确认补充来自已下载 1.5.0.9976 的 UI/String/String.lua；静态读取两个奇穴确认字面量，复用原 MessageBox.ini 和 Button4 图集。v66 的所有图片、字体、布局与其他条目字节保持不变。主面板和快捷栏现可引用已内置的原教学图标帧，没有重绘素材。资源仍随单模组 JAR 打包，原 Lua 未执行；来源与边界见 [JX3_SKILL_GUIDE_UI.md](JX3_SKILL_GUIDE_UI.md) 和 handoff/jx3/talent-recommendation-9976-reference.json。

武学指导v65数据准备后，v66已接入标准指导的查看窗口。数据和1286个图标均来自本机下载的9976客户端：原skill_teach／skill_teach_recommend／skill表、SkillIntroduce／MobileSkillIntroduce／MessageBox布局和脚本、原Icon图集及像素；v66另读原MapMask3.tga的44×44圆形遮罩。文字取自各控件指定原表或String.lua字面量；脚本只静态读取。原图标帧／RGBA、遮罩像素和此前资源字节已核对，没有重绘素材。查看部分已有客户端阶段验证，完整推荐操作仍未完成；资源内置单JAR，见[JX3_SKILL_GUIDE_UI.md](JX3_SKILL_GUIDE_UI.md)。

内置v63／v64运功条来源为下载的9976原OTActionBar.ini／Lua、skill_ot_action.tab，以及原MainPanel／CasterBar系列、MatrixAni等图集；160个切片引用和原9帧动画依据原配置提取，未重绘原素材。v64只补原Font.ini的投影元数据，沿用既有TTF和真实字形；灰7与1源像素等规则依据原二进制静态追踪，未运行剑网三或原脚本。来源与边界见[JX3_CASTBAR_UI.md](JX3_CASTBAR_UI.md)及[JX3_FONT_PROJECTION_UI.md](JX3_FONT_PROJECTION_UI.md)。资源仍内置单JAR。

内置v57颜色面板来源为9976原ColorTablePanel.ini／Lua、PanelBg.UITex第7帧和Common/Box.UITex第4帧，复用既有原图像素；Shadow灰度依据原脚本43项6递增表绘制。原默认48色另行保留，不替换头顶自定义灰度。没有新增或修改图片／TTF；原脚本仅静态读取。详见[JX3_COLOR_TABLE_UI.md](JX3_COLOR_TABLE_UI.md)。

内置v56的头顶文字设置复用9976原UISetting.ini、Button／Button4／Common图集和原文本，增加127个切片别名，未修改原贴图和TTF字节；新增原Lua与文本来源按哈希保存，脚本只静态读取。官网旧教程图用于外观对照，当前范围／默认值以9976原脚本为准。来源与边界见[JX3_HEADTOP_SETTINGS_UI.md](JX3_HEADTOP_SETTINGS_UI.md)。

本轮头顶文字复用已登记的原TTF和轮廓图集，全部34687份运行资源不变。百分比浅色深边样式结合用户提供的真实游戏截图与原方案384选择，不声称已恢复原场景引擎的内部方案编号。参考图仅用于核对，未作为新美术打入模组；哈希、原字体方案及审阅边界见[JX3_WORLD_CAPTION_UI.md](JX3_WORLD_CAPTION_UI.md)和[头顶文字清单](../handoff/jx3/world-caption-9976-reference.json)。

本轮描边沿用已登记的四份原TTF、原BorderSize／BorderColor及此前FreeType运行库，只新增17份字体提供器JSON并更新两份字体配置；轮廓由运行库实时生成，没有新增或重采样原字体、美术、布局和动画文件。原来源哈希及静态指令核对见[JX3_FONT_BORDER_UI.md](JX3_FONT_BORDER_UI.md)及[描边清单](../handoff/jx3/font-border-9976-reference.json)，资源仍内置单JAR。

本轮原字体绘制增加FreeType2.13.0独立C运行库，来源为Maven Central的LWJGL3.3.2 native发行文件；不含该版Java绑定。FreeType Project copyright (c)1996-2023，采用FreeType License，版权声明及完整许可均在内置native/freetype目录；原TTF、美术、布局字节不变，继续单JAR。来源、平台和校验值见[JX3_NATIVE_FONT_UI.md](JX3_NATIVE_FONT_UI.md)及内置runtime.json。

本轮FontID字号修正仅更新内置清单的58个字体引用与度量，原TTF、字体提供器JSON、贴图、动画、布局和来源清单字节保持；内部素材归档v53仍嵌入单JAR。没有新增分发字体或美术资源。详见[JX3_FONT_ID_SIZE_UI.md](JX3_FONT_ID_SIZE_UI.md)。

已修正原字号与Minecraft TTF像素行高混用造成的字形偏小，并分别接通原行高、基线和物理像素对齐；黑体原先额外缩小约11%。529项JUnit、78项来源／导入检查及六组客户端251张截图对应操作通过，已查看9张样本。仅29份字体JSON／清单改变，原字体和美术字节保留、资源仍内置单JAR。阴影／描边、特殊字体缩放、剩余主要UI与整体验收仍未完成；3D搁置，52未发送。详见[JX3_FONT_EM_UI.md](JX3_FONT_EM_UI.md)。

已接通24个原字体方案的竖排标记、原TTF纵向字高／列宽及竖向单列／多列绘制，补上武学页原位置的“奇穴”标题。527项JUnit、72项来源／导入检查及三组客户端131张截图对应操作通过，已查看7张本轮样本及用户原参考图。资源仍内置单JAR，仅字体清单元数据改变；完整字体后端／缩放等价、其余主要UI及整体验收仍未完成，3D搁置，52未发送。详见[JX3_VERTICAL_TEXT_UI.md](JX3_VERTICAL_TEXT_UI.md)。

水平文字已接入原FontSpacing：单行、多行、裁剪和省略共用字距，修复原武学说明负字距不起作用的问题。522项JUnit、49项来源检查及三组客户端129张截图对应操作通过，已查看7张样本。原字体／图片／内置v50资源不变。真正竖排、完整字体后端与缩放等价、其余UI和整体验收仍未完成；3D搁置，52未发送。详见[JX3_TEXT_SPACING_UI.md](JX3_TEXT_SPACING_UI.md)。

通用水平多行文字已接入原换行、负行距、整段居中和末行省略，武学分类移除逐字手工摆放。516项JUnit、44项来源检查及三组客户端129张截图对应操作通过；已查看7张样本。原图／字体／内置v50资源未改。真正竖排、非零字距和完整UI仍未完成，3D搁置，52未发送。详见[JX3_TEXT_FLOW_UI.md](JX3_TEXT_FLOW_UI.md)。

单行文字已接入原完整显示、浮点裁剪、省略和对齐规则，武学长名称改为格内省略，提示保留全名。504项JUnit、39项来源检查，以及六组初轮、两组修复后和超宽名称专门回归通过；已查看8张最终样本。原图／字体／内置v50资源未改。完整UI仍未完成，3D搁置，52未发送。详见[JX3_TEXT_LINE_UI.md](JX3_TEXT_LINE_UI.md)。

本轮原物品框状态（开发2.3.52，整体UI未完成）：已从原客户端读取jx3_box.xml，按原48乘48图集帧、物品框完整目标矩形和引擎状态顺序接入微型方案“在用”九帧循环；原悬停／按下／禁用贴图替换近似绘制。当前绑定方案独立显示，关闭／切换／恢复后标记同步；选择在松开时提交，移出松开取消。468项JUnit、42项原来源／导入Python和109张聚焦客户端截图对应操作检查通过，服务器／网络／模型393份class与55项Forge测试构建一致。原图与字体保持，配置与13条切片／动画一起内置v49单JAR，协议38不变。完整原Hand、其余Box／CicleBox、逐页布局字体及所有剩余UI／联机仍未完成，52未发送，模型搁置。详见[JX3_BOX_STATES_UI.md](JX3_BOX_STATES_UI.md)。

本轮通用菜单保留完整条目及动作，按原高度限制和10像素步长裁剪；分隔线按17原像素累计，子菜单独立滚动，聊天长联系人取消截断重建，各菜单接入按下／拖动／松开／滚轮。491项JUnit、31项来源与四组客户端64张截图对应操作检查通过。其余原菜单素材／状态、Handle／WndScroll、字体布局、主要UI及完整验收仍未完成。资源内置v49，3D搁置，52未发送。详见[JX3_SHARED_POPUP_SCROLL_UI.md](JX3_SHARED_POPUP_SCROLL_UI.md)。

本轮按原WndScroll的10原像素步长、ceil范围和8步翻页替换命令候选的整行近似，文字／高亮／命中共用半行裁剪，保留原生选词后端。485项JUnit、30项来源和nativeChat的29张截图对应操作检查通过。其余原滚动窗口、字体布局、主要UI及全套验收仍未完成。393份原有服务器／网络／数据class和34493份内置资源未改。3D搁置，52未发送。详见[JX3_PIXEL_SCROLL_UI.md](JX3_PIXEL_SCROLL_UI.md)。

本轮按原PopupMenu脚本及KGUI静态证据接入透明窄轨道、比例抓取、翻页和捕获释放；原滑块无贴图、上下箭头零尺寸。479项JUnit、29项原来源及nativeChat的25张截图对应操作检查通过，覆盖0.75/1.25与GUI2/4。当前候选仍按原生后端的行索引滚动，完整PixelScroll／其他主要UI和全套验收未完成。原有393份服务器／网络／数据class及34493份内置资源未改。3D搁置，52未发送。详见[JX3_MENU_SCROLL_UI.md](JX3_MENU_SCROLL_UI.md)。

普通TipPanel背景已按原ImageType10／Alpha212恢复切分；武学窗口修复奇数坐标／尺寸分别取整的1像素溢出。474项JUnit、26项来源、完整提示留驻链与聊天共39张截图对应检查通过；原素材仍内置v49且未修改。原滑块、CorrectPos和完整UI仍未完成，见[JX3_TOOLTIP_BORDER_UI.md](JX3_TOOLTIP_BORDER_UI.md)及handoff/jx3/tooltip-border-9976-reference.json。3D搁置，52未发送。

命令候选／用法／错误提示已用原PopupMenuPanel素材、字体18及行高恢复，候选与普通菜单改用原ImageType切分，修复宽面板边框和文字错位。471项JUnit、20项来源、最终四组客户端48张截图对应检查通过；原图／字体／v49内置资源未变。原滑块、普通提示框边框及完整UI仍未完成，见[JX3_COMMAND_POPUP_UI.md](JX3_COMMAND_POPUP_UI.md)与handoff/jx3/command-popup-9976-reference.json。3D搁置，52未发送。

聊天发送框已接原字体162、焦点／选区颜色与长度配置，聊天控件和底图使用统一局部缩放及鼠标映射，保留真实命令补全／发送／历史。468项JUnit、18项来源和四组客户端40张截图对应检查通过；原素材仍内置v49且未修改。命令候选／用法提示的原皮肤和全套UI仍待继续，见[JX3_CHAT_INPUT_UI.md](JX3_CHAT_INPUT_UI.md)与handoff/jx3/chat-input-9976-reference.json。3D搁置，52未发送。

本轮仓库、普通箱子、商店及聊天搜索的原字体／选区／长度／提示已接入，并修复短词首字裁剪。修复后的四组客户端检查／34张截图、468项JUnit与17项来源检查通过；v49内置原素材未改动。原KGUI和Lua只静态读取，来源及验证边界见[JX3_SEARCH_FIELDS_UI.md](JX3_SEARCH_FIELDS_UI.md)和handoff/jx3/search-fields-9976-reference.json。整体UI未完成，模型搁置，52未发送。

本轮搜索输入框字体修复（开发2.3.52，整体UI未完成）：背包搜索恢复原父链尺寸、ContentVAlign垂直居中、10字符限制及原选区／光标／焦点颜色；材料搜索使用原PlaceholderFontScheme107。中文编辑、横向滚动、删除保留真实编辑器行为，文字裁剪在字段内；修正首轮发现的选中文字重复绘制。点击熔嵌控件释放搜索焦点，输入时阻止移动、退出输入后恢复。468项JUnit和最终100张聚焦客户端截图对应操作检查通过，服务器／网络／模型字节与55项Forge测试的构建相同。原图、字体和内置v48不变，协议38保持；全局字体布局、其余界面及完整联机仍待继续，52未发送，模型搁置。详见[JX3_ORIGINAL_EDIT_UI.md](JX3_ORIGINAL_EDIT_UI.md)。

本轮武器拖入绑定（开发2.3.52，整体UI未完成）：去除空栏点击打开的额外武器选择窗，改为从真实背包拖入、或先点起武器再点击绑定栏。服务器验证原格／完整NBT／真实游标／菜单／战斗／版本／重复绑定后，一次归还原格并登记方案0，拒绝时不作部分修改。467项JUnit、55项Forge及95张聚焦客户端截图对应操作检查通过，包括拖着物品切换GUI4至2、归还原格、绑定后正常拾取放回。协议38新增消息38，旧0至37保持，联机两端需同版；原素材和字体仍为内置v48单JAR。完整原Hand、微型框在用标记、逐页字体布局、附魔评分和协议38外部TCP仍待继续，52未发送，模型继续搁置。详见[JX3_HELD_WEAPON_BINDING_UI.md](JX3_HELD_WEAPON_BINDING_UI.md)。

本轮熔嵌菜单与动画修复（开发2.3.52，整体UI未完成）：武器右键恢复原“删除”弹出菜单，支持取消、外部点击关闭、开菜单移动、缩放关闭和旧菜单版本校验；方案选中恢复原9帧900毫秒循环，确认熔嵌恢复原13帧975毫秒单次动画，并区分悬停高亮。普通弹出菜单文字按原垂直居中，去除额外下移。467项JUnit、51项Forge、38项Python及89张聚焦客户端截图对应操作检查通过。资源内置v48单JAR，协议37保持；52未发送，模型继续搁置。完整原Hand、布局／字体逐页视觉、旧颜色条件、附魔评分及完整联机仍待继续。详见[JX3_REFINING_MENU_ANIMATION_UI.md](JX3_REFINING_MENU_ANIMATION_UI.md)。

本轮五彩石方案阶段（开发2.3.52，整体UI未完成）：原四个方案孔位、确认扣一颗／取消、六项武器绑定、原SmallBag_Min四选窗口、独立方案改选／删除、栏位保存／同步和实际技能加成已接通。原双参数保留，固定数值向现有技能后端只计入一次；原五颗／等级和10条件使既有治疗技能增加118，轻重剑只应用各自生效的绑定。465项JUnit、51项Forge、37项Python和79张聚焦客户端截图对应操作检查通过，694份正式class与实测包相同，内置资源和偏好恢复均核对。资源内置v47单JAR，协议37，旧消息0至35保留。旧特定颜色条件、原Hand／绑定菜单／动画／遮罩／AutoSize、附魔、完整评分、逐页视觉及当前外部TCP仍未完成；52尚未交付或发QQ。详见[五彩石方案记录](JX3_COLORED_STONE_PLANS_UI.md)。下方较早阶段记录不表示当前仍未接通这些方案操作。


2026-10-17五彩石材料阶段：原9976 Other.tab的8741条Genre11、Item.txt对应显示、Enchant.tab直接属性与String.lua条件文字，以及27组原UITex／DDS现用于开发52背包和提示，全部图像随模组内置v46。来源、原字节校验及边界见[五彩石记录](JX3_COLORED_STONE_UI.md)和`handoff/jx3/colored-stones-9976-reference.json`。已有PNG／TTF保持原样，未运行原游戏或Lua；四套方案和武器绑定／实际加成仍未实现。

2026-10-17材料小背包阶段：原SmallBag窗口/47图块、按绑定和物品编号排序的真实格位、八种禁用样例、名称搜索/焦点交接、精炼数量初值1和取消、普通熔嵌拖放、滚轮与滚动条已接入2.3.52协议36。447项JUnit、31项本轮Python通过，375份服务器/数据/网络class与44项Forge测试构建相同。最终60张聚焦截图及操作检查覆盖原精炼/剥离/熔嵌、搜索输入与开窗移动、拖动中的固定尺寸、30格真实材料和跨越旧24格边界的地址1474。内置v45，23521来源哈希、680正式class与实测包一致；首轮搜索焦点及第二轮测试地址失败记录保留。证据见build/ui-port/refining52-smallbag-address-native-evidence/receipt.json和ui52-smallbag-address-byte-audit.json；完整边界见doc/JX3_SMALL_BAG_UI.md。完整Hand路由/边缘遮罩/灰化/原红公告、五彩石/附魔/评分及全部UI/视觉/外部TCP仍未完成，52未交付；下述早期记录为历史。

2026-10-17普通熔嵌阶段：2.3.52协议36新增消息35，原380宽页面、106种原五行石附魔映射、确认/取消/每孔扣1颗、栏位保存/同步、实际装备提示和旧技能属性已接通。441项JUnit、44项Forge、30项本轮Python通过；375份服务器/数据/网络class与Forge测试构建相同。对齐修正后的44张聚焦客户端截图及断言通过，修正KGUI PosType9统计数值重叠、重剑共用标题和原字体颜色。原文件23517份哈希校验、8原表、673份正式class与测试包一致；资源仍内置单JAR，未执行原Lua/客户端代码。证据见build/ui-port/refining52-socket-alignment-native-evidence/receipt.json和ui52-socket-alignment-byte-audit.json，边界见doc/JX3_SOCKET_UI.md。五彩石/附魔/评分、原SmallBag/完整拖放、原Wnd/AutoSize/玻璃/全页字体布局、物理输入及外部TCP仍未验收；52未交付，完整UI未完成，3D研究保持搁置。以下早期阶段记录为历史。

2026-10-17熔嵌在研：完成原附魔/孔位映射、属性公式、栏位状态和确认文字准备；437项JUnit、33项相关Python及86条既有原文对照通过。当前仅源码，尚未连接玩家熔嵌页、服务器扣材料/保存/同步及技能属性，未重新构建或发送52。当前开发JAR仍为上一轮精炼/剥离实测包。完整边界和下一步见[JX3_SOCKET_UI.md](JX3_SOCKET_UI.md)；模型搁置，完整UI未完成。

2026-10-17剥离素材：ValueToDiamond.tab、Other表6413破损五行石、图标2311及原UITex/DDS、Font100描述；String.lua栏位名称/帧、原确认及Font196警告、MessageBox倒计时MSG_BRACKET。未运行剑网三或执行Lua；读取容器删除、VM停止。既有PNG/TTF未改，资源内置单JAR。哈希、静态函数、服务器适配及待核实按钮标题见[JX3_EXTRACTION_UI.md](JX3_EXTRACTION_UI.md)和handoff/jx3/refining-9976-reference.json。

2026-10-17精炼选材：新增原AutoSelectDiamond.lua（4111字节，SHA256 94cbcf2fef66b3689daa225a3d66692cb0995a7109d0fbfab7b6c79341a2804c）和DiamondCost.txt（102字节，SHA256 fb64f2a5837d9aa6357a73e9a80052aec5041c69ac3dcee49b39911ba6513226）作为静态依据；原精炼数据增至5表。v42包含75项精炼原文数据、154项展开原文索引，既有70项原文和11480份PNG/TTF不变。新增中文数字按原GB18030读取，材料标题/可交易后缀、Font2/71确认及Font41按钮均取原资源。通过隔离资源API读取，不启动游戏、不执行Lua；KGUI和Client二进制只静态检查。原闭包、fCost单精度提升和绑定常量的出处见[JX3_REFINING_UI.md](JX3_REFINING_UI.md)及handoff/jx3/refining-9976-reference.json，资源VM已停止。以下保留历史记录。

2026-10-16（2.3.49）：本轮没有新增/重绘/替换美术、字体或清单，继续完整内置v36。拆分入口依据原BigBagPanel.lua/BigBankPanel.lua静态字节码，source proof为build/ui-port/bag49-original-source-proof.json；只读文件，没有执行原Lua或启动剑网三。正式单JAR build/libs/mirror_moon_engine-2.3.49.jar为121986569字节，SHA256 d7547071be984c3e06852497d93edb6499fd1acfc43be05cf90d648efab23a21；581个运行类与最终完整客户端及四TCP夹具逐字节一致，34206项原UI资源内置，v36图片/字体/清单原字节均未改动。23369份必需原来源再次核对。两份隔离实例config/options恢复原字节，仅留正式49，全部本轮原生JVM退出。证据build/ui-port/bag49-installed-runtime-identity.json。完整移植继续进行。Shift+右键只确认了原InsertEquipOptMenu/Box_InsertAddonMenu调用，未找到扩展定义，尚未迁移原装备菜单及强化操作；本轮阻止其错误落入Minecraft快捷转移，不宣称已实现原菜单。生活技能包/完整获取与物品生命周期、原强化/熔嵌附魔、原3D/合成、任务及完整社交交易等主要窗口仍未完成。最终完整目标及QQ交付尚待完成。

2026-10-16（2.3.48本阶段验收）：评分徽章直接用CommonPanel7.UITex原帧17–23，原分项指示点、FontScheme200与六条原String.lua评分文字保留。v36只扩展两份清单，图片/字体与v35逐字节一致。评分依据原SO3ItemHouseX64.dll（338360字节，SHA256 57c372f2a4d9d62e24529e46e4416783d779e3d392b63f09eefaf342718d88a4）和JX3LogicEditOperationX64.dll（10718136字节，SHA256 cb34b0ee46fbb0662d6e6f436bd4052cfec1c708670939e6dc4505f96d7b37c9）的静态指令/数据；评分DLL未执行或放入模组，Java负责适配。23369份必需原来源保持。340项Java、85项Python零失败/错误/跳过；186项基础、6项心法、7项组合预设、18项装备Forge检查通过。修正后的安装客户端专项28张新截图、完整回归15份新PASS/148张新截图，以及四组实际双进程回环TCP均通过。正式单JAR build/libs/mirror_moon_engine-2.3.48.jar为121985524字节，SHA256 a93ed67a0de2e34f90d0ec5478e503e96bb15f9793d49ba9c6117a808f3c96f2。581个运行类、35040个非目录且非Manifest运行条目与最终完整客户端及全部TCP夹具一致；34206项原UI资源直接内置。所有本轮原生JVM退出，两个隔离实例config/options按原字节恢复，仅留正式48。证据build/ui-port/character48-installed-runtime-identity.json。精炼装备栏、熔嵌五行石/五彩石和原附魔玩法尚未迁移，当前原装备模板没有这些增益，分项为0；Minecraft附魔不冒充剑网三精炼/附魔。原攻击/守御评分、完整原评分提示富文本、其余属性/原主属性及心法被动、资格/经济/弹药、套装/触发/随机效果、原3D/合成和剩余主要UI仍待继续。物理键鼠/IME及真实账号认证不在受控回调验收范围。完整目标和最终QQ交付尚未完成。

2026-10-16（2.3.47本阶段验收）：原CharInfoMore.lua33574字节，SHA256 39660c283ba909628d513ec59381f25ec3d58001749c5d46a5bfdd4ee712298f，仅静态读取闭包/指令并校验内置资料，不运行原游戏/Lua。角色原标题26→34，原图片/字体字节保持。v35输入110647667字节，SHA256 039cc490573698aa40c042bf1331760aaeb90ef1427c55d7cffd6c9258b82315；只新增原Lua资料并扩展三份清单。23369份必需原来源全部一致。337项Java、84项Python检查零失败/错误/跳过；186项基础、6项心法、7项组合预设、17项装备Forge检查通过。完整安装客户端15份新PASS/138张新截图，四组实际双进程回环TCP均通过真实Forge状态查询与协商。正式单JAR build/libs/mirror_moon_engine-2.3.47.jar为121977834字节，SHA256 c67afca5d2d156e4880f0c139bfe5fb098c3524e2911ffed6c8c7a7191e73e00。578个运行类、35037个非目录且非Manifest运行条目与完整客户端及全部实际TCP安装包一致，34206项原UI资源匹配v35。所有本轮原生JVM退出，两个隔离实例config/options按原字节恢复，仅保留正式47。最终记录build/ui-port/character47-installed-runtime-identity.json。完整原战斗公式/模型、其余属性与主要UI仍在迁移，不能以本阶段通过声称完整剑网三还原。

2026-10-16（2.3.46本阶段验收）：331项Java/83项Python、完整安装原生15份新PASS/137张新截图及相关实际TCP心法/装备/属性选择/玩家隔离通过。573类/35031运行非Manifest文件与实机测试包相同，34205原UI资源内置；两个实例配置已恢复且仅留正式46。正式包121953840字节，SHA256 c87d8170893bd65c1dbcfcdc79f004829c98b7d561852f8bd1dc187c365d5699。未重跑未变的服务器GameTests和其余三组TCP，45成绩保持历史范围。完整原45项/属性换算、评分与其余主要UI尚未完成；下文46开发记录是此前的阶段证据，最终范围见doc/JX3_UI_RUNTIME.md。

2026-10-16（2.3.46开发中）：详细属性使用9976的CharInfoMore.ini/Lua原基础/伤害/生存/其他分组、主属性顺序、FontScheme27组名/18属性行、原分隔线、勾选与悬停图。UpdateAttrState的Button4.UITex帧为勾选0/悬停1、未勾选4/悬停5，非自绘。新增13条原String.lua字面标题，总26条角色标题保持来源；v34输入110634400字节，SHA256 fd63b3cd4604fb9c1def2914ba1dcea6e1a1c6848f25afde4c60b277e0b8d8f2，原图和字体字节不变，只扩展两份清单。原始分组静态依据见build/ui-port/character46-original-attribute-ui-source-audit.json；历史外观参照[官方人物属性说明](https://jx3.xoyo.com/show-3776-27-1.html?cid=3720&fid=3605&in=0)，其2018旧界面不替代本机9976布局。当前15行来自现有真实技能/装备数值；未以假值填满原45项，原内功分系/等级换算、评分和其他行仍待迁移。331项Java、83项Python与原生聚焦选择/保存/重开/滚动/拖动通过，完整及联机验收仍待完成。

2026-10-16（2.3.45本阶段验收）：327项Java、82项Python、186+6+7+15项Forge、15份完整安装原生新结果及四组实际TCP已通过；v33的34205项原UI资源直接内置正式JAR，23369份原来源哈希一致。原图与字体未改字节，仅扩展三份清单并新增两张原属性表。正式包121942045字节，SHA256 6fb2b9b8e29525b21da39380b914fe7f51c2bedf0bdec2eac94f63896fe54c2b；实例配置恢复并仅留正式45。完整原战斗公式、额外效果与完整UI仍未完成；下文45开发记录为此前窄阶段的历史证据，最终范围见doc/JX3_UI_RUNTIME.md。

2026-10-16（2.3.45开发中的属性桥接）：v33输入110633733字节，SHA256 0e5213643bb9265bb0eb320807cc49376c59085622f74277a62ec594b5de3b12，新增四条已核实的原治疗/防御/加速标题。原图片不变，两张属性原表直接内置。服务器已将14类固定原属性接到既有自定义技能规则，基础存档与装备派生值分离；原会心/破防/无双等级换算、白字/武器速度、套装/触发/坐骑/随机范围及评分仍未实现，不能声称完整原战斗数值。327项Java、82项Python、15项装备Forge及安装客户端聚焦检查通过；血量上限1636、卸戒指1618/恢复、治疗13→222与GUI2/4原字/颜色已核对。完整UI与真实TCP正在复验，尚非正式45验收。以下v32记录是此前提示阶段的历史范围。

2026-10-16（2.3.45开发中，未发布）：只读9976原资源包取回settings/item/Attrib.tab（6153128字节，SHA256 f2c1ea05b0bf164d5414334d593c7da4c2f34ffda64b45c837053d05ad30d17f）及辅助Player.lua；没有启动剑网三、执行原Lua。115519条原属性记录可解析，三张装备表引用的43594个非零Magic身份全部连接成功。UI/Scheme/Case/attribute.txt（24698字节，SHA256 b9496a7c3682a222153d2286a15d0b6e707e2e9ffc5ac4639d9aa03d85ffc048）保留原310条基础/附加/预览模板，按22种原表达式的有限算术与文字语法显示，不执行脚本。原Item.lua的FormatAttributeValue及GetItemFontColorByQuality静态核对；105/106原字体、绿色/白色及品质名颜色直接沿用原资料，修正Minecraft品质2黄字。三种独立描述分支与三条范围属性保留为待实现部分，不任意生成结果。

v32构建输入110633518字节，SHA256 5108c9db96a4d93ea4733cfac4b25e6fd21b7ad36a6b681a095f906b0d9ff9fb，两张原属性表与字体资料直接内置验证模组，仍无外置资源包要求。8项定向Java检查及原生角色菜单/穿卸/自定义技能回归通过，已查看GUI2/4原白字、绿字及品质名截图；数据/悬浮说明已接入，装备属性尚未改变实际技能数值，不能宣称完整属性迁移或正式45发布。正式44保持，记录build/ui-port/character45-attribute-runtime-in-progress.json。

2026-10-16（2.3.44装备迁移）：从已下载9976客户端经签名资源读取API取回Custom_Weapon.tab、Custom_Armor.tab、Custom_Trinket.tab、原Item.txt/equipdb/属性显示表及KFActionBarPanel。只读文件与静态Lua，未运行剑网三。三张原装备表共173106行（含三个无效ID0），关联152244个UI身份，152238个找到原Item.txt显示行。Java按原GB18030建立字节索引并按需查询，实际角色菜单和14个原位置已接入；原Magic/完整属性与资格仍未解释成完整原游戏效果。

11187个关联IconID中，11186个按原icon.txt→UITex→DDS定位。内部暂存档SHA256为503a9fce24c1a523a8732b90c2efdd72f6fdadaca7068c167891500ff86dec85（40965948字节）：11182张DDS全部RGB/Alpha像素与PNG一致，11182份原图集配置逐字节保留，未重绘原美术。v31已将原图/四张原表/11186个物品模型内置正式单JAR，11181份去重图标进入Minecraft物品图集；内部ZIP不是外置资源包交付物。原装备三维模型尚未迁移。

九条角色标题/标签来自原UI/String/String.lua及UI/Scheme/Case/String.txt（后者151701字节，SHA256 4973622c12638013272931ca4468a9b44b2d16e4e95aba07a3a9ca1c7e7ca94f），保留原字节；没有执行Lua。CharacterPanel/CharInfo/CharInfoMore使用原活动层级与PosType7/8数值流式位置、原FontScheme及对齐。v31归档109775224字节，SHA256 a90b69c3272dcce6858a292b3ab7c42a7ca800b2b30e7d85e3e3941441b74ab0；23367份必需原来源哈希全部通过，见build/ui-port/character-v31-original-source-audit.json。

原资料缺陷保持为显式证据：UI身份42495/110437/110438/116389/119592/119657缺少原显示行；IconID2068原FileName为“armor/Pants/def_kunlun_001_02 .UITex”，该带空格路径缺失。无空格的近似文件存在，但尚无原客户端规范化路径行为证据，因此未静默替换。来源/像素校验见build/ui-port/character-equipment-foundation-identity.json及character-equipment-original-art-pixel-audit.json；最终完整原生及四组真实TCP通过，正式44单JAR包含上述资源。

2026-10-16（2.3.43）完整预设窗口与角色装备页沿用9976的ActionBarBind、KungFuPanel和CharacterPanel原图、原字体和原位置；没有新增或重绘图片。从已下载客户端经签名文件读取API获取UI/String/String.lua（910010字节，SHA256 b3eef69fe9f06d07f1e1acbf68c9ea452f1534dc0114c40672f2a905791da1e8），仅静态匹配连续的字面量表写入，提取六个原方案名、默认页/不绑定文字、删除确认及装备提示。没有运行剑网三或执行原Lua。STR_ABB_TITLE_TIPS/STR_MOUNT_KUNGFU键仍未在该全局表中找到；“战斗预设”标题与实际查看的历史视频一致，其他未解析本地化继续列为未完成。

v28归档54919394字节，SHA256 b176627bbbad50b87afdbe00f131a6323923f71ef6a3a00a5777d422651bb545：244原图、4937切片、387份原资料，共674份内置UI运行资源。v26已有的671份非清单资源逐字节保持；只更新两份清单并新增原String.lua。默认页箭头的正常/悬停/禁用来自Button.UITex的67/68/70原帧。475份必需来源重新核对哈希，来源见build/ui-port/presets-v28-source-assets-audit.json及presets-original-source-audit.json。

已通过浏览器实际查看[摩卡Mochaccino的原游戏战斗预设视频](https://www.bilibili.com/video/BV1m94y1y7QN/)00:48画面，核对上半部的心法、武学、装备、快捷栏与保存，以及下半部独立状态区域。该2022年历史界面使用早期方案下拉框；本次六个编号按钮与名称以9976本机原文件为准。没有下载或分发该参考视频。当前后端提供六套引用组合和四套六部位真实装备；原额外装备类别、秘籍、被动/运功、特殊状态与完整原玩法仍待迁移。

2026-10-16（2.3.42）主快捷栏心法球体、KungFuPanel双列列表和ActionBarBind.Wnd_State部件来自9976原INI/Lua、String_ActionBarBind.txt及原图集/字体。Lua只静态解析，未启动原游戏或执行原Lua。保留原914×116主栏、130宽分组、62×67格与46×46图标、27高标题及原弹出锚点；状态部件使用原“状态预设/状态/快捷栏”文字和Button.UITex帧67/68。原ActionBarBind的六套战斗预设、装备/奇穴组合、首次引导与特殊状态尚未迁移。当前后端仍使用本模组自定义技能和服务器存档。

v26归档54603544字节，SHA256 3af988baaa0df7606002cd2e522d11f75a89ac085fab9c3b27342ff7d3573842，包含244张原图、4935切片、386份原资料，共673份内置UI运行资源。除两份资源/来源清单外，v23已有664份资源保持原字节；新增原面板/脚本/文字表与原图集使用相同的来源和DDS→PNG像素保留校验。474份必需来源全部核对哈希。v24/v25是本机中间归档；拒绝覆盖既有归档的失败日志保留，不计为构建成功。来源与范围见build/ui-port/mainbar-original-source-audit.json及mainbar-v26-source-assets-audit.json；单JAR内置方式保持。

2026-10-15（2.3.41）心法列表/启用接入只复用v23已有的9976原资源与字体，666份UI运行资源保持原字节；467份来源哈希重新核对。原NewSkillPanel.lua只静态读取SelectMKungfu/MountKungfu与PopupMKungfuList；没有执行原Lua或原游戏。列表使用原222×36模板、26像素图标、NewSkills1原锁定/按钮帧和TextShadow帧8，修正大小写不同的锁定原节。透明原菜单底下添加从Common.UITex帧33中心取样的RGB21/26/31遮挡色；这是防止文字穿透的合成适配，未声称恢复原玻璃模糊。来源证据build/ui-port/kungfu-original-source-audit.json，现有技能适配与未完成原玩法见[JX3_KUNGFU.md](JX3_KUNGFU.md)。

# 界面与示例素材记录

2026-10-13 的原资源接入、字号/锚点、快捷栏与设置迁移及明确未完成范围见 [当前运行适配记录](JX3_UI_RUNTIME.md)。此前各轮是历史验收记录，不能把旧 16 槽阶段当作当前 128 槽实现，也不能把阶段通过当作完整移植完成。此次使用官方 1.5.0.9976 读副本中的原 INI/UITex、421 个字体方案和 4 份原 TTF；原素材、私人 QQ 参考图、客户端 DLL 与生成资源包保持本地，不提交到 Git。 四张原世界标记 DDS 已从官方流式数据的对应记录补取，原 CRC/MD5 和交接 SHA-256 均通过；金色选中标记现已在 Minecraft 实机显示并保留原有连线。

原工程使用 Codex 内置 image_gen 工具生成图标 atlas 与工坊背景，并将实际 PNG 复制进项目。界面控件、HUD、时间轴、骨架、命中盒、剑气、莲花、旋风与范围提示由工程代码渲染；这些既有素材不是剑网3原始资源。

本轮另使用原 `a_alpha08hd.dds` 的左右遮罩、原选中 PSS 的 61 点编译尺寸曲线，以及原 `J_角色箭头02.Mesh`、60 度 DDS 与面向 PSS 中的四层尺寸、位移、颜色及 UV 时钟参数。原文件均保持本地，Java 只读取数据，不执行原 Lua/编辑器代码。官网真实面向图片用于核对外观，四层原面向图片/模型、UV 滚动与双层选中特效已通过 Minecraft 实机验证；完整发射器和未随客户端提供的原 FX 公式仍未完成校准。

## 剑网3原资源接入（进行中）

2026-10-15（2.3.35）使用原NewQiXue1.UITex帧1/2/4/5恢复四色奇穴边框，颜色映射来自原GetColorFrame字面量上值，空槽/等级状态复用NewSkillPanel的原图与原位置。素材归档v19仅改变资源清单与来源清单，所有图片、字体等其余条目与v18逐字节一致；4437切片/594份内置运行资源，不生成替代美术。原核心/心法玩法与选择SFX仍未完成。来源证据为build/ui-port/talent-colors-source-audit.json。

2026-10-15（2.3.34）进一步依据原NewSkillPanel的HX/CG/MIX配置恢复核心/常规/混选布局，使用已有v18原Image_Gather_BG_Mix、Image_QiXueMix、Wnd_QiXueMod、Image_Pre与提交按钮，没有新增生成图片。三选限制只静态读取SelectMixQixue编译指令并与原配置交叉检查；没有执行原Lua。源文件SHA与局限记录于build/ui-port/qixue-original-source-audit.json，字段接入方式见[JX3_UI_RUNTIME.md](JX3_UI_RUNTIME.md)。原生选中粒子、核心颜色依赖和两张天策BG5仍未完成，不能将这轮结构与功能迁移称为完整原游戏奇穴玩法还原。

`Jx3UiSkin` 与 `scripts/import_jx3_ui.py` 提供原始图集、透明通道、边框分片和按钮状态的资源包接入。从2.3.30起，按用户明确要求，原字体、贴图、模型与布局直接内置在单个发布模组JAR中。构建素材归档留在本机作为输入，安装不需要外置资源包。源码保留原资源校验清单，不把既有生成素材标记为原资源。导入器逐项保存源文件与输出文件 SHA-256、客户端版本、像素保留验证及布局参考，记录在资源包的 `jx3_provenance.json` 中；具体步骤见 `doc/JX3_UI_IMPORT.txt`。下文阶段记录列出实际版本、资源路径及已测范围；原游戏逐像素对照仍待完成。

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

包物品图标已从1.5.0.9976原Item/icon表提取，替换此前的bundle占位。原路径为system/pack/animalstuff43、bagNew01b、bagNew04a、system/drug/craftas_150及quest/activity/chunjiehuodong11的UITex/DDS。转PNG核对RGBA像素和透明度，实际物品图集使用相同PNG字节。原图、字体、脚本和资源包继续仅保存在本机忽略目录。原BigBagFilterSetting的分类图标与Box图集品质边框直接复用，未重绘；品质颜色及完整nQuality映射的证据范围见JX3_UI_RUNTIME.md。

2026-10-14的60格基础行囊以用户给出的实机背包截图为容量依据。数量窗口沿用9976的GetNumberPanel.ini及原图集、FontScheme18；GetNumberPanel.lua只作静态反编译，未执行。其全选、限值、加减和确定/取消流程作为适配依据；未从这个窗口推断不存在于已读资料中的“多组拆分”。本轮没有新增绘制素材，仍使用本机backpack-original-v5资源包。

2026-10-14面向设置阶段：从9976独立读副本读取UI/Config/Default/TargetFaceSet.ini，原Lua仅静态反编译；窗口沿用原图集与FontScheme18。30°/90°边缘花纹从官方zhcn_hd/1.0.0.8375/999/000.dat原记录补取，验证CRC、MD5和SHA256；转PNG保留原RGBA像素。三套原PSS、材质和方向贴图分别用于30°/60°/90°选项。本机target-face-v6包有166原图、4145切片、294份原资料，SHA256为39e7a9115e62e4cc5bde4f7d21bf1a63f2eece275e186665ab0b87475cd65e22。金色亮边合成、空心提取及世界尺寸换算是Minecraft视觉适配，未宣称已获得原FX公式。没有生成、重绘或上传原素材。

2026-10-14书籍阅读阶段：从同一9976独立读副本读取CraftReaderPanel.ini/Lua、UI/Script/Item.lua和Box.lua，原Lua仅作静态研究。阅读窗口复用原PanelBg2、MailPanel、Button_Paper图集和FontScheme160/40；原QuestPanel图集也按INI依赖保存。四张原TGA转换为PNG，沿用离线导入器的RGBA/透明度校验，不重绘。book-v7本机资源包170原图、4271切片、299份原资料，SHA256为438e80ee9bf9891ec7d4eb41218af49aa86dc344e4a08b0e1c8222ce12c2aa4c；313份原文件参考均校验一致。原字体、图片、INI、脚本和资源包继续保存在本机忽略目录，不随Git和模组JAR上传。官网2018阅读攻略的实机图用于识别旧版阅读模式，实际皮肤取自9976原客户端。

2026-10-14普通弹出菜单阶段：直接读取9976的UI/Script/PopupMenu.lua与UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini，复用SystemButton_1.UITex第33帧和TextShadow.UITex第8帧，原字体FontScheme18；不绘制替代图片、不执行Lua。普通菜单背景与悬停源纹理原已存在于本机资源目录。本机popup-v8含170原图、4273切片、301份原资料，SHA256为f21242cc6594c7c7a32faa2d26504c3c47ebd09ee68609feb38eaf3172c647a7。原图、字体、INI、脚本和资源包仍仅保留本机忽略目录；Git只记录适配代码和原文件哈希。ItemBox.lua、EquipInquireCommon.lua是另行读取的静态研究资料，未把其内容放入模组或当前资源包。公开旧evilwk/Jx3Unpack只用于寻找原路径，未用它替代9976当前实现。

2026-10-14个人银行阶段：沿用当前9976原BigBankPanel图集切片与FontScheme2/18、原分类表及原包物品图标；新读取BigBankPanel.lua和settings/GameWorldConstList.ini并记录哈希。银行五档扩容价来自原[ITEM]常量，原DLL只作本机只读静态佐证，不装载至Minecraft。bank-v9含170原图、4306切片和303份原资料，SHA256 efb8c74a800e55125132a352b01f6e92b1816ef360a50bc7a45839b127881ba1。没有生成替代艺术素材；基础银行图标和基础容量仍是明确待核实项，原资源不上传、不嵌入模组JAR。

2026-10-14背包/银行窗口阶段：原BigBankPanel.UpdateBag的374号底包图标已由当前9976 icon.txt确认，指向已保存的System/Pack/animalstuff43.UITex第0帧；此前“银行基础图标待核实”的记录已解决。原UpdateSize闭包参数与UpdateCompact关闭组分支只作静态检查；未执行原Lua。新增使用原Btn_Drag、筛选背景/箭头和清除筛选切片，无重绘。bank-window-v10本机包含170原图、4323切片和303份原资料，SHA256 7369c0e43b697d69b7134223f08617a1400d17653769525faaebc1906f164121。原文件和包继续留在本机忽略目录；Git和发布JAR不包含原图、字体和脚本。

2026-10-14提示框阶段：新增读取9976的UI/Script/Tip.lua，33459字节，SHA256 258415fc1651772356c2aa34f783d95762364086695aed68eadec1ded13d7277；仅作静态研究。普通GetTipFrame明确打开TipPanel，而另读的TipMod.ini属于增强信息附件，未用作普通提示背景。复用已保存的TipPanel.ini、UItimate/UICommon/PanelBg.UITex第7帧与原TGA，以及FontScheme0/18/60；没有新增或重绘艺术素材。tip-v11本机资源包包含170原图、4324切片和304份原资料，SHA256 9a0fcda1fad43c5c36860c50f9749cec1329288d11566d23c0ad2882f9549398。背景Alpha212和排版尺寸来自原INI/Lua；原引擎ImageType10拉伸公式尚未恢复，当前沿用适配器拉伸，不能称原渲染完全等价。318份必需原文件均校验一致，原图、字体、配置和脚本继续只保留本机。

2026-10-14技能留驻阶段：新增读取同版本UI/Script/Skill.lua，59597字节，SHA256 b506305588269a4830a9edf287c9842f1bb27e2b8c38507a851c66362b008806，仅作静态反编译。普通OutputSkillTip的400像素宽度、非链接提示的ShiftStay和bHideShare=true直接来自原声明；全局TipPanel_Normal的留驻、阻止替换和松键隐藏来自原Tip.lua。没有新增艺术素材，继续复用原TipPanel背景和字体。tip-stay-v12本机包170原图、4324切片、305份原资料，SHA256 ede53855e0201f50dbe31cbdc2851465ceb91f73524b469357cdd5ff61febd08；319份必需原文件校验一致。原文件、原字体和包继续仅保留本机；滚轮单位、背景拉伸和位置约束仍含Minecraft适配，未声称恢复原引擎公式。


2026-10-14像素缩放与武学默认背景阶段（2.3.27）：从9976快照读取UI/Image/NewSkillsBG/Cangjian.UITex（188字节，SHA256 bc8ed36669ca2c911ccfd6dd1e2017e4578bb01a334bbe348592d0b1d7b6e44d）与NewSkillPanel.UITex（152字节，625fee77b028bb2e3904ad9a22d2050183201d41cdc3dfa073b2cb100e422ef5）。两者逻辑引用TGA，当前原字节实际保存为同名DDS；按原包目录和版本映射，仅补取官方CDN对应范围，验证记录CRC、原内容MD5和SHA256。Cangjian.dds为371632字节，d36491eb8ece685fb6b9101343b392ff53e00ac1edbc808fe9e1ec6742c67daa；NewSkillPanel.dds为4288字节，4dcde30d83f4049c4d07ae47812c2696b7bd94bbc7e8c2fb49c5cd3186f4e71e。导入器逐像素检查DDS→PNG的RGBA一致性，无重绘。武学行和奇穴区使用原INI明确指定的Cangjian第3/4帧默认背景；这不代表已恢复天策等门派的Table_GetMKungfuBg动态背景映射。

本机pixel-ui-v13包172原图、4330切片、307份原资料，SHA256 3e2f034290d6455612c2db4acd208cbcebb35e3bf9a0d1decf46ab1141f3dcff；323份必需原文件均匹配。0.75默认倍率根据用户真实截图与原窗口/格子尺寸校准，保持物理像素尺寸，属于Minecraft显示适配；未宣称得到原Station_SetUIScale内部公式。原图、字体、脚本及包继续留在本机忽略目录，发布JAR与Git不含原文件字节。


2026-10-14聊天页阶段（2.3.28）：新增同版本原UI/Config/Default/ChatPanel/ChatPanel_Recent.ini，11723字节，SHA256 fee00db66ca315870a2fe0f0d6f7704a5f2f6775ecdc6d1e76d96836e18a7e6e。ChatPanel_Data.lua与ChatPanel_Recent.lua仅静态检查：最近页按RecentWhisper联系人和收发方向读取会话，常用页是频道集合。未运行原Lua。原PopupMenuPanel.Image_Check使用已保存Button4.UITex第0帧；原PopupMenu.lua仅在bChecked时显示此图，并为图标宽度增加4原像素留白。本轮直接复用原普通/最近聊天图集、发送控件、设置齿轮、菜单背景/悬停与勾选图，不生成艺术素材。六个页签顺序来自用户QQ截图；为避免搜索按钮重叠而缩短标题宽度，属于Minecraft布局适配。

chat-pages-v14本机包172原图、4394切片、308份原资料，50746510字节，SHA256 2483283b28e2d8690e2b621a91ecf1b487504da0263d1279720369cd5ad9eabd；324份必需原文件匹配。最近页仍使用当前连接的原生消息，原LocalChatData持久会话、好友/语音服务、精确频道颜色/时间头与完整多组窗口尚未完成。原文件与资源包继续仅保留本机，Git及发布JAR不含原字节。


2026-10-14武学门派与心法阶段（2.3.29）：原9976客户端六份UI/Scheme/Case表（school_belong.txt、skill_force_school.txt、MainKungfuInfo.tab、skill_mkungfu_kungfu.txt、skill_kungfu.txt、skill.txt）由已签名9948文件系统只读API读取；只有静态解析，未运行原Lua或游戏。门派/心法/套路名称、背景文件名及Alpha直接来自这些原表。Level0为通用行，存在Level1时以Level1覆盖。原NewSkillPanel.ini指定隐藏旧Kungfu/Qixue复选框，顶部门派模板及心法选择器用于真实可操作的技能分类。

已按目录范围从官方CDN读取江湖一-1..5、天策一-1..4、天策二-1..4，共13张DDS，验证存储版本、CRC、内容MD5和SHA256；四行背景原图尺寸930或932×84，UI按原布局930×84显示；江湖奇穴使用独立的第五张背景与原奇穴区尺寸。26个天策图标（icon.txt的632..657）及26份UITex由只读API读取，切片直接使用原Frame0与原DDS像素。天策一/二-5两个记录的CRC及尺寸符合，目录版本3384与记录版本29不一致，故未导入，也未放宽版本校验。此前Cangjian默认图仍保留原字节，但不再代替当前心法动态背景。所有新增原文件路径/大小/SHA256列于resource-reference-manifest.json，总395份；该清单不包含原字节。

本机martial-v17包211原图、4433切片、340份原资料，52877693字节，SHA256 9db8a13e9fd1afd5e005afba770a0596c1c8cf37b7a1716d6cf50c918ba56b05。没有重绘、AI生成或运行剑网三。原文件、字体、脚本、图标与资源包保持本机忽略目录；Git及发布JAR不含原文件字节。


2026-10-14资源内置阶段（2.3.30）：用户明确要求资源与模组不拆分。当前594份已校验UI资源直接合并到发布JAR的assets/mirror_moon_engine中，包含原贴图转换后的逐像素保真PNG、字体、原布局/脚本/表格资料与对应物品模型；通过Forge mod_resources自动读取，未运行原Lua。原构建ZIP仍仅是本机中间输入，不单独交付；原字节不进入Git，发布JAR现在按用户要求包含已迁移原美术与资料。此前阶段的“JAR不含原资源/安装外置包”记录保留为历史事实，不是当前安装政策。

mirror_moon_engine-2.3.30.jar为63374409字节，SHA256 b317d7e3022e89323022d5f1edc53a723c8ab71642cdfee1c77c6d37c63061e8；211张原图、4433切片、340份原资料全部随该JAR交付。实际安装Forge且未启用任何外置包的完整背包/武学/目标回归通过，正式JAR1310条目与测试模组相应条目字节一致。构建前与重混淆后均检查嵌入内容；缺失或混版素材会拒绝构建。

2026-10-14（2.3.31）字体显示修正：继续内置1.5.0.9976的四份原TTF，原字节/SHA256保持一致，保留421种原FontScheme。仅改变Minecraft字体提供器的垂直基线补偿与栅格样本数，并将文字定位对齐物理像素；没有使用系统替代字体或重绘字形。本机输入归档为font-v18，来源与大小/SHA256固定于handoff/jx3/embedded-ui-reference.json；594份UI运行资源仍随单模组JAR自动加载。验证范围与实测记录见doc/JX3_UI_RUNTIME.md。

2026-10-14 / 2.3.32：180°金色面向使用已记录来源的90°四层原素材，按半径保持、角度扩展适配；未增加或执行原游戏代码，未宣称为客户端原180°红色PSS。地图滑块复用原TargetFaceSet的轨道/滑块贴图，新增透明度操作及可读底色属于Minecraft适配。原TTF及其他594份运行素材保持v18清单字节。
2026-10-15 / 2.3.36 NPC商店：从本机9976读取NewShop.ini、ItemBuySure.ini、SellBag.ini及实际引用的图集/原贴图，并固定五份商店Lua资料。总必需来源由395增加至424；原游戏没有启动，原Lua没有执行。ShopDataBase.SHOP_PAGE_SIZE原字面值20、NewShop小窗770×625及四列五行、ShopViewBase普通商店HorsePanel帧37/4/2均由静态源核对。ItemBuySure的背景底层、原数量输入位置/FontScheme与原确认/取消图均复用，没有重绘美术；Minecraft中的背景合成不宣称等价于原生琉璃模糊公式。

原商品、服务器售价/修理公式和所有购买资格尚未迁移；examples/shops/basic.json明确是服务器作者示例。历史视觉参考为剑网三官方攻略站2018-05-25[《藏剑PVP新手入门攻略》](https://jx3.xoyo.com/show-3815-114-1.html)内商店截图。历史截图四列十六项与9976的二十项版本有区别，不以旧截图覆盖当前原INI。v22输入归档SHA256 d9a78d26252e5576fee25764f4b73d1aa809a6fcba5cb4cee84ba68ca72541f6，222原图、4743切片、359份原资料，624份运行资源全部内置单模组JAR；原输入归档保持本机忽略，不拆分交付。


2026-10-15 / 2.3.37 商店筛选与步进：继续直接复用9976原Wnd_FilterMod、Image_BgFilter2、Btn_Selector、Text_FilterCondition、Wnd_Closed/Btn_colsed、Wnd_Num/Text_Num、Btn_Search及ItemBuySure步进按钮原图/原字体。没有新增、替换或重绘图片、字体，输入仍为已校验v22（SHA256 d9a78d26252e5576fee25764f4b73d1aa809a6fcba5cb4cee84ba68ca72541f6），624份资源全部内置单模组JAR。NormalShop/ShopDataBase/ItemBuySure的Lua5.1指令仅静态读取；首选标题分支的TEST语义另对照[Lua5.1官方lvm.c](https://www.lua.org/source/5.1/lvm.c.html)。来源路径/大小/SHA与适配范围见build/ui-port/shop-selectors-original-source-audit.json。筛选标签、购买步长和上限仍为服务器作者配置；不将其当作原物品表成员、限额公式或原经济已经恢复的证据。未运行原游戏或原Lua。

2026-10-15 / 2.3.38 普通商店完整筛选类型：继续复用同一9976原筛选背景、下拉、清除、计数、普通弹出菜单、ItemBuySure图集及原字体，没有新增艺术文件。NormalShop.UpdateSelector的十一类顺序，ShopDataBase.GenerateSelector的16个不同数值阈值、连续区间分组、跨条件选项刷新及选中范围保留分支，以及ItemBuySure.UpdateNumber的SetTextMinNum/SetTextMaxNum只作静态读取；原Lua未执行。Wnd_Num原容器宽20用于计数控件换行，不能用更宽的Text_Num子文字代替该宽度。原资源424份来源路径/大小/SHA256重新逐项核对；原包v22及624份内置迁移UI资源字节保持不变。完整静态证据为build/ui-port/shop-ranges-original-source-audit.json。筛选标签、等级/品级/评分和阅读/收集状态目前仍由作者配置，未宣称恢复原物品数据库、原本地化全表或技艺/阅读/家具游戏机制。

2026-10-15 / 2.3.39 普通商人入口与所需物品：沿用v22原NewShop、ItemBuySure、Text/Image_MoneyBuy、TipPanel和原TTF；新增所需物品数量/图标行按原16像素图标及NewShop FontScheme292、ItemBuySure FontScheme212绘制，复用原物品提示框。ShopViewBase.DrawItemMoneyBuy的dwTabType/dwIndex/nRequireAmount、GetItemAmount、FromIconID/Table_GetItemIconID和悬停处理仅静态读取，未执行原Lua。未增加、替换或重绘艺术资源，624份迁移UI资源继续内置单JAR。普通Minecraft物品图标仍为未完成的原素材映射项，不能将本轮所需物品显示称为原物品图标全集已替换。

本轮将未绑定自定义商店的村民/流浪商人的实际MerchantOffer作为交易后端；原生Minecraft报价、折扣、用途库存、实体NBT和商人生命周期由本机Forge47.4.10映射代码只读核对，未复制其代码到素材目录或提交反编译产物。它不是剑网三原商品/经济导入。三个原文件哈希、七个Minecraft来源类哈希、只读指令位置和边界见build/ui-port/merchant-entry-original-source-audit.json。原货币获取追踪、全部普通物品图标、完整原商店经济与渲染合成仍继续待迁移。

2026-10-15 / 2.3.40 普通物品原图标：从本机9976的Item.txt逐ID核对22条物品名称/IconID，再通过icon.txt与21份原UITex定位21张48×48原DDS。30个Minecraft物品显示别名（含矿石变种、书籍和原鱼肉图标对应的鳕鱼/鲑鱼）只在迁移UI绘制；背包、携带图标、快捷栏/拖动和交易共用源图，不改变物品ID、NBT、数量、耐久、附魔或世界/手持模型。未找到明确对应的物品继续使用现有图标，未声称原物品数据库或经济已经移植。

原图未重绘；DDS转PNG逐像素保留RGBA。两种GUI缩放各30张实际客户端图标截图与原PNG逐像素完全一致。完整22条来源、显示别名、表SHA256和图集帧记录在内置jx3_provenance.json的itemSpriteSources；34MiB原Item.txt仅记录本机源哈希/所选行，未整表打包。scripts/map_jx3_items.py在源名称/IconID改变时拒绝构建。严格必需来源增加至467份；v23归档为243原图、4764切片、380份原资料、666份内置运行资源，SHA256 a50b0c1f82d096bf439255d0178078709d28ca2ada496a766e4b62159157c7ce。未启动原游戏或执行原Lua；单JAR交付方式保持。来源核对见build/ui-port/item-icons-original-source-audit.json。

物品控件按各自原矩形缩放：实际背包格/携带物品保持20设计像素，快捷栏物品16，交易所需物品图标8（原16像素）。交易商品/数量窗口按原Box_Item矩形绘制，品质边框随控件缩放；不再因为当前屏幕继承背包类而额外放大25%。快捷栏在背包打开时也保持相同尺寸。验证夹具在背包开启时分别绘制16与8两种实际物品控件，记录GUI2/4原图像素比较；夹具代码不进入正式模组。

2026-10-16 / 2.3.50开发中的队伍控件：静态读取原9976的RaidPanel.lua、Teammate.lua和PopupMenu.lua，核对右键成员菜单的队长权限、五个分组名、退出队伍MessageBox及禁用字体161。新增只读提取UI/Script/Player.lua（57331字节，c79e1e79919b52946547bd102c41e43c8831354aba700a1272a950c38c5c5633）、UI/Config/Default/MessageBox.lua（15277字节，6de9e3c0fdfcc267c12b0e5ad21079b8f4dacd20aa068814acd034a4e7885ef1）、UI/Config/Default/MessageBox/MessageBox.ini（9863字节，744abda3239be9348b996603107647302fd407c81009b05c1235fea73170de1b）。全部23372份必需来源哈希一致；原游戏未启动，原Lua未执行。提取日志及静态依据保留于build/ui-port/party50-original-source-proof.json。

v37仅增加两份原确认框布局/脚本资料及清单中的队伍文字、菜单子项/分隔线引用，已有PNG与TTF文件字节均不变；原Btn_Option、PanelBg/PanelBg18、Button图集继续直接复用。归档110659736字节，SHA256 13234dafa2a8555d098168420b76c0b2e7a90e7c905dadb1cafb8fdb92fbfa10；仍作为构建输入直接合并单JAR。两选项纯文字确认框按原INI/静态尺寸逻辑适配；富文本链接、复选框、多弹窗堆叠、原玻璃合成和完整原生GUI引擎尚未迁移。服务器邀请1200刻时限、存档/计分板/权限规则是Minecraft后端适配，不能宣称恢复原引擎组队、分配/准备/助理/语音和完整社交规则。该阶段原生客户端验收仍在进行，暂不作为正式50成绩。

2026-10-16 / 2.3.50最终验收：上述v37全部34208项原UI运行资源与正式JAR、完整安装测试及五组实际TCP安装夹具逐字节匹配。所有23372份必需来源仍匹配；没有增加或改变PNG/TTF字节。原MessageBox的ImageType16区域已停止作为普通图片绘制，原玻璃合成仍未恢复；普通背景采用原56像素扩展/-28偏移。正式JAR SHA256 d9db2466c622b0f7f212b264cdb6b2a1d8daa05afb2254eb0c3f0ea5bd80c840；阶段证据party50-installed-runtime-identity.json，整体目标仍未完成。

2026-10-16 / 2.3.51开发：从当前9976的PopupMenuPanel/PopupMenuPanel.ini所指路径UI/Config/Default/PopupMenuPanel.lua读取61289字节，SHA256 864cbc9eca492bc4438f8bbd6d3612d7ab911047e4e4170c114c51753fb61e3e；历史公开文件只用于定位路径，没有导入旧版实现。静态核对InsertEquipOptMenu/InsertEquipDimondMenu/Box_InsertAddonMenu的使用、条件预览、两种石头精炼及仅有实际注册项时显示插件菜单的分支。原Lua未执行。

新读ExteriorView.lua/ini、CastingPanel.lua/ini、Other.tab及其四套图集/纹理/两份字符串表，按源GB18030字节长度与SHA读取标题、重置、立即购买等原文；ExteriorView和CastingPanel新增映射均无缺图。v38为111373591字节，SHA256 4f0a88fd52df4ffe90168472498f3b83186a00f48e6b6706a7c40656bb7f4dca，11417原图/16417切片/11568原布局资料，直接合并单模组JAR；v37中既有PNG/TTF字节不变。Other.tab只作为原始资料核对，尚未导入石头运行物品。23387份必需来源已逐项复核。详见build/ui-port/menu51-current-helper-proof.json、menu51-equipment-helpers.disassembly.txt、menu51-original-item-strings.json、menu51-v38-source-audit.json。

新增预览复用原ExteriorView面板/按钮/原文和字体，但显示角色仍为隔离的Minecraft适配模型；不是原剑网三人物或装备3D。未找全native GetRepresentSubByItemSub与精炼成功率/消耗/产物函数，不将六类装备适配条件、MC相机缩放和按钮旋转步长当作原引擎公式。原收藏/购买/NPC、完整原精炼与插件菜单工作流仍未完成，原ImageType16玻璃不作为普通贴图伪造。原游戏仍未启动，原Lua仍未运行。阶段原生验收进行中。

2026-10-16 / 2.3.51最终阶段验收：v38全部34221项原UI资源与正式JAR及实际安装夹具逐字节一致，23387份来源复核匹配；原PNG/TTF保持不变。正式单JAR SHA256 849fd1ca8aa69226931c079403104f15dffbdeb6ac32544eb320a9877f58c2cf。原ExteriorView仅恢复面板与交互子集，MC角色/物品模型不等同原3D；CastingPanel资料和原石头表已读，但完整原精炼系统尚未实现。证据menu51-installed-runtime-identity.json，整体目标仍未完成。

2026-10-17 / 2.3.52在研的栏位精炼：新增读取当前9976 RefinePanel.lua/ini、FEActivationPanel.lua/ini，以及其四套实际引用的UITex和TGA，解析出296+37个原图块，无缺失图集引用。67条原文来自同版String.lua、String.txt与string_CastingPanel.txt，原INI的TableType=1指向窗口本地文字表；仍保留一个未解析的旧占位文本“11111”，不将它当作正式文案。布局、字体方案、原图均未重绘，尚未接入玩家可操作的精炼窗口，也未更换已交付v38归档。

EquipBoxStrengthInfo.tab、EquipBoxEnchantInfo.tab、StrengthableAttrib.tab和GameWorldConstList.ini按原字节放在模组源码资源目录ui/refining内，随单JAR打包；sources.json记录原路径、大小和SHA256。当前原栏位品级上限43900，近身武器与重剑按RefinePanel共用进度，原左右戒指分开，箭囊不可精炼。成本、修为与成功率的移植依据为原9976 JX3ClientX64.exe静态反汇编及NewPlayerStrength.lua字节码；未启动原游戏、执行原Lua或加载原游戏逻辑DLL。固定点概率单位为1048576，INI浮点数保留原float精度再转double。早期笔记中DLL地址0x18021ec00曾被误记为成功率，本次已确认它是金钱成本；0x18021eec0为修为消耗，0x18021f1b0为成功率。调用链证实配置结构位于世界对象+0x2c8，避免混用字段偏移。

可复核的原表/二进制哈希、函数地址与新手优惠条件见handoff/jx3/refining-9976-reference.json。新手优惠需要原创建时间、栏位位标记、精炼等级和31036号增益资格，未对所有新角色直接套用。Jx3RefiningRules/Jx3RefiningMath目前仅是原数据与报价计算；真实五行石、服务器扣除/保存、属性提升和原窗口交互仍未连接，不能据此宣称完整强化已完成。

2026-10-17 / 2.3.52后续开发：Other.tab中106条Genre=10原物品、ID=0默认行及Item.txt中61条对应显示行按完整原字节行导入ui/refining；stones.json固定全文件和选取结果的SHA256。原SO3ItemHouseX64.dll的LoadOther静态调用表明ID=0用于后续行的空字段默认值，CanStackItem以MaxDurability限制此类消耗品的数量。现代24423/24442等原物品上限2000，旧6337上限200，不套用Minecraft的64上限。原描述大小写不一致的Text标签由现有原文解析器接收，没有重写说明文字。

53套原UITex和53张48×48 DDS经UiID→Item.txt IconID→icon.txt映射，106份新增来源均固定大小与SHA256；23509份必需文件复核无缺失或变化。原图只转换容器编码，未重绘；v39开发归档112225346字节、SHA256 1f3e982753919573349225eb454074dcf6a298a97b7d489507ee6e39006780d6，11473张图/16803个切片/11630份原布局资料。已交付v38中的所有PNG/TTF字节保持一致。v39是单JAR构建输入，不要求独立安装资源包，尚不构成完整精炼或完整UI交付。读取资源的专用VM已停止，原游戏和原Lua仍未运行。

同日原属性/分数接线：SO3ItemHouseX64.dll的LuaGetMagicAttribByStrengthLevel实际调用0x1800235b0，系数表位于0x180040550，原值为0/.005/.013/.024/.038/.055/.075/.098/.124；逐参数使用signed trunc(value*coefficient+0.5)+value。它与0x180020700的旧AttribStrength算法不同，后者未用于当前装备属性派生。原CalculateStrengthScore位于0x180001540，使用未提前舍入的subtype×quality×itemLevel及(.003×level+.007)×level×.5。静态函数和表地址、文本来源、调用链均记录于handoff/jx3/refining-9976-reference.json；没有执行原逻辑DLL或Lua。

原RefinePanel.lua的CanExpandRefine闭包在主块PC274捕获寄存器28/9/11/10，后3个值为6/5/8，用于128材料扩展条件。属性追加文案取原STR_ADD_VALUE2“(+<D0>)”，字体取原FontScheme192；普通属性差值取attribute.txt中atInvalid行的StrengthValue，威胁系数使用自己的次参数百分比表达式。v40开发归档112225460字节，SHA256 6d53729fda3deb2e6515bbdf1ebd65caa4ae64780e2384ee094e41762567753e；图像/切片/原布局数量与v39相同，新增1条原文和1个属性字体引用，11480份既有PNG/TTF逐字节不变。仍合并单JAR，尚非完整52或完整UI交付。


2026-10-17精炼交互原文补充：原UI/String/String.lua嵌套SURE_STRING2静态常量（含成功率/失败率/成功消耗/材料销毁说明），以及UI/Scheme/Case/string_CharacterPanel.txt中STR_STRENGTHEN_1已按原字节来源校验。没有执行Lua。开发输入v41-refining-actions-staging-final新增2条原文，总计70条精炼相关原文、140条原文索引；11480份既有PNG/TTF字节与v40完全一致。归档112227997字节，SHA256 de514ff5d979ac5ce03e837455031d38295a2efdf73d72d805dedbb610e78a64，保留11473张图、16803切片和11630份原布局。资源只作为单模组构建输入，未要求用户安装外置包。

[MISC] NewPlayerStamina=3000来自已校验GameWorldConstList.ini；“缺少标记时一次补初值”是本项目迁移策略。成功才扣精力/修为及成功失败均毁材料由SURE_STRING2直接支持，失败手续费时机尚未证实，当前每次受理收取属于适配边界。具体依据与未完成项见handoff/jx3/refining-9976-reference.json。


2026-10-17精炼图片切分：只读检查9976原KGUIX64.dll（7056304字节，SHA256226c347df8cd49db7b3e5a76ed5233257e9c0eb9ad0a09643328207cdc4b86d4）。KItemImage的+0x410为图片类型；0x18011842c分派10/11/12至0x1801187e0/0x180119190/0x1801195d0。原0x1805e6188为float3.0，图块按源矩形三等分，目标边角为min(目标尺寸/3，源尺寸×全局倍率/3)，保留浮点切分。对应代码、地址与说明已记入refining-9976-reference.json，没有执行DLL。当前先用于RefinePanel图块和扩展材料输入底图，原PNG/TTF字节及v41内置归档不变；原ImageType16玻璃、继承透明度和其他窗口仍未全部接入。

扩展材料使用原Wnd_Special_Level、Edit_StoneN及Btn_Reduce/Increase/Delete布局和状态图；原Lua的ChangeRefineDiamond/AddRefineDiamond/ReduceRefineDiamond/DeleteRefineDiamond只作静态依据。实际数量草稿按同种原物品/NBT合并显示，服务器仍按真实来源地址逐项校验和消耗。Java布局适配将替代材料视口锚到原Handle_BarExpend区域，保留原56像素添加区与54像素行，避免窗口层级重复位移；完整原Wnd/Handle排版引擎仍待实现。

历史实画参考：https://jx3.17173.com/content/02252024/162642603.shtml ，浏览器实际查看QPbfsNbrxnbkBic与ITTibqbrxnbkBik原截图，只用于PC角色/精炼/升级信息三栏结构和间距参照。其2024旧版美术不代表9976新皮肤，未从网页下载或嵌入这些图片，当前美术继续取本机9976原客户端。
# 原菜单素材补充

v50按1.5.0.9976原PopupMenuPanel.ini补入7个图块引用，全部复用此前已内置的原图集。Image_Icon来自Minimap.UITex Frame2（18×18）；Image_Check／Image_MCheck均按原Button4.UITex Frame0。原图、字体、布局和动画字节保持，未执行原游戏或Lua。Image_Select所需Yirong15.UITex缺失，未使用替代图。来源与验证边界见[JX3_POPUP_CHECK_SOURCE_UI.md](JX3_POPUP_CHECK_SOURCE_UI.md)和`handoff/jx3/popup-check-source-9976-reference.json`。
## 背包原文字布局补充

按1.5.0.9976原BigBagPanel.ini和只读Lua字节码的UpdateSize，将标题／分组／通宝文字恢复原对齐及窗口尺寸偏移。货币区只测量该原声明中三个固定子项，未声称通用AutoSize和GetMoneyText完整实现。本轮未改图片、字体或布局文件字节；资源继续内置v50单JAR。来源与边界见[JX3_BACKPACK_TYPOGRAPHY_UI.md](JX3_BACKPACK_TYPOGRAPHY_UI.md)和`handoff/jx3/backpack-typography-9976-reference.json`。
## 原数量与书籍文字补充

按1.5.0.9976原GetNumberPanel、ItemBuySure、RefinePanel和CraftReaderPanel声明保留字体／长度／文字框，静态读取GetNumberPanel.lua四方向键分支。没有执行原Lua或原游戏，没有改动原图、字体、布局和动画文件字节。完整原文字流排版和WndEdit默认值仍待核对。来源与边界见[JX3_NUMERIC_READER_TYPOGRAPHY_UI.md](JX3_NUMERIC_READER_TYPOGRAPHY_UI.md)和`handoff/jx3/numeric-reader-typography-9976-reference.json`。

原姓名字距：9976 客户端的 `data/public/caption.ini`、`caption_ui.ini`、`captionTextureSlot.ini` 按原字节保留于内置 v58 资源，SHA-256 与路径见 `build/ui-port/ui52-caption-span-pack.json`。复用既有 UISetting 原滑块与字体，无新增或重绘美术。原文本间距原生路径与实现边界见 `doc/JX3_CAPTION_SPAN_UI.md`。

Original martial cultivation footer: NewSkillPanel.ini/Lua and String.txt from client9976; unchanged MapMark.UITex frames123/125 and original FontScheme18. Source hashes and native percentage geometry are recorded in build/ui-port/ui52-martial-footer-source.json; embeddedv60 adds original STR_SKILL_XIUWEI/STR_XIUWEISHUOMING and source provenance without adding artwork. See doc/JX3_MARTIAL_CULTIVATION_UI.md.

原武学助手配置：1.5.0.9976 的 MobileSkillGrandPanel.ini／Lua、String_MobileSkillTip.txt 和 String.txt；原布局 1017×195、13 个 46×46 格子，79 个图块别名全部复用既有原图集，未重绘素材或修改原字体。原 Lua 只静态读取，未执行原游戏／Lua。内置 v61 增加来源文件与清单，旧图片／字体／布局字节不变。来源哈希与边界见 `build/ui-port/ui52-assistant-config-source.json` 和 `handoff/jx3/skill-assistant-9976-reference.json`；自动释放与完整原 Hand 尚未实现。

原武学助手开关与动画补充：9976 MainBarPanel.ini／Lua 和 NewSkills5.UITex 第 6 组，11 帧、每帧 50ms；别名复用已内置的原 PNG，未重绘或改变原图、字体、布局字节。MobileSkillGrandPanel.ini 的 Image_None／Image_HighLight 按原隐藏标记处理，去除误画的红色占位层。历史参考 https://jx3.17173.com/content/09172025/124451403.shtml 在浏览器查看原图 QbKWKsbtfAopjmt，仅辅助发现差异，未下载／内置，不能作为9976桌面版的精确像素标准。原游戏／Lua均未运行。详见 JX3_SKILL_ASSISTANT_UI.md 及 handoff/jx3/skill-assistant-playback-9976-reference.json。

2026-10-19 客户界面反馈：聊天搜索采用现有 9976 `UI/Image/UItimate/UICommon/ChatPanel.UITex` 的 0–3 号放大镜帧，对照客户实机截图修正原导入的 4–6 号标签背景引用。由 `scripts/fix_jx3_chat_search_art.py` 生成 v73 内置构建归档；全部纹理像素与 v72 相同。角色底图遵循 `AutoSize=1` 的原图尺寸。头像入口使用原 `Player.ini/Btn_RoleChange` 的四态图片，接入已实现的队伍菜单。原版物品目录复用原背包与弹出面板素材，物品图标由 Minecraft 提供。

2026-10-19 小队面板：复用 v73 已内置的 `Teammate.ini`（SHA256 cddd4e943f562a7b1aa7576cb4cf0dca756fc34c62e49f96fa7087c0a7b429af）及 `party/*` 原图帧，未修改或生成贴图。行为对照原 `Teammate.lua`（7fc8d95a343aadd04e5155d2ede82fc2fd0b7da472a60376a244507fbc064715）和 `PopupMenuPanel.lua`（864cbc9eca492bc4438f8bbd6d3612d7ab911047e4e4170c114c51753fb61e3e）。小头像缺项使用 `Image_School_Icon` 原位置与实际门派图标，未知职业／离线用原通用“侠”标志，未宣称完整移植自定义小头像。原资源目录未找到显示方式菜单的中文字符串，菜单文字使用明确的中文回退，不标为原字符串。所有素材仍在单个模组JAR内。

2026-10-19 普通充能：复用9976 `UI/Image/Common/Box.UITex` 第2帧背景（0,259,52,52）和第15帧红框（54,259,52,52），对应原 `UI/Script/config.lua` 的 `CongNeng_GetBg` / `CongNeng_GetPerImage`。config.lua SHA256 `307cd71292f6fe46b6689daea327ca166f45a14c8276121258fd9b302db79f6b`。原Box.lua与KGUIX64.dll仅静态读取，未运行原游戏或Lua。v74复用既有776×600原图集，所有旧纹理/字体/布局字节保持，只扩展索引和原始来源文件；资源继续合并单JAR。来源、地址、归档哈希与未完成边界见 `handoff/jx3/charge-9976-reference.json`。

### 2026-10-19 玩家／目标伤害吸收盾

复用内置客户端 1.5.0.9976 的 `UI/Image/UItimate/UICommon/Player.UITex` 第 13、16 帧，原 Player.ini／Target12.ini 位置、尺寸、透明度及 Player.UpdateHFData／Target.UpdateLM 比例规则。没有新增或改绘图像；来源摘要见 `handoff/jx3/damage-shield-9976-reference.json`，实现与验证见 `doc/JX3_DAMAGE_SHIELD_UI.md`。


## 2026-10-19 增益／负面状态栏

使用已下载剑网三客户端 1.5.0.9976 的 BuffList、DeBuffList、TargetBuff、TargetDeBuff 原布局，BuffMgr／buff／time_lib 原脚本作为静态参照，以及 UI/Image/Common/Box.UITex 第125帧标记；版权仍归原权利方。未执行原代码、未重绘或修改原图片和字体。九份新增原配置／脚本和图集别名随模组内置，来源摘要见 handoff/jx3/buffs-9976-reference.json，资源扩展见 scripts/extend_jx3_buff_pack.py。官网2018年天策攻略的两张实机图仅用于核对状态栏分行与时间位置，不作为当前客户端逐像素标准；参见 doc/JX3_BUFF_UI.md。

### 状态栏原设置页（2026-10-19）

使用已下载客户端 1.5.0.9976 的 UISetting.ini 状态栏区域、UISetting_BuffList.lua 字面配置及 String.txt / string_UISetting.txt 中文原文。原图片、字体与已有布局字节保持，仅增加 126 个控件别名、一份原脚本与两份来源/设置数据；来源抽取脚本为 scripts/embed_jx3_buff_settings.py。版权仍属原权利方，资源继续全部内置。原脚本仅静态读取，未运行。目标减益精简参照 TargetDeBuff.lua 25—31 行，显示范围与尚未完成项见 doc/JX3_BUFF_SETTINGS_UI.md。
# 秘籍 UI 追加来源（2026-10-19）

`RecipeOpenSure.ini` / `RecipeOpenSure.lua`、`NewSkillPanel.ini` / `NewSkillPanel.lua`、`UI/String/String.lua` 与原 UICommon 图集来自本机下载的剑网三 1.5.0.9976 客户端。新书页图标由 `UI/Scheme/Case/icon.txt` 的 ID 245 定位到 `UI/Image/Icon/System/BookAndLetter/recipebook04.UITex` / `.dds`；未生成替代美术。书页 DDS SHA-256：`58e36906be77f38948bb05772642a1196b5c63004b44c873a3ffa2e92f5d9cdd`。RecipeOpenSure.ini SHA-256：`c44af2ef4c196ec43dbdf1a8c09ecb5058be4f976c10e5c8bef603afa4089b33`。

通过既有只读容器和客户端签名文件 API 读取，原 Lua 仅静态分析。旧版真实运行图对照：[官方秘籍界面](https://jx3.xoyo.com/assets/page/zl/assets/images/inside-new/wxmj/pic3.png)，来自[官方资料站](https://jx3.xoyo.com/zl/new-wxmj.html)；已在浏览器查看，当前控件以下载的 9976 配置为准。新原资源与来源记录使用 `scripts/embed_jx3_recipes.py` 内置单个模组 JAR。原创的接入示例不声称采用剑网三原招式数值。相关权利仍归原权利人。

## 2026-10-19 背包秘籍物品

`recipe_book` 物品模型和背包图标复用上一批原客户端图标 245 / recipebook04.dds。没有生成或修改原图像；物品模型直接引用已有 48×48 转换纹理 `textures/gui/jx3/fdd118ecfbffb45b0962462186b0fbbbbbed711e8fe635cdc009ddbf455b4e24.png`，资源继续内置模组。阅读行为参照[官方秘籍指南](https://jx3.xoyo.com/zl/new-wxmj.html)，100 tick 为本项目适配值，不作为原版数值宣称。

## 2026-10-19 团队就位确认

复用已内置的 `RaidPanelItem.ini`、`RaidTotal.UITex` 图集与 MessageBox；原状态图为“准备中”，未生成替代素材。新增七条菜单／就位提示文字取自本机剑网三 1.5.0.9976 `UI/String/String.lua`（SHA-256 `b3eef69fe9f06d07f1e1acbf68c9ea452f1534dc0114c40672f2a905791da1e8`），同时复用原确定／取消文字。状态逻辑静态参照 `RaidPanel.lua`，字节码绑定与来源记录见 `handoff/jx3/party-ready-source.json`。v78 仅更新内置元数据中的文字，原图和字体保持，交付仍为单个模组 JAR。

### 团队身份与权限任免（2.3.65，2026-10-19）

原 `UI/Config/Default/PopupMenuPanel.lua` 的 `InsertTeammateLeaderMenu`（1473–1577）提供队长移交／收回、持有人继续移交的菜单依据。`RaidPanel.lua`（2263–2366）和 `Teammate.lua`（707–864）的 `UpdateMemberLFData` 分别按 `LEADER`、`DISTRIBUTE`、`MARK` 比对成员 ID，控制 `Image_Flag`、`Image_Boss`、`Image_Mark`。原图与 INI 已内置，本批直接复用，不重绘身份图标。

从原 `UI/String/String.lua` 静态提取“移交分配权限”“收回分配权限”“移交标记权限”“收回标记权限”四条文字。内置 v79 包仅增加这四条 `originalTexts`，其他贴图与字体保持。原文件哈希、菜单与渲染范围记录于 `handoff/jx3/party-authority-source.json`；原 Lua 未执行，原游戏未启动。Minecraft 服务器保存、退出回退与过期请求检查为独立适配；本批不声称完成原战利品分配或目标标记玩法。

### 团队目标标记（2.3.66，2026-10-19）

原 9976 `ui/Script/enum_ui.lua` SHA-256 `a89ab78ffa10b7c3ddf59e1acf2e658f6c52d56b7233d8c418fe84c5e22c746f` 中的十个图案编号，通过原字节码 92–105 的连续字面量初始化读取，未执行 Lua。原 `ui/Image/button/FrendNPartyButton.UITex`（`e531bf3e7deafe93c3e9831f4ccd113dde4a91295c04d966a8b7a71b1b5ad751`）与同名 Tga（`ebb61d90fcd51f4a2fe342c433e97a834d21c538e09300860c2340dc8bf3df9c`）从已下载客户端经独立资源读取器取得，未启动游戏。36×36 原切片使用帧 66、67、73、74、75、76、77、78、81、82，转换后透明度和像素保持。

菜单使用原 `STR_MARK_TARGET`／`STR_MARK_TARGET_NONE` 及 `PopupMenu.lua` 的 `ICON_CENTER`。目标、自身、团队与小队框复用各自原 `Image_NPCMark`，标记图片不重绘。完整读取报告与映射见 `handoff/jx3/party-mark-source.json`。头顶为原图标的 Minecraft 挂接，原 7–16 号头顶粒子特效尚未迁移；不将此适配标为原粒子特效已还原。

## 2026-10-19：原 WorldMark 世界／集结标记面板

来源：用户已下载的剑网三 1.5.0.9976 客户端。新增 `ui/Config/Default/WorldMark.ini`（SHA-256 `a6101c095dc4f3826072fa8d7a396ffedbf04eb652f4126cf78e6cfae131e85e`）、同名 Lua（`51e815798a316143c0be99b039406f8c91195e5313fdd537c116b398b3ef74a9`）、Ultimate RaidTotal 图集。73 个原切图引用、源文件校验值、原字串和前版包记录位于 `handoff/jx3/world-mark-source.json`；静态技能表解析器为 `scripts/map_jx3_world_marks.py`。新 v81 包只在构建时内嵌，不要求安装独立资源包。游戏及原 Lua 均未运行。

两页窗口和地图／场景显示使用原 UI 图标。当前场景图标为 Minecraft 挂点适配，不宣称原粒子／光柱特效已完成；原秘境限制仍待场景系统接入。相关行为见 `doc/JX3_WORLD_MARKS.md`。

## 2026-10-19：MiddleMapFlagEditor 与专用地图旗帜

原配置、Lua 和图集来自已下载的剑网三 1.5.0.9976。`MiddleMapFlagEditor.ini` SHA-256 `e2a9bce730c6ffdb6e13e93ebcb6e5ff146408dbf564b431c405c869bf671cea`，Lua SHA-256 `74519ccb171368391c7e3ad80b3f8d125e745d21ea4c52c1e637ec3505366de9`。新增 160 个原切图引用，包括原页签、名称输入背景、常驻/临时标记、Coinshop/yirong2 删除控件；字体和原有 PNG 字节不变。团队编辑选择为旧 RaidTotal 帧 114，地图显示为帧 115（MiddleMap.lua 静态图标表），未把 WorldMark 的“集”按钮当作地图旗帜。

原配置及 Lua 保留原字节并内嵌 v82 资源；详细映射和前包记录见 `handoff/jx3/map-flag-source.json`。读取器使用已下载客户端文件 API，未运行游戏或原 Lua。原场景粒子与导航功能仍待后续迁移；本批不生成替代美术。相关权利归原权利人。

## 2026-10-19：TrackingTip / Navigator 地图追踪（2.3.69）

使用已下载的 1.5.0.9976 原 `TrackingTip.ini/.lua`、`Navigator.ini/.lua`、`TrackingTip_Ani.ini`、`string_NewWorldMap.txt` 和 `Navigator.UITex/.Tga`。12 个新增原切图引用及 8 个新增资源路径进入 v83 内嵌包；已有字体及 PNG 字节不改。原帧、来源文件哈希、文字和前包记录位于 `handoff/jx3/map-guide-source.json`。未运行剑网三或原 Lua，未生成替代美术。

原 PSS 出现/完成/拖尾及补间动画尚未接入；地图重叠列表的专用背景帧仍待迁移，不将通用原菜单称作该列表的完全还原。功能和边界见 `doc/JX3_MAP_GUIDE.md`。

## 2026-10-20：TrackingTip 补间与附近旗帜列表（2.3.70）

使用同一客户端的原 `TrackingTip_Ani.ini`，以及 `UI/Image/Minimap/Minimap4.UITex/.Tga` 第 28/27 帧。PNG 仅作保持 RGBA 像素的格式转换。两份新增资源随 v84 直接内嵌模组；原有 PNG、字体字节不变。哈希、切图和前包记录见 `handoff/jx3/guide-motion-source.json`，当前读取到的 PopupMenuPanel 布局缺少脚本中的 ItemBg 节点，适配矩形约定见 `doc/JX3_GUIDE_MOTION.md`。

另读取 8 个原 PSS 和 PSEF 数据、两份材质定义，并经 CRC/MD5 校验读取 18 份官方 CDN 原贴图片段，作为后续特效开发依据，未宣称已完成这些粒子或材质渲染。记录见 `handoff/jx3/guide-effects-source-audit.json`。未运行剑网三或原 Lua；原美术权利归原权利人。

## 2026-10-20：原快捷栏锚点、行端切片与背景开关（2.3.71）

使用已下载 1.5.0.9976 的 ActionBar.lua、MainBarPanel.lua/.ini 和 UISetting.ini，按原动态布局恢复行端宽度、列推进及父子锚点。Minimap.UITex 第145/143帧作为行首/尾，Button4.UITex 中原四个背景复选框的五态，共22个切图别名进入 v85。全部复用已内嵌的原图和配置；原有图片、字体、源文件字节不变。原 Box.xml 未声明无条件的 Normal/Empty 边框，因此取消此前额外边框。

来源、哈希和映射见 `handoff/jx3/action-layout-source.json`；适配范围见 `doc/JX3_ACTION_LAYOUT.md`。Lua 只静态读取，未执行原脚本或运行原游戏，未生成替代美术。资源继续随单个模组 JAR 交付，原美术权利归原权利人。

## 2026-10-20：自定义快捷栏行数／格子数原控件（2.3.72）

依据已下载 1.5.0.9976 的 ActionBar.lua、UISetting_ActionBar.lua 和 UISetting.ini，使用原 Size/Line 排列关系及 A3/A4 容器运行顺序。Common 第1帧滑轨、Button 第83–86帧滑块状态共24个别名进入v86；图集图片沿用包内原字节，新增内嵌原 UISetting_ActionBar.lua 以保留来源。

哈希与映射见 `handoff/jx3/action-grid-source.json`，说明见 `doc/JX3_ACTION_GRID.md`。原中文字符串表中对应键尚未恢复，“行数”“格子数量”为适配层译名。未生成替代美术，未执行原 Lua 或运行原游戏；资源随单个模组 JAR 交付，原美术权利归原权利人。

## 2026-10-20：主快捷栏顶部原布局（2.3.73）

使用已下载1.5.0.9976的MainBarPanel.lua/.ini、ActionBar.lua、ActionBarBind.lua及MainBarPanel.UITex。按原TOP分支翻转既有装饰UV、调整控件父链位置和收起按钮状态；原半像素切片不再分别取整。未增加替代图片，v86归档全部既有图集、字体、配置字节保持，资源继续内置单JAR。源码哈希与原坐标见 `handoff/jx3/action-dock-source.json`。Lua仅静态读取，未运行原游戏；原美术权利归原权利人。原外部GetFrameAnchorEdge函数的精确阈值未恢复，适配判断已在说明中单列。

## 2026-10-20：原制造窗口与秘籍图集（2.3.74）

使用已下载1.5.0.9976的CraftPanel、CraftManagePanelnew原INI/Lua与UICommon原图集，加入原制造窗口控件、图框及原配置默认pengren背景。UI/Scheme业务在Minecraft侧适配为工作台配方，职业背景分派仍待完成。新资源来自客户端本地包及按目录记录校验的官方CDN范围读取；Lua仅静态反编译，未启动原游戏。原字节、逻辑TGA到DDS对应及哈希见 `handoff/jx3/crafting-source.json`，v87构建见 `scripts/embed_jx3_crafting.py`。另将包内既存recipe_icon/245补入blocks图集，不替换原图，不改已有11262项图集登记。资源仍随单个模组JAR交付，原美术权利归原权利人。


### 2026-10-20 制造页签／材料文字（2.3.75）

继续使用 1.5.0.9976 的 `CraftManagePanelnew.ini/Lua` 和 v87 内置贴图，未增加或重绘素材。原 `CheckBox_CraftTitleMod`、`Scroll_List`、`Btn_List` 与材料文字规则来自既有原文件；`build/ui-port/craft-manage-decompiled.lua` 中 `InitCraftList`、`UpdateRecipeList`、`UpdateRequireItems` 为静态反编译依据。页签内容映射 Minecraft 配方分类，默认原烹饪背景暂未按职业分派，不宣称完整生活技艺迁移。没有执行原 Lua。

### 2.3.76 制造职业原图

新增从 1.5.0.9976 快照原表 craft.txt 映射的缝纫（fengren）、铸造（zhuzao）、医术（yishu）、梓匠（gongjiang）原 DDS，烹饪 pengren 复用已导入图片。四张缺失本地数据的原图经原流式记录定位官方 CDN，验证记录 CRC、容器 CRC、内容版本与 MD5；不运行剑网三及其 Lua。原表字节和五幅转换图内置模组。详见 `handoff/jx3/craft-professions-source.json`、`build/ui-port/craft-profession-art-stream-verified.json`。未新增生成或仿绘素材。

### 2.3.77 原制造分组

新增原 `UI/Scheme/Case/CraftBelongName.txt`，原字节内置JAR；分组悬停和展开帧复用已内置 Button2／Button 原图，分别取22、63、68帧。帧依据来自静态读取的 `CraftManagePanelnew.UpdateParentStatus`，未执行原Lua、未绘制替代素材。原表校验及配置依据见 `handoff/jx3/craft-groups-source.json`。

2026-10-20：生活技艺总览使用已下载1.5.0.9976的 CraftPanel.ini/Lua、craft.txt、NewCraft1/2/3/5 与 HorsePanel3 原图集。缺失的 NewCraft2/newCraft5 DDS 按官方 CDN 原流式目录记录读取并校验头CRC、记录CRC、内容MD5；共11张涉及图集转换RGBA逐像素一致。没有运行剑网三或执行原Lua。来源及官网实机参考见 `handoff/jx3/life-craft-source.json`。

2.3.79 生活技艺快捷图标：读取客户端9976 `CraftPanel.lua`、`ActionBar.lua`、`craft.txt.IconID`、`icon.txt`，由4份 `SHJN_07_14_{79,85,87,89}.UITex` 定位原DDS。4张内置PNG均与原DDS解码RGBA逐像素一致；不替换总览插画。原文件及读取／转换回执见 `handoff/jx3/life-shortcuts-source.json`。没有启动剑网三或执行其Lua。

## 2026-10-20 目标面向十种原样式（v92）

追加原 `selection_enhance.txt` 指向的实心135°/180°及五种空心PSS、9份DDS。来源为已下载1.5.0.9976客户端与其官方CDN索引区间；原文件哈希、版本、CRC/MD5回执见 `handoff/jx3/facing-variants-source-audit.json`。PNG保留解压后的RGBA像素；原PSS按原字节内置。空心30°/90°忽略原编辑数据中禁用的旧层。`scripts/embed_jx3_facing_variants.py` 保留既有资源并生成v92素材；游戏不执行原Lua。完整原FX公式和外层动画调度未声称完成，参见 `doc/JX3_TARGET_FACING.md`。

### CraftIntroduce 原技艺介绍（2.3.81）

来源：本机已下载剑网3 1.5.0.9976客户端的 `UI/Config/Default/CraftIntroduce.ini/.lua`、`UI/Scheme/Case/CraftIntroduce.txt`、`craft.txt`、`string_TeachingPanel.txt` 及关联CraftIntroduce/UICommon原UITex/TGA/DDS。缺少的十二张插画通过客户端版本索引定位官方xoyocdn流记录，以有界HTTP206读取并核验CRC、MD5与版本，不运行客户端/Lua。`scripts/embed_jx3_craft_intro.py`保留原布局字节并无损转换像素，全部位于模组内部；没有生成替代美术。来源、像素与300→250同名坐骑标签关联记录见 `handoff/jx3/craft-intro-source-audit.json`。官方生活技艺指南 https://jx3.xoyo.com/zl/new-shjy.html 用于核对功能背景，当前排版和内容以9976原文件为准；官方历史等级和当前表格差异不作为Minecraft机制实现。
