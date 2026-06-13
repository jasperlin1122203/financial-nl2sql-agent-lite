package com.example.financialnl2sql.model;

import java.util.List;

/**
 * mini eval set 的單一測試案例。
 *
 * <p>一個 eval case 可以是自然語言問題，也可以是直接測 SQL validator
 * 的 raw SQL。這樣學生可以分辨兩種品質檢查：</p>
 *
 * <p>1. NL2SQL quality：白話問題是否被轉成正確 SQL。<br>
 * 2. SQL validation safety：危險 SQL 是否被擋下。</p>
 *
 * @param id 測試案例 id，方便在報告裡定位失敗案例
 * @param category NL2SQL 或 SQL_VALIDATION
 * @param question 自然語言問題；SQL_VALIDATION 案例可以是說明文字
 * @param sqlUnderTest 如果不為 null，代表這個 case 直接測 validator，不走 generator
 * @param expectedStatus 預期狀態，例如 SUCCESS、UNSUPPORTED、REJECTED、ERROR
 * @param expectedIntent 預期 intent；validator-only case 可以是 null
 * @param requiredSqlFragments 產生的 SQL 必須包含哪些片段
 * @param forbiddenSqlFragments 產生的 SQL 不應該包含哪些片段
 * @param expectedRetrievedTables retrieval 應該找出的資料表；空陣列代表不檢查
 * @param expectedGlossaryTerms retrieval 應該找出的 glossary terms；空陣列代表不檢查
 * @param expectedClarificationOptions L12 反問時應該出現的選項 label；空陣列代表不檢查
 * @param minRowCount SUCCESS 案例預期至少幾列資料
 */
public record EvalCase(
        String id,
        String category,
        String question,
        String sqlUnderTest,
        String expectedStatus,
        String expectedIntent,
        List<String> requiredSqlFragments,
        List<String> forbiddenSqlFragments,
        List<String> expectedRetrievedTables,
        List<String> expectedGlossaryTerms,
        List<String> expectedClarificationOptions,
        int minRowCount
) {
}
