#!/bin/sh
set -e

# Clear any global JAVA_TOOL_OPTIONS that would force high memory on all 5 unified microservices
unset JAVA_TOOL_OPTIONS
unset _JAVA_OPTIONS

# Defaults for mail service
export MAIL_ENABLED="${MAIL_ENABLED:-true}"
export MAIL_HOST="${MAIL_HOST:-smtp.gmail.com}"
export MAIL_PORT="${MAIL_PORT:-587}"
export GMAIL_USERNAME="${GMAIL_USERNAME:-klciie909@gmail.com}"
export GMAIL_APP_PASSWORD="${GMAIL_APP_PASSWORD:-hdpzyvudbynyqfsp}"
export MAIL_FROM="${MAIL_FROM:-klciie909@gmail.com}"
export MAIL_FROM_NAME="${MAIL_FROM_NAME:-RecurringFlex}"

JVM_COMMON="-XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss256k -Djava.net.preferIPv4Stack=true"

# If a single service is requested (for multi-service deployment)
if [ "$JAR_MODULE" != "all" ] && [ -n "$JAR_MODULE" ]; then
    echo "[RecurringFlex] Starting single service: $JAR_MODULE on port ${PORT:-$APP_PORT}..."
    exec java $JVM_COMMON -Xms32m -Xmx256m -jar "/app/${JAR_MODULE}.jar" --server.port="${PORT:-$APP_PORT}"
fi

echo "=========================================================="
echo " Starting RecurringFlex Backend in Unified Mode (Railway) "
echo "=========================================================="

GATEWAY_PORT="${PORT:-8080}"
unset PORT

mkdir -p /app/logs

echo "--> [1/5] Starting Eureka Server on port 8761..."
java $JVM_COMMON -Xms16m -Xmx32m -XX:MaxMetaspaceSize=40m -jar /app/eureka-server.jar --server.port=8761 > /app/logs/eureka.log 2>&1 &

echo "--> Waiting 4s for Eureka Server..."
sleep 4

echo "--> [2/5] Starting User Service on port 8081..."
java $JVM_COMMON -Xms28m -Xmx64m -XX:MaxMetaspaceSize=96m -jar /app/user-service.jar --server.port=8081 > /app/logs/user.log 2>&1 &

echo "--> [3/5] Starting Subscription Service on port 8082..."
java $JVM_COMMON -Xms28m -Xmx72m -XX:MaxMetaspaceSize=112m -jar /app/subscription-service.jar --server.port=8082 > /app/logs/subscription.log 2>&1 &

echo "--> [4/5] Starting Payment Service on port 8083..."
java $JVM_COMMON -Xms28m -Xmx64m -XX:MaxMetaspaceSize=88m -jar /app/payment-service.jar --server.port=8083 > /app/logs/payment.log 2>&1 &

echo "--> Waiting 6s for microservices to register with Eureka..."
sleep 6

tail -n 25 -F /app/logs/*.log 2>/dev/null &

echo "--> [5/5] Starting API Gateway on public port ${GATEWAY_PORT}..."
export PORT="$GATEWAY_PORT"
exec java $JVM_COMMON -Xms24m -Xmx64m -XX:MaxMetaspaceSize=80m -jar /app/api-gateway.jar --server.port="${GATEWAY_PORT}"
