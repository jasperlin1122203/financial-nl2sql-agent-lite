package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.ColumnSchema;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.GlossaryTerm;
import com.example.financialnl2sql.model.RetrievedContext;
import com.example.financialnl2sql.model.RetrievedTable;
import org.springframework.stereotype.Service;

/**
 * 使用 OpenAI 產生 SQL 的 generator。
 *
 * <p>這個類別只負責「根據 retrieved context 和問題產生 SQL proposal」。
 * 它不驗證 SQL，也不執行 SQL。SQL 安全檢查仍然由 SqlValidator 負責。</p>
 */
@Service
public class OpenAiSqlGenerator {

    private final ResponsesClient responsesClient;
    private final SchemaRetrievalService schemaRetrievalService;
    private final OpenAiSqlResponseParser responseParser;

    public OpenAiSqlGenerator(
            ResponsesClient responsesClient,
            SchemaRetrievalService schemaRetrievalService,
            OpenAiSqlResponseParser responseParser
    ) {
        this.responsesClient = responsesClient;
        this.schemaRetrievalService = schemaRetrievalService;
        this.responseParser = responseParser;
    }

    public GeneratedSql generate(String question) {
        RetrievedContext retrievedContext = schemaRetrievalService.retrieve(question);
        String instructions = buildInstructions(retrievedContext);
        String modelText = responsesClient.createResponse(instructions, question);
        return responseParser.parse(modelText);
    }

    private String buildInstructions(RetrievedContext retrievedContext) {
        return """
                You are a governed NL2SQL generator for a teaching Spring Boot financial analytics project.

                Return only JSON. Do not return markdown. Do not explain outside JSON.

                JSON shape:
                {
                  "supported": true or false,
                  "intent": "short_snake_case_intent",
                  "sql": "single read-only SELECT statement or null",
                  "message": "short Traditional Chinese explanation"
                }

                Rules:
                - Generate SQL only for questions answerable from the allowed schema below.
                - SQL must be a single SELECT statement.
                - Do not use INSERT, UPDATE, DELETE, DROP, ALTER, CREATE, TRUNCATE, MERGE, GRANT, REVOKE, CALL, EXECUTE.
                - Do not use semicolon.
                - Do not use SQL comments.
                - Do not query INFORMATION_SCHEMA or system tables.
                - Use explicit JOIN syntax.
                - Prefer LIMIT 10 unless the user asks for a different small number.
                - If the question asks for prediction, investment advice, guaranteed future stock movement, or unavailable data, return supported=false and sql=null.
                - Use the retrieved glossary definitions as business rules.
                - Use only the retrieved schema tables below. Do not invent tables or columns.
                - When applicable, reuse one of these teaching intent names:
                  top_revenue_companies, low_pe_high_growth, average_pe_by_sector,
                  macro_snapshot, revenue_beat_estimates, eps_miss_estimates,
                  valuation_vs_sector_benchmark.

                Retrieved glossary:
                """ + buildGlossaryText(retrievedContext) + """

                Retrieved schema:
                """ + buildSchemaText(retrievedContext);
    }

    private String buildSchemaText(RetrievedContext retrievedContext) {
        StringBuilder builder = new StringBuilder();
        for (RetrievedTable retrievedTable : retrievedContext.tables()) {
            builder.append("- ")
                    .append(retrievedTable.tableName())
                    .append(" (")
                    .append(retrievedTable.reason())
                    .append(")")
                    .append("\n");
            for (ColumnSchema column : retrievedTable.columns()) {
                builder.append("  - ")
                        .append(column.columnName())
                        .append(" ")
                        .append(column.dataType())
                        .append(": ")
                        .append(column.description())
                        .append("\n");
            }
        }
        return builder.toString();
    }

    private String buildGlossaryText(RetrievedContext retrievedContext) {
        if (retrievedContext.glossaryTerms().isEmpty()) {
            return "- No matching glossary terms. Use only the retrieved schema.\n";
        }

        StringBuilder builder = new StringBuilder();
        for (GlossaryTerm term : retrievedContext.glossaryTerms()) {
            builder.append("- ")
                    .append(term.term())
                    .append(": ")
                    .append(term.definition())
                    .append(" SQL hint: ")
                    .append(term.sqlHint())
                    .append("\n");
        }
        return builder.toString();
    }
}
