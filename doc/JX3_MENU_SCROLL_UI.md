# 原弹出菜单滚动区域

本轮按原WndScroll的10原像素步长、ceil范围和8步翻页替换命令候选的整行近似，文字／高亮／命中共用半行裁剪，保留原生选词后端。485项JUnit、30项来源和nativeChat的29张截图对应操作检查通过。其余原滚动窗口、字体布局、主要UI及全套验收仍未完成。393份原有服务器／网络／数据class和34493份内置资源未改。3D搁置，52未发送。详见[JX3_PIXEL_SCROLL_UI.md](JX3_PIXEL_SCROLL_UI.md)。

开发版2.3.52，整体UI未完成。当前角色／装备3D继续搁置；52未发送。

本轮读取原PopupMenuPanel.ini、PopupMenu.lua字节码及KGUIX64.dll，只做静态分析，没有启动原游戏或执行原Lua。来源、地址、构建与截图记录见`handoff/jx3/menu-scroll-9976-reference.json`。

原脚本在最终布局时将2原像素宽的滚动条移至面板右边，顶部0，高度取含边距的完整面板高度。引擎的Type1控制纵向；自动滑块长度为轨道乘page/(maximum+page)，没有溢出时隐藏。原Btn_Item的Image为空、Frame=-1，WndButton构造器保留图像句柄-1，绘制器跳过图像；上下按钮均为0×0。因此本轮保留透明滚动操作区域。

命令候选菜单已接入比例滑块的鼠标抓取、轨道翻页、越界拖动至首尾、外部松开；缩放、菜单变化和搜索焦点切换会清除旧捕获。键盘选择、Tab、实际替换、描述提示与读屏仍由真实命令候选后端支撑。原配置、素材和字体仍位于v49内置单JAR。

当前候选后端按行索引滚动；原Handle的连续PixelScroll及其他WndScroll窗口还需继续移植。这一阶段不证明所有原菜单行为或全套UI一致。

验证结果：479项JUnit无失败／跳过，其中新增5项覆盖比例、抓点、首尾、翻页、隐藏、窄轨道与浮点截断；29项原来源Python检查通过。首轮新截断实现的中点测试暴露double/float混算使10变9的问题，已按原单精度计算修复，测试预期保持10。

`nativeChat`真实客户端受控回调通过并正常退出，保留25张新截图。新增操作覆盖0.75/GUI2与1.25/GUI4、向上下轨道外拖动、轨道翻页、拖后键盘、缩放取消捕获、搜索焦点释放、短菜单隐藏和继续真实选词。已查看4张截图；超长候选用于故意扩展至视口的压力检查，不作为普通菜单默认宽度。没有把这些回调检查称为物理键盘或中文输入法验收。

704份生产class与安装验证夹具一致；原有393份服务器／网络／数据class保持字节一致，新增两份仅为UI滚动几何类，覆盖于JUnit。34493份内置资源与原包、上一阶段相同，已验收51未改。用户原配置、mods与options按字节恢复。当前外部TCP、全套视觉／输入和其他主要UI仍待完成。

证据：`build/ui-port/ui52-popup-scroll-float-build.log`、`ui52-popup-scroll-source-tests.log`、`ui52-popup-scroll-byte-audit.json`及`popup52-scroll-native-evidence/receipt.json`。失败的取整构建保留在`ui52-popup-scroll-final-build.log`；最终构建及客户端使用修复后的JAR。
