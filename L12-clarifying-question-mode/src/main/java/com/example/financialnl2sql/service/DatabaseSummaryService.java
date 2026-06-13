package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.DatabaseSummaryResponse;
import com.example.financialnl2sql.model.TableCount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 從金融資料庫讀取簡單中繼資料的應用程式服務。
 *
 * <p>服務類別的責任：放不應該寫在控制器裡的業務與應用程式邏輯。
 * L2 的邏輯還很小，但先分出服務類別，可以為後續 checkpoint
 * 做準備；之後服務類別會負責產生 SQL、驗證 SQL、執行查詢、
 * 記錄歷史。</p>
 */
@Service
public class DatabaseSummaryService {

    /**
     * 後端控制的資料表白名單，用來決定哪些表可以出現在 summary。
     *
     * <p>L2 刻意把這份清單寫死。這樣端點結果會固定且可重現，
     * 也避免學生不小心查到 H2 系統資料表，或未來的內部稽核資料表。</p>
     */
    private static final List<String> FINANCIAL_TABLES = List.of(
            "companies",
            "daily_prices",
            "quarterly_financials",
            "valuation_metrics",
            "macro_indicators",
            "analyst_estimates",
            "sector_benchmarks"
    );

    /**
     * Spring 用來執行 SQL 的輕量工具。
     *
     * <p>這個專案使用 JdbcTemplate，而不是 JPA/Hibernate，因為最後的
     * NL2SQL 專案會執行動態產生的唯讀 SQL。JdbcTemplate
     * 比較能直接呈現這條資料流，也比較適合教學。</p>
     */
    private final JdbcTemplate jdbcTemplate;

    /**
     * 建構子注入讓依賴關係很清楚。
     *
     * <p>Spring 會根據 application.properties 建立 H2 資料來源，
     * 再建立 JdbcTemplate，最後把 JdbcTemplate 傳進這個 service。</p>
     */
    public DatabaseSummaryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 建立 GET /api/db/summary 的回應。
     *
     * <p>控制器不應該知道如何計算每張資料表的資料筆數。
     * 它只需要跟服務類別要 summary，然後把結果回傳成 JSON。</p>
     */
    public DatabaseSummaryResponse getSummary() {
        List<TableCount> tableCounts = FINANCIAL_TABLES.stream()
                .map(this::countTable)
                .toList();

        return new DatabaseSummaryResponse("ok", "L2", tableCounts);
    }

    /**
     * 計算一張後端允許的資料表有多少筆資料。
     *
     * <p>重要安全提醒：正常情況下，不應該把不可信任的使用者輸入直接
     * 拼進 SQL。L2 這裡可以接受，是因為 {@code tableName} 只會來自
     * 上方私有的 FINANCIAL_TABLES 白名單，不會來自請求參數，
     * 也不會來自 LLM。</p>
     */
    private TableCount countTable(String tableName) {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tableName, Long.class);
        return new TableCount(tableName, count == null ? 0 : count);
    }
}
