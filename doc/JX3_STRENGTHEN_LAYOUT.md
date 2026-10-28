# 精炼装备栏文字与图标

开发版 2.3.62，协议 47。资源继续内置同一个模组 JAR，没有更换字体或美术；完整剑网三 UI 迁移尚未完成，三维迁移仍暂停，没有 QQ 发送。

## 本次修复

2.3.61 的左戒指等级数字会越过装备栏右边界，被相邻精炼面板覆盖。原 `CharacterPanel.ini` 中 `Text_LeftRingSt` 和 `Text_RangeWeaponCJSt` 使用 AutoSize=1，`RefinePanel.UpdateBoxQuality` 在更新颜色之后调用 SetText。此前绘制只使用静态 48×20 的文字框，遗漏文字自动测量；现复用已有原 Text 的 AutoSize 规则，根据真实字体浮点字宽和行高计算这两个控件的尺寸，并保留原 Left／Top。其他固定文字框保持原大小。等级颜色继续取实际精炼进度与当前赛季品级，不改变结算。

装备格、空格图、选中／悬停和品质框保留半画布的 0.5 坐标，最后才投影到屏幕；原图片的 AutoSize 在锚点布局之前取图集帧尺寸。文字统一走已有原字号、对齐和取整规则，避免提前将字宽取成整数。

原配置的 14 个 `*StNormal` 图像均为 LockShowAndHide=1，原 CharacterPanel 字节码没有这些 Normal 图像的引用；此前固定绘制会把未启用的长条占位素材压成方形绿底。现保留初始隐藏状态，只在实际悬停、选中与等级状态出现时显示相应原图。没有修改或替换原图像。

精炼只读装备格及右侧所选装备预览改用已有的物品绘制入口。剑网三装备仍使用原图标，没有映射的 Minecraft 装备也能在原控件范围内显示；品质框、等级与鼠标命中范围保持分离，不会拿起或修改装备。

## 来源与边界

来源证据见 `handoff/jx3/strengthen-layout-source.json`：9976 的原 INI、CharacterPanel.lua／RefinePanel.lua、既有 KGUI 静态 AutoSize 分析。原客户端及原 Lua 均未执行。此处只补齐上述装备栏控件，不代表已实现完整的 KGUI AutoSize／Handle 引擎，也不代表所有窗口的文字、透明背景和功能已经还原。

## 验证

集中开发后一次构建、一次定向原生客户端流程通过，没有运行 JUnit 或全量游戏测试。13 张操作截图中查看了 5 张与本次修改直接相关的画面：GUI 2／UI 0.9、GUI 4／UI 1.25、藏剑左戒指、重剑以及原版头盔预览。左戒指数字不再被右侧面板截断；初始隐藏的占位图没有显示；头盔图标、选中和提示正常。共享精炼流程同时通过真实材料扣除、熔嵌、武器绑定、银行跨窗及鼠标物品守恒。未以此宣称所有字体和窗口均已验收。

客户端已退出，测试世界、配置和模组文件均按字节恢复。904 份生产 class 与运行夹具一致，变更限于三个客户端源文件对应的类；全部后端 class 与 2.3.61 一致。37,404 份 assets／data 文件逐条保持，发布包没有验证夹具。协议继续为 47，没有新增消息或存档迁移。

成品：`handoff/releases/mirror_moon_engine-2.3.62-ui-strengthen-layout-20261019.jar`，141835258 字节，SHA-256 `4aaaec691795dbfa4e7c861ec6c5ccde01cfe7a20e86c7ec909dd4228c56e8d0`。运行与归档证据见 `handoff/jx3/strengthen-layout-release.json` 和 `build/ui-port/strengthen-layout-native-evidence/receipt.json`。
