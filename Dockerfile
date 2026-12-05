# Runtime image. CI builds target/techstore.jar first (mvn verify), then this file packages it.
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S techstore && adduser -S techstore -G techstore
WORKDIR /app
COPY --chown=techstore:techstore target/techstore.jar /app/techstore.jar
USER techstore

ENV TZ=UTC \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD wget -q -O /dev/null http://localhost:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/techstore.jar"]
