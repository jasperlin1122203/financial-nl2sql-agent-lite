package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.GeneratedSql;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * 把 OpenAI 回傳的文字解析成 GeneratedSql。
 *
 * <p>模型被要求回傳 JSON，但真實模型偶爾可能包 code fence。
 * 這個 parser 會先清理 markdown fence，再解析 JSON。</p>
 */
@Service
public class OpenAiSqlResponseParser {

    private final ObjectMapper objectMapper;

    public OpenAiSqlResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public GeneratedSql parse(String modelText) {
        if (modelText == null || modelText.isBlank()) {
            return GeneratedSql.unsupported("OpenAI 沒有回傳 SQL。", "openai");
        }

        try {
            JsonNode root = objectMapper.readTree(stripCodeFence(modelText));
            boolean supported = root.path("supported").asBoolean(false);
            String intent = root.path("intent").asText("openai_generated_sql");
            String message = root.path("message").asText("OpenAI 已產生 SQL。");

            if (!supported) {
                return GeneratedSql.unsupported(message, "openai");
            }

            String sql = root.path("sql").asText("");
            if (sql.isBlank()) {
                return GeneratedSql.unsupported("OpenAI 回傳 supported=true，但沒有提供 SQL。", "openai");
            }

            String trimmedSql = sql.trim();
            return new GeneratedSql(true, normalizeIntent(intent, trimmedSql), trimmedSql, message, "openai");
        } catch (IOException e) {
            return GeneratedSql.unsupported("OpenAI 回傳格式不是可解析的 JSON。", "openai");
        }
    }

    /**
     * OpenAI 可能會把同一種查詢意圖命名成不同 snake_case。
     *
     * <p>對教學專案來說，history 和 eval 需要穩定名稱，所以這裡根據 SQL
     * 中的關鍵 join/filter pattern 做最小 normalization。SQL 安全性仍由
     * SqlValidator 負責，這裡只整理 debug label。</p>
     */
    private String normalizeIntent(String modelIntent, String sql) {
        String lowerSql = sql.toLowerCase();

        if (lowerSql.contains("analyst_estimates")
                && lowerSql.contains("estimated_revenue")
                && (lowerSql.contains("q.revenue > e.estimated_revenue")
                || lowerSql.contains("revenue_surprise"))) {
            return "revenue_beat_estimates";
        }

        if (lowerSql.contains("analyst_estimates")
                && lowerSql.contains("estimated_eps")
                && (lowerSql.contains("q.eps < e.estimated_eps")
                || lowerSql.contains("eps_surprise"))) {
            return "eps_miss_estimates";
        }

        if (lowerSql.contains("sector_benchmarks")
                && lowerSql.contains("avg_pe_ratio")
                && lowerSql.contains("avg_revenue_growth_yoy")) {
            return "valuation_vs_sector_benchmark";
        }

        return modelIntent;
    }

    private String stripCodeFence(String text) {
        String trimmed = text.trim();
        if (!trimmed.startsWith("```")) {
            return trimmed;
        }

        int firstNewline = trimmed.indexOf('\n');
        int lastFence = trimmed.lastIndexOf("```");
        if (firstNewline >= 0 && lastFence > firstNewline) {
            return trimmed.substring(firstNewline + 1, lastFence).trim();
        }
        return trimmed;
    }
}
