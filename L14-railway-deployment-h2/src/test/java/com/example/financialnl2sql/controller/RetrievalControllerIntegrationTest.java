package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.RetrievedContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.openai.enabled=false"
)
class RetrievalControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void retrievalContextReturnsTablesAndGlossaryForValuationQuestion() {
        ResponseEntity<RetrievedContext> entity = restTemplate.getForEntity(
                retrievalUri("find companies with low PE ratio and high revenue growth"),
                RetrievedContext.class
        );

        RetrievedContext response = entity.getBody();

        assertThat(entity.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(entity.getHeaders().getContentType()).isNotNull();
        assertThat(entity.getHeaders().getContentType().toString()).contains("application/json");
        assertThat(response).isNotNull();
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.tableNames()).contains("companies", "valuation_metrics");
        assertThat(response.glossaryTermNames()).contains("low PE", "high revenue growth");
    }

    @Test
    void retrievalContextReturnsMacroTableForMacroQuestion() {
        RetrievedContext response = restTemplate.getForObject(
                retrievalUri("show macro indicators for 2025"),
                RetrievedContext.class
        );

        assertThat(response).isNotNull();
        assertThat(response.tableNames()).contains("macro_indicators");
        assertThat(response.glossaryTermNames()).contains("macro environment");
    }

    @Test
    void retrievalContextReturnsEstimateTablesForRevenueBeatQuestion() {
        RetrievedContext response = restTemplate.getForObject(
                retrievalUri("show companies that beat revenue estimates"),
                RetrievedContext.class
        );

        assertThat(response).isNotNull();
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.tableNames()).contains("analyst_estimates", "quarterly_financials", "companies");
        assertThat(response.glossaryTermNames()).contains("analyst estimate", "revenue beat");
    }

    @Test
    void retrievalContextReturnsBenchmarkTablesForSectorAverageQuestion() {
        RetrievedContext response = restTemplate.getForObject(
                retrievalUri("find companies with PE below sector average and growth above sector average"),
                RetrievedContext.class
        );

        assertThat(response).isNotNull();
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.tableNames()).contains("sector_benchmarks", "valuation_metrics", "companies");
        assertThat(response.glossaryTermNames()).contains("sector benchmark");
    }

    @Test
    void retrievalContextFallsBackToCompaniesForUnknownQuestion() {
        RetrievedContext response = restTemplate.getForObject(
                retrievalUri("show me something general"),
                RetrievedContext.class
        );

        assertThat(response).isNotNull();
        assertThat(response.tableNames()).containsExactly("companies");
        assertThat(response.glossaryTermNames()).isEmpty();
    }

    private URI retrievalUri(String question) {
        return UriComponentsBuilder
                .fromUriString("http://localhost:" + port + "/api/retrieval/context")
                .queryParam("question", question)
                .build()
                .encode()
                .toUri();
    }
}

