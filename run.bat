@echo off
rem Запуск программы (Windows). Перед этим: docker compose up -d и build.bat
cd /d "%~dp0"
java -cp "out;backend/lib/*" bytservice.frontend.BytServiceApp
if errorlevel 1 pause
