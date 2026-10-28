2026-10-18补充：原悬停／按下现已接入背包、银行／商店及关联容器的实际矩形格，恢复40／44目标范围、原叠放和准确命中。668项JUnit及最终六组256张截图对应操作检查通过；独立确认框的格子状态已遮挡，但精炼底层tooltip仍显示，完整UI未完成。详见 [背包物品格记录](JX3_INVENTORY_BOX_UI.md)。下文为此前微型材料框阶段。

# 原物品框状态与方案在用标记

本轮原物品框状态（开发2.3.52，整体UI未完成）：已从原客户端读取jx3_box.xml，按原48乘48图集帧、物品框完整目标矩形和引擎状态顺序接入微型方案“在用”九帧循环；原悬停／按下／禁用贴图替换近似绘制。当前绑定方案独立显示，关闭／切换／恢复后标记同步；选择在松开时提交，移出松开取消。468项JUnit、42项原来源／导入Python和109张聚焦客户端截图对应操作检查通过，服务器／网络／模型393份class与55项Forge测试构建一致。原图与字体保持，配置与13条切片／动画一起内置v49单JAR，协议38不变。完整原Hand、其余Box／CicleBox、逐页布局字体及所有剩余UI／联机仍未完成，52未发送，模型搁置。详见[JX3_BOX_STATES_UI.md](JX3_BOX_STATES_UI.md)。

原1.5.0.9976的UI/filepath.txt把PickDropBoxSetting指向UI/Config/jx3_box.xml。现已通过原资源读取API取得2158字节原文件，SHA-256为`86acd70d7744299d6ec05c58cc27a3815a35961dafadf5fee8f54fbb337e48ba`。文件包含两个并列根box和原拼写CicleBox，按原片段保留，不把它重写成另一种配置。

矩形box的InUse引用Common/Animate.UITex第2组，原帧为19至26、18，各100毫秒，总900毫秒。原图帧实际48乘48；微型选择框Box为34乘34，原KGUI把物品框位置与尺寸传给动画绘制，因此覆盖完整34乘34原控件，而不是臆定居中的32像素边框。原SetObjectInUse对应状态8，标记随实际绑定方案出现、切换和消失。

材料／方案选择框同时使用原MouseOver、NoObjectMouseOver帧3、Pressed帧4、Disable帧6。原KGUI状态顺序和Box.lua鼠标事件用于按下、悬停、禁用、在用效果及数量文字的叠放；鼠标移出仅清悬停，不提前清按下。选择在同一项上松开时提交，按下后移出松开会取消，重新同步后的不同物品不会被旧按下状态选中。

原配置和13个原切片／动画条目并入v49，图片与字体文件保持v48原字节，资源仍位于模组单JAR内部。协议38、消息0至38和保存数据不变。矩形选择框以外的完整Box／CicleBox、全局Hand、逐页字体／AutoSize／玻璃、旧颜色条件、附魔评分和其余原UI仍未完成。

静态依据记录：`build/ui-port/ui52-kgui-box-in-use-findings.json`、`ui52-kgui-box-set-in-use.asm`、`ui52-kgui-box-state-render-loop.asm`、`ui52-kgui-box-render-states.asm`及原Box.lua／RefinePanel.lua。原游戏和原Lua均未运行。

Runtime SHA-256: `8d6d736ee194ea86ad102c5a1d91b879d4a56fd1b151f2424cffdd8ed1990e05`.
