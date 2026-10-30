@echo off
REM Rebuild all backend microservices with the Maven wrapper
setlocal
cd /d "%~dp0"
call mvnw.cmd clean package -DskipTests
if %errorlevel%==0 (
  echo.
  echo BUILD SUCCESS - run start-all.bat to launch the services
) else (
  echo.
  echo BUILD FAILED
)
endlocal