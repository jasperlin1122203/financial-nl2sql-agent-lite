# Checkpoint L5：SQL Validator Safety Gate

## 教學導覽

L5 的目標是建立一個安全閘門：

```text
任何 SQL 在進入 database 之前，都必須先通過 SQL Validator。
```

這一步仍然不接 OpenAI。原因是：

```text
L6 會開始讓 OpenAI 產生 SQL。
但 AI 產生的 SQL 不能直接執行。
在接 AI 之前，必須先有 validator。
```

L5 完成後，主流程變成：

```text
使用者問題
-> AskController
-> Nl2SqlService
-> RuleBasedSqlGenerator
-> SqlValidator
-> QueryExecutionService
-> H2 database
-> AskResponse
```

另外，L5 新增一個教學用 endpoint：

```text
POST /api/sql/validate
```

它只檢查 SQL 是否安全，不會執行 SQL。

這個 endpoint 的目的：

```text
讓學生可以用 Postman 直接看到安全 SQL 通過、危險 SQL 被拒絕。
```

## 從上一版新增/修改了哪些檔案

L5 是從 L4 複製出來的獨立 checkpoint：

```text
financial-nl2sql-agent-lite-checkpoints/L5-sql-validator
```

新增檔案：

```text
src/main/java/com/example/financialnl2sql/model/SqlValidationResult.java
src/main/java/com/example/financialnl2sql/model/SqlValidationRequest.java
src/main/java/com/example/financialnl2sql/model/SqlValidationResponse.java
src/main/java/com/example/financialnl2sql/service/SqlValidator.java
src/main/java/com/example/financialnl2sql/controller/SqlValidationController.java
src/test/java/com/example/financialnl2sql/service/SqlValidatorTest.java
src/test/java/com/example/financialnl2sql/controller/SqlValidationControllerIntegrationTest.java
docs/CHECKPOINT_L5_SQL_VALIDATOR_ZH.md
```

修改檔案：

```text
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
README.md
CHECKPOINTS.md
docs/TEACHING_LOG_ZH.md
```

## 每個新增檔案負責什麼

### SqlValidator.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/SqlValidator.java
```

用途：

```text
檢查 SQL 是否安全。
```

L5 的安全規則：

```text
SQL 不可以是空的。
只允許 SELECT。
只允許單一 SQL statement。
不允許 SQL comment。
不允許 DROP、DELETE、UPDATE、INSERT、ALTER、TRUNCATE、CREATE、MERGE、GRANT、REVOKE、CALL、EXECUTE。
不允許 comma-style join。
至少要查詢一個允許的金融資料表。
只能查詢 allowlist 裡的金融資料表。
```

目前允許的資料表：

```text
companies
daily_prices
quarterly_financials
valuation_metrics
macro_indicators
```

為什麼需要這個檔案：

```text
後續 L6 接 OpenAI 後，SQL 會來自模型輸出。
模型可能產生錯誤 SQL、危險 SQL，或查詢不該暴露的資料表。
Validator 是 database 前面的最後安全防線。
```

如果沒有這個檔案會怎樣：

```text
AI 產生的 raw SQL 可能直接進入 database。
這在真實系統是不可接受的。
```

教學說法：

```text
LLM 可以負責產生建議，但不能負責安全邊界。
安全邊界要由 deterministic backend code 控制。
```

### SqlValidationResult.java

位置：

```text
src/main/java/com/example/financialnl2sql/model/SqlValidationResult.java
```

用途：

```text
表示 validator 的內部檢查結果。
```

欄位：

```text
safe
reason
```

為什麼不用 boolean：

```text
如果只回 true/false，學生和使用者不知道 SQL 為什麼被拒絕。
reason 可以讓 API 回傳清楚錯誤原因，也方便 debug。
```

### SqlValidationRequest.java

位置：

```text
src/main/java/com/example/financialnl2sql/model/SqlValidationRequest.java
```

用途：

```text
描述 POST /api/sql/validate 的 request body。
```

範例：

```json
{
  "sql": "SELECT ticker, company_name FROM companies"
}
```

### SqlValidationResponse.java

位置：

```text
src/main/java/com/example/financialnl2sql/model/SqlValidationResponse.java
```

用途：

```text
描述 POST /api/sql/validate 的 response body。
```

範例：

```json
{
  "checkpoint": "L5",
  "safe": true,
  "reason": "SQL 通過安全檢查。"
}
```

### SqlValidationController.java

位置：

```text
src/main/java/com/example/financialnl2sql/controller/SqlValidationController.java
```

用途：

```text
建立 POST /api/sql/validate。
讓學生用 Postman 直接測 validator。
```

重要限制：

```text
這個 endpoint 只驗證 SQL。
它不會執行 SQL。
```

為什麼這樣設計：

```text
如果 validation endpoint 也執行 raw SQL，就會模糊安全邊界。
學生可能誤以為使用者可以直接送 SQL 給後端執行。
L5 要教的是「SQL 必須先被檢查」，不是「開一個 raw SQL execution endpoint」。
```

### SqlValidatorTest.java

位置：

```text
src/test/java/com/example/financialnl2sql/service/SqlValidatorTest.java
```

用途：

```text
直接測 validator 的規則。
```

測試涵蓋：

```text
允許安全 SELECT。
拒絕 DELETE。
拒絕 blocked keyword。
拒絕多 SQL statement。
拒絕 allowlist 外資料表。
拒絕 SELECT 1 這種沒有資料表的查詢。
拒絕 SQL comment。
```

為什麼 validator 要有 unit test：

```text
這是安全邏輯，不應該只靠手動測。
每次修改 validator，都要能快速確認沒有放寬安全規則。
```

### SqlValidationControllerIntegrationTest.java

位置：

```text
src/test/java/com/example/financialnl2sql/controller/SqlValidationControllerIntegrationTest.java
```

用途：

```text
驗證 POST /api/sql/validate 真的能透過 HTTP 呼叫 validator。
```

測試涵蓋：

```text
安全 SQL 回 safe=true。
危險 SQL 回 safe=false。
```

## 本步修改了哪些既有檔案

### Nl2SqlService.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
```

L4 流程：

```text
question -> SQL generator -> query execution
```

L5 流程：

```text
question -> SQL generator -> SQL validator -> query execution
```

新增邏輯：

```text
如果 generated SQL 不安全：
回傳 status = REJECTED。
不執行 SQL。
data 回傳空陣列。
message 回傳 validator reason。
```

這個設計的重要性：

```text
QueryExecutionService 不應該負責判斷 SQL 安不安全。
它只負責執行已經通過檢查的 SQL。
安全檢查要在進入 execution layer 前完成。
```

### RuleBasedSqlGenerator.java

位置：

```text
src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
```

L5 修正了一個 routing priority 問題：

```text
find companies with low PE ratio and high revenue growth
```

這句同時包含：

```text
PE
growth
revenue
```

如果先檢查 revenue，就會錯誤命中 top_revenue_companies。

所以 L5 把更具體的 PE/growth rule 放在一般 revenue rule 前面。

教學重點：

```text
rule-based routing 要注意規則順序。
更具體的 rule 要放前面，較泛用的 rule 要放後面。
```

## 本步新增了什麼功能

### 功能 1：主查詢流程加入 SQL Validator

API：

```text
POST /api/ask
```

成功時：

```json
{
  "status": "SUCCESS",
  "checkpoint": "L5",
  "intent": "top_revenue_companies",
  "rowCount": 5,
  "sql": "SELECT ..."
}
```

如果未來 generator 產生不安全 SQL：

```json
{
  "status": "REJECTED",
  "checkpoint": "L5",
  "intent": "...",
  "sql": "不安全 SQL",
  "rowCount": 0,
  "data": [],
  "message": "SQL 包含不允許的關鍵字：DROP。"
}
```

目前 rule-based generator 產生的 SQL 都是安全模板，所以一般使用 `POST /api/ask` 會看到 `SUCCESS` 或 `UNSUPPORTED`。

### 功能 2：教學用 SQL validation endpoint

API：

```text
POST /api/sql/validate
```

安全 SQL request：

```json
{
  "sql": "SELECT ticker, company_name FROM companies"
}
```

安全 SQL response：

```json
{
  "checkpoint": "L5",
  "safe": true,
  "reason": "SQL 通過安全檢查。"
}
```

危險 SQL request：

```json
{
  "sql": "DROP TABLE companies"
}
```

危險 SQL response：

```json
{
  "checkpoint": "L5",
  "safe": false,
  "reason": "只允許 SELECT 查詢。"
}
```

## 本步 Request Flow

### POST /api/ask

```mermaid
flowchart LR
    A["User question"] --> B["AskController"]
    B --> C["Nl2SqlService"]
    C --> D["RuleBasedSqlGenerator"]
    D --> E["Generated SQL"]
    E --> F["SqlValidator"]
    F --> G{"Safe?"}
    G -- "No" --> H["AskResponse: REJECTED"]
    G -- "Yes" --> I["QueryExecutionService"]
    I --> J["H2 Database"]
    J --> K["AskResponse: SUCCESS"]
```

### POST /api/sql/validate

```mermaid
flowchart LR
    A["Raw SQL"] --> B["SqlValidationController"]
    B --> C["SqlValidator"]
    C --> D["SqlValidationResponse"]
```

注意：

```text
/api/sql/validate 不會連到 QueryExecutionService。
它只驗證，不執行。
```

## 為什麼 L5 要排在 L6 OpenAI 前面

如果先接 OpenAI，再補 validator，會有一個很危險的過渡狀態：

```text
AI 產生 SQL
-> backend 直接執行
```

這對真實系統是不合格的。

正確順序應該是：

```text
先建立安全閘門。
再把 AI generator 接進來。
AI 輸出必須通過 deterministic validator。
```

這也是面試時可以強調的工程判斷：

```text
LLM 是能力來源，不是安全邊界。
安全邊界必須由後端 deterministic code 控制。
```

## 如何執行測試

進入 L5 資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L5-sql-validator'
```

執行測試：

```powershell
.\mvnw.cmd test
```

預期結果：

```text
Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

這 17 個測試包含：

```text
L1 health tests
L2 database summary test
L3 schema catalog test
L4/L5 ask API tests
L5 SqlValidationController integration tests
L5 SqlValidator unit tests
```

## 如何用 Postman 手動驗證

先啟動 server：

```powershell
.\mvnw.cmd spring-boot:run
```

### 驗證 ask API 仍然正常

Postman 設定：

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

預期：

```text
status = SUCCESS
checkpoint = L5
intent = top_revenue_companies
rowCount = 5
```

### 驗證 PE/growth routing priority

Body：

```json
{
  "question": "find companies with low PE ratio and high revenue growth"
}
```

預期：

```text
status = SUCCESS
checkpoint = L5
intent = low_pe_high_growth
sql 裡面包含 valuation_metrics
```

這證明 `revenue growth` 沒有被錯誤導到一般 revenue rule。

### 驗證安全 SQL

Postman 設定：

```text
Method: POST
URL: http://localhost:8080/api/sql/validate
Header: Content-Type: application/json; charset=utf-8
Body: raw JSON
```

Body：

```json
{
  "sql": "SELECT ticker, company_name FROM companies"
}
```

預期：

```text
checkpoint = L5
safe = true
reason = SQL 通過安全檢查。
```

### 驗證危險 SQL

Body：

```json
{
  "sql": "DROP TABLE companies"
}
```

預期：

```text
checkpoint = L5
safe = false
reason 會說明為什麼被拒絕
```

再測多 statement：

```json
{
  "sql": "SELECT * FROM companies; DROP TABLE companies"
}
```

預期：

```text
safe = false
reason 包含單一 SQL statement
```

再測 allowlist 外資料表：

```json
{
  "sql": "SELECT * FROM information_schema.columns"
}
```

預期：

```text
safe = false
reason 包含不允許的資料表
```

## 上課建議順序

### Step 1：複習 L4 的問題

先問學生：

```text
如果未來 SQL 是 OpenAI 產生的，我們可以直接執行嗎？
```

預期答案：

```text
不可以。
```

### Step 2：介紹安全需求

列出安全規則：

```text
只允許 SELECT。
不能修改資料。
不能查內部系統表。
不能串接第二段 SQL。
不能用 comment 隱藏內容。
```

### Step 3：看 SqlValidator

先看：

```text
ALLOWED_TABLES
BLOCKED_KEYWORDS
validate(String sql)
```

教學重點：

```text
安全規則要集中，不要散落在 controller 或 query execution 裡。
```

### Step 4：看 Nl2SqlService

讓學生找出 validator 插在哪裡：

```text
GeneratedSql generatedSql = sqlGenerator.generate(question);
SqlValidationResult validationResult = sqlValidator.validate(generatedSql.sql());
```

教學重點：

```text
產生 SQL 和執行 SQL 中間，要有安全檢查。
```

### Step 5：用 Postman 測 /api/sql/validate

先送安全 SQL，再送危險 SQL。

教學重點：

```text
Validator 是 deterministic backend logic。
它不需要 AI，也不應該依賴 AI。
```

### Step 6：跑 JUnit tests

讓學生看到：

```text
Postman 是手動理解。
JUnit 是自動保護。
```

## 常見錯誤

### 錯誤 1：以為 /api/sql/validate 會執行 SQL

正確觀念：

```text
/api/sql/validate 只驗證，不執行。
```

如果要查資料，要走：

```text
POST /api/ask
```

### 錯誤 2：安全 SQL 被拒絕

可能原因：

```text
SQL 沒有 FROM。
SQL 查了 allowlist 外的 table。
SQL 使用 comment。
SQL 使用 comma-style join。
```

### 錯誤 3：危險 SQL 被拒絕但 reason 和預期不完全一樣

這是可以接受的。

例如：

```text
DROP TABLE companies
```

可能先被「不是 SELECT」擋下，而不是先被「包含 DROP」擋下。

教學重點：

```text
Validator 的目標是拒絕危險 SQL。
只要拒絕原因清楚且保守，就可以接受。
```

### 錯誤 4：覺得 validator 太嚴格

L5 故意保守。

原因：

```text
這是教學專案和未來 AI SQL 的安全閘門。
早期寧可 false positive，也不要 false negative。
```

## Bar Raiser Review

### 通過點

L5 是必要且順序正確的 checkpoint。

它補上了 AI data agent 很重要但常被學生忽略的一層：

```text
model output safety validation
```

目前 L5 有：

```text
SqlValidator
allowlist tables
blocked keywords
single-statement enforcement
comment blocking
main NL2SQL flow integration
teaching-only validation endpoint
unit tests
integration tests
```

### 需要注意

這不是完整 SQL parser。

L5 使用 regex 和保守規則，是因為：

```text
教學時間有限。
學生需要先理解安全邊界。
L6 接 OpenAI 前需要一個可測、可解釋的 validator。
```

如果要做 production-grade，可以考慮：

```text
JSqlParser
database read-only user
query timeout
row limit enforcement
audit logging
tenant-aware table policy
```

但這些不應該放進 L5，否則 checkpoint 會太重。

### 下一步建議

L6 可以接 OpenAI SQL Generator。

但 L6 必須維持這個順序：

```text
OpenAI generates SQL
-> SqlValidator validates SQL
-> only safe SQL reaches QueryExecutionService
```

不能讓 OpenAI 直接繞過 validator。
