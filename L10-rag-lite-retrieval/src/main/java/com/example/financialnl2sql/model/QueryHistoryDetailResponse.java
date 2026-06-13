package com.example.financialnl2sql.model;

/**
 * GET /api/query-history/{id} 的回應模型。
 *
 * @param status API 狀態
 * @param checkpoint 引入 query history 的教學 checkpoint
 * @param entry 單筆 query history 紀錄
 */
public record QueryHistoryDetailResponse(
        String status,
        String checkpoint,
        QueryHistoryEntry entry
) {
}
