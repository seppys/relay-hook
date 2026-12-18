FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY contracts/pom.xml contracts/pom.xml
COPY ingest/pom.xml ingest/pom.xml
COPY subscriptions/pom.xml subscriptions/pom.xml
COPY dispatcher/pom.xml dispatcher/pom.xml
COPY auth/pom.xml auth/pom.xml
COPY gateway/pom.xml gateway/pom.xml
RUN mvn -B -q -pl gateway dependency:go-offline
COPY gateway/src gateway/src
RUN mvn -B -q -pl gateway package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/gateway/target/gateway-*.jar app.jar
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "app.jar"]
