package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.AgentTraceStep;
import com.example.financialnl2sql.model.AskResponse;
import com.example.financialnl2sql.model.ClarificationPrompt;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.RetrievedContext;
import com.example.financialnl2sql.model.SqlValidationResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
     * <p>L14 的流程是：
     * question -> RAG-lite retrieval -> clarification detector -> SQL generator -> SQL validator
     * -> JdbcTemplate execution -> query_history -> AskResponse + agent trace。
     * 如果問題不支援，系統會回傳 UNSUPPORTED，不會執行任何 SQL。</p>
     */
    public AskResponse ask(String question) {
        List<AgentTraceStep> trace = new ArrayList<>();

        RetrievedContext retrievedContext = schemaRetrievalService.retrieve(question);
        trace.add(traceStep(
                "retrieval",
                "completed",
                "Retrieved relevant schema tables and glossary terms before SQL generation.",
                details(
                        "tables", retrievedContext.tableNames(),
                        "glossaryTerms", retrievedContext.glossaryTermNames()
                )
        ));

        ClarificationPrompt clarification = clarificationService.detect(question).orElse(null);
        if (clarification != null) {
            trace.add(traceStep(
                    "clarification",
                    "needs_clarification",
                    "The question is too ambiguous to safely choose one financial metric.",
                    details(
                            "question", clarification.question(),
                            "reason", clarification.reason(),
                            "options", clarification.options().stream().map(option -> option.label()).toList()
                    )
            ));
            trace.add(traceStep(
                    "sql_generation",
                    "skipped",
                    "SQL generation was skipped because the agent needs the user to choose a metric first.",
                    details()
            ));
            trace.add(traceStep(
                    "validation",
                    "skipped",
                    "No SQL was generated, so there is nothing to validate.",
                    details()
            ));
            trace.add(traceStep(
                    "execution",
                    "skipped",
                    "No SQL was executed.",
                    details()
            ));
            trace.add(traceStep(
                    "final_response",
                    "needs_clarification",
                    "Returned clarification options to the user.",
                    details("status", "NEEDS_CLARIFICATION")
            ));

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
                    "L14",
                    historyId,
                    question,
                    clarificationDecision.intent(),
                    null,
                    0,
                    List.of(),
                    clarification.question(),
                    clarificationDecision.source(),
                    retrievedContext,
                    clarification,
                    trace
            );
        }

        trace.add(traceStep(
                "clarification",
                "completed",
                "The question is specific enough to continue.",
                details()
        ));

        GeneratedSql generatedSql = sqlGenerator.generate(question);
        if (!generatedSql.supported()) {
            trace.add(traceStep(
                    "sql_generation",
                    "unsupported",
                    "The SQL generator could not map this request to a supported analytical intent.",
                    details(
                            "intent", generatedSql.intent(),
                            "source", generatedSql.source(),
                            "message", generatedSql.message()
                    )
            ));
            trace.add(traceStep(
                    "validation",
                    "skipped",
                    "No SQL was generated, so validation was skipped.",
                    details()
            ));
            trace.add(traceStep(
                    "execution",
                    "skipped",
                    "No SQL was executed.",
                    details()
            ));
            trace.add(traceStep(
                    "final_response",
                    "unsupported",
                    "Returned an unsupported response instead of guessing.",
                    details("status", "UNSUPPORTED")
            ));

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
                    "L14",
                    historyId,
                    question,
                    generatedSql.intent(),
                    null,
                    0,
                    List.of(),
                    generatedSql.message(),
                    generatedSql.source(),
                    retrievedContext,
                    null,
                    trace
            );
        }

        trace.add(traceStep(
                "sql_generation",
                "completed",
                "Generated a candidate read-only SQL query.",
                details(
                        "intent", generatedSql.intent(),
                        "source", generatedSql.source(),
                        "sql", generatedSql.sql()
                )
        ));

        SqlValidationResult validationResult = sqlValidator.validate(generatedSql.sql());
        if (!validationResult.safe()) {
            trace.add(traceStep(
                    "validation",
                    "blocked",
                    "The SQL validator rejected the generated SQL before execution.",
                    details(
                            "safe", false,
                            "reason", validationResult.reason()
                    )
            ));
            trace.add(traceStep(
                    "execution",
                    "skipped",
                    "Unsafe SQL was not executed.",
                    details()
            ));
            trace.add(traceStep(
                    "final_response",
                    "rejected",
                    "Returned a rejected response with the validation reason.",
                    details("status", "REJECTED")
            ));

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
                    "L14",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    0,
                    List.of(),
                    validationResult.reason(),
                    generatedSql.source(),
                    retrievedContext,
                    null,
                    trace
            );
        }

        trace.add(traceStep(
                "validation",
                "completed",
                "The SQL validator approved the query as read-only and within allowed tables.",
                details(
                        "safe", true,
                        "reason", validationResult.reason()
                )
        ));

        try {
            List<Map<String, Object>> rows = queryExecutionService.execute(generatedSql.sql());
            trace.add(traceStep(
                    "execution",
                    "completed",
                    "Executed the validated SQL with JdbcTemplate.",
                    details("rowCount", rows.size())
            ));
            trace.add(traceStep(
                    "final_response",
                    "success",
                    "Returned SQL, result rows, retrieved context, and trace to the UI.",
                    details("status", "SUCCESS", "rowCount", rows.size())
            ));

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
                    "L14",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    rows.size(),
                    rows,
                    generatedSql.message(),
                    generatedSql.source(),
                    retrievedContext,
                    null,
                    trace
            );
        } catch (RuntimeException e) {
            String errorMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
            trace.add(traceStep(
                    "execution",
                    "failed",
                    "SQL passed validation but failed at database execution time.",
                    details("error", errorMessage)
            ));
            trace.add(traceStep(
                    "final_response",
                    "error",
                    "Returned an error response and stored the failure in query history.",
                    details("status", "ERROR", "error", errorMessage)
            ));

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
                    "L14",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    0,
                    List.of(),
                    "SQL 通過安全檢查，但執行失敗。請查看 query history detail。",
                    generatedSql.source(),
                    retrievedContext,
                    null,
                    trace
            );
        }
    }

    private AgentTraceStep traceStep(String step, String status, String summary, Map<String, Object> details) {
        return new AgentTraceStep(step, status, summary, details);
    }

    private Map<String, Object> details(Object... keyValues) {
        Map<String, Object> details = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            details.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return details;
    }
}

