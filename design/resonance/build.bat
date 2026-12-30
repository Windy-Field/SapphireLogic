@echo off
setlocal
pushd "%~dp0..\.."
if exist ".tools\jdk-25\bin\java.exe" set "JAVA_HOME=%CD%\.tools\jdk-25"
call gradlew.bat buildEditions check verifyResonance %*
if errorlevel 1 goto failed
python -B "design\resonance\atlas\export.py"
if errorlevel 1 goto failed
popd
exit /b 0

:failed
popd
exit /b 1
