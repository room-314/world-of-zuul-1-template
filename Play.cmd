@echo off
setlocal
set "jar=%~dp0target\world-of-zuul-1.0-SNAPSHOT.jar"
if not exist "%jar%" (
    echo Game JAR not found. Run mvn clean verify in the project folder first.
    pause
    exit /b 1
)

set "java=java.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "java=%JAVA_HOME%\bin\java.exe"
"%java%" -jar "%jar%" %*
if errorlevel 1 (
    echo Could not start World of Zuul. Check the error above and use Java 17 or newer.
    pause
    exit /b 1
)
