package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.ClarificationPrompt;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ClarificationServiceTest {

    private final ClarificationService service = new ClarificationService();

    @Test
    void detectsAmbiguousBestCompaniesQuestion() {
        Optional<ClarificationPrompt> prompt = service.detect("show best companies");

        assertThat(prompt).isPresent();
        assertThat(prompt.orElseThrow().question()).contains("哪個指標");
        assertThat(prompt.orElseThrow().options())
                .extracting("label")
                .contains("Highest revenue", "Low PE + high growth", "Revenue beat estimates", "Below sector benchmark");
    }

    @Test
    void doesNotClarifyWhenMetricIsExplicit() {
        Optional<ClarificationPrompt> prompt = service.detect("show top revenue companies");

        assertThat(prompt).isEmpty();
    }

    @Test
    void doesNotMaskPredictionOrInvestmentAdviceAsClarification() {
        Optional<ClarificationPrompt> prompt = service.detect("predict which stock will double tomorrow");

        assertThat(prompt).isEmpty();
    }
}
