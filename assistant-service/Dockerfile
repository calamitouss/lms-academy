# Stage 1: build the jar (this big image is thrown away)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q -DskipTests package

# Stage 2: only Java and the jar, running as a normal user
FROM eclipse-temurin:21-jre-alpine
RUN adduser -D -H -u 10001 app
WORKDIR /app
COPY --from=build /build/target/app.jar app.jar
USER app
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
