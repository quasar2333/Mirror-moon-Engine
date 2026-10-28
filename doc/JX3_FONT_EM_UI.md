# 原字体 em、行高与基线

后续核对确认，58个方案的遗留Size不能覆盖FontID所加载的字号，已继续修正；本篇记录保留该阶段历史证据。当前字号来源见[JX3_FONT_ID_SIZE_UI.md](JX3_FONT_ID_SIZE_UI.md)。

开发版2.3.52，完整UI未完成；角色／装备3D仍搁置，52未发送。原UI继续内置单个模组JAR。

此前导入将原字号同时当作Minecraft TTF提供器的像素行高和控件行高。Minecraft的TrueTypeGlyphProvider实际调用stbtt_ScaleForPixelHeight，按上升部减下降部归一化；原引擎的字体初始化则按em字号设置FreeType字符尺寸，再独立计算行高和上升部。四份原TTF的em均为256，但上升部／下降部跨度分别为黑体288、行楷287、楷体278、剪纸300；剪纸还有25单位行距。混用这些值会让字形偏小、换行宽度失真，并使居中位置和实际基线不一致。

现在保留原字号height作为em尺寸，提供器size按原跨度／em补偿，另外导入lineHeight、ascent与baseline。原字体18的设计画布em为7.5，提供器size为8.4375，行高为8.5，STB上升部为6.73828125，原向上取整的基线为7。“剑网三”三个原全角字在客户端测量中应为22.5。原TTF、图片、布局、动画和provider的字体文件／采样／shift保持；仅更新字号和字体清单度量。

绘制时先将目标原基线经过整个画布变换后对齐物理像素，再减去STB上升部确定绘制原点。字符串与FormattedCharSequence共用该处理。注册的原字体对象和背包默认原字体使用同一度量缓存，资源重载清空缓存。未带新度量的旧定义仍使用既有路径。控件强制竖向而字体本身为横排时，也会读取原vmtx纵向字高与最大列宽，避免将新的水平行高当作纵向advance。

来源包括原KGUI字体列表／字号加载、原KG3DEngineDX11EX64字体初始化中的字符尺寸、上升部和行高取整分支，以及当前Minecraft1.20.1实际class。原游戏及Lua未执行。本轮静态证据在`build/ui-port/ui52-font-em-source.json`，素材归档变更在`ui52-font-em-pack.json`；v52归档是内部构建素材编号。

精确原位图hinting、完整原字体后端运行时路由、富文本混合字体／整形、全部父级点缩放与DPI等价、无vmtx字体的原纵向合成仍未完成。字号方案232／233的独立FontScale=0.67／0.72，以及83个非零描边、149个非零投影样式也尚未接通。不能把这次em和基线修正当作全部字体与UI已还原。其他原控件布局、主要界面、完整业务及物理键鼠／输入法／当前外部TCP也仍需继续验收。

529项JUnit、78项来源／导入检查及构建通过。文字／武学17、界面反馈59、书籍5、长提示19、聊天42、装备操作109，共六组251张截图对应操作通过；已查看9张本轮样本。客户端均正常退出，测试偏好按字节恢复。712份生产class与夹具一致，385份既有非UI格式／文字几何的服务器、网络、数据class字节保持；7份UI格式／文字几何class的变化单列记录。34493份内置UI资源中29份字体JSON／清单改变，原字体、图片、布局和动画保持字节。先前55项Forge检查本轮未重跑，协议38及已验收51保持。

本轮最终运行包、测试、六组客户端操作与截图查看，以`build/ui-port/ui52-font-em-byte-audit.json`、`font52-em-native-evidence/receipt.json`、`font52-em-native-evidence/visual-review.json`和`handoff/jx3/font-em-9976-reference.json`为准。
