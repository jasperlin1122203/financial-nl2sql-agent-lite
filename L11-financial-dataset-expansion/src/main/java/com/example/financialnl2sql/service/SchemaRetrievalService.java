package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.GlossaryTerm;
import com.example.financialnl2sql.model.RetrievedContext;
import com.example.financialnl2sql.model.RetrievedTable;
import com.example.financialnl2sql.model.SchemaCatalogResponse;
import com.example.financialnl2sql.model.TableSchema;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * L11 的 RAG-lite retriever。
 *
 * <p>正式 RAG 常用 embeddings + vector database。Lite 教學版先不用那些
 * infra，而是用 deterministic keyword rules 找出相關 schema 和 glossary。
 * 這讓學生先理解 RAG 的核心資料流：</p>
 *
 * <p>question -> retrieve relevant context -> generate SQL with narrowed context。</p>
 */
@Service
public class SchemaRetrievalService {

    private final SchemaCatalogService schemaCatalogService;

    public SchemaRetrievalService(SchemaCatalogService schemaCatalogService) {
        this.schemaCatalogService = schemaCatalogService;
    }

    /**
     * 根據使用者問題找出相關資料表與 glossary terms。
     */
    public RetrievedContext retrieve(String question) {
        String normalized = normalize(question);
        SchemaCatalogResponse catalog = schemaCatalogService.getCatalog();
        Map<String, TableSchema> tableByName = new LinkedHashMap<>();
        for (TableSchema table : catalog.tables()) {
            tableByName.put(table.tableName(), table);
        }

        Map<String, String> selectedTables = new LinkedHashMap<>();
        List<GlossaryTerm> selectedTerms = new ArrayList<>();

        for (GlossaryTerm term : glossary()) {
            if (matchesAny(normalized, term.keywords())) {
                selectedTerms.add(term);
                for (String tableName : term.relatedTables()) {
                    selectedTables.putIfAbsent(tableName, "matched glossary term: " + term.term());
                }
            }
        }

        applyTableKeywordRules(normalized, selectedTables);

        if (selectedTables.isEmpty()) {
            selectedTables.put("companies", "default company lookup context");
        }

        List<RetrievedTable> tables = selectedTables.entrySet().stream()
                .filter(entry -> tableByName.containsKey(entry.getKey()))
                .map(entry -> {
                    TableSchema table = tableByName.get(entry.getKey());
                    return new RetrievedTable(table.tableName(), entry.getValue(), table.columns());
                })
                .toList();

        return new RetrievedContext("L11", question, tables, selectedTerms);
    }

    /**
     * 回傳 L11 內建 glossary。
     *
     * <p>這裡先寫在程式碼中，方便教學。正式系統可以把 glossary 放進
     * database、CMS、或向量資料庫。</p>
     */
    public List<GlossaryTerm> glossary() {
        return List.of(
                new GlossaryTerm(
                        "latest quarter",
                        "教學資料集中最新季度定義為 fiscal_year = 2025 且 fiscal_quarter = 4。",
                        "Use quarterly_financials.fiscal_year = 2025 AND fiscal_quarter = 4.",
                        List.of("latest quarter", "recent quarter", "last quarter", "最近一季", "最新季度"),
                        List.of("quarterly_financials", "companies")
                ),
                new GlossaryTerm(
                        "low PE",
                        "低本益比在本專案定義為 pe_ratio < 25。",
                        "Use valuation_metrics.pe_ratio < 25.",
                        List.of("low pe", "low p/e", "本益比低", "低本益比", "pe ratio below", "pe below"),
                        List.of("valuation_metrics", "companies")
                ),
                new GlossaryTerm(
                        "high revenue growth",
                        "高營收成長在本專案定義為 revenue_growth_yoy > 0.10。",
                        "Use valuation_metrics.revenue_growth_yoy > 0.10.",
                        List.of("high revenue growth", "growth", "成長率高", "高成長", "revenue growth"),
                        List.of("valuation_metrics", "companies")
                ),
                new GlossaryTerm(
                        "large cap",
                        "大型股在本專案定義為 market_cap >= 200000。",
                        "Use valuation_metrics.market_cap >= 200000.",
                        List.of("large cap", "大型股", "large capitalization", "big company"),
                        List.of("valuation_metrics", "companies")
                ),
                new GlossaryTerm(
                        "profitable",
                        "有獲利公司在本專案定義為 net_income > 0。",
                        "Use quarterly_financials.net_income > 0.",
                        List.of("profitable", "profit", "獲利", "有獲利", "net income positive"),
                        List.of("quarterly_financials", "companies")
                ),
                new GlossaryTerm(
                        "macro environment",
                        "總經環境包含利率、CPI、失業率與十年期美債殖利率。",
                        "Use macro_indicators for macro questions.",
                        List.of("macro", "總經", "interest rate", "利率", "cpi", "inflation", "unemployment", "treasury"),
                        List.of("macro_indicators")
                ),
                new GlossaryTerm(
                        "analyst estimate",
                        "分析師共識預估包含 estimated_revenue、estimated_eps、analyst_count、revision_direction 和 consensus_rating。",
                        "Join analyst_estimates to quarterly_financials on company_id, fiscal_year, and fiscal_quarter.",
                        List.of("analyst estimate", "estimate", "estimated", "consensus", "預估", "分析師", "共識"),
                        List.of("analyst_estimates", "quarterly_financials", "companies")
                ),
                new GlossaryTerm(
                        "revenue beat",
                        "Revenue beat 代表 actual revenue 大於 estimated revenue。",
                        "Compare quarterly_financials.revenue - analyst_estimates.estimated_revenue.",
                        List.of("revenue beat", "beat revenue", "beat estimate", "revenue surprise", "營收優於", "超過預估"),
                        List.of("analyst_estimates", "quarterly_financials", "companies")
                ),
                new GlossaryTerm(
                        "EPS miss",
                        "EPS miss 代表 actual EPS 小於 estimated EPS。",
                        "Compare quarterly_financials.eps - analyst_estimates.estimated_eps.",
                        List.of("eps miss", "miss eps", "eps surprise", "低於 eps", "eps 不如預期", "eps 低於預估"),
                        List.of("analyst_estimates", "quarterly_financials", "companies")
                ),
                new GlossaryTerm(
                        "sector benchmark",
                        "Sector benchmark 用來比較公司估值、成長率或淨利率是否優於同產業平均。",
                        "Join sector_benchmarks on companies.sector = sector_benchmarks.sector.",
                        List.of("sector benchmark", "sector average", "industry average", "同產業平均", "產業平均", "benchmark"),
                        List.of("sector_benchmarks", "valuation_metrics", "companies")
                )
        );
    }

    private void applyTableKeywordRules(String normalized, Map<String, String> selectedTables) {
        if (containsAny(normalized, "revenue", "營收", "業績", "eps", "income", "profit", "資產", "負債")) {
            selectedTables.putIfAbsent("quarterly_financials", "matched financial statement keyword");
            selectedTables.putIfAbsent("companies", "company identity needed for joins");
        }

        if (containsAny(normalized, "price", "stock price", "volume", "股價", "成交量", "close price")) {
            selectedTables.putIfAbsent("daily_prices", "matched market price keyword");
            selectedTables.putIfAbsent("companies", "company identity needed for joins");
        }

        if (containsAny(normalized, "pe", "p/e", "valuation", "估值", "margin", "growth", "市值", "本益比")) {
            selectedTables.putIfAbsent("valuation_metrics", "matched valuation keyword");
            selectedTables.putIfAbsent("companies", "company identity needed for joins");
        }

        if (containsAny(normalized, "sector", "industry", "產業", "公司", "company", "ticker")) {
            selectedTables.putIfAbsent("companies", "matched company metadata keyword");
        }

        if (containsAny(normalized, "macro", "總經", "interest", "利率", "cpi", "inflation", "unemployment", "treasury")) {
            selectedTables.putIfAbsent("macro_indicators", "matched macro keyword");
        }

        if (containsAny(normalized, "estimate", "estimated", "consensus", "analyst", "surprise", "beat", "miss", "預估", "分析師", "共識", "優於預期", "不如預期")) {
            selectedTables.putIfAbsent("analyst_estimates", "matched analyst estimate keyword");
            selectedTables.putIfAbsent("quarterly_financials", "actual financials needed for estimate comparison");
            selectedTables.putIfAbsent("companies", "company identity needed for joins");
        }

        if (containsAny(normalized, "benchmark", "sector average", "industry average", "同產業平均", "產業平均")) {
            selectedTables.putIfAbsent("sector_benchmarks", "matched sector benchmark keyword");
            selectedTables.putIfAbsent("valuation_metrics", "company valuation metrics needed for benchmark comparison");
            selectedTables.putIfAbsent("companies", "company sector needed for benchmark join");
        }
    }

    private boolean matchesAny(String normalizedQuestion, List<String> keywords) {
        for (String keyword : keywords) {
            if (normalizedQuestion.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private boolean containsAny(String value, String... keywords) {
        for (String keyword : keywords) {
            if (value.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String question) {
        if (question == null) {
            return "";
        }
        return question.toLowerCase(Locale.ROOT);
    }
}
