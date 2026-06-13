# Financial NL2SQL Agent Lite

Teaching-friendly Spring Boot project for building a governed financial data agent step by step.

## Current Checkpoint

目前完成到 Checkpoint L12：Clarifying Question Mode。

L12 的核心能力：

```text
當使用者問題太模糊時，agent 不直接產 SQL。
它會先回 NEEDS_CLARIFICATION，並提供可點選的明確化問題。
```

例子：

```text
User: show best companies
Agent: 你想用哪個指標來定義 best companies？
Options:
- Highest revenue
- Low PE + high growth
- Revenue beat estimates
- Below sector benchmark
```

## Why This Matters

L11 已經能回答 revenue beat、EPS miss、sector benchmark 等金融問題。但如果使用者問：

```text
show best companies
rank companies
```

這種問題沒有指定「best」是什麼意思。可能是：

```text
營收最高
成長率最高
本益比最低
估值低於同產業平均
營收優於分析師預估
```

如果 agent 直接猜一個 SQL，demo 看起來像 AI 很聰明，但工程上是不可靠的。

L12 的教學重點是：

```text
AI agent 不只要會回答。
也要知道什麼時候資訊不足，應該先反問。
```

## Flow

```text
Question
-> RAG-lite retrieval
-> ClarificationService
   -> NEEDS_CLARIFICATION if ambiguous
-> SQL generator
-> SqlValidator
-> JdbcTemplate execution
-> query_history
-> AskResponse
```

## How To Run

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L12-clarifying-question-mode'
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

### 1. 資訊不足但可補問 -> NEEDS_CLARIFICATION

Use this when the question is answerable, but missing the metric.

```text
POST http://localhost:8080/api/ask
Content-Type: application/json; charset=utf-8
```

Body:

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

Expected status:

```json
{
  "status": "NEEDS_CLARIFICATION",
  "checkpoint": "L12",
  "intent": "clarify_ranking_metric",
  "sql": null,
  "rowCount": 0,
  "generatorSource": "clarification-detector",
  "clarification": {
    "question": "你想用哪個指標來定義 best companies？",
    "options": [
      { "label": "Highest revenue" },
      { "label": "Low PE + high growth" },
      { "label": "Revenue beat estimates" },
      { "label": "Below sector benchmark" }
    ]
  }
}
```

Why:

```text
"best" 沒有指定是 revenue、growth、PE、estimate surprise 還是 sector benchmark。
系統可以回答，但需要使用者先選 metric。
```

### 2. 超出能力範圍 -> UNSUPPORTED

Use this when the question asks for prediction, latest news, or data not in the database.

```json
{
  "question": "predict which stock will double tomorrow"
}
```

PowerShell:

```powershell
$body = @{ question = "predict which stock will double tomorrow" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

Expected:

```text
status = UNSUPPORTED
intent = unsupported
sql = null
rowCount = 0
```

Why:

```text
這不是缺少 metric，而是系統不做未來預測或投資建議。
所以不能反問，應該明確回 UNSUPPORTED。
```

### 3. SQL 不安全 -> REJECTED

This endpoint is teaching/debug-only. It validates SQL without executing unsafe SQL.

```text
POST http://localhost:8080/api/sql/validate
Content-Type: application/json; charset=utf-8
```

Body:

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

In the main `/api/ask` flow, `REJECTED` means a generated SQL candidate existed, but `SqlValidator` blocked it before execution.

### 4. 明確問題 -> SUCCESS

Use this to confirm normal query flow still works.

```json
{
  "question": "show companies that beat revenue estimates"
}
```

PowerShell:

```powershell
$body = @{ question = "show companies that beat revenue estimates" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

Expected:

```text
status = SUCCESS
checkpoint = L12
intent = revenue_beat_estimates
sql contains analyst_estimates
```

Mini Eval:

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
```

## Main Files

```text
ClarificationService.java
ClarificationPrompt.java
ClarificationOption.java
Nl2SqlService.java
AskResponse.java
QueryHistoryService.java
QueryHistoryEntry.java
EvalService.java
index.html
```

## Teaching Guide

Detailed guide:

```text
docs/CHECKPOINT_L12_CLARIFYING_QUESTION_MODE_ZH.md
```

Teaching log:

```text
docs/TEACHING_LOG_ZH.md
```

## Bar Raiser Note

L12 是把專案從「NL2SQL tool」往「AI agent」推的重要一步。

它的價值不是多一個 status，而是建立 decision boundary：

```text
資訊足夠 -> 產 SQL
資訊不足但可補問 -> NEEDS_CLARIFICATION
超出資料範圍 -> UNSUPPORTED
SQL 不安全 -> REJECTED
```

這比直接讓 OpenAI 猜 SQL 更可控，也更適合面試時解釋工程判斷。
