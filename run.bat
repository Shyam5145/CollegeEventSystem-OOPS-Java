@echo off
rem Windows:  run.bat            (Swing GUI)
rem           run.bat --console  (original console app)
rem           run.bat --demo     (multithreading demo)
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out -sourcepath src src\gui\GuiMain.java src\main\Main.java || exit /b 1
java -cp "out;lib\*" gui.GuiMain %*
