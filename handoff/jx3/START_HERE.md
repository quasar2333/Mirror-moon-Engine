# 接手步骤

## 工程和当前状态

沿用 Minecraft 1.20.1、Forge 47.4.10、Java 17、模组2.3.13。代码已有真实服务器数据连接，不能退回演示按钮或假数据。当前功能和缺口见 [验收与下一步](验收与下一步.md)；机器可读状态见 [status.json](status.json)。

GitHub 只上传代码和资料。本机提取的原图片、字体、Lua、INI、UITex、PSS、Mesh、生成的资源包和游戏客户端 DLL 均不上传。`local-jx3/` 和原测试样本已加入忽略规则。

## 可以立即做的源码工作

设置 `JAVA_HOME` 指向新电脑的 Java17，运行：

```text
gradlew.bat test build --no-daemon --max-workers=2
```

或双击 `检查构建.cmd`。模组输出在 `build/libs/mirror_moon_engine-2.3.13.jar`。没有原资源时，可编译和开发后端；不要将回退的旧界面当成原 UI 验收结果。

此仓库没有旧电脑的 Gradle 缓存和 `D:/mcmoding` 运行时，首次联网获取正常开发依赖。不要照抄旧电脑日志中的绝对路径，也不需要复制几十GB剑网三快照。

## 在新电脑提取原资源

需要64位 Windows、64位 Python3，以及本机已下载的剑网三文件。先暂停会继续写文件的启动器，使用可读取的客户端目录；不必为已有 UI 文件等所有地图/角色包下载完。

客户端根目录应能找到 `PakV4/` 和 `bin/zhcn_hd/bin64/`。以下 `E:\Game\JX3` 是示例，替换为实际路径。

```text
python -m pip install -r scripts/requirements-jx3-import.txt
python scripts/read_jx3_snapshot.py --snapshot "E:\Game\JX3" --paths handoff/jx3/required-ui-paths.txt --output local-jx3/extracted
python scripts/rebuild_jx3_ui.py --source local-jx3/extracted --client-version "本机实际版本号" --output local-jx3/jx3-ui-local.zip
```

`--snapshot` 可以指已经下载到本机、已暂停更新的可读客户端目录或自己的稳定副本。工具只读取指定文件，不控制下载、不执行原 Lua、不把客户端 DLL 放入模组。字体及部分配置会从客户端松散文件读取。没有得到的文件会列为 `NOT PRESENT`；已有不同文件不覆盖，使用新的输出目录保留版本。

参考客户端是 **1.5.0.9976**。`resource-reference-manifest.json` 保存必需文件路径和参考哈希；若新客户端版本有差异，生成工具会记录变化，接手者须重新核对 INI/UITex 和游戏画面。不能把旧版的通过结论直接用于新版资源。

不要求自行猜测包文件名或手动删游戏包。需要补可选头像/门派背景时使用 `optional-ui-paths.txt`，研究方向/范围模型时使用 `research-ui-paths.txt`；它们与最低运行清单分开。

第12阶段重建工具会从本机原ChatPanel_Data.lua静态取运行默认值。原文件已经在最低清单中，不增加完整客户端下载量。旧包不含这份元数据，保留兼容旧布局；请在新电脑重新生成包，详见[原运行布局与输入验证](原运行布局与输入验证.md)。

## 恢复原测试样本

先从本机客户端按 `fixture-ui-paths.txt` 提取样本，再执行：

```text
python scripts/read_jx3_snapshot.py --snapshot "E:\Game\JX3" --paths handoff/jx3/fixture-ui-paths.txt --output local-jx3/extracted
python scripts/restore_jx3_fixtures.py --source local-jx3/extracted
gradlew.bat test --no-daemon --max-workers=2
python -m unittest discover -s scripts -p "test_*jx3*.py" -v
```

恢复脚本核对 [fixture-manifest.json](fixture-manifest.json) 中的原哈希，再保存到被Git忽略的位置。版本或哈希不匹配会拒绝，不会伪造参考样本。没下载原样本时的跳过检查不能当作成功验收。

## 进入游戏检查

双击 `启动开发.cmd`；它把本机生成的资源包放入独立的 `run-forge/resourcepacks/`。已有 `options.txt` 不覆盖；如果原 UI 没显示，在游戏资源包菜单启用 `jx3-ui-local.zip`。

新建测试世界，检查 E背包、C角色、P技能、T聊天。按键冲突到控制设置查看。实际物品、装备、金钱和技能来自存档，普通开发启动不会生成演示物品。部分界面/布局和完整特效仍待迁移。

客户服务器回归：

```text
gradlew.bat runGameTestServer -PrpgCustomerTests --no-daemon --max-workers=2
```

生产检查驱动可以编译：

```text
gradlew.bat feedbackFixtureJar -PrpgProductionValidation
```

实际常规安装版的旧电脑检查已保留结果；这里没有上传官方游戏库、常规模组二进制或旧电脑缓存。新电脑还需建立自己的普通 Forge 测试实例，不能仅用 `runClient` 代替安装版验收。

## 可选：继续第11阶段静态材质研究

普通背包等开发仍使用上面的最低资源清单，不需要先获得这些可选文件。

```text
python scripts/read_jx3_snapshot.py --snapshot "E:\Game\JX3" --paths handoff/jx3/material-research-paths.txt --output local-jx3/extracted
python scripts/rebuild_jx3_ui.py --source local-jx3/extracted --client-version "本机实际版本号" --include-material-research --output local-jx3/jx3-ui-local.zip
```

材质原文件回归还需将 `JX3_MATERIAL_RESOURCES` 指向本机提取目录，再运行Java/Python测试。PowerShell设置示例：

```powershell
$env:JX3_MATERIAL_RESOURCES = (Resolve-Path 'local-jx3/extracted').Path
```

这组测试针对9976参考文件；新版结构/数量变化需研究后调整，不能自动算失败或通过。未设置原文件目录会明确跳过。工具已验证静态参数读取，完整shader、动画和技能范围仍未实现。详见 [第11阶段资料](材质读取与验证.md)。

## 给新电脑上的助手

直接将 [给接手助手.txt](给接手助手.txt) 的内容发送给它，并让它在本仓库目录工作。不需要重新讲一遍此前聊天。
