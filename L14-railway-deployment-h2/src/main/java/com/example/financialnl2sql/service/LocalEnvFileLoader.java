package com.example.financialnl2sql.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 讀取本機 .env.local 的小工具。
 *
 * <p>Spring Boot 預設不會自動讀取 .env.local。L6 為了降低學生設定 API key
 * 的難度，會從目前執行資料夾一路往上找 .env.local，但不會把 key 印出來。</p>
 */
@Service
public class LocalEnvFileLoader {

    /**
     * 從目前工作目錄開始往父層尋找第一個包含指定 key 的 .env.local。
     */
    public Optional<EnvFileValue> findValue(String key) {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            Path envFile = current.resolve(".env.local");
            if (Files.isRegularFile(envFile)) {
                Map<String, String> values = readEnvFile(envFile);
                if (values.containsKey(key)) {
                    return Optional.of(new EnvFileValue(values.get(key), ".env.local"));
                }
            }
            current = current.getParent();
        }
        return Optional.empty();
    }

    private Map<String, String> readEnvFile(Path envFile) {
        Map<String, String> values = new LinkedHashMap<>();
        try {
            List<String> lines = Files.readAllLines(envFile, StandardCharsets.UTF_8);
            for (String line : lines) {
                parseLine(line).ifPresent(entry -> values.put(entry.key(), entry.value()));
            }
        } catch (IOException ignored) {
            // 教學專案中讀不到 env file 時直接視為沒有設定，避免啟動失敗。
        }
        return values;
    }

    private Optional<EnvEntry> parseLine(String rawLine) {
        String line = rawLine.trim();
        if (line.isBlank() || line.startsWith("#")) {
            return Optional.empty();
        }

        int equalsIndex = line.indexOf('=');
        if (equalsIndex <= 0) {
            return Optional.empty();
        }

        String key = line.substring(0, equalsIndex).trim();
        String value = line.substring(equalsIndex + 1).trim();
        value = stripOptionalQuotes(value);
        return Optional.of(new EnvEntry(key, value));
    }

    private String stripOptionalQuotes(String value) {
        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    public record EnvFileValue(String value, String source) {
    }

    private record EnvEntry(String key, String value) {
    }
}
