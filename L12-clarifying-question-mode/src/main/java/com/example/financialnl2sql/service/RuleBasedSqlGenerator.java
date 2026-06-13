package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.GeneratedSql;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * L4 使用的簡化版 NL2SQL generator。
 *
 * <p>這裡還沒有使用 OpenAI。它只是用 if/else 判斷問題中的關鍵字，
 * 再回傳後端事先寫好的 SQL。這樣做的教學價值是：學生可以先理解
 * NL2SQL 資料流，不會同時被 prompt、API key、模型不穩定性卡住。</p>
 */
@Service
public class RuleBasedSqlGenerator {

    /**
     * 把白話問題轉成後端固定 SQL。
     *
     * <p>重要提醒：L4 的 SQL 不是使用者直接輸入，也不是 LLM 產生。
     * 它來自後端程式碼中的固定模板。L5 才會正式加入 SQL Validator，
     * L6 才會接 OpenAI。</p>
     */
    public GeneratedSql generate(String question) {
        if (question == null || question.isBlank()) {
            return GeneratedSql.unsupported("請輸入一個金融分析問題。");
        }

        String normalized = question.toLowerCase(Locale.ROOT);

        if (containsAny(normalized, "revenue beat", "beat revenue", "beat estimate", "revenue surprise", "超過預估", "營收優於")) {
            return new GeneratedSql(
                    true,
                    "revenue_beat_estimates",
                    """
                    SELECT c.ticker,
                           c.company_name,
                           q.fiscal_year,
                           q.fiscal_quarter,
                           q.revenue AS actual_revenue,
                           e.estimated_revenue,
                           ROUND(q.revenue - e.estimated_revenue, 2) AS revenue_surprise,
                           ROUND((q.revenue - e.estimated_revenue) / e.estimated_revenue, 4) AS revenue_surprise_pct
                    FROM quarterly_financials q
                    JOIN analyst_estimates e
                      ON e.company_id = q.company_id
                     AND e.fiscal_year = q.fiscal_year
                     AND e.fiscal_quarter = q.fiscal_quarter
                    JOIN companies c ON c.id = q.company_id
                    WHERE q.fiscal_year = 2025
                      AND q.fiscal_quarter = 4
                      AND q.revenue > e.estimated_revenue
                    ORDER BY revenue_surprise DESC
                    LIMIT 10
                    """,
                    "查詢最新季度實際營收高於分析師預估的公司。",
                    "rule-based"
            );
        }

        if (containsAny(normalized, "eps miss", "miss eps", "eps surprise", "eps 低於預估", "eps 不如預期")) {
            return new GeneratedSql(
                    true,
                    "eps_miss_estimates",
                    """
                    SELECT c.ticker,
                           c.company_name,
                           q.fiscal_year,
                           q.fiscal_quarter,
                           q.eps AS actual_eps,
                           e.estimated_eps,
                           ROUND(q.eps - e.estimated_eps, 2) AS eps_surprise
                    FROM quarterly_financials q
                    JOIN analyst_estimates e
                      ON e.company_id = q.company_id
                     AND e.fiscal_year = q.fiscal_year
                     AND e.fiscal_quarter = q.fiscal_quarter
                    JOIN companies c ON c.id = q.company_id
                    WHERE q.fiscal_year = 2025
                      AND q.fiscal_quarter = 4
                      AND q.eps < e.estimated_eps
                    ORDER BY eps_surprise ASC
                    LIMIT 10
                    """,
                    "查詢最新季度 EPS 低於分析師預估的公司。",
                    "rule-based"
            );
        }

        if (containsAny(normalized, "sector benchmark", "sector average", "industry average", "同產業平均", "產業平均", "benchmark")) {
            return new GeneratedSql(
                    true,
                    "valuation_vs_sector_benchmark",
                    """
                    SELECT c.ticker,
                           c.company_name,
                           c.sector,
                           v.pe_ratio,
                           b.avg_pe_ratio,
                           v.revenue_growth_yoy,
                           b.avg_revenue_growth_yoy
                    FROM valuation_metrics v
                    JOIN companies c ON c.id = v.company_id
                    JOIN sector_benchmarks b ON b.sector = c.sector
                    WHERE v.pe_ratio < b.avg_pe_ratio
                      AND v.revenue_growth_yoy > b.avg_revenue_growth_yoy
                    ORDER BY (b.avg_pe_ratio - v.pe_ratio) DESC
                    LIMIT 10
                    """,
                    "查詢本益比低於同產業平均、但營收成長高於同產業平均的公司。",
                    "rule-based"
            );
        }

        /*
         * L9 eval 抓到一個 routing priority 問題：
         * "show average PE ratio by sector" 同時包含 PE 和 sector。
         * 如果先判斷一般 PE/growth，這句會被錯誤導到 low_pe_high_growth。
         * 所以更具體的 sector aggregation rule 必須放在較寬的 PE/growth rule 前面。
         */
        if (containsAny(normalized, "sector", "產業", "平均本益比", "average pe")) {
            return new GeneratedSql(
                    true,
                    "average_pe_by_sector",
                    """
                    SELECT c.sector,
                           ROUND(AVG(v.pe_ratio), 2) AS average_pe_ratio,
                           COUNT(*) AS company_count
                    FROM valuation_metrics v
                    JOIN companies c ON c.id = v.company_id
                    GROUP BY c.sector
                    ORDER BY average_pe_ratio ASC
                    """,
                    "依照 sector 統計平均本益比。",
                    "rule-based"
            );
        }

        if (containsAny(normalized, "pe", "p/e", "本益比", "成長", "growth")) {
            return new GeneratedSql(
                    true,
                    "low_pe_high_growth",
                    """
                    SELECT c.ticker,
                           c.company_name,
                           c.sector,
                           v.pe_ratio,
                           v.revenue_growth_yoy
                    FROM valuation_metrics v
                    JOIN companies c ON c.id = v.company_id
                    WHERE v.pe_ratio < 25
                      AND v.revenue_growth_yoy > 0.10
                    ORDER BY v.revenue_growth_yoy DESC
                    LIMIT 10
                    """,
                    "查詢本益比低於 25 且年營收成長率高於 10% 的公司。",
                    "rule-based"
            );
        }

        if (containsAny(normalized, "revenue", "營收", "業績")) {
            return new GeneratedSql(
                    true,
                    "top_revenue_companies",
                    """
                    SELECT c.ticker,
                           c.company_name,
                           q.fiscal_year,
                           q.fiscal_quarter,
                           q.revenue
                    FROM quarterly_financials q
                    JOIN companies c ON c.id = q.company_id
                    WHERE q.fiscal_year = 2025
                      AND q.fiscal_quarter = 4
                    ORDER BY q.revenue DESC
                    LIMIT 5
                    """,
                    "查詢最近一季營收最高的前五家公司。",
                    "rule-based"
            );
        }

        if (containsAny(normalized, "macro", "總經", "利率", "cpi", "失業率", "treasury")) {
            return new GeneratedSql(
                    true,
                    "latest_macro_indicators",
                    """
                    SELECT observation_date,
                           fed_funds_rate,
                           cpi_yoy,
                           unemployment_rate,
                           ten_year_treasury_yield
                    FROM macro_indicators
                    ORDER BY observation_date DESC
                    LIMIT 6
                    """,
                    "查詢最近六個月的總經指標。",
                    "rule-based"
            );
        }

        return GeneratedSql.unsupported("目前 L4 只支援營收、本益比/成長、sector 平均本益比、總經指標這幾類問題。");
    }

    private boolean containsAny(String value, String... keywords) {
        for (String keyword : keywords) {
            if (value.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
