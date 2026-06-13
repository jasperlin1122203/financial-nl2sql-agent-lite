package com.example.financialnl2sql.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 負責執行 SQL 的 service。
 *
 * <p>L4 的 SQL 來自後端固定模板，所以這裡先直接執行。
 * L5 會在這層之前加入 SQL Validator，確保未來 AI 產生的 SQL
 * 也必須通過安全檢查才能進到這裡。</p>
 */
@Service
public class QueryExecutionService {

    private final JdbcTemplate jdbcTemplate;

    public QueryExecutionService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 執行 SELECT SQL，並把結果轉成 JSON 友善的 List<Map>。
     *
     * <p>JdbcTemplate.queryForList 可以處理不同欄位形狀的查詢結果，
     * 很適合 NL2SQL，因為不同問題會回傳不同 columns。</p>
     */
    public List<Map<String, Object>> execute(String sql) {
        return jdbcTemplate.queryForList(sql);
    }
}
