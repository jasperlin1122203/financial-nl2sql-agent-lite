package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.SchemaCatalogResponse;
import com.example.financialnl2sql.service.SchemaCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 對外提供 Data Catalog 的 REST 控制器。
 *
 * <p>L3 新增這個 controller，是為了解決一個實際產品問題：
 * 使用者如果不知道有哪些 table 和 column，就不知道可以怎麼問問題。
 * 後續接 OpenAI 時，這份 catalog 也會成為 prompt context。</p>
 */
@RestController
@RequestMapping(value = "/api", produces = "application/json;charset=UTF-8")
public class SchemaCatalogController {

    private final SchemaCatalogService schemaCatalogService;

    public SchemaCatalogController(SchemaCatalogService schemaCatalogService) {
        this.schemaCatalogService = schemaCatalogService;
    }

    /**
     * 回傳目前可查詢的金融資料表與欄位。
     *
     * <p>GET /api/schema 是 read-only API。它只描述資料庫結構，不執行
     * 使用者查詢，也不產生 SQL。</p>
     */
    @GetMapping("/schema")
    public SchemaCatalogResponse schema() {
        return schemaCatalogService.getCatalog();
    }
}
