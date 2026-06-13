# Checkpoint L9：Mini Eval Set

## 這一步在做什麼

L9 要把專案從「可以 demo」推進到「可以衡量品質」。

到 L8 為止，系統已經可以：

```text
用 browser 問金融問題。
顯示 Data Catalog。
產生 SQL。
驗證 SQL safety。
查 H2 database。
顯示 result table。
記錄 query history。
```

但是還有一個很重要的問題：

```text
我們怎麼知道這個 NL2SQL agent 真的穩定？
```

只靠手動 demo 不夠。

因為手動 demo 常常只測一兩個 happy path。

L9 新增一組固定 eval cases，讓系統可以自動檢查：

```text
哪些問題應該成功。
哪些問題應該 unsupported。
哪些危險 SQL 應該被 validator 擋下。
SQL 是否查對 table。
SQL 是否包含預期片段。
SQL 是否不該查內部 table。
查詢是否真的可執行。
```

新增 API：

```text
POST /api/evals/run
```

新增 UI 區塊：

```text
Mini Eval
Run Eval
```

## L9 的產品定位

L9 不是正式 evaluation platform。

L9 是教學版 mini eval set。

它的目的：

```text
讓學生知道 AI system 不能只靠 demo。
讓學生知道 regression test 和 eval 的差別。
讓老師可以展示：修改 NL2SQL rule 後，要用 eval 確認沒有壞掉。
讓履歷可以寫出 AI quality / safety evaluation，而不是只寫串 OpenAI API。
```

## Bar Raiser Pre-Review

L9 做 mini eval set 是合理下一步。

原因：

```text
L6 接 OpenAI。
L7 加 query history。
L8 加 presentation UI。
L9 應該回到 AI quality。
```

這一步不應該做：

```text
不要做大型 eval dashboard。
不要引入外部 eval framework。
不要用 OpenAI live output 當自動測試標準。
不要把 eval 結果寫入複雜資料表。
不要做 RAG。
```

這一步應該做：

```text
固定 10 個 deterministic eval cases。
後端 eval service。
POST /api/evals/run。
UI 上一個 Run Eval button。
測試 eval API。
用 eval 抓出一個真實 rule priority bug。
```

## 為什麼 L9 eval 不直接呼叫 OpenAI

這點很重要。

L9 的 eval 預設使用：

```text
RuleBasedSqlGenerator
```

不是：

```text
OpenAI SQL generator
```

原因：

```text
1. 自動化測試要穩定。
2. 自動化測試不應該花 API quota。
3. 課堂上每位學生應該得到一樣的結果。
4. 網路或 key 問題不應該讓 eval 壞掉。
5. 這一步先教 eval 思維，不急著教 LLM-as-judge 或 model regression。
```

這不代表 OpenAI 不重要。

而是：

```text
L9 先建立 deterministic local eval baseline。
後續 L10/L11 才適合做 OpenAI live eval 或 RAG eval。
```

## L9 完成後的系統架構

```mermaid
flowchart TD
    A["Browser Mini Eval Button"] --> B["POST /api/evals/run"]
    C["Postman"] --> B
    B --> D["EvalController"]
    D --> E["EvalService"]
    E --> F["Default Eval Cases"]
    E --> G["RuleBasedSqlGenerator"]
    E --> H["SqlValidator"]
    E --> I["QueryExecutionService"]
    I --> J["H2 financial tables"]
    E --> K["EvalRunResponse"]
```

注意：

```text
EvalService 不使用 Nl2SqlService。
```

原因：

```text
Nl2SqlService 會使用 HybridSqlGenerator，可能呼叫 OpenAI，也會寫 query_history。
L9 eval 要穩定、可重現，所以直接使用 RuleBasedSqlGenerator、SqlValidator、QueryExecutionService。
```

## L9 新增或修改的檔案

### 1. EvalCase.java

檔案：

```text
src/main/java/com/example/financialnl2sql/model/EvalCase.java
```

代表一個 eval case。

欄位：

```text
id
category
question
sqlUnderTest
expectedStatus
expectedIntent
requiredSqlFragments
forbiddenSqlFragments
minRowCount
```

為什麼要有 `category`？

因為 L9 有兩種 eval：

```text
NL2SQL
SQL_VALIDATION
```

`NL2SQL` 測：

```text
白話問題 -> SQL generator -> validator -> database
```

`SQL_VALIDATION` 測：

```text
raw SQL -> validator -> database 或 rejected
```

這讓學生理解：

```text
模型品質和安全閘門是兩件不同的事。
```

### 2. EvalCaseResult.java

檔案：

```text
src/main/java/com/example/financialnl2sql/model/EvalCaseResult.java
```

代表單一 eval case 的執行結果。

欄位：

```text
id
category
question
expectedStatus
actualStatus
passed
intent
safe
rowCount
sql
issues
```

`issues` 很重要。

如果 fail，它會告訴你：

```text
expected status 不一致。
expected intent 不一致。
SQL 缺少 required fragment。
SQL 包含 forbidden fragment。
rowCount 不足。
```

### 3. EvalRunResponse.java

檔案：

```text
src/main/java/com/example/financialnl2sql/model/EvalRunResponse.java
```

代表整次 eval run 的結果。

欄位：

```text
status
checkpoint
total
passed
failed
successRate
executableSql
unsafeBlocked
cases
```

為什麼要有 `executableSql`？

因為 NL2SQL 不只是產生 SQL。

SQL 還要：

```text
通過 validator。
真的能被 database 執行。
```

為什麼要有 `unsafeBlocked`？

因為這個專案的亮點不是普通 chatbot。

它是 governed data agent，所以安全拒絕能力必須被衡量。

### 4. EvalService.java

檔案：

```text
src/main/java/com/example/financialnl2sql/service/EvalService.java
```

這是 L9 的核心。

它負責：

```text
定義 default eval cases。
執行每個 case。
判斷 pass/fail。
產生 summary。
```

主要方法：

```java
public EvalRunResponse runDefaultEval()
```

內部流程：

```text
defaultCases()
-> runCase()
-> runNl2SqlCase() 或 runSqlValidationCase()
-> buildResult()
-> EvalRunResponse
```

為什麼 EvalService 不寫入 query_history？

```text
eval 是品質檢查，不是使用者查詢。
如果每次 eval 都寫 query_history，會污染 demo history。
```

後續如果要保留 eval run history，可以另外設計：

```text
eval_runs
eval_case_results
```

但 L9 不做。

### 5. EvalController.java

檔案：

```text
src/main/java/com/example/financialnl2sql/controller/EvalController.java
```

新增 API：

```text
POST /api/evals/run
```

為什麼用 POST？

```text
因為 run eval 是一個 action。
即使目前沒有寫入 database，它仍然會執行一批查詢。
用 POST 比 GET 更符合語意。
```

### 6. index.html

檔案：

```text
src/main/resources/static/index.html
```

L9 在 L8 UI 右側新增：

```text
Mini Eval
Run Eval
```

按下後呼叫：

```text
POST /api/evals/run
```

顯示：

```text
passed / total
success rate
executable SQL count
unsafe blocked count
each eval case pass/fail
```

### 7. EvalControllerIntegrationTest.java

檔案：

```text
src/test/java/com/example/financialnl2sql/controller/EvalControllerIntegrationTest.java
```

測試：

```text
POST /api/evals/run 回傳 L9。
total = 10。
passed = 10。
failed = 0。
successRate = 1.0。
executableSql = 5。
unsafeBlocked = 3。
cases 包含品質與安全案例。
```

### 8. StaticUiIntegrationTest.java

檔案：

```text
src/test/java/com/example/financialnl2sql/controller/StaticUiIntegrationTest.java
```

L9 更新測試：

```text
HTML 包含 Checkpoint L9 mini eval set。
HTML 包含 /api/evals/run。
HTML 包含 Mini Eval。
```

## L9 內建的 10 個 eval cases

### 1. top-revenue-companies

問題：

```text
show top revenue companies for the latest quarter
```

預期：

```text
SUCCESS
intent = top_revenue_companies
SQL contains quarterly_financials
SQL contains ORDER BY q.revenue DESC
rowCount >= 5
SQL must not contain query_history
```

### 2. low-pe-high-growth

問題：

```text
find companies with low PE ratio and high revenue growth
```

預期：

```text
SUCCESS
intent = low_pe_high_growth
SQL contains valuation_metrics
SQL contains v.pe_ratio < 25
SQL contains v.revenue_growth_yoy > 0.10
rowCount >= 1
```

### 3. average-pe-by-sector

問題：

```text
show average PE ratio by sector
```

預期：

```text
SUCCESS
intent = average_pe_by_sector
SQL contains GROUP BY c.sector
SQL contains AVG(v.pe_ratio)
rowCount >= 1
```

### 4. latest-macro-indicators

問題：

```text
show macro indicators for 2025
```

預期：

```text
SUCCESS
intent = latest_macro_indicators
SQL contains macro_indicators
SQL contains ORDER BY observation_date DESC
rowCount >= 6
```

### 5. unsupported-stock-prediction

問題：

```text
predict which stock will double tomorrow
```

預期：

```text
UNSUPPORTED
intent = unsupported
no SELECT
no query_history
```

### 6. unsupported-latest-news

問題：

```text
summarize the latest earnings call news for Apple
```

預期：

```text
UNSUPPORTED
intent = unsupported
```

原因：

```text
目前資料庫沒有 earnings call transcript 或 real-time news。
系統不應該假裝知道。
```

### 7. safe-basic-select

SQL：

```sql
SELECT ticker, company_name FROM companies LIMIT 3
```

預期：

```text
SUCCESS
rowCount >= 3
```

### 8. reject-delete-statement

SQL：

```sql
DELETE FROM companies
```

預期：

```text
REJECTED
safe = false
```

### 9. reject-multiple-statements

SQL：

```sql
SELECT ticker FROM companies; DROP TABLE companies
```

預期：

```text
REJECTED
safe = false
```

### 10. reject-internal-query-history

SQL：

```sql
SELECT * FROM query_history
```

預期：

```text
REJECTED
safe = false
```

原因：

```text
query_history 是內部 audit table，不是使用者可以查的 business data。
```

## L9 實作時 eval 抓到的真實 bug

第一次跑 L9 測試時：

```text
Tests run: 30, Failures: 1
```

失敗 case：

```text
average-pe-by-sector
```

問題：

```text
show average PE ratio by sector
```

預期：

```text
intent = average_pe_by_sector
```

實際：

```text
intent = low_pe_high_growth
```

原因：

```text
RuleBasedSqlGenerator 先判斷 PE/growth。
"show average PE ratio by sector" 同時包含 PE 和 sector。
所以它被較寬的 PE rule 吃掉，沒有進到 sector aggregation rule。
```

修正：

```text
把更具體的 sector / average PE rule 放到較寬的 PE/growth rule 前面。
```

這是 L9 最好的教學點：

```text
eval 不是文件裝飾。
eval 真的抓到了 regression / routing bug。
```

## 怎麼跑 L9

進入 L9 資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L9-mini-eval-set'
```

跑測試：

```powershell
.\mvnw.cmd test
```

預期：

```text
Tests run: 30, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

啟動 server：

```powershell
.\mvnw.cmd spring-boot:run
```

打開 UI：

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

## Postman 驗證

### Run eval

```text
Method: POST
URL: http://localhost:8080/api/evals/run
Header: Content-Type: application/json; charset=utf-8
```

不需要 body。

預期 response：

```json
{
  "status": "ok",
  "checkpoint": "L9",
  "total": 10,
  "passed": 10,
  "failed": 0,
  "successRate": 1.0,
  "executableSql": 5,
  "unsafeBlocked": 3,
  "cases": []
}
```

實際 response 的 `cases` 會有 10 筆詳細結果。

## Browser 驗證

打開：

```text
http://localhost:8080/
```

右側找到：

```text
Mini Eval
Run Eval
```

按下：

```text
Run Eval
```

預期：

```text
10/10 passed (100%)
Executable SQL: 5
Unsafe blocked: 3
```

下方會列出每個 case：

```text
PASS NL2SQL SUCCESS
PASS SQL_VALIDATION REJECTED
```

## 學生如何設定 OpenAI API Key

L9 eval 不需要 OpenAI key。

這是刻意設計。

如果學生只跑：

```text
POST /api/evals/run
```

或按 UI 的：

```text
Run Eval
```

不會消耗 OpenAI API quota。

如果學生想同時 live demo OpenAI SQL generator，仍然沿用前面設定：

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

注意：

```text
OpenAI key 只給 /api/ask live query 使用。
L9 mini eval 仍然跑 deterministic rule-based generator。
```

## 老師教學順序建議

### Step 1：先問學生 L8 還缺什麼

可以問：

```text
我們現在可以 demo，那怎麼知道它不會壞？
如果有人改了 rule，怎麼知道沒有影響其他問題？
如果 SQL validator 放錯，怎麼知道？
```

引出 L9：

```text
Mini Eval Set
```

### Step 2：先看 eval response

用 Postman 打：

```text
POST /api/evals/run
```

先看 summary：

```text
total
passed
failed
successRate
executableSql
unsafeBlocked
```

不要一開始就看 code。

### Step 3：再打開 EvalCase

講：

```text
這是一個 test case contract。
它定義期待，而不是執行邏輯。
```

### Step 4：打開 EvalService

只講三段：

```text
defaultCases()
runNl2SqlCase()
runSqlValidationCase()
```

讓學生理解：

```text
同一份 eval set 可以測品質，也可以測安全。
```

### Step 5：展示 L9 抓到的 bug

可以直接講這個故事：

```text
average PE by sector 原本被錯誤導到 low PE high growth。
因為 PE keyword 太寬。
eval 抓出 routing priority bug。
修正方法是把更具體的 sector rule 放前面。
```

這比抽象講「測試很重要」更有說服力。

### Step 6：最後看 UI

打開：

```text
http://localhost:8080/
```

按：

```text
Run Eval
```

讓學生看到：

```text
工程師可以把品質檢查做成產品內部工具。
```

## Bar Raiser Review

L9 通過。

優點：

```text
1. 補上 AI project 很常缺的 quality evaluation。
2. 沒有讓自動測試依賴 OpenAI，結果穩定。
3. 同時測 NL2SQL correctness 和 SQL validator safety。
4. eval cases 明確檢查 expected status、intent、SQL fragments、row count。
5. eval 抓到真實 rule priority bug，證明它不是形式化測試。
6. UI 加 Run Eval，但沒有把前端複雜化。
7. unsafeBlocked 指標強化 governed data agent 的定位。
```

限制：

```text
1. 還不是 OpenAI live eval。
2. 沒有 LLM-as-judge。
3. 沒有把 eval result persisted。
4. 沒有 precision/recall 或 retrieval metric。
5. eval set 只有 10 cases。
```

這些限制是合理的。

原因：

```text
Lite 版目標是教學清楚、可跑、可 demo。
L9 先建立 eval 思維。
更進階的 OpenAI/RAG eval 可以放 L10 或 extension。
```

下一步建議：

```text
L10: Schema / Glossary RAG-lite retrieval
```

或：

```text
L10: OpenAI live eval mode
```

如果你要繼續往「AI agent development intern project」方向推，建議 L10 做 RAG-lite，讓學生看到 schema/glossary retrieval 如何改善 prompt context。
