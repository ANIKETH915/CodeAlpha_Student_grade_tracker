@echo off
setlocal EnableExtensions
cd /d "%~dp0"

set "CP=lib\mysql-connector-j-8.4.0.jar"
set "OUT=build\classes"
set "INPUT=dist\input"
set "JAR_NAME=StudentGradeTracker.jar"

echo === Cleaning build dirs ===
if exist build rmdir /s /q build
if exist "%INPUT%" rmdir /s /q "%INPUT%"
mkdir "%OUT%" 2>nul
mkdir "%INPUT%" 2>nul
mkdir dist 2>nul

echo === Compiling sources ===
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "%CP%" -d "%OUT%" @sources.txt
if errorlevel 1 (
  echo Compile FAILED.
  exit /b 1
)

echo === Packaging JAR ===
copy /Y "%CP%" "%INPUT%\mysql-connector-j-8.4.0.jar" >nul
jar --create --file "%INPUT%\%JAR_NAME%" --manifest META-INF\MANIFEST.MF -C "%OUT%" .
if errorlevel 1 (
  echo JAR creation FAILED.
  exit /b 1
)
copy /Y "%INPUT%\%JAR_NAME%" "dist\%JAR_NAME%" >nul
copy /Y database.properties.example "%INPUT%\database.properties.example" >nul
copy /Y docs\RELEASE_NOTES_v1.0.md "dist\RELEASE_NOTES_v1.0.md" >nul

echo.
echo Built: dist\%JAR_NAME%
echo Runtime bundle: %INPUT%\  (JAR + MySQL connector)
echo.
echo To run:
echo   cd dist\input
echo   copy ..\..\database.properties .
echo   java -jar %JAR_NAME%
echo.

if /I "%~1"=="installer" goto installer
echo Tip: run "build.bat installer" to create a Windows package with jpackage.
exit /b 0

:installer
echo === Building Windows installer with jpackage ===
where jpackage >nul 2>&1
if errorlevel 1 (
  echo jpackage not found on PATH. Install a full JDK and retry.
  exit /b 1
)

if exist dist\StudentGradeTracker rmdir /s /q dist\StudentGradeTracker
if exist dist\StudentGradeTracker-Setup.exe del /f /q dist\StudentGradeTracker-Setup.exe

jpackage --type exe --name StudentGradeTracker --app-version 1.0.0 ^
  --input "%INPUT%" --main-jar "%JAR_NAME%" --main-class Main ^
  --dest dist --vendor "Aniketh" --description "Academic Performance Management System" ^
  --win-shortcut --win-menu --win-dir-chooser

if errorlevel 1 (
  echo jpackage FAILED. JAR is still available under dist\.
  exit /b 1
)

echo.
echo Installer / package created under dist\
dir /b dist
exit /b 0
