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

Checkpoint L3 is implemented:

```text
Browser or curl -> Spring Boot -> H2 metadata -> Data Catalog -> JSON response
```

Guide:

```text
docs/CHECKPOINT_L3_SCHEMA_CATALOG_ZH.md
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

Then open:

```text
http://localhost:8080/api/health
http://localhost:8080/api/db/summary
http://localhost:8080/api/schema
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
