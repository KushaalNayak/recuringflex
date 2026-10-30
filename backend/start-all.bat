@echo off
REM ============================================================
REM  RecurringFlex Backend Startup (Windows)
REM  Starts: Eureka -> Gateway -> User -> Subscription -> Payment
REM ============================================================
setlocal
cd /d "%~dp0"

echo [1/5] Starting Eureka Server (port 8761)...
start "EUREKA-SERVER" cmd /k "cd /d %CD% && java -jar eureka-server\target\eureka-server-1.0.0.jar"
timeout /t 15 /nobreak >nul

echo [2/5] Starting API Gateway (port 8080)...
start "API-GATEWAY" cmd /k "cd /d %CD% && java -jar api-gateway\target\api-gateway-1.0.0.jar"
timeout /t 20 /nobreak >nul

echo [3/5] Starting User Service (port 8081)...
start "USER-SERVICE" cmd /k "cd /d %CD% && java -jar user-service\target\user-service-1.0.0.jar"

echo [4/5] Starting Subscription Service (port 8082)...
start "SUBSCRIPTION-SERVICE" cmd /k "cd /d %CD% && java -jar subscription-service\target\subscription-service-1.0.0.jar"

echo [5/5] Starting Payment Service (port 8083)...
start "PAYMENT-SERVICE" cmd /k "cd /d %CD% && java -jar payment-service\target\payment-service-1.0.0.jar"

echo.
echo All services launching. Eureka dashboard: http://localhost:8761
echo API Gateway      : http://localhost:8080
echo.
endlocal