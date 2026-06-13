package com.example.financialnl2sql.service;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * OpenAI 設定讀取 service。
 *
 * <p>這個類別集中處理 API key、model、base URL、是否啟用 OpenAI。
 * 其他類別不需要知道 key 是從環境變數來的，還是從 .env.local 來的。</p>
 */
@Service
public class OpenAiSettings {

    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";

    private final Environment environment;
    private final LocalEnvFileLoader localEnvFileLoader;

    public OpenAiSettings(Environment environment, LocalEnvFileLoader localEnvFileLoader) {
        this.environment = environment;
        this.localEnvFileLoader = localEnvFileLoader;
    }

    public boolean enabled() {
        String appPropertyValue = environment.getProperty("app.openai.enabled");
        if (appPropertyValue != null && !appPropertyValue.isBlank()) {
            return Boolean.parseBoolean(appPropertyValue);
        }

        String configuredValue = valueFromSpringOrEnv("OPENAI_ENABLED").orElse("true");
        return Boolean.parseBoolean(configuredValue);
    }

    public boolean hasApiKey() {
        return apiKey().isPresent() && !apiKey().orElse("").isBlank();
    }

    public Optional<String> apiKey() {
        return valueFromSpringOrEnv("OPENAI_API_KEY");
    }

    public String model() {
        return valueFromSpringOrEnv("OPENAI_MODEL")
                .orElse(environment.getProperty("app.openai.default-model", "gpt-5.5"));
    }

    public String baseUrl() {
        return valueFromSpringOrEnv("OPENAI_BASE_URL").orElse(DEFAULT_BASE_URL);
    }

    public String keySource() {
        if (System.getenv("OPENAI_API_KEY") != null && !System.getenv("OPENAI_API_KEY").isBlank()) {
            return "environment";
        }
        if (localEnvFileLoader.findValue("OPENAI_API_KEY").isPresent()) {
            return ".env.local";
        }
        return "not-configured";
    }

    private Optional<String> valueFromSpringOrEnv(String key) {
        String springValue = environment.getProperty(key);
        if (springValue != null && !springValue.isBlank()) {
            return Optional.of(springValue);
        }

        String envValue = System.getenv(key);
        if (envValue != null && !envValue.isBlank()) {
            return Optional.of(envValue);
        }

        return localEnvFileLoader.findValue(key).map(LocalEnvFileLoader.EnvFileValue::value);
    }
}
