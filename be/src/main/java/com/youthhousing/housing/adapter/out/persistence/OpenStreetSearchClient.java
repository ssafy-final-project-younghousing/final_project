package com.youthhousing.housing.adapter.out.persistence;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Photon의 OSM 검색을 서버에서 제한하고 캐시한다. 자동완성 요청은 보내지 않는다. */
@Component
@Profile("!api-contract")
public class OpenStreetSearchClient {
    private static final Logger log = LoggerFactory.getLogger(OpenStreetSearchClient.class);
    private final JsonMapper json;
    private final String baseUrl;
    private final String fallbackUrl;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final Map<String, Entry> cache = new LinkedHashMap<>();
    private long nextRequest;
    private final Map<String, Long> retryAfter = new LinkedHashMap<>();

    private record Entry(JsonNode data, long expires) {}

    public OpenStreetSearchClient(JsonMapper json,
        @Value("${OPENSTREET_SEARCH_URL:https://photon.komoot.io/api/}") String baseUrl,
        @Value("${NOMINATIM_SEARCH_URL:https://nominatim.openstreetmap.org/search}") String fallbackUrl) {
        this.json = json;
        this.baseUrl = baseUrl;
        this.fallbackUrl = fallbackUrl;
    }

    public synchronized JsonNode search(String query, int limit, String extra) {
        String parameters = "q=" + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8)
            + "&limit=" + Math.min(limit, 30) + extra;
        try {
            return request(baseUrl, parameters);
        } catch (BusinessException unavailable) {
            var rows = request(fallbackUrl, "q=" + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8)
                + "&format=jsonv2&addressdetails=1&countrycodes=kr&limit=" + Math.min(limit, 30));
            var features = new java.util.ArrayList<Map<String, Object>>();
            for (var row : rows) {
                var address = row.path("address");
                String city = address.path("city").asText(address.path("town").asText(address.path("state").asText("")));
                String locality = address.path("quarter").asText(address.path("neighbourhood").asText(address.path("suburb").asText("")));
                features.add(Map.of("properties", Map.of(
                    "countrycode", address.path("country_code").asText(""), "city", city,
                    "county", address.path("borough").asText(address.path("county").asText("")),
                    "locality", locality, "name", row.path("name").asText(address.path("road").asText(""))),
                    "geometry", Map.of("coordinates", java.util.List.of(row.path("lon").asDouble(), row.path("lat").asDouble()))));
            }
            return json.readTree(json.writeValueAsString(Map.of("features", features)));
        }
    }

    public synchronized JsonNode apartments(double lat, double lng, int radius) {
        return request(baseUrl.replaceFirst("/api/?$", "/reverse"),
            "lat=" + lat + "&lon=" + lng + "&radius=" + radius / 1000.0
                + "&limit=30&osm_tag=landuse:residential&osm_tag=building:apartments");
    }

    private JsonNode request(String endpoint, String parameters) {
        parameters = endpoint + "?" + parameters;
        var saved = cache.get(parameters);
        if (saved != null && saved.expires() > System.currentTimeMillis()) return saved.data();
        if (retryAfter.getOrDefault(endpoint, 0L) > System.currentTimeMillis())
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        try {
            long delay = nextRequest - System.currentTimeMillis();
            if (delay > 0) Thread.sleep(delay);
            nextRequest = System.currentTimeMillis() + 1100;
            var request = HttpRequest.newBuilder(URI.create(parameters))
                .header("User-Agent", "YoungHousing/1.0 (+https://ssafy-youth-housing.vercel.app)")
                .timeout(Duration.ofSeconds(7)).GET().build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IOException("Photon HTTP " + response.statusCode());
            var data = json.readTree(response.body());
            if (cache.size() >= 200) cache.remove(cache.keySet().iterator().next());
            cache.put(parameters, new Entry(data, System.currentTimeMillis() + 600000));
            return data;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OSM 검색 중단", exception);
        } catch (Exception exception) {
            retryAfter.put(endpoint, System.currentTimeMillis() + 60000);
            log.warn("OpenStreet search host {} failed: {}: {}", URI.create(endpoint).getHost(), exception.getClass().getSimpleName(), exception.getMessage());
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }
}
