package com.youthhousing.common.external;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import com.youthhousing.common.error.ErrorCode;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class GmsResponsesClientTest {
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void Responses_계약과_Bearer_인증으로_요청하며_추론항목은_답변에서_제외한다() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> body = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        server.createContext("/responses", exchange -> {
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] response = json.writeValueAsBytes(java.util.Map.of(
                "status", "completed", "output", java.util.List.of(
                    java.util.Map.of("type", "reasoning"),
                    java.util.Map.of("type", "message", "content", java.util.List.of(
                        java.util.Map.of("type", "output_text", "text", "{\"answer\":\"확인\"}"))))));
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            var client = new GmsResponsesClient("test-key", "gpt-6-sol", json,
                java.net.URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/responses"));
            assertThat(client.generate("근거만 사용", "서버 계산값").path("answer").asText()).isEqualTo("확인");
            assertThat(authorization.get()).isEqualTo("Bearer test-key");
            var sent = json.readTree(body.get());
            assertThat(sent.path("store").asBoolean()).isFalse();
            assertThat(sent.path("model").asText()).isEqualTo("gpt-6-sol");
            assertThat(sent.path("input").path(0).path("content").asText()).contains("서버 계산값", "JSON 객체");
            assertThat(sent.path("text").path("format").path("type").asText()).isEqualTo("json_object");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void 미완료_거절_비JSON_배열응답은_성공으로_내보내지_않는다() {
        var client = new GmsResponsesClient("test", "gpt-6-sol", json);
        for (String response : new String[] {
            "{\"status\":\"incomplete\",\"output\":[]}",
            "{\"status\":\"completed\",\"output\":[{\"type\":\"message\",\"content\":[{\"type\":\"refusal\"}]}]}",
            "{\"status\":\"completed\",\"output\":[{\"type\":\"message\",\"content\":[{\"type\":\"output_text\",\"text\":\"[]\"}]}]}"
        }) {
            assertThatThrownBy(() -> client.parseResponse(json.readTree(response)))
                .extracting("errorCode").isEqualTo(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    @Test
    void 공급자429와_잘못된JSON은_실패로_전달하고_자동재호출하지_않는다() throws Exception {
        for (int status : new int[] {429, 200}) {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            var calls = new java.util.concurrent.atomic.AtomicInteger();
            server.createContext("/responses", exchange -> {
                calls.incrementAndGet();
                byte[] response = "invalid-json".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();
            });
            server.start();
            try {
                var client = new GmsResponsesClient("test", "test", json,
                    java.net.URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/responses"));
                assertThatThrownBy(() -> client.generate("지시", "사실"))
                    .extracting("errorCode").isEqualTo(ErrorCode.SERVICE_UNAVAILABLE);
                assertThat(calls.get()).isEqualTo(1);
            } finally {
                server.stop(0);
            }
        }
    }

    @Test
    void 키가_없으면_네트워크_호출없이_503이다() {
        assertThatThrownBy(() -> new GmsResponsesClient("", "gpt-6-sol", json).generate("지시", "사실"))
            .extracting("errorCode").isEqualTo(ErrorCode.SERVICE_UNAVAILABLE);
    }
}
