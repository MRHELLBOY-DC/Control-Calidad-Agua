FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN --mount=type=cache,target=/root/.m2 sh ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN apk add --no-cache curl && addgroup -S agua && adduser -S -G agua agua && mkdir -p /app/uploads && chown agua:agua /app/uploads
WORKDIR /app
COPY --from=build --chown=agua:agua /workspace/target/file-service-0.0.1-SNAPSHOT.jar app.jar
USER agua
EXPOSE 8081
HEALTHCHECK --interval=10s --timeout=5s --start-period=30s --retries=12 CMD curl --fail --silent http://127.0.0.1:8081/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
