@echo off
setlocal
rem 双击时先进入项目根目录，确保能找到项目自带的 Gradle
pushd "%~dp0"
if errorlevel 1 (
    echo Cannot open the project folder.
    pause
    exit /b 1
)

call gradlew.bat buildAll
set "result=%ERRORLEVEL%"
if "%result%"=="0" (
    echo Basic installers:    "%CD%\build\releases\basic"
    echo Combined installers: "%CD%\build\releases\combined"
) else (
    echo Build failed. Check the errors above.
)
popd
rem 保留窗口供查看结果，退出时仍返回真实的构建状态
pause
exit /b %result%
