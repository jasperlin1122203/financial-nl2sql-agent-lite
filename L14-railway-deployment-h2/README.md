# Financial NL2SQL Agent Lite

Teaching-friendly Spring Boot project for building and deploying a governed financial data agent step by step.

## Current Checkpoint

目前完成到 Checkpoint L14：Railway Deployment with H2。

L14 的核心能力：

```text
把 L13 的 Spring Boot + H2 + AI Agent demo 準備好部署到 Railway。
這一版先不接 PostgreSQL，目標是快速取得 public demo URL。
```

## What Changed In L14

```text
Add Dockerfile for Railway deployment.
Add .dockerignore.
Add railway.json with Dockerfile builder and /api/health healthcheck.
Change server.port from fixed 8080 to ${PORT:8080}.
Disable H2 console by default for public deployment.
Add RailwayDeploymentConfigTest.
Update UI checkpoint label to L14.
```

## Why H2 First

L14 刻意保留 H2：

```text
學生先學 local app -> public URL。
不用同時處理 PostgreSQL、migration、seed script、DB credentials。
```

限制也要講清楚：

```text
H2 是 in-memory database。
Railway service 重啟後 query_history 會消失。
金融 seed data 會在每次啟動時重新建立。
這是 demo deployment，不是 production persistence。
```

## Local Run

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L14-railway-deployment-h2'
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

## Railway Deployment: Recommended GitHub Flow

1. Push this checkpoint folder to a GitHub repository.

2. Go to Railway:

```text
https://railway.com
```

3. Create a new project.

4. Choose:

```text
Deploy from GitHub repo
```

5. Select the repository.

6. If the repository contains multiple projects, set the service root directory to:

```text
financial-nl2sql-agent-lite-checkpoints/L14-railway-deployment-h2
```

7. Railway will detect the `Dockerfile` and build the app.

8. In Railway service variables, set:

```text
OPENAI_API_KEY=<your key>
OPENAI_MODEL=gpt-5.5
OPENAI_ENABLED=true
```

For fallback-only demo:

```text
OPENAI_ENABLED=false
```

9. In the service Networking section, click:

```text
Generate Domain
```

10. Open the generated public URL.

## Verify Deployment

Replace `<your-railway-url>` with the generated domain.

Health check:

```text
https://<your-railway-url>/api/health
```

Expected:

```json
{
  "status": "ok",
  "service": "financial-nl2sql-agent-lite-api"
}
```

Browser UI:

```text
https://<your-railway-url>/
```

Test query:

```text
show top revenue companies for the latest quarter
```

Expected:

```text
Status = SUCCESS
Result Table has 5 rows
Agent Trace shows retrieval, sql_generation, validation, execution
```

Clarification query:

```text
show best companies
```

Expected:

```text
Status = NEEDS_CLARIFICATION
Clarification options are shown
Agent Trace shows skipped SQL generation and execution
```

## Files Added

```text
Dockerfile
.dockerignore
railway.json
src/test/java/com/example/financialnl2sql/deployment/RailwayDeploymentConfigTest.java
docs/CHECKPOINT_L14_RAILWAY_DEPLOYMENT_H2_ZH.md
```

## Teaching Guide

Detailed guide:

```text
docs/CHECKPOINT_L14_RAILWAY_DEPLOYMENT_H2_ZH.md
```

Teaching log:

```text
docs/TEACHING_LOG_ZH.md
```

## Bar Raiser Note

L14 是高 CP 值升級。

它不增加資料庫複雜度，但讓專案從 localhost demo 變成 public URL demo。

面試時可以說：

```text
I deployed the Spring Boot AI data agent to Railway using Docker, environment variables, and a healthcheck endpoint. The demo uses H2 for stateless teaching deployment; a later checkpoint can replace H2 with PostgreSQL for persistence.
```

Sources:

```text
Railway Spring Boot guide: https://docs.railway.com/guides/spring-boot
Railway config as code: https://docs.railway.com/config-as-code/reference
Railway variables reference: https://docs.railway.com/variables/reference
```
