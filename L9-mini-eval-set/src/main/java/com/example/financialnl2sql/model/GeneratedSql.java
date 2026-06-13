package com.example.financialnl2sql.model;

/**
 * SQL generator 的輸出。
 *
 * <p>L4 使用 rule-based generator，所以 SQL 是後端固定產生的。
 * 後續 L6 換成 OpenAI generator 時，也可以沿用類似的輸出結構。</p>
 *
 * @param supported 是否支援這個問題
 * @param intent 問題被分類成哪一種查詢意圖
 * @param sql 要執行的 SQL；不支援時為 null
 * @param message 給使用者或老師看的說明
 * @param source SQL 來源，例如 openai、rule-based、rule-based-fallback
 */
public record GeneratedSql(
        boolean supported,
        String intent,
        String sql,
        String message,
        String source
) {

    public static GeneratedSql unsupported(String message) {
        return new GeneratedSql(false, "unsupported", null, message, "rule-based");
    }

    public static GeneratedSql unsupported(String message, String source) {
        return new GeneratedSql(false, "unsupported", null, message, source);
    }
}
