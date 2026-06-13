package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.RetrievedContext;
import com.example.financialnl2sql.service.SchemaRetrievalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * L14 RAG-lite retrieval debug controller。
 *
 * <p>這個 endpoint 讓學生可以先看 retrieval 結果，再看 SQL 生成。
 * 教學時這非常重要，因為 RAG 不是魔法，而是一個可觀察的中間步驟。</p>
 */
@RestController
@RequestMapping(value = "/api/retrieval", produces = "application/json;charset=UTF-8")
public class RetrievalController {

    private final SchemaRetrievalService schemaRetrievalService;

    public RetrievalController(SchemaRetrievalService schemaRetrievalService) {
        this.schemaRetrievalService = schemaRetrievalService;
    }

    /**
     * 回傳某個問題會檢索到哪些 schema 和 glossary terms。
     */
    @GetMapping("/context")
    public RetrievedContext context(@RequestParam String question) {
        return schemaRetrievalService.retrieve(question);
    }
}

