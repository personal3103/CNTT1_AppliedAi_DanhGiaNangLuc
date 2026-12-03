package vn.rikkei.jobmatch.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.rikkei.jobmatch.common.BusinessException;

/** Client gọi API Chat Completions kiểu OpenAI bằng java.net.http.HttpClient. */
@Component
public class LlmClient {

    private static final int MAX_RETRY_AFTER_SECONDS = 3;
    private static final int DEFAULT_RETRY_AFTER_SECONDS = 1;

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public LlmClient(@Value("${llm.base-url}") String baseUrl,
                     @Value("${llm.api-key:}") String apiKey,
                     @Value("${llm.model}") String model,
                     @Value("${llm.timeout-seconds:20}") int timeoutSeconds,
                     ObjectMapper objectMapper) {
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.apiKey = apiKey == null ? "" : apiKey;
        this.model = model;
        this.timeoutSeconds = Math.max(1, timeoutSeconds);
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(this.timeoutSeconds))
                .build();
    }

    public String getModel() {
        return model;
    }

    public String chatCompletion(String systemPrompt, String userMessage) {
        String payload = serializeRequest(systemPrompt, userMessage);
        HttpResponse<String> response = sendWithRateLimitRetry(payload);
        if (response.statusCode() != 200) {
            throw unavailable("Dịch vụ AI trả về mã lỗi HTTP " + response.statusCode());
        }
        try {
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            return contentNode.isTextual() ? contentNode.asText() : "";
        } catch (JsonProcessingException ex) {
            return "";
        }
    }

    private String serializeRequest(String systemPrompt, String userMessage) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userMessage)));
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw unavailable("Không tạo được yêu cầu gửi dịch vụ AI");
        }
    }

    private HttpResponse<String> sendWithRateLimitRetry(String payload) {
        HttpResponse<String> response = sendOnce(payload);
        if (response.statusCode() == 429) {
            sleepSeconds(parseRetryAfterSeconds(response.headers().firstValue("Retry-After")));
            response = sendOnce(payload);
        }
        return response;
    }

    private HttpResponse<String> sendOnce(String payload) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable("Yêu cầu gọi dịch vụ AI bị gián đoạn");
        } catch (IOException | IllegalArgumentException ex) {
            throw unavailable("Dịch vụ AI tạm thời không phản hồi");
        }
    }

    private int parseRetryAfterSeconds(Optional<String> headerValue) {
        if (headerValue.isEmpty()) {
            return DEFAULT_RETRY_AFTER_SECONDS;
        }
        try {
            int seconds = Integer.parseInt(headerValue.get().trim());
            if (seconds < 0) {
                return DEFAULT_RETRY_AFTER_SECONDS;
            }
            return Math.min(seconds, MAX_RETRY_AFTER_SECONDS);
        } catch (NumberFormatException ex) {
            return DEFAULT_RETRY_AFTER_SECONDS;
        }
    }

    private void sleepSeconds(int seconds) {
        if (seconds <= 0) {
            return;
        }
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable("Yêu cầu gọi dịch vụ AI bị gián đoạn");
        }
    }

    private BusinessException unavailable(String message) {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE", message);
    }

    private static String normalizeBaseUrl(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }
}
