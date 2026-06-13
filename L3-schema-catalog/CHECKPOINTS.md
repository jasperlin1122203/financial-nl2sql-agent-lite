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

Status: not started.

Planned scope:

```text
POST /api/ask
hardcoded question patterns -> SQL -> query execution
```

## L5: SQL Validator

Status: not started.

Planned scope:

```text
Only SELECT.
Block DROP / DELETE / UPDATE / INSERT / ALTER / TRUNCATE.
Allow only known financial tables.
```

## L6: OpenAI SQL Generator

Status: not started.

Planned scope:

```text
Use OpenAI to generate SQL, keep rule-based fallback.
```

## L7: Presentation UI

Status: not started.

Planned scope:

```text
Single-file HTML UI for question input, SQL display, table result, and basic chart.
```

## L8: Query History and Mini Eval Set

Status: not started.

Planned scope:

```text
Persist query history.
Add 8-10 test cases proving successful queries and blocked unsafe queries.
```
