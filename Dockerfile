FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /workspace
COPY backend ./backend
RUN cd backend && chmod +x mvnw && sed -i 's/\r$//' mvnw && ./mvnw -B package -DskipTests

FROM eclipse-temurin:21-jre

ARG JAR_MODULE=all
ARG PORT=8080

ENV APP_PORT=${PORT}
ENV JAR_MODULE=${JAR_MODULE}

WORKDIR /app

COPY --from=builder /workspace/backend/eureka-server/target/eureka-server-1.0.0.jar /app/eureka-server.jar
COPY --from=builder /workspace/backend/api-gateway/target/api-gateway-1.0.0.jar /app/api-gateway.jar
COPY --from=builder /workspace/backend/user-service/target/user-service-1.0.0.jar /app/user-service.jar
COPY --from=builder /workspace/backend/subscription-service/target/subscription-service-1.0.0.jar /app/subscription-service.jar
COPY --from=builder /workspace/backend/payment-service/target/payment-service-1.0.0.jar /app/payment-service.jar

COPY backend/entrypoint.sh /app/entrypoint.sh
RUN sed -i 's/\r$//' /app/entrypoint.sh && chmod +x /app/entrypoint.sh

EXPOSE ${APP_PORT}

ENTRYPOINT ["/app/entrypoint.sh"]
