package com.youthhousing.housing.adapter.out.persistence;

import java.io.IOException;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.housing.application.port.out.market.GeocodingPort;
import com.youthhousing.housing.application.result.market.AddressCoordinates;
import com.youthhousing.housing.application.result.market.AddressItem;
import com.youthhousing.housing.application.result.market.AddressResult;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/** Kakao Local 응답을 앱 계약으로 변환하며 키는 서버에만 유지합니다. */
@Component
@Profile("!api-contract")
public class KakaoAddressAdapter implements GeocodingPort {
    private final String key;
    private final JsonMapper json;
    private final HousingMapper mapper;
    private final HttpClient client =
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final Map<String, Cached> cache = new LinkedHashMap<>();

    private record Cached(
        JsonNode value,
        long expires) {}

    public KakaoAddressAdapter(@Value("${KAKAO_MAP_REST_API_KEY:}") String key, JsonMapper json, HousingMapper mapper) {
        this.key = key;
        this.json = json;
        this.mapper = mapper;
    }

    public AddressResult search(String query, int size) {
        var data = fetch(query, size);
        var items = new ArrayList<AddressItem>();
        for (var item : data.path("documents")) {
            var address = item.path("address");
            String bjd = address.path("b_code").asText("");
            if (bjd.length() != 10) continue;
            var road = item.path("road_address");
            mapper.cache("legal-dong:" + bjd, json.writeValueAsString(Map.of(
                "umdName", address.path("region_3depth_name").asText())),
                "https://developers.kakao.com/docs/ko/local/dev-guide");
            items.add(
                new AddressItem(
                    item.path("address_name").asText(),
                    road.path("address_name").asText(null),
                    road.path("building_name").asText(null),
                    bjd,
                    bjd.substring(0, 5),
                    bjd.substring(5),
                    "Y".equals(address.path("mountain_yn").asText()) ? "1" : "0",
                    address.path("main_address_no").asText(null),
                    address.path("sub_address_no").asText(null),
                    address.path("region_3depth_name").asText(),
                    !address.path("main_address_no").asText("").isBlank()));
        }
        return new AddressResult(items, !data.path("meta").path("is_end").asBoolean(true));
    }

    @Override
    public AddressCoordinates coordinates(String address) {
        var documents = fetch(address, 1).path("documents");
        if (documents.isEmpty()) throw new BusinessException(ErrorCode.INVALID_REQUEST);
        var item = documents.get(0);
        var legal = item.path("address");
        String code = legal.path("b_code").asText();
        if (code.length() == 10 && legal.path("main_address_no").asText("").isBlank()) {
            mapper.cache("dong-center:" + code, json.writeValueAsString(Map.of(
                "bjdCode", code, "umdName", legal.path("region_3depth_name").asText(),
                "sidoName", legal.path("region_1depth_name").asText(),
                "sigunguName", legal.path("region_2depth_name").asText(),
                "centerLat", new BigDecimal(item.path("y").asText()),
                "centerLng", new BigDecimal(item.path("x").asText()))),
                "https://developers.kakao.com/docs/ko/local/dev-guide");
        }
        return new AddressCoordinates(
            item.path("address_name").asText(),
            new BigDecimal(item.path("y").asText()),
            new BigDecimal(item.path("x").asText()),
            "KAKAO_LOCAL");
    }

    private synchronized JsonNode fetch(String query, int size) {
        String cacheKey = query.strip() + ":" + size;
        var stored = cache.get(cacheKey);
        if (stored != null && stored.expires() > System.currentTimeMillis()) return stored.value();
        if (key.isBlank()) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        try {
            String url = "https://dapi.kakao.com/v2/local/search/address.json?query="
                + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8)
                + "&size=" + size;
            var request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "KakaoAK " + key)
                .GET()
                .build();
            var response = client.send(
                request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
            var result = json.readTree(response.body());
            if (cache.size() >= 200) cache.remove(cache.keySet().iterator().next());
            cache.put(
                cacheKey,
                new Cached(
                    result,
                    System.currentTimeMillis() + Duration.ofMinutes(10).toMillis()));
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }
}
