package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.AskRequest;
import com.example.financialnl2sql.model.AskResponse;
import com.example.financialnl2sql.service.Nl2SqlService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 接收自然語言問題的 REST 控制器。
 *
 * <p>L4 開始出現第一個「像產品」的 API：使用者送出一個問題，
 * 後端回傳 SQL 和資料。控制器仍然保持很薄，只負責 HTTP request/response，
 * 真正的 NL2SQL 流程交給 Nl2SqlService。</p>
 */
@RestController
@RequestMapping(value = "/api", produces = "application/json;charset=UTF-8")
public class AskController {

    private final Nl2SqlService nl2SqlService;

    public AskController(Nl2SqlService nl2SqlService) {
        this.nl2SqlService = nl2SqlService;
    }

    /**
     * 接收使用者問題並回傳查詢結果。
     *
     * <p>L7 已經把 OpenAI、fallback、SQL validation、query history 都包在
     * Nl2SqlService。Controller 仍然不需要知道細節，這是分層設計的價值。</p>
     */
    @PostMapping("/ask")
    public AskResponse ask(@RequestBody AskRequest request) {
        return nl2SqlService.ask(request.question());
    }
}
