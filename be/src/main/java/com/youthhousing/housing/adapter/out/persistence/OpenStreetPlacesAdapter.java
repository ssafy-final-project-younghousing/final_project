package com.youthhousing.housing.adapter.out.persistence;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.housing.application.port.out.market.NearbyPlacesPort;
import com.youthhousing.housing.application.result.market.NearbyPlaces;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/** 주변 시설을 OSM에서 조회하고 장애나 데이터 공백 시 국내 검색 결과를 사용합니다. */
@Component
@Profile("!api-contract")
public class OpenStreetPlacesAdapter implements NearbyPlacesPort {
    private static final Logger log = LoggerFactory.getLogger(OpenStreetPlacesAdapter.class);
    private static final Map<String, String> FILTERS = Map.of(
        "APT", "[building=apartments]",
        "SW8", "[railway=station][station=subway]",
        "CS2", "[shop=convenience]",
        "MT1", "[shop=supermarket]",
        "HP8", "[amenity~\"^(hospital|clinic)$\"]",
        "PM9", "[amenity=pharmacy]",
        "PK6", "[amenity=parking]");
    private final NearbyTrades trades;
    private final KakaoAddressAdapter local;
    private final JsonMapper json;
    private final OpenStreetSearchClient openSearch;
    private final String overpassUrl;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final Map<String, Entry> cache = new LinkedHashMap<>();
    private volatile long retryAfter;

    private record Entry(JsonNode data, long expires) {}

    public OpenStreetPlacesAdapter(NearbyTrades trades, KakaoAddressAdapter local, JsonMapper json, OpenStreetSearchClient openSearch,
        @Value("${OVERPASS_URL:https://maps.vk.com/osm/tools/overpass/api/interpreter}") String overpassUrl) {
        this.trades = trades;
        this.local = local;
        this.json = json;
        this.openSearch = openSearch;
        this.overpassUrl = overpassUrl;
    }

    @Override
    public NearbyPlaces nearby(
        BigDecimal latitude, BigDecimal longitude, String category, int radius) {
        double lat = latitude.doubleValue();
        double lng = longitude.doubleValue();
        if ("OFFICETEL".equals(category)) {
            return trades.enrich(local.nearby(latitude, longitude, category, radius));
        }
        if ("APT".equals(category)) {
          try {
            var apartments = local.nearby(latitude, longitude, category, radius);
            if (!apartments.items().isEmpty()) return trades.enrich(apartments);
          } catch (BusinessException unavailable) {
            // 카카오 장애 시에도 단지 검색을 계속한다.
          }
          try {
            var features = openSearch.apartments(lat, lng, radius);
            var elements = new ArrayList<Map<String, Object>>();
            for (var feature : features.path("features")) {
                var point = feature.path("geometry").path("coordinates");
                var tags = feature.path("properties");
                if (!"KR".equalsIgnoreCase(tags.path("countrycode").asText()) || point.size() != 2) continue;
                String name = tags.path("name").asText("").strip();
                if (name.isBlank() || name.matches("[0-9]+\\s*동?")) continue;
                String type = tags.path("osm_type").asText("W");
                elements.add(Map.of("type", "N".equals(type) ? "node" : "R".equals(type) ? "relation" : "way",
                    "id", tags.path("osm_id").asLong(), "lat", point.get(1).asDouble(), "lon", point.get(0).asDouble(),
                    "tags", Map.of("name", tags.path("name").asText(""),
                        "addr:full", String.join(" ", tags.path("city").asText(""), tags.path("locality").asText(""),
                            tags.path("street").asText(""), tags.path("housenumber").asText("")).strip())));
            }
            return places(json.readTree(json.writeValueAsString(Map.of("elements", elements))), category, lat, lng, radius);
          } catch (BusinessException unavailable) {
            // Photon 연결 장애 시 별도 OSM 조회 서비스로 전환한다.
          }
        }
        // 조회 중심은 0.001도 격자로 공유하고 최종 거리는 원래 좌표로 계산합니다.
        String area = "(around:" + (radius + 100) + "," + Math.round(lat * 1000) / 1000.0
            + "," + Math.round(lng * 1000) / 1000.0 + ")";
        String query = "APT".equals(category)
            ? "[out:json][timeout:10];(nwr" + area + "[building=apartments][name];nwr" + area + "[landuse=residential][name];);out center;"
            : "[out:json][timeout:3];nwr" + area + FILTERS.get(category) + "[name];out center;";
        try {
            var data = fetch(query);
            if (data != null) {
                var result = places(data, category, lat, lng, radius);
                if ("APT".equals(category) || !result.items().isEmpty()) return result;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("주변 검색 중단", e);
        } catch (IOException | tools.jackson.core.JacksonException e) {
            log.warn("OSM POI failed: {}: {}", e.getClass().getSimpleName(), e.getMessage());
            retryAfter = System.currentTimeMillis() + 60000;
        }
        return local.nearby(latitude, longitude, category, radius);
    }

    private JsonNode fetch(String query) throws IOException, InterruptedException {
        synchronized (cache) {
            var saved = cache.get(query);
            if (saved != null && saved.expires() > System.currentTimeMillis()) return saved.data();
        }
        if (System.currentTimeMillis() < retryAfter) return null;
        var uri = URI.create(overpassUrl + "?data="
            + URLEncoder.encode(query, StandardCharsets.UTF_8));
        var request = HttpRequest.newBuilder(uri)
            .header("User-Agent", "YoungHousing/1.0 (+https://github.com/ssafy-final-project-younghousing/final_project)")
            .timeout(Duration.ofSeconds(12)).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Overpass HTTP " + response.statusCode());
        var data = json.readTree(response.body());
        if (data == null || data.has("remark") || !data.path("elements").isArray())
            throw new IOException("Incomplete Overpass result");
        synchronized (cache) {
            if (cache.size() >= 200) cache.remove(cache.keySet().iterator().next());
            cache.put(query, new Entry(data, System.currentTimeMillis() + 600000));
        }
        return data;
    }

    static NearbyPlaces places(JsonNode data, String category, double lat, double lng, int radius) {
        var items = new ArrayList<NearbyPlaces.Place>();
        for (var element : data.path("elements")) {
            var point = element.has("center") ? element.path("center") : element;
            if (!point.path("lat").isNumber() || !point.path("lon").isNumber()) continue;
            double y = point.path("lat").asDouble();
            double x = point.path("lon").asDouble();
            double a = Math.pow(Math.sin(Math.toRadians(y - lat) / 2), 2)
                + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(y))
                * Math.pow(Math.sin(Math.toRadians(x - lng) / 2), 2);
            double meters = 12742000 * Math.asin(Math.sqrt(a));
            if (!(meters <= radius)) continue;
            var tags = element.path("tags");
            String name = tags.path("name:ko").asText(tags.path("name").asText(""));
            if (name.isBlank() || ("APT".equals(category) && name.matches("[0-9]+\\s*동?"))) continue;
            String id = element.path("type").asText() + "/" + element.path("id").asText();
            String address = tags.path("addr:full").asText("");
            if (address.isBlank()) address = (tags.path("addr:street").asText("") + " "
                + tags.path("addr:housenumber").asText("")).strip();
            items.add(new NearbyPlaces.Place(
                id, name, address, BigDecimal.valueOf(y), BigDecimal.valueOf(x),
                (int) Math.round(meters), "https://www.openstreetmap.org/" + id));
        }
        items.sort(Comparator.comparingInt(NearbyPlaces.Place::distanceMeters));
        return new NearbyPlaces(category, items.stream().limit(15).toList(), items.size() > 15, "OPENSTREETMAP");
    }
}
