package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.AiStatusResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.openai.enabled=false",
                "OPENAI_MODEL=test-model",
                "app.openai.default-model=test-model"
        }
)
class AiStatusControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void aiStatusReturnsSafeMetadataOnly() {
        AiStatusResponse response = restTemplate.getForObject(
                "http://localhost:" + port + "/api/ai/status",
                AiStatusResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.checkpoint()).isEqualTo("L6");
        assertThat(response.openAiEnabled()).isFalse();
        assertThat(response.model()).isEqualTo("test-model");
        assertThat(response.keySource()).doesNotContain("sk-");
    }
}
