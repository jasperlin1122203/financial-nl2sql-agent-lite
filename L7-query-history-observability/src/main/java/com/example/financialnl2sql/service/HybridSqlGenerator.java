package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.GeneratedSql;
import org.springframework.stereotype.Service;

/**
 * L6 的 SQL generator facade。
 *
 * <p>有 OpenAI key 且 OpenAI 啟用時，優先使用 OpenAI 產生 SQL。
 * 如果沒有 key、OpenAI 被停用、或 API 呼叫失敗，會 fallback 到 L5 的
 * rule-based generator，讓教學 demo 不會因為 key 問題整個中斷。</p>
 */
@Service
public class HybridSqlGenerator implements SqlGenerator {

    private final OpenAiSettings openAiSettings;
    private final OpenAiSqlGenerator openAiSqlGenerator;
    private final RuleBasedSqlGenerator ruleBasedSqlGenerator;

    public HybridSqlGenerator(
            OpenAiSettings openAiSettings,
            OpenAiSqlGenerator openAiSqlGenerator,
            RuleBasedSqlGenerator ruleBasedSqlGenerator
    ) {
        this.openAiSettings = openAiSettings;
        this.openAiSqlGenerator = openAiSqlGenerator;
        this.ruleBasedSqlGenerator = ruleBasedSqlGenerator;
    }

    @Override
    public GeneratedSql generate(String question) {
        if (!openAiSettings.enabled()) {
            return fallback(question, "OpenAI 已停用，使用 rule-based fallback。");
        }

        if (!openAiSettings.hasApiKey()) {
            return fallback(question, "找不到 OPENAI_API_KEY，使用 rule-based fallback。");
        }

        try {
            return openAiSqlGenerator.generate(question);
        } catch (RuntimeException e) {
            return fallback(question, "OpenAI 呼叫失敗，使用 rule-based fallback。");
        }
    }

    private GeneratedSql fallback(String question, String fallbackReason) {
        GeneratedSql fallback = ruleBasedSqlGenerator.generate(question);
        return new GeneratedSql(
                fallback.supported(),
                fallback.intent(),
                fallback.sql(),
                fallback.message() + " " + fallbackReason,
                "rule-based-fallback"
        );
    }
}
