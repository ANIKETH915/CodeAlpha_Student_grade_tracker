@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

set "CP=lib\mysql-connector-j-8.4.0.jar"
set "CLASSES=build\classes"
set "RELEASE=release"
set "JAR_NAME=StudentGradeTracker.jar"

echo ==========================================================
echo Student Grade Tracker - Professional Build System
echo ==========================================================
echo.

echo === Cleaning build and release folders ===
if exist build rmdir /s /q build
if exist "%RELEASE%" rmdir /s /q "%RELEASE%"
if exist dist rmdir /s /q dist
mkdir "%CLASSES%" 2>nul
mkdir "%RELEASE%" 2>nul
mkdir "%RELEASE%\lib" 2>nul

echo === Compiling Java sources ===
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "%CP%" -d "%CLASSES%" @sources.txt
if errorlevel 1 (
  echo [ERROR] Compilation failed.
  if exist sources.txt del sources.txt 2>nul
  exit /b 1
)
if exist sources.txt del sources.txt 2>nul
echo [SUCCESS] Source files compiled successfully.

echo === Packaging fat JAR (embedding MySQL driver) ===
if exist build\temp_extract rmdir /s /q build\temp_extract
mkdir build\temp_extract 2>nul
cd build\temp_extract
jar -xf ..\..\%CP%
if errorlevel 1 (
  echo [ERROR] Failed to extract MySQL JDBC connector.
  cd ..\..
  exit /b 1
)
del /f /q META-INF\MANIFEST.MF 2>nul
del /f /q META-INF\*.SF 2>nul
del /f /q META-INF\*.RSA 2>nul
del /f /q META-INF\*.DSA 2>nul
cd ..\..
xcopy /E /Y /I build\temp_extract build\classes >nul
if errorlevel 1 (
  echo [ERROR] Failed to merge MySQL driver classes.
  exit /b 1
)
rmdir /s /q build\temp_extract 2>nul

jar --create --file "%RELEASE%\%JAR_NAME%" --manifest META-INF\MANIFEST.MF -C "%CLASSES%" .
if errorlevel 1 (
  echo [ERROR] JAR packaging failed.
  exit /b 1
)
echo [SUCCESS] Runnable fat JAR packaged at %RELEASE%\%JAR_NAME%

echo === Copying release assets ===
if exist "%CP%" (
  copy /Y "%CP%" "%RELEASE%\lib\mysql-connector-j-8.4.0.jar" >nul
  echo [SUCCESS] Copied MySQL connector dependency to %RELEASE%\lib\
) else (
  echo [ERROR] MySQL connector not found at %CP%
  exit /b 1
)

echo === Generating run.bat ===
(
echo @echo off
echo title Student Grade Tracker
echo java -jar StudentGradeTracker.jar
echo if errorlevel 1 ^(
echo     echo.
echo     echo Application terminated with an error or Java is not installed/configured.
echo     pause
echo ^)
) > "%RELEASE%\run.bat"
echo [SUCCESS] Generated %RELEASE%\run.bat

echo.
echo === Build Complete ===
echo Release folder generated successfully under: %RELEASE%\
echo.

if /I "%~1"=="installer" goto installer
echo Tip: Run "build.bat installer" to package a Windows EXE installer with jpackage.
exit /b 0

:installer
echo === Checking dependencies for jpackage installer ===
where jpackage >nul 2>&1
if errorlevel 1 (
  echo [ERROR] jpackage not found on PATH. Please ensure a JDK ^(version 21+^) is installed and on your PATH.
  exit /b 1
)

set "WIX_FOUND=false"
where light >nul 2>&1
if errorlevel 0 set "WIX_FOUND=true"

where candle >nul 2>&1
if errorlevel 1 set "WIX_FOUND=false"

if "%WIX_FOUND%"=="true" goto wix_ok

if exist "C:\Program Files (x86)\WiX Toolset v3.11\bin\light.exe" goto wix_standard_found
goto wix_missing

:wix_standard_found
set "PATH=%PATH%;C:\Program Files (x86)\WiX Toolset v3.11\bin"
set "WIX_FOUND=true"
echo [INFO] Found WiX Toolset at standard path: C:\Program Files (x86)\WiX Toolset v3.11\bin
goto wix_ok

:wix_missing
echo =======================================================================
echo [WARNING] WiX Toolset v3.x is missing.
echo.
echo WiX Toolset is required by jpackage to generate a Windows installer EXE.
echo You can download the WiX Toolset installer from:
echo   https://wixtoolset.org/releases/
echo   (Note: jpackage requires WiX Toolset v3.x, NOT v4.x/v5.x)
echo.
echo Once installed, add the WiX 'bin' folder to your system PATH and retry.
echo.
echo The portable release is still fully available under release\
echo =======================================================================
exit /b 1

:wix_ok

echo [INFO] WiX Toolset found. Proceeding with jpackage installer build...

mkdir dist 2>nul
jpackage --type exe --name StudentGradeTracker --app-version 1.0.0 ^
  --input "%RELEASE%" --main-jar "%JAR_NAME%" --main-class Main ^
  --dest dist --vendor "Aniketh" --description "Academic Performance Management System" ^
  --win-shortcut --win-menu --win-dir-chooser

if errorlevel 1 (
  echo [ERROR] jpackage execution failed.
  exit /b 1
)

echo.
echo [SUCCESS] Windows Installer created: dist\StudentGradeTracker-Setup.exe
exit /b 0

