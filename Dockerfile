# syntax=docker/dockerfile:1

# ---- Build stage: compiles the application (tests run in CI/locally, not here) ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN ./gradlew --no-daemon dependencies > /dev/null 2>&1 || true
COPY src src
RUN ./gradlew --no-daemon bootJar -x test \
    && cp "$(ls build/libs/*.jar | grep -v plain | head -n 1)" application.jar

# ---- Runtime stage: small JRE image; the application runs as a non-root user ----
FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache su-exec && addgroup -S app && adduser -S app -G app && mkdir -p /data/receipts
WORKDIR /app
COPY --from=build /workspace/application.jar application.jar
COPY --chmod=755 scripts/start-app.sh start-app.sh
ENV RECEIPTS_DIR=/data/receipts
EXPOSE 8055
ENTRYPOINT ["/app/start-app.sh"]
