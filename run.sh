#!/bin/sh
# ./run.sh            Swing GUI
# ./run.sh --console  original console app
# ./run.sh --demo     multithreading demo
cd "$(dirname "$0")" && mkdir -p out && javac -encoding UTF-8 -d out -sourcepath src src/gui/GuiMain.java src/main/Main.java && java -cp "out:lib/*" gui.GuiMain "$@"
