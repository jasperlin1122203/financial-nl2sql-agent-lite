package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.AskResponse;
import com.example.financialnl2sql.model.ClarificationPrompt;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.RetrievedContext;
import com.example.financialnl2sql.model.SqlValidationResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * NL2SQL 主流程 orchestration service。
 *
 * <p>這個 service 是整條 NL2SQL pipeline 的核心。Controller 不應該知道如何產生 SQL、
 * 如何執行 SQL、如何組 response。Controller 只呼叫這個 service，
 * 由這裡串起整條資料流。</p>
 */
@Service
public class Nl2SqlService {

    private final SqlGenerator sqlGenerator;
    private final SqlValidator sqlValidator;
    private final QueryExecutionService queryExecutionService;
    private final QueryHistoryService queryHistoryService;
    private final SchemaRetrievalService schemaRetrievalService;
    private final ClarificationService clarificationService;

    public Nl2SqlService(
            SqlGenerator sqlGenerator,
            SqlValidator sqlValidator,
            QueryExecutionService queryExecutionService,
            QueryHistoryService queryHistoryService,
            SchemaRetrievalService schemaRetrievalService,
            ClarificationService clarificationService
    ) {
        this.sqlGenerator = sqlGenerator;
        this.sqlValidator = sqlValidator;
        this.queryExecutionService = queryExecutionService;
        this.queryHistoryService = queryHistoryService;
        this.schemaRetrievalService = schemaRetrievalService;
        this.clarificationService = clarificationService;
    }

    /**
     * 處理使用者問題。
     *
     * <p>L12 的流程是：
     * question -> RAG-lite retrieval -> clarification detector -> SQL generator -> SQL validator
     * -> JdbcTemplate execution -> query_history -> AskResponse。
     * 如果問題不支援，系統會回傳 UNSUPPORTED，不會執行任何 SQL。</p>
     */
    public AskResponse ask(String question) {
        RetrievedContext retrievedContext = schemaRetrievalService.retrieve(question);
        ClarificationPrompt clarification = clarificationService.detect(question).orElse(null);
        if (clarification != null) {
            GeneratedSql clarificationDecision = new GeneratedSql(
                    false,
                    "clarify_ranking_metric",
                    null,
                    clarification.question(),
                    "clarification-detector"
            );
            Long historyId = queryHistoryService.record(
                    question,
                    "NEEDS_CLARIFICATION",
                    clarificationDecision,
                    retrievedContext,
                    clarification,
                    null,
                    0,
                    null
            );
            return new AskResponse(
                    "NEEDS_CLARIFICATION",
                    "L12",
                    historyId,
                    question,
                    clarificationDecision.intent(),
                    null,
                    0,
                    List.of(),
                    clarification.question(),
                    clarificationDecision.source(),
                    retrievedContext,
                    clarification
            );
        }

        GeneratedSql generatedSql = sqlGenerator.generate(question);
        if (!generatedSql.supported()) {
            Long historyId = queryHistoryService.record(
                    question,
                    "UNSUPPORTED",
                    generatedSql,
                    retrievedContext,
                    null,
                    null,
                    0,
                    null
            );
            return new AskResponse(
                    "UNSUPPORTED",
                    "L12",
                    historyId,
                    question,
                    generatedSql.intent(),
                    null,
                    0,
                    List.of(),
                    generatedSql.message(),
                    generatedSql.source(),
                    retrievedContext,
                    null
            );
        }

        SqlValidationResult validationResult = sqlValidator.validate(generatedSql.sql());
        if (!validationResult.safe()) {
            Long historyId = queryHistoryService.record(
                    question,
                    "REJECTED",
                    generatedSql,
                    retrievedContext,
                    null,
                    validationResult,
                    0,
                    null
            );
            return new AskResponse(
                    "REJECTED",
                    "L12",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    0,
                    List.of(),
                    validationResult.reason(),
                    generatedSql.source(),
                    retrievedContext,
                    null
            );
        }

        try {
            List<Map<String, Object>> rows = queryExecutionService.execute(generatedSql.sql());
            Long historyId = queryHistoryService.record(
                    question,
                    "SUCCESS",
                    generatedSql,
                    retrievedContext,
                    null,
                    validationResult,
                    rows.size(),
                    null
            );
            return new AskResponse(
                    "SUCCESS",
                    "L12",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    rows.size(),
                    rows,
                    generatedSql.message(),
                    generatedSql.source(),
                    retrievedContext,
                    null
            );
        } catch (RuntimeException e) {
            String errorMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
            Long historyId = queryHistoryService.record(
                    question,
                    "ERROR",
                    generatedSql,
                    retrievedContext,
                    null,
                    validationResult,
                    0,
                    errorMessage
            );
            return new AskResponse(
                    "ERROR",
                    "L12",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    0,
                    List.of(),
                    "SQL 通過安全檢查，但執行失敗。請查看 query history detail。",
                    generatedSql.source(),
                    retrievedContext,
                    null
            );
        }
    }
}
