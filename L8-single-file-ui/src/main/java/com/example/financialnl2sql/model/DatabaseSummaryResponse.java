package com.example.financialnl2sql.model;

import java.util.List;

/**
 * GET /api/db/summary 的 API 回應模型。
 *
 * <p>這是 DatabaseSummaryController 回傳的最外層 JSON 結構。
 * 使用明確型別會讓 API contract 對學生更清楚，也比回傳泛型 map
 * 更容易測試。</p>
 *
 * @param status 給程式判斷用的簡單狀態，例如 "ok"
 * @param checkpoint 引入這個 API 的教學 checkpoint
 * @param tables 每張後端允許的金融資料表資料筆數
 */
public record DatabaseSummaryResponse(
        String status,
        String checkpoint,
        List<TableCount> tables
) {
}
