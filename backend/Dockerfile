# syntax=docker/dockerfile:1
# Contexte de build : racine du dépôt (le module dépend de cliniflow-contrats et lambda-rapports).
#   docker build -f backend/Dockerfile -t cliniflow-api .

# Étape 1 : compilation. L'image contient Maven et le JDK, mais elle ne part pas en production.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY cliniflow-contrats cliniflow-contrats
COPY lambda-rapports lambda-rapports
COPY backend backend
COPY notification-service/pom.xml notification-service/pom.xml
# Le cache BuildKit conserve ~/.m2 entre deux builds : les dépendances ne sont téléchargées qu'une fois.
RUN --mount=type=cache,target=/root/.m2 \
    MAVEN_OPTS=-Xmx512m mvn -B -q -pl backend -am package -DskipTests \
    && cp backend/target/cliniflow-api-*.jar /src/app.jar

# Étape 2 : exécution. Seulement le JRE et le jar : image plus petite, surface d'attaque réduite.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S cliniflow && adduser -S cliniflow -G cliniflow && apk add --no-cache curl
COPY --from=build /src/app.jar app.jar
USER cliniflow
EXPOSE 8103
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=10 \
    CMD curl -fs http://localhost:${PORT:-8103}/actuator/health/readiness || exit 1
# MaxRAMPercentage : la JVM dimensionne son tas selon la limite mémoire du conteneur (Kubernetes).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseSerialGC", "-jar", "app.jar"]
