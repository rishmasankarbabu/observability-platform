FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml pom.xml
COPY observability-api/pom.xml observability-api/pom.xml
COPY sample-service/pom.xml sample-service/pom.xml
COPY sample-service/src/main sample-service/src/main

RUN mvn -B -f pom.xml -pl sample-service -am package -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /workspace/sample-service/target/sample-service-0.1.0-SNAPSHOT.jar app.jar

USER 10001:10001
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
