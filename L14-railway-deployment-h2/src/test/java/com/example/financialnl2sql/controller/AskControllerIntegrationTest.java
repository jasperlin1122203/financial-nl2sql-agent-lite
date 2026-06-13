package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.AgentTraceStep;
import com.example.financialnl2sql.model.AskRequest;
import com.example.financialnl2sql.model.AskResponse;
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
class AskControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void askReturnsSqlAndRowsForRevenueQuestion() {
        ResponseEntity<AskResponse> entity = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/ask",
                new AskRequest("找出最近一季 revenue 最高的公司"),
                AskResponse.class
        );
        AskResponse response = entity.getBody();

        assertThat(response).isNotNull();
        assertThat(entity.getHeaders().getContentType()).isNotNull();
        assertThat(entity.getHeaders().getContentType().toString()).contains("application/json");
        assertThat(entity.getHeaders().getContentType().toString()).containsIgnoringCase("charset=UTF-8");
        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.historyId()).isNotNull();
        assertThat(response.generatorSource()).isEqualTo("rule-based-fallback");
        assertThat(response.intent()).isEqualTo("top_revenue_companies");
        assertThat(response.sql()).contains("quarterly_financials");
        assertThat(response.sql()).contains("ORDER BY q.revenue DESC");
        assertThat(response.rowCount()).isEqualTo(5);
        assertThat(response.data()).hasSize(5);
        assertThat(response.data().get(0)).containsKeys("ticker", "company_name", "revenue");
        assertThat(response.retrievedContext()).isNotNull();
        assertThat(response.retrievedContext().tableNames()).contains("quarterly_financials", "companies");
        assertThat(response.retrievedContext().glossaryTermNames()).contains("latest quarter");
        assertTraceContains(response, "retrieval", "clarification", "sql_generation", "validation", "execution", "final_response");
    }

    @Test
    void askReturnsSqlAndRowsForLowPeHighGrowthQuestion() {
        AskResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/ask",
                new AskRequest("找出本益比低於 25 且成長率高的公司"),
                AskResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.historyId()).isNotNull();
        assertThat(response.generatorSource()).isEqualTo("rule-based-fallback");
        assertThat(response.intent()).isEqualTo("low_pe_high_growth");
        assertThat(response.sql()).contains("v.pe_ratio < 25");
        assertThat(response.rowCount()).isGreaterThan(0);
        assertThat(response.data().get(0)).containsKeys("ticker", "pe_ratio", "revenue_growth_yoy");
        assertThat(response.retrievedContext()).isNotNull();
        assertThat(response.retrievedContext().tableNames()).contains("valuation_metrics", "companies");
        assertThat(response.retrievedContext().glossaryTermNames()).contains("low PE");
        assertTraceContains(response, "retrieval", "sql_generation", "validation", "execution", "final_response");
    }

    @Test
    void askRoutesRevenueGrowthQuestionToMoreSpecificPeGrowthRule() {
        AskResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/ask",
                new AskRequest("find companies with low PE ratio and high revenue growth"),
                AskResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.historyId()).isNotNull();
        assertThat(response.generatorSource()).isEqualTo("rule-based-fallback");
        assertThat(response.intent()).isEqualTo("low_pe_high_growth");
        assertThat(response.sql()).contains("valuation_metrics");
        assertThat(response.sql()).contains("v.revenue_growth_yoy > 0.10");
        assertThat(response.retrievedContext()).isNotNull();
        assertThat(response.retrievedContext().glossaryTermNames()).contains("low PE", "high revenue growth");
        assertTraceContains(response, "retrieval", "sql_generation", "validation", "execution", "final_response");
    }

    @Test
    void askReturnsRevenueBeatEstimateAnalysis() {
        AskResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/ask",
                new AskRequest("show companies that beat revenue estimates"),
                AskResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.intent()).isEqualTo("revenue_beat_estimates");
        assertThat(response.sql()).contains("analyst_estimates");
        assertThat(response.sql()).contains("q.revenue > e.estimated_revenue");
        assertThat(response.rowCount()).isGreaterThan(0);
        assertThat(response.data().get(0)).containsKeys("ticker", "actual_revenue", "estimated_revenue", "revenue_surprise");
        assertThat(response.retrievedContext()).isNotNull();
        assertThat(response.retrievedContext().tableNames()).contains("analyst_estimates", "quarterly_financials", "companies");
        assertThat(response.retrievedContext().glossaryTermNames()).contains("analyst estimate", "revenue beat");
        assertTraceContains(response, "retrieval", "sql_generation", "validation", "execution", "final_response");
    }

    @Test
    void askReturnsSectorBenchmarkAnalysis() {
        AskResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/ask",
                new AskRequest("find companies with PE below sector average and growth above sector average"),
                AskResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("SUCCESS");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.intent()).isEqualTo("valuation_vs_sector_benchmark");
        assertThat(response.sql()).contains("sector_benchmarks");
        assertThat(response.sql()).contains("v.pe_ratio < b.avg_pe_ratio");
        assertThat(response.rowCount()).isGreaterThan(0);
        assertThat(response.data().get(0)).containsKeys("ticker", "sector", "pe_ratio", "avg_pe_ratio");
        assertThat(response.retrievedContext()).isNotNull();
        assertThat(response.retrievedContext().tableNames()).contains("sector_benchmarks", "valuation_metrics", "companies");
        assertThat(response.retrievedContext().glossaryTermNames()).contains("sector benchmark");
        assertTraceContains(response, "retrieval", "sql_generation", "validation", "execution", "final_response");
    }

    @Test
    void askReturnsClarificationForAmbiguousBestCompaniesQuestion() {
        AskResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/ask",
                new AskRequest("show best companies"),
                AskResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("NEEDS_CLARIFICATION");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.historyId()).isNotNull();
        assertThat(response.generatorSource()).isEqualTo("clarification-detector");
        assertThat(response.intent()).isEqualTo("clarify_ranking_metric");
        assertThat(response.sql()).isNull();
        assertThat(response.rowCount()).isZero();
        assertThat(response.data()).isEmpty();
        assertThat(response.retrievedContext()).isNotNull();
        assertThat(response.retrievedContext().tableNames()).containsExactly("companies");
        assertThat(response.clarification()).isNotNull();
        assertThat(response.clarification().question()).contains("哪個指標");
        assertThat(response.clarification().options())
                .extracting("label")
                .contains("Highest revenue", "Low PE + high growth", "Revenue beat estimates", "Below sector benchmark");
        assertTraceContains(response, "retrieval", "clarification", "sql_generation", "validation", "execution", "final_response");
        assertThat(response.trace())
                .filteredOn(step -> "sql_generation".equals(step.step()))
                .extracting(AgentTraceStep::status)
                .containsExactly("skipped");
    }

    @Test
    void askReturnsUnsupportedWithoutSqlForUnknownQuestion() {
        AskResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/ask",
                new AskRequest("請幫我預測明天哪支股票一定會漲停"),
                AskResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("UNSUPPORTED");
        assertThat(response.checkpoint()).isEqualTo("L14");
        assertThat(response.historyId()).isNotNull();
        assertThat(response.generatorSource()).isEqualTo("rule-based-fallback");
        assertThat(response.intent()).isEqualTo("unsupported");
        assertThat(response.sql()).isNull();
        assertThat(response.rowCount()).isZero();
        assertThat(response.data()).isEmpty();
        assertThat(response.retrievedContext()).isNotNull();
        assertTraceContains(response, "retrieval", "clarification", "sql_generation", "validation", "execution", "final_response");
        assertThat(response.trace())
                .filteredOn(step -> "sql_generation".equals(step.step()))
                .extracting(AgentTraceStep::status)
                .containsExactly("unsupported");
    }

    private void assertTraceContains(AskResponse response, String... steps) {
        assertThat(response.trace()).isNotNull();
        assertThat(response.trace()).extracting(AgentTraceStep::step).contains(steps);
    }
}

