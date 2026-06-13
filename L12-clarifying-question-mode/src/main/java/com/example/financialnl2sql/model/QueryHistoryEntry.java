package com.example.financialnl2sql.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * query_history table 對外回傳的單筆紀錄。
 *
 * <p>這個 record 同時用在 list 和 detail API。L7 的目標是讓學生能看到
 * AI agent 每一步產生了什麼，而不是只看到最後查詢結果。</p>
 *
 * @param id query_history 主鍵
 * @param question 使用者原始問題
 * @param status 最終狀態，例如 SUCCESS、UNSUPPORTED、REJECTED、ERROR
 * @param generatorSource SQL 來源，例如 openai、rule-based-fallback、test-generator
 * @param intent generator 判斷出的查詢意圖
 * @param sql generator 產生的候選 SQL；不支援時可能是 null
 * @param retrievedTables 記錄這次 retrieval 挑中的資料表名稱
 * @param retrievedGlossaryTerms 記錄這次 retrieval 挑中的 glossary terms
 * @param clarificationQuestion L12 記錄 agent 反問使用者的問題
 * @param clarificationOptions L12 記錄可供使用者選擇的明確化問題
 * @param safe SQL validator 的判斷；UNSUPPORTED 時可能是 null
 * @param validationReason validator 回傳的理由
 * @param rowCount 成功查詢時的資料列數
 * @param errorMessage 執行例外或外部錯誤訊息；成功時通常是 null
 * @param createdAt 紀錄建立時間
 */
public record QueryHistoryEntry(
        Long id,
        String question,
        String status,
        String generatorSource,
        String intent,
        String sql,
        List<String> retrievedTables,
        List<String> retrievedGlossaryTerms,
        String clarificationQuestion,
        List<String> clarificationOptions,
        Boolean safe,
        String validationReason,
        int rowCount,
        String errorMessage,
        LocalDateTime createdAt
) {
}
