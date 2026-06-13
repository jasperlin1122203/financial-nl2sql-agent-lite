# L14 Railway deployment Dockerfile.
#
# Build stage: use Maven + JDK 17 to compile the Spring Boot app.
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml ./
COPY src src

RUN mvn package -DskipTests

# Runtime stage: run only the packaged jar on a smaller JRE image.
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/target/financial-nl2sql-agent-lite-0.1.0.jar app.jar

ENV JAVA_OPTS=""

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
