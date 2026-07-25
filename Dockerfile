# syntax=docker/dockerfile:1

# ---------------------------------------------------------
# Build stage
# ---------------------------------------------------------
FROM maven:3.9.16-eclipse-temurin-21-alpine AS build

WORKDIR /workspace

# Copia primeiro o POM para aproveitar o cache das dependências.
COPY pom.xml .

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

COPY src ./src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp clean package

# ---------------------------------------------------------
# Runtime stage
# ---------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine-3.23 AS runtime

WORKDIR /app

RUN addgroup -S application \
    && adduser -S application -G application \
    && mkdir -p /app/data \
    && chown -R application:application /app

COPY --from=build \
    --chown=application:application \
    /workspace/target/nospringapp-0.0.1.jar \
    /app/application.jar

USER application

EXPOSE 8080

ENV JAVA_TOOL_OPTIONS="\
-Dfile.encoding=UTF-8 \
-Duser.timezone=UTC \
-XX:MaxRAMPercentage=75.0 \
-XX:+ExitOnOutOfMemoryError"

HEALTHCHECK \
    --interval=30s \
    --timeout=5s \
    --start-period=15s \
    --retries=3 \
    CMD wget -q --spider http://localhost:8080/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/application.jar"]