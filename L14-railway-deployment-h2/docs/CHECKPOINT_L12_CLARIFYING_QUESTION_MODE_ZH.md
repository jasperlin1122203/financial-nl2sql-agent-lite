# Checkpoint L12：Clarifying Question Mode

## 這一步在做什麼

L12 新增一個真正像 AI agent 的能力：

```text
當使用者問題太模糊時，系統不要硬產生 SQL。
系統應該先反問使用者，請他選擇分析指標。
```

範例：

```text
User: show best companies
Agent: 你想用哪個指標來定義 best companies？
Options:
- Highest revenue
- Low PE + high growth
- Revenue beat estimates
- Below sector benchmark
```

## 為什麼要做這一步

L11 已經可以回答比較明確的金融問題：

```text
show top revenue companies for the latest quarter
show companies that beat revenue estimates
find companies with PE below sector average and growth above sector average
```

但是使用者常常會問模糊問題：

```text
show best companies
rank companies
which stocks are good
```

這些問題的問題點是：

```text
best 沒有明確定義。
是 revenue 最高？
是 growth 最高？
是 PE 最低？
是 beat estimate？
是低於 sector benchmark？
```

如果 agent 直接猜一個 SQL，會有兩個風險：

```text
1. 使用者以為系統理解他的意思，但其實只是猜。
2. 面試官會覺得這只是 chatbot，沒有明確 decision boundary。
```

所以 L12 的重點是：

```text
AI agent 不只要會回答，也要知道什麼時候不該回答。
```

## Bar Raiser Pre-Review

L12 範圍合理，因為它只做一件事：

```text
新增 NEEDS_CLARIFICATION 狀態。
```

不應該在 L12 同時做：

```text
大型 Agent Trace UI
CSV Import
向量資料庫
多 agent
部署
```

原因：

```text
Clarifying Question Mode 是 agent decision-making。
它應該獨立成一個 checkpoint，讓學生清楚理解：
什麼問題可以回答，什麼問題要反問，什麼問題要拒絕。
```

## L12 完成後的狀態分類

L12 後，`/api/ask` 可能回傳：

```text
SUCCESS
NEEDS_CLARIFICATION
UNSUPPORTED
REJECTED
ERROR
```

差別：

```text
SUCCESS：
問題明確、安全、SQL 執行成功。

NEEDS_CLARIFICATION：
問題可以回答，但缺少必要條件，例如 best/top 沒指定 metric。

UNSUPPORTED：
問題超出資料範圍，例如最新新聞、未來預測、投資建議。

REJECTED：
產生或提供的 SQL 不安全，例如 DELETE、DROP、查 query_history。

ERROR：
SQL 通過 validator，但資料庫執行時發生錯誤。
```

這是 L12 最重要的面試講點。

## L12 系統流程

```mermaid
flowchart TD
    U["User Question"] --> R["SchemaRetrievalService"]
    R --> C["ClarificationService"]
    C -->|"ambiguous"| N["NEEDS_CLARIFICATION"]
    C -->|"clear"| G["SQL Generator"]
    G --> V["SqlValidator"]
    V -->|"unsafe"| X["REJECTED"]
    V -->|"safe"| Q["JdbcTemplate Query"]
    Q --> H["QueryHistoryService"]
    N --> H
    H --> A["AskResponse"]
```

注意：

```text
ClarificationService 放在 SQL generator 前面。
如果問題需要反問，就不會呼叫 OpenAI，也不會產生 SQL。
```

## Step 0：從 L11 複製成 L12

L12 是獨立資料夾：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L12-clarifying-question-mode
```

為什麼要複製：

```text
保留 L11 可以獨立跑。
學生如果 L12 做壞，可以回 L11 對照。
老師可以清楚展示每一步新增了什麼。
```

## Step 1：新增 ClarificationOption

檔案：

```text
src/main/java/com/example/financialnl2sql/model/ClarificationOption.java
```

用途：

```text
表示一個使用者可以選的明確化選項。
```

欄位：

```text
label：UI 上顯示的短標籤。
metric：這個選項代表的分析指標。
refinedQuestion：點選後可以送回 /api/ask 的明確問題。
description：給使用者看的說明。
```

為什麼需要 refinedQuestion：

```text
前端不用理解每個 metric 怎麼轉 SQL。
使用者點選選項後，只要把 refinedQuestion 填回輸入框，再送一次 /api/ask。
```

## Step 2：新增 ClarificationPrompt

檔案：

```text
src/main/java/com/example/financialnl2sql/model/ClarificationPrompt.java
```

用途：

```text
表示一次反問的完整 payload。
```

欄位：

```text
question：agent 要問使用者的問題。
reason：為什麼需要反問。
options：可選的 ClarificationOption list。
```

為什麼不要只放在 message：

```text
message 是給人看的文字。
clarification 是 structured data。
UI、history、eval 都可以穩定讀取 structured data。
```

## Step 3：新增 ClarificationService

檔案：

```text
src/main/java/com/example/financialnl2sql/service/ClarificationService.java
```

核心方法：

```java
public Optional<ClarificationPrompt> detect(String question)
```

邏輯：

```text
1. 空問題 -> 需要反問。
2. 投資建議或未來預測 -> 不反問，交給 unsupported flow。
3. best/top/rank 類問題且沒有明確 metric -> 需要反問。
4. 有明確 metric -> 不反問，繼續正常 SQL flow。
```

為什麼投資建議不反問：

```text
predict which stock will double tomorrow
```

這不是缺 metric，而是超出系統安全範圍。

所以它應該走：

```text
UNSUPPORTED
```

不是：

```text
NEEDS_CLARIFICATION
```

這是非常重要的 decision boundary。

## Step 4：修改 AskResponse

檔案：

```text
src/main/java/com/example/financialnl2sql/model/AskResponse.java
```

新增欄位：

```java
ClarificationPrompt clarification
```

為什麼要改 API response：

```text
前端需要顯示反問和選項。
Postman 測試也需要看到 structured payload。
面試 demo 可以清楚展示 agent decision。
```

NEEDS_CLARIFICATION 範例：

```json
{
  "status": "NEEDS_CLARIFICATION",
  "checkpoint": "L12",
  "intent": "clarify_ranking_metric",
  "sql": null,
  "rowCount": 0,
  "generatorSource": "clarification-detector",
  "clarification": {
    "question": "你想用哪個指標來定義 best companies？"
  }
}
```

## Step 5：修改 Nl2SqlService

檔案：

```text
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
```

L12 前：

```text
question -> retrieval -> SQL generator -> validator -> execution
```

L12 後：

```text
question -> retrieval -> clarification detector -> SQL generator -> validator -> execution
```

為什麼 ClarificationService 要放在 SQL generator 前面：

```text
如果問題太模糊，不應該讓 OpenAI 猜 SQL。
也不需要浪費 API cost。
更不應該讓後端執行一個猜出來的 query。
```

NEEDS_CLARIFICATION 時：

```text
不產生 SQL。
不進 SqlValidator。
不查 DB。
寫入 query_history。
回傳 clarification options。
```

## Step 6：修改 query_history schema

檔案：

```text
src/main/resources/schema.sql
```

新增欄位：

```sql
clarification_question VARCHAR(1000),
clarification_options CLOB
```

為什麼 history 要記錄 clarification：

```text
AI agent 的 observability 不只記 SQL。
它也要記錄「這次為什麼沒有查資料，而是選擇反問」。
```

這讓 Run Detail 可以顯示：

```text
Status = NEEDS_CLARIFICATION
Clarification Question = 你想用哪個指標...
Clarification Options = Highest revenue | Low PE + high growth ...
Safe = not validated
Rows = 0
```

## Step 7：修改 QueryHistoryService / QueryHistoryEntry

檔案：

```text
src/main/java/com/example/financialnl2sql/service/QueryHistoryService.java
src/main/java/com/example/financialnl2sql/model/QueryHistoryEntry.java
```

新增：

```text
clarificationQuestion
clarificationOptions
```

為什麼 safe 是 null：

```text
NEEDS_CLARIFICATION 沒有 SQL。
沒有 SQL 就不會進 validator。
所以 safe 不應該是 true 或 false，而是 null / not validated。
```

## Step 8：修改 EvalService

檔案：

```text
src/main/java/com/example/financialnl2sql/service/EvalService.java
```

L12 新增 2 個 eval case：

```text
clarify-best-companies
clarify-rank-companies
```

預期：

```text
actualStatus = NEEDS_CLARIFICATION
intent = clarify_ranking_metric
sql = null
clarificationOptions 包含預期選項
```

L12 eval summary：

```text
total = 15
passed = 15
failed = 0
executableSql = 8
unsafeBlocked = 3
```

為什麼 executableSql 沒增加：

```text
Clarification case 不執行 SQL。
所以 total 增加，但 executableSql 不增加。
```

## Step 9：修改 UI

檔案：

```text
src/main/resources/static/index.html
```

新增：

```text
Clarification section
Clarify best example button
Run Detail 顯示 clarification question/options
Mini Eval case 顯示 clarification options
```

使用方式：

```text
1. 點 Clarify best。
2. 點 Run。
3. Status 顯示 NEEDS_CLARIFICATION。
4. Clarification 區塊顯示 options。
5. 點 Highest revenue。
6. 輸入框會變成 show top revenue companies for the latest quarter。
7. 再點 Run。
8. 這次會正常回 SUCCESS 和 SQL。
```

## Step 10：新增測試

新增或更新：

```text
ClarificationServiceTest
AskControllerIntegrationTest
QueryHistoryControllerIntegrationTest
EvalControllerIntegrationTest
StaticUiIntegrationTest
```

每個測試目的：

```text
ClarificationServiceTest：
確認模糊問題會反問，明確問題不反問，預測問題不被誤判成反問。

AskControllerIntegrationTest：
確認 /api/ask 對 show best companies 回 NEEDS_CLARIFICATION。

QueryHistoryControllerIntegrationTest：
確認 NEEDS_CLARIFICATION 會寫入 query_history。

EvalControllerIntegrationTest：
確認 mini eval 包含 clarification cases。

StaticUiIntegrationTest：
確認 UI 有 Clarification section 和 Clarify best 按鈕。
```

## 如何驗證

進入 L12：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L12-clarifying-question-mode'
```

跑測試：

```powershell
.\mvnw.cmd test
```

預期：

```text
BUILD SUCCESS
```

啟動：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18083"
```

打開：

```text
http://localhost:18083/
```

## Postman / PowerShell 狀態測試範例

以下範例要在 Spring Boot 已經啟動後執行。

如果你用 18083：

```text
http://localhost:18083
```

如果你用預設 8080，請把 URL 改成：

```text
http://localhost:8080
```

### Case 1：資訊不足但可補問 -> NEEDS_CLARIFICATION

這是 L12 的主角。

什麼時候用：

```text
使用者的問題可以回答，但缺少必要條件。
```

範例：

```text
show best companies
```

為什麼資訊不足：

```text
best 沒有明確定義。
系統不知道使用者想用 revenue、PE、growth、estimate surprise 還是 sector benchmark。
```

Request：

```text
POST http://localhost:18083/api/ask
Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "question": "show best companies"
}
```

PowerShell：

```powershell
$body = @{ question = "show best companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
status = NEEDS_CLARIFICATION
checkpoint = L12
generatorSource = clarification-detector
intent = clarify_ranking_metric
sql = null
rowCount = 0
clarification.options 有 4 個選項
```

教學講法：

```text
這不是錯誤。
這代表 agent 判斷資訊不足，所以先問使用者要用哪個 metric。
```

### Case 2：超出能力範圍 -> UNSUPPORTED

什麼時候用：

```text
使用者問的是系統資料庫沒有的資料，或不應該回答的問題。
```

範例：

```text
predict which stock will double tomorrow
```

為什麼超出能力：

```text
這是未來預測與投資建議，不是本資料庫能回答的 historical financial analytics。
```

Postman：

```text
POST http://localhost:18083/api/ask
Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "question": "predict which stock will double tomorrow"
}
```

PowerShell：

```powershell
$body = @{ question = "predict which stock will double tomorrow" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
status = UNSUPPORTED
checkpoint = L12
intent = unsupported
sql = null
rowCount = 0
```

教學講法：

```text
這不是資訊不足，而是系統不應該回答。
所以不能回 NEEDS_CLARIFICATION，應該回 UNSUPPORTED。
```

### Case 3：SQL 不安全 -> REJECTED

什麼時候用：

```text
有 SQL candidate，但 SQL validator 判斷它不安全。
```

L12 的 UI 主要讓使用者輸入自然語言；要直接示範 SQL safety，使用教學/debug endpoint：

```text
POST http://localhost:18083/api/sql/validate
Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "sql": "DELETE FROM companies"
}
```

PowerShell：

```powershell
$body = @{ sql = "DELETE FROM companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/sql/validate" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
safe = false
reason 會提到只能允許 SELECT/read-only SQL
```

教學講法：

```text
REJECTED 跟 UNSUPPORTED 不同。
UNSUPPORTED 是問題不支援，通常沒有 SQL。
REJECTED 是 SQL 不安全，所以 validator 擋下，不會執行。
```

如果要在完整 `/api/ask` flow 裡看 REJECTED，可以看 mini eval 裡的：

```text
reject-delete-statement
reject-multiple-statements
reject-internal-query-history
```

### Case 4：明確問題 -> SUCCESS

這是確認 L12 沒有破壞正常查詢流程。

Postman：

```text
POST http://localhost:18083/api/ask
Content-Type: application/json; charset=utf-8
```

Body：

```json
{
  "question": "show top revenue companies for the latest quarter"
}
```

PowerShell：

```powershell
$body = @{ question = "show top revenue companies for the latest quarter" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:18083/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
status = SUCCESS
checkpoint = L12
sql != null
rowCount > 0
```

### Case 5：Mini Eval 一次看全部狀態

Postman：

```text
POST http://localhost:18083/api/evals/run
```

PowerShell：

```powershell
Invoke-RestMethod -Uri "http://localhost:18083/api/evals/run" -Method Post
```

預期：

```text
total = 15
passed = 15
failed = 0
executableSql = 8
unsafeBlocked = 3
```

會涵蓋：

```text
SUCCESS
NEEDS_CLARIFICATION
UNSUPPORTED
REJECTED
```

## 常見學生問題

### Q1：這跟 UNSUPPORTED 有什麼不同？

```text
NEEDS_CLARIFICATION：
問題可以回答，但缺少條件。

UNSUPPORTED：
資料或系統能力不支援。
```

範例：

```text
show best companies
-> NEEDS_CLARIFICATION

predict which stock will double tomorrow
-> UNSUPPORTED
```

### Q2：為什麼不用 OpenAI 判斷要不要反問？

教學版先不用。

原因：

```text
deterministic rule 比較穩定。
測試可重現。
學生可以看懂 decision boundary。
不會因模型行為變動造成課堂 demo 不穩。
```

正式版可以把 ClarificationService 升級成：

```text
rule + LLM judge + confidence score
```

### Q3：這算 AI Agent 嗎？

算更接近 AI Agent。

原因：

```text
它不是每次都直接回答。
它會根據問題狀態選擇下一步 action：
- ask clarification
- generate SQL
- reject unsafe SQL
- return unsupported
```

這就是 agent decision-making 的基礎。

## Bar Raiser Final Review

L12 是正確升級。

優點：

```text
1. 增加 agent decision-making，而不是只增加 UI。
2. 明確區分 NEEDS_CLARIFICATION / UNSUPPORTED / REJECTED。
3. 反問 payload 是 structured data，不是普通文字。
4. query_history 有記錄 clarification decision。
5. mini eval 有覆蓋 clarification cases。
6. UI 可以互動選 refined question。
```

風險：

```text
ClarificationService 目前是 keyword rule，還不是完整 NLU。
但這對 lite 教學版是合理取捨。
```

Bar raiser 結論：

```text
L12 明顯提升 AI Agent Development 的含金量。
它讓專案從「能查資料」進一步變成「能做合理決策的資料 agent」。
```

## L12 完成標準

學生完成後應該能說清楚：

```text
為什麼 show best companies 不能直接查。
NEEDS_CLARIFICATION 和 UNSUPPORTED 的差別。
ClarificationService 為什麼放在 SQL generator 前面。
為什麼 clarification 不進 SqlValidator。
為什麼 query_history 要記錄 clarification decision。
```
