@echo off
rem Compiles the app and the JUnit 5 tests in test\, then runs every test.
cd /d "%~dp0"
if exist out-test rmdir /s /q out-test
mkdir out-test
dir /s /b src\*.java test\*.java > out-test\sources.txt
javac -encoding UTF-8 -d out-test -cp "lib\*" @out-test\sources.txt || exit /b 1
java -jar lib\junit-platform-console-standalone-1.10.2.jar execute -cp "out-test;lib\sqlite-jdbc-3.47.1.0.jar" --scan-classpath --details=tree --disable-banner %*
