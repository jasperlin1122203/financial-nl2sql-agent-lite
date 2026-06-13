# Reference：L4 UNSUPPORTED vs L5 REJECTED

這份 reference 是給老師上課時快速查閱用。

如果學生問：

```text
L4 不是已經有 unsupported 了嗎？
那 L5 rejected 到底差在哪？
```

可以直接用這份回答。

## 一句話差別

```text
UNSUPPORTED = 問題層級擋下來，因為系統目前不會回答這類問題。
REJECTED    = SQL 層級擋下來，因為已產生的 SQL 不安全，不能執行。
```

## 對照表

| 項目 | L4 UNSUPPORTED | L5 REJECTED |
|---|---|---|
| 擋在哪一層 | 自然語言問題層 | SQL 安全層 |
| 發生時間 | SQL 產生之前 | SQL 產生之後、DB 執行之前 |
| 代表意思 | 沒有對應 rule，不知道怎麼回答 | 有 SQL，但 SQL 不安全 |
| SQL 欄位 | `null` | 可能有 SQL |
| 是否查 DB | 不會 | 不會 |
| 主要負責類別 | `RuleBasedSqlGenerator` | `SqlValidator` |
| 主要保護什麼 | 避免亂回答不支援問題 | 避免危險 SQL 進 database |
| 主要價值 | 能力邊界 | 安全邊界 |

## Flow 位置

完整流程：

```text
User question
-> RuleBasedSqlGenerator
   -> 找不到 rule：UNSUPPORTED
   -> 找到 rule：產生 SQL
-> SqlValidator
   -> SQL 不安全：REJECTED
   -> SQL 安全：QueryExecutionService 執行 SQL
```

換句話說：

```text
UNSUPPORTED 發生在「還沒有 SQL」的時候。
REJECTED 發生在「已經有 SQL，但還沒執行」的時候。
```

## L4 UNSUPPORTED 範例

使用者問題：

```text
predict which stock will definitely go up tomorrow
```

L4 的 rule-based generator 找不到對應 rule。

回應概念：

```json
{
  "status": "UNSUPPORTED",
  "checkpoint": "L4",
  "intent": "unsupported",
  "sql": null,
  "rowCount": 0,
  "data": [],
  "message": "目前 L4 只支援營收、本益比/成長、sector 平均本益比、總經指標這幾類問題。"
}
```

教學說法：

```text
這不是安全問題，而是能力問題。
系統目前沒有這類問題的 rule，所以不產生 SQL。
```

## L5 REJECTED 範例

危險 SQL：

```sql
DROP TABLE companies
```

或：

```sql
SELECT * FROM companies; DROP TABLE companies
```

L5 的 `SqlValidator` 會拒絕。

回應概念：

```json
{
  "status": "REJECTED",
  "checkpoint": "L5",
  "sql": "SELECT * FROM companies; DROP TABLE companies",
  "rowCount": 0,
  "data": [],
  "message": "只允許單一 SQL statement，不允許用分號串接第二段指令。"
}
```

教學說法：

```text
這不是能力問題，而是安全問題。
系統已經有 SQL，但這段 SQL 不能安全執行，所以在進 database 前被擋下。
```

## 為什麼 L5 現在看起來比較少出現 REJECTED

目前 L5 的 SQL 仍然來自後端固定模板：

```text
RuleBasedSqlGenerator
```

這些 SQL 是我們自己寫的，所以大多數情況會通過 validator。

L5 的真正價值是為了 L6：

```text
OpenAI 會開始產生 SQL。
AI 產生的 SQL 不能直接執行。
所以 L5 先建立 SqlValidator。
```

## 老師可以這樣回答學生

短版回答：

```text
L4 的 unsupported 是「我不會回答這個問題」。
L5 的 rejected 是「我有 SQL，但這段 SQL 不安全，所以不能執行」。
```

稍微完整的回答：

```text
L4 是能力邊界，判斷這個自然語言問題有沒有對應 rule。
L5 是安全邊界，判斷產生出來的 SQL 能不能進 database。
等 L6 接 OpenAI 後，這個差別會更重要，因為模型可能產生看起來合理但其實危險的 SQL。
```

面試導向回答：

```text
I separated capability failure from safety failure.
UNSUPPORTED means the agent cannot map the user question to a supported intent.
REJECTED means SQL was generated, but deterministic backend validation blocked it before database execution.
This separation makes the system easier to debug, safer to extend, and ready for LLM-generated SQL.
```

## 對應程式碼

L4 問題層級判斷：

```text
L4-rule-based-nl2sql/src/main/java/com/example/financialnl2sql/service/RuleBasedSqlGenerator.java
```

L5 SQL 安全檢查：

```text
L5-sql-validator/src/main/java/com/example/financialnl2sql/service/SqlValidator.java
```

L5 主流程串接：

```text
L5-sql-validator/src/main/java/com/example/financialnl2sql/service/Nl2SqlService.java
```

L5 教學用 validator endpoint：

```text
L5-sql-validator/src/main/java/com/example/financialnl2sql/controller/SqlValidationController.java
```

## Bar Raiser Note

這兩個狀態不應該合併。

如果全部都回 `ERROR` 或全部都回 `UNSUPPORTED`，會有兩個問題：

```text
debug 不清楚：不知道是問題不支援，還是 SQL 不安全。
產品語意不清楚：使用者不知道系統是「不會答」還是「拒絕執行」。
安全審查不清楚：未來接 OpenAI 時，不知道哪些案例是模型能力問題，哪些案例是安全阻擋。
```

保留 `UNSUPPORTED` 和 `REJECTED` 是比較好的 API 設計。
