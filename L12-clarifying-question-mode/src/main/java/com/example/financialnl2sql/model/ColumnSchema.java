package com.example.financialnl2sql.model;

/**
 * 單一資料欄位的 catalog 資訊。
 *
 * <p>這個 model 是給前端、使用者、以及後續 LLM prompt 使用的。
 * 它不只回傳欄位名稱，也回傳型別、是否可為 null、以及中文描述，
 * 讓非技術使用者比較知道可以問什麼。</p>
 *
 * @param columnName 資料庫欄位名稱
 * @param dataType 資料庫欄位型別，例如 BIGINT、DATE、NUMERIC
 * @param nullable 這個欄位是否允許 null
 * @param description 給使用者看的欄位說明
 */
public record ColumnSchema(
        String columnName,
        String dataType,
        boolean nullable,
        String description
) {
}
