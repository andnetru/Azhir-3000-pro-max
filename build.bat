@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat --no-daemon clean build %*
if errorlevel 1 exit /b 1
python tools\split.py build\libs\Vines-1.7.0-r16.jar build\release
if errorlevel 1 exit /b 1
echo Done. See build\release for the two JARs.



