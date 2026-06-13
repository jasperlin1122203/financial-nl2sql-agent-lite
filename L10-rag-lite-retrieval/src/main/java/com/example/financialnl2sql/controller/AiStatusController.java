package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.AiStatusResponse;
import com.example.financialnl2sql.service.OpenAiSettings;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顯示 OpenAI 設定狀態的安全 endpoint。
 *
 * <p>學生常常不知道 key 到底有沒有被後端讀到。這個 controller 只回傳
 * true/false、model、key source，不會回傳 key 本身。</p>
 */
@RestController
@RequestMapping(value = "/api/ai", produces = "application/json;charset=UTF-8")
public class AiStatusController {

    private final OpenAiSettings openAiSettings;

    public AiStatusController(OpenAiSettings openAiSettings) {
        this.openAiSettings = openAiSettings;
    }

    @GetMapping("/status")
    public AiStatusResponse status() {
        return new AiStatusResponse(
                "L7",
                openAiSettings.enabled(),
                openAiSettings.hasApiKey(),
                openAiSettings.keySource(),
                openAiSettings.model(),
                "OpenAI unavailable -> rule-based fallback"
        );
    }
}
