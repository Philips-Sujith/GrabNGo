# Stage 1: Build Spring Boot application JAR using Maven and JDK 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Cache Maven dependencies before copying application source
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

# Stage 2: Lightweight Java 21 JRE runtime
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Set Asia/Kolkata timezone and create non-root user
RUN apk add --no-cache tzdata && \
    cp /usr/share/zoneinfo/Asia/Kolkata /etc/localtime && \
    echo "Asia/Kolkata" > /etc/timezone && \
    addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /app/target/*.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser

ENV TZ=Asia/Kolkata
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
