package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.AskRequest;
import com.example.financialnl2sql.model.AskResponse;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.QueryHistoryDetailResponse;
import com.example.financialnl2sql.model.QueryHistoryEntry;
import com.example.financialnl2sql.model.QueryHistoryListResponse;
import com.example.financialnl2sql.service.SqlGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.openai.enabled=false"
)
class QueryHistoryControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @TestConfiguration
    static class TestGeneratorConfig {

        /**
         * 測試用 generator。
         *
         * <p>正式系統使用 HybridSqlGenerator。這裡用固定規則取代，是為了讓測試
         * 可以穩定覆蓋 SUCCESS、UNSUPPORTED、REJECTED、ERROR 四種路徑，
         * 不需要真的呼叫 OpenAI。</p>
         */
        @Bean
        @Primary
        SqlGenerator testSqlGenerator() {
            return question -> {
                if (question.contains("unsafe")) {
                    return new GeneratedSql(
                            true,
                            "dangerous_test",
                            "DELETE FROM companies",
                            "測試用危險 SQL。",
                            "test-generator"
                    );
                }

                if (question.contains("unsupported")) {
                    return new GeneratedSql(
                            false,
                            "unsupported",
                            null,
                            "測試用不支援問題。",
                            "test-generator"
                    );
                }

                if (question.contains("broken")) {
                    return new GeneratedSql(
                            true,
                            "broken_sql_test",
                            "SELECT missing_column FROM companies",
                            "測試用執行錯誤 SQL。",
                            "test-generator"
                    );
                }

                return new GeneratedSql(
                        true,
                        "safe_test",
                        """
                        SELECT c.ticker, c.company_name
                        FROM companies c
                        ORDER BY c.ticker
                        LIMIT 2
                        """,
                        "測試用安全 SQL。",
                        "test-generator"
                );
            };
        }
    }

    @Test
    void successfulAskIsWrittenToQueryHistory() {
        AskResponse askResponse = ask("success revenue latest quarter history case");

        assertThat(askResponse.status()).isEqualTo("SUCCESS");
        assertThat(askResponse.checkpoint()).isEqualTo("L14");
        assertThat(askResponse.trace()).isNotEmpty();
        assertThat(askResponse.historyId()).isNotNull();

        QueryHistoryEntry entry = getHistoryEntry(askResponse.historyId());
        assertThat(entry.status()).isEqualTo("SUCCESS");
        assertThat(entry.generatorSource()).isEqualTo("test-generator");
        assertThat(entry.intent()).isEqualTo("safe_test");
        assertThat(entry.sql()).contains("FROM companies");
        assertThat(entry.safe()).isTrue();
        assertThat(entry.rowCount()).isEqualTo(2);
        assertThat(entry.errorMessage()).isNull();
        assertThat(entry.createdAt()).isNotNull();
        assertThat(entry.retrievedTables()).contains("quarterly_financials", "companies");
        assertThat(entry.retrievedGlossaryTerms()).contains("latest quarter");
    }

    @Test
    void unsupportedAskIsWrittenToQueryHistoryWithoutValidationResult() {
        AskResponse askResponse = ask("unsupported history case");

        assertThat(askResponse.status()).isEqualTo("UNSUPPORTED");
        assertThat(askResponse.historyId()).isNotNull();

        QueryHistoryEntry entry = getHistoryEntry(askResponse.historyId());
        assertThat(entry.status()).isEqualTo("UNSUPPORTED");
        assertThat(entry.sql()).isNull();
        assertThat(entry.safe()).isNull();
        assertThat(entry.validationReason()).isNull();
        assertThat(entry.rowCount()).isZero();
    }

    @Test
    void clarificationAskIsWrittenToQueryHistoryWithoutValidationResult() {
        AskResponse askResponse = ask("show best companies");

        assertThat(askResponse.status()).isEqualTo("NEEDS_CLARIFICATION");
        assertThat(askResponse.historyId()).isNotNull();

        QueryHistoryEntry entry = getHistoryEntry(askResponse.historyId());
        assertThat(entry.status()).isEqualTo("NEEDS_CLARIFICATION");
        assertThat(entry.generatorSource()).isEqualTo("clarification-detector");
        assertThat(entry.intent()).isEqualTo("clarify_ranking_metric");
        assertThat(entry.sql()).isNull();
        assertThat(entry.safe()).isNull();
        assertThat(entry.validationReason()).isNull();
        assertThat(entry.rowCount()).isZero();
        assertThat(entry.clarificationQuestion()).contains("哪個指標");
        assertThat(entry.clarificationOptions()).contains("Highest revenue: show top revenue companies for the latest quarter");
    }

    @Test
    void rejectedAskIsWrittenToQueryHistoryWithValidationReason() {
        AskResponse askResponse = ask("unsafe history case");

        assertThat(askResponse.status()).isEqualTo("REJECTED");
        assertThat(askResponse.historyId()).isNotNull();

        QueryHistoryEntry entry = getHistoryEntry(askResponse.historyId());
        assertThat(entry.status()).isEqualTo("REJECTED");
        assertThat(entry.sql()).isEqualTo("DELETE FROM companies");
        assertThat(entry.safe()).isFalse();
        assertThat(entry.validationReason()).contains("SELECT");
        assertThat(entry.rowCount()).isZero();
    }

    @Test
    void executionErrorIsWrittenToQueryHistory() {
        AskResponse askResponse = ask("broken history case");

        assertThat(askResponse.status()).isEqualTo("ERROR");
        assertThat(askResponse.historyId()).isNotNull();
        assertThat(askResponse.data()).isEmpty();

        QueryHistoryEntry entry = getHistoryEntry(askResponse.historyId());
        assertThat(entry.status()).isEqualTo("ERROR");
        assertThat(entry.safe()).isTrue();
        assertThat(entry.errorMessage()).contains("missing_column");
        assertThat(entry.rowCount()).isZero();
    }

    @Test
    void listReturnsRecentQueryHistoryEntries() {
        AskResponse askResponse = ask("success list case");

        QueryHistoryListResponse listResponse = restTemplate.getForObject(
                "http://localhost:" + port + "/api/query-history?limit=5",
                QueryHistoryListResponse.class
        );

        assertThat(listResponse).isNotNull();
        assertThat(listResponse.status()).isEqualTo("ok");
        assertThat(listResponse.checkpoint()).isEqualTo("L7");
        assertThat(listResponse.count()).isGreaterThanOrEqualTo(1);
        assertThat(listResponse.entries())
                .extracting(QueryHistoryEntry::id)
                .contains(askResponse.historyId());
    }

    private AskResponse ask(String question) {
        AskResponse response = restTemplate.postForObject(
                "http://localhost:" + port + "/api/ask",
                new AskRequest(question),
                AskResponse.class
        );
        assertThat(response).isNotNull();
        return response;
    }

    private QueryHistoryEntry getHistoryEntry(long historyId) {
        QueryHistoryDetailResponse detailResponse = restTemplate.getForObject(
                "http://localhost:" + port + "/api/query-history/" + historyId,
                QueryHistoryDetailResponse.class
        );

        assertThat(detailResponse).isNotNull();
        assertThat(detailResponse.status()).isEqualTo("ok");
        assertThat(detailResponse.checkpoint()).isEqualTo("L7");
        assertThat(detailResponse.entry()).isNotNull();
        assertThat(detailResponse.entry().id()).isEqualTo(historyId);
        return detailResponse.entry();
    }
}

