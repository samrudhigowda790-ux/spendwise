# Build stage: use repo root as context so web/pom.xml can compile ../src and ../analytics
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY src ./src
COPY analytics ./analytics
COPY web ./web

WORKDIR /app/web
RUN chmod +x mvnw && ./mvnw package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/web/target/spendwise-web-1.0.0.jar app.jar

ENV PORT=8080
ENV SPENDWISE_STORAGE_MODE=file
ENV SPENDWISE_DATA_DIR=/var/data/spendwise

RUN mkdir -p /var/data/spendwise
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
