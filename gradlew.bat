@echo off
@rem Gradle wrapper launch script (Windows) — invokes the bundled wrapper jar.
setlocal
set APP_HOME=%~dp0
set APP_HOME=%APP_HOME:~0,-1%

if defined JAVA_HOME set "JAVA_CMD=%JAVA_HOME%\bin\java"
if not defined JAVA_HOME set "JAVA_CMD=java"

where %JAVA_CMD% >NUL 2>&1 || (echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH. & exit /b 1)

%JAVA_CMD% -classpath "%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
