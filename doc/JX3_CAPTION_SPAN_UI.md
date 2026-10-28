# 原姓名字距与居中

开发 2.3.52，完整 UI 尚未完成，角色与装备三维移植暂停，52 未发送。

原 `UISetting_HeadTop.lua` 的 `Scroll_Span` 对应 `HT_Span`，范围 0 至 4，桌面默认 0。原标签 `STR_TITLE_FONTSPACE` 为“间距”。设置使用原轨道、滑块及普通／悬停／按下／禁用状态；应用、取消、默认与保存沿用现有设置事务。

已下载的 9976 客户端包含 `data/public/caption.ini`、`caption_ui.ini`、`captionTextureSlot.ini`。三份原文件逐字节保留在内置资源中，来源清单为 `ui/jx3_caption_sources.json`。原文件同时包含 Span 与 LineSpan，两者不能混用。配置文件的保留不表示其中所有功能已经实现。

静态读取原 DLL 发现，Adapter 的 `_LoadCaptionConfig` 将 Span 放入偏移 0x106；`KG3D_CaptionManager::SetCaptionText` 将它传给文本描述符的整数偏移 0x14，再调用引擎文本对象创建入口。DX11 文本初始化把该字段传入字形布局描述符的偏移 0x0c，逐字水平推进使用“字形 advanceX 加 Span”。独立文字测量路径只在第二个及后续字形添加间距。完整地址、原 DLL 与反汇编哈希记录于 `build/ui-port/ui52-caption-span-source.json`。没有执行原游戏或 Lua。

实现将原整数间距转换为当前半尺寸设计坐标中的 Span／2。测量、姓名居中、正文与描边共享字形位置；首尾不额外加间距。格式控制码不计入字数，补充平面码点按一个字形处理，描边固定使用设置颜色。零间距仍批量绘制整行，中心位置采用浮点宽度，避免整数宽度取整带来的半像素偏移。

本项没有恢复完整富文本塑形，也没有推断距离／LOD／淡出公式。血量百分比继续保留参考截图匹配的原 384 字体方案，其原引擎方案编号与 HPValueFontScale 的完整关联仍未证明。原新版血条、完整预设及其余主要 UI／业务流程继续待办；不能将本项测试当作整套 UI 完成。

547 项 JUnit 与 3 项当前来源／归档检查通过，无失败、错误或跳过。实际客户端 nativeFeedback 完成 90 张截图对应操作，其中查看 6 张本项设置与世界文字截图；同一姓名的 11 个可见字形，Span0 宽 95.5、Span4 宽 115.5，两档 GUI 缩放一致，差值为 10 个字隙乘 2。设置草稿、取消、应用、持久化与默认通过；现有选中标记、连线、技能、移动／视角和布局回归同次运行。操作使用客户端正常回调，不代表物理键鼠或输入法验收。测试后退出客户端，配置、模组及选项逐字节恢复，专用资源虚拟机恢复停止。

741 个生产 class 与 34699 份运行资源匹配实际夹具。内置 v58 仅改变一份头顶设置元数据，新增来源清单与三份原 INI，无图片或字体变化。当前运行 JAR 为 134074165 字节，SHA-256 `8a2936338374a1a6fa4dd6d8e91648e51b5aceaed5fea855cd613651a959568a`，固定保存于 `build/ui-port/caption52-span-native-evidence/development-runtime.jar`。分项清单见 `handoff/jx3/caption-span-9976-reference.json`；完整 UI 依然未验收，开发版未发送。
