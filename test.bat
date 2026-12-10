@echo off
setlocal
cd /d "%~dp0"
call test_monsters.bat
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp "bin;assets" game.SurvivalTest
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -cp "bin;assets" game.ui.GameSessionTest
