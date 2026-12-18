@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo [1/2] Compiling Java sources...
if not exist out mkdir out
javac -encoding UTF-8 -d out src\chat\*.java
if errorlevel 1 (
    echo.
    echo Compilation failed! Please make sure JDK 11+ is installed.
    pause
    exit /b 1
)
echo [2/2] Starting Messenger Web Chat Server...
java -cp out chat.ChatWebServer 8080 --open
pause
