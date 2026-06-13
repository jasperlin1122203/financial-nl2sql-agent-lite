package com.example.financialnl2sql.model;

import java.util.List;

/**
 * GET /api/schema 的 API 回應模型。
 *
 * <p>這是 Data Catalog API 的最外層 JSON 結構。它讓使用者知道目前
 * 可以查哪些金融資料表，也讓後續 NL2SQL 流程可以共用同一份 schema
 * 資訊。</p>
 *
 * @param status 給程式判斷用的簡單狀態，例如 "ok"
 * @param checkpoint 引入這個 API 的教學 checkpoint
 * @param tables 後端允許公開給使用者查看的資料表 catalog
 */
public record SchemaCatalogResponse(
        String status,
        String checkpoint,
        List<TableSchema> tables
) {
}
