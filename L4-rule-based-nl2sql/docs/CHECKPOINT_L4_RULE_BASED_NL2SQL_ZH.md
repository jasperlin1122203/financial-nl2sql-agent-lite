# Checkpoint L4：Rule-based NL2SQL Flow

## 教學導覽

L4 是這個 Lite 專案第一次出現「像 AI data agent」的核心流程：

```text
使用者用白話文問問題
-> Spring Boot API 收到問題
-> 後端判斷問題意圖
-> 後端產生一段 SQL
-> JdbcTemplate 執行 SQL
-> 回傳 SQL 與查詢結果
```

這一步還沒有接 OpenAI。這是刻意的。

原因是學生必須先看懂完整後端資料流：

```text
HTTP request -> Controller -> Service -> SQL generator -> Query execution -> JSON response
```

如果一開始就接 OpenAI，學生會同時面對太多不穩定因素：

```text
API key 錯誤
模型輸出不穩定
prompt 不好寫
SQL 不安全
資料庫查不到資料
HTTP request 格式錯
```

L4 先用 rule-based generator，也就是用後端固定規則產生 SQL。這樣每次結果都穩定，適合教學與 debug。

## 從上一版新增/修改了哪些檔案

L4 是從 L3 複製出來的獨立 checkpoint：

```text
financial-nl2sql-agent-lite-checkpoints/L4-rule-based-nl2sql
```

新增檔案：

```text
src/main/java/com/example/financialnl2sql/controller/AskController.java
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
src/main/java/com/example/financialnl2sql/service/QueryExecutionService.java
src/main/java/com/example/financialnl2sql/model/AskRequest.java
src/main/java/com/example/financialnl2sql/model/AskResponse.java
src/main/java/com/example/financialnl2sql/model/GeneratedSql.java
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
docs/CHECKPOINT_L4_RULE_BASED_NL2SQL_ZH.md
```

修改檔案：

```text
README.md
CHECKPOINTS.md
docs/TEACHING_LOG_ZH.md
```

## 每個新增檔案負責什麼

### AskController.java

位置：

```text
src/main/java/com/example/financialnl2sql/controller/AskController.java
```

用途：

```text
建立 POST /api/ask。
接收使用者的自然語言問題。
把問題交給 Nl2SqlService。
回傳 AskResponse。
```

為什麼需要 Controller：

```text
Controller 是 HTTP 世界的入口。
它負責處理 request body 和 response body。
它不應該直接寫 SQL，也不應該知道 SQL 怎麼產生。
```

如果沒有這個檔案會怎樣：

```text
前端或 curl 就沒有可以呼叫的 API。
使用者問題無法進入後端。
```

上課講法：

```text
Controller 像餐廳櫃台，負責接單。
真正做菜的是 service，不是櫃台。
```

核心程式：

```java
@PostMapping("/ask")
public AskResponse ask(@RequestBody AskRequest request) {
    return nl2SqlService.ask(request.question());
}
```

這段代表：

```text
1. 前端送 JSON：{"question":"找出最近一季 revenue 最高的公司"}
2. Spring Boot 把 JSON 轉成 AskRequest
3. Controller 取出 request.question()
4. 呼叫 Nl2SqlService
5. 回傳 AskResponse，Spring Boot 自動轉成 JSON
```

### Nl2SqlService.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
```

用途：

```text
串起整個 NL2SQL 流程。
```

L4 的流程：

```text
question
-> RuleBasedSqlGenerator.generate(question)
-> QueryExecutionService.execute(sql)
-> AskResponse
```

為什麼需要 Nl2SqlService：

```text
因為 Controller 不應該放 business logic。
因為 SQL generator 和 query executor 是兩個不同責任。
因為後續 L5/L6 可以在這裡插入 SQL Validator 或 OpenAI generator。
```

如果沒有這個檔案會怎樣：

```text
Controller 會變胖。
之後要加 validator、OpenAI、history、logging 時，所有邏輯會混在 HTTP layer 裡。
```

上課講法：

```text
Nl2SqlService 是流程管理者。
它不是負責產生 SQL 的人，也不是負責查 DB 的人。
它負責安排每一步照順序發生。
```

重要分支：

```text
如果問題不支援：
回傳 UNSUPPORTED，不執行任何 SQL。

如果問題支援：
執行 SQL，回傳 SUCCESS 和資料。
```

### RuleBasedSqlGenerator.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
```

用途：

```text
用簡單關鍵字判斷問題類型。
根據問題類型回傳固定 SQL。
```

支援的問題類型：

```text
營收 / revenue / 業績
本益比 / PE / P/E / 成長 / growth
產業 / sector / 平均本益比
總經 / macro / 利率 / CPI / 失業率 / treasury
```

Rule 順序很重要：

```text
更具體的 PE/growth rule 要放在一般 revenue rule 前面。
例如 find companies with low PE ratio and high revenue growth 同時包含 revenue 和 growth。
如果先檢查 revenue，會錯誤導到 top_revenue_companies。
```

為什麼 L4 先用 rule-based：

```text
每次輸出固定，容易測。
不用 API key。
不用 debug prompt。
學生可以先學會後端資料流。
老師可以穩定 demo。
```

這不是最終 AI，但它是 AI 前的骨架。

後續 L6 可以把這個元件換成 OpenAI generator：

```text
RuleBasedSqlGenerator
-> OpenAiSqlGenerator
```

其他 Controller 和 QueryExecutionService 不需要大改。

### QueryExecutionService.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/QueryExecutionService.java
```

用途：

```text
用 JdbcTemplate 執行 SQL。
把查詢結果轉成 List<Map<String, Object>>。
```

為什麼用 JdbcTemplate：

```text
NL2SQL 的查詢欄位不固定。
有些問題回傳 ticker/revenue。
有些問題回傳 sector/average_pe_ratio。
有些問題回傳 macro indicator。
JPA entity 不適合這種動態查詢結果。
JdbcTemplate.queryForList 很適合把任意 SELECT 結果轉成 JSON。
```

如果沒有這個 service 會怎樣：

```text
SQL 執行邏輯會散落在其他地方。
之後要加 logging、timing、exception handling、validator integration 會比較難。
```

教學提醒：

```text
L4 先直接執行 SQL，是因為 SQL 來自後端固定模板。
L5 一定要加入 SQL Validator，因為未來 AI 產生的 SQL 不能直接執行。
```

### AskRequest.java

位置：

```text
src/main/java/com/example/financialnl2sql/model/AskRequest.java
```

用途：

```text
描述 POST /api/ask 的 request body。
```

目前欄位：

```text
question
```

範例 JSON：

```json
{
  "question": "找出最近一季 revenue 最高的公司"
}
```

為什麼需要 request model：

```text
讓 API contract 清楚。
不要在 Controller 裡直接用 Map<String, String>。
後續要加 userId、sessionId、chartPreference 時，可以從這裡擴充。
```

### AskResponse.java

位置：

```text
src/main/java/com/example/financialnl2sql/model/AskResponse.java
```

用途：

```text
描述 POST /api/ask 的 response body。
```

目前欄位：

```text
status
checkpoint
question
intent
sql
rowCount
data
message
```

為什麼要回傳 SQL：

```text
這是教學與產品信任感的關鍵。
使用者可以看到系統不是亂回答，而是真的產生 SQL 查 DB。
老師也可以用 SQL 解釋系統如何工作。
```

為什麼要回傳 intent：

```text
讓學生看到問題先被分類。
這就是 agent 裡常見的 routing / planning 概念的簡化版。
```

為什麼要回傳 rowCount：

```text
前端可以快速顯示查到幾筆資料。
測試也可以確認查詢真的有結果。
```

### GeneratedSql.java

位置：

```text
src/main/java/com/example/financialnl2sql/model/GeneratedSql.java
```

用途：

```text
描述 SQL generator 的輸出。
```

目前欄位：

```text
supported
intent
sql
message
```

為什麼不用直接回傳 String sql：

```text
因為 generator 不只要產生 SQL。
它也要告訴主流程：
是否支援這個問題。
這個問題被分類成什麼 intent。
如果不支援，要給什麼原因。
```

這個設計會讓 L5/L6 更容易擴充。

### AskControllerIntegrationTest.java

位置：

```text
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
```

用途：

```text
驗證 POST /api/ask 的完整 API 路徑。
```

測試涵蓋：

```text
營收問題可以成功產生 SQL 並查出 5 筆資料。
本益比與成長問題可以成功產生 SQL 並查出資料。
不支援的問題會回傳 UNSUPPORTED，且不執行 SQL。
```

為什麼要做 integration test：

```text
L4 不只是測一個 function。
它要證明 Spring Boot、Controller、Service、H2、JdbcTemplate 全部串得起來。
```

## 本步新增了什麼功能

新增 API：

```text
POST /api/ask
```

Request：

```json
{
  "question": "找出最近一季 revenue 最高的公司"
}
```

Response 範例：

```json
{
  "status": "SUCCESS",
  "checkpoint": "L4",
  "question": "找出最近一季 revenue 最高的公司",
  "intent": "top_revenue_companies",
  "sql": "SELECT c.ticker, ...",
  "rowCount": 5,
  "data": [
    {
      "ticker": "COST",
      "company_name": "Costco Wholesale Corporation",
      "fiscal_year": 2025,
      "fiscal_quarter": 4,
      "revenue": 17230.0
    }
  ],
  "message": "查詢最近一季營收最高的前五家公司。"
}
```

不支援問題範例：

```json
{
  "status": "UNSUPPORTED",
  "checkpoint": "L4",
  "question": "請幫我預測明天哪支股票一定會漲停",
  "intent": "unsupported",
  "sql": null,
  "rowCount": 0,
  "data": [],
  "message": "目前 L4 只支援營收、本益比/成長、sector 平均本益比、總經指標這幾類問題。"
}
```

## 本步 Request Flow

```mermaid
flowchart LR
    A["User question"] --> B["AskController"]
    B --> C["Nl2SqlService"]
    C --> D["RuleBasedSqlGenerator"]
    D --> E{"Supported?"}
    E -- "No" --> F["AskResponse: UNSUPPORTED"]
    E -- "Yes" --> G["GeneratedSql"]
    G --> H["QueryExecutionService"]
    H --> I["H2 Database"]
    I --> J["Rows"]
    J --> K["AskResponse: SUCCESS"]
```

## 為什麼 L4 不直接接 OpenAI

如果 L4 就接 OpenAI，學生可能會以為「AI 專案就是呼叫 API」。

這個 checkpoint 想教的是更底層、也更面試導向的能力：

```text
API design
service separation
SQL execution boundary
dynamic query result handling
unsupported question handling
integration testing
```

OpenAI 是後續替換 SQL generator 的一個實作，不應該讓整個架構依賴 OpenAI。

好的設計是：

```text
Controller 不知道 SQL 怎麼來。
Nl2SqlService 只知道要呼叫 generator。
generator 現在可以是 rule-based。
generator 未來可以是 OpenAI。
QueryExecutionService 只負責執行已通過流程的 SQL。
```

## 如何執行測試

進入 L4 資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L4-rule-based-nl2sql'
```

執行測試：

```powershell
.\mvnw.cmd test
```

預期結果：

```text
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

這 7 個測試包含：

```text
L1 health controller test
L1 health endpoint integration test
L2 database summary integration test
L3 schema catalog integration test
L4 ask API integration tests x 4
```

## 如何手動驗證

啟動 server：

```powershell
.\mvnw.cmd spring-boot:run
```

如果 8080 被其他專案占用，改用 18080：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

### 建議主要用 Postman 驗證

L4 開始有 `POST /api/ask`，所以建議上課主要用 Postman。

原因：

```text
學生可以清楚看到 HTTP method。
學生可以清楚看到 request headers。
學生可以清楚看到 JSON body。
學生可以清楚看到 JSON response。
比較不容易被 Windows PowerShell 中文編碼問題干擾。
```

在 Postman 建立第一個 request：

```text
Method: GET
URL: http://localhost:8080/api/health
```

預期 response：

```json
{
  "status": "ok",
  "service": "financial-nl2sql-agent-lite-api",
  "checkpoint": "L1"
}
```

在 Postman 建立第二個 request：

```text
Method: GET
URL: http://localhost:8080/api/schema
```

預期 response：

```text
可以看到 companies、daily_prices、quarterly_financials、valuation_metrics、macro_indicators。
```

這一步要提醒學生：

```text
先看 schema，才知道可以問哪些資料問題。
這也是後續 LLM 產生 SQL 時需要的 context。
```

在 Postman 建立第三個 request：

```text
Method: POST
URL: http://localhost:8080/api/ask
```

Headers：

```text
Content-Type: application/json; charset=utf-8
```

Body 選擇：

```text
raw
JSON
```

Body 內容：

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

預期 response 重點：

```text
status = SUCCESS
checkpoint = L4
intent = top_revenue_companies
rowCount = 5
sql 不是空的
data 有 5 筆資料
```

再建立第四個 request，測試本益比與成長：

```text
Method: POST
URL: http://localhost:8080/api/ask
Header: Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "question": "find companies with low PE ratio and high revenue growth"
}
```

預期 response 重點：

```text
status = SUCCESS
intent = low_pe_high_growth
rowCount 大於 0
data 裡有 ticker、pe_ratio、revenue_growth_yoy
```

再建立第五個 request，測試不支援問題：

```text
Method: POST
URL: http://localhost:8080/api/ask
Header: Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "question": "predict which stock will definitely go up tomorrow"
}
```

預期 response 重點：

```text
status = UNSUPPORTED
intent = unsupported
sql = null
rowCount = 0
data = []
```

這一步的教學重點：

```text
好的 data agent 不應該什麼都硬答。
當問題超出目前能力範圍時，回傳 UNSUPPORTED 比亂產生 SQL 更安全。
```

### PowerShell 備用驗證

PowerShell 適合老師或工程師快速 debug，但不建議作為學生第一次學 API 的主要工具。

呼叫 L4 ask API：

```powershell
$body = @{ question = "找出最近一季 revenue 最高的公司" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期看到：

```text
status = SUCCESS
checkpoint = L4
intent = top_revenue_companies
rowCount = 5
sql 不是空的
data 有 5 筆資料
```

再測本益比與成長：

```powershell
$body = @{ question = "找出本益比低於 25 且成長率高的公司" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期看到：

```text
status = SUCCESS
intent = low_pe_high_growth
rowCount 大於 0
data 裡有 ticker、pe_ratio、revenue_growth_yoy
```

再測不支援問題：

```powershell
$body = @{ question = "請幫我預測明天哪支股票一定會漲停" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期看到：

```text
status = UNSUPPORTED
intent = unsupported
sql = null
rowCount = 0
data = []
```

## 上課建議順序

### Step 1：先複習 L3

先讓學生打開：

```text
GET /api/schema
```

問學生：

```text
如果你是 AI，你需要知道哪些 table 和 column 才能寫 SQL？
```

目的：

```text
讓學生理解 Data Catalog 是 NL2SQL 的基礎。
```

### Step 2：介紹 POST /api/ask 的 API contract

先不要看 SQL generator。

先看：

```text
AskRequest.java
AskResponse.java
AskController.java
```

教學重點：

```text
API 先定義清楚，後面實作才不會亂。
```

### Step 3：介紹 Nl2SqlService

畫出流程：

```text
ask(question)
-> generate SQL
-> if unsupported return early
-> execute SQL
-> return response
```

教學重點：

```text
Service 負責 orchestration，不負責每一個細節。
```

### Step 4：介紹 RuleBasedSqlGenerator

說明這不是最終 AI，而是可控替代品。

讓學生看一個 branch：

```text
if question contains revenue / 營收 / 業績
-> 回傳 top_revenue_companies SQL
```

教學重點：

```text
AI agent 的第一步通常不是直接神奇回答，而是先判斷 intent。
```

### Step 5：介紹 QueryExecutionService

說明為什麼不用 JPA：

```text
JPA 適合固定 entity。
NL2SQL 回傳欄位不固定。
JdbcTemplate.queryForList 適合任意 SELECT 結果。
```

### Step 6：跑測試

讓學生先跑：

```powershell
.\mvnw.cmd test
```

再打開：

```text
AskControllerIntegrationTest.java
```

逐行對照：

```text
測試送什麼問題。
預期 intent 是什麼。
預期 SQL 包含什麼。
預期資料有幾筆。
不支援問題是否真的不執行 SQL。
```

## 常見錯誤

### 錯誤 1：呼叫 GET /api/ask

症狀：

```text
405 Method Not Allowed
```

原因：

```text
/api/ask 是 POST，不是 GET。
因為使用者問題要放在 request body 裡。
```

修正：

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json" -Body $body
```

### 錯誤 2：忘記 Content-Type

症狀：

```text
415 Unsupported Media Type
```

原因：

```text
Spring Boot 不知道 body 是 JSON。
```

修正：

```powershell
-ContentType "application/json"
```

### 錯誤 3：8080 打到別的專案

症狀：

```text
health response 裡的 service name 不對。
```

正確 service name：

```text
financial-nl2sql-agent-lite-api
```

修正：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

然後改打：

```text
http://localhost:18080/api/health
```

### 錯誤 4：問題不在支援範圍內

症狀：

```text
status = UNSUPPORTED
sql = null
data = []
```

原因：

```text
L4 只支援幾類固定問題。
```

這不是 bug。

教學說法：

```text
這代表系統知道自己不會答。
比亂產生 SQL 更安全。
```

### 錯誤 5：PowerShell 顯示中文亂碼

症狀：

```text
question 是英文時正常。
message 裡的中文顯示成 æè©¢... 這種亂碼。
```

原因：

```text
Windows PowerShell 5.1 有時會依照 response header 的 charset 來解碼 JSON。
如果後端沒有明確宣告 UTF-8，PowerShell 可能用錯誤編碼顯示中文。
```

L4 的修正：

```text
controller 明確回傳 application/json;charset=UTF-8。
application.properties 也強制 servlet response 使用 UTF-8。
AskControllerIntegrationTest 會檢查 response Content-Type 包含 charset=UTF-8。
```

對應檔案：

```text
src/main/java/com/example/financialnl2sql/controller/AskController.java
src/main/java/com/example/financialnl2sql/controller/SchemaCatalogController.java
src/main/java/com/example/financialnl2sql/controller/DatabaseSummaryController.java
src/main/java/com/example/financialnl2sql/controller/HealthController.java
src/main/resources/application.properties
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
```

修正後要做的事：

```text
停止舊的 Spring Boot server。
重新執行 .\mvnw.cmd spring-boot:run。
再重新送 Invoke-RestMethod request。
```

## 這一步不要做什麼

L4 不要做：

```text
不要接 OpenAI。
不要做 SQL Validator。
不要做前端圖表。
不要做 query history。
不要做複雜 prompt engineering。
```

原因：

```text
L4 的單一教學目標是打通「自然語言問題 -> SQL -> DB result」。
其他能力會在後續 checkpoint 加入。
```

## Bar Raiser Review

### 通過點

L4 的範圍是合理的。

它成功把專案從「資料庫 API」推進到「NL2SQL agent flow」：

```text
question
intent
SQL
execution result
unsupported handling
integration test
```

這一步保留了履歷專案的核心亮點：

```text
自然語言資料查詢
後端產生 SQL
動態查詢結果
金融資料集
可測試 API
```

同時又避免過早加入 OpenAI，降低教學失敗率。

### 需要注意

目前 SQL 是後端固定模板，不是 AI 產生。

所以對學生和面試官要誠實說：

```text
L4 是 deterministic NL2SQL skeleton。
L6 才會接 OpenAI。
```

### 下一步建議

L5 必須做 SQL Validator。

原因：

```text
一旦 L6 接 OpenAI，模型可能產生錯誤或危險 SQL。
在允許 AI SQL 進入 QueryExecutionService 之前，必須先有安全閘門。
```

L5 最低完成標準：

```text
只允許 SELECT。
封鎖 DROP、DELETE、UPDATE、INSERT、ALTER、TRUNCATE。
只允許查詢金融 allowlist tables。
Validator 必須有 unit tests。
```
