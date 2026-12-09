@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
if not exist bin mkdir bin
type nul > sources.txt
for /r src %%f in (*.java) do (
  set "p=%%f"
  set "p=!p:\=/!"
  echo "!p!">> sources.txt
)
for /r tests %%f in (*.java) do (
  set "p=%%f"
  set "p=!p:\=/!"
  echo "!p!">> sources.txt
)
javac --release 11 -encoding UTF-8 -d bin @sources.txt
if errorlevel 1 (
  del sources.txt
  exit /b 1
)
del sources.txt
java -Djava.awt.headless=true -cp "bin;assets" monsters.MonsterSystemTest
