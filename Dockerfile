FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -Dmaven.test.skip=true


FROM eclipse-temurin:25-jre

WORKDIR /app

# run as non-root; uploads live in /app/uploads (mounted as a volume in docker-compose)
RUN groupadd -r tripsync && useradd -r -g tripsync tripsync \
    && mkdir -p /app/uploads/documents \
    && chown -R tripsync:tripsync /app

COPY --from=build --chown=tripsync:tripsync /app/target/tripsync-*.jar app.jar

USER tripsync
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
