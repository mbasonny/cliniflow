# syntax=docker/dockerfile:1
# Contexte de build : racine du dépôt.
#   docker build -f notification-service/Dockerfile -t cliniflow-notifications .
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY cliniflow-contrats cliniflow-contrats
COPY notification-service notification-service
COPY lambda-rapports/pom.xml lambda-rapports/pom.xml
COPY backend/pom.xml backend/pom.xml
RUN --mount=type=cache,target=/root/.m2 \
    MAVEN_OPTS=-Xmx512m mvn -B -q -pl notification-service -am package -DskipTests \
    && cp notification-service/target/notification-service-*.jar /src/app.jar

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S cliniflow && adduser -S cliniflow -G cliniflow && apk add --no-cache curl
COPY --from=build /src/app.jar app.jar
USER cliniflow
ENV PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=10 \
    CMD curl -fs http://localhost:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseSerialGC", "-jar", "app.jar"]
