package com.example.financialnl2sql.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.openai.enabled=false"
)
class StaticUiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void rootServesSingleFileUi() {
        ResponseEntity<String> entity = restTemplate.getForEntity(
                "http://localhost:" + port + "/",
                String.class
        );

        assertThat(entity.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(entity.getHeaders().getContentType()).isNotNull();
        assertThat(entity.getHeaders().getContentType().toString()).contains("text/html");
        assertThat(entity.getBody()).contains("Financial NL2SQL Agent Lite");
        assertThat(entity.getBody()).contains("Checkpoint L14 Railway deployment with H2");
        assertThat(entity.getBody()).contains("/api/query-history");
        assertThat(entity.getBody()).contains("/api/evals/run");
        assertThat(entity.getBody()).contains("Data Catalog");
        assertThat(entity.getBody()).contains("Run Query");
        assertThat(entity.getBody()).contains("Retrieved Context");
        assertThat(entity.getBody()).contains("Clarification");
        assertThat(entity.getBody()).contains("Agent Trace");
        assertThat(entity.getBody()).contains("Mini Eval");
        assertThat(entity.getBody()).contains("Revenue beat");
        assertThat(entity.getBody()).contains("Sector benchmark");
        assertThat(entity.getBody()).contains("Clarify best");
    }
}

