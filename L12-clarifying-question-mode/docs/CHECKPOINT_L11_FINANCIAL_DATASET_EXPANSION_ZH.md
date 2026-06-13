# Checkpoint L11：Financial Dataset Expansion

## 這一步在做什麼

L11 的目標是把 L10 的 RAG-lite NL2SQL agent 從「能展示流程」提升成「資料情境更像實習專案」。

L10 已經有：

```text
自然語言問題
-> RAG-lite schema/glossary retrieval
-> OpenAI 或 rule-based SQL generator
-> SqlValidator
-> JdbcTemplate 查詢
-> query_history observability
-> Mini Eval
-> single-file UI
```

但 L10 的金融資料仍偏簡單，主要只能問：

```text
top revenue
low PE + high growth
sector average PE
macro indicators
```

L11 新增兩種更像真實金融分析的資料：

```text
analyst_estimates：分析師共識預估，例如 estimated revenue、estimated EPS、rating。
sector_benchmarks：同產業平均 benchmark，例如 avg PE、avg revenue growth、avg net margin。
```

這讓 demo 可以問：

```text
show companies that beat revenue estimates
show companies that missed EPS estimates
find companies cheaper than sector benchmark
```

## 為什麼這一步重要

如果只是「多塞很多 rows」，專案不一定變強。對 AI data agent 來說，資料要支援有商業意義的問題。

L11 的重點是：

```text
不是資料量變大而已。
而是資料模型變得能回答更接近 business / finance analyst 的問題。
```

這對履歷與面試比較有價值，因為你可以說：

```text
我不只是讓 AI 產生 SQL。
我設計了 financial domain schema，加入 analyst estimate surprise 和 sector benchmark comparison。
我也把新 domain schema 接進 catalog、retrieval、validator、eval、UI。
```

## Bar Raiser Pre-Review

L11 的範圍合理。

原因：

```text
1. 不改架構，只擴 domain capability。
2. 不引入新的 infra，例如 Postgres、vector DB、Kafka。
3. 新增的資料表有明確金融分析用途。
4. 新資料有 schema catalog、validator、retrieval、eval、UI 全鏈路支援。
5. 學生可以清楚看到「資料模型設計」如何影響 AI agent 能回答什麼問題。
```

不建議在 L11 做：

```text
真實股票 API 串接
即時行情
大型外部資料集清洗
向量資料庫
多 agent orchestration
```

這些會讓 checkpoint 太大。L11 應該先把本機 deterministic dataset 做完整。

## L11 完成後的系統架構

```mermaid
flowchart TD
    U["User / Browser UI"] --> A["POST /api/ask"]
    A --> R["SchemaRetrievalService"]
    R --> C["RetrievedContext: tables + glossary"]
    C --> G["HybridSqlGenerator"]
    G --> O["OpenAI SQL Generator if configured"]
    G --> F["Rule-based fallback"]
    O --> V["SqlValidator"]
    F --> V
    V --> Q["JdbcTemplate QueryExecutionService"]
    Q --> H["QueryHistoryService"]
    H --> S["AskResponse"]
    S --> U

    D["H2 Financial DB"] --> Q
    D --> SC["GET /api/schema"]
    D --> DB["GET /api/db/summary"]
    E["POST /api/evals/run"] --> R
    E --> F
    E --> V
    E --> Q
```

## 本 checkpoint 新增或修改的重點檔案

```text
src/main/resources/schema.sql
src/main/resources/data.sql
src/main/java/com/example/financialnl2sql/service/DatabaseSummaryService.java
src/main/java/com/example/financialnl2sql/service/SchemaCatalogService.java
src/main/java/com/example/financialnl2sql/service/SqlValidator.java
src/main/java/com/example/financialnl2sql/service/SchemaRetrievalService.java
src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
src/main/java/com/example/financialnl2sql/service/EvalService.java
src/main/resources/static/index.html
src/test/java/com/example/financialnl2sql/controller/*
src/test/java/com/example/financialnl2sql/service/*
```

## Step 0：從 L10 複製成 L11

教學時先說明：

```text
我們不是直接改 L10。
我們複製一份 L11，讓每個 checkpoint 都能獨立執行。
```

為什麼要這樣做：

```text
學生如果 L11 做壞，可以回 L10 對照。
老師可以逐步 demo 每一階段差異。
不用靠 git checkout 才能回到某一步。
```

L11 位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L11-financial-dataset-expansion
```

## Step 1：修改 schema.sql，新增金融分析資料表

檔案：

```text
src/main/resources/schema.sql
```

L11 新增：

```sql
CREATE TABLE analyst_estimates (...)
CREATE TABLE sector_benchmarks (...)
```

### analyst_estimates 是什麼

這張表代表分析師對公司某一季的共識預估。

重要欄位：

```text
company_id：對應 companies.id。
fiscal_year：會計年度。
fiscal_quarter：會計季度。
estimated_revenue：分析師預估營收。
estimated_eps：分析師預估 EPS。
analyst_count：有多少分析師參與預估。
revision_direction：近期預估修正方向，例如 UP、DOWN、FLAT。
consensus_rating：共識評級，例如 BUY、HOLD、OUTPERFORM、SELL。
```

為什麼需要這張表：

```text
如果只有 quarterly_financials，系統只能回答實際營收、實際 EPS。
有 analyst_estimates 之後，系統才能回答 actual vs estimate 的問題。
例如 revenue beat、EPS miss、surprise percentage。
```

### sector_benchmarks 是什麼

這張表代表每個 sector 的平均基準。

重要欄位：

```text
sector：產業名稱，對應 companies.sector。
benchmark_date：benchmark 生效日期。
avg_pe_ratio：同產業平均本益比。
avg_revenue_growth_yoy：同產業平均營收年增率。
avg_net_margin：同產業平均淨利率。
company_count：benchmark 樣本數。
```

為什麼需要這張表：

```text
如果只有 valuation_metrics，系統只能說某公司 PE 是多少。
有 sector_benchmarks 之後，系統才能回答「比同產業便宜嗎？」。
這比單純 low PE 更有金融分析價值。
```

### 為什麼還是用 H2

教學原因：

```text
學生不用安裝 Postgres。
每次啟動自動重建 schema 和 seed data。
適合 10-12 小時 lite 版課程。
```

面試時可以說：

```text
這個 lite 版使用 H2 降低教學環境成本。
正式版可以把 H2 換成 Postgres，SQL validator 和 service layer 不需要大改。
```

## Step 2：修改 data.sql，擴充 seed data

檔案：

```text
src/main/resources/data.sql
```

L11 資料量：

```text
companies: 24
daily_prices: 2160
quarterly_financials: 192
valuation_metrics: 24
macro_indicators: 24
analyst_estimates: 24
sector_benchmarks: 7
```

### 為什麼 companies 從 12 擴到 24

如果只有 12 家公司，demo 很容易看起來像 toy project。

擴到 24 家的好處：

```text
每個 sector 有更多公司。
sector benchmark comparison 比較有意義。
top N query 的結果比較穩定。
學生可以看到 seed data 不是只有幾筆假資料。
```

### 為什麼 quarterly_financials 從 4 季變 8 季

L10 只有一年的四季資料。

L11 改成：

```text
2024 Q1-Q4
2025 Q1-Q4
```

好處：

```text
可以支援 year-over-year growth。
可以讓 latest quarter query 更像真實分析。
未來如果要做 trend analysis，也已經有基本資料。
```

### analyst_estimates 的資料怎麼產生

L11 用 deterministic SQL 從 2025 Q4 實際財報產生估計值。

概念：

```text
estimated_revenue = actual revenue * 一個固定比例
estimated_eps = actual EPS * 一個固定比例
```

為什麼這樣做：

```text
資料可重現。
每位學生跑出一樣的結果。
不需要外部 API。
仍然可以產生 beat/miss 情境。
```

教學時提醒：

```text
這不是正式金融資料來源。
這是教學 seed data，用來支援 NL2SQL flow、validator、eval、UI demo。
```

## Step 3：修改 DatabaseSummaryService，讓 summary 顯示新表

檔案：

```text
src/main/java/com/example/financialnl2sql/service/DatabaseSummaryService.java
```

修改重點：

```text
FINANCIAL_TABLES 加入 analyst_estimates 和 sector_benchmarks。
```

為什麼要改：

```text
/api/db/summary 是學生確認資料庫狀態的第一個 endpoint。
如果新表沒有出現在 summary，學生不知道資料是否真的載入。
```

如果不改會怎樣：

```text
H2 裡有新表，但 UI 或 API summary 看不到。
學生 debug 時會以為資料沒有建立成功。
```

## Step 4：修改 SchemaCatalogService，讓 Data Catalog 看得懂新表

檔案：

```text
src/main/java/com/example/financialnl2sql/service/SchemaCatalogService.java
```

修改重點：

```text
Allowlist 加入 analyst_estimates 和 sector_benchmarks。
新增 table description。
新增每個新 column 的中文描述。
```

為什麼需要 Data Catalog：

```text
使用者不知道資料庫裡有什麼表。
Data Catalog 讓 non-technical user 可以看到可查詢的資料。
對學生來說，也能理解 schema 如何支援自然語言問題。
```

為什麼不能直接把 H2 所有表都秀出來：

```text
query_history 是系統內部表，不應該讓使用者拿來問分析問題。
只展示 allowlisted financial tables，避免 prompt 和 UI 污染。
```

## Step 5：修改 SqlValidator，允許新表但仍維持安全界線

檔案：

```text
src/main/java/com/example/financialnl2sql/service/SqlValidator.java
```

修改重點：

```text
Allowed table list 加入 analyst_estimates 和 sector_benchmarks。
```

為什麼要改：

```text
AI 或 rule-based generator 產生的新 SQL 會 join analyst_estimates 或 sector_benchmarks。
如果 validator 不認得新表，正確 SQL 也會被 reject。
```

為什麼這仍然安全：

```text
Validator 仍然只允許 SELECT。
仍然阻擋 DROP / DELETE / UPDATE / INSERT / ALTER 等危險語句。
仍然阻擋多語句、comment、未知 table。
只是把兩張新的業務資料表加入 allowlist。
```

教學重點：

```text
Validator 不是一次寫完就不用管。
每次 domain schema 擴充，都要同步更新安全 allowlist 和測試。
```

## Step 6：修改 SchemaRetrievalService，讓 RAG-lite 找得到新 domain context

檔案：

```text
src/main/java/com/example/financialnl2sql/service/SchemaRetrievalService.java
```

L11 新增 glossary：

```text
analyst estimate
revenue beat
EPS miss
sector benchmark
```

L11 新增 retrieval 規則：

```text
estimate / analyst / surprise / beat / miss
-> analyst_estimates + quarterly_financials + companies

benchmark / sector average / industry average
-> sector_benchmarks + valuation_metrics + companies
```

為什麼這一步重要：

```text
RAG-lite 的目標是先挑出相關上下文，再交給 SQL generator。
如果使用者問 beat estimate，但 retriever 沒挑 analyst_estimates，
OpenAI 就比較容易不知道該用哪張表。
```

教學時可以這樣講：

```text
這就是 RAG 的核心精神。
不是一定要 vector DB，而是先把相關資料找出來。
L11 用 deterministic keyword retrieval，因為這比較容易教、容易測。
```

## Step 7：修改 RuleBasedSqlGenerator，新增三個可 demo 的金融分析問題

檔案：

```text
src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
```

L11 新增三個 intent：

```text
revenue_beat_estimates
eps_miss_estimates
valuation_vs_sector_benchmark
```

### revenue_beat_estimates

使用者問題例子：

```text
show companies that beat revenue estimates
```

SQL 核心：

```text
quarterly_financials.revenue > analyst_estimates.estimated_revenue
```

查詢意義：

```text
找出實際營收高於分析師預估的公司。
```

### eps_miss_estimates

使用者問題例子：

```text
show companies that missed EPS estimates
```

SQL 核心：

```text
quarterly_financials.eps < analyst_estimates.estimated_eps
```

查詢意義：

```text
找出 EPS 低於分析師預估的公司。
```

### valuation_vs_sector_benchmark

使用者問題例子：

```text
find companies cheaper than sector benchmark
```

SQL 核心：

```text
valuation_metrics.pe_ratio < sector_benchmarks.avg_pe_ratio
valuation_metrics.revenue_growth_yoy > sector_benchmarks.avg_revenue_growth_yoy
```

查詢意義：

```text
找出估值比同產業便宜，但成長率比同產業平均更高的公司。
```

為什麼 rule-based fallback 仍然重要：

```text
課堂上 OpenAI key 可能沒設定、quota 可能不足、網路可能不穩。
Rule-based fallback 讓學生仍能完成主要 data flow。
測試也可以不依賴外部 API。
```

## Step 8：修改 EvalService，讓新能力有測試保護

檔案：

```text
src/main/java/com/example/financialnl2sql/service/EvalService.java
```

L11 eval 從 10 cases 擴充到 13 cases。

新增：

```text
revenue-beat-estimates
eps-miss-estimates
valuation-vs-sector-benchmark
```

每個 eval 不只看 status，也檢查：

```text
intent 是否正確。
SQL 是否包含必要 fragment。
retrieved tables 是否正確。
retrieved glossary terms 是否正確。
row count 是否達到最低要求。
```

為什麼這很重要：

```text
AI data agent 不是只看 UI 有沒有跑出結果。
SQL 用錯 table，也可能跑出看似正常的資料。
Eval 要檢查中間步驟，才能抓到 agent routing 和 retrieval regression。
```

預期 eval summary：

```text
total = 13
passed = 13
failed = 0
executableSql = 8
unsafeBlocked = 3
```

## Step 9：修改 UI，加入新 demo 問題

檔案：

```text
src/main/resources/static/index.html
```

修改重點：

```text
Header 顯示 Checkpoint L11 financial dataset expansion。
新增 Revenue beat 範例按鈕。
新增 Sector benchmark 範例按鈕。
```

為什麼 UI 只做小改：

```text
這個 lite 專案的主戰場是 Spring Boot backend。
UI 是 presentation layer，不應該在 L11 引入 React 或複雜前端狀態。
```

教學時可以這樣 demo：

```text
1. 先看左邊 Data Catalog，確認 analyst_estimates 和 sector_benchmarks。
2. 點 Revenue beat。
3. 看 Retrieved Context 是否包含 analyst_estimates。
4. 看 Generated SQL 是否 join analyst_estimates。
5. 看 Result Table。
6. 點 Run Eval，確認 13/13 passed。
```

## Step 10：新增與更新測試

重要測試：

```text
DatabaseSummaryIntegrationTest
SchemaCatalogIntegrationTest
RetrievalControllerIntegrationTest
AskControllerIntegrationTest
EvalControllerIntegrationTest
StaticUiIntegrationTest
SqlValidatorTest
```

每個測試的目的：

```text
DatabaseSummaryIntegrationTest：確認 seed data row counts 正確。
SchemaCatalogIntegrationTest：確認 Data Catalog 有新表和欄位描述。
RetrievalControllerIntegrationTest：確認問題能找出 analyst/benchmark context。
AskControllerIntegrationTest：確認 /api/ask 能產生新 SQL 並查到資料。
EvalControllerIntegrationTest：確認 13 個 eval 全部通過。
StaticUiIntegrationTest：確認首頁不是 404，且顯示 L11 UI。
SqlValidatorTest：確認 validator 允許新表的 read-only SELECT。
```

為什麼要測這麼多層：

```text
L11 修改橫跨 DB、catalog、validator、retrieval、SQL generation、eval、UI。
只測 service 不夠，因為 API wiring 可能壞。
只測 UI 不夠，因為 SQL safety 可能壞。
所以每一層都放一個小而明確的測試。
```

## 如何啟動 L11

進入 L11 資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L11-financial-dataset-expansion'
```

先跑測試：

```powershell
.\mvnw.cmd test
```

預期：

```text
Tests run: 39, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

啟動：

```powershell
.\mvnw.cmd spring-boot:run
```

如果 8080 被占用：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18082"
```

打開：

```text
http://localhost:8080/
```

或：

```text
http://localhost:18082/
```

## 用 Postman 驗證

Postman 比 PowerShell 適合學生，原因是：

```text
JSON request body 清楚。
中文比較不容易被 PowerShell 5.1 顯示成亂碼。
可以保存 request collection。
學生能分辨 method、URL、header、body。
```

### 1. DB summary

```text
Method: GET
URL: http://localhost:8080/api/db/summary
```

預期看到：

```text
analyst_estimates rowCount = 24
sector_benchmarks rowCount = 7
```

### 2. Retrieval context

```text
Method: GET
URL: http://localhost:8080/api/retrieval/context?question=show%20companies%20that%20beat%20revenue%20estimates
```

預期：

```text
checkpoint = L11
tables[].tableName 包含 analyst_estimates、quarterly_financials、companies
glossaryTerms[].term 包含 analyst estimate、revenue beat
```

### 3. Ask API

```text
Method: POST
URL: http://localhost:8080/api/ask
Header: Content-Type: application/json; charset=utf-8
Body type: raw JSON
```

Body：

```json
{
  "question": "show companies that beat revenue estimates"
}
```

預期：

```text
status = SUCCESS
checkpoint = L11
intent = revenue_beat_estimates
sql 包含 analyst_estimates
rowCount > 0
```

### 4. Eval

```text
Method: POST
URL: http://localhost:8080/api/evals/run
```

預期：

```text
total = 13
passed = 13
failed = 0
```

## 課堂講解順序建議

建議不要一開始就講 OpenAI。

推薦順序：

```text
1. 先打開 Data Catalog，看新表 analyst_estimates 和 sector_benchmarks。
2. 問學生：如果要問 revenue beat estimate，需要哪些表？
3. 解釋 analyst_estimates 和 quarterly_financials 的 join。
4. 打 /api/retrieval/context，看系統如何先選 context。
5. 打 /api/ask，看 context 如何進入 SQL generation。
6. 看 SqlValidator，說明新表必須在 allowlist。
7. 看 EvalService，說明不是 demo 成功就結束，要有 regression tests。
8. 打開 UI，做完整 demo。
```

這樣學生會先理解資料模型和安全邏輯，再理解 AI generator。

## 常見學生問題

### Q1：這些是真實金融資料嗎？

不是。這是 deterministic teaching seed data。

原因：

```text
課堂重點是 NL2SQL agent architecture，不是金融資料工程。
用可重現資料，學生比較容易 debug。
```

### Q2：為什麼不直接接 Yahoo Finance 或 Polygon？

因為那會把課程變成資料 ingestion project。

這個 checkpoint 的重點是：

```text
schema design
NL2SQL
SQL safety
retrieval context
eval
```

真實 API 可以作為 12 週實習版的 extension。

### Q3：為什麼不直接讓 OpenAI 看整個 schema？

因為 schema 變大後，全部塞進 prompt 會變得不可控。

L11 繼續沿用 L10 的 RAG-lite：

```text
先根據問題挑相關 tables 和 glossary。
再把 narrowed context 給 SQL generator。
```

這樣比較接近真實 AI agent 的設計。

### Q4：為什麼 eval 不呼叫 OpenAI？

因為課堂 eval 要穩定。

如果 eval 每次都打 OpenAI：

```text
會受 API key、quota、網路、模型行為變動影響。
學生很難判斷是程式錯，還是外部服務不穩。
```

所以 L11 eval 使用 rule-based generator，目標是保護系統邏輯。

### Q5：這還算 AI agent 嗎？

算 lite 版 AI data agent。

原因：

```text
它有 user intent。
它會做 context retrieval。
它會產生或選擇 SQL action。
它會先經過 validator 安全檢查。
它會執行 tool，也就是 database query。
它會記錄 trace 和 eval。
```

但它不是 autonomous multi-agent system。這是刻意簡化，適合教學。

## Bar Raiser Final Review

L11 通過。

優點：

```text
1. Domain depth 變強：從普通財報查詢，提升到 analyst estimate 和 sector benchmark。
2. 教學連貫：延續 L10 的 RAG-lite，不重寫架構。
3. 安全界線清楚：新表要進 validator allowlist，仍只允許 SELECT。
4. 可觀察性完整：retrievedContext、query_history、eval 都能看到 agent 中間步驟。
5. 測試覆蓋合理：DB、schema、retrieval、ask、eval、UI、validator 都有測。
```

仍然不是正式 production system：

```text
沒有使用真實金融資料。
沒有 user auth。
沒有 Postgres。
沒有 vector DB。
沒有 cost monitoring。
```

但對 lite 教學版來說，這些不是缺點。L11 的定位是讓學生在可控範圍內理解：

```text
好資料模型 + RAG context + SQL safety + eval
```

這比單純做 chatbot 更有履歷價值。

## L11 完成標準

學生完成 L11 後，應該能清楚說出：

```text
為什麼新增 analyst_estimates。
為什麼新增 sector_benchmarks。
Data Catalog 和 validator 為什麼都要同步更新。
RAG-lite 如何把 question mapping 到 tables/glossary。
Rule-based fallback 為什麼仍然存在。
Eval 如何檢查 retrieval 和 SQL correctness。
```

技術驗收：

```text
.\mvnw.cmd test 通過。
/api/db/summary 顯示 7 張 financial tables。
/api/retrieval/context 對 estimate 問題能選 analyst_estimates。
/api/ask 對 revenue beat 問題回傳 SUCCESS。
/api/evals/run 顯示 13/13 passed。
Browser UI 顯示 Checkpoint L11 financial dataset expansion。
```
