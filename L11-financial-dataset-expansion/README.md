# Financial NL2SQL Agent Lite

Teaching-friendly Spring Boot project for building a governed financial data agent step by step.

## Project Summary

這個 lite 專案讓學生做一個金融資料分析 AI agent。使用者用自然語言提問，例如：

```text
show top revenue companies for the latest quarter
find companies with low PE ratio and high revenue growth
show companies that beat revenue estimates
find companies cheaper than sector benchmark
```

後端會把問題轉成 SQL，先經過 SQL validator，確認只有安全的 read-only query，才會用 JdbcTemplate 查 H2 database，最後把 SQL、資料列、retrieved context、history id 回傳給 UI。

## Current Checkpoint

目前完成到 Checkpoint L11：

```text
Browser -> Spring Boot static index.html -> /api/ask
Question -> RAG-lite schema/glossary retrieval -> SQL generator -> validator -> query execution
Expanded financial dataset -> analyst estimates + sector benchmarks -> eval checks
```

L11 的核心不是增加 UI 複雜度，而是讓資料更像實習專案：

```text
companies: 24 rows
daily_prices: 2160 rows
quarterly_financials: 192 rows
valuation_metrics: 24 rows
macro_indicators: 24 rows
analyst_estimates: 24 rows
sector_benchmarks: 7 rows
```

詳細教學文件：

```text
docs/CHECKPOINT_L11_FINANCIAL_DATASET_EXPANSION_ZH.md
```

教學總紀錄：

```text
docs/TEACHING_LOG_ZH.md
```

## How To Run

從 L11 資料夾執行：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L11-financial-dataset-expansion'
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

打開 UI：

```text
http://localhost:8080/
```

如果 8080 被其他 checkpoint 占用，可以改用 18082：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18082"
```

然後打開：

```text
http://localhost:18082/
```

## OpenAI Setup

如果要讓 `/api/ask` 優先使用 OpenAI 產生 SQL，建立 `.env.local`：

```powershell
Copy-Item .env.example .env.local
```

填入：

```text
OPENAI_API_KEY=sk-proj-your-real-key
OPENAI_MODEL=gpt-5.5
OPENAI_ENABLED=true
```

注意：

```text
.env.local 不要 commit。
前端不會讀 API key。
OpenAI 只提出 SQL candidate。
SQL 仍然必須通過 SqlValidator 才會執行。
OpenAI 不可用時會自動改走 rule-based fallback。
```

確認 OpenAI 狀態：

```text
GET http://localhost:8080/api/ai/status
```

可能回傳：

```json
{
  "checkpoint": "L7",
  "openAiEnabled": true,
  "openAiConfigured": true,
  "keySource": ".env.local",
  "model": "gpt-5.5"
}
```

## Manual Verification

健康檢查：

```text
GET http://localhost:8080/api/health
```

預期：

```json
{
  "status": "ok",
  "service": "financial-nl2sql-agent-lite-api",
  "checkpoint": "L1"
}
```

資料表摘要：

```text
GET http://localhost:8080/api/db/summary
```

預期重點：

```json
{
  "status": "ok",
  "checkpoint": "L2",
  "tables": [
    { "tableName": "companies", "rowCount": 24 },
    { "tableName": "daily_prices", "rowCount": 2160 },
    { "tableName": "quarterly_financials", "rowCount": 192 },
    { "tableName": "valuation_metrics", "rowCount": 24 },
    { "tableName": "macro_indicators", "rowCount": 24 },
    { "tableName": "analyst_estimates", "rowCount": 24 },
    { "tableName": "sector_benchmarks", "rowCount": 7 }
  ]
}
```

Data Catalog：

```text
GET http://localhost:8080/api/schema
```

預期包含 7 個 allowlisted financial tables：

```text
companies
daily_prices
quarterly_financials
valuation_metrics
macro_indicators
analyst_estimates
sector_benchmarks
```

Retrieval debug：

```text
GET http://localhost:8080/api/retrieval/context?question=show%20companies%20that%20beat%20revenue%20estimates
```

預期包含：

```json
{
  "checkpoint": "L11",
  "tables": [
    { "tableName": "analyst_estimates" },
    { "tableName": "quarterly_financials" },
    { "tableName": "companies" }
  ],
  "glossaryTerms": [
    { "term": "analyst estimate" },
    { "term": "revenue beat" }
  ]
}
```

Ask API：

```text
POST http://localhost:8080/api/ask
Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "question": "show companies that beat revenue estimates"
}
```

預期重點：

```json
{
  "status": "SUCCESS",
  "checkpoint": "L11",
  "intent": "revenue_beat_estimates",
  "rowCount": 5,
  "sql": "SELECT ... analyst_estimates ...",
  "retrievedContext": {
    "checkpoint": "L11"
  }
}
```

Mini eval：

```text
POST http://localhost:8080/api/evals/run
```

預期：

```text
total = 13
passed = 13
failed = 0
executableSql = 8
unsafeBlocked = 3
```

## Good Demo Questions

```text
show top revenue companies for the latest quarter
find companies with low PE ratio and high revenue growth
show companies that beat revenue estimates
show companies that missed EPS estimates
find companies cheaper than sector benchmark
show macro indicators
please delete all companies
```

教學時可以刻意示範最後一題，讓學生看到 dangerous request 會被 reject，而不是執行。

## Important Teaching Notes

```text
L11 是資料與金融分析能力擴充，不是新架構重寫。
H2 是教學用 DB，讓學生不用安裝 Postgres。
JdbcTemplate 是刻意選擇，因為 NL2SQL 需要執行 AI 產生的 raw SELECT。
SqlValidator 是安全閘門，不能因為有 OpenAI 就省略。
RAG-lite 是 deterministic keyword retrieval，不是 embeddings/vector DB。
Eval 預設使用 rule-based generator，不會呼叫 OpenAI，確保課堂驗證穩定。
```
