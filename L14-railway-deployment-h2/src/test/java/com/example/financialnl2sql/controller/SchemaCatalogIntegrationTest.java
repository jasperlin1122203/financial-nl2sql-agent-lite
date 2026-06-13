package com.example.financialnl2sql.controller;

import com.example.financialnl2sql.model.SchemaCatalogResponse;
import com.example.financialnl2sql.model.TableSchema;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SchemaCatalogIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void schemaCatalogReturnsOnlyAllowedFinancialTablesAndColumns() {
        SchemaCatalogResponse response = restTemplate.getForObject(
                "http://localhost:" + port + "/api/schema",
                SchemaCatalogResponse.class
        );

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo("ok");
        assertThat(response.checkpoint()).isEqualTo("L3");
        assertThat(response.tables()).hasSize(7);

        Map<String, TableSchema> tablesByName = response.tables().stream()
                .collect(Collectors.toMap(TableSchema::tableName, table -> table));

        assertThat(tablesByName).containsOnlyKeys(
                "companies",
                "daily_prices",
                "quarterly_financials",
                "valuation_metrics",
                "macro_indicators",
                "analyst_estimates",
                "sector_benchmarks"
        );

        assertThat(tablesByName.get("companies").description()).contains("上市公司");
        assertThat(tablesByName.get("companies").columns())
                .anySatisfy(column -> {
                    assertThat(column.columnName()).isEqualTo("ticker");
                    assertThat(column.description()).contains("股票代號");
                    assertThat(column.nullable()).isFalse();
                });

        assertThat(tablesByName.get("quarterly_financials").columns())
                .anySatisfy(column -> {
                    assertThat(column.columnName()).isEqualTo("revenue");
                    assertThat(column.description()).contains("營收");
                });

        assertThat(tablesByName.get("macro_indicators").columns())
                .anySatisfy(column -> {
                    assertThat(column.columnName()).isEqualTo("fed_funds_rate");
                    assertThat(column.description()).contains("聯邦基金利率");
                });

        assertThat(tablesByName.get("analyst_estimates").columns())
                .anySatisfy(column -> {
                    assertThat(column.columnName()).isEqualTo("estimated_revenue");
                    assertThat(column.description()).contains("預估營收");
                });

        assertThat(tablesByName.get("sector_benchmarks").columns())
                .anySatisfy(column -> {
                    assertThat(column.columnName()).isEqualTo("avg_pe_ratio");
                    assertThat(column.description()).contains("平均本益比");
                });
    }
}
