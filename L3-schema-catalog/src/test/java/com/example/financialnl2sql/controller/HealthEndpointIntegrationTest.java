package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.HealthResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthEndpointIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpointWorksOverHttp() {
        HealthResponse response = restTemplate.getForObject(
                "http://localhost:" + port + "/api/health",
                HealthResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("ok");
        assertThat(response.service()).isEqualTo("financial-nl2sql-agent-lite-api");
        assertThat(response.checkpoint()).isEqualTo("L1");
    }
}
