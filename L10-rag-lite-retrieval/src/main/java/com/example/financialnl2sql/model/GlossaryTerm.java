package com.example.financialnl2sql.model;

import java.util.List;

/**
 * L10 RAG-lite 使用的 business glossary term。
 *
 * <p>這不是向量資料庫，也不是 embeddings。它是教學版 glossary：
 * 把金融分析常見詞彙、業務定義、SQL hint 和相關資料表明確寫下來。</p>
 *
 * @param term 使用者可能會問到的業務詞彙
 * @param definition 給 LLM 和學生看的業務定義
 * @param sqlHint 產生 SQL 時可參考的條件或欄位提示
 * @param keywords 用來做 deterministic keyword retrieval 的字詞
 * @param relatedTables 這個詞彙通常會用到哪些資料表
 */
public record GlossaryTerm(
        String term,
        String definition,
        String sqlHint,
        List<String> keywords,
        List<String> relatedTables
) {
}
