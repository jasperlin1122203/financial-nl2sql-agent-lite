package com.example.financialnl2sql.service;

import com.example.financialnl2sql.model.SqlValidationResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SqlValidatorTest {

    private final SqlValidator validator = new SqlValidator();

    @Test
    void allowsReadOnlySelectFromAllowedTables() {
        SqlValidationResult result = validator.validate("""
                SELECT c.ticker,
                       v.pe_ratio
                FROM valuation_metrics v
                JOIN companies c ON c.id = v.company_id
                WHERE v.pe_ratio < 25
                """);

        assertThat(result.safe()).isTrue();
    }

    @Test
    void allowsReadOnlySelectFromL11FinancialTables() {
        SqlValidationResult result = validator.validate("""
                SELECT c.ticker,
                       e.estimated_revenue,
                       b.avg_pe_ratio
                FROM analyst_estimates e
                JOIN companies c ON c.id = e.company_id
                JOIN sector_benchmarks b ON b.sector = c.sector
                """);

        assertThat(result.safe()).isTrue();
    }

    @Test
    void rejectsNonSelectStatements() {
        SqlValidationResult result = validator.validate("DELETE FROM companies");

        assertThat(result.safe()).isFalse();
        assertThat(result.reason()).contains("SELECT");
    }

    @Test
    void rejectsBlockedKeywordsEvenInsideSelectText() {
        SqlValidationResult result = validator.validate("SELECT * FROM companies WHERE company_name = 'DROP TABLE'");

        assertThat(result.safe()).isFalse();
        assertThat(result.reason()).contains("DROP");
    }

    @Test
    void rejectsMultipleStatements() {
        SqlValidationResult result = validator.validate("SELECT * FROM companies; DROP TABLE companies");

        assertThat(result.safe()).isFalse();
        assertThat(result.reason()).contains("單一 SQL statement");
    }

    @Test
    void rejectsTablesOutsideAllowlist() {
        SqlValidationResult result = validator.validate("SELECT * FROM information_schema.columns");

        assertThat(result.safe()).isFalse();
        assertThat(result.reason()).contains("不允許的資料表");
    }

    @Test
    void rejectsSqlWithoutTableReference() {
        SqlValidationResult result = validator.validate("SELECT 1");

        assertThat(result.safe()).isFalse();
        assertThat(result.reason()).contains("至少一個允許的金融資料表");
    }

    @Test
    void rejectsSqlComments() {
        SqlValidationResult result = validator.validate("SELECT * FROM companies -- hide another command");

        assertThat(result.safe()).isFalse();
        assertThat(result.reason()).contains("SQL comment");
    }
}
