package com.example.financialnl2sql.deployment;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RailwayDeploymentConfigTest {

    @Test
    void applicationPropertiesUsesCloudPortAndDisablesH2ConsoleByDefault() throws IOException {
        String properties = Files.readString(Path.of("src/main/resources/application.properties"));

        assertThat(properties).contains("server.port=${PORT:8080}");
        assertThat(properties).contains("spring.h2.console.enabled=${H2_CONSOLE_ENABLED:false}");
    }

    @Test
    void dockerfileBuildsAndRunsSpringBootJar() throws IOException {
        String dockerfile = Files.readString(Path.of("Dockerfile"));

        assertThat(dockerfile).contains("FROM maven:3.9-eclipse-temurin-17 AS build");
        assertThat(dockerfile).contains("RUN mvn package -DskipTests");
        assertThat(dockerfile).contains("FROM eclipse-temurin:17-jre");
        assertThat(dockerfile).contains("java $JAVA_OPTS -jar app.jar");
    }

    @Test
    void railwayConfigUsesDockerfileAndHealthcheckEndpoint() throws IOException {
        String railwayJson = Files.readString(Path.of("railway.json"));

        assertThat(railwayJson).contains("\"builder\": \"DOCKERFILE\"");
        assertThat(railwayJson).contains("\"dockerfilePath\": \"Dockerfile\"");
        assertThat(railwayJson).contains("\"healthcheckPath\": \"/api/health\"");
    }
}
