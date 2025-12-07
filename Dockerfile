## Simple two-stage Dockerfile
## Stage 1: Build the Spring Boot fat jar with Gradle (tests skipped for speed)
FROM gradle:8.11.1-jdk17 AS builder
WORKDIR /app
COPY . .
RUN gradle clean bootJar -x test

## Stage 2: Run the application with a JDK (simple and easy to understand)
FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]


