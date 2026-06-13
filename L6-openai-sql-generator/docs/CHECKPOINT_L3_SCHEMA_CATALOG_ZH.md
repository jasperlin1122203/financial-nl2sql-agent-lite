# Checkpoint L3：Schema Catalog API

## 教學導覽

每個 checkpoint 文件都會用同一個結構：

```text
1. 本步目標
2. 從上一版新增/修改了哪些檔案
3. 每個新增檔案負責什麼
4. 新增了什麼功能
5. Request flow 是什麼
6. 怎麼跑
7. 預期看到什麼結果
8. 常見錯誤
9. Bar Raiser Review
```

L3 是從 L2 複製出來的獨立 checkpoint。L2 不會被修改。

## 從上一版新增/修改了哪些檔案

### 修改的檔案

```text
README.md
CHECKPOINTS.md
docs/TEACHING_LOG_ZH.md
```

### 新增的檔案

```text
src/main/java/com/example/financialnl2sql/controller/SchemaCatalogController.java
src/main/java/com/example/financialnl2sql/service/SchemaCatalogService.java
src/main/java/com/example/financialnl2sql/model/SchemaCatalogResponse.java
src/main/java/com/example/financialnl2sql/model/TableSchema.java
src/main/java/com/example/financialnl2sql/model/ColumnSchema.java
src/test/java/com/example/financialnl2sql/controller/SchemaCatalogIntegrationTest.java
docs/CHECKPOINT_L3_SCHEMA_CATALOG_ZH.md
```

## 每個新增檔案負責什麼

| 檔案 | 責任 |
|---|---|
| `SchemaCatalogController.java` | 提供 `GET /api/schema` route |
| `SchemaCatalogService.java` | 從 H2 metadata 建立 allowlisted Data Catalog，並補上中文描述 |
| `SchemaCatalogResponse.java` | 定義 Data Catalog API 最外層 JSON |
| `TableSchema.java` | 定義單一資料表的名稱、說明、欄位清單 |
| `ColumnSchema.java` | 定義單一欄位的名稱、型別、nullable、中文說明 |
| `SchemaCatalogIntegrationTest.java` | 驗證 `/api/schema` 只回傳允許的金融資料表與欄位 |
| `CHECKPOINT_L3_SCHEMA_CATALOG_ZH.md` | L3 詳細教學文件 |

## 本步新增了什麼功能

```text
GET /api/schema
Data Catalog API
Table allowlist
Column metadata from INFORMATION_SCHEMA
Chinese table/column descriptions
```

## 本步 Request Flow

```text
Browser / curl / test
    -> GET /api/schema
    -> SchemaCatalogController
    -> SchemaCatalogService
    -> H2 INFORMATION_SCHEMA.COLUMNS
    -> SchemaCatalogResponse
    -> JSON response
```

## 這一步要完成什麼

L3 只做一件事：

```text
建立 Data Catalog API，讓使用者知道目前有哪些金融資料表、欄位、型別與中文說明。
```

完成後可以打：

```text
GET http://localhost:8080/api/schema
```

預期會看到：

```text
5 張 allowlisted financial tables
每張 table 的中文描述
每個 column 的名稱、型別、是否 nullable、中文描述
```

## 為什麼 L3 要做 Data Catalog

如果使用者不知道資料庫裡有什麼，就不知道該怎麼問問題。

例如沒有 catalog 時，使用者可能只會問：

```text
幫我分析股票。
```

但有 catalog 後，使用者可以看到：

```text
companies.ticker
quarterly_financials.revenue
valuation_metrics.pe_ratio
macro_indicators.fed_funds_rate
```

問題就會變得更具體：

```text
找出 revenue 最高的公司。
找出本益比低於 25 且營收成長率大於 10% 的公司。
比較各 sector 的平均本益比。
```

這也是後續接 OpenAI 的基礎。

LLM 產生 SQL 前，需要知道：

```text
有哪些 table
有哪些 column
哪些 table/column 允許使用
欄位大概代表什麼意思
```

## L3 與 L2 的差異

L2：

```text
GET /api/db/summary
    -> 驗證資料表有沒有載入
```

L3：

```text
GET /api/schema
    -> 告訴使用者和後續 LLM 有哪些資料可以查
```

L2 回答：

```text
資料庫有沒有資料？
```

L3 回答：

```text
資料庫有哪些資料可以問？
```

## 新增 API

Endpoint：

```text
GET /api/schema
```

Controller：

```text
src/main/java/com/example/financialnl2sql/controller/SchemaCatalogController.java
```

Service：

```text
src/main/java/com/example/financialnl2sql/service/SchemaCatalogService.java
```

Models：

```text
SchemaCatalogResponse.java
TableSchema.java
ColumnSchema.java
```

## Controller 怎麼教

檔案：

```text
SchemaCatalogController.java
```

重點：

```java
@RestController
@RequestMapping("/api")
public class SchemaCatalogController {
    @GetMapping("/schema")
    public SchemaCatalogResponse schema() {
        return schemaCatalogService.getCatalog();
    }
}
```

你可以這樣講：

```text
Controller 只負責 HTTP route。
它不直接查 database。
它也不自己組 JSON。
它把工作交給 SchemaCatalogService。
```

這樣學生會開始理解三層責任：

```text
Controller = API route
Service = application logic
Model = response shape
```

## Service 怎麼教

檔案：

```text
SchemaCatalogService.java
```

這個 service 做兩件事：

```text
1. 從 H2 INFORMATION_SCHEMA.COLUMNS 讀取真實欄位 metadata。
2. 用後端維護的 description map 補上中文業務說明。
```

為什麼不完全手寫 catalog？

```text
如果完全手寫，schema.sql 改了但 catalog 忘記改，兩邊會不一致。
```

為什麼不把所有 INFORMATION_SCHEMA table 都回傳？

```text
因為 database 裡可能有系統表、audit table、internal table。
使用者和 LLM 不應該看到所有東西。
```

所以 L3 使用 allowlist：

```java
private static final List<String> FINANCIAL_TABLES = List.of(
        "companies",
        "daily_prices",
        "quarterly_financials",
        "valuation_metrics",
        "macro_indicators"
);
```

這個 allowlist 很重要，後面 L5 SQL Validator 會延伸同一個觀念：

```text
AI 只能查允許的資料表。
```

## Model 怎麼教

### `SchemaCatalogResponse`

最外層 response：

```text
status
checkpoint
tables
```

### `TableSchema`

單一資料表：

```text
tableName
description
columns
```

### `ColumnSchema`

單一欄位：

```text
columnName
dataType
nullable
description
```

為什麼要拆三個 model？

```text
因為 API response 是巢狀結構。
明確 model 會比 Map<String, Object> 更容易讀、容易測、容易維護。
```

## 如何執行測試

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L3-schema-catalog'
.\mvnw.cmd test
```

預期結果：

```text
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## 常見錯誤

### 錯誤 1：`/api/db/summary` 成功，但 `/api/schema` 失敗

這代表 database 有載入，但 catalog service 可能有問題。

優先檢查：

```text
SchemaCatalogController.java
SchemaCatalogService.java
INFORMATION_SCHEMA.COLUMNS 查詢
FINANCIAL_TABLES allowlist
```

### 錯誤 2：`/api/schema` 回傳 0 張 table

常見原因：

```text
INFORMATION_SCHEMA 查詢條件錯了
TABLE_SCHEMA 不是 PUBLIC
DATABASE_TO_UPPER=false 導致 table name 大小寫不一致
FINANCIAL_TABLES 名稱跟 schema.sql 不一致
```

### 錯誤 3：看得到 H2 系統表

這是不應該發生的。

L3 必須只回傳：

```text
companies
daily_prices
quarterly_financials
valuation_metrics
macro_indicators
```

如果看到其他表，代表 allowlist 沒有正確套用。

新增測試：

```text
SchemaCatalogIntegrationTest
```

它驗證：

```text
GET /api/schema 回傳 L3
只回傳 5 張 allowlisted financial tables
companies 有 ticker 欄位
quarterly_financials 有 revenue 欄位
macro_indicators 有 fed_funds_rate 欄位
欄位有中文 description
```

## 如何手動驗證

啟動 server：

```powershell
.\mvnw.cmd spring-boot:run
```

打開：

```text
http://localhost:8080/api/schema
```

如果 8080 被其他專案占用：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

再打開：

```text
http://localhost:18080/api/schema
```

## 上課時怎麼講

可以照這個順序：

1. L2 已經有 database。
2. 但使用者不知道 database 裡有什麼。
3. 所以 L3 做 Data Catalog。
4. Data Catalog 是給人看的，也是給後續 LLM prompt 用的。
5. Catalog 不能暴露所有資料表，所以要有 allowlist。
6. Catalog 不只要有 table/column，也要有描述，否則非技術使用者看不懂。

## 這一步不要做什麼

不要做：

```text
OpenAI
POST /api/ask
SQL Validator
Chart UI
Query history
```

原因：

```text
L3 的完成標準是學生能講清楚 schema catalog 的用途。
不要急著把自然語言轉 SQL。
```

## Bar Raiser Review

L3 是必要的一步，而且切得合理。

如果沒有 Data Catalog，後續 NL2SQL 會有兩個問題：

```text
1. 使用者不知道怎麼問。
2. LLM 不知道哪些 table/column 可以用。
```

這一步最重要的工程觀念是：

```text
Data Catalog 是產品功能，也是 AI guardrail。
```

它不只是 UI convenience。

它會在後續支援：

```text
使用者查看可問資料
Prompt schema context
SQL Validator allowlist
前端 How to ask
測試資料表邊界
```

目前 L3 還沒有做前端展示，這是刻意的。先把 API 做穩，L4/L5/L6 才不會混在一起。
