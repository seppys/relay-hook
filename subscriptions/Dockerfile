# Build context is the repository root (the module inherits from the parent pom)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY contracts/pom.xml contracts/pom.xml
COPY ingest/pom.xml ingest/pom.xml
COPY subscriptions/pom.xml subscriptions/pom.xml
COPY dispatcher/pom.xml dispatcher/pom.xml
COPY auth/pom.xml auth/pom.xml
COPY gateway/pom.xml gateway/pom.xml
RUN mvn -B -q -pl subscriptions dependency:go-offline
COPY subscriptions/src subscriptions/src
RUN mvn -B -q -pl subscriptions package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/subscriptions/target/subscriptions-*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
