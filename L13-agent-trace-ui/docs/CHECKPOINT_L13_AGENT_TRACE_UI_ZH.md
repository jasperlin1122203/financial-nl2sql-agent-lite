# Checkpoint L13：Agent Trace UI

## 本 checkpoint 目標

L13 要完成一件事：

```text
讓每一次 /api/ask 的 agent 決策過程可以被看見。
```

L12 已經可以做到：

```text
明確問題 -> 產 SQL -> 查資料
模糊問題 -> NEEDS_CLARIFICATION
超出能力範圍 -> UNSUPPORTED
SQL 不安全 -> REJECTED
```

但使用者只看到最後狀態，還不容易理解：

```text
系統用了哪些資料表？
為什麼沒有產 SQL？
SQL 是在哪一步被擋下？
DB 到底有沒有被查詢？
```

所以 L13 新增 Agent Trace UI。

## Bar Raiser Pre-Review

L13 範圍合理。

原因：

```text
1. 不改資料庫 schema。
2. 不新增新的外部工具。
3. 不引入 React 或前端框架。
4. 只強化 agent observability。
5. 可以直接提升面試時的可解釋性。
```

不應該在 L13 同時做：

```text
Grafana
vector database
multi-agent planner
role-based auth
production deployment
```

那些都會讓 lite 版變太重。

L13 正確的完成標準是：

```text
學生可以打開 UI，看到 agent pipeline 每一步。
學生可以說明為什麼某一步是 completed、skipped、unsupported、blocked 或 failed。
```

## L13 完成後的系統流程

```text
Browser
-> POST /api/ask
-> Nl2SqlService
   -> SchemaRetrievalService
   -> ClarificationService
   -> SqlGenerator
   -> SqlValidator
   -> QueryExecutionService
   -> QueryHistoryService
-> AskResponse
   -> data
   -> retrievedContext
   -> clarification
   -> trace
-> Browser Agent Trace section
```

## Agent Trace 長什麼樣

API response 會多一個欄位：

```json
{
  "trace": [
    {
      "step": "retrieval",
      "status": "completed",
      "summary": "Retrieved relevant schema tables and glossary terms before SQL generation.",
      "details": {
        "tables": ["quarterly_financials", "companies"],
        "glossaryTerms": ["latest quarter"]
      }
    }
  ]
}
```

每個 trace step 都有四個欄位：

```text
step: 哪個 pipeline 階段
status: 這個階段的結果
summary: 給使用者看的短說明
details: 給學生 debug 用的結構化細節
```

## Step 0：從 L12 複製成 L13

本 checkpoint 是獨立資料夾：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L13-agent-trace-ui
```

來源是：

```text
L12-clarifying-question-mode
```

為什麼要複製：

```text
1. 學生可以回到 L12 比較差異。
2. 如果 L13 做壞，可以直接重看 L12。
3. 每一步都是可執行版本，比只看 git diff 更適合教學。
```

複製後要移除 `target/`：

```text
target/ 是 Maven 編譯產物，不是原始碼。
如果從 L12 複製過來，裡面可能還有舊的 class 與舊路徑。
保留 target/ 會讓搜尋結果和教學說明混亂。
```

## Step 1：新增 AgentTraceStep model

新增檔案：

```text
src/main/java/com/example/financialnl2sql/model/AgentTraceStep.java
```

內容概念：

```java
public record AgentTraceStep(
        String step,
        String status,
        String summary,
        Map<String, Object> details
) {
}
```

為什麼要新增 model：

```text
Agent trace 是 API contract，不應該只是臨時 Map。
用 record 可以讓欄位固定，測試、文件、前端都能依賴同一個結構。
```

沒有這個 model 會怎樣：

```text
如果 trace 到處用 Map<String, Object> 手動組，
每個分支可能欄位不同，前端也很難保證怎麼 render。
```

教學時可以這樣說：

```text
這個 record 就像 agent 的 log event schema。
每一步都用同一種格式記錄，UI 才能穩定呈現。
```

## Step 2：更新 AskResponse

修改檔案：

```text
src/main/java/com/example/financialnl2sql/model/AskResponse.java
```

新增欄位：

```java
List<AgentTraceStep> trace
```

為什麼放在 AskResponse：

```text
/api/ask 是使用者真正執行 agent 的 endpoint。
trace 是這一次 run 的解釋，因此應該跟同一次 response 一起回來。
```

為什麼不先存進 query_history：

```text
L13 是 lite 版，目標是先讓學生理解 trace。
如果這一步同時改 query_history schema，會把教學焦點變成 migration 和資料模型。
```

後續進階版可以做：

```text
L14 或 production version 可以把 trace JSON 存進 query_history。
這樣就能回放每一次歷史 run 的完整 agent trace。
```

## Step 3：在 Nl2SqlService 建立 trace

修改檔案：

```text
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
```

為什麼 trace 要放在 service：

```text
Controller 只知道 HTTP request/response。
Nl2SqlService 才知道 agent pipeline 每一步的決策。
```

如果放在 Controller：

```text
Controller 會被迫知道 retrieval、clarification、SQL validation、DB execution 的細節。
這會讓分層變差，也不利於測試。
```

L13 在 `ask()` 一開始建立：

```java
List<AgentTraceStep> trace = new ArrayList<>();
```

然後每個階段都加一筆：

```text
retrieval
clarification
sql_generation
validation
execution
final_response
```

### 3.1 retrieval step

程式位置：

```text
Nl2SqlService.ask()
```

流程：

```java
RetrievedContext retrievedContext = schemaRetrievalService.retrieve(question);
```

trace 記錄：

```text
step = retrieval
status = completed
details.tables = retrieved table names
details.glossaryTerms = retrieved glossary terms
```

為什麼重要：

```text
這能回答「agent 為什麼知道要用 quarterly_financials 或 valuation_metrics」。
```

### 3.2 clarification step

流程：

```java
ClarificationPrompt clarification = clarificationService.detect(question).orElse(null);
```

如果需要反問：

```text
step = clarification
status = needs_clarification
```

後面的 step 會變成：

```text
sql_generation = skipped
validation = skipped
execution = skipped
final_response = needs_clarification
```

為什麼要把 skipped 也寫進 trace：

```text
這是非常重要的教學點。
不是所有 step 都一定會執行。
agent 在資訊不足時應該停止，而不是硬產 SQL。
```

如果問題明確：

```text
step = clarification
status = completed
summary = The question is specific enough to continue.
```

### 3.3 sql_generation step

如果 generator 不能支援：

```text
step = sql_generation
status = unsupported
```

接著：

```text
validation = skipped
execution = skipped
final_response = unsupported
```

為什麼：

```text
UNSUPPORTED 不是錯誤。
它代表系統不應該猜，也不應該查 DB。
```

如果 generator 成功：

```text
step = sql_generation
status = completed
details.intent = generated intent
details.source = openai or rule-based-fallback
details.sql = candidate SQL
```

### 3.4 validation step

如果 SQL 不安全：

```text
step = validation
status = blocked
details.safe = false
details.reason = validator reason
```

接著：

```text
execution = skipped
final_response = rejected
```

為什麼：

```text
AI 產出的 SQL 永遠不能直接執行。
validator 是 agent 的安全閘門。
```

如果 SQL 安全：

```text
step = validation
status = completed
details.safe = true
```

### 3.5 execution step

如果 SQL 執行成功：

```text
step = execution
status = completed
details.rowCount = result rows size
```

如果 SQL 執行失敗：

```text
step = execution
status = failed
details.error = exception message
```

為什麼要記錄 failed：

```text
SQL validator 只能檢查安全性，不保證 SQL 一定能跑。
例如欄位不存在、join 寫錯、資料庫語法不相容，都可能在 execution 階段才失敗。
```

### 3.6 final_response step

最後一定會有：

```text
step = final_response
```

可能 status：

```text
success
needs_clarification
unsupported
rejected
error
```

為什麼要有 final_response：

```text
它讓 trace 有明確終點。
學生看 trace 時能知道整條 pipeline 最後回了什麼狀態。
```

## Step 4：更新 UI 顯示 Agent Trace

修改檔案：

```text
src/main/resources/static/index.html
```

新增區塊：

```html
<section>
  <h3>Agent Trace</h3>
  <div id="traceBlock"></div>
</section>
```

新增 JS reference：

```js
traceBlock: document.getElementById("traceBlock")
```

在 `renderAskResponse(response)` 裡新增：

```js
renderTrace(response.trace || []);
```

為什麼 UI 要顯示 trace：

```text
這個專案是給學生 demo 和面試用。
面試官不會只想看結果表格，也會想知道系統怎麼做決策。
```

為什麼不只放在 console：

```text
console log 不是產品功能，也不適合面試 demo。
UI section 讓 non-technical reviewer 也能理解 agent behavior。
```

L13 UI header 改成：

```text
Checkpoint L13 agent trace UI
```

這可以避免上課時學生開錯 checkpoint 還不知道。

## Step 5：更新 checkpoint label

修改檔案：

```text
SchemaRetrievalService.java
EvalService.java
RetrievalControllerIntegrationTest.java
EvalControllerIntegrationTest.java
AskControllerIntegrationTest.java
StaticUiIntegrationTest.java
```

更新：

```text
L12 -> L13
```

為什麼重要：

```text
checkpoint label 是教學用的版本標記。
如果 API 還回 L12，學生會懷疑自己是不是跑錯資料夾。
```

## Step 6：更新測試

修改檔案：

```text
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
```

新增檢查：

```java
assertThat(response.trace()).isNotNull();
assertThat(response.trace()).extracting(AgentTraceStep::step)
        .contains("retrieval", "sql_generation", "validation", "execution", "final_response");
```

對 clarification case 額外檢查：

```text
sql_generation status = skipped
```

對 unsupported case 額外檢查：

```text
sql_generation status = unsupported
```

為什麼要測 trace：

```text
L13 的主要功能不是查詢結果，而是可解釋的 pipeline。
如果測試只確認 SUCCESS，trace 壞掉也不會被發現。
```

修改檔案：

```text
src/test/java/com/example/financialnl2sql/controller/StaticUiIntegrationTest.java
```

新增檢查：

```text
首頁包含 Agent Trace
首頁包含 Checkpoint L13 agent trace UI
```

為什麼：

```text
避免前端忘記把新功能顯示出來。
```

## 課堂教學順序建議

### 第 1 段：先問學生 L12 還缺什麼

你可以問：

```text
現在系統能回答，也能反問。
但如果面試官問你「它怎麼決定要用哪些表？」你要怎麼證明？
```

引導學生回答：

```text
需要 trace / observability / explainability。
```

### 第 2 段：畫出 pipeline

畫：

```text
Question -> Retrieval -> Clarification -> SQL Generation -> Validation -> Execution -> Response
```

然後說：

```text
L13 不是新增一個 AI 能力，而是讓 agent 的每一步可以被觀察。
這是 production AI app 很重要的工程能力。
```

### 第 3 段：實作 AgentTraceStep

講：

```text
我們先定義 trace event 的 API contract。
所有 step 都要長一樣，前端才好 render，測試才好檢查。
```

### 第 4 段：在 Nl2SqlService 加 trace

講：

```text
Service 是 orchestration layer。
它知道每一步是否執行、被跳過、被擋下、或成功。
```

### 第 5 段：打開 UI 看 trace

先跑：

```text
show best companies
```

讓學生看到 skipped。

再跑：

```text
show top revenue companies for the latest quarter
```

讓學生看到 completed。

### 第 6 段：用測試鎖住行為

講：

```text
AI agent 專案最容易變成 demo-only。
我們用 integration tests 確認 trace 不會被後續修改弄壞。
```

## 如何啟動

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L13-agent-trace-ui'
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

## Postman 測試範例

URL：

```text
POST http://localhost:8080/api/ask
```

Headers：

```text
Content-Type: application/json; charset=utf-8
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
checkpoint = L13
trace 有 6 個左右的 step
execution step status = completed
```

## PowerShell 測試範例

### SUCCESS

```powershell
$body = @{ question = "show top revenue companies for the latest quarter" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
status = SUCCESS
trace.final_response status = success
```

### NEEDS_CLARIFICATION

```powershell
$body = @{ question = "show best companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
status = NEEDS_CLARIFICATION
trace.sql_generation status = skipped
trace.execution status = skipped
```

### UNSUPPORTED

```powershell
$body = @{ question = "predict which stock will double tomorrow" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/ask" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
status = UNSUPPORTED
trace.sql_generation status = unsupported
trace.execution status = skipped
```

### REJECTED / safe=false

```powershell
$body = @{ sql = "DELETE FROM companies" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/sql/validate" -Method Post -ContentType "application/json; charset=utf-8" -Body $body
```

預期：

```text
safe = false
```

## Mini Eval

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/evals/run" -Method Post
```

預期：

```text
total = 15
passed = 15
failed = 0
executableSql = 8
unsafeBlocked = 3
checkpoint = L13
```

## 常見問題

### Q1：Trace 是不是 log？

不是完全一樣。

```text
log 是給工程師排查系統問題。
trace 是這次 agent decision flow 的結構化解釋。
```

L13 的 trace 可以被前端顯示，也可以被測試檢查。

### Q2：為什麼 trace 不存 DB？

因為 L13 要保持簡化。

```text
先把 response trace 做清楚。
下一步才適合討論是否要把 trace JSON 存進 query_history。
```

### Q3：這跟 query_history 有什麼差別？

```text
query_history 是 run summary。
agent trace 是 run decision path。
```

query_history 告訴你：

```text
這次 run 最後是 SUCCESS 或 REJECTED。
```

agent trace 告訴你：

```text
它怎麼從 retrieval 走到 SUCCESS 或 REJECTED。
```

### Q4：這算 AI agent 功能嗎？

算 agent engineering 的重要部分。

```text
Agent 不只要執行工具。
也要能被觀察、被 debug、被驗證。
```

L13 讓專案更像 production AI agent，而不是 demo chatbot。

## Teaching Agent 模擬檢查

假設一位完全不懂這個專案的助教照這份文件教學，可能會這樣走：

```text
1. 先打開 L13 資料夾。
2. 看 README 知道這一步是 Agent Trace UI。
3. 看本文件的系統流程圖，理解 trace 是 response 裡的新欄位。
4. 打開 AgentTraceStep.java，看到 trace event schema。
5. 打開 AskResponse.java，看到 trace 被加進 /api/ask response。
6. 打開 Nl2SqlService.java，沿著 retrieval -> clarification -> SQL -> validation -> execution 看每一步 trace.add。
7. 打開 index.html，看到 Agent Trace section 與 renderTrace。
8. 跑 show best companies，看到 skipped path。
9. 跑 show top revenue companies for the latest quarter，看到 success path。
10. 跑 tests，確認 API 和 UI 都有被鎖住。
```

可能卡住的地方：

```text
學生可能以為 trace 會存在 history detail。
L13 不存 DB，只在當次 AskResponse 顯示。
這是刻意簡化，避免同時教 migration。
```

補充說法：

```text
如果學生問「歷史紀錄點開後為什麼沒有完整 trace？」可以回答：
L13 先教 response-level trace。
下一步可以做 persisted trace，把 trace JSON 存進 query_history。
```

## Bar Raiser Review

通過。

理由：

```text
1. L13 強化的是 AI agent observability，不是亂加功能。
2. 新增 AgentTraceStep 讓 API contract 清楚。
3. Trace 放在 Nl2SqlService，符合 orchestration ownership。
4. AskResponse 回傳 trace，前端能直接展示，不需要額外 API。
5. UI 顯示 completed/skipped/unsupported/blocked/failed，能清楚示範 decision boundary。
6. Integration tests 有檢查 trace，不只是改畫面文字。
```

保留風險：

```text
1. L13 trace 尚未持久化到 query_history。
2. 如果使用者重新整理頁面，當次 trace 會消失。
3. 這是 lite 版合理取捨；下一步可以做 persisted agent trace。
```

下一步建議：

```text
L14: Persisted Agent Trace
把 trace JSON 存進 query_history，讓 Run Detail 可以回放每一次 agent decision path。
```

## L13 完成標準

```text
GET / 顯示 Checkpoint L13 agent trace UI。
POST /api/ask 回傳 checkpoint = L13。
POST /api/ask 回傳 trace。
SUCCESS 問題有 retrieval、clarification、sql_generation、validation、execution、final_response。
NEEDS_CLARIFICATION 問題有 sql_generation skipped、execution skipped。
UNSUPPORTED 問題有 sql_generation unsupported、execution skipped。
UI 顯示 Agent Trace section。
Mini Eval 仍維持 15/15 passed。
```
