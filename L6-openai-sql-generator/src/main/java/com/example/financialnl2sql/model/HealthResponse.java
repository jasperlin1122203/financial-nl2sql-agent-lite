package com.example.financialnl2sql.model;

/**
 * GET /api/health 的 API 回應模型。
 *
 * <p>Java record 是一種簡潔、不可變的資料載體。控制器回傳這個
 * record 時，Spring Boot 會自動把它轉成 JSON。</p>
 *
 * @param status 給程式判斷用的簡單狀態，例如 "ok"
 * @param service 服務名稱，用來確認是哪個本機應用程式回應
 * @param checkpoint 這個 response 所屬的教學 checkpoint
 */
public record HealthResponse(
        String status,
        String service,
        String checkpoint
) {
}
