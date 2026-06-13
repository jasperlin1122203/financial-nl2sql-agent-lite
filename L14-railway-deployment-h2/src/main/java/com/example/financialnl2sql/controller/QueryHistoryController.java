package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.QueryHistoryDetailResponse;
import com.example.financialnl2sql.model.QueryHistoryEntry;
import com.example.financialnl2sql.model.QueryHistoryListResponse;
import com.example.financialnl2sql.service.QueryHistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * L7 的 query history REST controller。
 *
 * <p>這個 controller 讓老師和學生可以從 API 觀察 AI data agent 的執行紀錄。
 * 這比只看 /api/ask 的當下結果更接近真實系統，因為 production AI 系統需要
 * audit trail，才能 debug、評估品質、追查失敗案例。</p>
 */
@RestController
@RequestMapping(value = "/api/query-history", produces = "application/json;charset=UTF-8")
public class QueryHistoryController {

    private final QueryHistoryService queryHistoryService;

    public QueryHistoryController(QueryHistoryService queryHistoryService) {
        this.queryHistoryService = queryHistoryService;
    }

    /**
     * 查詢最近的 query history。
     *
     * <p>limit 預設 20，service 會再做上限保護。</p>
     */
    @GetMapping
    public QueryHistoryListResponse list(@RequestParam(defaultValue = "20") int limit) {
        List<QueryHistoryEntry> entries = queryHistoryService.findRecent(limit);
        return new QueryHistoryListResponse("ok", "L7", entries.size(), entries);
    }

    /**
     * 查詢單筆 query history detail。
     *
     * <p>/api/ask 會在 response 裡回傳 historyId。學生可以拿那個 id
     * 呼叫這個 endpoint，看同一次 request 的完整 debug 資訊。</p>
     */
    @GetMapping("/{id}")
    public ResponseEntity<QueryHistoryDetailResponse> getById(@PathVariable long id) {
        return queryHistoryService.findById(id)
                .map(entry -> ResponseEntity.ok(new QueryHistoryDetailResponse("ok", "L7", entry)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
