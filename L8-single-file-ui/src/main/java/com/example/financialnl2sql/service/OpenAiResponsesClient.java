package com.example.financialnl2sql.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 使用 Java 17 HttpClient 呼叫 OpenAI Responses API。
 *
 * <p>這裡不引入 OpenAI SDK，是為了讓學生看懂最基本的 HTTP request：
 * Authorization header、JSON body、model、instructions、input。</p>
 */
@Service
public class OpenAiResponsesClient implements ResponsesClient {

    private final OpenAiSettings settings;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiResponsesClient(OpenAiSettings settings, ObjectMapper objectMapper) {
        this.settings = settings;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public String createResponse(String instructions, String input) {
        String apiKey = settings.apiKey()
                .orElseThrow(() -> new IllegalStateException("OPENAI_API_KEY is not configured."));

        try {
            String requestBody = objectMapper.writeValueAsString(buildPayload(instructions, input));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(settings.baseUrl() + "/responses"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("OpenAI API request failed with status " + response.statusCode() + ".");
            }

            return extractOutputText(response.body());
        } catch (IOException e) {
            throw new IllegalStateException("OpenAI API response could not be parsed.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OpenAI API request was interrupted.", e);
        }
    }

    private Map<String, Object> buildPayload(String instructions, String input) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", settings.model());
        payload.put("reasoning", Map.of("effort", "low"));
        payload.put("instructions", instructions);
        payload.put("input", input);
        payload.put("max_output_tokens", 600);
        return payload;
    }

    private String extractOutputText(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);

        JsonNode outputText = root.path("output_text");
        if (outputText.isTextual()) {
            return outputText.asText();
        }

        JsonNode output = root.path("output");
        if (output.isArray()) {
            for (JsonNode outputItem : output) {
                JsonNode content = outputItem.path("content");
                if (!content.isArray()) {
                    continue;
                }
                for (JsonNode contentItem : content) {
                    JsonNode text = contentItem.path("text");
                    if (text.isTextual()) {
                        return text.asText();
                    }
                }
            }
        }

        throw new IllegalStateException("OpenAI API response did not contain output text.");
    }
}
