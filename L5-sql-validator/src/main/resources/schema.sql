-- L2 教學用 schema。
--
-- 因為 application.properties 設定了 spring.sql.init.mode=always，
-- Spring Boot 啟動時會自動執行這個檔案。
--
-- 這份 schema 刻意保持小而清楚，但仍足以支撐金融分析問題：
-- 公司基本資料、股價、季度財報、估值指標、總經指標。

-- 先刪子資料表，再刪父資料表。
-- 這樣測試重跑時不會被外鍵限制擋住。
DROP TABLE IF EXISTS macro_indicators;
DROP TABLE IF EXISTS valuation_metrics;
DROP TABLE IF EXISTS quarterly_financials;
DROP TABLE IF EXISTS daily_prices;
DROP TABLE IF EXISTS companies;

-- 公司主檔。
-- Lite 專案目前認識的每間上市公司各一筆資料。
CREATE TABLE companies (
    id BIGINT PRIMARY KEY,
    ticker VARCHAR(16) NOT NULL UNIQUE,
    company_name VARCHAR(120) NOT NULL,
    sector VARCHAR(80) NOT NULL,
    industry VARCHAR(120) NOT NULL,
    exchange_code VARCHAR(20) NOT NULL
);

-- 每日股價表。
-- 每間公司會有多筆資料。後續 checkpoint 可以用這張表回答趨勢、
-- 成交量、股價表現相關問題。
CREATE TABLE daily_prices (
    id BIGINT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    trade_date DATE NOT NULL,
    open_price DECIMAL(12, 2) NOT NULL,
    close_price DECIMAL(12, 2) NOT NULL,
    high_price DECIMAL(12, 2) NOT NULL,
    low_price DECIMAL(12, 2) NOT NULL,
    volume BIGINT NOT NULL,
    CONSTRAINT fk_daily_prices_company FOREIGN KEY (company_id) REFERENCES companies(id)
);

-- 季度財報表。
-- 每間公司每個會計季度一筆。這是回答營收、獲利、EPS、
-- 資產負債表、現金流問題的主要資料表。
CREATE TABLE quarterly_financials (
    id BIGINT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    fiscal_year INT NOT NULL,
    fiscal_quarter INT NOT NULL,
    revenue DECIMAL(14, 2) NOT NULL,
    gross_profit DECIMAL(14, 2) NOT NULL,
    operating_income DECIMAL(14, 2) NOT NULL,
    net_income DECIMAL(14, 2) NOT NULL,
    eps DECIMAL(8, 2) NOT NULL,
    total_assets DECIMAL(14, 2) NOT NULL,
    total_liabilities DECIMAL(14, 2) NOT NULL,
    operating_cash_flow DECIMAL(14, 2) NOT NULL,
    CONSTRAINT fk_quarterly_financials_company FOREIGN KEY (company_id) REFERENCES companies(id),
    CONSTRAINT uq_quarterly_financials_period UNIQUE (company_id, fiscal_year, fiscal_quarter)
);

-- 估值與衍生財務指標。
-- 這張表把原始財報資料和本益比、股價營收比、毛利率、淨利率、
-- 年營收成長率這類比率分開。
CREATE TABLE valuation_metrics (
    id BIGINT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    metric_date DATE NOT NULL,
    market_cap DECIMAL(16, 2) NOT NULL,
    pe_ratio DECIMAL(8, 2) NOT NULL,
    ps_ratio DECIMAL(8, 2) NOT NULL,
    gross_margin DECIMAL(8, 4) NOT NULL,
    net_margin DECIMAL(8, 4) NOT NULL,
    revenue_growth_yoy DECIMAL(8, 4) NOT NULL,
    CONSTRAINT fk_valuation_metrics_company FOREIGN KEY (company_id) REFERENCES companies(id)
);

-- 總經指標表。
-- 後續 checkpoint 可以用這張表支援把市場資料和利率、通膨、失業率、
-- 美國公債殖利率情境結合的簡單問題。
CREATE TABLE macro_indicators (
    id BIGINT PRIMARY KEY,
    observation_date DATE NOT NULL,
    fed_funds_rate DECIMAL(6, 3) NOT NULL,
    cpi_yoy DECIMAL(6, 3) NOT NULL,
    unemployment_rate DECIMAL(6, 3) NOT NULL,
    ten_year_treasury_yield DECIMAL(6, 3) NOT NULL
);
