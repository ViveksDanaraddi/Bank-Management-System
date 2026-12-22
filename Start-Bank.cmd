@echo off
cd /d "%~dp0"
if exist "C:\Program Files\Java\jdk-17\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-17"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
if not exist "target\Bank-Management-System-0.0.1-SNAPSHOT.jar" (
  call mvnw.cmd -Dmaven.test.skip=true package
  if errorlevel 1 goto error
)
echo Open http://127.0.0.1:8081 after Spring starts. Press Ctrl+C here to stop.
java -jar "target\Bank-Management-System-0.0.1-SNAPSHOT.jar"
if not errorlevel 1 exit /b 0
:error
pause
