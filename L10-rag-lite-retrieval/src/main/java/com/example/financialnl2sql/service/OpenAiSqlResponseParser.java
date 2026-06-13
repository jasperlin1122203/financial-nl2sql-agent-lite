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

            return new GeneratedSql(true, intent, sql.trim(), message, "openai");
        } catch (IOException e) {
            return GeneratedSql.unsupported("OpenAI 回傳格式不是可解析的 JSON。", "openai");
        }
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
