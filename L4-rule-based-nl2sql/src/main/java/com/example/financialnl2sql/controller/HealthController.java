package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.HealthResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用來確認後端伺服器是否有正常啟動的小型控制器。
 *
 * <p>控制器的責任：接收 HTTP 請求、呼叫需要的應用程式邏輯，
 * 並回傳 API 回應。這個端點應該保持簡單，因為學生不確定
 * 伺服器是否有跑起來時，第一個會先檢查它。</p>
 */
@RestController
@RequestMapping(value = "/api", produces = "application/json;charset=UTF-8")
public class HealthController {

    /**
     * 健康檢查端點。
     *
     * <p>GET /api/health 只證明網頁伺服器可以被打到。它不能證明
     * 資料庫已經載入；L2 會用 GET /api/db/summary 驗證資料庫。</p>
     */
    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("ok", "financial-nl2sql-agent-lite-api", "L1");
    }
}
