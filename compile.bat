@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
REM Compiles all Java files into the "out" folder using JDK 25 (or PATH fallback).
set "JDK_BIN="
if exist "C:\Program Files\Java\jdk-25\bin\javac.exe" set "JDK_BIN=C:\Program Files\Java\jdk-25\bin\"
if not defined JDK_BIN if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JDK_BIN=%JAVA_HOME%\bin\"

if not exist out mkdir out
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
    set "p=%%f"
    set "p=!p:\=/!"
    echo "!p!">> sources.txt
)

"%JDK_BIN%javac" -encoding UTF-8 -d out @sources.txt
set "ERR=%errorlevel%"
del sources.txt
if not "%ERR%"=="0" (
    echo Compile FAILED.
    exit /b %ERR%
)
if exist "src\resources" (
    if not exist "out\resources" mkdir "out\resources"
    xcopy /E /Y /Q "src\resources\*" "out\resources\" >nul
)
echo Compile OK.
endlocal
