package com.example.financialnl2sql;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 應用程式的啟動入口。
 *
 * <p>教學重點：學生執行 {@code .\mvnw.cmd spring-boot:run} 時，
 * Java 會先從這個 {@code main} 方法開始。{@link SpringApplication#run}
 * 會啟動內建網頁伺服器、建立 H2 資料來源、載入 {@code schema.sql}
 * 和 {@code data.sql}，並掃描這個 package 底下的控制器與服務類別。</p>
 */
@SpringBootApplication
public class FinancialNl2SqlAgentLiteApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinancialNl2SqlAgentLiteApplication.class, args);
    }
}
