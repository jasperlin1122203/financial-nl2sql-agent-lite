package com.example.financialnl2sql.model;

/**
 * GET /api/ai/status 的 response body。
 *
 * <p>這個 API 只回傳安全的設定狀態，不會回傳或暴露 OPENAI_API_KEY。</p>
 *
 * @param checkpoint 引入這個 API 的 checkpoint
 * @param openAiEnabled 是否啟用 OpenAI generator
 * @param openAiConfigured 是否已讀到 OPENAI_API_KEY
 * @param keySource key 來源，只會顯示 environment、.env.local 或 not-configured
 * @param model 目前使用的 OpenAI model
 * @param fallbackBehavior OpenAI 不可用時的 fallback 行為
 */
public record AiStatusResponse(
        String checkpoint,
        boolean openAiEnabled,
        boolean openAiConfigured,
        String keySource,
        String model,
        String fallbackBehavior
) {
}
