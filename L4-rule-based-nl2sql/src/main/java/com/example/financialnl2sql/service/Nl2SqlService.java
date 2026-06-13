package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.AskResponse;
import com.example.financialnl2sql.model.GeneratedSql;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * NL2SQL 主流程 orchestration service。
 *
 * <p>這個 service 是 L4 的核心。Controller 不應該知道如何產生 SQL、
 * 如何執行 SQL、如何組 response。Controller 只呼叫這個 service，
 * 由這裡串起整條資料流。</p>
 */
@Service
public class Nl2SqlService {

    private final RuleBasedSqlGenerator sqlGenerator;
    private final QueryExecutionService queryExecutionService;

    public Nl2SqlService(RuleBasedSqlGenerator sqlGenerator, QueryExecutionService queryExecutionService) {
        this.sqlGenerator = sqlGenerator;
        this.queryExecutionService = queryExecutionService;
    }

    /**
     * 處理使用者問題。
     *
     * <p>L4 的流程是：
     * question -> rule-based SQL generator -> JdbcTemplate execution -> AskResponse。
     * 如果問題不支援，系統會回傳 UNSUPPORTED，不會執行任何 SQL。</p>
     */
    public AskResponse ask(String question) {
        GeneratedSql generatedSql = sqlGenerator.generate(question);
        if (!generatedSql.supported()) {
            return new AskResponse(
                    "UNSUPPORTED",
                    "L4",
                    question,
                    generatedSql.intent(),
                    null,
                    0,
                    List.of(),
                    generatedSql.message()
            );
        }

        List<Map<String, Object>> rows = queryExecutionService.execute(generatedSql.sql());
        return new AskResponse(
                "SUCCESS",
                "L4",
                question,
                generatedSql.intent(),
                generatedSql.sql(),
                rows.size(),
                rows,
                generatedSql.message()
        );
    }
}
