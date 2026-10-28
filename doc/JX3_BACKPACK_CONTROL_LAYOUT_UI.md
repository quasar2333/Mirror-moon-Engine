# 背包原文字与筛选控件布局

2026-10-18，开发2.3.52／协议40。整体UI迁移未完成，资源仍内置单模组，三维模型搁置。

本轮对照同一9976客户端的 BigBagPanel.ini、BigBagPanel.lua、BagBase.lua 和 KGUIX64.dll 静态实现。原Lua／DLL未执行。Bag_InitFilterList套用CheckBox_FilterMain模板、设置文字后调用FormatAllContentPos；普通Text的AutoSize取实际字体宽高，StretchAnchor再加20／11原像素。ContainerType1以浮点尺寸累加，超过可用宽度才换行，首个超宽项不生成空行。现有共用文字绘制已经按原像素取整；本轮未修改它，而是移除背包独立路径里的提前整数测宽与手工居中。

主分类恢复原Text_FilterMain的7／6偏移、FontScheme18、自动尺寸及原父链；底图使用ImageRel(-1,11)、50×19的显式尺寸。子分类恢复原40×15高亮的Y16、Image_Type(8,6,24,24)及真实状态图。筛选框按原父链得到Text_SelectorTitle(3,2,137,24)，保留FontScheme329、裁剪／省略；箭头和清除图标恢复原位置、尺寸与alpha。清除子按钮优先于覆盖它的父筛选框处理点击。

页脚容器按原UpdateSize置于(63,nH-36)，保留半画布的31.5横坐标；四个按钮按原子项间距和Text_CU／Split／Stack／Lock绘制，移除硬编码颜色与整数居中。真实鼠标命中和绘制共用浮点坐标。

标题及左右装饰保留原33像素高度，145像素的右下装饰保留72.5半画布宽度；背景、锚点和搜索图层按原ImageType／alpha绘制。普通背包子筛选分隔线按UpdateSize比主线短168原像素，保留31原像素高度。尺寸布局在初始化／重建时计算，不在每帧复制整份原INI。

## 验证

664项JUnit通过，包含新增七项：原Text自动尺寸／留白、浮点连续排布与换行边界、首项和零宽项行为、完整父链的筛选框坐标、固定页脚文字、字体状态覆盖隔离及原奇数图片尺寸／子分隔线。正式JAR排除所有验证驱动。

安装客户端通过五组检查：反馈98、银行8、容器6、商店15、精炼109，共236张截图对应操作，查看9张样本。真实回调检查主／子分类与实际物品过滤、额外筛选选择／清除、页脚悬停／拆分状态；八个阶段比较了UI0.75/GUI2与1.25/GUI4的实际绘制记录。继承背包的关联窗口保留物品／金额守恒、数量窗、搜索、移动／视角、拖拽、真实技能及冷却。客户端全部退出，确认子JVM退出后测试世界和config／mods／options按字节恢复。

822份生产class、37377份assets/data与安装夹具匹配；所有资源字节、444份既有后端class和28份原字体／文字class与前阶段相同。没有改原TTF、贴图、布局、着色器或v68资源归档；仅客户端适配及排除发行的验证驱动改变。完整FontScale／DPI／富文本、其他原控件与窗口、背包生命周期／业务、硬件输入／输入法和当前外部TCP仍待继续。52未发送。

静态来源：build/ui-port/bag-controls52-source-evidence.json；负载检查：bag-controls52-native-evidence/byte-audit.json；最终收据：bag-controls52-native-evidence/receipt.json；完整索引：handoff/jx3/backpack-control-layout-9976-reference.json。

本轮只接受背包控件及所列操作。银行／商店自身控件、完整原Box／Hand／悬停效果、货币富文本、各窗口整体视觉仍未全部接齐。GUI4放大密度样本不能代表默认缩放；测试语言为en_us，部分普通物品／包名显示英文，未据此接受原中文名称的完整视觉还原。原字体／字形采样／共用文字绘制的28份class字节保持，本轮没有重跑此前不透明探针的536000像素比较，也没有把历史结果称作本轮重跑。
