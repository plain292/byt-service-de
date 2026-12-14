#!/usr/bin/env bash
# Сборка проекта (Mac / Linux). Нужна только Java (JDK 17 или новее).
set -e
cd "$(dirname "$0")"

DRIVER_VERSION=8.4.0
DRIVER="backend/lib/mysql-connector-j-${DRIVER_VERSION}.jar"

if [ ! -f "$DRIVER" ]; then
  echo "Скачиваю драйвер MySQL для Java (один раз)..."
  mkdir -p backend/lib
  curl -fL -o "$DRIVER" \
    "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/${DRIVER_VERSION}/mysql-connector-j-${DRIVER_VERSION}.jar"
fi

rm -rf out
mkdir -p out
find backend/src frontend/src -name '*.java' > out/sources.txt
javac -encoding UTF-8 -d out @out/sources.txt
echo "Сборка завершена. Запуск: ./run.sh"
