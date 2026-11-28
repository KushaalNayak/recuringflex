#!/bin/sh
set -e

JVM_COMMON="-XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss256k -XX:MaxMetaspaceSize=96m"

# If a single service is requested (for multi-service deployment)
if [ "$JAR_MODULE" != "all" ] && [ -n "$JAR_MODULE" ]; then
    echo "[RecurringFlex] Starting single service: $JAR_MODULE on port ${PORT:-$APP_PORT}..."
    exec java $JVM_COMMON -Xms32m -Xmx256m -jar "/app/${JAR_MODULE}.jar" --server.port="${PORT:-$APP_PORT}"
fi

echo "=========================================================="
echo " Starting RecurringFlex Backend in Unified Mode (Railway) "
echo "=========================================================="

mkdir -p /app/logs

echo "--> [1/5] Starting Eureka Server on port 8761..."
java $JVM_COMMON -Xms24m -Xmx64m -jar /app/eureka-server.jar --server.port=8761 > /app/logs/eureka.log 2>&1 &

echo "--> Waiting 6s for Eureka Server..."
sleep 6

echo "--> [2/5] Starting User Service on port 8081..."
java $JVM_COMMON -Xms48m -Xmx110m -jar /app/user-service.jar --server.port=8081 > /app/logs/user.log 2>&1 &

echo "--> [3/5] Starting Subscription Service on port 8082..."
java $JVM_COMMON -Xms48m -Xmx110m -jar /app/subscription-service.jar --server.port=8082 > /app/logs/subscription.log 2>&1 &

echo "--> [4/5] Starting Payment Service on port 8083..."
java $JVM_COMMON -Xms48m -Xmx110m -jar /app/payment-service.jar --server.port=8083 > /app/logs/payment.log 2>&1 &

echo "--> Waiting 8s for microservices to register with Eureka..."
sleep 8

tail -n 20 -F /app/logs/*.log 2>/dev/null &

echo "--> [5/5] Starting API Gateway on public port ${PORT:-8080}..."
exec java $JVM_COMMON -Xms48m -Xmx128m -jar /app/api-gateway.jar --server.port="${PORT:-8080}"
