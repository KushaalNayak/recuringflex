FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /workspace
COPY . ./backend
RUN cd backend && chmod +x mvnw && sed -i 's/\r$//' mvnw && ./mvnw -B package -DskipTests

FROM eclipse-temurin:21-jre

ARG JAR_MODULE
ARG PORT=8080

ENV APP_PORT=${PORT}
WORKDIR /app

COPY --from=builder /workspace/backend/${JAR_MODULE}/target/${JAR_MODULE}-1.0.0.jar /app/app.jar

EXPOSE ${APP_PORT}
ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar --server.port=${PORT:-$APP_PORT}"]
