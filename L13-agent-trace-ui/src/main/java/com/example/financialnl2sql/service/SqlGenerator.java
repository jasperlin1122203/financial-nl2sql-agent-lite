package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.GeneratedSql;

/**
 * NL2SQL generator 的共同介面。
 *
 * <p>L7 加這個介面不是為了抽象而抽象，而是為了讓 orchestration
 * service 不需要綁死在 HybridSqlGenerator。正式執行時使用 OpenAI + fallback，
 * 測試時可以換成固定輸出的測試 generator，驗證 REJECTED、ERROR 等路徑。</p>
 */
public interface SqlGenerator {

    /**
     * 把自然語言問題轉成候選 SQL。
     *
     * <p>注意：這裡產生的 SQL 只是 candidate。能不能執行，仍然要交給
     * SqlValidator 判斷。</p>
     */
    GeneratedSql generate(String question);
}
