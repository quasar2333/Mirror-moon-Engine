@echo off
chcp 65001 >nul
setlocal
pushd "%~dp0"
echo 使用 Java 17 检查源码并构建。首次需要下载 Gradle、Forge 和 Minecraft 开发依赖。
echo 原剑网三素材不随仓库上传；缺少原样本的测试会明确跳过。
call gradlew.bat test build --no-daemon --max-workers=2
set "jx3BuildExit=%errorlevel%"
if not "%jx3BuildExit%"=="0" echo 构建失败，请保留上方错误输出，查看 先看这里-新电脑接手.md。
if "%jx3BuildExit%"=="0" echo 模组文件位于 build\libs\mirror_moon_engine-2.3.13.jar。
popd
pause
exit /b %jx3BuildExit%
