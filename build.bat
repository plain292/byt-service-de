@echo off
rem Сборка проекта (Windows). Нужна Java JDK 17 или новее.
chcp 65001 >nul
cd /d "%~dp0"
set DRIVER_VERSION=8.4.0
set DRIVER=backend\lib\mysql-connector-j-%DRIVER_VERSION%.jar
if not exist "%DRIVER%" (
  echo Скачиваю драйвер MySQL для Java - один раз...
  if not exist backend\lib mkdir backend\lib
  curl.exe -fL -o "%DRIVER%" "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/%DRIVER_VERSION%/mysql-connector-j-%DRIVER_VERSION%.jar"
  if errorlevel 1 goto error
)
if exist out rmdir /s /q out
mkdir out
dir /s /b backend\src\*.java frontend\src\*.java > out\sources.txt
javac -encoding UTF-8 -d out @out\sources.txt
if errorlevel 1 goto error
echo Сборка завершена. Запуск: run.bat
goto end
:error
echo ОШИБКА: сборка не удалась. Проверьте, что установлена Java JDK 17+ (java -version, javac -version).
:end
pause
