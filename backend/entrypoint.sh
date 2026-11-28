#!/bin/sh
set -e

# If a specific single module is requested (e.g. for multi-service Railway deployment: JAR_MODULE=api-gateway)
if [ "$JAR_MODULE" != "all" ] && [ -n "$JAR_MODULE" ]; then
    echo "[RecurringFlex] Starting single service: $JAR_MODULE on port ${PORT:-$APP_PORT}..."
    exec java -XX:+UseSerialGC -Xms32m -Xmx256m -jar "/app/${JAR_MODULE}.jar" --server.port="${PORT:-$APP_PORT}"
fi

# Unified mode (starts all microservices in a single container for Railway / free-tier / all-in-one)
echo "=========================================================="
echo " Starting RecurringFlex Backend in Unified Mode (Railway) "
echo "=========================================================="

mkdir -p /app/logs

echo "--> [1/5] Starting Eureka Server on port 8761..."
java -XX:+UseSerialGC -Xms32m -Xmx160m -jar /app/eureka-server.jar --server.port=8761 > /app/logs/eureka.log 2>&1 &

echo "--> Waiting for Eureka Server to initialize..."
sleep 10

echo "--> [2/5] Starting User Service on port 8081..."
java -XX:+UseSerialGC -Xms32m -Xmx160m -jar /app/user-service.jar --server.port=8081 > /app/logs/user.log 2>&1 &

echo "--> [3/5] Starting Subscription Service on port 8082..."
java -XX:+UseSerialGC -Xms32m -Xmx160m -jar /app/subscription-service.jar --server.port=8082 > /app/logs/subscription.log 2>&1 &

echo "--> [4/5] Starting Payment Service on port 8083..."
java -XX:+UseSerialGC -Xms32m -Xmx160m -jar /app/payment-service.jar --server.port=8083 > /app/logs/payment.log 2>&1 &

echo "--> Waiting for microservices to register with Eureka..."
sleep 10

# Stream logs of background services to container stdout
tail -n 20 -F /app/logs/*.log 2>/dev/null &

echo "--> [5/5] Starting API Gateway on public port ${PORT:-8080}..."
exec java -XX:+UseSerialGC -Xms32m -Xmx200m -jar /app/api-gateway.jar --server.port="${PORT:-8080}"
