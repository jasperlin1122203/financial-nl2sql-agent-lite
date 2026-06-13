package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.ColumnSchema;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.SchemaCatalogResponse;
import com.example.financialnl2sql.model.TableSchema;
import org.springframework.stereotype.Service;

/**
 * 使用 OpenAI 產生 SQL 的 generator。
 *
 * <p>這個類別只負責「根據 schema catalog 和問題產生 SQL proposal」。
 * 它不驗證 SQL，也不執行 SQL。SQL 安全檢查仍然由 SqlValidator 負責。</p>
 */
@Service
public class OpenAiSqlGenerator {

    private final ResponsesClient responsesClient;
    private final SchemaCatalogService schemaCatalogService;
    private final OpenAiSqlResponseParser responseParser;

    public OpenAiSqlGenerator(
            ResponsesClient responsesClient,
            SchemaCatalogService schemaCatalogService,
            OpenAiSqlResponseParser responseParser
    ) {
        this.responsesClient = responsesClient;
        this.schemaCatalogService = schemaCatalogService;
        this.responseParser = responseParser;
    }

    public GeneratedSql generate(String question) {
        String instructions = buildInstructions(schemaCatalogService.getCatalog());
        String modelText = responsesClient.createResponse(instructions, question);
        return responseParser.parse(modelText);
    }

    private String buildInstructions(SchemaCatalogResponse catalog) {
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

                Allowed schema:
                """ + buildSchemaText(catalog);
    }

    private String buildSchemaText(SchemaCatalogResponse catalog) {
        StringBuilder builder = new StringBuilder();
        for (TableSchema table : catalog.tables()) {
            builder.append("- ").append(table.tableName()).append(": ").append(table.description()).append("\n");
            for (ColumnSchema column : table.columns()) {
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
}
