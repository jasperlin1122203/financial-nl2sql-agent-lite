# Checkpoint L8：Single-file Presentation UI

## 這一步在做什麼

L8 要把 L1 到 L7 的後端能力整合成一個可以 demo 的網頁。

到 L7 為止，系統已經有：

```text
Spring Boot API
H2 financial database
Data Catalog
Rule-based NL2SQL
OpenAI SQL generator
SQL Validator
Query History / Observability
```

但是如果只用 Postman demo，學生和面試官看到的是很多 JSON。

L8 補上一個單檔 UI：

```text
src/main/resources/static/index.html
```

Spring Boot 啟動後，直接打開：

```text
http://localhost:8080/
```

就可以看到一個可操作的資料分析介面。

## L8 的產品目標

L8 不是要教 React。

L8 的目標是：

```text
讓學生能用瀏覽器操作專案。
讓老師能現場 demo AI NL2SQL flow。
讓面試官能快速看懂這個 project 的價值。
讓前面做的 Data Catalog、SQL、result、history 都出現在同一個畫面。
```

這一步保留主線：

```text
AI data agent backend 才是專案核心。
UI 是 presentation layer。
```

## Bar Raiser Pre-Review

L8 選擇 single-file HTML 是合理的。

原因：

```text
1. 這個 Lite 版是教學專案，不是前端 bootcamp。
2. 使用 React 會多出 npm、Vite、proxy、build、CORS 等新問題。
3. 學生目前最需要理解的是 backend AI workflow，不是前端狀態管理。
4. 單檔 HTML 直接由 Spring Boot serve，可以避免 Cannot GET /。
5. 沒有 CDN dependency，教室網路不好也能跑。
```

這一步不應該做：

```text
不要引入 React。
不要引入 Tailwind CDN。
不要引入 Chart.js CDN。
不要做登入。
不要做 dashboard framework。
不要做複雜前端 routing。
```

這一步應該做：

```text
Data Catalog 可視化。
自然語言 query input。
顯示 generated SQL。
顯示 result table。
用簡單 CSS 畫 bar view。
顯示 query history list。
顯示 run detail。
```

## L8 完成後的系統架構

```mermaid
flowchart TD
    A["Browser: http://localhost:8080/"] --> B["Spring Boot static index.html"]
    B --> C["fetch /api/health"]
    B --> D["fetch /api/ai/status"]
    B --> E["fetch /api/schema"]
    B --> F["POST /api/ask"]
    B --> G["GET /api/query-history"]
    B --> H["GET /api/query-history/{id}"]
    F --> I["Nl2SqlService"]
    I --> J["SqlGenerator"]
    I --> K["SqlValidator"]
    I --> L["QueryExecutionService"]
    I --> M["QueryHistoryService"]
    M --> N["query_history"]
```

注意這裡沒有新的 backend business logic。

L8 只是把既有 API 用瀏覽器串起來。

所以有些既有 API 的 JSON response 仍然會看到：

```text
checkpoint = L7
```

這是正常的。

原因：

```text
L7 引入 /api/ask 的 historyId 與 query history contract。
L8 沒有改這些後端 contract。
L8 新增的是 browser presentation layer。
```

## 為什麼放在 src/main/resources/static

Spring Boot 預設會把這些路徑當成 static resources：

```text
classpath:/static/
classpath:/public/
classpath:/resources/
classpath:/META-INF/resources/
```

所以只要放：

```text
src/main/resources/static/index.html
```

Spring Boot 啟動後就會自動把它當 welcome page。

也就是：

```text
GET /
```

會回傳：

```text
index.html
```

這解決你之前遇過的問題：

```text
Cannot GET /
```

在 L8，`/` 有真實頁面。

## 為什麼不另外開 frontend server

如果用 React + Vite，通常會變成：

```text
Browser -> Vite dev server on 5173 -> proxy -> Spring Boot on 8080
```

這會多出：

```text
npm install
node version
vite proxy
CORS
frontend build
兩個 terminal
```

但 Lite 版的教學目標是 10 小時內讓學生做出 AI data agent。

所以 L8 使用：

```text
Browser -> Spring Boot on 8080 -> same-origin API
```

好處：

```text
不用 CORS。
不用 proxy。
不用 npm。
不用第二個 server。
學生只要跑 Spring Boot。
```

## L8 新增或修改的檔案

### 1. index.html

檔案：

```text
src/main/resources/static/index.html
```

這是 L8 的主要新增檔案。

它包含：

```text
HTML
CSS
JavaScript
```

都在同一個檔案裡。

為什麼可以接受？

```text
這是教學 checkpoint。
L8 的重點是讓學生理解 UI 如何呼叫 backend API。
把 HTML、CSS、JS 放在同一個檔案，學生不用跳很多檔案。
```

如果未來要做正式產品，可以再拆成：

```text
templates
static/css
static/js
React frontend
```

但 L8 不做這件事。

### 2. StaticUiIntegrationTest.java

檔案：

```text
src/test/java/com/example/financialnl2sql/controller/StaticUiIntegrationTest.java
```

這個測試確認：

```text
GET /
```

會回傳：

```text
text/html
Financial NL2SQL Agent Lite
Checkpoint L8 single-file UI
Data Catalog
Run Query
/api/query-history
```

為什麼要測這個？

```text
因為 UI 最常見的 demo 失敗是首頁打不開。
如果沒有這個測試，可能 API 全部正常，但 browser 打 / 仍然出現 404。
```

### 3. README.md

檔案：

```text
README.md
```

更新內容：

```text
目前 checkpoint 改成 L8。
新增 browser 開啟方式。
新增 UI 操作流程。
新增 L8 教學文件連結。
```

### 4. CHECKPOINTS.md

檔案：

```text
CHECKPOINTS.md
```

更新內容：

```text
L8 status 改成 implemented。
新增 L8 implemented scope。
新增 L8 teaching goal。
把下一步 L9 留給 mini eval set 或 RAG。
```

### 5. TEACHING_LOG_ZH.md

檔案：

```text
docs/TEACHING_LOG_ZH.md
```

更新內容：

```text
記錄 L8 做了什麼。
記錄測試結果。
記錄教學提醒。
記錄 bar raiser review。
```

## UI 畫面分成哪幾塊

### 1. Topbar

顯示：

```text
Financial NL2SQL Agent Lite
Checkpoint L8 single-file UI
Backend status
AI configured 或 fallback
Model
```

它會呼叫：

```text
GET /api/health
GET /api/ai/status
```

教學重點：

```text
UI 一載入，就先確認 backend 是否活著。
OpenAI key 不會顯示在 UI。
UI 只顯示安全 metadata。
```

### 2. Data Catalog

左側區塊。

它會呼叫：

```text
GET /api/schema
```

顯示：

```text
table name
table description
column name
column type
column description
```

教學重點：

```text
使用者要知道資料庫有什麼，才知道可以問什麼。
Data Catalog 也是 L6 OpenAI prompt 的 schema context 來源。
```

這個 UI 不顯示 `query_history`。

原因：

```text
query_history 是系統內部 observability table。
它不是金融 business data。
```

### 3. Run Query

中間主要區塊。

使用者輸入自然語言問題。

按 Run 後呼叫：

```text
POST /api/ask
```

request body：

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

response 會包含：

```text
status
checkpoint
historyId
question
intent
sql
rowCount
data
message
generatorSource
```

教學重點：

```text
UI 不產生 SQL。
UI 只是把問題傳給 backend。
SQL generator、validator、query execution 都在 backend。
```

### 4. Generated SQL

顯示 `/api/ask` 回傳的 SQL。

如果問題不支援，可能沒有 SQL。

這時會顯示 message。

教學重點：

```text
NL2SQL 專案一定要讓使用者看到 SQL。
這樣才能 debug，也能讓面試官看懂系統不是普通 chatbot。
```

### 5. Result Table

顯示查詢結果。

它根據 response 的 `data` 動態產生 table。

為什麼可以動態？

```text
不同 SQL 會回傳不同欄位。
JdbcTemplate.queryForList 也是回傳 List<Map<String, Object>>。
前端只要拿第一列的 keys 當 columns。
```

教學重點：

```text
NL2SQL 的 result shape 不固定。
所以前端不能寫死欄位。
```

### 6. Quick Bar View

這不是完整 chart library。

它用 CSS 畫簡單 bar。

邏輯是：

```text
拿第一個欄位當 label。
找第一個 numeric 欄位當 value。
最多顯示前 8 筆。
```

為什麼不用 Chart.js？

```text
Chart.js 需要 CDN 或 npm。
L8 不想引入額外 dependency。
CSS bar 已經足夠展示資料視覺化概念。
```

教學重點：

```text
資料可視化不一定一開始就要上大型 library。
先讓學生理解資料如何從 API 變成畫面。
```

### 7. Query History

右側區塊。

它會呼叫：

```text
GET /api/query-history?limit=10
```

顯示最近 query：

```text
question
status
generatorSource
history id
```

教學重點：

```text
AI data agent 的每一次執行都應該可追蹤。
```

### 8. Run Detail

點擊 history item 或跑完 query 後，UI 會呼叫：

```text
GET /api/query-history/{historyId}
```

顯示：

```text
ID
Status
Question
Generator
Intent
Safe
Validation
Rows
Error
Created At
```

教學重點：

```text
historyId 把一次 query response 和 debug detail 串起來。
```

## 前端 JavaScript 做了什麼

### 1. DOMContentLoaded

頁面載入後執行：

```javascript
await Promise.allSettled([
    loadStatus(),
    loadCatalog(),
    loadHistory()
]);
```

為什麼用 `Promise.allSettled`？

```text
status、catalog、history 是三個獨立 API。
其中一個失敗，不應該讓整個頁面壞掉。
例如 OpenAI status 失敗，catalog 還是應該能顯示。
```

### 2. loadStatus

呼叫：

```text
/api/health
/api/ai/status
```

顯示：

```text
API ok
AI configured 或 AI fallback
model
```

### 3. loadCatalog

呼叫：

```text
/api/schema
```

把 tables 和 columns render 到左側。

### 4. askQuestion

呼叫：

```text
POST /api/ask
```

成功後：

```text
更新 summary metrics。
顯示 SQL。
顯示 result table。
顯示 bar view。
刷新 query history。
用 historyId 載入 run detail。
```

### 5. loadHistory

呼叫：

```text
/api/query-history?limit=10
```

更新右側 history list。

### 6. loadHistoryDetail

呼叫：

```text
/api/query-history/{id}
```

更新右側 run detail。

### 7. escapeHtml

所有動態文字都會經過：

```javascript
escapeHtml(value)
```

為什麼要做？

```text
API 回來的資料不應該直接塞進 innerHTML。
即使是教學專案，也要讓學生知道基本 XSS 防護概念。
```

## 怎麼跑 L8

進入 L8 資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L8-single-file-ui'
```

先跑測試：

```powershell
.\mvnw.cmd test
```

預期：

```text
Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

啟動 Spring Boot：

```powershell
.\mvnw.cmd spring-boot:run
```

打開瀏覽器：

```text
http://localhost:8080/
```

如果 8080 被占用：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

改打：

```text
http://localhost:18080/
```

## 學生如何設定 OpenAI API Key

L8 沿用 L6 和 L7 的設定方式。

如果只是跑 UI fallback demo：

```text
不一定需要 OpenAI API key。
```

沒有 key 時，系統會使用：

```text
rule-based-fallback
```

如果要讓 OpenAI 真的產生 SQL：

```powershell
Copy-Item .env.example .env.local
notepad .env.local
```

填入：

```text
OPENAI_API_KEY=sk-proj-your-real-key
OPENAI_MODEL=gpt-5.5
OPENAI_ENABLED=true
```

重啟 Spring Boot。

然後打開：

```text
http://localhost:8080/
```

Topbar 應該顯示：

```text
AI configured
```

如果顯示：

```text
AI fallback
```

可能原因：

```text
.env.local 沒有放在 L8 folder 或父層。
OPENAI_API_KEY 拼錯。
Spring Boot 沒有重啟。
OPENAI_ENABLED=false。
```

注意：

```text
API key 不會出現在 UI。
API key 不會回傳給 browser。
OpenAI 呼叫只發生在 Spring Boot backend。
```

## Browser 手動驗證流程

### Step 1：打開首頁

```text
http://localhost:8080/
```

預期看到：

```text
Financial NL2SQL Agent Lite
Data Catalog
Run Query
Query History
Run Detail
```

### Step 2：確認 Data Catalog

左側應該看到：

```text
companies
daily_prices
quarterly_financials
valuation_metrics
macro_indicators
```

展開 table 後應該看到欄位。

### Step 3：跑第一個問題

輸入：

```text
show top revenue companies for the latest quarter
```

按：

```text
Run
```

預期：

```text
Status = SUCCESS
Rows = 5
Generated SQL 顯示 SELECT
Result Table 有資料
Quick Bar View 有 bar
Query History 出現一筆紀錄
Run Detail 顯示同一筆 history
```

### Step 4：測 fallback 或 OpenAI source

如果沒有設定 key：

```text
Generator = rule-based-fallback
```

如果設定 key 且 OpenAI 呼叫成功：

```text
Generator = openai
```

兩種都可以接受。

重點是：

```text
SQL 都必須通過 validator 才會執行。
```

### Step 5：點 Query History

點右側某筆 history。

預期 Run Detail 更新：

```text
ID
Status
Question
Generator
Intent
Safe
Validation
Rows
Error
Created At
```

### Step 6：測 unsupported 問題

輸入：

```text
predict which stock will double tomorrow
```

預期可能是：

```text
UNSUPPORTED
```

或如果 OpenAI 產生不符合規則的 SQL：

```text
REJECTED
```

教學重點：

```text
不是所有問題都應該回答。
AI data agent 應該能拒絕不適合的問題。
```

## 測試設計

L8 新增：

```text
StaticUiIntegrationTest
```

測試內容：

```text
GET / 回傳 2xx。
Content-Type 包含 text/html。
HTML 包含 Financial NL2SQL Agent Lite。
HTML 包含 Checkpoint L8 single-file UI。
HTML 包含 /api/query-history。
HTML 包含 Data Catalog。
HTML 包含 Run Query。
```

為什麼這樣測？

```text
這可以防止 demo 時首頁 404。
也可以確認 index.html 有被 Spring Boot package 進 classpath。
```

L8 完整測試結果：

```text
Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## 常見錯誤

### 錯誤 1：Cannot GET /

可能原因：

```text
不是跑 L8 folder。
index.html 沒有放在 src/main/resources/static。
Spring Boot 沒有重啟。
打到其他 server。
```

處理：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L8-single-file-ui'
.\mvnw.cmd spring-boot:run
```

然後打：

```text
http://localhost:8080/
```

### 錯誤 2：Data Catalog 顯示 Unable to load catalog

可能原因：

```text
Spring Boot backend 沒有正常啟動。
/api/schema 回傳錯誤。
瀏覽器打到錯的 port。
```

處理：

先打：

```text
http://localhost:8080/api/schema
```

如果這個 API 不通，先修 backend。

### 錯誤 3：Run 後顯示 request failed

可能原因：

```text
/api/ask 出錯。
OpenAI key 設定錯。
資料庫初始化失敗。
```

處理：

先用 Postman 測：

```text
POST http://localhost:8080/api/ask
```

Body：

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

如果 Postman 也失敗，問題在 backend，不在 UI。

### 錯誤 4：AI 一直顯示 fallback

可能原因：

```text
沒有 OPENAI_API_KEY。
OPENAI_ENABLED=false。
OpenAI API 呼叫失敗。
```

處理：

打：

```text
http://localhost:8080/api/ai/status
```

確認：

```text
openAiConfigured
keySource
model
```

### 錯誤 5：Quick Bar View 沒有顯示 bar

可能原因：

```text
查詢結果沒有 numeric column。
第一批 rows 沒有可轉成數字的欄位。
```

這不是 backend 錯。

CSS bar 只是簡單展示。

## 老師教學順序建議

### Step 1：先回顧 L7

問學生：

```text
L7 的 query_history 解決什麼問題？
為什麼 /api/ask 要回傳 historyId？
```

### Step 2：說明 L8 的定位

告訴學生：

```text
L8 不新增 AI 能力。
L8 是 presentation layer。
它讓我們不用只靠 Postman demo。
```

### Step 3：打開 index.html

先不要講全部 CSS。

先看 HTML 結構：

```text
Topbar
Data Catalog
Run Query
Generated SQL
Result Table
Quick Bar View
Query History
Run Detail
```

### Step 4：講 fetch API

重點講這幾個 function：

```text
loadStatus()
loadCatalog()
askQuestion()
loadHistory()
loadHistoryDetail()
```

讓學生畫出：

```text
UI function -> backend endpoint
```

### Step 5：跑起來操作

先跑：

```powershell
.\mvnw.cmd spring-boot:run
```

再打開：

```text
http://localhost:8080/
```

Demo：

```text
看 Data Catalog。
跑 query。
看 generated SQL。
看 result table。
看 history。
點 run detail。
```

### Step 6：回到測試

最後才看：

```text
StaticUiIntegrationTest
```

問學生：

```text
為什麼連靜態首頁也要測？
```

答案：

```text
因為 demo failure 也是 product failure。
```

## Bar Raiser Review

L8 通過。

優點：

```text
1. 沒有引入 React 或 npm，符合 Lite 版教學目標。
2. UI 使用 same-origin fetch，不需要 CORS 或 proxy。
3. Data Catalog、query、SQL、result、history detail 都在同一個 demo flow。
4. 沒有把 API key 放到 browser。
5. 沒有使用 CDN，降低課堂環境風險。
6. 用 StaticUiIntegrationTest 防止首頁 404。
7. UI 明確展示這不是普通 chatbot，而是 governed NL2SQL data agent。
```

風險：

```text
1. 單檔 HTML 變長，不適合長期維護。
2. 沒有前端 unit tests。
3. CSS bar 不是完整 chart library。
4. UI 沒有 auth，也沒有 tenant isolation。
```

這些風險在 L8 是可以接受的。

原因：

```text
Lite 版重點是 10 小時內可教、可跑、可 demo。
L8 是 presentation checkpoint，不是正式前端架構。
```

下一步建議：

```text
L9: Mini Eval Set
```

原因：

```text
L8 已經能 demo。
下一步應該回到 AI quality，加入固定測試問題集，衡量 NL2SQL 是否產生正確、安全、可執行的 SQL。
```
