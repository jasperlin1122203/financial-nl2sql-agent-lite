package com.example.financialnl2sql.model;

import java.util.List;

/**
 * 一次自然語言問題對應到的 retrieved context。
 *
 * <p>這個 lite 版本的 RAG-lite 不用 vector DB，而是先用 deterministic retriever
 * 找出相關 schema 和 glossary。這個 record 就是 retrieval 的結果。</p>
 *
 * @param checkpoint 引入 retrieved context 的 checkpoint
 * @param question 原始使用者問題
 * @param tables 被挑中的資料表
 * @param glossaryTerms 被挑中的 business glossary terms
 */
public record RetrievedContext(
        String checkpoint,
        String question,
        List<RetrievedTable> tables,
        List<GlossaryTerm> glossaryTerms
) {
    public List<String> tableNames() {
        return tables.stream().map(RetrievedTable::tableName).toList();
    }

    public List<String> glossaryTermNames() {
        return glossaryTerms.stream().map(GlossaryTerm::term).toList();
    }
}
