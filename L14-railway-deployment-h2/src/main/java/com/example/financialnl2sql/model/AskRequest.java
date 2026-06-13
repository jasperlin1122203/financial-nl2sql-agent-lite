package com.example.financialnl2sql.model;

/**
 * POST /api/ask 的 request body。
 *
 * <p>L4 開始讓使用者輸入自然語言問題。這裡先只收一個 question，
 * 後續 checkpoint 如果要加 user id、session id、圖表偏好，也會從
 * request model 擴充。</p>
 *
 * @param question 使用者用白話文輸入的金融分析問題
 */
public record AskRequest(
        String question
) {
}
