@rem
@rem Gradle startup script for Windows
@rem

@if "%DEBUG%"=="" @echo off
@rem Set local scope for the variables with windows NT shell
if "%OS%"=="Windows_NT" setlocal

set DEFAULT_JVM_OPTS="-Xmx64m"

set APP_HOME=%DIRNAME%

set APP_JAR=gradle\wrapper\gradle-wrapper.jar
set GRADLE_APP_MAIN_CLASS=org.gradle.wrapper.GradleWrapperMain

if not defined JAVA_HOME (
  set "JAVA_HOME=%ProgramFiles%\Java\jdk-21"
)

if exist "%JAVA_HOME%\bin\java.exe" (
  set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVA_EXE=java"
)

"%JAVA_EXE%" %DEFAULT_JVM_OPTS% -classpath "%APP_HOME%\%APP_JAR%" %GRADLE_APP_MAIN_CLASS% %*

endlocal
