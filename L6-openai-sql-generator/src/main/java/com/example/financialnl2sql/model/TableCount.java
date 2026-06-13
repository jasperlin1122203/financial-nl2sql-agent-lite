package com.example.financialnl2sql.model;

/**
 * 單一資料庫資料表的資料筆數。
 *
 * <p>這個小 model 會被放在 DatabaseSummaryResponse 裡。它讓 API
 * 可以回傳可預期的 JSON 陣列，例如：
 * {@code {"tableName":"companies","rowCount":12}}.</p>
 *
 * @param tableName 資料庫資料表名稱
 * @param rowCount 這張資料表目前載入的資料筆數
 */
public record TableCount(
        String tableName,
        long rowCount
) {
}
