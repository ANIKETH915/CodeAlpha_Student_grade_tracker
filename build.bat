@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

set "CP=lib\sqlite-jdbc-3.42.0.0.jar"
set "BUILD_DIR=build"
set "CLASSES=build\classes"
set "JAR_NAME=Student_Grade_Tracker.jar"

echo ==========================================================
echo Student Grade Tracker - Build System
echo ==========================================================
echo.

echo === Cleaning build outputs ===
if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%"
if exist release rmdir /s /q release
if exist out rmdir /s /q out
if exist dist rmdir /s /q dist
mkdir "%CLASSES%" 2>nul

echo === Compiling Java sources ===
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "%CP%" -d "%CLASSES%" @sources.txt
if errorlevel 1 (
  echo [ERROR] Compilation failed.
  if exist sources.txt del sources.txt 2>nul
  if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%" 2>nul
  exit /b 1
)
if exist sources.txt del sources.txt 2>nul
echo [SUCCESS] Source files compiled successfully.

echo === Packaging fat JAR (embedding SQLite driver) ===
if exist build\temp_extract rmdir /s /q build\temp_extract
mkdir build\temp_extract 2>nul
cd build\temp_extract
jar -xf ..\..\%CP%
if errorlevel 1 (
  echo [ERROR] Failed to extract SQLite JDBC connector.
  cd ..\..
  if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%" 2>nul
  exit /b 1
)
del /f /q META-INF\MANIFEST.MF 2>nul
del /f /q META-INF\*.SF 2>nul
del /f /q META-INF\*.RSA 2>nul
del /f /q META-INF\*.DSA 2>nul
cd ..\..
xcopy /E /Y /I build\temp_extract build\classes >nul
if errorlevel 1 (
  echo [ERROR] Failed to merge SQLite driver classes.
  if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%" 2>nul
  exit /b 1
)
rmdir /s /q build\temp_extract 2>nul

if exist "%JAR_NAME%" del /f /q "%JAR_NAME%" 2>nul
jar --create --file "%JAR_NAME%" --manifest META-INF\MANIFEST.MF -C "%CLASSES%" .
if errorlevel 1 (
  echo [ERROR] JAR packaging failed.
  if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%" 2>nul
  exit /b 1
)
echo [SUCCESS] Standalone executable JAR created at %JAR_NAME%

echo === Cleaning temporary build folder ===
if exist "%BUILD_DIR%" rmdir /s /q "%BUILD_DIR%" 2>nul
echo [SUCCESS] Cleaned build artifacts directory.

echo.
echo === Build Complete ===
echo Application JAR ready at: %JAR_NAME%
echo Run with: java -jar %JAR_NAME%
echo.
exit /b 0
