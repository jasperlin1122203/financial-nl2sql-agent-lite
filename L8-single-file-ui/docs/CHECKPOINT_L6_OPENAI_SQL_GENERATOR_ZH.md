# Checkpoint L6：OpenAI SQL Generator

## 教學導覽

L6 是這個 Lite 專案第一次真正接 OpenAI。

但是 L6 的重點不是「把問題丟給 AI 就結束」。

正確架構是：

```text
使用者問題
-> AskController
-> Nl2SqlService
-> HybridSqlGenerator
-> OpenAiSqlGenerator
-> SqlValidator
-> QueryExecutionService
-> H2 database
-> AskResponse
```

OpenAI 在這裡只做一件事：

```text
根據 Data Catalog 和使用者問題，提出一段 SQL proposal。
```

它不負責：

```text
安全驗證
SQL 執行
資料庫權限
錯誤邊界
```

這些仍然由後端 deterministic code 負責。

## 官方 API 參考

L6 使用 OpenAI Responses API。

官方文件重點：

```text
POST https://api.openai.com/v1/responses
Authorization: Bearer $OPENAI_API_KEY
request body 包含 model、instructions、input
response 可以取得文字輸出 output_text
```

參考：

```text
https://developers.openai.com/api/docs/guides/text
https://developers.openai.com/api/reference/resources/responses/methods/create
```

L6 沒有使用 OpenAI Java SDK，而是用 Java 17 內建 `HttpClient`。

原因：

```text
學生可以直接看懂 HTTP request。
不用增加 SDK 版本與 dependency 教學負擔。
這一步重點是 AI integration flow，不是 SDK 使用。
```

## 從上一版新增/修改了哪些檔案

L6 是從 L5 複製出來的獨立 checkpoint：

```text
financial-nl2sql-agent-lite-checkpoints/L6-openai-sql-generator
```

新增檔案：

```text
.env.example
src/main/java/com/example/financialnl2sql/controller/AiStatusController.java
src/main/java/com/example/financialnl2sql/model/AiStatusResponse.java
src/main/java/com/example/financialnl2sql/service/LocalEnvFileLoader.java
src/main/java/com/example/financialnl2sql/service/OpenAiSettings.java
src/main/java/com/example/financialnl2sql/service/ResponsesClient.java
src/main/java/com/example/financialnl2sql/service/OpenAiResponsesClient.java
src/main/java/com/example/financialnl2sql/service/OpenAiSqlResponseParser.java
src/main/java/com/example/financialnl2sql/service/OpenAiSqlGenerator.java
src/main/java/com/example/financialnl2sql/service/HybridSqlGenerator.java
src/test/java/com/example/financialnl2sql/controller/AiStatusControllerIntegrationTest.java
src/test/java/com/example/financialnl2sql/service/OpenAiSqlResponseParserTest.java
docs/CHECKPOINT_L6_OPENAI_SQL_GENERATOR_ZH.md
```

修改檔案：

```text
src/main/resources/application.properties
src/main/java/com/example/financialnl2sql/model/GeneratedSql.java
src/main/java/com/example/financialnl2sql/model/AskResponse.java
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
src/main/java/com/example/financialnl2sql/controller/SqlValidationController.java
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
src/test/java/com/example/financialnl2sql/controller/SqlValidationControllerIntegrationTest.java
README.md
CHECKPOINTS.md
docs/TEACHING_LOG_ZH.md
```

## 每個新增檔案負責什麼

### .env.example

用途：

```text
給學生複製成 .env.local。
```

內容：

```text
OPENAI_API_KEY=sk-proj-your-key-here
OPENAI_MODEL=gpt-5.5
OPENAI_ENABLED=true
```

教學重點：

```text
.env.example 可以 commit。
.env.local 不可以 commit。
真正的 API key 只能放在 .env.local 或系統環境變數。
```

### LocalEnvFileLoader.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/LocalEnvFileLoader.java
```

用途：

```text
從目前執行資料夾開始往上找 .env.local。
讀取 OPENAI_API_KEY、OPENAI_MODEL、OPENAI_ENABLED。
```

為什麼需要它：

```text
Spring Boot 預設不會自動讀 .env.local。
如果只叫學生設定系統環境變數，Windows 教學很容易卡住。
L6 讓學生可以用 .env.local，比較容易上手。
```

安全原則：

```text
它只讀 key。
不印出 key。
不把 key 回傳給 API。
```

### OpenAiSettings.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/OpenAiSettings.java
```

用途：

```text
集中管理 OpenAI 設定。
```

讀取順序：

```text
1. Spring test/application property
2. 系統環境變數
3. .env.local
4. application.properties 的預設值
```

支援的設定：

```text
OPENAI_API_KEY
OPENAI_MODEL
OPENAI_ENABLED
OPENAI_BASE_URL
```

為什麼集中管理：

```text
其他 service 不需要知道 key 從哪裡來。
測試也可以用 property 關閉 OpenAI，避免真的打 API。
```

### AiStatusController.java

位置：

```text
src/main/java/com/example/financialnl2sql/controller/AiStatusController.java
```

API：

```text
GET /api/ai/status
```

用途：

```text
讓學生確認後端有沒有讀到 OpenAI 設定。
```

範例 response：

```json
{
  "checkpoint": "L6",
  "openAiEnabled": true,
  "openAiConfigured": true,
  "keySource": ".env.local",
  "model": "gpt-5.5",
  "fallbackBehavior": "OpenAI unavailable -> rule-based fallback"
}
```

安全提醒：

```text
這個 API 不會回傳 API key。
只會回 true/false 和 keySource。
```

### ResponsesClient.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/ResponsesClient.java
```

用途：

```text
定義最小文字模型呼叫介面。
```

為什麼需要 interface：

```text
正式環境用 OpenAiResponsesClient。
測試可以用 fake client。
避免 unit test 真的打 OpenAI API。
```

### OpenAiResponsesClient.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/OpenAiResponsesClient.java
```

用途：

```text
用 Java 17 HttpClient 呼叫 OpenAI Responses API。
```

它做的事：

```text
組 JSON request body。
加 Authorization header。
POST /v1/responses。
解析 response text。
```

它不做的事：

```text
不產生 prompt。
不解析 SQL JSON。
不驗證 SQL。
不執行 SQL。
```

這樣拆分的理由：

```text
HTTP client 只管 HTTP。
SQL generator 只管 prompt 和 SQL proposal。
SqlValidator 只管安全。
QueryExecutionService 只管查 DB。
```

### OpenAiSqlResponseParser.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/OpenAiSqlResponseParser.java
```

用途：

```text
把 OpenAI 回傳文字解析成 GeneratedSql。
```

模型被要求回傳 JSON：

```json
{
  "supported": true,
  "intent": "top_revenue_companies",
  "sql": "SELECT ...",
  "message": "..."
}
```

為什麼要有 parser：

```text
模型輸出是文字。
後端需要把文字轉成結構化物件。
如果模型回傳格式錯誤，不能直接執行。
```

錯誤處理：

```text
如果不是 JSON，回 UNSUPPORTED。
如果 supported=true 但沒有 sql，回 UNSUPPORTED。
如果 supported=false，回 UNSUPPORTED。
```

### OpenAiSqlGenerator.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/OpenAiSqlGenerator.java
```

用途：

```text
把 schema catalog 和使用者問題送給 OpenAI，取得 SQL proposal。
```

它會把 Data Catalog 放進 instructions：

```text
allowed tables
column names
column descriptions
SQL safety rules
JSON output format
```

為什麼要放 Data Catalog：

```text
LLM 不知道你的資料庫有哪些 table 和 column。
如果不提供 schema，它會猜欄位名稱，產生 hallucinated SQL。
```

### HybridSqlGenerator.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/HybridSqlGenerator.java
```

用途：

```text
決定要用 OpenAI 還是 rule-based fallback。
```

規則：

```text
OpenAI enabled 且有 key -> 嘗試 OpenAI。
OpenAI disabled -> rule-based fallback。
沒有 OPENAI_API_KEY -> rule-based fallback。
OpenAI API 呼叫失敗 -> rule-based fallback。
```

為什麼需要 fallback：

```text
課堂上學生可能還沒設 key。
網路可能暫時失敗。
API quota 可能不足。
有 fallback，demo 不會整個中斷。
```

但要強調：

```text
fallback 是可用性設計，不是安全設計。
安全仍靠 SqlValidator。
```

## 本步修改了哪些既有檔案

### Nl2SqlService.java

L5：

```text
RuleBasedSqlGenerator -> SqlValidator -> QueryExecutionService
```

L6：

```text
HybridSqlGenerator -> SqlValidator -> QueryExecutionService
```

重點：

```text
不管 SQL 來自 OpenAI 或 fallback，都要先過 SqlValidator。
```

### GeneratedSql.java

新增欄位：

```text
source
```

可能值：

```text
openai
rule-based
rule-based-fallback
```

為什麼需要：

```text
學生和老師可以從 response 看出 SQL 是哪個 generator 產生的。
```

### AskResponse.java

新增欄位：

```text
generatorSource
```

範例：

```json
{
  "status": "SUCCESS",
  "checkpoint": "L6",
  "generatorSource": "openai"
}
```

如果沒有 key 或 OpenAI 停用：

```json
{
  "status": "SUCCESS",
  "checkpoint": "L6",
  "generatorSource": "rule-based-fallback"
}
```

### RuleBasedSqlGenerator.java

在 L6 中仍然保留。

用途：

```text
OpenAI 不可用時 fallback。
也方便對照 L4/L5 的 deterministic behavior。
```

## 學生如何設定 OpenAI API Key

### 方法 A：使用 .env.local，建議課堂使用

進入 L6 資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L6-openai-sql-generator'
```

複製 `.env.example` 成 `.env.local`：

```powershell
Copy-Item .env.example .env.local
```

打開 `.env.local`，填入自己的 key：

```text
OPENAI_API_KEY=sk-proj-your-real-key
OPENAI_MODEL=gpt-5.5
OPENAI_ENABLED=true
```

注意：

```text
.env.local 已經在 .gitignore 裡。
不要 commit .env.local。
不要把 key 貼到 Discord、GitHub、投影片、截圖。
```

### 方法 B：PowerShell 臨時環境變數

只在目前 PowerShell 視窗有效：

```powershell
$env:OPENAI_API_KEY="sk-proj-your-real-key"
$env:OPENAI_MODEL="gpt-5.5"
```

然後啟動：

```powershell
.\mvnw.cmd spring-boot:run
```

關掉 PowerShell 後設定會消失。

### 如何確認 key 有沒有被讀到

啟動 server 後打開：

```text
GET http://localhost:8080/api/ai/status
```

如果成功讀到 key：

```json
{
  "openAiConfigured": true,
  "keySource": ".env.local"
}
```

如果沒讀到 key：

```json
{
  "openAiConfigured": false,
  "keySource": "not-configured"
}
```

## 本步 Request Flow

```mermaid
flowchart LR
    A["User question"] --> B["AskController"]
    B --> C["Nl2SqlService"]
    C --> D["HybridSqlGenerator"]
    D --> E{"OpenAI enabled and key exists?"}
    E -- "Yes" --> F["OpenAiSqlGenerator"]
    E -- "No" --> G["RuleBasedSqlGenerator fallback"]
    F --> H["Generated SQL proposal"]
    G --> H
    H --> I["SqlValidator"]
    I --> J{"Safe SQL?"}
    J -- "No" --> K["AskResponse: REJECTED"]
    J -- "Yes" --> L["QueryExecutionService"]
    L --> M["H2 Database"]
    M --> N["AskResponse: SUCCESS"]
```

## 如何執行測試

進入 L6 資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L6-openai-sql-generator'
```

執行測試：

```powershell
.\mvnw.cmd test
```

預期：

```text
Tests run: 22, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

重要說明：

```text
自動化測試不會呼叫 OpenAI API。
AskControllerIntegrationTest 會用 app.openai.enabled=false 強制走 fallback。
OpenAiSqlResponseParserTest 只測 parser，不打網路。
```

這是正確設計。

原因：

```text
CI/test 不應該依賴外部 API。
CI/test 不應該消耗學生或老師的 API 額度。
CI/test 應該可重現。
```

## 如何用 Postman 手動驗證

先啟動：

```powershell
.\mvnw.cmd spring-boot:run
```

### Step 1：確認 AI 設定

Postman：

```text
Method: GET
URL: http://localhost:8080/api/ai/status
```

看這幾個欄位：

```text
openAiEnabled
openAiConfigured
keySource
model
```

### Step 2：送自然語言問題

Postman：

```text
Method: POST
URL: http://localhost:8080/api/ask
Header: Content-Type: application/json; charset=utf-8
Body: raw JSON
```

Body：

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

如果 OpenAI 有成功：

```text
checkpoint = L6
status = SUCCESS
generatorSource = openai
sql 會是 OpenAI 產生的 SELECT
```

如果沒有 key 或 API 失敗：

```text
checkpoint = L6
generatorSource = rule-based-fallback
仍然可能 status = SUCCESS
```

### Step 3：確認 validator 仍然存在

Postman：

```text
Method: POST
URL: http://localhost:8080/api/sql/validate
Header: Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "sql": "SELECT * FROM companies; DROP TABLE companies"
}
```

預期：

```text
safe = false
```

這提醒學生：

```text
即使 L6 接了 OpenAI，L5 的 validator 仍然是核心安全邊界。
```

## 上課建議順序

### Step 1：先複習 L5

問學生：

```text
如果 AI 產生 SQL，我們能直接執行嗎？
```

答案：

```text
不能，必須先過 SqlValidator。
```

### Step 2：介紹 API key 只放 server

強調：

```text
OpenAI API key 不能放前端。
不能放 Postman response。
不能 commit。
```

### Step 3：用 /api/ai/status 確認設定

這一步先不要問資料。

先確認：

```text
後端是否讀到 key。
目前 model 是什麼。
OpenAI 是否 enabled。
```

### Step 4：看 HybridSqlGenerator

教學重點：

```text
AI integration 要有 fallback。
fallback 是可用性設計。
validator 是安全設計。
兩者不要混淆。
```

### Step 5：看 OpenAiSqlGenerator

重點：

```text
Data Catalog 要放進 prompt。
LLM 只能使用允許的 table/column。
LLM 必須回 JSON。
```

### Step 6：看 Nl2SqlService

讓學生找到這條線：

```text
GeneratedSql generatedSql = sqlGenerator.generate(question);
SqlValidationResult validationResult = sqlValidator.validate(generatedSql.sql());
```

這是 L6 最重要的工程設計。

### Step 7：跑測試

提醒：

```text
自動測試不打 OpenAI。
OpenAI live check 用 Postman 手動測。
```

## 常見錯誤

### 錯誤 1：/api/ai/status 顯示 openAiConfigured=false

可能原因：

```text
.env.local 不在 L6 資料夾或父層。
OPENAI_API_KEY 拼錯。
server 沒有重啟。
PowerShell 設定環境變數後，用另一個 terminal 啟動 server。
```

修正：

```text
確認 .env.local 內容。
重啟 Spring Boot。
再打 GET /api/ai/status。
```

### 錯誤 2：generatorSource 是 rule-based-fallback

可能原因：

```text
OpenAI disabled。
沒有 key。
API 呼叫失敗。
網路失敗。
quota 或 billing 問題。
```

這不一定是 bug。

教學說法：

```text
fallback 讓 demo 不中斷。
但如果要確認 AI 真的有用到，要看 generatorSource 是否為 openai。
```

### 錯誤 3：OpenAI 回傳 SQL 但被 REJECTED

這是正常且重要的。

意思是：

```text
AI 產生了 SQL。
但 deterministic validator 判斷不安全。
所以後端拒絕執行。
```

這正是 L5/L6 的價值。

### 錯誤 4：OpenAI 回傳格式不是 JSON

處理方式：

```text
OpenAiSqlResponseParser 會回 UNSUPPORTED。
不要執行不可解析的模型輸出。
```

## Bar Raiser Review

### 通過點

L6 的範圍合理。

它加入了真正的 AI integration，但沒有破壞前面建立好的安全架構：

```text
OpenAI 只產生 SQL proposal。
SqlValidator 仍然是安全閘門。
QueryExecutionService 只執行通過檢查的 SQL。
自動化測試不打外部 API。
fallback 保證教學 demo 可跑。
```

### 需要注意

L6 仍然不是 production-grade NL2SQL。

缺少的 production 能力包括：

```text
token/cost logging
request timeout dashboard
model output audit log
prompt versioning
structured output schema enforcement
query result row limit enforcement
read-only database user
rate limiting
```

但這些不應該塞進 L6。

L6 的教學目標是：

```text
讓學生第一次正確地把 OpenAI 接到後端資料系統裡。
```

### 下一步建議

L7 可以做 presentation UI。

但 UI 只應該是展示層：

```text
question input
AI/fallback source badge
generated SQL
validator result
table result
```

不要讓 UI 知道或接觸 OpenAI API key。
