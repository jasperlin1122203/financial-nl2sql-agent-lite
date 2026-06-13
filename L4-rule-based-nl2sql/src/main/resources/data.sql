-- L2 固定且可重現的初始資料。
--
-- 這份資料的目標不是完美模擬真實市場，而是提供一份穩定資料集。
-- 每位學生都能在本機載入同樣資料，後續做相同的 NL2SQL 練習。

-- 公司主檔資料。資料量刻意保持小，方便學生手動檢查。
INSERT INTO companies (id, ticker, company_name, sector, industry, exchange_code) VALUES
(1, 'AAPL', 'Apple Inc.', 'Technology', 'Consumer Electronics', 'NASDAQ'),
(2, 'MSFT', 'Microsoft Corporation', 'Technology', 'Software Infrastructure', 'NASDAQ'),
(3, 'NVDA', 'NVIDIA Corporation', 'Technology', 'Semiconductors', 'NASDAQ'),
(4, 'AMZN', 'Amazon.com Inc.', 'Consumer Cyclical', 'Internet Retail', 'NASDAQ'),
(5, 'GOOGL', 'Alphabet Inc.', 'Communication Services', 'Internet Content', 'NASDAQ'),
(6, 'META', 'Meta Platforms Inc.', 'Communication Services', 'Social Media', 'NASDAQ'),
(7, 'TSLA', 'Tesla Inc.', 'Consumer Cyclical', 'Auto Manufacturers', 'NASDAQ'),
(8, 'JPM', 'JPMorgan Chase & Co.', 'Financial Services', 'Banks', 'NYSE'),
(9, 'XOM', 'Exxon Mobil Corporation', 'Energy', 'Oil and Gas Integrated', 'NYSE'),
(10, 'UNH', 'UnitedHealth Group Incorporated', 'Healthcare', 'Healthcare Plans', 'NYSE'),
(11, 'COST', 'Costco Wholesale Corporation', 'Consumer Defensive', 'Discount Stores', 'NASDAQ'),
(12, 'CRM', 'Salesforce Inc.', 'Technology', 'Software Application', 'NYSE');

-- 為每間公司產生 90 天每日股價。
-- 12 間公司 * 90 天 = 1080 筆資料。
INSERT INTO daily_prices (id, company_id, trade_date, open_price, close_price, high_price, low_price, volume)
SELECT
    c.id * 1000 + d.X AS id,
    c.id AS company_id,
    DATEADD('DAY', -d.X, DATE '2026-06-01') AS trade_date,
    CAST(ROUND(40 + c.id * 18 + MOD(d.X, 17) * 0.73 + CASE WHEN MOD(c.id, 2) = 0 THEN d.X * 0.04 ELSE -d.X * 0.02 END, 2) AS DECIMAL(12, 2)) AS open_price,
    CAST(ROUND(41 + c.id * 18 + MOD(d.X, 19) * 0.68 + CASE WHEN MOD(c.id, 2) = 0 THEN d.X * 0.05 ELSE -d.X * 0.01 END, 2) AS DECIMAL(12, 2)) AS close_price,
    CAST(ROUND(43 + c.id * 18 + MOD(d.X, 19) * 0.72 + CASE WHEN MOD(c.id, 2) = 0 THEN d.X * 0.05 ELSE -d.X * 0.01 END, 2) AS DECIMAL(12, 2)) AS high_price,
    CAST(ROUND(38 + c.id * 18 + MOD(d.X, 17) * 0.62 + CASE WHEN MOD(c.id, 2) = 0 THEN d.X * 0.03 ELSE -d.X * 0.02 END, 2) AS DECIMAL(12, 2)) AS low_price,
    1000000 + c.id * 125000 + d.X * 2500 AS volume
FROM companies c
CROSS JOIN SYSTEM_RANGE(0, 89) d;

-- 為每間公司產生 4 個季度的簡化財報資料。
-- 12 間公司 * 4 個季度 = 48 筆資料。
INSERT INTO quarterly_financials (
    id, company_id, fiscal_year, fiscal_quarter, revenue, gross_profit, operating_income, net_income,
    eps, total_assets, total_liabilities, operating_cash_flow
)
SELECT
    c.id * 10 + q.X AS id,
    c.id AS company_id,
    2025 AS fiscal_year,
    q.X AS fiscal_quarter,
    CAST(ROUND(4500 + c.id * 980 + q.X * 225 + MOD(c.id, 4) * 350, 2) AS DECIMAL(14, 2)) AS revenue,
    CAST(ROUND((4500 + c.id * 980 + q.X * 225 + MOD(c.id, 4) * 350) * (0.42 + MOD(c.id, 5) * 0.035), 2) AS DECIMAL(14, 2)) AS gross_profit,
    CAST(ROUND((4500 + c.id * 980 + q.X * 225 + MOD(c.id, 4) * 350) * (0.18 + MOD(c.id, 4) * 0.025), 2) AS DECIMAL(14, 2)) AS operating_income,
    CAST(ROUND((4500 + c.id * 980 + q.X * 225 + MOD(c.id, 4) * 350) * (0.12 + MOD(c.id, 3) * 0.02), 2) AS DECIMAL(14, 2)) AS net_income,
    CAST(ROUND(0.55 + c.id * 0.18 + q.X * 0.07, 2) AS DECIMAL(8, 2)) AS eps,
    CAST(ROUND(25000 + c.id * 4200 + q.X * 650, 2) AS DECIMAL(14, 2)) AS total_assets,
    CAST(ROUND(9000 + c.id * 1600 + q.X * 325, 2) AS DECIMAL(14, 2)) AS total_liabilities,
    CAST(ROUND((4500 + c.id * 980 + q.X * 225 + MOD(c.id, 4) * 350) * (0.15 + MOD(c.id, 3) * 0.025), 2) AS DECIMAL(14, 2)) AS operating_cash_flow
FROM companies c
CROSS JOIN SYSTEM_RANGE(1, 4) q;

-- 為每間公司產生一筆估值快照。
-- 後續 checkpoint 可以問本益比、股價營收比、利潤率、營收成長相關問題。
INSERT INTO valuation_metrics (
    id, company_id, metric_date, market_cap, pe_ratio, ps_ratio, gross_margin, net_margin, revenue_growth_yoy
)
SELECT
    c.id AS id,
    c.id AS company_id,
    DATE '2026-06-01' AS metric_date,
    CAST(ROUND(50000 + c.id * 28500 + MOD(c.id, 4) * 12000, 2) AS DECIMAL(16, 2)) AS market_cap,
    CAST(ROUND(14 + c.id * 1.75 + MOD(c.id, 3) * 2.4, 2) AS DECIMAL(8, 2)) AS pe_ratio,
    CAST(ROUND(2.1 + c.id * 0.42 + MOD(c.id, 4) * 0.33, 2) AS DECIMAL(8, 2)) AS ps_ratio,
    CAST(ROUND(0.42 + MOD(c.id, 5) * 0.035, 4) AS DECIMAL(8, 4)) AS gross_margin,
    CAST(ROUND(0.12 + MOD(c.id, 3) * 0.02, 4) AS DECIMAL(8, 4)) AS net_margin,
    CAST(ROUND(0.03 + MOD(c.id, 6) * 0.028, 4) AS DECIMAL(8, 4)) AS revenue_growth_yoy
FROM companies c;

-- 產生 24 個月的總經資料。
-- 這足以支撐簡單趨勢問題，又不會讓學生被資料量淹沒。
INSERT INTO macro_indicators (
    id, observation_date, fed_funds_rate, cpi_yoy, unemployment_rate, ten_year_treasury_yield
)
SELECT
    m.X + 1 AS id,
    DATEADD('MONTH', -m.X, DATE '2026-06-01') AS observation_date,
    CAST(ROUND(4.75 - m.X * 0.018, 3) AS DECIMAL(6, 3)) AS fed_funds_rate,
    CAST(ROUND(3.20 - m.X * 0.015 + MOD(m.X, 4) * 0.04, 3) AS DECIMAL(6, 3)) AS cpi_yoy,
    CAST(ROUND(3.90 + MOD(m.X, 5) * 0.05, 3) AS DECIMAL(6, 3)) AS unemployment_rate,
    CAST(ROUND(4.30 - m.X * 0.012 + MOD(m.X, 3) * 0.03, 3) AS DECIMAL(6, 3)) AS ten_year_treasury_yield
FROM SYSTEM_RANGE(0, 23) m;
