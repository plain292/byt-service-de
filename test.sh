#!/usr/bin/env bash
# Автоматические тесты (JUnit 4). Не требуют базы данных. Mac / Linux.
set -e
cd "$(dirname "$0")"
mkdir -p backend/lib-test out-test
JUNIT=backend/lib-test/junit-4.13.2.jar
HAMCREST=backend/lib-test/hamcrest-core-1.3.jar
[ -f "$JUNIT" ] || curl -fL -o "$JUNIT" https://repo1.maven.org/maven2/junit/junit/4.13.2/junit-4.13.2.jar
[ -f "$HAMCREST" ] || curl -fL -o "$HAMCREST" https://repo1.maven.org/maven2/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar
rm -rf out-test && mkdir out-test
find backend/src frontend/src backend/test -name '*.java' > out-test/sources.txt
javac -encoding UTF-8 -cp "$JUNIT:$HAMCREST" -d out-test @out-test/sources.txt
cp -r backend/data out-test/data
java -cp "out-test:$JUNIT:$HAMCREST" org.junit.runner.JUnitCore \
  bytservice.backend.StatisticsServiceTest bytservice.backend.RequestValidatorTest \
  bytservice.backend.DataStoreTest bytservice.backend.QrCodeTest bytservice.backend.RepositoryIntegrationTest
