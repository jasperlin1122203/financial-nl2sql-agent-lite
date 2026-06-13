package com.example.financialnl2sql.model;

import java.util.Map;

/**
 * L14 新增的 agent trace step。
 *
 * <p>每一筆 step 代表 NL2SQL agent pipeline 中的一個決策或動作。
 * 前端可以用這個 model 把「系統怎麼從自然語言走到 SQL 結果」清楚展示出來。</p>
 *
 * @param step pipeline 階段，例如 retrieval、sql_generation、validation
 * @param status 這個階段的結果，例如 completed、skipped、blocked、failed
 * @param summary 給使用者看的短說明
 * @param details 給學生 debug 用的結構化細節
 */
public record AgentTraceStep(
        String step,
        String status,
        String summary,
        Map<String, Object> details
) {
}

