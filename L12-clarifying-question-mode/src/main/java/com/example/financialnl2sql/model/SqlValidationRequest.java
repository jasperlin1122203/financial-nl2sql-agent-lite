package com.example.financialnl2sql.model;

/**
 * POST /api/sql/validate 的 request body。
 *
 * <p>這是 L5 的教學用 request model。它讓學生可以用 Postman 直接送一段 SQL，
 * 觀察 validator 會允許或拒絕，但不會真的執行 SQL。</p>
 *
 * @param sql 要被檢查的 SQL
 */
public record SqlValidationRequest(
        String sql
) {
}
