@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
set "JDK_BIN="
if exist "C:\Program Files\Java\jdk-25\bin\javac.exe" set "JDK_BIN=C:\Program Files\Java\jdk-25\bin\"
if not defined JDK_BIN if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JDK_BIN=%JAVA_HOME%\bin\"

call compile.bat
if not "%errorlevel%"=="0" exit /b %errorlevel%

if not exist out_tests mkdir out_tests
"%JDK_BIN%javac" -encoding UTF-8 -cp out -d out_tests tests\InMemoryFakes.java tests\TestRunner.java
if not "%errorlevel%"=="0" (
    echo Test compile FAILED.
    exit /b %errorlevel%
)

"%JDK_BIN%java" -cp "out;out_tests" TestRunner
set "ERR=%errorlevel%"
exit /b %ERR%
endlocal
