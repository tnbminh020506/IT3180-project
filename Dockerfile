# Stage 1: Build Spring Boot jar with Maven + JDK 25
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY pom.xml ./
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

# Stage 2: Minimal JRE 25 runtime
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN mkdir -p /app/data/evidence
COPY --from=build /app/target/IT3180-project-*.jar /app/app.jar

EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
