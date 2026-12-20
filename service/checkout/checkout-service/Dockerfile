FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /app

# Maven reads the full reactor before selecting checkout-service and its dependencies.
COPY . .

RUN --mount=type=cache,target=/root/.m2 \
    mvn -pl :checkout-service -am package -DskipTests -Dmaven.javadoc.skip=true -B -ntp

FROM eclipse-temurin:21-jre-alpine AS runtime

LABEL application="checkout-service"
LABEL description="Grab checkout headless domain service"

WORKDIR /app

RUN addgroup --system --gid 1001 appgroup && \
    adduser --system --uid 1001 --ingroup appgroup appuser

COPY --from=builder --chown=appuser:appgroup /app/service/checkout/checkout-service/target/checkout-service.jar checkout-service.jar

USER appuser

EXPOSE 8084

ENV JAVA_TOOL_OPTIONS="-XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=75.0 \
    -XX:InitialRAMPercentage=50.0 \
    -Djava.security.egd=file:/dev/./urandom"

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget -q -O /dev/null "http://127.0.0.1:${SERVER_PORT:-8084}/actuator/health/readiness" || exit 1

ENTRYPOINT ["java", "-jar", "checkout-service.jar"]
