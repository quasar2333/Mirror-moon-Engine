# 团队目标标记（2026-10-19）

本批把分开的标记权限接到实际目标操作：原目标菜单、队友菜单、自身菜单可选择原十种图案，使用原“无”项清除。服务器同步给本队成员，目标／焦点框、自身框、团队格子和小队条按原 `Image_NPCMark` 位置显示，头顶同时显示原图标。

## 原依据

- 9976 客户端 `ui/Script/enum_ui.lua` 的 `PARTY_MARK_ICON_PATH` 和 `PARTY_MARK_ICON_FRAME_LIST`；直接检查原字节码 92–105 的字面量数据，没有执行 Lua。
- 原十帧为 66、67、73、74、75、76、77、78、81、82，来自 `ui/Image/button/FrendNPartyButton.UITex` 及同名 Tga。已从下载的本地客户端读取；转换 PNG 后像素和透明度保持。
- `PopupMenuPanel.lua` 的 `InsertMarkMenu`（756–782）提供十种居中图标及“无”；`UI/Script/PopupMenu.lua` 的 `AppendChildMenu`（244–566）提供 `ICON_CENTER` 布局。
- 目标框 `UpdateTargetMark`（303–320）、自身框 `UpdatePlayerMark`（633–650）、小队 `UpdatePartyMark`（585–615）、团队 `UpdateMemberMark`（2109–2140）均读取队伍标记编号后替换原图。
- 哈希、读取报告和帧坐标保存在 `handoff/jx3/party-mark-source.json`；未启动剑网三或执行原 Lua。

## Minecraft 适配

标记者可以设置／清除；队长移交权限后也必须先收回权限才能标记。服务器检查队伍、修订号、权限、标记范围、目标 UUID、同一世界及 64 格距离。十个编号分别关联一个目标；重复使用编号会移除旧目标上的同编号，每个目标最多一个标记。该规则是当前适配，原服务器 `SetTeamMark` 实现不在客户端文件中。

标记为临时团队状态，不写入世界存档。玩家掉线、目标被移除或队伍解散后清除，防止实体编号复用造成错误显示。其他队伍的快照不包含本队标记。设置标记不会改变选中目标、焦点、原选中效果、连线设置或技能数据，窗口和鼠标物品仍由共享桌面持有。

世界目标操作改为已有原 `PopupMenuPanel`，同时保留选中、焦点、交互、清除目标和邀请的既有功能。十个图标使用居中行；其他原菜单的文字和右侧图标保持。

可移动窗口后的逐帧世界手势清理不再关闭目标菜单；失焦、暂停、设置界面或目标失效时仍关闭。头顶原图标与姓名条共用锚点和摄像机平面，按姓名字号与描边保留间隔，避免固定世界高度在远处或大字号时压住自身目标的名字。附近不同实体之间的姓名条碰撞尚未统一处理。

版本 2.3.66／协议 51，队伍消息 30 结构不变，末尾追加 `MARK_TARGET`。联机双方需更新。两条原文字、十个原切片、原图集与来源数据合入 v80 内置包；继续使用单 JAR。

## 尚未完成

头顶使用原 2D 图案和 Minecraft 世界挂接，不是原 `PARTY_TITLE_MARK_EFFECT_LIST` 的 7–16 号粒子特效。原特效、世界地面标记窗口、快速标记条、战利品分配、阵眼、语音及完整 UI 迁移仍需继续。不得以本批通过来声称完整还原。

## 验证与产物

- `build -x test feedbackFixtureJar -PrpgProductionValidation -PrpgEmbeddedProductionValidation` 通过；未跑 JUnit 或全量回归。
- 一条团队标记专项覆盖原十图菜单、实际标记消息、队内快照、权限移交、旧修订／越权／范围拒绝、清除与编号转移、掉线／移除／解散清理、存档不保留临时实体标记，以及背包持物／技能列表／货币守恒。GUI 2／4、UI 1／1.25 下的七张最终截图均已查看。
- 首次专项暴露背包打开时菜单被世界手势清理关闭；修复后流程通过，截图又发现头顶图标压住自身目标姓名。修正挂接间距后最终流程通过；两次早期证据保留并明确不作交付依据。
- 最终证据：`build/ui-port/team-mark-native-evidence/receipt.json`。使用集成服务器、FakePlayer 和实际客户端鼠标回调；不代表外部双 TCP 客户端或实体鼠标已验收。原生 JVM 退出后恢复验证世界、配置、mods 和 options，逐文件哈希相同。
- 交付：`handoff/releases/mirror_moon_engine-2.3.66-ui-team-marks-20261019.jar`，142001113 字节，SHA-256 `ea0fce03df6ebe2832f6fdbe7f2bf94d6eb2714f9b8e90e76126d5a0b0d62e8d`。联机客户端与服务器均更新至本版。
- 正式包 909 个生产 class、37407 份 assets/data 与原生夹具逐字节匹配，不含验证类；已有纹理和字体未变。清单为 `handoff/jx3/team-mark-release.json`，资源继续内置；未发 QQ，完整 UI 迁移未完成。
