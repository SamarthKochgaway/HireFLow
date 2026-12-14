# ---- Stage 1: build the jar with Maven ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Download dependencies first (cached unless pom.xml changes)
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

# Build the app (tests need a running MongoDB, so they run locally, not here)
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---- Stage 2: small runtime image with just the JRE + jar ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
# Keep memory use within Render's free plan (512 MB)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
