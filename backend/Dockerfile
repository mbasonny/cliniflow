# Étape 1 : compilation. L'image contient Maven et le JDK, mais elle ne part pas en production.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Les dépendances changent moins souvent que le code : cette couche reste en cache entre deux builds.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Étape 2 : exécution. Seulement le JRE et le jar : image plus petite, surface d'attaque réduite.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S cliniflow && adduser -S cliniflow -G cliniflow
COPY --from=build /app/target/cliniflow-api-*.jar app.jar
USER cliniflow
EXPOSE 8080
# MaxRAMPercentage : la JVM dimensionne son tas selon la limite mémoire du conteneur (Kubernetes).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
