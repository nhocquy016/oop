@echo off
cd /d "%~dp0"
if not exist bin mkdir bin
type nul > sources.txt
for /r src %%f in (*.java) do @echo "%%f">> sources.txt
for /r tests %%f in (*.java) do @echo "%%f">> sources.txt
javac --release 11 -encoding UTF-8 -d bin @sources.txt
if errorlevel 1 (
  del sources.txt
  pause
  exit /b 1
)
del sources.txt
java -Djava.awt.headless=true -cp "bin;assets" game.ui.UiSmokeTest previews
pause
