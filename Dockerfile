FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B -ntp clean package -DskipTests

FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

RUN groupadd --gid 10001 veranum && useradd --uid 10001 --gid 10001 --create-home veranum

COPY --from=build /app/target/veranum_corepago-0.0.1-SNAPSHOT.jar app.jar

USER veranum

EXPOSE 8084

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
