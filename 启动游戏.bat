@echo off
setlocal
cd /d "%~dp0"
title 贪吃蛇大冒险
echo ==========================================
echo   贪吃蛇大冒险 - 一键启动（自动编译并运行）
echo ==========================================
echo.
echo [1/2] 正在编译源代码...
if not exist out mkdir out
javac -encoding UTF-8 -d out src\Main.java src\entity\*.java src\game\*.java src\view\*.java src\util\*.java
if errorlevel 1 goto compileFail
echo [2/2] 编译成功，正在启动游戏，稍等片刻...
echo.
java -cp out Main
if errorlevel 1 goto runFail
goto end

:compileFail
echo.
echo [失败] 编译出错：请确认安装的是 JDK（不只是 JRE），且 javac 命令可用。
echo 可在本窗口输入 javac -version 检查；若没有安装 JDK，请先安装 JDK 8 或更高版本。
pause
goto end

:runFail
echo.
echo [失败] 游戏启动出错，请把本窗口的错误信息截图反馈。
pause

:end
endlocal
