@echo off
setlocal
cd /d "%~dp0"
call build.bat test
if errorlevel 1 exit /b 1
java -cp "bin;assets" monsters.MonsterSandboxDemo
