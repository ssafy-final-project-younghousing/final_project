package com.youthhousing.common.external;

import java.io.IOException;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** GMS 공식 Gemini 프록시를 호출합니다. 키·사용자 질문·공급자 오류 본문은 로깅하지 않습니다. */
@Component
public class GmsGeminiClient {
    private final String key;
    private final String model;
    private final JsonMapper json;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public GmsGeminiClient(@Value("${GMS_API_KEY:}") String key,
        @Value("${GMS_GEMINI_MODEL:gemini-2.5-flash}") String model, JsonMapper json) {
        this.key = key;
        this.model = model;
        this.json = json;
    }

    public JsonNode generate(String instruction, String context) {
        if (key.isBlank() || !model.matches("gemini-[a-zA-Z0-9.-]+")) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
        var body = Map.of(
            "systemInstruction", Map.of("parts", List.of(Map.of("text", instruction))),
            "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", context)))),
            "generationConfig", Map.of("responseMimeType", "application/json", "temperature", 0.1,
                "maxOutputTokens", 2048, "thinkingConfig", Map.of("thinkingBudget", 0)));
        try {
            var request = HttpRequest.newBuilder(URI.create(
                "https://gms.ssafy.io/gmsapi/generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                .timeout(Duration.ofSeconds(35)).header("x-goog-api-key", key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            var candidate = json.readTree(response.body()).path("candidates").path(0);
            if (!"STOP".equals(candidate.path("finishReason").asText())) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
            String content = candidate.path("content").path("parts").path(0).path("text").asText();
            if (content.isBlank() || content.length() > 16000) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            return json.readTree(content);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        } catch (IOException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }
}
