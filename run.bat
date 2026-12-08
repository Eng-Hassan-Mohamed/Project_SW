@echo off
setlocal
cd /d "%~dp0"
REM Runs the GUI using javaw (no background console window), or java when --console is passed.
set "JDK_BIN="
if exist "C:\Program Files\Java\jdk-25\bin\javaw.exe" set "JDK_BIN=C:\Program Files\Java\jdk-25\bin\"
if not defined JDK_BIN if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" set "JDK_BIN=%JAVA_HOME%\bin\"

if /i "%~1"=="--console" (
    "%JDK_BIN%java" -cp "out;lib/*" Main %*
) else (
    start "" "%JDK_BIN%javaw" -cp "out;lib/*" Main %*
)
endlocal