package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.AskResponse;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.SqlValidationResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * NL2SQL 主流程 orchestration service。
 *
 * <p>這個 service 是 L7 的核心。Controller 不應該知道如何產生 SQL、
 * 如何執行 SQL、如何組 response。Controller 只呼叫這個 service，
 * 由這裡串起整條資料流。</p>
 */
@Service
public class Nl2SqlService {

    private final SqlGenerator sqlGenerator;
    private final SqlValidator sqlValidator;
    private final QueryExecutionService queryExecutionService;
    private final QueryHistoryService queryHistoryService;

    public Nl2SqlService(
            SqlGenerator sqlGenerator,
            SqlValidator sqlValidator,
            QueryExecutionService queryExecutionService,
            QueryHistoryService queryHistoryService
    ) {
        this.sqlGenerator = sqlGenerator;
        this.sqlValidator = sqlValidator;
        this.queryExecutionService = queryExecutionService;
        this.queryHistoryService = queryHistoryService;
    }

    /**
     * 處理使用者問題。
     *
     * <p>L7 的流程是：
     * question -> SQL generator -> SQL validator -> JdbcTemplate execution -> query_history -> AskResponse。
     * 如果問題不支援，系統會回傳 UNSUPPORTED，不會執行任何 SQL。</p>
     */
    public AskResponse ask(String question) {
        GeneratedSql generatedSql = sqlGenerator.generate(question);
        if (!generatedSql.supported()) {
            Long historyId = queryHistoryService.record(
                    question,
                    "UNSUPPORTED",
                    generatedSql,
                    null,
                    0,
                    null
            );
            return new AskResponse(
                    "UNSUPPORTED",
                    "L7",
                    historyId,
                    question,
                    generatedSql.intent(),
                    null,
                    0,
                    List.of(),
                    generatedSql.message(),
                    generatedSql.source()
            );
        }

        SqlValidationResult validationResult = sqlValidator.validate(generatedSql.sql());
        if (!validationResult.safe()) {
            Long historyId = queryHistoryService.record(
                    question,
                    "REJECTED",
                    generatedSql,
                    validationResult,
                    0,
                    null
            );
            return new AskResponse(
                    "REJECTED",
                    "L7",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    0,
                    List.of(),
                    validationResult.reason(),
                    generatedSql.source()
            );
        }

        try {
            List<Map<String, Object>> rows = queryExecutionService.execute(generatedSql.sql());
            Long historyId = queryHistoryService.record(
                    question,
                    "SUCCESS",
                    generatedSql,
                    validationResult,
                    rows.size(),
                    null
            );
            return new AskResponse(
                    "SUCCESS",
                    "L7",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    rows.size(),
                    rows,
                    generatedSql.message(),
                    generatedSql.source()
            );
        } catch (RuntimeException e) {
            String errorMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
            Long historyId = queryHistoryService.record(
                    question,
                    "ERROR",
                    generatedSql,
                    validationResult,
                    0,
                    errorMessage
            );
            return new AskResponse(
                    "ERROR",
                    "L7",
                    historyId,
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    0,
                    List.of(),
                    "SQL 通過安全檢查，但執行失敗。請查看 query history detail。",
                    generatedSql.source()
            );
        }
    }
}
