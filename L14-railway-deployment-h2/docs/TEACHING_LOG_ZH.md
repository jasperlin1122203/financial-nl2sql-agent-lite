# Teaching Log

這份文件記錄每個 checkpoint 實作時實際遇到的狀況、驗證方式、結果與教學提醒。

## L1：Spring Boot Health API

日期：

```text
2026-06-11
```

本次完成：

```text
建立獨立 Lite 專案資料夾。
加入 Maven Wrapper。
建立 Spring Boot app。
建立 GET /api/health。
建立 controller test。
建立 random-port integration test。
建立 README、CHECKPOINTS、L1 教學文件。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

重要觀察 1：本機沒有全域 Maven

```text
mvn -version 無法執行。
```

處理方式：

```text
專案內放 Maven Wrapper，學生用 .\mvnw.cmd test 即可。
```

教學提醒：

```text
不要要求學生先裝 Maven。
用 wrapper 可以降低環境差異。
```

重要觀察 2：Maven Wrapper 實際使用 Java 17

查詢指令：

```powershell
.\mvnw.cmd -version
```

觀察到：

```text
Java version: 17.0.15
```

處理方式：

```text
pom.xml 設定 java.version=17。
```

教學提醒：

```text
Java 17 是 Spring Boot 3 的穩定 baseline。
不要為了追新把第一堂課卡在 JDK 版本問題。
```

重要觀察 3：8080 可能被舊專案占用

曾觀察到 `http://localhost:8080/api/health` 回傳的 service 不是 Lite 專案。

正確 Lite service name 應該是：

```text
financial-nl2sql-agent-lite-api
```

如果看到其他 service name，代表打到別的 server。

處理方式：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

然後打開：

```text
http://localhost:18080/api/health
```

教學提醒：

```text
localhost 有回應不代表你打到正確專案。
一定要檢查 response 裡的 service name。
```

Bar raiser note：

```text
L1 沒有加 DB 和 AI 是正確的。
這一步的價值是讓學生能講清楚 Spring Boot API 的最小 request path。
下一步 L2 才加入 H2 database 與金融 schema。
```

## L2：H2 Database and Financial Schema

日期：

```text
2026-06-11
```

本次完成：

```text
從 L1 複製出獨立的 L2 專案資料夾。
加入 H2 database。
加入 spring-boot-starter-jdbc。
建立 5 張金融資料表。
載入 deterministic seed data。
建立 GET /api/db/summary。
建立 DatabaseSummaryIntegrationTest。
撰寫 L2 教學文件。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L2-h2-financial-schema
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L2-h2-financial-schema'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

資料量：

```text
companies: 12
daily_prices: 1080
quarterly_financials: 48
valuation_metrics: 12
macro_indicators: 24
```

教學提醒：

```text
L2 不接 OpenAI。
L2 不做 SQL validator。
L2 的唯一目標是讓學生理解 Spring Boot 如何連 DB，以及 schema/data 如何被載入。
```

## L3：Schema Catalog API

日期：

```text
2026-06-11
```

本次完成：

```text
從 L2 複製出獨立的 L3 專案資料夾。
加入 GET /api/schema。
加入 SchemaCatalogController。
加入 SchemaCatalogService。
加入 SchemaCatalogResponse、TableSchema、ColumnSchema。
從 H2 INFORMATION_SCHEMA.COLUMNS 讀取實際欄位 metadata。
用後端 map 補上 table/column 中文描述。
建立 SchemaCatalogIntegrationTest。
撰寫 L3 教學文件。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L3-schema-catalog
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L3-schema-catalog'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

教學提醒：

```text
L3 是 Data Catalog，不是 AI。
它的用途是讓使用者知道可以問什麼，也讓後續 LLM prompt 有 schema context。
Data Catalog 必須用 allowlist，不應該直接暴露所有 database metadata。
```

## L4：Rule-based NL2SQL Flow

日期：

```text
2026-06-12
```

本次完成：

```text
從 L3 複製出獨立的 L4 專案資料夾。
加入 POST /api/ask。
加入 AskController。
加入 Nl2SqlService。
加入 RuleBasedSqlGenerator。
加入 QueryExecutionService。
加入 AskRequest、AskResponse、GeneratedSql。
建立 AskControllerIntegrationTest。
撰寫 L4 教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L4-rule-based-nl2sql
```

L4 request flow：

```text
POST /api/ask
-> AskController
-> Nl2SqlService
-> RuleBasedSqlGenerator
-> QueryExecutionService
-> H2 database
-> AskResponse
```

支援的問題類型：

```text
營收 / revenue / 業績
本益比 / PE / P/E / 成長 / growth
產業 / sector / 平均本益比
總經 / macro / 利率 / CPI / 失業率 / treasury
```

不支援的問題：

```text
回傳 status = UNSUPPORTED。
不產生 SQL。
不執行 SQL。
data 回傳空陣列。
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L4-rule-based-nl2sql'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Postman 教學驗證補充：

```text
L4 開始建議用 Postman 作為主要手動驗證工具。
GET /api/health 和 GET /api/schema 可以用瀏覽器或 Postman。
POST /api/ask 建議用 Postman，因為學生可以清楚看到 Method、Headers、Body、Response。
PowerShell 保留為老師或工程師快速 debug 的備用方式。
```

Postman request 設定：

```text
Method: POST
URL: http://localhost:8080/api/ask
Header: Content-Type: application/json; charset=utf-8
Body: raw JSON
```

Postman body 範例：

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

測試修正紀錄：

```text
第一次測試時，AskControllerIntegrationTest 期待 SQL result map 使用大寫欄位名稱。
實際 H2 + JdbcTemplate 在目前設定下回傳小寫欄位名稱。
因為小寫欄位比較適合 JSON 與前端顯示，所以保留正式程式碼，修改測試期待值為小寫。
```

PowerShell 中文亂碼修正：

```text
手動用 Invoke-RestMethod 呼叫 /api/ask 時，英文 question 正常，但中文 message 可能顯示成 æè©¢...。
判斷原因是 PowerShell 對 JSON response 的 charset 解碼不穩定。
```

處理方式：

```text
在 controller 的 RequestMapping 明確宣告 produces = "application/json;charset=UTF-8"。
在 application.properties 加入 server.servlet.encoding UTF-8 設定。
在 AskControllerIntegrationTest 檢查 response Content-Type 包含 charset=UTF-8。
```

修正後驗證結果：

```text
Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

教學提醒：

```text
L4 還不是 OpenAI。
L4 是 deterministic NL2SQL skeleton。
這樣學生可以先看懂資料流，老師也可以穩定 demo。
```

Bar raiser note：

```text
L4 範圍控制正確。
它把產品從資料庫查詢 API 推進到自然語言查詢流程，但沒有過早引入模型不穩定性。
下一步 L5 必須加入 SQL Validator，因為 L6 接 OpenAI 前一定要先建立安全閘門。
```

## L5：SQL Validator Safety Gate

日期：

```text
2026-06-12
```

本次完成：

```text
從 L4 複製出獨立的 L5 專案資料夾。
新增 SqlValidator。
新增 SqlValidationResult。
新增 SqlValidationRequest。
新增 SqlValidationResponse。
新增 SqlValidationController。
把 SqlValidator 接進 Nl2SqlService。
新增 POST /api/sql/validate 教學用 endpoint。
修正 RuleBasedSqlGenerator 的 routing priority。
新增 SqlValidatorTest。
新增 SqlValidationControllerIntegrationTest。
更新 AskControllerIntegrationTest。
撰寫 L5 教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L5-sql-validator
```

L5 request flow：

```text
POST /api/ask
-> AskController
-> Nl2SqlService
-> RuleBasedSqlGenerator
-> SqlValidator
-> QueryExecutionService
-> H2 database
-> AskResponse
```

新增教學用 validation flow：

```text
POST /api/sql/validate
-> SqlValidationController
-> SqlValidator
-> SqlValidationResponse
```

SqlValidator 規則：

```text
只允許 SELECT。
只允許單一 SQL statement。
不允許 SQL comment。
封鎖危險 keyword。
只允許查詢 financial table allowlist。
```

重要 routing 修正：

```text
find companies with low PE ratio and high revenue growth
```

這句同時包含 `revenue` 和 `growth`。

L5 將更具體的 PE/growth rule 放在一般 revenue rule 前面，避免錯誤導到 top_revenue_companies。

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L5-sql-validator'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Postman 教學驗證：

```text
POST /api/ask
Body: {"question":"show top revenue companies for the latest quarter"}
預期 status=SUCCESS, checkpoint=L5。
```

```text
POST /api/sql/validate
Body: {"sql":"SELECT ticker, company_name FROM companies"}
預期 safe=true。
```

```text
POST /api/sql/validate
Body: {"sql":"DROP TABLE companies"}
預期 safe=false。
```

教學提醒：

```text
L5 還不是 OpenAI。
L5 的重點是建立 OpenAI 前面的安全閘門。
不要讓學生誤會 /api/sql/validate 會執行 SQL；它只驗證，不執行。
```

Bar raiser note：

```text
L5 是合理且必要的 checkpoint。
它讓專案從「能產生 SQL」進化到「能治理 SQL」。
這對 AI agent development 很重要，因為模型輸出不能直接被信任。
下一步 L6 可以接 OpenAI，但 OpenAI 產生的 SQL 必須先通過 SqlValidator。
```

## L6：OpenAI SQL Generator

日期：

```text
2026-06-12
```

本次完成：

```text
從 L5 複製出獨立的 L6 專案資料夾。
新增 .env.example。
新增 LocalEnvFileLoader。
新增 OpenAiSettings。
新增 GET /api/ai/status。
新增 ResponsesClient 介面。
新增 OpenAiResponsesClient。
新增 OpenAiSqlResponseParser。
新增 OpenAiSqlGenerator。
新增 HybridSqlGenerator。
把 Nl2SqlService 改成使用 HybridSqlGenerator。
AskResponse 新增 generatorSource。
GeneratedSql 新增 source。
保留 SqlValidator，OpenAI SQL 仍必須先通過 validator。
新增 AiStatusControllerIntegrationTest。
新增 OpenAiSqlResponseParserTest。
更新 AskControllerIntegrationTest，測試中停用 OpenAI，避免真的打 API。
撰寫 L6 教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L6-openai-sql-generator
```

L6 request flow：

```text
POST /api/ask
-> AskController
-> Nl2SqlService
-> HybridSqlGenerator
-> OpenAiSqlGenerator 或 RuleBasedSqlGenerator fallback
-> SqlValidator
-> QueryExecutionService
-> H2 database
-> AskResponse
```

新增安全設定檢查：

```text
GET /api/ai/status
```

用途：

```text
確認 OpenAI 是否 enabled。
確認 server 是否讀到 OPENAI_API_KEY。
確認 keySource 是 environment、.env.local 或 not-configured。
確認目前 model。
不回傳 API key。
```

學生 API key 設定方式：

```text
複製 .env.example 成 .env.local。
填入 OPENAI_API_KEY。
重啟 Spring Boot。
打 GET /api/ai/status 確認 openAiConfigured=true。
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L6-openai-sql-generator'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 22, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

重要測試策略：

```text
自動化測試不呼叫 OpenAI API。
AskControllerIntegrationTest 用 app.openai.enabled=false 強制走 rule-based fallback。
OpenAiSqlResponseParserTest 只測模型輸出解析。
Live OpenAI 驗證用 Postman 手動做。
```

教學提醒：

```text
OpenAI 是 SQL proposal generator，不是安全邊界。
SqlValidator 仍然是安全邊界。
QueryExecutionService 只執行通過 validator 的 SQL。
```

Bar raiser note：

```text
L6 的實作順序正確：先有 L5 validator，再接 OpenAI。
這避免了 AI-generated SQL 直接進 DB 的危險設計。
fallback 設計合理，因為課堂上 key、quota、network 都可能出問題。
但 fallback 不等於安全；安全仍然是 SqlValidator。
```

## L7：Query History / Observability

日期：

```text
2026-06-12
```

本次完成：

```text
從 L6 複製出獨立的 L7 專案資料夾。
新增 query_history table。
新增 SqlGenerator 介面。
讓 HybridSqlGenerator 實作 SqlGenerator。
AskResponse 新增 historyId。
新增 QueryHistoryEntry。
新增 QueryHistoryListResponse。
新增 QueryHistoryDetailResponse。
新增 QueryHistoryService。
新增 QueryHistoryController。
新增 GET /api/query-history。
新增 GET /api/query-history/{id}。
把 QueryHistoryService 接進 Nl2SqlService。
讓 /api/ask 在 SUCCESS、UNSUPPORTED、REJECTED、ERROR 都寫入 history。
新增 QueryHistoryControllerIntegrationTest。
更新 AskControllerIntegrationTest。
更新 AiStatusControllerIntegrationTest。
更新 SqlValidationControllerIntegrationTest。
撰寫 L7 教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L7-query-history-observability
```

L7 request flow：

```text
POST /api/ask
-> AskController
-> Nl2SqlService
-> SqlGenerator
-> HybridSqlGenerator
-> OpenAiSqlGenerator 或 RuleBasedSqlGenerator fallback
-> SqlValidator
-> QueryExecutionService
-> QueryHistoryService
-> query_history
-> AskResponse with historyId
```

新增 history 查詢 flow：

```text
GET /api/query-history
-> QueryHistoryController
-> QueryHistoryService
-> query_history
-> QueryHistoryListResponse
```

```text
GET /api/query-history/{id}
-> QueryHistoryController
-> QueryHistoryService
-> query_history
-> QueryHistoryDetailResponse
```

query_history 記錄欄位：

```text
question
status
generator_source
intent
generated_sql
safe
validation_reason
row_count
error_message
created_at
```

L7 狀態定義：

```text
SUCCESS: SQL 產生、驗證、執行都成功。
UNSUPPORTED: generator 判斷問題不支援，沒有 SQL，也沒有執行。
REJECTED: generator 產生 SQL，但 validator 判斷不安全，所以沒有執行。
ERROR: validator 放行，但資料庫執行失敗。
```

學生 API key 設定提醒：

```text
L7 沿用 L6 的 .env.local 設定方式。
自動化測試不需要 OpenAI API key。
如果要 live 測 OpenAI，複製 .env.example 成 .env.local，填入 OPENAI_API_KEY，然後重啟 Spring Boot。
GET /api/ai/status 可以確認 openAiConfigured 是否為 true。
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L7-query-history-observability'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 27, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

測試覆蓋：

```text
/api/ask 成功查詢會回傳 historyId。
SUCCESS 會寫入 query_history。
UNSUPPORTED 會寫入 query_history。
REJECTED 會寫入 query_history，並記錄 validationReason。
ERROR 會寫入 query_history，並記錄 errorMessage。
GET /api/query-history 可以查最近紀錄。
GET /api/query-history/{id} 可以查單筆 detail。
```

實作時遇到的問題：

```text
第一次測試時，QueryHistoryService 使用 GeneratedKeyHolder.getKey() 失敗。
原因是 H2 回傳 generated keys 時同時包含 id 和 created_at。
getKey() 只能在只回傳單一 key 時使用。
```

修正方式：

```java
connection.prepareStatement(sql, new String[]{"id"})
```

教學提醒：

```text
這是很好的測試案例。
它證明測試不是只測 happy path，而是真的抓到 persistence edge case。
```

Bar raiser note：

```text
L7 範圍合理。
它沒有急著做 dashboard，而是先補上 AI system 必要的 traceability。
/api/ask 回傳 historyId 是正確設計，因為使用者可以從當次 response 直接追到 debug detail。
query_history 不應該出現在 Data Catalog，也不應該被 OpenAI 查詢。
測試不呼叫 OpenAI，符合可重現與不消耗 quota 的原則。
下一步如果時間有限，建議做 L8 single-file presentation UI；如果要更偏 AI agent development，則做 mini eval set。
```

## L8：Single-file Presentation UI

日期：

```text
2026-06-12
```

本次完成：

```text
從 L7 複製出獨立的 L8 專案資料夾。
新增 src/main/resources/static/index.html。
用 Spring Boot static resources 提供 GET / 首頁。
UI 載入 /api/health 和 /api/ai/status。
UI 載入 /api/schema 顯示 Data Catalog。
UI 呼叫 POST /api/ask 執行自然語言查詢。
UI 顯示 generated SQL。
UI 動態顯示 result table。
UI 用 CSS 做簡單 bar view，不引入 Chart.js。
UI 載入 /api/query-history 顯示最近紀錄。
UI 用 /api/query-history/{id} 顯示 run detail。
新增 StaticUiIntegrationTest。
撰寫 L8 教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L8-single-file-ui
```

L8 browser flow：

```text
Browser
-> GET /
-> Spring Boot serves static/index.html
-> JavaScript fetches backend APIs
-> /api/schema
-> /api/ask
-> /api/query-history
-> /api/query-history/{id}
```

為什麼不用 React：

```text
Lite 版主線是 backend AI data agent。
React 會引入 npm、Vite、proxy、CORS、build 等額外教學成本。
L8 只需要 presentation UI，所以單檔 HTML 足夠。
```

為什麼不用 CDN：

```text
課堂環境可能沒有穩定網路。
不用 Tailwind CDN。
不用 Chart.js CDN。
不用任何外部前端 dependency。
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L8-single-file-ui'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

新增測試：

```text
StaticUiIntegrationTest
```

測試確認：

```text
GET / 回傳 text/html。
HTML 包含 Financial NL2SQL Agent Lite。
HTML 包含 Checkpoint L8 single-file UI。
HTML 包含 Data Catalog。
HTML 包含 Run Query。
HTML 包含 /api/query-history。
```

手動 demo：

```powershell
.\mvnw.cmd spring-boot:run
```

打開：

```text
http://localhost:8080/
```

預期畫面：

```text
上方顯示 backend 與 AI 狀態。
左側顯示 Data Catalog。
中間可以輸入問題並執行。
中間會顯示 SQL、result table、bar view。
右側顯示 query history 與 run detail。
```

教學提醒：

```text
L8 沒有新增後端 AI 能力。
L8 是 presentation layer。
既有 API response 可能仍顯示 checkpoint=L7，這是正常的，因為 L7 才是 history API contract 的引入點。
```

Bar raiser note：

```text
L8 範圍合理。
它讓專案可以被展示，但沒有把學生拉進前端 build tool 的複雜度。
UI 使用 same-origin fetch，所以沒有 CORS 和 proxy 問題。
沒有把 OPENAI_API_KEY 暴露給 browser。
有 StaticUiIntegrationTest 防止 Cannot GET / 類型的 demo failure。
下一步建議 L9 做 mini eval set，把焦點拉回 AI quality。
```

## L9：Mini Eval Set

日期：

```text
2026-06-12
```

本次完成：

```text
從 L8 複製出獨立的 L9 專案資料夾。
新增 EvalCase。
新增 EvalCaseResult。
新增 EvalRunResponse。
新增 EvalService。
新增 EvalController。
新增 POST /api/evals/run。
新增 10 個 deterministic eval cases。
在 single-file UI 加入 Mini Eval 區塊。
新增 EvalControllerIntegrationTest。
更新 StaticUiIntegrationTest。
修正 RuleBasedSqlGenerator rule priority bug。
撰寫 L9 教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L9-mini-eval-set
```

L9 eval flow：

```text
POST /api/evals/run
-> EvalController
-> EvalService
-> defaultCases
-> RuleBasedSqlGenerator 或 SqlValidator
-> QueryExecutionService
-> EvalRunResponse
```

為什麼 eval 不呼叫 OpenAI：

```text
自動化 eval 必須穩定、可重現、不消耗 API quota。
L9 先建立 deterministic eval baseline。
OpenAI live eval 可以放後續進階 checkpoint。
```

內建 eval cases：

```text
top-revenue-companies
low-pe-high-growth
average-pe-by-sector
latest-macro-indicators
unsupported-stock-prediction
unsupported-latest-news
safe-basic-select
reject-delete-statement
reject-multiple-statements
reject-internal-query-history
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L9-mini-eval-set'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 30, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

eval summary：

```text
total = 10
passed = 10
failed = 0
successRate = 1.0
executableSql = 5
unsafeBlocked = 3
```

L9 實作時抓到的 bug：

```text
average-pe-by-sector 一開始 fail。
問題 show average PE ratio by sector 同時包含 PE 和 sector。
RuleBasedSqlGenerator 原本先判斷 PE/growth，導致它被錯誤導到 low_pe_high_growth。
```

修正方式：

```text
把更具體的 sector / average PE rule 放在較寬的 PE/growth rule 前面。
```

教學提醒：

```text
這是 L9 最重要的教學點。
eval 不是漂亮報表，而是會抓到真實 routing bug 的品質工具。
```

Bar raiser note：

```text
L9 範圍合理。
它把專案從 demo-ready 推進到 quality-aware。
eval 同時覆蓋 correctness、unsupported boundary、validator safety。
沒有讓測試依賴 OpenAI 是正確決策。
UI 只加小型 Run Eval，不增加前端架構複雜度。
下一步如果要凸顯 AI 技術，可以做 L10 RAG-lite schema/glossary retrieval。
```

## L10：RAG-lite Schema / Glossary Retrieval

日期：

```text
2026-06-12
```

本次完成：

```text
從 L9 複製出獨立的 L10 專案資料夾。
新增 GlossaryTerm。
新增 RetrievedTable。
新增 RetrievedContext。
新增 SchemaRetrievalService。
新增 RetrievalController。
新增 GET /api/retrieval/context。
修改 OpenAiSqlGenerator，讓 OpenAI prompt 使用 retrieved context，而不是完整 schema。
修改 Nl2SqlService，讓 /api/ask 先執行 RAG-lite retrieval。
修改 AskResponse，回傳 retrievedContext。
修改 query_history schema，記錄 retrieved_tables 和 retrieved_glossary_terms。
修改 QueryHistoryService 和 QueryHistoryEntry，回傳 retrieval trace。
修改 EvalService，讓 mini eval 也檢查 expectedRetrievedTables 和 expectedGlossaryTerms。
修改 single-file UI，新增 Retrieved Context 區塊。
新增 RetrievalControllerIntegrationTest。
更新 AskControllerIntegrationTest、QueryHistoryControllerIntegrationTest、EvalControllerIntegrationTest、StaticUiIntegrationTest。
撰寫 L10 詳細教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L10-rag-lite-retrieval
```

L10 retrieval flow：

```text
User question
-> SchemaRetrievalService
-> RetrievedContext
-> HybridSqlGenerator
-> OpenAiSqlGenerator 或 RuleBasedSqlGenerator
-> SqlValidator
-> QueryExecutionService
-> QueryHistoryService
-> AskResponse
```

新增 debug endpoint：

```text
GET /api/retrieval/context?question=...
```

為什麼 L10 不加 vector DB：

```text
L10 的教學重點是 RAG 資料流，不是 infra。
Deterministic retriever 可以讓學生清楚看到 question 如何 mapping 到 tables 和 glossary。
等學生理解 retrieval，再加 embeddings/pgvector 才有意義。
```

重要檔案：

```text
SchemaRetrievalService.java：L10 的 retriever 核心。
GlossaryTerm.java：商業詞彙與 SQL hint。
RetrievedContext.java：retrieval 結果模型。
RetrievalController.java：單獨 debug retrieval 的 endpoint。
OpenAiSqlGenerator.java：OpenAI prompt 改用 retrieved context。
QueryHistoryService.java：把 retrieval trace 寫入 query_history。
EvalService.java：eval 新增 retrieval quality 檢查。
index.html：UI 顯示 Retrieved Context。
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L10-rag-lite-retrieval'
.\mvnw.cmd test
```

驗證結果：

```text
Tests run: 33, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

手動驗證：

```text
http://localhost:8080/
```

範例問題：

```text
find companies with low PE ratio and high revenue growth
```

預期：

```text
Retrieved Context 顯示 valuation_metrics、companies。
Glossary rules 顯示 low PE、high revenue growth。
Generated SQL 包含 valuation_metrics。
Run Detail 顯示 retrieved tables 和 glossary terms。
Run Eval 顯示 10/10 passed。
```

Bar raiser note：

```text
L10 是正確的下一步。
它把專案從「能產生 SQL」提升到「能展示 agent 的上下文選擇」。
retrieval 有 API、UI、history、eval 四層可觀察性，這比只把 RAG 寫在 README 裡更有含金量。
OpenAI prompt 使用 narrowed retrieved context，設計上比整份 schema 直接塞給模型更可控。
目前不做 vector DB 是合理取捨，因為這是 lite 教學版。
下一步若要繼續，可以做 Clarifying Question Mode，讓 retrieval 信心不足或問題模糊時先反問使用者。
```

### L10 Hotfix：OpenAI configured 但仍然 fallback

問題：

```text
/api/ai/status 顯示 openAiEnabled=true、openAiConfigured=true、keySource=.env.local。
但 /api/ask 回傳 generatorSource=rule-based-fallback。
```

原因：

```text
OpenAiResponsesClient 對所有 Responses API request 都送 reasoning={effort:"low"}。
目前使用的 gpt-4.1-mini 不接受這個 reasoning 參數，OpenAI 回 400。
HybridSqlGenerator 捕捉例外後 fallback 到 rule-based generator。
```

修正：

```text
移除 OpenAiResponsesClient.buildPayload 裡的 reasoning 參數。
```

驗證：

```text
OpenAI probe:
WITH_REASONING status=400
NO_REASONING status=200

修正後 /api/ask:
generatorSource=openai
status=SUCCESS
checkpoint=L10
```

測試：

```text
Tests run: 33, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Bar raiser note：

```text
這是合理修正。
Lite 教學版不應該一開始就讓學生處理不同模型對 reasoning 參數支援度不同的問題。
移除 reasoning 後，OpenAI integration 更穩定，也更容易教。
如果未來要使用 reasoning model，可以再做 model capability detection 或設定開關。
```

## L11：Financial Dataset Expansion

日期：

```text
2026-06-12
```

本次完成：

```text
從 L10 複製出獨立的 L11 專案資料夾。
擴充 companies，從 12 家公司增加到 24 家公司。
擴充 daily_prices，增加到 2160 筆。
擴充 quarterly_financials，從 4 季增加到 8 季，共 192 筆。
新增 analyst_estimates table。
新增 sector_benchmarks table。
修改 DatabaseSummaryService，讓 /api/db/summary 顯示新表。
修改 SchemaCatalogService，讓 Data Catalog 顯示新表與欄位中文說明。
修改 SqlValidator，允許新表的 read-only SELECT。
修改 SchemaRetrievalService，讓 RAG-lite 能選 analyst estimate 與 sector benchmark context。
修改 RuleBasedSqlGenerator，新增 revenue beat、EPS miss、sector benchmark 三種 intent。
修改 EvalService，將 eval 從 10 cases 擴充到 13 cases。
修改 single-file UI，顯示 Checkpoint L11，並新增 Revenue beat / Sector benchmark demo 按鈕。
更新 DB summary、schema catalog、retrieval、ask、eval、UI、validator 測試。
撰寫 L11 詳細教學文件。
更新 README、CHECKPOINTS、root README。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L11-financial-dataset-expansion
```

L11 的主要差異：

```text
L10 重點是 RAG-lite flow。
L11 重點是讓資料模型更有金融分析價值。
```

新增資料表：

```text
analyst_estimates：
用來比較 actual revenue / EPS 和 analyst consensus estimate。

sector_benchmarks：
用來比較公司 valuation / growth 和同產業平均。
```

新增可 demo 問題：

```text
show companies that beat revenue estimates
show companies that missed EPS estimates
find companies cheaper than sector benchmark
```

重要檔案：

```text
schema.sql：新增 analyst_estimates 和 sector_benchmarks。
data.sql：擴充 seed data，產生 24 家公司、8 季財報、分析師預估與 sector benchmark。
SchemaCatalogService.java：讓 Data Catalog 看得懂新表。
SqlValidator.java：允許新表，但仍只允許 SELECT。
SchemaRetrievalService.java：RAG-lite retrieval 新增 estimate/benchmark 語意。
RuleBasedSqlGenerator.java：新增三個金融分析 intent。
EvalService.java：eval 新增三個案例並檢查 retrieval quality。
index.html：新增 L11 demo 按鈕。
```

驗證指令：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L11-financial-dataset-expansion'
.\mvnw.cmd test
```

預期測試結果：

```text
Tests run: 39, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

手動驗證：

```text
GET /api/db/summary
確認 analyst_estimates rowCount = 24。
確認 sector_benchmarks rowCount = 7。

GET /api/retrieval/context?question=show companies that beat revenue estimates
確認 retrieved tables 包含 analyst_estimates、quarterly_financials、companies。

POST /api/ask
question = show companies that beat revenue estimates
確認 status = SUCCESS，intent = revenue_beat_estimates。

POST /api/evals/run
確認 13/13 passed。
```

教學提醒：

```text
不要把 L11 講成「只是加資料」。
要強調：資料模型決定 AI agent 能回答什麼 business question。
analyst_estimates 支援 actual vs estimate。
sector_benchmarks 支援 relative valuation。
這些比單純 top revenue 更接近實習或工作場景。
```

Bar raiser note：

```text
L11 是合理升級。
它沒有讓 lite 版失控，因為沒有新增外部 API、vector DB 或新前端框架。
它提升了 domain depth，讓專案從普通 NL2SQL demo 變成更像金融資料分析 agent。
關鍵是新表完整接進 catalog、validator、retrieval、generator、eval、UI。
這種全鏈路更新比只在 data.sql 加 rows 更有工程含金量。
```

## L12：Clarifying Question Mode

日期：

```text
2026-06-13
```

本次完成：

```text
從 L11 複製出獨立的 L12 專案資料夾。
新增 ClarificationOption model。
新增 ClarificationPrompt model。
新增 ClarificationService。
修改 AskResponse，加入 clarification payload。
修改 Nl2SqlService，在 SQL generator 前先跑 clarification detector。
新增 NEEDS_CLARIFICATION 狀態。
修改 query_history schema，加入 clarification_question 和 clarification_options。
修改 QueryHistoryService 和 QueryHistoryEntry，讓 Run Detail 可以看到反問紀錄。
修改 EvalService，新增 clarification cases。
修改 single-file UI，新增 Clarification 區塊與 Clarify best 範例按鈕。
新增 ClarificationServiceTest。
更新 AskControllerIntegrationTest、QueryHistoryControllerIntegrationTest、EvalControllerIntegrationTest、StaticUiIntegrationTest。
撰寫 L12 詳細教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L12-clarifying-question-mode
```

L12 的核心差異：

```text
L11：問題明確時能查金融資料。
L12：問題不明確時能先反問，不硬查。
```

新增狀態：

```text
NEEDS_CLARIFICATION
```

範例：

```text
show best companies
-> NEEDS_CLARIFICATION
-> options:
   Highest revenue
   Low PE + high growth
   Revenue beat estimates
   Below sector benchmark
```

重要檔案：

```text
ClarificationService.java：判斷問題是否太模糊。
ClarificationPrompt.java：反問 payload。
ClarificationOption.java：可選的 refined question。
Nl2SqlService.java：把 clarification detector 放在 SQL generator 前。
AskResponse.java：回傳 clarification。
schema.sql：query_history 新增 clarification 欄位。
QueryHistoryService.java：寫入 clarification trace。
EvalService.java：新增 clarification eval cases。
index.html：顯示 clarification options。
```

教學提醒：

```text
L12 不是 UI 小功能。
它是 agent decision boundary。

資訊足夠 -> SUCCESS
資訊不足但可補問 -> NEEDS_CLARIFICATION
超出資料範圍 -> UNSUPPORTED
SQL 不安全 -> REJECTED
```

驗證方式：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L12-clarifying-question-mode'
.\mvnw.cmd test
```

預期：

```text
BUILD SUCCESS
```

手動驗證：

```text
POST /api/ask
question = show best companies

預期：
status = NEEDS_CLARIFICATION
checkpoint = L12
generatorSource = clarification-detector
intent = clarify_ranking_metric
sql = null
rowCount = 0
clarification.options 有 4 個選項
```

課堂示範指令：

```powershell
# 資訊不足但可補問 -> NEEDS_CLARIFICATION
$body = @{ question = "show best companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body

# 超出能力範圍 -> UNSUPPORTED
$body = @{ question = "predict which stock will double tomorrow" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body

# SQL 不安全 -> REJECTED / safe=false
$body = @{ sql = "DELETE FROM companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/sql/validate" -Method Post -ContentType "application/json; charset=utf-8" -Body $body

# 明確問題 -> SUCCESS
$body = @{ question = "show top revenue companies for the latest quarter" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

Eval 預期：

```text
total = 15
passed = 15
failed = 0
executableSql = 8
unsafeBlocked = 3
```

Bar raiser note：

```text
L12 是正確升級。
它讓專案從 NL2SQL tool 更接近 AI data agent。
最大的價值是：系統不再假裝理解模糊問題，而是主動要求使用者補充 metric。
這是面試時很好的 system design 討論點。
```

## L13：Agent Trace UI

日期：

```text
2026-06-13
```

本次完成：

```text
從 L12 複製出獨立的 L13 專案資料夾。
移除複製過來的 target/ 編譯產物，避免舊 class 和舊路徑干擾教學。
新增 AgentTraceStep model。
修改 AskResponse，加入 trace 欄位。
修改 Nl2SqlService，在每個 agent pipeline 階段建立 trace step。
修改 SchemaRetrievalService 和 EvalService checkpoint label 為 L13。
修改 single-file UI，新增 Agent Trace 區塊。
修改 StaticUiIntegrationTest，確認首頁顯示 L13 與 Agent Trace。
修改 AskControllerIntegrationTest，確認 /api/ask 回傳 trace。
修改 retrieval、eval、history 相關測試的 checkpoint expectation。
新增 L13 詳細教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L13-agent-trace-ui
```

L13 的核心差異：

```text
L12：agent 能在問題模糊時反問。
L13：agent 能把每一步 decision path 顯示出來。
```

新增 model：

```text
AgentTraceStep
```

Trace step：

```text
retrieval
clarification
sql_generation
validation
execution
final_response
```

重要檔案：

```text
AgentTraceStep.java：定義 trace event schema。
AskResponse.java：讓 /api/ask 回傳 trace。
Nl2SqlService.java：在 orchestration layer 建立 trace。
index.html：顯示 Agent Trace UI。
AskControllerIntegrationTest.java：驗證 trace 被 API 回傳。
StaticUiIntegrationTest.java：驗證 UI 顯示 Agent Trace。
CHECKPOINT_L13_AGENT_TRACE_UI_ZH.md：完整教學文件。
```

教學提醒：

```text
不要把 L13 講成「多一個 log」。
它是 AI agent observability / explainability。

query_history 是 run summary。
agent trace 是 run decision path。
```

驗證方式：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L13-agent-trace-ui'
.\mvnw.cmd test
```

手動驗證：

```text
POST /api/ask
question = show best companies

預期：
status = NEEDS_CLARIFICATION
checkpoint = L13
trace.sql_generation status = skipped
trace.execution status = skipped
```

再測：

```text
POST /api/ask
question = show top revenue companies for the latest quarter

預期：
status = SUCCESS
checkpoint = L13
trace.sql_generation status = completed
trace.validation status = completed
trace.execution status = completed
```

課堂示範指令：

```powershell
# SUCCESS path
$body = @{ question = "show top revenue companies for the latest quarter" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body

# NEEDS_CLARIFICATION path
$body = @{ question = "show best companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body

# UNSUPPORTED path
$body = @{ question = "predict which stock will double tomorrow" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

Eval 預期：

```text
total = 15
passed = 15
failed = 0
executableSql = 8
unsafeBlocked = 3
checkpoint = L13
```

Bar raiser note：

```text
L13 是合理升級。
它沒有增加新的 infrastructure，也沒有讓 lite 版變重。
它補上的是 AI agent 專案最需要被看見的部分：決策過程。
這會讓學生在面試時不只 demo 結果，還能講清楚 retrieval、clarification、SQL generation、validation、execution 的 responsibility boundary。
```

## L14：Railway Deployment with H2

日期：

```text
2026-06-13
```

本次完成：

```text
從 L13 複製出獨立的 L14 專案資料夾。
修改 application.properties，讓 Spring Boot 支援 Railway 提供的 PORT。
修改 application.properties，讓 H2 console 預設關閉。
新增 Dockerfile。
新增 .dockerignore。
新增 railway.json。
新增 RailwayDeploymentConfigTest。
更新 UI checkpoint label 為 L14 Railway deployment with H2。
更新 Ask/Retrieval/Eval response checkpoint label 為 L14。
新增 L14 詳細 Railway 部署教學文件。
更新 README 與 CHECKPOINTS。
```

專案位置：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L14-railway-deployment-h2
```

L14 的核心差異：

```text
L13：本機 AI data agent demo。
L14：可部署到 Railway 的 public demo。
```

重要檔案：

```text
Dockerfile：告訴 Railway 怎麼 build/run Spring Boot jar。
.dockerignore：避免 target、logs、env files 進入 Docker build context。
railway.json：設定 Dockerfile builder、healthcheck path、restart policy。
application.properties：支援 PORT，並預設關閉 H2 console。
RailwayDeploymentConfigTest.java：測試部署設定沒有被改壞。
CHECKPOINT_L14_RAILWAY_DEPLOYMENT_H2_ZH.md：完整部署教學文件。
```

教學提醒：

```text
L14 不是 production database checkpoint。
它是 public deployment checkpoint。

H2 是 stateless demo DB。
Railway 重啟後 query_history 會消失。
這是刻意取捨，目標是先讓學生學會部署。
```

驗證方式：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L14-railway-deployment-h2'
.\mvnw.cmd test
```

模擬 Railway PORT：

```powershell
$env:PORT="18084"
.\mvnw.cmd spring-boot:run
```

預期：

```text
http://localhost:18084/api/health
status = ok
```

Railway 部署重點：

```text
Deploy from GitHub repo。
如果 repo 有多個 checkpoint，root directory 設成 L14 資料夾。
設定 OPENAI_API_KEY，不要 commit key。
Generate Domain 後測 /api/health、/、/api/ask。
```

Bar raiser note：

```text
L14 是正確的下一步。
它用最小範圍把專案從 localhost 推到 public demo URL。
這會提升履歷可信度，但不會讓教學失控。
下一步如果要提高 production realism，再加入 PostgreSQL persistence。
```
