# Financial NL2SQL Agent Lite Checkpoints

這個資料夾把每個教學 checkpoint 做成獨立、可執行的專案。

目的：

```text
老師可以逐步教。
學生可以回到任一 checkpoint 重跑。
某一步出問題時，可以直接比較上一個 checkpoint 的差異。
```

## Folders

```text
L1-spring-boot-health
L2-h2-financial-schema
L3-schema-catalog
L4-rule-based-nl2sql
L5-sql-validator
L6-openai-sql-generator
L7-query-history-observability
L8-single-file-ui
L9-mini-eval-set
L10-rag-lite-retrieval
L11-financial-dataset-expansion
L12-clarifying-question-mode
L13-agent-trace-ui
L14-railway-deployment-h2
```

## Teaching Rule

每個 folder 都應該可以獨立執行：

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

請不要在 L1 裡面加 L2 的內容，也不要在 L2 裡面依賴 L1 的檔案。

## Current Progress

目前已完成到 L14：

```text
L1: Spring Boot health API
L2: H2 financial database schema and seed data
L3: Data Catalog API
L4: Rule-based NL2SQL API
L5: SQL Validator safety gate
L6: OpenAI SQL generator with rule-based fallback
L7: Query History / Observability
L8: Single-file presentation UI
L9: Mini Eval Set
L10: RAG-lite Schema / Glossary Retrieval
L11: Financial Dataset Expansion
L12: Clarifying Question Mode
L13: Agent Trace UI
L14: Railway Deployment with H2
```

L6 是第一個真的接 OpenAI 的 checkpoint：

```text
使用者問題 -> OpenAI SQL generator -> SQL validator -> H2 query -> JSON result
```

L7 接著補上 AI data agent 的可觀測性：

```text
使用者問題 -> SQL generator -> SQL validator -> H2 query -> query_history -> JSON result with historyId
```

L8 接著補上可以直接展示的 browser UI：

```text
Browser -> Spring Boot static index.html -> /api/schema + /api/ask + /api/query-history
```

L9 接著補上 AI data agent 的品質檢查：

```text
POST /api/evals/run -> deterministic eval cases -> correctness + safety report
```

L10 接著補上 RAG-lite 檢索上下文：

```text
使用者問題 -> schema/glossary retriever -> retrieved context -> SQL generator -> validator -> query execution
```

L11 接著把資料集與金融分析情境做得更像實習專案：

```text
新增 analyst_estimates + sector_benchmarks
支援 revenue beat estimate、EPS miss estimate、valuation vs sector benchmark
Mini Eval 從 10 cases 擴充到 13 cases
```

L12 接著補上 agent decision-making：

```text
模糊問題 -> NEEDS_CLARIFICATION -> 使用者選 metric/refined question
明確問題 -> SQL generator -> validator -> query execution
```

L13 接著補上 agent observability：

```text
每次 /api/ask -> trace retrieval / clarification / sql_generation / validation / execution / final_response
UI 顯示 Agent Trace，讓學生可以解釋 agent 每一步為什麼這樣走
```

L14 接著補上 public deployment：

```text
Spring Boot + H2 demo -> Dockerfile -> Railway -> public URL
保留 H2 降低第一次部署難度，PostgreSQL persistence 留到後續 checkpoint
```

目前主要教學文件：

```text
L14-railway-deployment-h2/docs/CHECKPOINT_L14_RAILWAY_DEPLOYMENT_H2_ZH.md
```

L13 教學文件仍保留：

```text
L13-agent-trace-ui/docs/CHECKPOINT_L13_AGENT_TRACE_UI_ZH.md
```

## References

快速概念對照：

```text
REFERENCE_UNSUPPORTED_VS_REJECTED_ZH.md
```

用途：

```text
如果學生問「L4 已經有 unsupported，L5 rejected 差在哪？」可以直接看這份。
```
