# Checkpoint L2：H2 Database and Financial Schema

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

L2 是從 L1 複製出來的獨立 checkpoint。L1 不會被修改。

## 從上一版新增/修改了哪些檔案

### 修改的檔案

```text
pom.xml
src/main/resources/application.properties
README.md
CHECKPOINTS.md
docs/TEACHING_LOG_ZH.md
```

### 新增的檔案

```text
src/main/resources/schema.sql
src/main/resources/data.sql
src/main/java/com/example/financialnl2sql/controller/DatabaseSummaryController.java
src/main/java/com/example/financialnl2sql/service/DatabaseSummaryService.java
src/main/java/com/example/financialnl2sql/model/DatabaseSummaryResponse.java
src/main/java/com/example/financialnl2sql/model/TableCount.java
src/test/java/com/example/financialnl2sql/controller/DatabaseSummaryIntegrationTest.java
docs/CHECKPOINT_L2_H2_FINANCIAL_SCHEMA_ZH.md
```

## 每個新增檔案負責什麼

| 檔案 | 責任 |
|---|---|
| `schema.sql` | 定義金融資料表結構 |
| `data.sql` | 載入 deterministic seed data |
| `DatabaseSummaryController.java` | 提供 `GET /api/db/summary` route |
| `DatabaseSummaryService.java` | 用 `JdbcTemplate` 查每張 allowlisted table 的 row count |
| `DatabaseSummaryResponse.java` | 定義 DB summary API 最外層 JSON |
| `TableCount.java` | 定義單一資料表的 row count |
| `DatabaseSummaryIntegrationTest.java` | 啟動 Spring Boot random port，驗證 DB summary endpoint |
| `CHECKPOINT_L2_H2_FINANCIAL_SCHEMA_ZH.md` | L2 詳細教學文件 |

## 本步新增了什麼功能

```text
H2 in-memory database
schema.sql / data.sql auto initialization
JdbcTemplate database query
GET /api/db/summary
H2 console at /h2-console
```

## 本步 Request Flow

```text
Browser / curl / test
    -> GET /api/db/summary
    -> DatabaseSummaryController
    -> DatabaseSummaryService
    -> JdbcTemplate
    -> H2 database
    -> DatabaseSummaryResponse
    -> JSON response
```

## 這一步要完成什麼

L2 只做一件事：

```text
讓 Spring Boot 連到本機 H2 database，啟動時自動建立金融資料表、載入 seed data，並用一個 DB summary API 驗證資料真的存在。
```

完成後，學生應該可以打：

```text
GET http://localhost:8080/api/db/summary
```

看到 5 張金融資料表的 row count。

## 為什麼 L2 只做 database

這個專案最後會做 NL2SQL：

```text
使用者白話問題
    -> OpenAI 產生 SQL
    -> SQL Validator
    -> JdbcTemplate 查 DB
    -> table/chart result
```

但是 AI 產生 SQL 之前，學生必須先理解：

```text
資料庫裡有哪些 table
每張 table 有哪些欄位
Spring Boot 如何連 DB
schema.sql / data.sql 什麼時候執行
JdbcTemplate 如何查詢資料
```

所以 L2 不接 OpenAI，也不寫 SQL validator。

## L2 與 L1 的差異

L1：

```text
HTTP request -> HealthController -> JSON response
```

L2：

```text
HTTP request
    -> DatabaseSummaryController
    -> DatabaseSummaryService
    -> JdbcTemplate
    -> H2 database
    -> JSON response
```

## 新增依賴

檔案：

```text
pom.xml
```

L2 新增：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jdbc</artifactId>
</dependency>

<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
```

為什麼需要 `spring-boot-starter-jdbc`？

```text
因為這個專案要執行 SQL。
JdbcTemplate 是 Spring 裡面最直接、最適合教 raw SQL 的工具。
```

為什麼用 H2？

```text
學生不用安裝 PostgreSQL 或 MySQL。
Spring Boot 啟動時 H2 會在 memory 裡建立 database。
關掉 server 後資料消失，適合教學與測試。
```

## Database 設定

檔案：

```text
src/main/resources/application.properties
```

重要設定：

```properties
spring.datasource.url=jdbc:h2:mem:financial_nl2sql_lite;MODE=PostgreSQL;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
spring.sql.init.mode=always
```

重點解釋：

```text
jdbc:h2:mem 表示使用 in-memory database。
MODE=PostgreSQL 讓 H2 行為更接近 PostgreSQL。
DATABASE_TO_UPPER=false 保留小寫 table name。
DB_CLOSE_DELAY=-1 讓 app runtime 期間 connection 關閉後資料不會立刻消失。
spring.sql.init.mode=always 讓 Spring Boot 啟動時執行 schema.sql 和 data.sql。
```

## 新增資料表

檔案：

```text
src/main/resources/schema.sql
```

L2 有 5 張表：

```text
companies
daily_prices
quarterly_financials
valuation_metrics
macro_indicators
```

### `companies`

代表上市公司基本資料。

重要欄位：

```text
ticker
company_name
sector
industry
exchange_code
```

之後使用者可以問：

```text
科技股有哪些公司？
哪些公司在 NASDAQ？
```

### `daily_prices`

代表每日股價。

重要欄位：

```text
trade_date
open_price
close_price
high_price
low_price
volume
```

之後使用者可以問：

```text
最近 90 天哪家公司收盤價最高？
哪家公司成交量最大？
```

### `quarterly_financials`

代表季度財報。

重要欄位：

```text
fiscal_year
fiscal_quarter
revenue
gross_profit
operating_income
net_income
eps
total_assets
total_liabilities
operating_cash_flow
```

之後使用者可以問：

```text
哪家公司最近一季 revenue 最高？
哪家公司 net income 最高？
```

### `valuation_metrics`

代表估值與財務比例。

重要欄位：

```text
market_cap
pe_ratio
ps_ratio
gross_margin
net_margin
revenue_growth_yoy
```

之後使用者可以問：

```text
找出 PE ratio 小於 25 且 revenue growth 大於 10% 的公司。
哪家公司 gross margin 最高？
```

### `macro_indicators`

代表總經資料。

重要欄位：

```text
fed_funds_rate
cpi_yoy
unemployment_rate
ten_year_treasury_yield
```

之後使用者可以問：

```text
最近 24 個月利率和 CPI 的變化？
```

## Seed Data

檔案：

```text
src/main/resources/data.sql
```

目前資料量：

```text
companies: 12
daily_prices: 1080
quarterly_financials: 48
valuation_metrics: 12
macro_indicators: 24
```

為什麼不是用真實 live API？

```text
L2 的目標是教 database，不是教資料 ingestion。
使用 deterministic seed data 可以保證每個學生跑出一樣結果。
真實 SEC/FRED/market API 可以放到後面 bonus。
```

## 新增 API

Endpoint：

```text
GET /api/db/summary
```

Controller：

```text
src/main/java/com/example/financialnl2sql/controller/DatabaseSummaryController.java
```

Service：

```text
src/main/java/com/example/financialnl2sql/service/DatabaseSummaryService.java
```

Response models：

```text
DatabaseSummaryResponse.java
TableCount.java
```

## 為什麼要做 DB summary API

DB summary API 不是最終產品功能，而是教學驗證工具。

它回答一個問題：

```text
Spring Boot 是否真的連上 H2，而且 schema.sql/data.sql 是否真的成功載入？
```

如果 `/api/health` 成功但 `/api/db/summary` 失敗，代表：

```text
server 沒壞
壞的是 DB 連線、schema、data、或 JdbcTemplate
```

這樣學生 debug 時會清楚很多。

## 為什麼 `DatabaseSummaryService` 裡可以組 SQL 字串

目前程式碼：

```java
private static final List<String> FINANCIAL_TABLES = List.of(
        "companies",
        "daily_prices",
        "quarterly_financials",
        "valuation_metrics",
        "macro_indicators"
);
```

然後：

```java
SELECT COUNT(*) FROM tableName
```

這裡不是接使用者輸入。

table name 來自 backend 寫死的 allowlist，所以安全性可控。

後面 L5 做 SQL Validator 時，會正式教：

```text
AI 或使用者產生的 SQL 都不能直接執行。
```

## 如何執行測試

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite-checkpoints\L2-h2-financial-schema'
.\mvnw.cmd test
```

預期結果：

```text
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## 常見錯誤

### 錯誤 1：`/api/health` 成功，但 `/api/db/summary` 失敗

這代表 web server 有跑，但 database 相關設定可能有問題。

優先檢查：

```text
application.properties
schema.sql
data.sql
pom.xml 是否有 spring-boot-starter-jdbc 和 h2
```

### 錯誤 2：row count 跟文件不一樣

預期：

```text
companies = 12
daily_prices = 1080
quarterly_financials = 48
valuation_metrics = 12
macro_indicators = 24
```

如果不一樣，代表 `data.sql` 被改過，或 `schema.sql/data.sql` 沒有正確載入。

### 錯誤 3：H2 console 連不上

確認 server 有啟動，然後打開：

```text
http://localhost:8080/h2-console
```

JDBC URL 要填：

```text
jdbc:h2:mem:financial_nl2sql_lite
```

測試包含：

```text
HealthControllerTest
HealthEndpointIntegrationTest
DatabaseSummaryIntegrationTest
```

`DatabaseSummaryIntegrationTest` 會真的啟動 Spring Boot random port，然後打：

```text
/api/db/summary
```

並驗證 row count：

```text
companies = 12
daily_prices = 1080
quarterly_financials = 48
valuation_metrics = 12
macro_indicators = 24
```

## 如何手動驗證

啟動 server：

```powershell
.\mvnw.cmd spring-boot:run
```

打開：

```text
http://localhost:8080/api/db/summary
```

如果 `8080` 被其他專案占用，改用：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

然後打開：

```text
http://localhost:18080/api/db/summary
```

## 上課時怎麼講

可以照這個順序：

1. L1 已經證明 Spring Boot 可以回 JSON。
2. L2 加入 database，但還不碰 AI。
3. `schema.sql` 是資料表設計。
4. `data.sql` 是 seed data。
5. Spring Boot 啟動時會自動載入這兩個檔案。
6. `JdbcTemplate` 是 backend 查 SQL 的工具。
7. `/api/db/summary` 是第一個 DB-backed endpoint。

## 這一步不要做什麼

不要做：

```text
OpenAI
POST /api/ask
SQL validator
chart UI
query history
```

原因：

```text
L2 的完成標準是學生能講清楚 Spring Boot 如何連 DB。
```

## Bar Raiser Review

L2 的範圍合理。

它保留了履歷專案需要的資料基礎：

```text
company fundamentals
stock prices
valuation metrics
macro indicators
```

但沒有過早引入 AI。

重要工程點：

```text
1. 使用 H2 降低學生環境成本。
2. 使用 schema.sql / data.sql 讓資料庫啟動流程透明。
3. 使用 JdbcTemplate，符合之後 raw SQL execution 的教學主線。
4. 用 integration test 驗證 database 真的載入，不只看畫面。
5. 5 張表足以支撐後續 NL2SQL 問題，但還不會讓學生迷路。
```

下一步 L3 應該做：

```text
GET /api/schema
Data Catalog API
讓使用者知道有哪些 table/column 可以問
```
