#!/bin/sh
# Compiles the app and the JUnit 5 tests in test/, then runs every test.
cd "$(dirname "$0")" && rm -rf out-test && mkdir -p out-test \
 && find src test -name '*.java' > out-test/sources.txt \
 && javac -encoding UTF-8 -d out-test -cp "lib/*" @out-test/sources.txt \
 && java -jar lib/junit-platform-console-standalone-1.10.2.jar execute \
      -cp "out-test:lib/sqlite-jdbc-3.47.1.0.jar" --scan-classpath --details=tree --disable-banner "$@"
