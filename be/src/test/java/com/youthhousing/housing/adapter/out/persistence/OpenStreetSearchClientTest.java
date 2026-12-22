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
                "http://127.0.0.1:" + server.getAddress().getPort() + "/api/", "http://127.0.0.1:" + server.getAddress().getPort() + "/search");
            assertTrue(client.search("대전 중구 태평로", 3, "").path("features").isArray());
            client.search("대전 중구 태평로", 3, "");
            assertEquals(1, calls.get());
        } finally {
            server.stop(0);
        }
    }
    @Test
    void fallsBackToNominatimAndCachesTheSearch() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var primaryCalls = new AtomicInteger();
        var fallbackCalls = new AtomicInteger();
        server.createContext("/api/", exchange -> {
            primaryCalls.incrementAndGet();
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        server.createContext("/search", exchange -> {
            fallbackCalls.incrementAndGet();
            byte[] body = "[{\"name\":\"태평로\",\"lat\":\"36.32\",\"lon\":\"127.39\",\"address\":{\"country_code\":\"kr\",\"city\":\"대전광역시\",\"borough\":\"중구\",\"quarter\":\"태평동\"}}]".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            String root = "http://127.0.0.1:" + server.getAddress().getPort();
            var client = new OpenStreetSearchClient(JsonMapper.builder().build(), root + "/api/", root + "/search");
            var result = client.search("대전 중구 태평로", 5, "").path("features").get(0);
            assertEquals("태평동", result.path("properties").path("locality").asText());
            assertEquals(127.39, result.path("geometry").path("coordinates").get(0).asDouble());
            client.search("대전 중구 태평로", 5, "");
            assertEquals(1, primaryCalls.get());
            assertEquals(1, fallbackCalls.get());
        } finally {
            server.stop(0);
        }
    }

}
