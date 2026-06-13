# Checkpoint L1：Spring Boot Health API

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

L1 是第一個版本，所以不是從上一版修改，而是建立專案地基。

## 從上一版新增/修改了哪些檔案

L1 是從零建立，因此所有檔案都是新增。

```text
pom.xml
mvnw.cmd
.mvn/wrapper/maven-wrapper.properties
.gitignore
README.md
CHECKPOINTS.md
docs/CHECKPOINT_L1_SPRING_BOOT_HEALTH_ZH.md
docs/TEACHING_LOG_ZH.md
src/main/java/com/example/financialnl2sql/FinancialNl2SqlAgentLiteApplication.java
src/main/java/com/example/financialnl2sql/controller/HealthController.java
src/main/java/com/example/financialnl2sql/model/HealthResponse.java
src/main/resources/application.properties
src/test/java/com/example/financialnl2sql/controller/HealthControllerTest.java
src/test/java/com/example/financialnl2sql/controller/HealthEndpointIntegrationTest.java
```

## 本步新增了什麼功能

```text
GET /api/health
```

這個 API 用來確認 Spring Boot backend 是否正常啟動，並回傳 JSON。

## 本步 Request Flow

```text
Browser / curl / test
    -> GET /api/health
    -> HealthController
    -> HealthResponse
    -> JSON response
```

## 每個新增檔案負責什麼

| 檔案 | 責任 |
|---|---|
| `pom.xml` | 定義 Spring Boot 專案、Java 版本、dependency、build plugin |
| `mvnw.cmd` | Maven Wrapper，讓學生不用安裝全域 Maven |
| `.mvn/wrapper/maven-wrapper.properties` | Maven Wrapper 使用的 Maven 版本與下載位置 |
| `.gitignore` | 排除 `target/`、log、local env 等不該提交的檔案 |
| `README.md` | 專案摘要與如何執行 |
| `CHECKPOINTS.md` | Lite 專案的 checkpoint roadmap |
| `FinancialNl2SqlAgentLiteApplication.java` | Spring Boot 啟動入口 |
| `HealthController.java` | 提供 `GET /api/health` route |
| `HealthResponse.java` | 定義 health API 的 JSON response shape |
| `application.properties` | Spring Boot 基本設定，例如 service name 與 port |
| `HealthControllerTest.java` | 測 controller 是否回傳正確 JSON |
| `HealthEndpointIntegrationTest.java` | 啟動 random port server，測真實 HTTP endpoint |
| `CHECKPOINT_L1_SPRING_BOOT_HEALTH_ZH.md` | L1 詳細教學文件 |
| `TEACHING_LOG_ZH.md` | 記錄實作過程、驗證結果與教學提醒 |

## 這一步要完成什麼

這一步只做一件事：

```text
建立一個可以啟動、可以測試、可以回傳 JSON 的 Spring Boot backend。
```

完成後，學生應該可以打開：

```text
GET http://localhost:8080/api/health
```

看到：

```json
{
  "status": "ok",
  "service": "financial-nl2sql-agent-lite-api",
  "checkpoint": "L1"
}
```

## 為什麼第一步只做 health API

這個專案最後會有：

```text
自然語言問題
OpenAI SQL generator
SQL validator
H2 database
JdbcTemplate query execution
result table/chart
query history
```

但如果第一步就全部加進來，學生一出錯會分不清楚是：

```text
Spring Boot 沒啟動
API route 寫錯
DB schema 沒載入
SQL 錯
OpenAI key 錯
前端 fetch 錯
```

所以第一步只建立最小 request path：

```text
Browser or curl
    -> Spring Boot server
    -> HealthController
    -> JSON response
```

這條路徑穩定後，後面每一步都只是往 server 裡面加一層能力。

## 目前專案位置

```text
C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite
```

這是一個獨立專案，不會碰到完整版：

```text
C:\Users\yuyuk\OneDrive\Desktop\personal\interview\intern\governed-nl2sql-agent
```

## 目前檔案結構

```text
financial-nl2sql-agent-lite/
  .mvn/
    wrapper/
      maven-wrapper.properties
  docs/
    CHECKPOINT_L1_SPRING_BOOT_HEALTH_ZH.md
  src/
    main/
      java/
        com/example/financialnl2sql/
          FinancialNl2SqlAgentLiteApplication.java
          controller/
            HealthController.java
          model/
            HealthResponse.java
      resources/
        application.properties
    test/
      java/
        com/example/financialnl2sql/
          controller/
            HealthControllerTest.java
  .gitignore
  CHECKPOINTS.md
  README.md
  mvnw.cmd
  pom.xml
```

## 每個檔案的詳細說明

### `pom.xml`

這是 Maven project config。

目前只放最小依賴：

```text
spring-boot-starter-web
spring-boot-starter-test
```

Java 版本設定為：

```text
Java 17
```

原因：

```text
Spring Boot 3 支援 Java 17。
Java 17 在學生環境、公司環境、CI 環境都更常見。
這台電腦的 Maven Wrapper 實際使用 Microsoft JDK 17，所以專案用 Java 17 最穩。
```

為什麼現在不放 H2、JdbcTemplate、OpenAI？

```text
因為 L1 只驗證 backend 可以啟動與回 JSON。
資料庫和 AI 會在後續 checkpoint 分開加入，學生比較容易 debug。
```

如果沒有 `pom.xml`，Maven 不知道：

```text
這是什麼 Java 專案
要用哪個 Spring Boot 版本
要下載哪些 dependency
要怎麼跑 test
要怎麼啟動 Spring Boot
```

### `mvnw.cmd`

這是 Maven Wrapper。

學生不需要先安裝全域 Maven，只要在 Windows PowerShell 執行：

```powershell
.\mvnw.cmd test
```

為什麼這對教學重要？

```text
因為每個學生的電腦環境不同。
Maven Wrapper 可以讓大家用同一個 Maven 版本，降低環境問題。
```

### `FinancialNl2SqlAgentLiteApplication.java`

這是 Spring Boot 的入口。

重要程式碼：

```java
@SpringBootApplication
public class FinancialNl2SqlAgentLiteApplication {
    public static void main(String[] args) {
        SpringApplication.run(FinancialNl2SqlAgentLiteApplication.class, args);
    }
}
```

你可以這樣教：

```text
Java application 從 main 方法開始。
SpringApplication.run 會啟動 embedded web server。
之後 controller 才能接 HTTP request。
```

### `HealthController.java`

這是第一個 REST API controller。

重要程式碼：

```java
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("ok", "financial-nl2sql-agent-lite-api", "L1");
    }
}
```

你可以這樣教：

```text
@RestController 告訴 Spring：這個 class 會處理 HTTP request。
@RequestMapping("/api") 表示這個 controller 底下的 route 都從 /api 開始。
@GetMapping("/health") 表示 GET /api/health 會進到 health() method。
return object 時，Spring Boot 會自動把 Java object 轉成 JSON。
```

### `HealthResponse.java`

這是一個 Java record，用來定義 API response shape。

```java
public record HealthResponse(
        String status,
        String service,
        String checkpoint
) {
}
```

為什麼不用 `Map<String, Object>`？

```text
record 比 Map 更清楚。
學生可以看到 API 回傳欄位有哪些。
之後做 AskResponse、QueryHistoryResponse 時，也會用同樣模式。
```

### `application.properties`

目前只有：

```properties
spring.application.name=financial-nl2sql-agent-lite
server.port=8080
```

你可以這樣教：

```text
application.properties 是 Spring Boot 的設定檔。
server.port=8080 代表 backend 啟動在 localhost:8080。
```

### `HealthControllerTest.java`

這是第一個自動化測試。

它驗證 controller layer：

```text
GET /api/health status code 是 200
JSON status 是 ok
JSON service 是 financial-nl2sql-agent-lite-api
JSON checkpoint 是 L1
```

### `HealthEndpointIntegrationTest.java`

這是第二個測試。

它會真的啟動 Spring Boot embedded server，但使用 random port，所以不會跟本機其他專案搶 `8080`。

它驗證：

```text
HTTP request 真的可以打到 /api/health
response body 可以轉成 HealthResponse
service name 確認是 Lite 專案，不是舊專案
```

為什麼第一步就加 test？

```text
因為這個專案是給學生放履歷的。
從第一天就建立「不是只會 demo，也會驗證行為」的習慣。
```

## 如何執行

打開 PowerShell：

```powershell
cd 'C:\Users\yuyuk\OneDrive\Documents\Student project\financial-nl2sql-agent-lite'
```

先跑測試：

```powershell
.\mvnw.cmd test
```

預期結果：

```text
BUILD SUCCESS
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

## 常見錯誤

### 錯誤 1：`mvn` 指令找不到

這是正常的，因為學生不一定有安裝全域 Maven。

請使用 Maven Wrapper：

```powershell
.\mvnw.cmd test
```

### 錯誤 2：`8080` 被其他專案占用

如果打開 `http://localhost:8080/api/health` 看到的 service 不是：

```text
financial-nl2sql-agent-lite-api
```

代表你可能打到其他正在跑的 Spring Boot 專案。

改用：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

然後打開：

```text
http://localhost:18080/api/health
```

再啟動 server：

```powershell
.\mvnw.cmd spring-boot:run
```

預期會看到類似：

```text
Tomcat started on port 8080
Started FinancialNl2SqlAgentLiteApplication
```

再打開瀏覽器：

```text
http://localhost:8080/api/health
```

預期看到：

```json
{"status":"ok","service":"financial-nl2sql-agent-lite-api","checkpoint":"L1"}
```

如果你看到的 service 不是：

```text
financial-nl2sql-agent-lite-api
```

代表 `8080` 可能已經被另一個舊專案佔用。

這時可以改用另一個 port：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=18080"
```

然後打開：

```text
http://localhost:18080/api/health
```

## 上課時可以怎麼講

你可以照這個順序講：

1. 我們先不做 AI，因為 AI 只是 backend 的其中一層能力。
2. 我們先證明 backend server 可以接 request。
3. `/api/health` 是很多真實服務都會有的 health check。
4. 之後 DB、OpenAI、SQL validator 都會接在 Spring Boot server 裡。
5. 前端永遠不直接碰 DB，也不直接拿 OpenAI key。

## 這一步不要做什麼

不要在 L1 加：

```text
H2 database
schema.sql
OpenAI key
SQL validator
HTML UI
chart
query history
```

原因：

```text
這些功能都重要，但不是第一個概念。
L1 的完成標準是學生能清楚說出：
HTTP request 如何進入 Spring Boot controller，並回傳 JSON。
```

## Bar Raiser Review

這一步的範圍是對的。

重要原因：

```text
Checkpoint L1 建立的是教學地基，不是產品功能。
如果學生連 Spring Boot route、JSON response、test 都沒弄清楚，後面加 AI 只會變成 copy-paste。
```

目前有三個好的決策：

```text
1. 只保留 spring-boot-starter-web 和 test dependency。
2. 用 typed HealthResponse，不用 Map。
3. 第一個 endpoint 就有 controller test。
```

目前刻意沒做的東西也合理：

```text
DB 留到 L2。
Data Catalog 留到 L3。
Ask API 留到 L4。
SQL Validator 留到 L5。
OpenAI 留到 L6。
```

L1 完成後，學生應該能回答：

```text
Spring Boot app 從哪裡啟動？
Controller 是什麼？
GET /api/health 對應到哪個 method？
Java object 為什麼會變成 JSON？
為什麼要先跑 test？
```
