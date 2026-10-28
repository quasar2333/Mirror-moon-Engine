# 精炼 UI 开发验证

最新剥离开发进度与协议35见[JX3_EXTRACTION_UI.md](JX3_EXTRACTION_UI.md)。以下保留上一轮自动填充的验证边界。

2026-10-17，2.3.52开发版，协议34。整体UI迁移尚未完成，模型读取保持暂停。本记录更新此前精炼子界面的进度，不表示整版验收或QQ交付。

原CharacterPanel强化页已接入普通职业12栏、藏剑13栏，轻重剑共享精炼进度，左右戒指提示保留各自栏位。进度文字使用原FontScheme及水平/垂直居中。

原AutoSelectDiamond.lua的组合规划替换单一等级近似。按原脚本自动扫描1至6级，以原固定点概率计算单位价值，在16/128容量内寻找达到100%的最低DiamondCost组合。材料不足时保留原高等级优先回退，显示原提示。同等级材料按绑定、小栈、背包/格序取用；非空方案替换原草稿，空方案提示并保留草稿。原填充按钮依剩余数量容量启用，已有100%草稿仍可重新规划。这里不授予尚未实现的原新手折扣资格。

材料行按原2×等级−绑定标记分组，同等级/绑定的不同原物品ID可合并；内部逐来源保留数量与NBT指纹，整组删除不移动真实物品。标题采用STR_DAIMOND_TITLE、STR_NUMBER和非绑定时的STR_DAIMOND_BIND（可交易）。数字明确按原GB18030读取，避免“十”的CA AE字节被当成其他UTF-8字符。确认框使用原Font2/71文字和红色失败率，精炼按钮使用原Text_EBar的Font41。

原依据为AutoSelectDiamond.lua（4111字节，SHA256 94cbcf2fef66b3689daa225a3d66692cb0995a7109d0fbfab7b6c79341a2804c）和DiamondCost.txt（102字节，SHA256 fb64f2a5837d9aa6357a73e9a80052aec5041c69ac3dcee49b39911ba6513226）。table_defs.lua将fCost声明为f；KGUI的GetRow经0x18018b5a0，在0x18018b6b0以movss读float、0x18018b6b7提升double，因此Java使用Float.parseFloat后提升double。JX3Client原常量注册对确认NEVER_BIND=1、BIND_ON_PICKED=3。地址、闭包捕获及证明见handoff/jx3/refining-9976-reference.json。没有启动剑网三或执行Lua；隔离资源读取容器已删除，VM已停止。

验证结果：

- 415项JUnit零失败/错误/跳过，日志ui52-autofill-native-float-build.log；8项新规划测试涵盖组合、来源顺序、回退、原六等级限制、128容量、折扣条件、重复来源和满库存规划。
- 原文、编码与导入相关28项Python测试通过，无跳过；23512份原文件和4份原二进制哈希复核通过。
- refining52-autofill-native-evidence/receipt.json记录23张新实机截图和正常退出，覆盖GUI2/4、原栏位、事务/旧技能、开窗移动/相机、128控件、多等级替换、高阶108/128填充、两种单按钮提示、原富文本、绑定分组和跨原ID整组删除。自动选材期间完整背包/装备NBT、进度、货币保持不变。正常回调验证不等同物理键鼠验收。
- ui52-autofill-runtime-identity.json和byte-audit确认656份发布类、34396份内置UI资源与实测构建一致；5张精炼/成本原表保持字节，11480份既有PNG/TTF未改，129份服务器/网络类与前次33项事务GameTest构建相同。配置/mods/options逐文件恢复一致，已验收51包不变。

开发JAR归档在build/ui-port/refining52-autofill-native-evidence/development-runtime.jar，123779729字节，SHA256 6f837e8ab2453d697ac721fe67bcd2de89aaf9e2824f712fb051d65c068c35bf。构建输入v42-autofill-staging为112231558字节，SHA256 e6211e3453ee07954652a67f94f3cf229a95cb0f812ea3f2718e4ecbbea7525e；资源直接内置单JAR，不需要外置资源包。

本记录当时尚未完成：熔嵌、精炼剥离、装备附魔；原Wnd/Handle/AutoSize、玻璃及逐窗口字体/布局；原失败手续费时机、精力恢复/获取；当前34实际外部TCP及完整17套客户端回归。人物/装备原3D尚未接入。完整迁移继续以JX3_MIGRATION_STATUS.md为准。
