package com.example.financialnl2sql.service;

/**
 * 呼叫文字模型的最小介面。
 *
 * <p>L6 使用這個介面隔離 OpenAI HTTP 呼叫。測試時可以用 fake client，
 * 不需要真的打 OpenAI API，也不會消耗額度。</p>
 */
public interface ResponsesClient {

    String createResponse(String instructions, String input);
}
