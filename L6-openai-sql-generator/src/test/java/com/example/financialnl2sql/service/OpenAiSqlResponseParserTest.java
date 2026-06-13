package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.GeneratedSql;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiSqlResponseParserTest {

    private final OpenAiSqlResponseParser parser = new OpenAiSqlResponseParser(new ObjectMapper());

    @Test
    void parsesSupportedJsonSqlResponse() {
        GeneratedSql result = parser.parse("""
                {
                  "supported": true,
                  "intent": "top_revenue_companies",
                  "sql": "SELECT ticker FROM companies LIMIT 10",
                  "message": "查詢公司股票代號。"
                }
                """);

        assertThat(result.supported()).isTrue();
        assertThat(result.intent()).isEqualTo("top_revenue_companies");
        assertThat(result.sql()).isEqualTo("SELECT ticker FROM companies LIMIT 10");
        assertThat(result.source()).isEqualTo("openai");
    }

    @Test
    void parsesJsonInsideMarkdownFence() {
        GeneratedSql result = parser.parse("""
                ```json
                {
                  "supported": true,
                  "intent": "macro_snapshot",
                  "sql": "SELECT observation_date FROM macro_indicators LIMIT 10",
                  "message": "查詢總經資料。"
                }
                ```
                """);

        assertThat(result.supported()).isTrue();
        assertThat(result.sql()).contains("macro_indicators");
    }

    @Test
    void returnsUnsupportedForUnsupportedModelJson() {
        GeneratedSql result = parser.parse("""
                {
                  "supported": false,
                  "intent": "unsupported",
                  "sql": null,
                  "message": "這個問題需要未來預測資料。"
                }
                """);

        assertThat(result.supported()).isFalse();
        assertThat(result.intent()).isEqualTo("unsupported");
        assertThat(result.sql()).isNull();
        assertThat(result.source()).isEqualTo("openai");
    }

    @Test
    void returnsUnsupportedForInvalidJson() {
        GeneratedSql result = parser.parse("SELECT * FROM companies");

        assertThat(result.supported()).isFalse();
        assertThat(result.message()).contains("不是可解析的 JSON");
        assertThat(result.source()).isEqualTo("openai");
    }
}
