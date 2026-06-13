package com.example.financialnl2sql.model;

import java.util.List;

/**
 * 單一資料表的 catalog 資訊。
 *
 * <p>一張 table schema 包含資料表名稱、業務說明，以及欄位清單。
 * L3 先把它做成 API response；後續 L6 接 OpenAI 時，同一份 catalog
 * 也可以整理進 prompt，讓模型知道哪些 table 和 column 可以使用。</p>
 *
 * @param tableName 資料庫資料表名稱
 * @param description 給使用者看的資料表說明
 * @param columns 這張資料表底下的欄位資訊
 */
public record TableSchema(
        String tableName,
        String description,
        List<ColumnSchema> columns
) {
}
