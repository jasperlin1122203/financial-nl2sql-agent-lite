package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.SqlValidationResult;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * L5 的 SQL 安全檢查 service。
 *
 * <p>這個類別是後續接 OpenAI 之前的安全閘門。AI 產生的 SQL 不能直接交給
 * database 執行，必須先確認它是 read-only、只有單一 statement，而且只查詢
 * 我們允許的金融資料表。</p>
 */
@Service
public class SqlValidator {

    private static final Set<String> ALLOWED_TABLES = Set.of(
            "companies",
            "daily_prices",
            "quarterly_financials",
            "valuation_metrics",
            "macro_indicators",
            "analyst_estimates",
            "sector_benchmarks"
    );

    private static final String[] BLOCKED_KEYWORDS = {
            "DROP",
            "DELETE",
            "UPDATE",
            "INSERT",
            "ALTER",
            "TRUNCATE",
            "CREATE",
            "MERGE",
            "GRANT",
            "REVOKE",
            "CALL",
            "EXECUTE"
    };

    private static final Pattern SELECT_PATTERN = Pattern.compile("^\\s*SELECT\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TABLE_REFERENCE_PATTERN = Pattern.compile(
            "\\b(FROM|JOIN)\\s+([a-zA-Z_][a-zA-Z0-9_\\.]*|\"[^\"]+\")",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 檢查 SQL 是否可以被執行。
     *
     * <p>L5 的策略故意保守。只要看不懂或不符合教學專案的查詢形狀，就拒絕。
     * 這比錯放一段危險 SQL 更安全，也更容易教學生理解安全邊界。</p>
     */
    public SqlValidationResult validate(String sql) {
        if (sql == null || sql.isBlank()) {
            return SqlValidationResult.unsafe("SQL 不可以是空的。");
        }

        String trimmedSql = sql.trim();
        String sqlWithoutTrailingSemicolon = removeSingleTrailingSemicolon(trimmedSql);
        String upperSql = sqlWithoutTrailingSemicolon.toUpperCase(Locale.ROOT);

        if (!SELECT_PATTERN.matcher(sqlWithoutTrailingSemicolon).find()) {
            return SqlValidationResult.unsafe("只允許 SELECT 查詢。");
        }

        if (sqlWithoutTrailingSemicolon.contains(";")) {
            return SqlValidationResult.unsafe("只允許單一 SQL statement，不允許用分號串接第二段指令。");
        }

        if (sqlWithoutTrailingSemicolon.contains("--") || sqlWithoutTrailingSemicolon.contains("/*")) {
            return SqlValidationResult.unsafe("不允許 SQL comment，避免用註解隱藏危險語句。");
        }

        for (String keyword : BLOCKED_KEYWORDS) {
            if (Pattern.compile("\\b" + keyword + "\\b", Pattern.CASE_INSENSITIVE).matcher(upperSql).find()) {
                return SqlValidationResult.unsafe("SQL 包含不允許的關鍵字：" + keyword + "。");
            }
        }

        if (usesCommaJoin(sqlWithoutTrailingSemicolon)) {
            return SqlValidationResult.unsafe("請使用明確的 JOIN 語法，不允許 comma-style join。");
        }

        Set<String> referencedTables = extractReferencedTables(sqlWithoutTrailingSemicolon);
        if (referencedTables.isEmpty()) {
            return SqlValidationResult.unsafe("SQL 必須查詢至少一個允許的金融資料表。");
        }

        for (String table : referencedTables) {
            if (!ALLOWED_TABLES.contains(table)) {
                return SqlValidationResult.unsafe("SQL 查詢了不允許的資料表：" + table + "。");
            }
        }

        return SqlValidationResult.passed();
    }

    private String removeSingleTrailingSemicolon(String sql) {
        if (sql.endsWith(";")) {
            return sql.substring(0, sql.length() - 1).trim();
        }
        return sql;
    }

    private boolean usesCommaJoin(String sql) {
        int fromIndex = sql.toUpperCase(Locale.ROOT).indexOf(" FROM ");
        if (fromIndex < 0) {
            return false;
        }
        String fromClause = sql.substring(fromIndex);
        return Pattern.compile("\\bFROM\\b[\\s\\S]*,\\s*[a-zA-Z_]", Pattern.CASE_INSENSITIVE).matcher(fromClause).find();
    }

    private Set<String> extractReferencedTables(String sql) {
        java.util.LinkedHashSet<String> tables = new java.util.LinkedHashSet<>();
        Matcher matcher = TABLE_REFERENCE_PATTERN.matcher(sql);
        while (matcher.find()) {
            tables.add(normalizeTableName(matcher.group(2)));
        }
        return tables;
    }

    private String normalizeTableName(String rawTableName) {
        String tableName = rawTableName.replace("\"", "").toLowerCase(Locale.ROOT);
        if (tableName.contains(".")) {
            String[] parts = tableName.split("\\.");
            return parts[parts.length - 1];
        }
        return tableName;
    }
}
