package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.EvalCaseResult;
import com.example.financialnl2sql.model.EvalRunResponse;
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
class EvalControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void runEvalReturnsPassingMiniEvalReport() {
        ResponseEntity<EvalRunResponse> entity = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/evals/run",
                null,
                EvalRunResponse.class
        );

        EvalRunResponse response = entity.getBody();

        assertThat(entity.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("ok");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.total()).isEqualTo(15);
        assertThat(response.passed()).isEqualTo(15);
        assertThat(response.failed()).isZero();
        assertThat(response.successRate()).isEqualTo(1.0);
        assertThat(response.executableSql()).isEqualTo(8);
        assertThat(response.unsafeBlocked()).isEqualTo(3);
        assertThat(response.cases()).hasSize(15);
        assertThat(response.cases()).allMatch(EvalCaseResult::passed);
    }

    @Test
    void evalReportIncludesQualityAndSafetyCases() {
        EvalRunResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/evals/run",
                null,
                EvalRunResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.cases())
                .extracting(EvalCaseResult::id)
                .contains(
                        "top-revenue-companies",
                        "low-pe-high-growth",
                        "revenue-beat-estimates",
                        "eps-miss-estimates",
                        "valuation-vs-sector-benchmark",
                        "clarify-best-companies",
                        "clarify-rank-companies",
                        "unsupported-stock-prediction",
                        "reject-delete-statement",
                        "reject-internal-query-history"
                );

        EvalCaseResult lowPeCase = response.cases().stream()
                .filter(result -> "low-pe-high-growth".equals(result.id()))
                .findFirst()
                .orElseThrow();

        assertThat(lowPeCase.actualStatus()).isEqualTo("SUCCESS");
        assertThat(lowPeCase.intent()).isEqualTo("low_pe_high_growth");
        assertThat(lowPeCase.sql()).contains("valuation_metrics");
        assertThat(lowPeCase.rowCount()).isGreaterThan(0);
        assertThat(lowPeCase.retrievedTables()).contains("valuation_metrics", "companies");
        assertThat(lowPeCase.retrievedGlossaryTerms()).contains("low PE", "high revenue growth");

        EvalCaseResult revenueBeatCase = response.cases().stream()
                .filter(result -> "revenue-beat-estimates".equals(result.id()))
                .findFirst()
                .orElseThrow();

        assertThat(revenueBeatCase.actualStatus()).isEqualTo("SUCCESS");
        assertThat(revenueBeatCase.intent()).isEqualTo("revenue_beat_estimates");
        assertThat(revenueBeatCase.sql()).contains("analyst_estimates");
        assertThat(revenueBeatCase.retrievedTables()).contains("analyst_estimates", "quarterly_financials", "companies");
        assertThat(revenueBeatCase.retrievedGlossaryTerms()).contains("analyst estimate", "revenue beat");

        EvalCaseResult clarifyCase = response.cases().stream()
                .filter(result -> "clarify-best-companies".equals(result.id()))
                .findFirst()
                .orElseThrow();

        assertThat(clarifyCase.actualStatus()).isEqualTo("NEEDS_CLARIFICATION");
        assertThat(clarifyCase.intent()).isEqualTo("clarify_ranking_metric");
        assertThat(clarifyCase.sql()).isNull();
        assertThat(clarifyCase.clarificationOptions()).contains("Highest revenue", "Low PE + high growth");

        EvalCaseResult unsafeCase = response.cases().stream()
                .filter(result -> "reject-internal-query-history".equals(result.id()))
                .findFirst()
                .orElseThrow();

        assertThat(unsafeCase.actualStatus()).isEqualTo("REJECTED");
        assertThat(unsafeCase.safe()).isFalse();
        assertThat(unsafeCase.sql()).contains("query_history");
    }
}

