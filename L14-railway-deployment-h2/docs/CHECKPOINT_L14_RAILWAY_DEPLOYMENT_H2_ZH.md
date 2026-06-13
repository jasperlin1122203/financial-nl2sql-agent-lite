# Checkpoint L14：Railway Deployment with H2

## 本 checkpoint 目標

L14 要完成一件事：

```text
把目前的 Financial NL2SQL Agent Lite 部署到 Railway，取得 public demo URL。
```

這一步先不做 PostgreSQL。

原因：

```text
學生第一次部署時，最大的學習目標是 local app -> cloud app。
如果同時加入 PostgreSQL，會多出 DB credentials、migration、seed data、networking。
這些都重要，但應該放到下一個 checkpoint。
```

## Bar Raiser Pre-Review

L14 範圍合理。

通過條件：

```text
1. 保留 H2，降低部署教學難度。
2. 支援 Railway 提供的 PORT。
3. 不把 OpenAI key 寫進 repo。
4. H2 console 不在 public deployment 預設開啟。
5. 有 healthcheck endpoint。
6. 有清楚的 Railway 部署文件。
```

不應該在 L14 同時做：

```text
PostgreSQL
pgvector
Grafana
CI/CD
custom domain
auth
multi-tenant
```

這些可以後續加。

## L14 之前與之後

L13：

```text
本機 Spring Boot app
H2 in-memory DB
Agent Trace UI
```

L14：

```text
Railway public URL
Dockerfile deployment
Railway healthcheck
Cloud environment variables
H2 stateless demo deployment
```

## Step 0：從 L13 複製成 L14

L14 是獨立資料夾：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L14-railway-deployment-h2
```

來源是：

```text
L13-agent-trace-ui
```

為什麼要獨立資料夾：

```text
部署會新增 Dockerfile、railway.json、cloud config。
這些概念跟 L13 的 agent trace 不同。
獨立 checkpoint 讓學生可以先學 agent，再學部署。
```

## Step 1：修改 server.port

修改檔案：

```text
src/main/resources/application.properties
```

L13：

```properties
server.port=8080
```

L14：

```properties
server.port=${PORT:8080}
```

為什麼：

```text
本機開發時，沒有 PORT 環境變數，所以用 8080。
Railway 這類雲端平台會指定一個 PORT，app 必須聽在那個 port。
如果 Spring Boot 固定聽 8080，雲端平台可能連不到 app。
```

教學說法：

```text
localhost 可以自己決定 port。
cloud platform 會告訴你的 app 要 listen 哪個 port。
```

## Step 2：關閉 H2 console 預設公開

修改檔案：

```text
src/main/resources/application.properties
```

L14：

```properties
spring.h2.console.enabled=${H2_CONSOLE_ENABLED:false}
```

為什麼：

```text
H2 console 很適合本機教學。
但部署到 public URL 後，不應該預設把 database console 開給外部網路。
```

本機如果真的要看 H2 console：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.h2.console.enabled=true"
```

或設定環境變數：

```powershell
$env:H2_CONSOLE_ENABLED="true"
.\mvnw.cmd spring-boot:run
```

教學說法：

```text
開發便利性和公開部署安全性要分開。
```

## Step 3：新增 Dockerfile

新增檔案：

```text
Dockerfile
```

內容重點：

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
RUN mvn package -DskipTests

FROM eclipse-temurin:17-jre
COPY --from=build /app/target/financial-nl2sql-agent-lite-0.1.0.jar app.jar
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

為什麼用 Dockerfile：

```text
Railway 可以自動偵測 Java app，也可以用 Dockerfile。
教學上 Dockerfile 比較明確：
哪個 JDK、怎麼 build、怎麼 run，都寫在 repo 裡。
```

為什麼 build stage 用 Maven image：

```text
這個專案目前只有 Windows mvnw.cmd。
Railway 的 Docker build 是 Linux container，不能執行 .cmd。
所以 Dockerfile 用 maven:3.9-eclipse-temurin-17，直接跑 mvn package。
```

為什麼 runtime stage 用 JRE：

```text
build 需要 Maven 和完整 JDK。
run 只需要 JRE。
multi-stage build 可以讓 runtime image 比較乾淨。
```

## Step 4：新增 .dockerignore

新增檔案：

```text
.dockerignore
```

內容：

```text
target
.git
.idea
.vscode
*.log
tmp-*.log
.env
.env.local
```

為什麼：

```text
Docker build context 不應該包含 target/、IDE 設定、log、或本機 secret。
.env.local 尤其不能進 Docker build context。
```

教學說法：

```text
.gitignore 是給 Git。
.dockerignore 是給 Docker build context。
```

## Step 5：新增 railway.json

新增檔案：

```text
railway.json
```

內容重點：

```json
{
  "build": {
    "builder": "DOCKERFILE",
    "dockerfilePath": "Dockerfile"
  },
  "deploy": {
    "healthcheckPath": "/api/health",
    "healthcheckTimeout": 300,
    "restartPolicyType": "ON_FAILURE",
    "restartPolicyMaxRetries": 3
  }
}
```

為什麼：

```text
Railway 支援 config as code。
把 build/deploy 設定放進 repo，學生部署時比較不容易漏設定。
```

`healthcheckPath` 的意義：

```text
Railway 部署後會打 /api/health。
如果 healthcheck 回應成功，代表服務啟動成功。
```

這也是為什麼 L1 做 `/api/health` 是正確的。

## Step 6：新增 RailwayDeploymentConfigTest

新增檔案：

```text
src/test/java/com/example/financialnl2sql/deployment/RailwayDeploymentConfigTest.java
```

測試檢查：

```text
application.properties 有 server.port=${PORT:8080}
application.properties 預設關閉 H2 console
Dockerfile 有 Maven build stage
Dockerfile 有 JRE runtime stage
railway.json 有 Dockerfile builder
railway.json 有 /api/health healthcheck
```

為什麼要測設定檔：

```text
部署常常不是 business logic 壞，而是 config 被改壞。
這個測試可以提早抓到「本機能跑，但 Railway 起不來」的常見問題。
```

## Step 7：更新 UI checkpoint label

修改檔案：

```text
src/main/resources/static/index.html
```

顯示：

```text
Checkpoint L14 Railway deployment with H2
```

為什麼：

```text
學生部署到 Railway 後，打開 public URL 可以直接確認自己部署的是 L14，不是舊的 L13。
```

## 本機驗證

進入 L14：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L14-railway-deployment-h2'
```

跑測試：

```powershell
.\mvnw.cmd test
```

預期：

```text
BUILD SUCCESS
```

本機啟動：

```powershell
.\mvnw.cmd spring-boot:run
```

打開：

```text
http://localhost:8080/
```

如果 8080 被佔用：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18083"
```

打開：

```text
http://localhost:18083/
```

## 模擬 Railway PORT

本機可以模擬 Railway 的 `PORT`：

```powershell
$env:PORT="18084"
.\mvnw.cmd spring-boot:run
```

打開：

```text
http://localhost:18084/
```

停止後清掉環境變數：

```powershell
Remove-Item Env:PORT
```

這一步可以教學生：

```text
Railway 不是一定用 8080。
Spring Boot 必須尊重 PORT。
```

## Railway 部署方式 A：GitHub Deploy

這是最適合學生的方式。

### 1. Push 到 GitHub

把 L14 checkpoint 放到 GitHub repo。

如果整個 checkpoints repo 都 push 上去，Railway 的 root directory 要設：

```text
financial-nl2sql-agent-lite-checkpoints/L14-railway-deployment-h2
```

### 2. Railway 建新專案

到：

```text
https://railway.com
```

選：

```text
New Project
Deploy from GitHub repo
```

選你的 repo。

### 3. 確認 build

Railway 會看到 `Dockerfile`。

L14 的 `railway.json` 指定：

```text
builder = DOCKERFILE
dockerfilePath = Dockerfile
```

### 4. 設定環境變數

Railway service variables 設：

```text
OPENAI_API_KEY=<your key>
OPENAI_MODEL=gpt-5.5
OPENAI_ENABLED=true
```

如果不想讓 demo 花 OpenAI quota：

```text
OPENAI_ENABLED=false
```

不要設定：

```text
H2_CONSOLE_ENABLED=true
```

除非你很清楚自己正在做教學暫時展示。

### 5. 產生 public URL

Railway 部署完後預設不一定公開。

到：

```text
Service -> Settings -> Networking -> Generate Domain
```

取得：

```text
https://your-service.up.railway.app
```

### 6. 驗證

Health:

```text
https://your-service.up.railway.app/api/health
```

UI:

```text
https://your-service.up.railway.app/
```

Query:

```text
show top revenue companies for the latest quarter
```

預期：

```text
SUCCESS
5 rows
Agent Trace 顯示 completed pipeline
```

## Railway 部署方式 B：CLI Deploy

如果你想在課堂上示範 CLI：

```powershell
npm install -g @railway/cli
railway login
railway init
railway up
```

部署後仍要去 Railway UI：

```text
Networking -> Generate Domain
```

CLI 適合老師示範，不一定適合每位學生第一次操作。

## 常見錯誤

### 1. Application failed to respond

最常見原因：

```text
Spring Boot 沒有 listen Railway 指定的 PORT。
```

確認：

```properties
server.port=${PORT:8080}
```

### 2. Healthcheck failed

檢查：

```text
railway.json healthcheckPath = /api/health
```

再確認本機：

```text
http://localhost:8080/api/health
```

### 3. OpenAI 沒有生效

檢查 Railway variables：

```text
OPENAI_API_KEY
OPENAI_MODEL
OPENAI_ENABLED
```

再打：

```text
/api/ai/status
```

不要把 key 寫進 repo。

### 4. Query history 消失

這是 L14 預期行為。

原因：

```text
H2 是 in-memory database。
Railway service 重啟後資料庫重新 seed。
```

正確說法：

```text
L14 是 stateless public demo deployment。
L15/L16 可以加入 PostgreSQL persistence。
```

### 5. H2 console 打不開

這也是 L14 預期行為。

原因：

```text
公開部署預設關閉 H2 console。
```

本機要開：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.h2.console.enabled=true"
```

## 課堂教學順序建議

### 第 1 段：先講 local vs cloud

你可以問學生：

```text
localhost 可以給面試官看嗎？
如果面試官要自己點 demo，你要給他什麼？
```

答案：

```text
public URL
```

### 第 2 段：講 PORT

畫：

```text
Local machine -> app chooses 8080
Railway -> platform provides PORT -> app must listen on PORT
```

### 第 3 段：講 secret

說：

```text
OpenAI key 不能放 GitHub。
在本機用 .env.local。
在 Railway 用 service variables。
```

### 第 4 段：講 Dockerfile

說：

```text
Dockerfile 是部署說明書。
它告訴 Railway 怎麼 build、怎麼 run。
```

### 第 5 段：講 healthcheck

說：

```text
/api/health 不只是早期練習。
部署平台會用 healthcheck 判斷服務是否成功啟動。
```

### 第 6 段：部署並驗證

部署後一定要測：

```text
/api/health
/
/api/ask
/api/evals/run
```

## Teaching Agent 模擬檢查

如果一位不懂這個專案的助教照文件教：

```text
1. 先開 README，知道 L14 是 Railway deployment。
2. 打開 application.properties，看到 server.port=${PORT:8080}。
3. 打開 Dockerfile，看到 build stage 和 runtime stage。
4. 打開 railway.json，看到 healthcheckPath。
5. 本機跑 test，確認設定沒壞。
6. Push 到 GitHub。
7. Railway deploy from GitHub repo。
8. 設 OPENAI_API_KEY。
9. Generate Domain。
10. 打 public URL 測 health、UI、query。
```

可能會卡住：

```text
學生可能不知道 root directory 要設到 L14 資料夾。
如果整個 repo 裡有很多 checkpoint，Railway 要指向 L14 folder。
```

補充說法：

```text
Railway 要知道哪個資料夾有 Dockerfile。
如果 Dockerfile 不在 repo root，就要設定 service root directory。
```

## Bar Raiser Review

通過。

理由：

```text
1. L14 沒有把教學範圍擴大到 PostgreSQL。
2. PORT 設定符合 cloud deployment practice。
3. H2 console 預設關閉，避免公開 demo 暴露 DB console。
4. Dockerfile 讓 build/runtime 可重現。
5. railway.json 把 healthcheck 寫進 repo。
6. DeploymentConfigTest 鎖住關鍵設定。
7. README 清楚標註 H2 deployment 的限制。
```

保留風險：

```text
1. Query history 不持久化。
2. H2 不適合 production DB。
3. Railway plan、billing、domain 設定可能會隨帳號狀態不同。
4. OpenAI key quota 或 model availability 會影響 live AI path。
```

面試回答建議：

```text
For the teaching deployment, I used Railway with Docker and H2 to provide a stateless public demo quickly. The app reads PORT from the platform, keeps secrets in environment variables, and exposes /api/health for deployment health checks. For production persistence, the next step would be replacing H2 with managed PostgreSQL.
```

## L14 完成標準

```text
application.properties 使用 server.port=${PORT:8080}
H2 console 預設關閉
Dockerfile 存在且可 build Spring Boot jar
.dockerignore 排除 target、logs、env files
railway.json 指向 Dockerfile 且 healthcheckPath=/api/health
UI 顯示 Checkpoint L14 Railway deployment with H2
測試通過
文件包含 Railway GitHub deploy 和 CLI deploy 步驟
```

## 參考文件

```text
Railway Spring Boot guide:
https://docs.railway.com/guides/spring-boot

Railway config as code:
https://docs.railway.com/config-as-code/reference

Railway variables reference:
https://docs.railway.com/variables/reference
```
