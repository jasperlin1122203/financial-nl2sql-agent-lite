package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.EvalRunResponse;
import com.example.financialnl2sql.service.EvalService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * L14 的 mini eval API。
 *
 * <p>這個 controller 讓老師和學生可以用 Postman 或 browser UI 一鍵執行
 * 固定 eval set，檢查目前 NL2SQL pipeline 是否仍然符合預期。</p>
 */
@RestController
@RequestMapping(value = "/api/evals", produces = "application/json;charset=UTF-8")
public class EvalController {

    private final EvalService evalService;

    public EvalController(EvalService evalService) {
        this.evalService = evalService;
    }

    /**
     * 執行內建 mini eval set。
     *
     * <p>L14 的 eval 預設使用 deterministic rule-based generator，不會呼叫 OpenAI。
     * 這讓課堂和 CI 結果穩定，也避免消耗 API quota。</p>
     */
    @PostMapping("/run")
    public EvalRunResponse run() {
        return evalService.runDefaultEval();
    }
}

