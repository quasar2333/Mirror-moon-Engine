# 普通提示框切分与武学边界

后续已核实原菜单滑块无贴图，并接入透明拖动／翻页区域；连续PixelScroll与其余原窗口仍待继续。当前构建及验证见[JX3_MENU_SCROLL_UI.md](JX3_MENU_SCROLL_UI.md)。

开发版本2.3.52，整体UI未完成，尚未发送；角色、装备3D迁移继续搁置。

普通提示框改为按原TipPanel.ini的Image_Bg绘制：PanelBg第7帧、ImageType10、Alpha212，使用已有原三等分切分规则和半尺寸画布。透明度由切片顶点应用一次，文字保持原来的独立绘制。宽提示和长提示不再把整张底图连同边框一起拉伸。

第一次客户端回归在武学窗口尺寸检查中失败。原NewSkillPanel标题33像素、正文从33开始且高591像素，总高度624；过去分别取整得到17加296，最终多出一个设计像素。新增Rect.scaled按左右／上下边界取整后相减，武学窗口和其模板控件使用同一规则，标题、正文闭合至312设计像素。原检查保持，另有相邻奇数矩形、较小画布／负起点和无效倍率回归。首轮失败日志、实测包与12张新截图保存在build/ui-port/tip52-border-native-evidence。

修复后构建、474项JUnit、26项来源检查通过。两组客户端正常退出，共39张截图：完整提示／留驻链19张，聊天20张。提示链包含真实银行／物品事务基线、物品短提示、延后控件提示、真实图片组件、现有技能说明、GUI2／4与实际窗口调整、90段长说明滚动到末尾、双Shift留驻与释放、遮挡控件点击、跨聊天窗口保留草稿、失焦／隐藏HUD清理及世界技能栏提示。聊天再次检查长候选完整说明及现有补全／发送／历史交互。测试使用受控回调，不代表物理键盘和输入法已验收。

最终证据为build/ui-port/tip52-border-geometry-native-evidence/receipt.json、visual-review.json和build/ui-port/ui52-tip-border-byte-audit.json。该目录nativeTipStay/pixel-ui-native-metrics.json记录GUI2、GUI4和窗口变化后的实际像素尺寸与原字体尺寸。正式class与实测包逐字节相同，393份服务器、网络、数据class与55项Forge构建保持一致，34493个内置原资源与v49保持一致，协议38保持。配置、模组和选项逐字节恢复，验证客户端已退出。

Image_BgPress保持原隐藏状态，本轮只处理普通背景。原CorrectPos、滚动单位、物品留驻／来源／复制／预览资格、原术语链接等尚未全部还原。菜单ScrollBar_Item也未完成：本轮静态读取原KGUI的设置加载路径，确认Type、自动隐藏、自动尺寸和步数对应字段，后续还需核对布局与绘制；不能仅凭Type=1假定视觉样式。记录在handoff/jx3/scrollbar-settings-9976-reference.json。其余主要UI、完整视觉／操作系统输入／输入法和当前外部TCP验收仍待继续。
