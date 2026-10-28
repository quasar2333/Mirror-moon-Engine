# 原字体字形度量与 FreeType 绘制

2026-10-18 后续实现根据显示密度选择字形采样，大字形受原包围盒与图集尺寸限制；已复现并修复Retina上4采样低于实际5像素的问题。见[JX3_FONT_DENSITY_UI.md](JX3_FONT_DENSITY_UI.md)。下文四倍采样记录保留为初次接通阶段的范围。

开发版 2.3.52，完整 UI 未完成；角色／装备 3D 继续搁置，52 未发送。原字体、美术和本轮新增字体运行库继续放在同一个模组 JAR 内。

此前提供器虽已恢复原 em 和基线，英文、数字仍使用 STB 的浮点占位宽度。原字体缓存读取的是 FreeType 加载后 glyphslot.advance，再右移 6 位存入整数缓存。原字体 15 号黑体中，A／B／C 的实际占位为 10／10／11 原像素，0／1 为 8／8；快速 FT_Get_Advance 的结果却是 9.960938、10.781250、8.320313 等值。将快速度量当作已加载字形宽度，会使中英文混排和右对齐逐渐偏离。

现在通过现有 JNA 5.12.1 接入独立 FreeType 2.13.0 C API。布局用原字号对应的已加载字形整数 advance，灰度字形按原 em 与四倍设计画布采样生成，再上传 Minecraft 字体图集。布局度量与光栅采样分别持有字体 face，避免采样倍率改变文字宽度；bitmap_left／bitmap_top 与既有基线对齐配合。实际 UI 中 15 号黑体“ABC01”的宽度应为 23.5，“剑网三”为 22.5。

提供器只识别清单绑定的四份原 TTF，逐字节 SHA-256 校验后读取。原 TTF、字体提供器 JSON、布局、贴图和动画字节保留。字体关闭先销毁两个 face 与字体库，再释放字体内存；重复关闭和关闭后访问均有检查。实际客户端会重载资源并检查原生字体数量以及重新绘制结果。初轮截图曾抓到重载加载层，保留在原验证归档中，不作为文字重绘的视觉证据；补验必须等待加载层退出后再取样。

描边生成底层也已实现并通过真实字体检查：加载轮廓、使用原静态分支中的 round cap=1／bevel join=1，生成外轮廓后光栅化，正文宽度和正文图像不被改变。原字体方案的勾边、投影是需要分别核对的绘制分支，本轮还没有将这些样式接到窗口，不能把底层轮廓测试算作全部阴影／描边已还原。相关 C API 说明见 [FreeType 字形管理](https://freetype.org/freetype2/docs/reference/ft2-glyph_management.html)和[轮廓描边](https://freetype.org/freetype2/docs/reference/ft2-glyph_stroker.html)。

内置运行库取自 Maven Central 的 LWJGL 3.3.2 standalone native 发行文件，但不引入该版 Java 绑定，也不替换 Minecraft 的 LWJGL 3.3.1。清单绑定各平台库的来源与校验值，使用前从模组 classpath 校验、解压至系统临时目录加载；可选资源包不能覆盖被加载的原生代码。Mac x64／arm64、Windows x64／x86／arm64、Linux x64／arm32／arm64 共八个库已检查哈希和架构；当前实际执行验收的平台仅为 macOS arm64。FreeType 版权声明及完整许可内置于 `native/freetype/notice.txt` 与 `licenses/`。本项目使用 FreeType：Portions of this software are copyright (c) 1996-2023 The FreeType Project (www.freetype.org). All rights reserved.

来源与归档清单分别记录在 `build/ui-port/ui52-native-font-source.json` 和 `ui52-freetype-pack.json`。本轮 534 项 JUnit 与 85 项来源／归档检查已通过，均无跳过项。六组客户端回归与最终保持探针界面的重载补验通过，主要记录 254 张、最终补验 20 张，已查看 10 张选定样本；另保留一次 20 张中间记录。初轮加载层截图和中间已关探针的游戏画面均不作为目标探针的视觉证据。最终可见探针截图保存在 `font52-native-reload-held-evidence/`。729 个生产 class 与两次安装夹具匹配，其中旧 712 个 class 全部不变，仅新增 17 个字体相关 class；34657 份旧运行资源不变，仅新增 13 份字体后端资源。旧服务端逻辑未变，保留上轮 55 项 Forge 历史检查，本轮没有重跑。客户端全部退出，配置、选项和模组逐字节恢复。记录见 `ui52-native-font-byte-audit.json`、`font52-native-renderer-evidence/` 和 `handoff/jx3/native-font-9976-reference.json`。

原勾边／投影样式接线、独立 FontScale、完整竖向字形与富文本行为、全部父级点缩放／DPI及原引擎版本等价仍未证明。布局辅助标签遮挡、其他主要界面与业务、完整视觉以及物理键鼠／输入法／当前外部 TCP 验收仍需继续；本轮字体接入不代表完整 UI 已还原。
