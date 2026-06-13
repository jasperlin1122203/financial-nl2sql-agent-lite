# Financial NL2SQL Agent Lite Checkpoints

這是簡化版專案，獨立於完整版 `governed-nl2sql-agent`。

教學原則：

```text
每次只新增一個清楚觀念。
每個 checkpoint 都要能跑、能測、能解釋。
不要一次加入 DB、OpenAI、validator、chart，否則學生不知道錯在哪裡。
```

## L1: Spring Boot Health API

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L1_SPRING_BOOT_HEALTH_ZH.md
```

Teaching log:

```text
docs/TEACHING_LOG_ZH.md
```

Teaching goal:

```text
先讓學生理解 backend server 是整個 AI data agent 的入口。
```

Verification:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Expected endpoint:

```text
GET http://localhost:8080/api/health
```

## L2: H2 Database and Financial Schema

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L2_H2_FINANCIAL_SCHEMA_ZH.md
```

Implemented scope:

```text
companies
daily_prices
quarterly_financials
valuation_metrics
macro_indicators
GET /api/db/summary
```

## L3: Schema Catalog API

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L3_SCHEMA_CATALOG_ZH.md
```

Implemented scope:

```text
GET /api/schema
Return allowlisted financial tables, columns, data types, nullability, and Chinese descriptions.
```

## L4: Rule-based NL2SQL Flow

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L4_RULE_BASED_NL2SQL_ZH.md
```

Implemented scope:

```text
POST /api/ask
hardcoded question patterns -> SQL -> query execution
SUCCESS response includes intent, generated SQL, row count, and query result rows.
UNSUPPORTED response returns no SQL and no data.
```

Teaching goal:

```text
讓學生第一次看到「白話問題如何進入後端，後端如何產生 SQL，SQL 如何查出資料」。
這一步先不用 OpenAI，避免學生把 AI API、prompt、DB、HTTP 全部混在一起 debug。
```

## L5: SQL Validator

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L5_SQL_VALIDATOR_ZH.md
```

Implemented scope:

```text
Only SELECT.
Block DROP / DELETE / UPDATE / INSERT / ALTER / TRUNCATE / CREATE / MERGE / GRANT / REVOKE / CALL / EXECUTE.
Reject multiple SQL statements.
Reject SQL comments.
Reject comma-style joins.
Allow only known financial tables.
Return REJECTED before query execution when validation fails.
```

Teaching goal:

```text
讓學生理解 AI data agent 不能把 raw SQL 直接丟進資料庫。
SQL validator 是 OpenAI SQL generator 前面必須有的安全閘門。
```

## L6: OpenAI SQL Generator

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L6_OPENAI_SQL_GENERATOR_ZH.md
```

Implemented scope:

```text
Use OpenAI Responses API to generate SQL.
Read OPENAI_API_KEY from environment or .env.local.
Expose GET /api/ai/status with safe metadata only.
Keep rule-based fallback when OpenAI is disabled, missing, or unavailable.
Validate all generated SQL with SqlValidator before execution.
Do not call OpenAI from automated tests.
```

Teaching goal:

```text
讓學生理解 AI integration 的正確位置：AI 只負責 SQL proposal，安全與執行仍由後端 deterministic code 控制。
```

## L7: Query History / Observability

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L7_QUERY_HISTORY_OBSERVABILITY_ZH.md
```

Implemented scope:

```text
Add query_history table.
Add QueryHistoryService.
Add GET /api/query-history.
Add GET /api/query-history/{id}.
Add historyId to POST /api/ask response.
Record SUCCESS, UNSUPPORTED, REJECTED, and ERROR outcomes.
Keep query_history out of Data Catalog and AI schema prompt.
Add integration tests for history list/detail and major execution paths.
```

Teaching goal:

```text
讓學生理解 AI data agent 不能只產生答案，還要能追蹤每一次模型輸出、安全判斷、執行結果與失敗原因。
```

## L8: Single-file Presentation UI

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L8_SINGLE_FILE_UI_ZH.md
```

Implemented scope:

```text
Add src/main/resources/static/index.html.
Serve the UI from GET / through Spring Boot static resources.
Render backend status and safe AI configuration metadata.
Render Data Catalog from GET /api/schema.
Submit natural language questions to POST /api/ask.
Display generated SQL, result table, and CSS bar view.
Render query history from GET /api/query-history.
Render run detail from GET /api/query-history/{id}.
Add StaticUiIntegrationTest to prevent homepage 404.
```

Teaching goal:

```text
讓學生不用只靠 Postman demo，而是能用瀏覽器展示完整 AI data agent flow，同時不引入 React 或 npm，避免偏離 backend/AI 主線。
```

## L9: Mini Eval Set

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L9_MINI_EVAL_SET_ZH.md
```

Implemented scope:

```text
Add EvalCase, EvalCaseResult, and EvalRunResponse models.
Add EvalService with 10 deterministic eval cases.
Add POST /api/evals/run.
Use RuleBasedSqlGenerator for stable eval runs.
Check SUCCESS, UNSUPPORTED, and REJECTED outcomes.
Check required SQL fragments, forbidden SQL fragments, expected intent, and minimum row count.
Add Mini Eval section to the single-file UI.
Add EvalControllerIntegrationTest.
Use eval to catch and fix rule priority bug for average PE by sector.
```

Teaching goal:

```text
讓學生理解 AI data agent 不能只靠 demo，還需要固定 eval set 來防止 NL2SQL correctness 和 SQL safety regression。
```

## L10: RAG-lite Schema / Glossary Retrieval

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L10_RAG_LITE_RETRIEVAL_ZH.md
```

Implemented scope:

```text
Add a small local glossary and schema retrieval step before OpenAI SQL generation.
Add SchemaRetrievalService with deterministic keyword retrieval.
Add GlossaryTerm, RetrievedTable, and RetrievedContext models.
Add GET /api/retrieval/context as a retrieval debug endpoint.
Return retrievedContext from POST /api/ask.
Store retrieved tables and glossary terms in query_history.
Use retrieved context in OpenAI SQL generator prompt instead of full schema.
Show Retrieved Context in the single-file UI.
Extend mini eval cases to check retrieval quality.
Add RetrievalControllerIntegrationTest.
Keep it deterministic and teaching-friendly; do not introduce vector DB yet.
```

Teaching goal:

```text
讓學生理解 RAG 的核心不是「一定要向量資料庫」，而是先把相關上下文找出來，再交給 LLM 使用。
L10 用 deterministic retriever 教清楚資料流；後續進階版才適合加入 embeddings、pgvector、reranking。
```

## L11: Financial Dataset Expansion

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L11_FINANCIAL_DATASET_EXPANSION_ZH.md
```

Implemented scope:

```text
Expand companies from 12 to 24.
Expand quarterly_financials from 4 quarters to 8 quarters.
Expand daily_prices to 2160 rows.
Add analyst_estimates table.
Add sector_benchmarks table.
Add schema catalog descriptions for the new tables and columns.
Allow the new tables in SqlValidator.
Teach RAG-lite retrieval to select analyst estimate and sector benchmark context.
Add new NL2SQL rules:
- revenue_beat_estimates
- eps_miss_estimates
- valuation_vs_sector_benchmark
Extend Mini Eval from 10 to 13 cases.
Update UI example buttons for Revenue beat and Sector benchmark.
Add/extend integration tests for DB summary, schema, retrieval, ask, eval, UI, and validator.
```

Teaching goal:

```text
讓學生理解資料集品質會直接影響 AI data agent 的價值。
L11 不只是「加更多 rows」，而是新增金融分析常見問題需要的 domain tables：
分析師預估、actual vs estimate surprise、sector benchmark comparison。
```

Why this matters:

```text
L10 已經有 RAG-lite flow，但資料集仍偏簡單。
如果 demo 只能問 top revenue 或 low PE，專案看起來像 toy project。
L11 加入 analyst_estimates 和 sector_benchmarks 後，學生可以 demo 更接近金融分析工作的問題：
- 哪些公司營收 beat estimate？
- 哪些公司 EPS miss estimate？
- 哪些公司估值低於同產業平均，但成長率高於同產業平均？
```

## L12: Clarifying Question Mode

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L12_CLARIFYING_QUESTION_MODE_ZH.md
```

Implemented scope:

```text
Add NEEDS_CLARIFICATION status.
Add ClarificationService.
Add ClarificationPrompt and ClarificationOption models.
Update AskResponse to return structured clarification payload.
Update Nl2SqlService so ambiguous questions stop before SQL generation.
Update query_history schema to store clarification question and options.
Update QueryHistoryService and QueryHistoryEntry.
Extend mini eval from 13 to 15 cases.
Add clarification eval cases for "show best companies" and "rank companies".
Update single-file UI with Clarification section and Clarify best example button.
Add ClarificationServiceTest and API/history/eval/UI integration tests.
```

Teaching goal:

```text
讓學生理解 AI agent 不應該在資訊不足時硬猜。
L12 建立 decision boundary：
資訊足夠才產 SQL；資訊不足但可補問就回 NEEDS_CLARIFICATION。
```

Why this matters:

```text
show best companies 看起來很自然，但 best 沒有 metric。
如果系統直接猜 revenue 或 PE，就會造成隱性錯誤。
L12 讓 agent 先問使用者想用 revenue、valuation、estimate surprise 還是 sector benchmark。
這比普通 chatbot 更像真實的 AI data agent。
```

## L13: Agent Trace UI

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L13_AGENT_TRACE_UI_ZH.md
```

Implemented scope:

```text
Add AgentTraceStep model.
Add trace to AskResponse.
Build trace steps in Nl2SqlService.
Trace retrieval, clarification, SQL generation, validation, execution, and final response.
Return skipped trace steps when the agent stops early.
Update single-file UI with Agent Trace section.
Update integration tests to assert trace is returned.
Update checkpoint labels from L12 to L13.
```

Teaching goal:

```text
讓學生理解 AI agent 不是只要產答案，還要能被觀察、被解釋、被 debug。
L13 把 agent decision path 顯示在 UI 上，讓面試 demo 可以清楚說明每一步為什麼發生。
```

Why this matters:

```text
一般 demo 只會顯示最後結果。
L13 顯示 retrieval、clarification、sql_generation、validation、execution、final_response。
這讓學生可以回答面試官：
- 系統為什麼選這些 table？
- 模糊問題為什麼沒有產 SQL？
- SQL 是在哪一步被安全閘門擋下？
- DB 到底有沒有被查詢？
```

## L14: Railway Deployment with H2

Status: implemented.

Guide:

```text
docs/CHECKPOINT_L14_RAILWAY_DEPLOYMENT_H2_ZH.md
```

Implemented scope:

```text
Add Dockerfile for Railway deployment.
Add .dockerignore.
Add railway.json with Dockerfile builder and /api/health healthcheck.
Change Spring Boot port to server.port=${PORT:8080}.
Disable H2 console by default for public deployment.
Update UI and API checkpoint labels to L14.
Add RailwayDeploymentConfigTest.
Write detailed Railway deployment teaching guide.
```

Teaching goal:

```text
讓學生理解一個 AI data agent 不應該只停在 localhost。
L14 教 local app 如何變成 public demo URL，同時保留 H2 以降低第一次部署難度。
```

Why this matters:

```text
Railway deployment 讓學生可以把 demo URL 放進履歷、GitHub README 或面試作品集。
這一步主要教 cloud port、environment variables、healthcheck、Dockerfile 和 public URL。
PostgreSQL persistence 留到後續 checkpoint。
```
