# 水平文字字距

开发版2.3.52，完整UI未完成，角色／装备3D继续搁置，52未发送。资源仍内置单个模组JAR。

此前通用文字测量与绘制忽略非零FontSpacing，原武学说明的负字距无法影响换行。本轮让水平单行、多行、裁剪和省略共用同一字距计算；零字距保留既有绘制路径。Minecraft现有颜色／样式控制码不计作可见字符，裁剪保留完整Unicode字符和样式边界；这不是原剑网三富文本整形已经完成的声明。

依据只读取得的原KGUIX64.dll及KG3DEngineDX11EX64.dll，实际断言字符串确认KG3D_TextFormat::GetTextExtent。其首字不加字距，后续字符才加入字距；溢出发生在可接受前缀提交之前。因此负字距裁剪也必须在第一次越界处停止，不能继续搜索一个后来又变窄的前缀。水平控件对字距采用floor(value+0.5)，当前设计画布按原像素的一半接入。

原NewSkillPanel.ini的Text_IllustrateContent确有FontSpacing=-1。受控客户端检查该说明在负字距下的换行、正字距下的宽度与裁剪、颜色代码附近的省略，并在0.75／GUI2和1.25／GUI4保存样本。实际武学长名称仍在格内省略，悬停显示全名；现有技能学习、快捷栏、奇穴后端保持。

522项JUnit、49项来源检查、构建及三组客户端操作通过，共129张截图；人工查看其中7张文字、武学、书籍与精炼样本。所有客户端正常退出，隔离测试偏好按字节恢复。711份生产class与夹具一致，392份既有服务器／网络／数据class、34493份内置UI资源及34657份运行包assets字节不变。沿用先前对应服务器字节的55项Forge证据，本轮未重跑该套件。协议38、已验收51保持。

真正竖排、fontlist中的Vertical元数据传递、完整原字体后端调用路径、父级缩放／DPI下的完全等价、富文本整形、特殊引擎模式与全部UI仍未完成。探索性的RTTI表存在表外值，不能当作实际运行时字体接口绑定证据。书籍正文仍使用既有富文本分页处理，本轮未将其改成完整原排版。完整视觉、物理键鼠／输入法和当前外部TCP仍待验收。

来源与验证记录：`build/ui-port/ui52-text-spacing-source.json`、`ui52-text-spacing-byte-audit.json`、`text52-spacing-native-evidence/receipt.json`、`text52-spacing-native-evidence/visual-review.json`及`handoff/jx3/text-spacing-9976-reference.json`。原游戏及Lua未执行，原字体／图片／v50资源包未修改。
