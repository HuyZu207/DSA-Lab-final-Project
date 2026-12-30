@echo off
setlocal
pushd "%~dp0" || exit /b 1

set "DSA_JDK_BIN=%LOCALAPPDATA%\Programs\dsa-java\jdk\bin"
if exist "%DSA_JDK_BIN%\javac.exe" if exist "%DSA_JDK_BIN%\java.exe" goto build

if defined JAVA_HOME (
    set "DSA_JDK_BIN=%JAVA_HOME%\bin"
    if exist "%JAVA_HOME%\bin\javac.exe" if exist "%JAVA_HOME%\bin\java.exe" goto build
)

set "DSA_JDK_BIN="
for %%I in (javac.exe) do if not "%%~$PATH:I"=="" set "DSA_JDK_BIN=%%~dp$PATH:I"
if defined DSA_JDK_BIN if exist "%DSA_JDK_BIN%\java.exe" goto build

echo JDK 17 or newer is required. Install a JDK and set JAVA_HOME.
echo See REQUIREMENTS.md for the Windows setup.
popd
exit /b 1

:build
if not exist "out" mkdir "out"
"%DSA_JDK_BIN%\javac.exe" --release 17 -encoding UTF-8 -sourcepath src -d out src\Main.java
if errorlevel 1 (
    echo Build failed. Verify that the selected JDK is version 17 or newer.
    "%DSA_JDK_BIN%\javac.exe" -version
    popd
    exit /b 1
)

"%DSA_JDK_BIN%\java.exe" -cp out Main %*
set "DSA_EXIT=%ERRORLEVEL%"
popd
exit /b %DSA_EXIT%
