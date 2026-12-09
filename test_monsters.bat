@echo off
setlocal
cd /d "%~dp0"
call build.bat test
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp "bin;assets" monsters.MonsterSystemTest
