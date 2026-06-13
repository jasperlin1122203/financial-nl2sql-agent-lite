package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.ColumnSchema;
import com.example.financialnl2sql.model.SchemaCatalogResponse;
import com.example.financialnl2sql.model.TableSchema;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 建立金融資料庫 Data Catalog 的應用程式服務。
 *
 * <p>L3 的重點是讓系統能回答「目前有哪些資料表和欄位可以查」。
 * 這個 service 會從 H2 的 INFORMATION_SCHEMA 讀取實際欄位資訊，
 * 再補上我們手寫的業務描述。這比完全手寫 catalog 更不容易和
 * schema.sql 脫節。</p>
 */
@Service
public class SchemaCatalogService {

    /**
     * 後端允許公開的金融資料表順序。
     *
     * <p>Data Catalog 不應該把所有 database table 都暴露出去。
     * 這份白名單可以避免 H2 系統表、未來 audit table、或內部表被
     * 顯示在使用者介面，也會成為後續 SQL Validator 的基礎。</p>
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

    private static final Map<String, String> TABLE_DESCRIPTIONS = Map.of(
            "companies", "上市公司基本資料，例如 ticker、公司名稱、sector、industry、交易所。",
            "daily_prices", "每日股價資料，例如開盤價、收盤價、最高價、最低價、成交量。",
            "quarterly_financials", "季度財報資料，例如營收、毛利、營業利益、淨利、EPS、資產、負債、營運現金流。",
            "valuation_metrics", "估值與衍生指標，例如市值、本益比、股價營收比、毛利率、淨利率、年營收成長率。",
            "macro_indicators", "總經資料，例如聯邦基金利率、CPI 年增率、失業率、十年期美債殖利率。",
            "analyst_estimates", "分析師共識預估，例如預估營收、預估 EPS、分析師數量、評級與修正方向。",
            "sector_benchmarks", "產業基準資料，例如 sector 平均本益比、平均營收成長率、平均淨利率。"
    );

    private static final Map<String, String> COLUMN_DESCRIPTIONS = Map.ofEntries(
            Map.entry("companies.id", "公司主鍵。"),
            Map.entry("companies.ticker", "股票代號，例如 AAPL、MSFT。"),
            Map.entry("companies.company_name", "公司正式名稱。"),
            Map.entry("companies.sector", "公司所屬產業大類。"),
            Map.entry("companies.industry", "公司所屬細分產業。"),
            Map.entry("companies.exchange_code", "上市交易所代碼，例如 NASDAQ、NYSE。"),
            Map.entry("daily_prices.id", "每日股價資料主鍵。"),
            Map.entry("daily_prices.company_id", "對應 companies.id 的公司外鍵。"),
            Map.entry("daily_prices.trade_date", "交易日期。"),
            Map.entry("daily_prices.open_price", "當日開盤價。"),
            Map.entry("daily_prices.close_price", "當日收盤價。"),
            Map.entry("daily_prices.high_price", "當日最高價。"),
            Map.entry("daily_prices.low_price", "當日最低價。"),
            Map.entry("daily_prices.volume", "當日成交量。"),
            Map.entry("quarterly_financials.id", "季度財報資料主鍵。"),
            Map.entry("quarterly_financials.company_id", "對應 companies.id 的公司外鍵。"),
            Map.entry("quarterly_financials.fiscal_year", "會計年度。"),
            Map.entry("quarterly_financials.fiscal_quarter", "會計季度，1 到 4。"),
            Map.entry("quarterly_financials.revenue", "季度營收。"),
            Map.entry("quarterly_financials.gross_profit", "季度毛利。"),
            Map.entry("quarterly_financials.operating_income", "季度營業利益。"),
            Map.entry("quarterly_financials.net_income", "季度淨利。"),
            Map.entry("quarterly_financials.eps", "每股盈餘。"),
            Map.entry("quarterly_financials.total_assets", "總資產。"),
            Map.entry("quarterly_financials.total_liabilities", "總負債。"),
            Map.entry("quarterly_financials.operating_cash_flow", "營運現金流。"),
            Map.entry("valuation_metrics.id", "估值資料主鍵。"),
            Map.entry("valuation_metrics.company_id", "對應 companies.id 的公司外鍵。"),
            Map.entry("valuation_metrics.metric_date", "估值指標日期。"),
            Map.entry("valuation_metrics.market_cap", "公司市值。"),
            Map.entry("valuation_metrics.pe_ratio", "本益比。"),
            Map.entry("valuation_metrics.ps_ratio", "股價營收比。"),
            Map.entry("valuation_metrics.gross_margin", "毛利率。"),
            Map.entry("valuation_metrics.net_margin", "淨利率。"),
            Map.entry("valuation_metrics.revenue_growth_yoy", "年營收成長率。"),
            Map.entry("macro_indicators.id", "總經資料主鍵。"),
            Map.entry("macro_indicators.observation_date", "總經資料觀察日期。"),
            Map.entry("macro_indicators.fed_funds_rate", "聯邦基金利率。"),
            Map.entry("macro_indicators.cpi_yoy", "CPI 年增率。"),
            Map.entry("macro_indicators.unemployment_rate", "失業率。"),
            Map.entry("macro_indicators.ten_year_treasury_yield", "十年期美國公債殖利率。"),
            Map.entry("analyst_estimates.id", "分析師預估資料主鍵。"),
            Map.entry("analyst_estimates.company_id", "對應 companies.id 的公司外鍵。"),
            Map.entry("analyst_estimates.fiscal_year", "預估對應的會計年度。"),
            Map.entry("analyst_estimates.fiscal_quarter", "預估對應的會計季度。"),
            Map.entry("analyst_estimates.estimated_revenue", "分析師共識預估營收。"),
            Map.entry("analyst_estimates.estimated_eps", "分析師共識預估 EPS。"),
            Map.entry("analyst_estimates.analyst_count", "參與共識預估的分析師數量。"),
            Map.entry("analyst_estimates.revision_direction", "近期預估修正方向，例如 UP、DOWN、FLAT。"),
            Map.entry("analyst_estimates.consensus_rating", "分析師共識評級，例如 BUY、HOLD、OUTPERFORM、SELL。"),
            Map.entry("sector_benchmarks.id", "sector benchmark 主鍵。"),
            Map.entry("sector_benchmarks.sector", "產業大類，對應 companies.sector。"),
            Map.entry("sector_benchmarks.benchmark_date", "benchmark 生效日期。"),
            Map.entry("sector_benchmarks.avg_pe_ratio", "同 sector 平均本益比。"),
            Map.entry("sector_benchmarks.avg_revenue_growth_yoy", "同 sector 平均年營收成長率。"),
            Map.entry("sector_benchmarks.avg_net_margin", "同 sector 平均淨利率。"),
            Map.entry("sector_benchmarks.company_count", "計算 benchmark 的公司數量。")
    );

    private final JdbcTemplate jdbcTemplate;

    public SchemaCatalogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 回傳後端允許公開的金融 Data Catalog。
     *
     * <p>這裡查的是 INFORMATION_SCHEMA.COLUMNS，也就是資料庫自己的
     * metadata。這讓 catalog 能反映 schema.sql 目前實際建立出來的欄位。</p>
     */
    public SchemaCatalogResponse getCatalog() {
        Map<String, List<ColumnSchema>> columnsByTable = loadColumnsByTable();

        List<TableSchema> tables = FINANCIAL_TABLES.stream()
                .map(tableName -> new TableSchema(
                        tableName,
                        TABLE_DESCRIPTIONS.getOrDefault(tableName, "尚未提供資料表說明。"),
                        columnsByTable.getOrDefault(tableName, List.of())
                ))
                .toList();

        return new SchemaCatalogResponse("ok", "L3", tables);
    }

    private Map<String, List<ColumnSchema>> loadColumnsByTable() {
        String sql = """
                SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE, IS_NULLABLE, ORDINAL_POSITION
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = 'PUBLIC'
                ORDER BY TABLE_NAME, ORDINAL_POSITION
                """;

        Map<String, List<ColumnSchema>> columnsByTable = new LinkedHashMap<>();
        jdbcTemplate.query(sql, rs -> {
            String tableName = rs.getString("TABLE_NAME");
            if (!FINANCIAL_TABLES.contains(tableName)) {
                return;
            }

            String columnName = rs.getString("COLUMN_NAME");
            String descriptionKey = tableName + "." + columnName;
            ColumnSchema columnSchema = new ColumnSchema(
                    columnName,
                    rs.getString("DATA_TYPE"),
                    "YES".equalsIgnoreCase(rs.getString("IS_NULLABLE")),
                    COLUMN_DESCRIPTIONS.getOrDefault(descriptionKey, "尚未提供欄位說明。")
            );

            columnsByTable.computeIfAbsent(tableName, ignored -> new ArrayList<>()).add(columnSchema);
        });

        return columnsByTable;
    }
}
