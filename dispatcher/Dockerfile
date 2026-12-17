FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY contracts/pom.xml contracts/pom.xml
COPY ingest/pom.xml ingest/pom.xml
COPY subscriptions/pom.xml subscriptions/pom.xml
COPY dispatcher/pom.xml dispatcher/pom.xml
COPY contracts/src contracts/src
RUN mvn -B -q -pl dispatcher -am dependency:go-offline
COPY dispatcher/src dispatcher/src
RUN mvn -B -q -pl dispatcher -am package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/dispatcher/target/dispatcher-*.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
