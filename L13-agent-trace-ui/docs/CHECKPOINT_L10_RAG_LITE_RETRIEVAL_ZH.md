# Checkpoint L10：RAG-lite Schema / Glossary Retrieval

## 這一步要教什麼

L10 的目標是讓學生理解 AI data agent 裡的 RAG 思維：

```text
使用者問題
-> 先找出相關資料表與商業詞彙
-> 把這些上下文交給 SQL generator
-> 產生 SQL
-> SQL validator
-> 執行查詢
-> 回傳資料與 debug trace
```

這一步刻意不加入 vector DB、embeddings、pgvector。

原因是：

```text
學生需要先理解 RAG 的資料流。
如果一開始就加 embeddings/vector DB，學生很容易只記住工具名字，卻不懂系統為什麼需要 retrieval。
```

所以 L10 用 deterministic keyword retrieval 來模擬 RAG 的核心：

```text
question -> retrieve relevant context -> generate answer with retrieved context
```

這裡的 answer 不是聊天文字，而是 SQL proposal。

## Bar Raiser Pre-review

L10 的範圍是合理的。

理由：

```text
1. 它讓專案更像 AI agent，而不只是 rule-based SQL demo。
2. 它補上可觀察的中間步驟：retrieved tables、retrieved glossary terms。
3. 它讓 OpenAI prompt 不再拿整個 schema，而是拿 narrowed context。
4. 它保留教學可控性，沒有引入 vector DB 和 embedding infra。
5. 它可以被 eval 測試，不只是 UI 上看起來有功能。
```

這一步不應該做：

```text
不做 pgvector。
不做 semantic embedding。
不做 reranking。
不做多 agent orchestration。
不做使用者登入。
```

那些可以放在進階版或 8-12 週 intern project 後半段。

## L10 完成後的系統架構

```mermaid
flowchart TD
    A["Browser / Postman"] --> B["AskController<br/>POST /api/ask"]
    B --> C["Nl2SqlService"]
    C --> D["SchemaRetrievalService"]
    D --> E["RetrievedContext<br/>tables + glossary terms"]
    C --> F["HybridSqlGenerator"]
    F --> G["OpenAiSqlGenerator<br/>uses retrieved context"]
    F --> H["RuleBasedSqlGenerator<br/>fallback path"]
    G --> I["GeneratedSql"]
    H --> I
    I --> J["SqlValidator"]
    J --> K["QueryExecutionService"]
    K --> L["H2 Database"]
    C --> M["QueryHistoryService"]
    M --> N["query_history<br/>stores SQL + retrieval trace"]
    C --> O["AskResponse<br/>includes retrievedContext"]

    P["RetrievalController<br/>GET /api/retrieval/context"] --> D
    Q["EvalController<br/>POST /api/evals/run"] --> R["EvalService"]
    R --> D
    R --> H
    R --> J
    R --> K
```

## 新增與修改的檔案

### 新增檔案

```text
src/main/java/com/example/financialnl2sql/model/GlossaryTerm.java
src/main/java/com/example/financialnl2sql/model/RetrievedTable.java
src/main/java/com/example/financialnl2sql/model/RetrievedContext.java
src/main/java/com/example/financialnl2sql/service/SchemaRetrievalService.java
src/main/java/com/example/financialnl2sql/controller/RetrievalController.java
src/test/java/com/example/financialnl2sql/controller/RetrievalControllerIntegrationTest.java
docs/CHECKPOINT_L10_RAG_LITE_RETRIEVAL_ZH.md
```

### 修改檔案

```text
src/main/java/com/example/financialnl2sql/service/OpenAiSqlGenerator.java
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
src/main/java/com/example/financialnl2sql/service/QueryHistoryService.java
src/main/java/com/example/financialnl2sql/service/EvalService.java
src/main/java/com/example/financialnl2sql/model/AskResponse.java
src/main/java/com/example/financialnl2sql/model/QueryHistoryEntry.java
src/main/java/com/example/financialnl2sql/model/EvalCase.java
src/main/java/com/example/financialnl2sql/model/EvalCaseResult.java
src/main/resources/schema.sql
src/main/resources/static/index.html
src/test/java/com/example/financialnl2sql/controller/AskControllerIntegrationTest.java
src/test/java/com/example/financialnl2sql/controller/QueryHistoryControllerIntegrationTest.java
src/test/java/com/example/financialnl2sql/controller/EvalControllerIntegrationTest.java
src/test/java/com/example/financialnl2sql/controller/StaticUiIntegrationTest.java
README.md
CHECKPOINTS.md
docs/TEACHING_LOG_ZH.md
```

## Step 0：從 L9 複製成 L10

資料夾：

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L10-rag-lite-retrieval
```

為什麼要複製一份：

```text
每個 checkpoint 都可以獨立跑。
學生如果 L10 做壞，可以回 L9 對照。
老師也可以直接打開任一 checkpoint 複習那一週教了什麼。
```

如果不這樣做會怎樣：

```text
所有 code 都堆在同一個資料夾。
學生很難知道某個功能是第幾步加的。
debug 時也很難切回上一個穩定版本。
```

## Step 1：建立 retrieval 的資料模型

重要檔案：

```text
src/main/java/com/example/financialnl2sql/model/GlossaryTerm.java
src/main/java/com/example/financialnl2sql/model/RetrievedTable.java
src/main/java/com/example/financialnl2sql/model/RetrievedContext.java
```

### GlossaryTerm.java

這個 model 表示一個商業詞彙。

例如：

```text
low PE
high revenue growth
latest quarter
macro environment
```

它包含：

```text
term：詞彙名稱
definition：給人看的業務定義
sqlHint：給 SQL generator 的提示
keywords：retriever 用來比對問題的關鍵字
relatedTables：這個詞彙通常需要哪些資料表
```

為什麼需要 glossary：

```text
使用者不一定知道資料庫欄位。
使用者會問「低本益比」「高成長」「最近一季」。
這些詞都需要系統轉成明確 SQL 條件。
```

例如：

```text
low PE -> pe_ratio < 25
high revenue growth -> revenue_growth_yoy > 0.10
latest quarter -> fiscal_year = 2025 AND fiscal_quarter = 4
```

### RetrievedTable.java

這個 model 表示 retriever 找到的一張資料表。

它包含：

```text
tableName：資料表名稱
reason：為什麼被選中
columns：這張資料表的欄位 metadata
```

為什麼 `reason` 很重要：

```text
RAG 系統不能只給最後答案。
面試官會想知道 agent 為什麼選這些資料。
reason 可以讓 retrieval decision 可解釋。
```

### RetrievedContext.java

這是一次 retrieval 的完整結果。

它包含：

```text
checkpoint
question
tables
glossaryTerms
```

另外有兩個 helper：

```text
tableNames()
glossaryTermNames()
```

為什麼需要 helper：

```text
QueryHistoryService 和 EvalService 只需要名稱，不需要完整 columns。
helper 可以避免每個 service 重複寫 stream/map。
```

## Step 2：建立 SchemaRetrievalService

重要檔案：

```text
src/main/java/com/example/financialnl2sql/service/SchemaRetrievalService.java
```

這是 L10 的核心。

它做三件事：

```text
1. 讀取目前公開的 Data Catalog。
2. 根據問題比對 glossary keyword。
3. 根據問題比對 table keyword。
```

核心流程：

```text
retrieve(question)
-> normalize question
-> load SchemaCatalogService.getCatalog()
-> match glossary terms
-> add related tables
-> apply table keyword rules
-> if no table matched, fallback to companies
-> return RetrievedContext
```

為什麼要依賴 `SchemaCatalogService`：

```text
Data Catalog 已經知道哪些表可以公開、哪些欄位可以被使用。
retriever 不應該重新定義一份 schema。
這樣可以避免 L3 的 catalog 和 L10 的 retriever 不一致。
```

為什麼 fallback 是 `companies`：

```text
companies 是最基本的公司 metadata。
如果問題太模糊，回傳 companies 比回傳空 context 更適合教學 demo。
正式系統可以改成 ask clarifying question。
```

目前 glossary：

```text
latest quarter
low PE
high revenue growth
large cap
profitable
macro environment
```

目前 table keyword rules：

```text
revenue / income / profit -> quarterly_financials + companies
price / volume -> daily_prices + companies
pe / valuation / margin / growth -> valuation_metrics + companies
sector / industry / company / ticker -> companies
macro / cpi / unemployment / treasury -> macro_indicators
```

教學講法：

```text
這不是 ML。
這是一個 deterministic retriever。
但是它已經具備 RAG 的核心資料流：
先找上下文，再讓 generator 使用上下文。
```

## Step 3：新增 retrieval debug endpoint

重要檔案：

```text
src/main/java/com/example/financialnl2sql/controller/RetrievalController.java
```

Endpoint：

```text
GET /api/retrieval/context?question=...
```

為什麼需要這個 endpoint：

```text
學生可以先單獨測 retrieval。
不用每次都跑 SQL。
不用每次都呼叫 OpenAI。
debug 時可以分辨是 retriever 錯，還是 SQL generator 錯。
```

Postman 測試：

```text
Method: GET
URL: http://localhost:8080/api/retrieval/context?question=find%20companies%20with%20low%20PE%20ratio%20and%20high%20revenue%20growth
```

預期看到：

```json
{
  "checkpoint": "L10",
  "question": "find companies with low PE ratio and high revenue growth",
  "tables": [
    {
      "tableName": "valuation_metrics",
      "reason": "matched glossary term: low PE"
    },
    {
      "tableName": "companies",
      "reason": "matched glossary term: low PE"
    }
  ],
  "glossaryTerms": [
    {
      "term": "low PE"
    },
    {
      "term": "high revenue growth"
    }
  ]
}
```

注意：

```text
JSON 裡還會包含 columns、definition、sqlHint、keywords 等欄位。
這些都是為了讓 retrieval 可觀察。
```

## Step 4：把 retrievedContext 接進 /api/ask

重要檔案：

```text
src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
src/main/java/com/example/financialnl2sql/model/AskResponse.java
```

L9 的 `/api/ask` 流程：

```text
question -> SQL generator -> validator -> query execution -> response
```

L10 的 `/api/ask` 流程：

```text
question -> SchemaRetrievalService -> SQL generator -> validator -> query execution -> response
```

`AskResponse` 新增：

```text
retrievedContext
```

為什麼 response 要回傳 retrievedContext：

```text
這是 demo 和教學的亮點。
學生可以說明 agent 產生 SQL 前先選了哪些資料表和商業規則。
面試官也能看到這不是單純 chatbot。
```

成功 response 預期包含：

```json
{
  "status": "SUCCESS",
  "checkpoint": "L10",
  "intent": "top_revenue_companies",
  "generatorSource": "rule-based-fallback",
  "retrievedContext": {
    "checkpoint": "L10",
    "tables": [
      { "tableName": "quarterly_financials" },
      { "tableName": "companies" }
    ],
    "glossaryTerms": [
      { "term": "latest quarter" }
    ]
  }
}
```

## Step 5：OpenAI prompt 改用 retrieved context

重要檔案：

```text
src/main/java/com/example/financialnl2sql/service/OpenAiSqlGenerator.java
```

L9 之前：

```text
OpenAI prompt 使用完整 schema catalog。
```

L10 現在：

```text
OpenAI prompt 只使用 SchemaRetrievalService 找到的 tables 和 glossary。
```

為什麼這樣比較好：

```text
1. prompt 比較短。
2. 模型比較不容易選錯表。
3. 可以把 business rules 明確放進 prompt。
4. 系統比較容易 debug，因為 retrieved context 可以被 API 和 UI 顯示。
```

prompt 內新增的概念：

```text
Retrieved glossary
Retrieved schema
Use only the retrieved schema tables below.
Do not invent tables or columns.
```

教學講法：

```text
OpenAI 不是直接連資料庫。
OpenAI 只收到後端允許它看的 retrieved context。
SQL 產生完仍然要進 SqlValidator。
```

## Step 6：Query history 記錄 retrieval trace

重要檔案：

```text
src/main/resources/schema.sql
src/main/java/com/example/financialnl2sql/service/QueryHistoryService.java
src/main/java/com/example/financialnl2sql/model/QueryHistoryEntry.java
```

`query_history` 新增欄位：

```sql
retrieved_tables VARCHAR(500),
retrieved_glossary_terms VARCHAR(500)
```

為什麼 history 要記 retrieval：

```text
AI agent debug 不能只看最後 SQL。
如果 SQL 錯，可能是：
1. retrieval 找錯上下文
2. generator 用錯上下文
3. validator 沒擋住
4. SQL 執行資料不符合預期
```

有了 retrieval trace，老師可以帶學生一步步定位問題。

Query history detail 現在會包含：

```json
{
  "retrievedTables": ["quarterly_financials", "companies"],
  "retrievedGlossaryTerms": ["latest quarter"]
}
```

## Step 7：Mini eval 也檢查 retrieval

重要檔案：

```text
src/main/java/com/example/financialnl2sql/service/EvalService.java
src/main/java/com/example/financialnl2sql/model/EvalCase.java
src/main/java/com/example/financialnl2sql/model/EvalCaseResult.java
src/test/java/com/example/financialnl2sql/controller/EvalControllerIntegrationTest.java
```

L9 eval 檢查：

```text
status
intent
required SQL fragments
forbidden SQL fragments
minimum row count
validator safety
```

L10 eval 新增檢查：

```text
expectedRetrievedTables
expectedGlossaryTerms
```

例子：

```text
Question:
find companies with low PE ratio and high revenue growth

Expected retrieval:
tables = valuation_metrics, companies
glossaryTerms = low PE, high revenue growth
```

為什麼這很重要：

```text
如果 SQL 剛好還能跑，但 retrieval 已經找錯上下文，系統品質其實已經退化。
L10 eval 可以抓這種中間步驟 regression。
```

注意：

```text
Eval 仍然不呼叫 OpenAI。
它使用 RuleBasedSqlGenerator，讓測試穩定、可重現、不花 API quota。
```

## Step 8：UI 顯示 Retrieved Context

重要檔案：

```text
src/main/resources/static/index.html
src/test/java/com/example/financialnl2sql/controller/StaticUiIntegrationTest.java
```

UI 新增區塊：

```text
Retrieved Context
```

它顯示：

```text
Tables used as context
Glossary rules
```

為什麼要放在 UI：

```text
只顯示 SQL 和結果，使用者會以為這只是普通查詢工具。
顯示 retrieved context，學生才能 demo AI agent 的中間推理與上下文選擇。
```

UI 還會在 Run Detail 顯示：

```text
Retrieved Tables
Glossary Terms
```

這讓 query history 不只是 logs，而是可讀的 agent trace。

## 如何啟動 L10

進入資料夾：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L10-rag-lite-retrieval'
```

跑測試：

```powershell
.\mvnw.cmd test
```

啟動 server：

```powershell
.\mvnw.cmd spring-boot:run
```

打開網頁：

```text
http://localhost:8080/
```

如果 8080 被占用，可以改 port：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18081"
```

然後打開：

```text
http://localhost:18081/
```

## 手動驗證 1：網頁 UI

打開：

```text
http://localhost:8080/
```

輸入：

```text
find companies with low PE ratio and high revenue growth
```

按：

```text
Run
```

預期：

```text
Status = SUCCESS
Generator = rule-based-fallback 或 openai
Generated SQL 包含 valuation_metrics
Result Table 有資料
Retrieved Context 顯示 valuation_metrics、companies
Glossary rules 顯示 low PE、high revenue growth
Query History 有新紀錄
Run Detail 顯示 retrieved tables 和 glossary terms
```

## 手動驗證 2：Postman 測 /api/ask

設定：

```text
Method: POST
URL: http://localhost:8080/api/ask
Header: Content-Type: application/json; charset=utf-8
Body: raw JSON
```

Body：

```json
{
  "question": "find companies with low PE ratio and high revenue growth"
}
```

預期重點：

```text
status = SUCCESS
checkpoint = L10
retrievedContext.tables 包含 valuation_metrics 和 companies
retrievedContext.glossaryTerms 包含 low PE 和 high revenue growth
```

## 手動驗證 3：Postman 測 retrieval endpoint

設定：

```text
Method: GET
URL: http://localhost:8080/api/retrieval/context?question=show%20macro%20indicators%20for%202025
```

預期：

```text
checkpoint = L10
tables 包含 macro_indicators
glossaryTerms 包含 macro environment
```

## 手動驗證 4：Run Eval

網頁點：

```text
Run Eval
```

預期：

```text
10/10 passed (100%)
Executable SQL: 5
Unsafe blocked: 3
```

Postman：

```text
Method: POST
URL: http://localhost:8080/api/evals/run
```

預期 JSON：

```json
{
  "status": "ok",
  "checkpoint": "L10",
  "total": 10,
  "passed": 10,
  "failed": 0,
  "executableSql": 5,
  "unsafeBlocked": 3
}
```

## 自動化測試

指令：

```powershell
.\mvnw.cmd test
```

本次驗證結果：

```text
Tests run: 33, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

新增測試：

```text
RetrievalControllerIntegrationTest
```

修改測試：

```text
AskControllerIntegrationTest
QueryHistoryControllerIntegrationTest
EvalControllerIntegrationTest
StaticUiIntegrationTest
```

## 常見問題

### Q1：這個是 RAG 嗎？

這是 RAG-lite。

嚴格來說它不是完整 production RAG，因為沒有 embeddings、vector database、reranking。

但它有 RAG 的核心流程：

```text
retrieve context first
then generate using that context
```

所以很適合教學。

### Q2：為什麼不用 pgvector？

因為這是 lite 版。

目前要教的是：

```text
什麼是 context retrieval？
retrieval 結果怎麼影響 SQL generation？
如何讓 retrieval 可觀察、可測試？
```

等學生理解後，再加 pgvector 才有意義。

### Q3：OpenAI 有用到 retrieval 嗎？

有。

重要檔案：

```text
OpenAiSqlGenerator.java
```

L10 裡 `OpenAiSqlGenerator.generate(question)` 會先呼叫：

```text
schemaRetrievalService.retrieve(question)
```

然後 prompt 只放：

```text
Retrieved glossary
Retrieved schema
```

### Q4：如果沒有 OpenAI key，L10 還能跑嗎？

可以。

`HybridSqlGenerator` 會 fallback 到 rule-based generator。

這是刻意設計：

```text
教學現場不能因為 API key、quota、網路問題整個不能 demo。
```

### Q4.1：明明有 OpenAI key，為什麼還是 rule-based-fallback？

先看：

```text
GET http://localhost:8080/api/ai/status
```

如果看到：

```text
openAiEnabled = true
openAiConfigured = true
keySource = .env.local 或 environment
```

但 `/api/ask` 還是：

```text
generatorSource = rule-based-fallback
```

代表 key 有讀到，但 OpenAI request 失敗。

L10 實作時遇到的實際原因：

```text
OpenAiResponsesClient 原本對所有模型都送 reasoning = { effort: "low" }。
但 gpt-4.1-mini 不接受這個 reasoning 參數，OpenAI 回 400。
HybridSqlGenerator 捕捉到例外後，自動 fallback 到 rule-based generator。
```

修正方式：

```text
OpenAiResponsesClient.java 的 buildPayload 不再一律加入 reasoning。
```

修正後 live 驗證：

```text
POST /api/ask
question = find companies with low PE ratio and high revenue growth

generatorSource = openai
status = SUCCESS
checkpoint = L10
```

### Q5：為什麼 eval 不呼叫 OpenAI？

因為自動化測試要穩定。

OpenAI live demo 可以手動測。

CI / unit test / integration test 不應該依賴：

```text
外部網路
API quota
模型隨機性
```

### Q6：retrieval 找錯會怎麼辦？

L10 有三個觀察點：

```text
GET /api/retrieval/context
POST /api/ask 的 retrievedContext
GET /api/query-history/{id} 的 retrievedTables / retrievedGlossaryTerms
```

如果 retrieval 找錯，先修：

```text
SchemaRetrievalService.java
```

## 教學建議順序

### 1. 先問學生：為什麼不能把整個 schema 都丟給 LLM？

引導答案：

```text
prompt 變長
成本變高
模型容易選錯表
內部表可能被暴露
debug 困難
```

### 2. 再問：使用者說 low PE，資料庫知道 low PE 是什麼嗎？

引導答案：

```text
資料庫只有 pe_ratio 欄位。
low PE 是 business term。
系統需要把 business term 轉成 SQL 條件。
```

### 3. 打開 GlossaryTerm.java

講：

```text
term 是人類語言。
sqlHint 是給 SQL generator 的提示。
keywords 是 retriever 的 deterministic matching rule。
relatedTables 是 retrieval 的結果來源。
```

### 4. 打開 SchemaRetrievalService.java

講：

```text
這一步不是 magic。
它只是先把問題 normalize，再逐一比對 glossary 和 table keywords。
```

### 5. 用 Postman 打 /api/retrieval/context

先不要跑 `/api/ask`。

讓學生先看到 retrieval 結果。

### 6. 再跑 /api/ask

讓學生比較：

```text
retrieved context
generated SQL
query result
query history
```

### 7. 最後跑 eval

講：

```text
好的 AI agent 不只 demo 成功。
它還要有 eval，確保改 code 後 retrieval 和 SQL quality 沒退化。
```

## Bar Raiser Final Review

L10 達到 checkpoint 目標。

通過點：

```text
1. 有明確新增 AI agent 中間步驟：retrieval。
2. retrieval 結果有 API、response、history、UI、eval 五個觀察點。
3. OpenAI prompt 改成使用 retrieved context，不再只吃完整 schema。
4. query_history 記錄 retrieved tables 和 glossary terms，debug trace 更完整。
5. eval 從 SQL correctness/safety 延伸到 retrieval quality。
6. 測試數量從 30 增加到 33，且全部通過。
```

仍然刻意不做的部分：

```text
1. 沒有 semantic retrieval。
2. 沒有 embeddings。
3. 沒有 vector DB。
4. 沒有 reranker。
```

這不是缺點，因為 L10 是教學 checkpoint。

進階版下一步可以做：

```text
L11: Clarifying Question Mode
L12: Embedding-based glossary retrieval
L13: Query result explanation and chart recommendation
```

## L10 完成標準

學生能說清楚：

```text
RAG-lite 是什麼。
GlossaryTerm 解決什麼問題。
SchemaRetrievalService 怎麼選 table。
OpenAiSqlGenerator 怎麼使用 retrieved context。
為什麼 SQL 仍然要進 validator。
Query history 為什麼要記 retrieval trace。
Eval 為什麼要檢查 retrieval。
```

學生能 demo：

```text
1. 打開網頁。
2. 問 low PE high growth。
3. 指出 Retrieved Context。
4. 指出 Generated SQL。
5. 指出 Result Table。
6. 點 Query History。
7. 點 Run Eval。
8. 說明 10/10 passed 的意義。
```
