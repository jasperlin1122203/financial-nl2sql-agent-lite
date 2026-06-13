package com.example.financialnl2sql.model;

import java.util.List;
import java.util.Map;

/**
 * POST /api/ask 的 API 回應模型。
 *
 * <p>L4 的回應刻意把 question、intent、SQL、rows 都回傳出來。
 * 這是教學設計：學生可以清楚看到自然語言問題如何變成 SQL，
 * SQL 又如何變成查詢結果。</p>
 *
 * @param status SUCCESS、NEEDS_CLARIFICATION、UNSUPPORTED、REJECTED 或 ERROR
 * @param checkpoint 引入這個 API 的教學 checkpoint
 * @param historyId L7 新增的 query history id，可用來查單筆 debug detail
 * @param question 原始使用者問題
 * @param intent rule-based generator 判斷出的意圖
 * @param sql 後端產生並執行的 SQL；不支援的問題會是 null
 * @param rowCount 回傳資料筆數
 * @param data 查詢結果，每個 map 代表一列資料
 * @param message 給使用者或學生看的補充說明
 * @param generatorSource SQL 來源，例如 openai、rule-based、rule-based-fallback
 * @param retrievedContext RAG-lite retrieved schema/glossary context
 * @param clarification L12 新增的反問 payload；只有 NEEDS_CLARIFICATION 狀態會有值
 * @param trace L14 新增的 agent 執行軌跡，用來解釋每一步做了什麼決策
 */
public record AskResponse(
        String status,
        String checkpoint,
        Long historyId,
        String question,
        String intent,
        String sql,
        int rowCount,
        List<Map<String, Object>> data,
        String message,
        String generatorSource,
        RetrievedContext retrievedContext,
        ClarificationPrompt clarification,
        List<AgentTraceStep> trace
) {
}

