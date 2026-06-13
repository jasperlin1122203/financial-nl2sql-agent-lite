package com.example.financialnl2sql.model;

import java.util.List;

/**
 * RAG-lite retrieval 後挑中的資料表。
 *
 * @param tableName 資料表名稱
 * @param reason 為什麼這個問題需要這張表
 * @param columns 這張表的欄位 metadata
 */
public record RetrievedTable(
        String tableName,
        String reason,
        List<ColumnSchema> columns
) {
}
