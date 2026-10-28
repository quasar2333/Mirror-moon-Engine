# 银行与商店原文字控件

2026-10-18，开发2.3.52／协议40。整体UI迁移未完成，三维模型继续搁置，资源内置单模组；该开发版未发送。

银行与商店此前分别走了额外下移文字和整数字宽居中的路径。现在这两个窗口选用原模板绘制按钮：使用实际Text子控件的父链、HAlign／VAlign、宽高及FontScheme，保留半画布中的小数坐标，图片使用原ImageRel／ImageWidth／ImageHeight／Alpha。点击命中沿用同一浮点范围。旧窗口的普通按钮构造接口保持其既有行为，没有据此接受所有旧按钮的完整还原。

银行使用同版BigBankPanel.ini和BigBankPanel.lua静态字节。原UpdateSize将整理／堆叠置于(62,nH-40)／(138,nH-40)，保留72×28的原文字框；不再额外下移3个画布单位。关闭按钮使用(nW-39,1)，筛选父窗使用nW-GetW()+1与原Top79。银行的箭头、文字、清除控件父链和背包有所不同，分别按银行原配置计算。清除子按钮优先接收点击。

银行主分类使用既有原字体实际宽高、Text AutoSize／StretchAnchor留白和ContainerType1浮点排布；子分类恢复Image_Type的(8,6)位置及40×15、Y16的高亮图。标题使用原Text_Title；标题背景和纹理保留33原像素高度，分隔线分别使用nW-82／nW-251与30／31原像素高度，装饰保留原锚点和奇数尺寸。

商店商品／回购／高级回购分别使用原Text_BusinessTitle／Text_clloected／Text_clloected_0，保留商品页签与另外两项相差1原像素的Y坐标。购买按钮使用原98×32文字框以及正常162、禁用161字体；自动修理／售杂使用20×20图标和原Text_Auto／Text_AutoSell，不拉伸到整块可点击范围。状态中为负数的字体值保留原Text字体，未改动TTF、字形采样或共用文字绘制。

## 来源

- 同版原银行INI：SHA256 `12b8028ec7de16703e127b9cbb516f2b921d51b9f95d46849f7cc31f974d68dd`。
- 同版原商店INI：SHA256 `1bf9e452a74c7b24267e7fb55566c0078521c0caeff0f6e85fe7b3a7e7514b13`。
- BigBankPanel.lua，47879字节，SHA256 `70fbae3b703767742efc8b68d2c8273944bc72a72fc83ee78a59a0078d14afc0`；静态解码UpdateSize原型15，未执行原Lua或游戏。
- 继续使用内置v68的原Button／Button4／Button5／PanelBg／CommonPanel图集；无新增或重绘美术。v68归档SHA256 `2813a4d7afdb025859f6b0cfd9bf78a0a3b27da26593993c3583b4a8d94bf698`。

完整原字段及字节码证据位于`build/ui-port/bank-shop52-source-evidence.json`，索引为`handoff/jx3/bank-shop-control-layout-9976-reference.json`。

## 验证与边界

668项JUnit通过，失败／错误／跳过均为0；新增四项检查银行运行时页脚文字框、筛选／关闭偏移、奇数尺寸分隔线和复选框状态字体／负数回退。

同一安装构建通过五组客户端操作：银行11、商店17、反馈98、容器6、精炼109，共241张截图记录。银行五阶段核对默认GUI自动档及GUI4；商店四阶段核对GUI2／4；既有反馈还检查UI0.75／1.25与GUI2／4。检查实际分类／筛选选择／清除子按钮、页脚悬停、购买禁用／启用字体、服务器同步后的勾选状态，并保留真实交易、数量、物品／金额保存、技能、移动／视角、布局等既有检查。

查看8张样本，其中7张可用于相应控件视觉检查；`jx3-shop-source-services-checked.png`排队捕获时窗口已经关闭，只显示世界，不作为勾选控件的视觉证据。勾选外观使用同轮GUI4商店画面，状态另有实际绘制记录。字体／窗口整体精确还原没有因此被接受。测试配置指定zh_cn，最终将独立测试世界和config／mods／options按字节恢复；确认所有自有JVM退出后才恢复。

824份生产class和37377份assets/data与安装夹具逐字节匹配。资源全部与上一背包控件阶段相同，444份后端class、核对的29份字体／文字相关class保持原字节。337项Forge是之前的后端结果，本轮未重跑。开发JAR SHA256为`9173e2dc8a817a0b580dba57fcc6ee048be3c6ecc90cc7c8df78f36b47bd1380`。

最终收据：`build/ui-port/bank-shop52-native-evidence/receipt.json`；绘制记录：该目录nativeBank／nativeShop下的`ui-port/*-control-native-metrics.json`；图片审阅及负向样本：`visual-review.json`；类和资源检查：`class-resource-audit.json`。

本轮仍未完成银行分组标题、货币富文本／图片流排布、全部Box／CicleBox／Hand及物品格悬停、所有窗口字体／DPI／缩放／玻璃效果、原技能／任务完整绑定、其他主要窗口和业务、物理键鼠／输入法与当前外部TCP验收。此次静态核对另确认Forge的AbstractContainerScreen仍调用getSlotColor／renderSlotHighlight；后续应使用已验证原box状态替换该背包绘制路径，不能把原版高亮算作原效果。API和字节码记录为`build/ui-port/bank-shop52-container-api.txt`与`bank-shop52-container-bytecode.txt`。
