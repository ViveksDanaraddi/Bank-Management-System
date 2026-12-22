@echo off
setlocal
set "BANK_MODE="
if /i "%~1"=="showcase" set "BANK_MODE=-Dbank.showcase=true"
cd /d "%~dp0"
if exist "C:\Program Files\Java\jdk-17\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-17"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
if not exist "target\Bank-Management-System-0.0.1-SNAPSHOT.jar" (
  call mvnw.cmd -Dmaven.test.skip=true package
  if errorlevel 1 goto error
)
if not defined BANK_PORT set "BANK_PORT=8081"
echo Choose two DIFFERENT temporary passwords when prompted. Use at least 12 characters.
echo Bank will open http://127.0.0.1:%BANK_PORT% after startup. Keep this window open.
echo Press Ctrl+C here to stop.
java -Djava.awt.headless=false -Dbank.open=true %BANK_MODE% -jar "target\Bank-Management-System-0.0.1-SNAPSHOT.jar"
if not errorlevel 1 exit /b 0
:error
pause
