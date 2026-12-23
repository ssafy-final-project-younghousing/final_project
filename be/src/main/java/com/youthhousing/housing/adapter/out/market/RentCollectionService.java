package com.youthhousing.housing.adapter.out.market;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.external.PublicDataClient;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.application.port.out.market.GeocodingPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.TransactionItem;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.w3c.dom.Element;
import tools.jackson.databind.json.JsonMapper;
import static com.youthhousing.common.external.PublicDataClient.text;

/** 시군구·주택 유형·계약월별 완전한 페이지를 모은 뒤 한 번에 캐시를 교체합니다. */
@Service
@Profile("!api-contract")
public class RentCollectionService {
    // Dependencies
    private final PublicDataClient client;
    private final HousingMapper mapper;
    private final JsonMapper json;
    private final GeocodingPort geocoding;
    private final Cache<String, TradeRow[]> rowCache = Caffeine.newBuilder()
        .maximumSize(400)
        .expireAfterWrite(Duration.ofMinutes(10))
        .build();
    private final ConcurrentHashMap<String, CompletableFuture<TradeRow[]>> inFlight = new ConcurrentHashMap<>();
    private final List<Consumer<String>> districtListeners = new CopyOnWriteArrayList<>();

    public record TradeRow(
        String umdName,
        TransactionItem transaction,
        String parcel) {
        public TradeRow(String umdName, TransactionItem transaction) {
            this(umdName, transaction, null);
        }
    }

    // Constructor
    public RentCollectionService(
        PublicDataClient client,
        HousingMapper mapper,
        JsonMapper json,
        GeocodingPort geocoding) {
        this.client = client;
        this.mapper = mapper;
        this.json = json;
        this.geocoding = geocoding;
    }

    // Business methods
    public void registerDistrictListener(Consumer<String> listener) {
        if (listener != null) {
            districtListeners.add(listener);
        }
    }

    public int collect(String sgg, PropertyType type, YearMonth month) {
        return collect(sgg, type, month, true);
    }

    /** 전역 synchronized 대신 L1 Caffeine + 키 단위 Single-Flight로 다른 시군구 요청의 병렬성을 보존합니다. */
    public TradeRow[] mapRows(String sgg, PropertyType type, YearMonth month) {
        String cacheKey = key(sgg, type, month);
        TradeRow[] cached = rowCache.getIfPresent(cacheKey);
        if (cached != null) {
            return cached;
        }
        CompletableFuture<TradeRow[]> created = new CompletableFuture<>();
        CompletableFuture<TradeRow[]> existing = inFlight.putIfAbsent(cacheKey, created);
        if (existing != null) {
            return existing.join();
        }
        try {
            String payload = mapper.cached(cacheKey);
            if (payload == null || (!"[]".equals(payload) && !payload.contains("\"parcel\""))) {
                collect(sgg, type, month, false);
                payload = mapper.cached(cacheKey);
            }
            TradeRow[] rows = json.readValue(payload, TradeRow[].class);
            rowCache.put(cacheKey, rows);
            created.complete(rows);
            return rows;
        } catch (RuntimeException | Error ex) {
            created.completeExceptionally(ex);
            throw ex;
        } finally {
            inFlight.remove(cacheKey, created);
        }
    }

    public static String key(String sgg, PropertyType type, YearMonth month) {
        return "rent-month:" + sgg + ":" + type + ":" + month;
    }

    public static TradeRow parse(Element item, PropertyType type, String sgg) {
        String name = switch (type) {
            case APARTMENT -> text(item, "aptNm");
            case OFFICETEL -> text(item, "offiNm");
            case MULTI_FAMILY -> text(item, "mhouseNm");
            default -> "단독·다가구";
        };
        String area = text(item, type == PropertyType.SINGLE_FAMILY ? "totalFloorAr" : "excluUseAr");
        long rent = money(text(item, "monthlyRent"));
        var date = LocalDate.of(
            Integer.parseInt(text(item, "dealYear")),
            Integer.parseInt(text(item, "dealMonth")),
            Integer.parseInt(text(item, "dealDay")));
        String raw = sgg + ":" + type + ":" + item.getTextContent();
        return new TradeRow(
            text(item, "umdNm"),
            new TransactionItem(
                stableId(raw),
                type,
                rent == 0 ? LeaseType.JEONSE : LeaseType.MONTHLY_RENT,
                name,
                text(item, "houseType"),
                new BigDecimal(area),
                type == PropertyType.SINGLE_FAMILY ? "TOTAL_FLOOR_AREA" : "EXCLUSIVE_AREA",
                text(item, "floor").isBlank() ? null : Integer.valueOf(text(item, "floor")),
                date,
                money(text(item, "deposit")),
                rent,
                text(item, "contractType"),
                text(item, "useRRRight")),
            text(item, "jibun"));
    }

    public static long stableId(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.wrap(digest).getLong() & 0x001fffffffffffffL;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // Private helpers
    private int collect(String sgg, PropertyType type, YearMonth month, boolean includeDongs) {
        if (!sgg.matches("[0-9]{5}") || type == PropertyType.ALL) {
            throw new IllegalArgumentException("시군구·주택 유형을 확인하세요.");
        }
        String suffix = switch (type) {
            case APARTMENT -> "AptRent";
            case OFFICETEL -> "OffiRent";
            case MULTI_FAMILY -> "RHRent";
            case SINGLE_FAMILY -> "SHRent";
            default -> throw new IllegalArgumentException("주택 유형을 확인하세요.");
        };
        String endpoint = "https://apis.data.go.kr/1613000/RTMSDataSvc" + suffix + "/getRTMSDataSvc" + suffix;
        var rows = new ArrayList<TradeRow>();
        int expected = -1;
        for (int page = 1; page <= 100; page++) {
            var document = PublicDataClient.xml(client.get(endpoint, Map.of(
                "LAWD_CD", sgg,
                "DEAL_YMD", month.format(DateTimeFormatter.ofPattern("yyyyMM")),
                "pageNo", String.valueOf(page),
                "numOfRows", "1000")));
            if (includeDongs && type == PropertyType.OFFICETEL && mapper.cached("legal-dong-list:v2:" + sgg) == null) {
                var items = PublicDataClient.elements(document, "item");
                if (!items.isEmpty()) {
                    collectLegalDongs(sgg, text(items.getFirst(), "sggNm"));
                }
            }
            expected = Integer.parseInt(text(document.getDocumentElement(), "totalCount"));
            for (var item : PublicDataClient.elements(document, "item")) {
                rows.add(parse(item, type, sgg));
            }
            if (rows.size() >= expected) {
                break;
            }
            if (PublicDataClient.elements(document, "item").isEmpty()) {
                throw new IllegalStateException("실거래 페이지가 누락되었습니다.");
            }
        }
        if (rows.size() != expected) {
            throw new IllegalStateException("실거래 수집 건수가 다릅니다.");
        }
        String cacheKey = key(sgg, type, month);
        mapper.cache(cacheKey, json.writeValueAsString(rows), endpoint);
        evictDistrict(sgg);
        return rows.size();
    }

    private void evictDistrict(String sgg) {
        String prefix = "rent-month:" + sgg + ":";
        rowCache.asMap().keySet().removeIf(k -> k.startsWith(prefix));
        for (Consumer<String> listener : districtListeners) {
            listener.accept(sgg);
        }
    }

    private void collectLegalDongs(String sgg, String name) {
        if (name.isBlank()) {
            return;
        }
        String endpoint = "https://apis.data.go.kr/1741000/StanReginCd/getStanReginCdList";
        var root = json.readTree(client.get(endpoint, Map.of(
            "locatadd_nm", name, "type", "json", "numOfRows", "1000", "pageNo", "1")));
        var records = root.path("StanReginCd");
        if (!"INFO-0".equals(records.path(0).path("head").path(2).path("RESULT").path("resultCode").asText())) {
            throw new IllegalStateException("법정동 코드 수집 실패");
        }
        int count = 0;
        for (var row : records.path(1).path("row")) {
            String code = row.path("region_cd").asText();
            if (code.startsWith(sgg) && code.length() == 10 && !code.endsWith("00000")) {
                mapper.cache("legal-dong:" + code, json.writeValueAsString(Map.of(
                    "umdName", row.path("locallow_nm").asText())), endpoint);
                try {
                    geocoding.coordinates(row.path("locatadd_nm").asText());
                } catch (BusinessException unavailable) {
                    // A missing coordinate must not discard a complete rental month.
                }
                count++;
            }
        }
        if (count > 0) {
            mapper.cache("legal-dong-list:v2:" + sgg, "{}", endpoint);
        }
    }

    private static long money(String value) {
        return Long.parseLong(value.replace(",", "").strip());
    }
}
