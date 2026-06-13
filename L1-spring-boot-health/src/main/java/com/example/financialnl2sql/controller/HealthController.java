package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.HealthResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用來確認後端伺服器是否有正常啟動的小型控制器。
 *
 * <p>控制器的責任：接收 HTTP 請求、呼叫需要的應用程式邏輯，
 * 並回傳 API 回應。L1 還沒有商業邏輯，所以這個控制器
 * 會直接回傳固定回應。</p>
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    /**
     * 健康檢查端點。
     *
     * <p>GET /api/health 故意保持簡單。在加入資料庫、OpenAI、
     * SQL 驗證之前，學生可以先用這個路由確認 Spring Boot
     * 是否有正確啟動，並且能回傳 JSON。</p>
     */
    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("ok", "financial-nl2sql-agent-lite-api", "L1");
    }
}
