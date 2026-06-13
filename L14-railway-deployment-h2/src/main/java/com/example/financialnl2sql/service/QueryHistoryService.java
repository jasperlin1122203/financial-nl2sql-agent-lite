package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.ClarificationPrompt;
import com.example.financialnl2sql.model.GeneratedSql;
import com.example.financialnl2sql.model.QueryHistoryEntry;
import com.example.financialnl2sql.model.RetrievedContext;
import com.example.financialnl2sql.model.SqlValidationResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

/**
 * L7 的 query history / observability service。
 *
 * <p>這個 service 的責任是把每一次 /api/ask 的重要決策記錄下來：
 * 使用者問什麼、哪個 generator 產生 SQL、validator 是否放行、
 * 查詢是否成功、回傳幾列資料、錯誤原因是什麼。</p>
 *
 * <p>這類 log 在真實 AI data agent 很重要，因為你不能只看最後答案。
 * 你需要能回頭追蹤 AI 做過哪些事，才能 debug、安全審查、改善 prompt。</p>
 */
@Service
public class QueryHistoryService {

    private final JdbcTemplate jdbcTemplate;

    public QueryHistoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 寫入一筆 query history，並回傳新產生的 id。
     *
     * <p>validationResult 在 UNSUPPORTED 場景會是 null，因為問題沒有產生 SQL，
     * 也就不會進入 validator。</p>
     */
    public Long record(
            String question,
            String status,
            GeneratedSql generatedSql,
            RetrievedContext retrievedContext,
            ClarificationPrompt clarification,
            SqlValidationResult validationResult,
            int rowCount,
            String errorMessage
    ) {
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    """
                    INSERT INTO query_history (
                        question,
                        status,
                        generator_source,
                        intent,
                        generated_sql,
                        retrieved_tables,
                        retrieved_glossary_terms,
                        clarification_question,
                        clarification_options,
                        safe,
                        validation_reason,
                        row_count,
                        error_message,
                        created_at
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                    """,
                    new String[]{"id"}
            );

            statement.setString(1, question);
            statement.setString(2, status);
            statement.setString(3, generatedSql.source());
            statement.setString(4, generatedSql.intent());
            setNullableString(statement, 5, generatedSql.sql());
            setNullableString(statement, 6, joinOrNull(retrievedContext == null ? List.of() : retrievedContext.tableNames()));
            setNullableString(statement, 7, joinOrNull(retrievedContext == null ? List.of() : retrievedContext.glossaryTermNames()));
            setNullableString(statement, 8, clarification == null ? null : clarification.question());
            setNullableString(statement, 9, joinClarificationOptionsOrNull(clarificationOptionLabels(clarification)));

            if (validationResult == null) {
                statement.setNull(10, Types.BOOLEAN);
                statement.setNull(11, Types.VARCHAR);
            } else {
                statement.setBoolean(10, validationResult.safe());
                statement.setString(11, validationResult.reason());
            }

            statement.setInt(12, rowCount);
            setNullableString(statement, 13, errorMessage);
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    /**
     * 回傳最近的 query history。
     *
     * <p>limit 會被限制在 1 到 100 之間，避免 API 一次吐出過多資料。</p>
     */
    public List<QueryHistoryEntry> findRecent(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return jdbcTemplate.query(
                """
                SELECT id,
                       question,
                       status,
                       generator_source,
                       intent,
                       generated_sql,
                       retrieved_tables,
                       retrieved_glossary_terms,
                       clarification_question,
                       clarification_options,
                       safe,
                       validation_reason,
                       row_count,
                       error_message,
                       created_at
                FROM query_history
                ORDER BY id DESC
                LIMIT ?
                """,
                (rs, rowNum) -> mapEntry(rs),
                safeLimit
        );
    }

    /**
     * 用 id 查詢單筆 query history。
     */
    public Optional<QueryHistoryEntry> findById(long id) {
        List<QueryHistoryEntry> entries = jdbcTemplate.query(
                """
                SELECT id,
                       question,
                       status,
                       generator_source,
                       intent,
                       generated_sql,
                       retrieved_tables,
                       retrieved_glossary_terms,
                       clarification_question,
                       clarification_options,
                       safe,
                       validation_reason,
                       row_count,
                       error_message,
                       created_at
                FROM query_history
                WHERE id = ?
                """,
                (rs, rowNum) -> mapEntry(rs),
                id
        );

        return entries.stream().findFirst();
    }

    private QueryHistoryEntry mapEntry(java.sql.ResultSet rs) throws java.sql.SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        return new QueryHistoryEntry(
                rs.getLong("id"),
                rs.getString("question"),
                rs.getString("status"),
                rs.getString("generator_source"),
                rs.getString("intent"),
                rs.getString("generated_sql"),
                splitList(rs.getString("retrieved_tables")),
                splitList(rs.getString("retrieved_glossary_terms")),
                rs.getString("clarification_question"),
                splitPipeList(rs.getString("clarification_options")),
                rs.getObject("safe", Boolean.class),
                rs.getString("validation_reason"),
                rs.getInt("row_count"),
                rs.getString("error_message"),
                createdAt == null ? null : createdAt.toLocalDateTime()
        );
    }

    private void setNullableString(PreparedStatement statement, int index, String value)
            throws java.sql.SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private String joinOrNull(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return String.join(",", values);
    }

    private String joinClarificationOptionsOrNull(List<String> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return String.join(" | ", values);
    }

    private List<String> clarificationOptionLabels(ClarificationPrompt clarification) {
        if (clarification == null || clarification.options() == null) {
            return List.of();
        }
        return clarification.options().stream()
                .map(option -> option.label() + ": " + option.refinedQuestion())
                .toList();
    }

    private List<String> splitList(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(part -> !part.isBlank())
                .toList();
    }

    private List<String> splitPipeList(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split("\\|"))
                .map(String::trim)
                .filter(part -> !part.isBlank())
                .toList();
    }
}
