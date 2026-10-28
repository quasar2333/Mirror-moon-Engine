# 命令候选与原弹出菜单素材

本轮通用菜单保留完整条目及动作，按原高度限制和10像素步长裁剪；分隔线按17原像素累计，子菜单独立滚动，聊天长联系人取消截断重建，各菜单接入按下／拖动／松开／滚轮。491项JUnit、31项来源与四组客户端64张截图对应操作检查通过。其余原菜单素材／状态、Handle／WndScroll、字体布局、主要UI及完整验收仍未完成。资源内置v49，3D搁置，52未发送。详见[JX3_SHARED_POPUP_SCROLL_UI.md](JX3_SHARED_POPUP_SCROLL_UI.md)。

本轮按原WndScroll的10原像素步长、ceil范围和8步翻页替换命令候选的整行近似，文字／高亮／命中共用半行裁剪，保留原生选词后端。485项JUnit、30项来源和nativeChat的29张截图对应操作检查通过。其余原滚动窗口、字体布局、主要UI及全套验收仍未完成。393份原有服务器／网络／数据class和34493份内置资源未改。3D搁置，52未发送。详见[JX3_PIXEL_SCROLL_UI.md](JX3_PIXEL_SCROLL_UI.md)。

后续已核实原菜单滑块无贴图，并接入透明拖动／翻页区域；连续PixelScroll与其余原窗口仍待继续。当前构建及验证见[JX3_MENU_SCROLL_UI.md](JX3_MENU_SCROLL_UI.md)。

开发版本2.3.52，整体UI仍未完成，尚未发送；角色、装备3D迁移继续搁置。

现有命令后端的候选、用法和错误提示改用原PopupMenuPanel的背景、高亮、字体和行高。来源为UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini及UI/Script/PopupMenu.lua：原行高24像素，运行时文字模板为font18、valign1；背景使用SystemButton_1第33帧、ImageType10，高亮使用TextShadow第8帧。

首轮功能检查通过，但截图发现背景被整帧拉伸，超长候选使边框变粗、文字落在边框外。已改用现有的原ImageType10切分绘制，源图三等分、目标边缘不随大面板无限放大；共用Jx3PopupMenu也同步修复。首轮证据及不接受的视觉结论保存在build/ui-port/chat52-popup-native-evidence/visual-review.json。修复后另有独立证据目录，没有覆盖首轮图片和实测包。

候选内容、排序、替换范围、键盘选择、Tab及旁白保留真实命令解析器状态。界面重新计算原菜单的内边距、边缘翻转、长文本裁剪和可见行；鼠标点击、悬停及滚轮使用与绘制一致的坐标，不再让原生候选滚轮直接读取错误的屏幕空间。长候选完整内容和服务器说明通过现有TipPanel接口显示。用法与错误文本保留后端内容及样式，显示在同类原菜单背景内。

本轮471项JUnit、20项来源检查及四组客户端操作检查通过，共48张截图：聊天20、个人仓库8、箱子6、商店14。聊天检查包含真实集成服务器的30项带说明候选、首行超长文字及完整内容提示、候选滚动和鼠标填入、原命令参数点击、原键盘上下选择／Tab、搜索焦点清理、0.75／1.25聊天缩放及GUI4坐标。用法和错误分开捕获，修复后的长面板边框已复查。测试命令只注册于受保护的一次性验证世界，生产JAR不包含验证驱动。

证据位于build/ui-port/chat52-popup-repaired-native-evidence/receipt.json及visual-review.json，字节核对见build/ui-port/ui52-command-popup-byte-audit.json。正式class与实测包逐字节一致；393份服务器、网络、数据class与55项Forge检查构建一致；34493个内置资源文件、原图和字体与v49保持一致。协议38保持，配置、模组、选项已逐字节恢复，没有验证客户端进程残留。

原菜单还有Type1、宽2、自动隐藏／自适应滑块的ScrollBar_Item，本轮只接通滚轮，尚未迁移该滑块及原运行时尺寸更新。普通TipPanel背景后续已接入原ImageType切分，见[JX3_TOOLTIP_BORDER_UI.md](JX3_TOOLTIP_BORDER_UI.md)。原完整聊天频道颜色、时间头、物品链接、持久私聊与社交，以及其余主要UI、完整视觉、操作系统输入／输入法和当前外部TCP验收仍未完成，不能把本轮称为完整迁移。
