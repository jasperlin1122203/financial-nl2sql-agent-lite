package com.example.financialnl2sql.model;

/**
 * L12 Clarifying Question Mode 回傳給使用者的單一選項。
 *
 * @param label UI 顯示的短標籤
 * @param metric 這個選項代表的分析指標
 * @param refinedQuestion 使用者點選後可以送回 /api/ask 的明確問題
 * @param description 給學生和使用者看的說明
 */
public record ClarificationOption(
        String label,
        String metric,
        String refinedQuestion,
        String description
) {
}
