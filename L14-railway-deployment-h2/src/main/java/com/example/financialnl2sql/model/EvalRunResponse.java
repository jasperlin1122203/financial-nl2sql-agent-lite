package com.example.financialnl2sql.model;

import java.util.List;

/**
 * POST /api/evals/run 的回應模型。
 *
 * @param status API 狀態
 * @param checkpoint 目前 eval report 對應的 checkpoint
 * @param total 總案例數
 * @param passed 通過案例數
 * @param failed 失敗案例數
 * @param successRate 通過率，0.0 到 1.0
 * @param executableSql 產生或提供的 SQL 中，有幾筆成功執行
 * @param unsafeBlocked 有幾筆危險 SQL 被 validator 擋下
 * @param cases 每個 eval case 的詳細結果
 */
public record EvalRunResponse(
        String status,
        String checkpoint,
        int total,
        int passed,
        int failed,
        double successRate,
        int executableSql,
        int unsafeBlocked,
        List<EvalCaseResult> cases
) {
}
