package com.example.financialnl2sql.model;

import java.util.List;

/**
 * 單一 eval case 的執行結果。
 *
 * @param id eval case id
 * @param category NL2SQL 或 SQL_VALIDATION
 * @param question 測試問題或測試說明
 * @param expectedStatus 預期狀態
 * @param actualStatus 實際狀態
 * @param passed 是否通過
 * @param intent 實際 intent
 * @param safe SQL validator 判斷；沒有進 validator 時可能是 null
 * @param rowCount 查詢回傳列數
 * @param sql 實際被驗證或執行的 SQL
 * @param retrievedTables retriever 挑中的資料表名稱
 * @param retrievedGlossaryTerms retriever 挑中的 glossary terms
 * @param clarificationOptions L12 反問回傳的選項 label
 * @param issues 失敗原因清單；通過時為空陣列
 */
public record EvalCaseResult(
        String id,
        String category,
        String question,
        String expectedStatus,
        String actualStatus,
        boolean passed,
        String intent,
        Boolean safe,
        int rowCount,
        String sql,
        List<String> retrievedTables,
        List<String> retrievedGlossaryTerms,
        List<String> clarificationOptions,
        List<String> issues
) {
}
