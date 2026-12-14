#!/usr/bin/env bash
# Запуск программы (Mac / Linux). Перед этим: docker compose up -d и ./build.sh
cd "$(dirname "$0")"
exec java -cp "out:backend/lib/*" bytservice.frontend.BytServiceApp
