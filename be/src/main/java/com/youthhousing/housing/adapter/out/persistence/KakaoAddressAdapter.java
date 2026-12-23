package com.youthhousing.housing.adapter.out.persistence;

import java.io.IOException;

import com.youthhousing.housing.application.result.market.NearbyPlaces;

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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 검색·좌표는 OSM·Photon을 사용하고 국내 법정동 코드·수동 지번을 검증한다. */
@Component
@Profile("!api-contract")
public class KakaoAddressAdapter implements GeocodingPort {
    private final String key;
    private final JsonMapper json;
    private final HousingMapper mapper;
    private final OpenStreetSearchClient openSearch;
    private final Map<String, AddressCoordinates> openCoordinates = new LinkedHashMap<>();
    private final HttpClient client =
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final Map<String, Cached> cache = new LinkedHashMap<>();

    private record Cached(
        JsonNode value,
        long expires) {}

    public KakaoAddressAdapter(@Value("${KAKAO_MAP_REST_API_KEY:}") String key, JsonMapper json, HousingMapper mapper, OpenStreetSearchClient openSearch) {
        this.key = key;
        this.json = json;
        this.mapper = mapper;
        this.openSearch = openSearch;
    }

    public AddressResult search(String query, int size) {
        var items = new LinkedHashMap<String, AddressItem>();
        // Preserve verified lot numbers for the building ledger. A street centroid is not a parcel.
        var domestic = domesticSearch(query, size);
        if (domestic.items().stream().anyMatch(AddressItem::isDetailedParcel)) {
            return domestic;
        }
        for (var item : domestic.items()) items.put(item.addressText(), item);
        var features = openSearch.search(query, size, "&bbox=124,33,132,39").path("features");
        for (var feature : features) {
            if (items.size() >= size) break;
            var property = feature.path("properties");
            if (!"KR".equalsIgnoreCase(property.path("countrycode").asText())) continue;
            String city = property.path("city").asText("");
            String district = property.path("county").asText("");
            String locality = property.path("locality").asText("");
            String name = property.path("name").asText(property.path("street").asText(""));
            String number = property.path("housenumber").asText("");
            String label = String.join(" ", city, district, locality, name, number).replaceAll("\\s+", " ").strip();
            if (label.isBlank() || locality.isBlank() || items.containsKey(label)) continue;
            // OSM에는 한국 법정동 코드가 없으므로 기존 국내 주소 검증으로 행정 코드만 보완한다.
            var verified = domesticSearch(city + " " + district + " " + locality, 1);
            if (verified.items().isEmpty()) continue;
            var legal = verified.items().get(0);
            if (legal.umdName() == null || legal.umdName().isBlank()) continue;
            items.putIfAbsent(label, new AddressItem(label, label, name,
                legal.bjdCode(), legal.sggCode(), legal.bjdongCode(), "0", null, null,
                legal.umdName(), false));
            var point = feature.path("geometry").path("coordinates");
            var coordinate = new AddressCoordinates(label,
                new BigDecimal(point.get(1).asText()), new BigDecimal(point.get(0).asText()),
                "OPENSTREETMAP", "STREET_OR_PLACE");
            mapper.cache("osm-coordinate:" + Integer.toHexString(label.hashCode()),
                json.writeValueAsString(coordinate), "https://www.openstreetmap.org/copyright");
            synchronized (openCoordinates) {
                if (openCoordinates.size() >= 200) openCoordinates.remove(openCoordinates.keySet().iterator().next());
                openCoordinates.put(label, new AddressCoordinates(label,
                    new BigDecimal(point.get(1).asText()), new BigDecimal(point.get(0).asText()),
                    "OPENSTREETMAP", "STREET_OR_PLACE"));
            }
        }
        return new AddressResult(new ArrayList<>(items.values()), features.size() >= size);
    }

    private AddressResult domesticSearch(String query, int size) {
        var data = fetch(query, size);
        if (!data.path("documents").isEmpty()) return addresses(data);

        // 단지명 검색 결과에서 상가·출입구를 제외하고 법정동과 지번을 다시 확인합니다.
        var matches = fetchUrl("https://dapi.kakao.com/v2/local/search/keyword.json?query="
            + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8) + "&size=15");
        var parcels = new LinkedHashMap<String, AddressItem>();
        for (var match : matches.path("documents")) {
            if (!match.path("category_name").asText("").contains("주거시설")) continue;
            String parcel = match.path("address_name").asText("").strip();
            if (parcel.isBlank() || parcels.containsKey(parcel)) continue;
            for (var item : addresses(fetch(parcel, 1)).items()) {
                if (!item.isDetailedParcel() || !parcel.equals(item.addressText())) continue;
                parcels.put(parcel, new AddressItem(
                    item.addressText(), item.roadAddressText(), match.path("place_name").asText(),
                    item.bjdCode(), item.sggCode(), item.bjdongCode(), item.platGbCd(),
                    item.bun(), item.ji(), item.umdName(), true));
            }
            if (parcels.size() >= Math.min(size, 5)) break;
        }
        return new AddressResult(new ArrayList<>(parcels.values()), !matches.path("meta").path("is_end").asBoolean(true));
    }

    private AddressResult addresses(JsonNode data) {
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
                    address.path("address_name").asText(item.path("address_name").asText()),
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
        synchronized (openCoordinates) {
            var point = openCoordinates.get(address);
            if (point != null) return point;
        }
        var saved = mapper.cached("osm-coordinate:" + Integer.toHexString(address.hashCode()));
        if (saved != null) {
            var coordinate = json.readValue(saved, AddressCoordinates.class);
            if (address.equals(coordinate.addressText())) return coordinate;
        }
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
            "KAKAO_LOCAL",
            legal.path("main_address_no").asText("").isBlank() ? "DONG_CENTER" : "PARCEL");
    }

    public NearbyPlaces nearby(
        BigDecimal latitude, BigDecimal longitude, String category, int radius) {
        String keyword = switch (category) {
            case "APT" -> "아파트";
            case "OFFICETEL" -> "오피스텔";
            default -> null;
        };
        String endpoint = keyword != null
            ? "https://dapi.kakao.com/v2/local/search/keyword.json?query=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
            : "https://dapi.kakao.com/v2/local/search/category.json?category_group_code=" + category;
        String base = endpoint + "&x=" + longitude + "&y=" + latitude + "&radius=" + radius + "&size=15";
        var unique = new LinkedHashMap<String, NearbyPlaces.Place>();
        boolean more = false;
        // A distance page also contains entrances, shops and individual blocks.
        // Supplement it with subsequent pages and relevance-ranked complexes.
        var sorts = keyword == null ? List.of("distance") : List.of("distance", "accuracy");
        for (String sort : sorts) {
            int pages = keyword != null && "distance".equals(sort) ? 3 : 1;
            for (int page = 1; page <= pages; page++) {
                JsonNode data;
                try {
                    data = fetchUrl(base + "&sort=" + sort + "&page=" + page);
                } catch (BusinessException unavailable) {
                    if (unique.isEmpty()) throw unavailable;
                    more = true;
                    break;
                }
                for (var item : data.path("documents")) {
                    String name = item.path("place_name").asText("");
                    if (keyword != null && (!item.path("category_name").asText("").endsWith(keyword)
                        || name.matches(".*(상가|정문|후문|관리사무소|예정).*"))) continue;
                    String id = item.path("id").asText();
                    String address = keyword != null || item.path("road_address_name").asText("").isBlank()
                        ? item.path("address_name").asText() : item.path("road_address_name").asText();
                    unique.putIfAbsent(id, new NearbyPlaces.Place(id, name, address,
                        new BigDecimal(item.path("y").asText()), new BigDecimal(item.path("x").asText()),
                        item.path("distance").asInt(), "https://place.map.kakao.com/" + id));
                }
                if (data.path("meta").path("is_end").asBoolean(true)) break;
                if (page == pages) more = true;
            }
        }
        int limit = keyword == null ? 15 : 30;
        var items = unique.values().stream()
            .sorted(Comparator.comparingInt(NearbyPlaces.Place::distanceMeters)).limit(limit).toList();
        return new NearbyPlaces(category, items, more || unique.size() > limit, "KAKAO_LOCAL");
    }

    String districtCode(String dong) {
        for (var doc : fetch(dong, 5).path("documents")) {
            var address = doc.path("address");
            String code = address.path("b_code").asText("");
            if (dong.equals(address.path("address_name").asText()) && code.matches("[0-9]{10}"))
                return code.substring(0, 5);
        }
        return null;
    }

    private JsonNode fetch(String query, int size) {
        return fetchUrl("https://dapi.kakao.com/v2/local/search/address.json?query="
            + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8) + "&size=" + size);
    }

    private synchronized JsonNode fetchUrl(String url) {
        String cacheKey = url;
        var stored = cache.get(cacheKey);
        if (stored != null && stored.expires() > System.currentTimeMillis()) return stored.value();
        if (key.isBlank()) throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        try {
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
