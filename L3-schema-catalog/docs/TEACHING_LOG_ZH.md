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
