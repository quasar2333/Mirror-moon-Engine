@echo off
chcp 65001 >nul
setlocal
pushd "%~dp0"
if not exist "local-jx3\jx3-ui-local.zip" goto MissingArt
if not exist "run-forge\resourcepacks" mkdir "run-forge\resourcepacks"
copy /b /y "local-jx3\jx3-ui-local.zip" "run-forge\resourcepacks\jx3-ui-local.zip" >nul
if not exist "run-forge\options.txt" (
    >"run-forge\options.txt" echo lang:zh_cn
    >>"run-forge\options.txt" echo guiScale:3
    >>"run-forge\options.txt" echo resourcePacks:["vanilla","file/jx3-ui-local.zip"]
)
echo 使用 Java 17 启动独立开发目录 run-forge，不修改其他游戏实例。
echo 如果原资源没有显示，请在游戏的资源包菜单启用 jx3-ui-local.zip。
call gradlew.bat runClient --no-daemon --max-workers=2
set "jx3RunExit=%errorlevel%"
popd
pause
exit /b %jx3RunExit%
:MissingArt
echo 缺少本机生成的 local-jx3\jx3-ui-local.zip。
echo 请先按 先看这里-新电脑接手.md 下载和提取素材，再启动原 UI。
echo 现在仍可双击 检查构建.cmd 继续做源码开发。
popd
pause
exit /b 2
