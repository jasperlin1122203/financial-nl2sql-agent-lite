package com.example.financialnl2sql.model;

import java.util.List;

/**
 * L12 Clarifying Question Mode 的 structured payload。
 *
 * <p>不要只把反問文字塞進 message，因為 UI、history、eval 都需要讀懂
 * agent 為什麼停下來，以及使用者下一步可以選哪些明確問題。</p>
 *
 * @param question 要反問使用者的問題
 * @param reason 為什麼需要反問
 * @param options 可供使用者選擇的明確化問題
 */
public record ClarificationPrompt(
        String question,
        String reason,
        List<ClarificationOption> options
) {
}
