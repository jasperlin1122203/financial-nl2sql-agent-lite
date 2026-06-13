package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.DatabaseSummaryResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DatabaseSummaryIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void databaseSummaryReturnsFinancialTableCounts() {
        DatabaseSummaryResponse response = restTemplate.getForObject(
                "http://localhost:" + port + "/api/db/summary",
                DatabaseSummaryResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("ok");
        assertThat(response.checkpoint()).isEqualTo("L2");

        Map<String, Long> countsByTable = response.tables().stream()
                .collect(Collectors.toMap(table -> table.tableName(), table -> table.rowCount()));

        assertThat(countsByTable).containsEntry("companies", 24L);
        assertThat(countsByTable).containsEntry("daily_prices", 2160L);
        assertThat(countsByTable).containsEntry("quarterly_financials", 192L);
        assertThat(countsByTable).containsEntry("valuation_metrics", 24L);
        assertThat(countsByTable).containsEntry("macro_indicators", 24L);
        assertThat(countsByTable).containsEntry("analyst_estimates", 24L);
        assertThat(countsByTable).containsEntry("sector_benchmarks", 7L);
    }
}
