# Stage 1: Build shaded JAR with Maven & JDK 25
FROM docker.io/library/maven:3-eclipse-temurin-25 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn --batch-mode dependency:go-offline

COPY src ./src
RUN mvn --batch-mode package -DskipTests

# Stage 2: Minimal JRE 25 runtime image
FROM docker.io/library/eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /app/target/DentalPro-Auth-1.0-SNAPSHOT.jar ./app.jar
COPY --from=build /app/target/application.properties ./application.properties

ENTRYPOINT ["java", "-jar", "app.jar"]
