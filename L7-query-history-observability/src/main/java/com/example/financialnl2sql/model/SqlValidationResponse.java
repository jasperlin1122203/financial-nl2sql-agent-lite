package com.example.financialnl2sql.model;

/**
 * POST /api/sql/validate 的 response body。
 *
 * <p>這個 response 只描述 SQL 是否通過安全檢查，不包含查詢結果。
 * 這是刻意的：validate endpoint 不能執行 raw SQL，否則會模糊安全邊界。</p>
 *
 * @param checkpoint 引入這個 API 的教學 checkpoint
 * @param safe SQL 是否通過安全檢查
 * @param reason 通過或拒絕的原因
 */
public record SqlValidationResponse(
        String checkpoint,
        boolean safe,
        String reason
) {
}
