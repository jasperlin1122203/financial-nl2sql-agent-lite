package com.example.financialnl2sql.model;

import java.util.List;

/**
 * GET /api/query-history 的回應模型。
 *
 * @param status API 狀態
 * @param checkpoint 引入 query history 的教學 checkpoint
 * @param count 這次回傳幾筆紀錄
 * @param entries 最近查詢紀錄
 */
public record QueryHistoryListResponse(
        String status,
        String checkpoint,
        int count,
        List<QueryHistoryEntry> entries
) {
}
