# Spring Boot 3.4 (Java 17) backend image. Multi-stage build:
#   stage 1: gradle:8.10-jdk17       builds the bootJar
#   stage 2: eclipse-temurin:17-jre-jammy runs it as non-root on port 8080
# Health endpoint: /actuator/health
#
# Note on base images: -alpine variants are not published for linux/arm64 on
# Docker Hub for these tags. The Debian/Ubuntu-based variants (-jammy) work on
# both amd64 and arm64, so we use them for portability across CI and dev Macs.

# ─── Stage 1: build ─────────────────────────────────────────────────────────
FROM gradle:8.10-jdk17 AS build
WORKDIR /workspace

# Cache deps separately from source: copy wrapper + build files first.
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle

# Use the wrapper so the build matches local. Resolving dependencies fills the
# Gradle cache layer; subsequent source-only changes reuse it.
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null 2>&1 || true

# Now bring the source in and produce the fat JAR. Tests run in CI, not here.
COPY src ./src
RUN ./gradlew --no-daemon clean bootJar -x test

# ─── Stage 2: runtime ───────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-jammy AS runtime

# curl powers the HEALTHCHECK; ~5MB and worth the simplicity over wget tricks.
# Then create a non-root user with fixed UID/GID for predictable file ownership.
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --system --gid 1001 appgroup \
 && useradd  --system --uid 1001 --gid 1001 --no-create-home --shell /usr/sbin/nologin appuser

WORKDIR /app

# Copy the produced JAR under a stable name so the ENTRYPOINT doesn't drift
# when the version bumps.
COPY --from=build --chown=appuser:appgroup /workspace/build/libs/*.jar /app/app.jar

# AWS OpenTelemetry Java agent — auto-instruments HTTP, JDBC, and Spring
# without code changes. Sends trace spans to the ADOT sidecar over gRPC.
RUN curl -sL -o /app/otel-agent.jar \
    https://github.com/aws-observability/aws-otel-java-instrumentation/releases/latest/download/aws-opentelemetry-agent.jar

# Config — everything Spring Boot reads via ${VAR} substitution. Defaults are
# only set for things that are safe to default; secrets have no defaults.
ENV SERVER_PORT=8080 \
    APP_PORT=8080 \
    SPRING_PROFILES_ACTIVE=docker \
    APP_COOKIE_SECURE=false \
    APP_CORS_ALLOWED_ORIGINS=http://localhost:5173 \
    JAVA_OPTS="-javaagent:/app/otel-agent.jar" \
    OTEL_EXPORTER_OTLP_PROTOCOL="http/protobuf" \
    OTEL_EXPORTER_OTLP_ENDPOINT="http://localhost:4318" \
    OTEL_RESOURCE_ATTRIBUTES="service.name=cap-backend" \
    OTEL_TRACES_EXPORTER="otlp" \
    OTEL_METRICS_EXPORTER="none" \
    OTEL_LOGS_EXPORTER="none"

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl --fail --silent --show-error http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
