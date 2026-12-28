# ---- Етап збірки ----
FROM eclipse-temurin:21-jdk-alpine AS build
RUN apk add --no-cache bash curl ca-certificates
WORKDIR /workspace

COPY gradle gradle
COPY gradlew gradlew
COPY settings.gradle.kts build.gradle.kts ./
RUN chmod +x gradlew

COPY src src
RUN ./gradlew bootJar --no-daemon -x test

# ---- Етап запуску ----
FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache docker-cli
WORKDIR /app

COPY --from=build /workspace/build/libs/sensordesk-server-1.0.0.jar /app/app.jar
RUN mkdir -p /app/backups

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
