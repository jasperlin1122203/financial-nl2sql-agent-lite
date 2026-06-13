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
 * <p>這個 service 是 L6 的核心。Controller 不應該知道如何產生 SQL、
 * 如何執行 SQL、如何組 response。Controller 只呼叫這個 service，
 * 由這裡串起整條資料流。</p>
 */
@Service
public class Nl2SqlService {

    private final HybridSqlGenerator sqlGenerator;
    private final SqlValidator sqlValidator;
    private final QueryExecutionService queryExecutionService;

    public Nl2SqlService(
            HybridSqlGenerator sqlGenerator,
            SqlValidator sqlValidator,
            QueryExecutionService queryExecutionService
    ) {
        this.sqlGenerator = sqlGenerator;
        this.sqlValidator = sqlValidator;
        this.queryExecutionService = queryExecutionService;
    }

    /**
     * 處理使用者問題。
     *
     * <p>L6 的流程是：
     * question -> hybrid SQL generator -> SQL validator -> JdbcTemplate execution -> AskResponse。
     * 如果問題不支援，系統會回傳 UNSUPPORTED，不會執行任何 SQL。</p>
     */
    public AskResponse ask(String question) {
        GeneratedSql generatedSql = sqlGenerator.generate(question);
        if (!generatedSql.supported()) {
            return new AskResponse(
                    "UNSUPPORTED",
                    "L6",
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
            return new AskResponse(
                    "REJECTED",
                    "L6",
                    question,
                    generatedSql.intent(),
                    generatedSql.sql(),
                    0,
                    List.of(),
                    validationResult.reason(),
                    generatedSql.source()
            );
        }

        List<Map<String, Object>> rows = queryExecutionService.execute(generatedSql.sql());
        return new AskResponse(
                "SUCCESS",
                "L6",
                question,
                generatedSql.intent(),
                generatedSql.sql(),
                rows.size(),
                rows,
                generatedSql.message(),
                generatedSql.source()
        );
    }
}
