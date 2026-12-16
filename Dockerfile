# Stage 1: Build with Maven and Java 21
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Runtime with Java 21 JRE
FROM eclipse-temurin:21-jre-jammy

RUN groupadd --system app && useradd --system --gid app app

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar
RUN chown -R app:app /app

USER app

ENV SERVER_PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
