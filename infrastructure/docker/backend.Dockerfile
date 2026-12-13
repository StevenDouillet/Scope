# Image du backend Scope. Contexte de build : racine du dépôt.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY backend/gradlew backend/settings.gradle.kts backend/build.gradle.kts backend/gradle.properties ./
COPY backend/gradle gradle
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY backend/src src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 scope
WORKDIR /app
COPY --from=build /workspace/build/libs/scope-backend.jar app.jar
USER scope
EXPOSE 8080
# Disponibilité : GET /api/v1/health (l'image JRE n'embarque ni curl ni wget,
# la vérification se fait depuis l'extérieur, cf. docs/deployment.md).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
