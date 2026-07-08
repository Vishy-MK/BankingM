# Build context is the repo root (see docker-compose.yml) because this
# module depends on the parent POM and the `common` module living outside
# notification-service/.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY common ./common
COPY auth-service ./auth-service
COPY ledger-service ./ledger-service
COPY audit-service ./audit-service
COPY fraud-service ./fraud-service
COPY notification-service ./notification-service
COPY card-service ./card-service
COPY loan-service ./loan-service
RUN mvn -q -pl notification-service -am -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/notification-service/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
