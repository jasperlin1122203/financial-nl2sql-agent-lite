package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.DatabaseSummaryResponse;
import com.example.financialnl2sql.service.DatabaseSummaryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用來做資料庫層級教學驗證的 REST 控制器。
 *
 * <p>控制器層的原則：HTTP 相關的事情留在這裡，真正的工作交給
 * 服務類別。這樣專案長大後比較容易解釋：控制器負責路由，
 * 服務類別負責應用程式邏輯。</p>
 */
@RestController
@RequestMapping(value = "/api/db", produces = "application/json;charset=UTF-8")
public class DatabaseSummaryController {

    private final DatabaseSummaryService databaseSummaryService;

    /**
     * 建構子注入會請 Spring 提供 DatabaseSummaryService。
     *
     * <p>這裡不使用欄位注入，因為建構子注入可以讓學生
     * 清楚看到這個類別依賴什麼物件，後續寫測試也比較容易。</p>
     */
    public DatabaseSummaryController(DatabaseSummaryService databaseSummaryService) {
        this.databaseSummaryService = databaseSummaryService;
    }

    /**
     * 回傳目前已知金融資料表的資料筆數。
     *
     * <p>這個端點是教學用 checkpoint。如果 /api/health 可以成功，
     * 但這個端點失敗，代表網頁伺服器本身沒壞，問題比較可能在
     * 資料來源、schema.sql、data.sql，或 JdbcTemplate wiring。</p>
     */
    @GetMapping("/summary")
    public DatabaseSummaryResponse summary() {
        return databaseSummaryService.getSummary();
    }
}
