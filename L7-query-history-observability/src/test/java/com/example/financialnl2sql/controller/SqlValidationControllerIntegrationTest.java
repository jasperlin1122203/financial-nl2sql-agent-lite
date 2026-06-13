package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.SqlValidationRequest;
import com.example.financialnl2sql.model.SqlValidationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SqlValidationControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void validateEndpointAllowsSafeSelect() {
        SqlValidationResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/sql/validate",
                new SqlValidationRequest("SELECT ticker, company_name FROM companies"),
                SqlValidationResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.checkpoint()).isEqualTo("L7");
        assertThat(response.safe()).isTrue();
    }

    @Test
    void validateEndpointRejectsDangerousSql() {
        SqlValidationResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/sql/validate",
                new SqlValidationRequest("DROP TABLE companies"),
                SqlValidationResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.checkpoint()).isEqualTo("L7");
        assertThat(response.safe()).isFalse();
        assertThat(response.reason()).contains("SELECT");
    }
}
