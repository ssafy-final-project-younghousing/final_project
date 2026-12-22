package com.youthhousing.housing.adapter.out.persistence;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class OpenStreetSearchClientTest {
    @Test
    void encodesKoreanSearchAndCachesRepeatedRequests() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var calls = new AtomicInteger();
        server.createContext("/api/", exchange -> {
            calls.incrementAndGet();
            assertTrue(exchange.getRequestURI().getRawQuery().contains("%EB%8C%80%EC%A0%84"));
            assertTrue(exchange.getRequestHeaders().getFirst("User-Agent").contains("YoungHousing"));
            byte[] body = "{\"features\":[]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            var client = new OpenStreetSearchClient(JsonMapper.builder().build(),
                "http://127.0.0.1:" + server.getAddress().getPort() + "/api/");
            assertTrue(client.search("대전 중구 태평로", 3, "").path("features").isArray());
            client.search("대전 중구 태평로", 3, "");
            assertEquals(1, calls.get());
        } finally {
            server.stop(0);
        }
    }
}
