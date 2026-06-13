package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.ClarificationOption;
import com.example.financialnl2sql.model.ClarificationPrompt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * L12 的 clarification detector。
 *
 * <p>這個 service 負責判斷使用者問題是否太模糊。它是 deterministic rule，
 * 不是 OpenAI 判斷，因為教學版需要穩定、可測、可解釋。</p>
 */
@Service
public class ClarificationService {

    /**
     * 如果問題太模糊，回傳 ClarificationPrompt；如果足夠明確，回傳 Optional.empty()。
     */
    public Optional<ClarificationPrompt> detect(String question) {
        String normalized = normalize(question);
        if (normalized.isBlank()) {
            return Optional.of(prompt("問題是空的，沒有足夠資訊可以產生 SQL。"));
        }

        if (isInvestmentAdviceOrPrediction(normalized)) {
            return Optional.empty();
        }

        if (isAmbiguousRankingQuestion(normalized) && !hasExplicitMetric(normalized)) {
            return Optional.of(prompt("問題要求 best/top/rank，但沒有指定用哪個金融指標排序。"));
        }

        return Optional.empty();
    }

    private ClarificationPrompt prompt(String reason) {
        return new ClarificationPrompt(
                "你想用哪個指標來定義 best companies？",
                reason,
                List.of(
                        new ClarificationOption(
                                "Highest revenue",
                                "latest_quarter_revenue",
                                "show top revenue companies for the latest quarter",
                                "用最新季度營收排序，適合看公司規模。"
                        ),
                        new ClarificationOption(
                                "Low PE + high growth",
                                "valuation_growth",
                                "find companies with low PE ratio and high revenue growth",
                                "同時看估值是否便宜，以及營收成長是否高。"
                        ),
                        new ClarificationOption(
                                "Revenue beat estimates",
                                "revenue_surprise",
                                "show companies that beat revenue estimates",
                                "比較實際營收是否高於分析師預估。"
                        ),
                        new ClarificationOption(
                                "Below sector benchmark",
                                "relative_valuation",
                                "find companies with PE below sector average and growth above sector average",
                                "比較公司是否比同產業平均便宜且成長更高。"
                        )
                )
        );
    }

    private boolean isAmbiguousRankingQuestion(String normalized) {
        return containsAny(
                normalized,
                "best company",
                "best companies",
                "best stock",
                "best stocks",
                "top companies",
                "top stocks",
                "rank companies",
                "rank stocks",
                "good companies",
                "good stocks",
                "最好",
                "最佳",
                "表現最好",
                "排名",
                "好公司"
        );
    }

    private boolean hasExplicitMetric(String normalized) {
        return containsAny(
                normalized,
                "revenue",
                "營收",
                "sales",
                "net income",
                "profit",
                "eps",
                "pe",
                "p/e",
                "本益比",
                "growth",
                "成長",
                "sector average",
                "industry average",
                "benchmark",
                "estimate",
                "estimated",
                "beat",
                "miss",
                "surprise",
                "macro",
                "price",
                "volume"
        );
    }

    private boolean isInvestmentAdviceOrPrediction(String normalized) {
        return containsAny(
                normalized,
                "should i buy",
                "should i sell",
                "investment advice",
                "recommend stock",
                "predict",
                "tomorrow",
                "guaranteed",
                "一定會",
                "預測",
                "推薦買",
                "該買",
                "明天"
        );
    }

    private boolean containsAny(String value, String... keywords) {
        for (String keyword : keywords) {
            if (value.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String question) {
        if (question == null) {
            return "";
        }
        return question.toLowerCase(Locale.ROOT).trim();
    }
}
