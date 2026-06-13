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
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Rule priority 修正：

```text
find companies with low PE ratio and high revenue growth 同時包含 revenue 和 growth。
如果先判斷 revenue，會錯誤導到 top_revenue_companies。
已把更具體的 PE/growth rule 放在一般 revenue rule 前面，並新增測試保護。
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
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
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
