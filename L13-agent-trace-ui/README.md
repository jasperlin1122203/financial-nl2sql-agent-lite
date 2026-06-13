# Financial NL2SQL Agent Lite

Teaching-friendly Spring Boot project for building a governed financial data agent step by step.

## Current Checkpoint

目前完成到 Checkpoint L13：Agent Trace UI。

L13 的核心能力：

```text
每次使用者送出自然語言問題後，API 不只回傳 SQL 和查詢結果。
它也回傳 agent trace，讓使用者和學生看到系統每一步怎麼決策。
```

Trace 會顯示：

```text
1. retrieval
2. clarification
3. sql_generation
4. validation
5. execution
6. final_response
```

## Why This Matters

L12 已經讓 agent 在問題模糊時先反問。L13 再補上可解釋性：

```text
使用者不只看到答案。
使用者也看到系統為什麼這樣回答。
```

這對 AI agent development 很重要，因為面試官通常會問：

```text
你的 agent 怎麼知道要用哪張表？
它什麼時候反問？
SQL 有沒有安全檢查？
如果沒有執行 SQL，是在哪一步停下來？
```

L13 讓這些答案可以直接從 UI 和 API response 講出來。

## Flow

```text
Question
-> RAG-lite retrieval
-> ClarificationService
-> SQL generator
-> SqlValidator
-> JdbcTemplate execution
-> query_history
-> AskResponse
-> Agent Trace UI
```

## How To Run

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L13-agent-trace-ui'
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Open:

```text
http://localhost:8080/
```

If port 8080 is busy:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18083"
```

Open:

```text
http://localhost:18083/
```

## Manual API Test

Run these in Postman, or in a second PowerShell window while Spring Boot is running.

### 1. 明確問題 -> SUCCESS

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

PowerShell:

```powershell
$body = @{ question = "show top revenue companies for the latest quarter" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

Expected:

```text
status = SUCCESS
checkpoint = L13
intent = top_revenue_companies
trace includes retrieval, clarification, sql_generation, validation, execution, final_response
```

### 2. 資訊不足但可補問 -> NEEDS_CLARIFICATION

```json
{
  "question": "show best companies"
}
```

PowerShell:

```powershell
$body = @{ question = "show best companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

Expected:

```text
status = NEEDS_CLARIFICATION
generatorSource = clarification-detector
sql = null
trace sql_generation status = skipped
trace execution status = skipped
```

### 3. 超出能力範圍 -> UNSUPPORTED

```json
{
  "question": "predict which stock will double tomorrow"
}
```

Expected:

```text
status = UNSUPPORTED
intent = unsupported
sql = null
trace sql_generation status = unsupported
trace execution status = skipped
```

### 4. SQL 不安全 -> REJECTED

This endpoint is teaching/debug-only. It validates SQL without executing unsafe SQL.

```json
{
  "sql": "DELETE FROM companies"
}
```

PowerShell:

```powershell
$body = @{ sql = "DELETE FROM companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/sql/validate" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

Expected:

```text
safe = false
reason mentions SELECT/read-only rule
```

## What To Look For In The Browser

Open the UI and run:

```text
show best companies
```

You should see:

```text
Status: NEEDS_CLARIFICATION
Generated SQL: clarification question text, no SQL
Clarification: clickable metric options
Agent Trace:
  retrieval -> completed
  clarification -> needs_clarification
  sql_generation -> skipped
  validation -> skipped
  execution -> skipped
  final_response -> needs_clarification
```

Then click `Highest revenue` or paste:

```text
show top revenue companies for the latest quarter
```

You should see:

```text
Status: SUCCESS
Generated SQL: SELECT from quarterly_financials
Result Table: 5 rows
Agent Trace:
  retrieval -> completed
  clarification -> completed
  sql_generation -> completed
  validation -> completed
  execution -> completed
  final_response -> success
```

## Main Files

```text
src/main/java/com/example/financialnl2sql/model/AgentTraceStep.java
src/main/java/com/example/financialnl2sql/model/AskResponse.java
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
src/main/resources/static/index.html
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
src/test/java/com/example/financialnl2sql/controller/StaticUiIntegrationTest.java
```

## Teaching Guide

Detailed guide:

```text
docs/CHECKPOINT_L13_AGENT_TRACE_UI_ZH.md
```

Teaching log:

```text
docs/TEACHING_LOG_ZH.md
```

## Mini Eval

```text
POST http://localhost:8080/api/evals/run
```

Expected:

```text
total = 15
passed = 15
failed = 0
executableSql = 8
unsafeBlocked = 3
checkpoint = L13
```

## Bar Raiser Note

L13 是合理升級，因為它沒有新增新的外部 dependency，也沒有擴大資料庫 schema。

它補上的是 AI agent 專案很重要的面試點：

```text
observability
explainability
decision trace
debuggable pipeline
```

這讓專案不只是「問一句話，得到一張表」，而是能清楚展示 agent 的內部決策。
