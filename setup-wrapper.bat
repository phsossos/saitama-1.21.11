@echo off
setlocal
set "PROJECT_DIR=%~dp0"
set "WRAPPER_DIR=%TEMP%\saitama-wrapper"

if not exist "%WRAPPER_DIR%" mkdir "%WRAPPER_DIR%"
pushd "%WRAPPER_DIR%"
>settings.gradle echo rootProject.name = 'wrapper-bootstrap'
>build.gradle echo // temporary wrapper bootstrap project

gradle wrapper --gradle-version 9.2.1
if errorlevel 1 (
    echo.
    echo Could not generate the Gradle Wrapper. Check that Gradle is installed and available in PATH.
    popd
    pause
    exit /b 1
)
popd

if not exist "%PROJECT_DIR%gradle\wrapper" mkdir "%PROJECT_DIR%gradle\wrapper"
copy /Y "%WRAPPER_DIR%\gradlew.bat" "%PROJECT_DIR%" >nul
if errorlevel 1 goto :copy_failed
copy /Y "%WRAPPER_DIR%\gradlew" "%PROJECT_DIR%" >nul
if errorlevel 1 goto :copy_failed
copy /Y "%WRAPPER_DIR%\gradle\wrapper\gradle-wrapper.jar" "%PROJECT_DIR%gradle\wrapper\" >nul
if errorlevel 1 goto :copy_failed

echo.
echo Gradle Wrapper installed. Next run: gradlew.bat build
pause
exit /b 0

:copy_failed
echo Failed while copying Gradle Wrapper files.
pause
exit /b 1
