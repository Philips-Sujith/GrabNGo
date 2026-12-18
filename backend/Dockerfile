# Multi-stage build for GrabNGo Spring Boot Backend (Render / Java 21)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache Maven dependencies first
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Build executable JAR
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/grabngo-backend-*.jar /app/app.jar
COPY docker-entrypoint.sh /app/docker-entrypoint.sh
RUN sed -i 's/\r$//' /app/docker-entrypoint.sh && chmod 755 /app/docker-entrypoint.sh

# Create non-root user for runtime security
RUN useradd --system --create-home appuser && chown -R appuser:appuser /app
USER appuser

EXPOSE 8080

# Render injects PORT dynamically; server.port=${PORT:8080} binds automatically
ENTRYPOINT ["/app/docker-entrypoint.sh"]
