# syntax=docker/dockerfile:1

# ---- Étape 1 : compilation avec Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Le cache Maven est partagé entre les services : les dépendances ne sont téléchargées qu'une fois
RUN --mount=type=cache,id=weatherwise-m2,target=/root/.m2,sharing=locked mvn -B -q -DskipTests package

# ---- Étape 2 : exécution (sans Maven ni code source) ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER 1000:1000
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
