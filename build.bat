@echo off
setlocal enabledelayedexpansion

if exist out rmdir /s /q out
mkdir out\fonts

rem Collect Java source files cleanly without bash (forward slashes avoid javac @argfile escaping).
type nul > out\sources.txt
for /f "delims=" %%f in ('dir /s /b src\*.java test\*.java') do (
    set "p=%%f"
    echo "!p:\=/!">> out\sources.txt
)
javac -encoding UTF-8 -d out @out\sources.txt
if errorlevel 1 (
    del /q out\sources.txt 2>nul
    echo Compilation failed.
    exit /b 1
)
del /q out\sources.txt

copy /y resources\fonts\* out\fonts\ >nul
if errorlevel 1 (
    echo Failed to copy font resources.
    exit /b 1
)

if /i "%~1"=="--build-only" (
    echo Build complete ^(out\ ready with bundled fonts^).
    exit /b 0
)
if /i "%~1"=="--test" (
    java -cp out ArenaTest
    exit /b %errorlevel%
)
if /i "%~1"=="--console" (
    java -cp out arena.game.ConsoleGame
    exit /b %errorlevel%
)

java -cp out arena.ui.ElementalArenaFrame
exit /b %errorlevel%
