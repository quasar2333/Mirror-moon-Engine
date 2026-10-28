# 原菜单素材与勾选列

开发版2.3.52；完整UI迁移尚未完成，角色／装备3D继续搁置，52未发送。

读取原PopupMenuPanel.ini和PopupMenu.lua，移除旧导入器仅允许五类菜单图块的限制。v50新增7个原图引用，复用已内置图集，没有增加图片文件。原默认图标为Minimap.UITex的Frame2、18×18，并非空帧。Image_Select引用的Yirong15.UITex当前缺失，保留明确缺项，没有绘制替代图。

勾选样式与当前是否勾选分开保存。CHECK与MULTI分别使用原Image_Check和Image_MCheck；这份客户端的两者实际使用相同Frame0，不额外创造圆形图案。原脚本在未勾选时仍读取图标尺寸并增加4原像素，所以现在全未勾选的菜单也预留图标列，切换状态时文字位置和菜单宽度保持稳定。动态勾选可独立更新，不要求重建菜单；旧构造入口保留。

494项JUnit无失败／跳过，36项来源和资源检查通过，构建成功。四组客户端检查正常退出：聊天42、个人仓库8、普通容器6、商店14，共70张截图。新增菜单样例通过实际覆盖层事件验证未勾选、单项切换、独立多项切换，以及0.75／1.25缩放、GUI2／4和恢复草稿。查看了这6张新状态截图；不能据此声称整套视觉还原通过。

707份生产class与验证夹具一致，392份原有服务器／网络／数据class不变。34493份内置资源中，只有皮肤及来源两份JSON元数据变化；34491份原图片、字体、布局等文件字节不变。7个引用没有新增文件。资源仍在单模组JAR内部，协议38保持，已验收51未改，测试配置按字节恢复。

本轮未实现所有颜色／推送／选择菜单状态；资源引用存在不等同对应业务完整。Image_Select、其余Handle／WndScroll／AutoSize／CorrectPos、逐页字体布局、尚缺主要UI，以及完整物理键鼠／输入法／当前外部TCP仍需继续。

证据：`build/ui-port/ui52-popup-check-build.log`、`ui52-popup-check-source-tests.log`、`ui52-popup-check-byte-audit.json`、`popup52-check-source-native-evidence/receipt.json`。来源与边界见`handoff/jx3/popup-check-source-9976-reference.json`。
