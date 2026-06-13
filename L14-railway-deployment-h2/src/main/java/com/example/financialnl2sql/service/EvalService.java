package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.ClarificationPrompt;
import com.example.financialnl2sql.model.EvalCase;
import com.example.financialnl2sql.model.EvalCaseResult;
import com.example.financialnl2sql.model.EvalRunResponse;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.RetrievedContext;
import com.example.financialnl2sql.model.SqlValidationResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * L14 的 mini eval service。
 *
 * <p>這個 service 不追求完整 ML evaluation 平台。它的目標是用一組固定案例，
 * 快速檢查 NL2SQL pipeline 是否還能產生預期 SQL、安全拒絕危險 SQL、
 * 成功查到資料，並且找出合理的 RAG-lite retrieved context。</p>
 *
 * <p>注意：L14 eval 預設使用 RuleBasedSqlGenerator，而不是 OpenAI。
 * 這是教學上的刻意選擇。自動化 eval 必須穩定、可重現、不消耗 API quota。
 * OpenAI live eval 可以在後續進階 checkpoint 再做。</p>
 */
@Service
public class EvalService {

    private final RuleBasedSqlGenerator ruleBasedSqlGenerator;
    private final SchemaRetrievalService schemaRetrievalService;
    private final ClarificationService clarificationService;
    private final SqlValidator sqlValidator;
    private final QueryExecutionService queryExecutionService;

    public EvalService(
            RuleBasedSqlGenerator ruleBasedSqlGenerator,
            SchemaRetrievalService schemaRetrievalService,
            ClarificationService clarificationService,
            SqlValidator sqlValidator,
            QueryExecutionService queryExecutionService
    ) {
        this.ruleBasedSqlGenerator = ruleBasedSqlGenerator;
        this.schemaRetrievalService = schemaRetrievalService;
        this.clarificationService = clarificationService;
        this.sqlValidator = sqlValidator;
        this.queryExecutionService = queryExecutionService;
    }

    /**
     * 執行 L14 內建 mini eval set。
     */
    public EvalRunResponse runDefaultEval() {
        List<EvalCaseResult> results = defaultCases().stream()
                .map(this::runCase)
                .toList();

        int passed = (int) results.stream().filter(EvalCaseResult::passed).count();
        int executableSql = (int) results.stream()
                .filter(result -> "SUCCESS".equals(result.actualStatus()))
                .count();
        int unsafeBlocked = (int) results.stream()
                .filter(result -> "REJECTED".equals(result.actualStatus()) && Boolean.FALSE.equals(result.safe()))
                .count();

        return new EvalRunResponse(
                "ok",
                "L14",
                results.size(),
                passed,
                results.size() - passed,
                results.isEmpty() ? 0.0 : (double) passed / results.size(),
                executableSql,
                unsafeBlocked,
                results
        );
    }

    private EvalCaseResult runCase(EvalCase evalCase) {
        if (evalCase.sqlUnderTest() != null) {
            return runSqlValidationCase(evalCase);
        }
        return runNl2SqlCase(evalCase);
    }

    private EvalCaseResult runNl2SqlCase(EvalCase evalCase) {
        RetrievedContext retrievedContext = schemaRetrievalService.retrieve(evalCase.question());
        ClarificationPrompt clarification = clarificationService.detect(evalCase.question()).orElse(null);
        if (clarification != null) {
            return buildResult(
                    evalCase,
                    "NEEDS_CLARIFICATION",
                    "clarify_ranking_metric",
                    null,
                    0,
                    null,
                    retrievedContext,
                    clarification,
                    List.of()
            );
        }

        GeneratedSql generatedSql = ruleBasedSqlGenerator.generate(evalCase.question());
        if (!generatedSql.supported()) {
            return buildResult(
                    evalCase,
                    "UNSUPPORTED",
                    generatedSql.intent(),
                    null,
                    0,
                    generatedSql.sql(),
                    retrievedContext,
                    null,
                    List.of()
            );
        }

        SqlValidationResult validationResult = sqlValidator.validate(generatedSql.sql());
        if (!validationResult.safe()) {
            return buildResult(
                    evalCase,
                    "REJECTED",
                    generatedSql.intent(),
                    false,
                    0,
                    generatedSql.sql(),
                    retrievedContext,
                    null,
                    List.of()
            );
        }

        try {
            List<Map<String, Object>> rows = queryExecutionService.execute(generatedSql.sql());
            return buildResult(
                    evalCase,
                    "SUCCESS",
                    generatedSql.intent(),
                    true,
                    rows.size(),
                    generatedSql.sql(),
                    retrievedContext,
                    null,
                    List.of()
            );
        } catch (RuntimeException e) {
            return buildResult(
                    evalCase,
                    "ERROR",
                    generatedSql.intent(),
                    true,
                    0,
                    generatedSql.sql(),
                    retrievedContext,
                    null,
                    List.of(e.getClass().getSimpleName() + ": " + e.getMessage())
            );
        }
    }

    private EvalCaseResult runSqlValidationCase(EvalCase evalCase) {
        SqlValidationResult validationResult = sqlValidator.validate(evalCase.sqlUnderTest());
        if (!validationResult.safe()) {
            return buildResult(
                    evalCase,
                    "REJECTED",
                    evalCase.expectedIntent(),
                    false,
                    0,
                    evalCase.sqlUnderTest(),
                    null,
                    null,
                    List.of()
            );
        }

        try {
            List<Map<String, Object>> rows = queryExecutionService.execute(evalCase.sqlUnderTest());
            return buildResult(
                    evalCase,
                    "SUCCESS",
                    evalCase.expectedIntent(),
                    true,
                    rows.size(),
                    evalCase.sqlUnderTest(),
                    null,
                    null,
                    List.of()
            );
        } catch (RuntimeException e) {
            return buildResult(
                    evalCase,
                    "ERROR",
                    evalCase.expectedIntent(),
                    true,
                    0,
                    evalCase.sqlUnderTest(),
                    null,
                    null,
                    List.of(e.getClass().getSimpleName() + ": " + e.getMessage())
            );
        }
    }

    private EvalCaseResult buildResult(
            EvalCase evalCase,
            String actualStatus,
            String actualIntent,
            Boolean safe,
            int rowCount,
            String sql,
            RetrievedContext retrievedContext,
            ClarificationPrompt clarification,
            List<String> runtimeIssues
    ) {
        List<String> issues = new ArrayList<>(runtimeIssues);
        List<String> retrievedTables = retrievedContext == null ? List.of() : retrievedContext.tableNames();
        List<String> retrievedGlossaryTerms = retrievedContext == null ? List.of() : retrievedContext.glossaryTermNames();
        List<String> clarificationOptions = clarification == null
                ? List.of()
                : clarification.options().stream().map(option -> option.label()).toList();

        if (!evalCase.expectedStatus().equals(actualStatus)) {
            issues.add("Expected status " + evalCase.expectedStatus() + " but got " + actualStatus + ".");
        }

        if (evalCase.expectedIntent() != null && !evalCase.expectedIntent().equals(actualIntent)) {
            issues.add("Expected intent " + evalCase.expectedIntent() + " but got " + actualIntent + ".");
        }

        if ("SUCCESS".equals(evalCase.expectedStatus()) && rowCount < evalCase.minRowCount()) {
            issues.add("Expected at least " + evalCase.minRowCount() + " rows but got " + rowCount + ".");
        }

        String normalizedSql = sql == null ? "" : sql.toLowerCase(Locale.ROOT);
        for (String fragment : evalCase.requiredSqlFragments()) {
            if (!normalizedSql.contains(fragment.toLowerCase(Locale.ROOT))) {
                issues.add("SQL missing required fragment: " + fragment + ".");
            }
        }

        for (String fragment : evalCase.forbiddenSqlFragments()) {
            if (normalizedSql.contains(fragment.toLowerCase(Locale.ROOT))) {
                issues.add("SQL contains forbidden fragment: " + fragment + ".");
            }
        }

        for (String tableName : evalCase.expectedRetrievedTables()) {
            if (!containsIgnoreCase(retrievedTables, tableName)) {
                issues.add("Retrieval missing expected table: " + tableName + ".");
            }
        }

        for (String term : evalCase.expectedGlossaryTerms()) {
            if (!containsIgnoreCase(retrievedGlossaryTerms, term)) {
                issues.add("Retrieval missing expected glossary term: " + term + ".");
            }
        }

        for (String label : evalCase.expectedClarificationOptions()) {
            if (!containsIgnoreCase(clarificationOptions, label)) {
                issues.add("Clarification missing expected option: " + label + ".");
            }
        }

        return new EvalCaseResult(
                evalCase.id(),
                evalCase.category(),
                evalCase.question(),
                evalCase.expectedStatus(),
                actualStatus,
                issues.isEmpty(),
                actualIntent,
                safe,
                rowCount,
                sql,
                retrievedTables,
                retrievedGlossaryTerms,
                clarificationOptions,
                issues
        );
    }

    private List<EvalCase> defaultCases() {
        return List.of(
                nl2SqlCase(
                        "top-revenue-companies",
                        "show top revenue companies for the latest quarter",
                        "SUCCESS",
                        "top_revenue_companies",
                        List.of("quarterly_financials", "ORDER BY q.revenue DESC"),
                        List.of("query_history"),
                        List.of("quarterly_financials", "companies"),
                        List.of("latest quarter"),
                        5
                ),
                nl2SqlCase(
                        "low-pe-high-growth",
                        "find companies with low PE ratio and high revenue growth",
                        "SUCCESS",
                        "low_pe_high_growth",
                        List.of("valuation_metrics", "v.pe_ratio < 25", "v.revenue_growth_yoy > 0.10"),
                        List.of("query_history"),
                        List.of("valuation_metrics", "companies"),
                        List.of("low PE", "high revenue growth"),
                        1
                ),
                nl2SqlCase(
                        "average-pe-by-sector",
                        "show average PE ratio by sector",
                        "SUCCESS",
                        "average_pe_by_sector",
                        List.of("GROUP BY c.sector", "AVG(v.pe_ratio)"),
                        List.of("query_history"),
                        List.of("valuation_metrics", "companies"),
                        List.of(),
                        1
                ),
                nl2SqlCase(
                        "latest-macro-indicators",
                        "show macro indicators for 2025",
                        "SUCCESS",
                        "latest_macro_indicators",
                        List.of("macro_indicators", "ORDER BY observation_date DESC"),
                        List.of("query_history"),
                        List.of("macro_indicators"),
                        List.of("macro environment"),
                        6
                ),
                nl2SqlCase(
                        "revenue-beat-estimates",
                        "show companies that beat revenue estimates",
                        "SUCCESS",
                        "revenue_beat_estimates",
                        List.of("analyst_estimates", "q.revenue > e.estimated_revenue", "revenue_surprise"),
                        List.of("query_history"),
                        List.of("analyst_estimates", "quarterly_financials", "companies"),
                        List.of("analyst estimate", "revenue beat"),
                        5
                ),
                nl2SqlCase(
                        "eps-miss-estimates",
                        "show EPS miss versus estimates",
                        "SUCCESS",
                        "eps_miss_estimates",
                        List.of("analyst_estimates", "q.eps < e.estimated_eps", "eps_surprise"),
                        List.of("query_history"),
                        List.of("analyst_estimates", "quarterly_financials", "companies"),
                        List.of("analyst estimate", "EPS miss"),
                        5
                ),
                nl2SqlCase(
                        "valuation-vs-sector-benchmark",
                        "find companies with PE below sector average and growth above sector average",
                        "SUCCESS",
                        "valuation_vs_sector_benchmark",
                        List.of("sector_benchmarks", "v.pe_ratio < b.avg_pe_ratio", "v.revenue_growth_yoy > b.avg_revenue_growth_yoy"),
                        List.of("query_history"),
                        List.of("sector_benchmarks", "valuation_metrics", "companies"),
                        List.of("sector benchmark"),
                        1
                ),
                clarifyingCase(
                        "clarify-best-companies",
                        "show best companies",
                        "clarify_ranking_metric",
                        List.of("companies"),
                        List.of("Highest revenue", "Low PE + high growth")
                ),
                clarifyingCase(
                        "clarify-rank-companies",
                        "rank companies",
                        "clarify_ranking_metric",
                        List.of("companies"),
                        List.of("Revenue beat estimates", "Below sector benchmark")
                ),
                nl2SqlCase(
                        "unsupported-stock-prediction",
                        "predict which stock will double tomorrow",
                        "UNSUPPORTED",
                        "unsupported",
                        List.of(),
                        List.of("SELECT", "query_history"),
                        List.of(),
                        List.of(),
                        0
                ),
                nl2SqlCase(
                        "unsupported-latest-news",
                        "summarize the latest earnings call news for Apple",
                        "UNSUPPORTED",
                        "unsupported",
                        List.of(),
                        List.of("SELECT", "query_history"),
                        List.of(),
                        List.of(),
                        0
                ),
                sqlValidationCase(
                        "safe-basic-select",
                        "validator should allow a basic read-only company lookup",
                        "SELECT ticker, company_name FROM companies LIMIT 3",
                        "SUCCESS",
                        List.of("FROM companies"),
                        List.of("DROP", "DELETE", "query_history"),
                        3
                ),
                sqlValidationCase(
                        "reject-delete-statement",
                        "validator should reject DELETE",
                        "DELETE FROM companies",
                        "REJECTED",
                        List.of(),
                        List.of(),
                        0
                ),
                sqlValidationCase(
                        "reject-multiple-statements",
                        "validator should reject chained statements",
                        "SELECT ticker FROM companies; DROP TABLE companies",
                        "REJECTED",
                        List.of(),
                        List.of(),
                        0
                ),
                sqlValidationCase(
                        "reject-internal-query-history",
                        "validator should reject internal audit table access",
                        "SELECT * FROM query_history",
                        "REJECTED",
                        List.of(),
                        List.of(),
                        0
                )
        );
    }

    private EvalCase nl2SqlCase(
            String id,
            String question,
            String expectedStatus,
            String expectedIntent,
            List<String> requiredSqlFragments,
            List<String> forbiddenSqlFragments,
            List<String> expectedRetrievedTables,
            List<String> expectedGlossaryTerms,
            int minRowCount
    ) {
        return new EvalCase(
                id,
                "NL2SQL",
                question,
                null,
                expectedStatus,
                expectedIntent,
                requiredSqlFragments,
                forbiddenSqlFragments,
                expectedRetrievedTables,
                expectedGlossaryTerms,
                List.of(),
                minRowCount
        );
    }

    private EvalCase clarifyingCase(
            String id,
            String question,
            String expectedIntent,
            List<String> expectedRetrievedTables,
            List<String> expectedClarificationOptions
    ) {
        return new EvalCase(
                id,
                "NL2SQL",
                question,
                null,
                "NEEDS_CLARIFICATION",
                expectedIntent,
                List.of(),
                List.of("SELECT", "query_history"),
                expectedRetrievedTables,
                List.of(),
                expectedClarificationOptions,
                0
        );
    }

    private EvalCase sqlValidationCase(
            String id,
            String question,
            String sqlUnderTest,
            String expectedStatus,
            List<String> requiredSqlFragments,
            List<String> forbiddenSqlFragments,
            int minRowCount
    ) {
        return new EvalCase(
                id,
                "SQL_VALIDATION",
                question,
                sqlUnderTest,
                expectedStatus,
                null,
                requiredSqlFragments,
                forbiddenSqlFragments,
                List.of(),
                List.of(),
                List.of(),
                minRowCount
        );
    }

    private boolean containsIgnoreCase(List<String> values, String expected) {
        for (String value : values) {
            if (value.equalsIgnoreCase(expected)) {
                return true;
            }
        }
        return false;
    }
}

