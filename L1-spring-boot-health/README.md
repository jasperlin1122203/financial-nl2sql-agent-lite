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

Checkpoint L1 is implemented:

```text
Browser or curl -> Spring Boot -> GET /api/health -> JSON response
```

Guide:

```text
docs/CHECKPOINT_L1_SPRING_BOOT_HEALTH_ZH.md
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
```

Expected response:

```json
{
  "status": "ok",
  "service": "financial-nl2sql-agent-lite-api",
  "checkpoint": "L1"
}
```
