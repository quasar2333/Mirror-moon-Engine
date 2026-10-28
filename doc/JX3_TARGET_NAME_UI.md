# 目标名称与原阵营字体颜色

开发版2.3.52，协议40。完整UI尚未完成，52尚未发送给春一大盆，人物和装备三维模型工作继续搁置。使用既有内置v71原图和字体，资源包仍位于模组内部。

## 目标文字的实际尺寸

9976的Target12.ini将Text_Target放在Handle_Name中，使用原方案187、ShowAll=0、AutoEtc=1，未指定文字宽高。Handle_Name本身为210×18，HandleType=3，三个对齐字段均为1。原Target.lua的UpdateName更新Text_Target，再调用父容器的FormatAllItemPos。它与明确规定190×17的玩家Text_Player不同。

读取原KGUIX64.dll的RTTI后确认KItemText和KItemHandle各自的虚表，避免将Handle的数据构造器误认为文字构造器。原文字载入函数在缺少尺寸时启用AutoSize；SetText按该标志调用原文字测量。HandleType3的排版在ShowAll=0时使用已经测量好的普通物品尺寸，由父容器居中。单个文字即使比父容器宽，也保留测量宽度，不凭空加210像素限制。因此目标名字按自身字宽、行高居中，玩家名字继续保留190像素限制和省略号。

运行时改为绘制原Text_Target子控件，恢复原字号、边框和灰色描边。源配置、本机二进制哈希、RTTI及指令地址在`build/ui-port/target-name52-source-evidence.json`；原游戏、DLL和Lua均未执行。

## 名称颜色

原UI/Script/force.lua提供GetForceFontColor及GetPartyMemberFontColor。Player.lua与Target.lua都先调用这个函数，再用SetFontColor覆盖方案的正文颜色。原颜色优先顺序和数值已接入，字体和描边保留。

| 原分支 | 正文RGB |
| --- | --- |
| 自己 | FFFF00 |
| 队友 | 7E7EFF |
| 假友方 | 00C848 |
| 敌方 | FF0000，SM模式FF5656 |
| 中立 | FFFF00 |
| 友方 | 00C848 |
| 其余 | FF0000，SM模式FF5656 |

现阶段用实际服务器队伍快照中的玩家UUID，以及既有世界的联盟/敌对关系选择原颜色。原版阵营、假友方和SM判定没有相应服务器状态，尚未接通；没有为这些状态虚构开关。云标记、护盾/队伍特殊布局和原目标头像仍待继续。

## 当前验证边界

696项JUnit、5项原来源检查与完整构建通过。新增逻辑检查覆盖比父容器宽的名字、浮点测量尺寸及原颜色分支优先级；来源检查独立读取原字节码和本机二进制，核对缺少尺寸、SetText自动测量、ShowAll分支及原颜色常量。

首轮原生检查把原脚本RGB直接与帧缓冲RGB比较，在tick75失败。当前沿用的字形着色器会乘Minecraft光照贴图和ColorModulator，白色最亮实测为252。第二轮尝试在tick时读取Sampler2，取到的纹理不是可用的16×16光照贴图。两个失败收据保留。验证夹具改为同一完成帧中直接绘制白色原字体参照，独立测量当前变换，再检查按原脚本输入的正文色；这条参照绘制不经过名称/FontColor选择。生产JAR字节保持。

最终专项8张、共用文字22张、反馈98张及背包放大15张，共143张截图对应操作通过；查看8张正向与1张初次失败样本。实际长目标名字宽160画布单位、父宽105，左右分别有506/923个原色字形像素，确认没有套父宽裁剪。敌方/友方/队友显示原红/绿/蓝紫正文及灰边；玩家固定宽度省略和GUI2/4、UI1/1.25血条末端检查也继续通过。

第三轮在tick330缺少队友快照：独立探针绕过了正常注视同步入口。驱动创建真实服务器FakePlayer后，显式调用现有sendParty，通过生产网络消息发送实际partySnapshot；没有注入客户端名册。最终确认清理后该UUID从快照移除。此前三份失败收据保留，生产JAR没有为验证调整而重建。首次夹具编译的Team/PlayerTeam类型错误及首次来源断言漏写0F前缀的日志也保留。

这组操作使用一个实际客户端与服务器FakePlayer，不等同外部TCP多客户端验收。GUI文字仍沿用当前Minecraft光照路径，原版二维合成的最终颜色等价尚未证明。后续原字节码核对已修正头像判断：GetTargetHandle取得目标实体，并非UI布局入口。NPC头像直接使用Target12中的Image_Target或Image_NewTarget，且原配置顺序在名字之前；此阶段接受包仍未包含这项后续修正。玩家Handle_Avatar来自Target.lua引用的TargetCommon.ini，目前尚未提取该布局。GetTargetUIName的完整策略仍需补证。完整混排、DPI、其余界面与业务、物理键鼠/输入法和当前外部TCP仍待继续。

生产JAR为141598232字节，SHA-256为95bb79d0a0d0d6a3d8cd162f64edacd7059c2c4a19591f57e2507a6d4f06a1f5。相对前一HUD坐标阶段，只改变Jx3Hud/Jx3OriginalText，新增两个客户端辅助类；847份生产class和37380份资源匹配最终夹具，444份后端、全部资源/字体/着色器及Mixin配置/refmap逐条保持。验证驱动未打入正式模组。实际JVM全部退出后恢复世界和config/mods/options，再独立重算确认与快照逐字节一致。337项Forge为后端未变的历史记录，本轮未重跑。完整索引见`handoff/jx3/target-name-9976-reference.json`。
