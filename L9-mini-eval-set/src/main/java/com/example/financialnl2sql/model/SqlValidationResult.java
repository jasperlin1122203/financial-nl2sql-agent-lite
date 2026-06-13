package com.example.financialnl2sql.model;

/**
 * SQL Validator 的驗證結果。
 *
 * <p>L5 開始建立安全閘門。Validator 不應該只回傳 true/false，
 * 因為如果 SQL 被拒絕，API 需要清楚告訴使用者或老師「為什麼被拒絕」。</p>
 *
 * @param safe SQL 是否通過安全檢查
 * @param reason 通過或拒絕的原因
 */
public record SqlValidationResult(
        boolean safe,
        String reason
) {

    public static SqlValidationResult passed() {
        return new SqlValidationResult(true, "SQL 通過安全檢查。");
    }

    public static SqlValidationResult unsafe(String reason) {
        return new SqlValidationResult(false, reason);
    }
}
