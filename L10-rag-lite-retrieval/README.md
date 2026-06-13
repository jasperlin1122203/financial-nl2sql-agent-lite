# Financial NL2SQL Agent Lite

Teaching-friendly Spring Boot project for building a governed financial data agent step by step.

## Project Summary

Users will eventually ask financial analytics questions in plain language:

```text
Which companies had the highest revenue growth last quarter?
Which tech stocks have PE ratio below 25 and positive revenue growth?
Which companies had rising stock prices while net income declined?
```

The backend will turn the question into SQL, validate that the SQL is read-only and safe, execute it against a local database, and return the result for display.

## Current Checkpoint

Checkpoint L10 is implemented:

```text
Browser -> Spring Boot static index.html -> /api/ask + /api/query-history + /api/evals/run
Question -> RAG-lite schema/glossary retrieval -> SQL generator -> validator -> query execution
```

Guide:

```text
docs/CHECKPOINT_L10_RAG_LITE_RETRIEVAL_ZH.md
```

Teaching log:

```text
docs/TEACHING_LOG_ZH.md
```

## How To Run

From this folder:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Open the UI:

```text
http://localhost:8080/
```

Note:

```text
L10 adds deterministic RAG-lite retrieval. /api/ask now returns checkpoint=L10 and includes retrievedContext.
Query history also stores retrieved tables and glossary terms for debugging.
```

To enable OpenAI for live manual testing, create `.env.local`:

```powershell
Copy-Item .env.example .env.local
```

Then edit `.env.local`:

```text
OPENAI_API_KEY=sk-proj-your-real-key
OPENAI_MODEL=gpt-5.5
OPENAI_ENABLED=true
```

Do not commit `.env.local`.

Then verify read-only endpoints in a browser or Postman:

```text
http://localhost:8080/
http://localhost:8080/api/health
http://localhost:8080/api/db/summary
http://localhost:8080/api/schema
```

First check AI configuration:

```text
GET http://localhost:8080/api/ai/status
```

Expected safe metadata:

```json
{
  "checkpoint": "L7",
  "openAiEnabled": true,
  "openAiConfigured": true,
  "keySource": ".env.local",
  "model": "gpt-5.5"
}
```

Recommended L10 manual verification uses the browser UI first:

```text
http://localhost:8080/
```

Then click:

```text
Run Eval
```

Expected eval summary:

```text
10/10 passed (100%)
Executable SQL: 5
Unsafe blocked: 3
```

Retrieval debug endpoint:

```text
Method: GET
URL: http://localhost:8080/api/retrieval/context?question=find%20companies%20with%20low%20PE%20ratio%20and%20high%20revenue%20growth
```

Expected retrieval response includes:

```json
{
  "checkpoint": "L10",
  "tables": [
    { "tableName": "valuation_metrics" },
    { "tableName": "companies" }
  ],
  "glossaryTerms": [
    { "term": "low PE" },
    { "term": "high revenue growth" }
  ]
}
```

Postman eval verification:

```text
Method: POST
URL: http://localhost:8080/api/evals/run
```

Use Postman as a backup for API-level debugging:

```text
Method: POST
URL: http://localhost:8080/api/ask
Header: Content-Type: application/json; charset=utf-8
Body type: raw JSON
```

Body:

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

PowerShell can also be used as a backup:

```powershell
$body = @{ question = "找出最近一季 revenue 最高的公司" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

L7 keeps the teaching-only validation endpoint that checks SQL without executing it:

```text
Method: POST
URL: http://localhost:8080/api/sql/validate
Header: Content-Type: application/json; charset=utf-8
Body type: raw JSON
```

Safe SQL body:

```json
{
  "sql": "SELECT ticker, company_name FROM companies"
}
```

Unsafe SQL body:

```json
{
  "sql": "DROP TABLE companies"
}
```

Expected health response:

```json
{
  "status": "ok",
  "service": "financial-nl2sql-agent-lite-api",
  "checkpoint": "L1"
}
```

Expected DB summary includes:

```json
{
  "status": "ok",
  "checkpoint": "L2",
  "tables": [
    { "tableName": "companies", "rowCount": 12 },
    { "tableName": "daily_prices", "rowCount": 1080 },
    { "tableName": "quarterly_financials", "rowCount": 48 },
    { "tableName": "valuation_metrics", "rowCount": 12 },
    { "tableName": "macro_indicators", "rowCount": 24 }
  ]
}
```

Expected schema catalog includes 5 allowed financial tables:

```text
companies
daily_prices
quarterly_financials
valuation_metrics
macro_indicators
```

Expected L10 ask response includes:

```json
{
  "status": "SUCCESS",
  "checkpoint": "L10",
  "historyId": 1,
  "intent": "top_revenue_companies",
  "rowCount": 5,
  "sql": "SELECT ...",
  "generatorSource": "openai",
  "retrievedContext": {
    "checkpoint": "L10",
    "tables": [
      { "tableName": "quarterly_financials" },
      { "tableName": "companies" }
    ],
    "glossaryTerms": [
      { "term": "latest quarter" }
    ]
  }
}
```

If OpenAI is disabled or unavailable, the response can use fallback:

```json
{
  "status": "SUCCESS",
  "checkpoint": "L10",
  "historyId": 1,
  "generatorSource": "rule-based-fallback"
}
```

After calling `/api/ask`, use the returned `historyId` to inspect the agent trace:

```text
GET http://localhost:8080/api/query-history/1
```

To see recent requests:

```text
GET http://localhost:8080/api/query-history?limit=10
```

Expected query history entry includes:

```json
{
  "status": "ok",
  "checkpoint": "L7",
  "entry": {
    "id": 1,
    "question": "show top revenue companies for the latest quarter",
    "status": "SUCCESS",
    "generatorSource": "rule-based-fallback",
    "intent": "top_revenue_companies",
    "retrievedTables": ["quarterly_financials", "companies"],
    "retrievedGlossaryTerms": ["latest quarter"],
    "safe": true,
    "rowCount": 5
  }
}
```

Supported L10 question categories:

```text
營收 / revenue / 業績
本益比 / PE / 成長 / growth
產業 / sector / 平均本益比
總經 / macro / 利率 / CPI / unemployment / treasury
```

Important teaching note:

```text
L10 UI calls OpenAI only through the Spring Boot backend.
The frontend/Postman never receives the API key.
OpenAI-generated SQL still must pass SqlValidator before query execution.
If OpenAI is unavailable, the app uses rule-based fallback.
POST /api/sql/validate is for teaching/debugging only and does not execute SQL.
Every POST /api/ask request writes a query_history record for observability.
The UI is a single static file at src/main/resources/static/index.html.
POST /api/evals/run uses deterministic rule-based eval and does not call OpenAI.
RAG-lite retrieval is deterministic keyword retrieval, not embeddings or vector search yet.
```
