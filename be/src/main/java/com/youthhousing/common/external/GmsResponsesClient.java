package com.youthhousing.common.external;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 모든 기능의 서버 전용 GMS Responses 호출. 키·질문·공급자 오류 본문은 기록하지 않는다. */
@Component
public class GmsResponsesClient {
    private static final Logger log = LoggerFactory.getLogger(GmsResponsesClient.class);
    private final String key;
    private final String model;
    private final JsonMapper json;
    private final URI endpoint;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    @Autowired
    public GmsResponsesClient(
        @Value("${GMS_API_KEY:}") String key,
        @Value("${GMS_MODEL:gpt-6-sol}") String model,
        JsonMapper json) {
        this(key, model, json, URI.create("https://gms.ssafy.io/gmsapi/api.openai.com/v1/responses"));
    }

    GmsResponsesClient(String key, String model, JsonMapper json, URI endpoint) {
        this.key = key;
        this.model = model;
        this.json = json;
        this.endpoint = endpoint;
    }

    public String modelVersion() {
        return "gms:" + model;
    }

    /** 완료된 JSON 응답만 반환한다. 실패 시 규칙·다른 모델로 자동 대체하지 않는다. */
    public JsonNode generate(String instruction, String context) {
        if (key.isBlank() || model.isBlank()) {
            throw unavailable();
        }
        var body = Map.of(
            "model", model,
            "instructions", instruction + "\nJSON 객체만 반환하세요. 설명은 한국어로 작성하세요.",
            "input", List.of(Map.of("role", "user", "content", context + "\n[응답 형식] JSON 객체로 반환하세요.")),
            "text", Map.of("format", Map.of("type", "json_object")),
            "max_output_tokens", 4096,
            "store", false);
        try {
            var request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(75))
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body().length() > 500_000) {
                log.warn("GMS response rejected: HTTP {}, model={}", response.statusCode(), model);
                throw unavailable();
            }
            return parseResponse(json.readTree(response.body()));
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException | RuntimeException failure) {
            log.warn("GMS request failed: {}", failure.getClass().getSimpleName());
            throw unavailable();
        }
    }

    JsonNode parseResponse(JsonNode response) {
        if (!"completed".equals(response.path("status").asText())
            || (!response.path("error").isNull() && !response.path("error").isMissingNode())) {
            throw unavailable();
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode item : response.path("output")) {
            if (!"message".equals(item.path("type").asText())) {
                continue;
            }
            for (JsonNode content : item.path("content")) {
                if ("refusal".equals(content.path("type").asText())) {
                    throw unavailable();
                }
                if ("output_text".equals(content.path("type").asText())) {
                    text.append(content.path("text").asText());
                }
            }
        }
        if (text.isEmpty() || text.length() > 40_000) {
            throw unavailable();
        }
        JsonNode result = json.readTree(text.toString());
        if (!result.isObject()) {
            throw unavailable();
        }
        return result;
    }

    private static BusinessException unavailable() {
        return new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }
}
