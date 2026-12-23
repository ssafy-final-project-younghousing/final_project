package com.youthhousing.housing.adapter.out.persistence;

import com.youthhousing.common.error.BusinessException;
import com.youthhousing.common.error.ErrorCode;
import com.youthhousing.housing.adapter.out.market.BuildingLedgerAdapter;
import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.application.port.out.market.MarketDataPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.AddressResult;
import com.youthhousing.housing.application.result.market.BuildingView;
import com.youthhousing.housing.application.result.market.ClusterItem;
import com.youthhousing.housing.application.result.market.ClusterResult;
import com.youthhousing.housing.application.result.market.ClusterSummary;
import com.youthhousing.housing.application.result.market.Dong;
import com.youthhousing.housing.application.result.market.RentSummary;
import com.youthhousing.housing.application.result.market.TransactionItem;
import com.youthhousing.housing.application.result.market.TransactionResult;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@Profile("!api-contract")
public class CachedMarketAdapter implements MarketDataPort {
    // Dependencies
    private final HousingMapper mapper;
    private final KakaoAddressAdapter addresses;
    private final JsonMapper json;
    private final BuildingLedgerAdapter buildings;

    // Constructor
    public CachedMarketAdapter(
        HousingMapper mapper,
        JsonMapper json,
        KakaoAddressAdapter addresses,
        BuildingLedgerAdapter buildings) {
        this.mapper = mapper;
        this.json = json;
        this.addresses = addresses;
        this.buildings = buildings;
    }

    // Business methods
    @Override
    public AddressResult addressSearch(String query, int size) {
        return addresses.search(query, size);
    }

    @Override
    public BuildingView buildingLookup(
        String sggCode,
        String bjdongCode,
        String platGbCd,
        String bun,
        String ji) {
        return buildings.lookup(sggCode, bjdongCode, platGbCd, bun, ji);
    }

    /**
     * 뷰포트 내 동 개수 × 주택유형 × 개월 N×M DB 조회·JSON 파싱 병목을 제거하고,
     * 시군구·유형·월 캐시 키를 단일 IN 배치로 조회한 뒤 1회 파싱해 동별로 그룹핑합니다.
     */
    @Override
    public ClusterResult dongClusters(
        BigDecimal swLat,
        BigDecimal swLng,
        BigDecimal neLat,
        BigDecimal neLng,
        PropertyType type,
        LeaseType lease,
        String bucket,
        int months) {
        if (swLat.compareTo(neLat) >= 0
            || swLng.compareTo(neLng) >= 0
            || swLat.compareTo(BigDecimal.valueOf(-90)) < 0
            || neLat.compareTo(BigDecimal.valueOf(90)) > 0
            || swLng.compareTo(BigDecimal.valueOf(-180)) < 0
            || neLng.compareTo(BigDecimal.valueOf(180)) > 0
            || neLat.subtract(swLat).compareTo(BigDecimal.valueOf(2)) > 0
            || neLng.subtract(swLng).compareTo(BigDecimal.valueOf(2)) > 0
            || !"ALL".equals(bucket)) {
            throw new IllegalArgumentException("지도 범위·면적 구간을 확인하세요.");
        }
        var centers = mapper.dongCenters();
        if (centers.isEmpty()) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
        record VisibleDong(
            String bjdCode,
            String sggCode,
            String bjdongCode,
            String sidoName,
            String sigunguName,
            String umdName,
            BigDecimal lat,
            BigDecimal lng) {}
        var visible = new ArrayList<VisibleDong>();
        Set<String> sggCodes = new LinkedHashSet<>();
        for (String payload : centers) {
            var dong = json.readTree(payload);
            var lat = new BigDecimal(dong.path("centerLat").asText());
            var lng = new BigDecimal(dong.path("centerLng").asText());
            if (lat.compareTo(swLat) < 0
                || lat.compareTo(neLat) > 0
                || lng.compareTo(swLng) < 0
                || lng.compareTo(neLng) > 0) {
                continue;
            }
            String code = dong.path("bjdCode").asText();
            String sgg = code.substring(0, 5);
            visible.add(new VisibleDong(
                code,
                sgg,
                code.substring(5),
                dong.path("sidoName").asText(),
                dong.path("sigunguName").asText(),
                dong.path("umdName").asText(),
                lat,
                lng));
            sggCodes.add(sgg);
        }
        if (visible.isEmpty()) {
            return new ClusterResult(lease, bucket, months, List.of());
        }
        var types = expandPropertyTypes(type);
        var now = YearMonth.now();
        List<String> keys = new ArrayList<>(sggCodes.size() * types.size() * months);
        Map<String, String> keyToSgg = new HashMap<>();
        for (String sgg : sggCodes) {
            for (var property : types) {
                for (int offset = 0; offset < months; offset++) {
                    String cacheKey = RentCollectionService.key(sgg, property, now.minusMonths(offset));
                    keys.add(cacheKey);
                    keyToSgg.put(cacheKey, sgg);
                }
            }
        }
        Map<String, String> payloads = loadPayloadsBatch(keys);
        // No partial-window statistics: every requested month/type must have a complete cache.
        for (String required : keys) {
            if (payloads.get(required) == null) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
        }
        Map<String, List<TransactionItem>> byDong = new HashMap<>();
        for (var entry : payloads.entrySet()) {
            String sgg = keyToSgg.get(entry.getKey());
            RentCollectionService.TradeRow[] rows = json.readValue(
                entry.getValue(),
                RentCollectionService.TradeRow[].class);
            for (var row : rows) {
                String dongKey = sgg + ":" + row.umdName();
                byDong.computeIfAbsent(dongKey, ignored -> new ArrayList<>()).add(row.transaction());
            }
        }
        var items = new ArrayList<ClusterItem>(visible.size());
        for (var dong : visible) {
            var allDongItems = byDong.getOrDefault(dong.sggCode() + ":" + dong.umdName(), List.of());
            var filtered = allDongItems.stream()
                .filter(item -> lease == LeaseType.ALL || lease == item.leaseType())
                .sorted(Comparator.comparing(TransactionItem::dealDate).reversed()
                    .thenComparing(TransactionItem::id))
                .toList();
            var monthly = clusterSummary(filtered.stream()
                .filter(item -> item.leaseType() == LeaseType.MONTHLY_RENT)
                .toList());
            var jeonse = clusterSummary(filtered.stream()
                .filter(item -> item.leaseType() == LeaseType.JEONSE)
                .toList());
            Long medianDeposit = null;
            Long medianRent = null;
            if (lease != LeaseType.ALL && !filtered.isEmpty()) {
                medianDeposit = percentile(
                    filtered.stream().map(TransactionItem::depositManwon).sorted().toList(),
                    .5);
                medianRent = percentile(
                    filtered.stream().map(TransactionItem::monthlyRentManwon).sorted().toList(),
                    .5);
            }
            items.add(new ClusterItem(
                dong.bjdCode(),
                dong.sggCode(),
                dong.bjdongCode(),
                dong.sidoName(),
                dong.sigunguName(),
                dong.umdName(),
                dong.lat(),
                dong.lng(),
                "KAKAO_LEGAL_DONG",
                filtered.size(),
                medianDeposit,
                medianRent,
                monthly,
                jeonse,
                filtered.size() >= 5 ? "NORMAL" : "INSUFFICIENT"));
        }
        return new ClusterResult(lease, bucket, months, items);
    }

    @Override
    public TransactionResult dongTransactions(
        String bjdCode,
        PropertyType type,
        LeaseType lease,
        int months,
        BigDecimal area,
        BigDecimal tolerance,
        String bucket,
        int page,
        int size) {
        if (!bjdCode.matches("[0-9]{10}") || !"ALL".equals(bucket)) {
            throw new IllegalArgumentException("법정동·면적 구간을 확인하세요.");
        }
        return transactions(bjdCode, null, type, lease, months, area, tolerance, page, size);
    }

    public TransactionResult transactions(
        String bjdCode,
        String umdName,
        PropertyType type,
        LeaseType lease,
        int months,
        BigDecimal area,
        BigDecimal tolerance,
        int page,
        int size) {
        var rows = new ArrayList<RentCollectionService.TradeRow>();
        var types = expandPropertyTypes(type);
        var now = YearMonth.now();
        String sgg = bjdCode.substring(0, 5);
        List<String> keys = new ArrayList<>(types.size() * months);
        for (var property : types) {
            for (int offset = 0; offset < months; offset++) {
                keys.add(RentCollectionService.key(sgg, property, now.minusMonths(offset)));
            }
        }
        Map<String, String> payloads = loadPayloadsBatch(keys);
        // No partial-window statistics: every requested month/type must have a complete cache.
        for (String required : keys) {
            String payload = payloads.get(required);
            if (payload == null) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
            for (var row : json.readValue(payload, RentCollectionService.TradeRow[].class)) {
                rows.add(row);
            }
        }
        // Market records expose the legal-dong name rather than its code. Resolve the code with Kakao Local.
        String dongName = umdName;
        if (dongName == null) {
            String payload = mapper.cached("legal-dong:" + bjdCode);
            if (payload == null) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }
            dongName = json.readTree(payload).path("umdName").asText();
        }
        final String selectedDong = dongName;
        var items = rows.stream()
            .filter(row -> selectedDong.equals(row.umdName()))
            .map(RentCollectionService.TradeRow::transaction)
            .filter(item -> lease == LeaseType.ALL || lease == item.leaseType())
            .filter(item -> area == null || item.areaM2().subtract(area).abs()
                .compareTo(area.multiply(tolerance == null ? BigDecimal.TEN : tolerance)
                    .divide(BigDecimal.valueOf(100))) <= 0)
            .sorted(Comparator.comparing(TransactionItem::dealDate).reversed()
                .thenComparing(TransactionItem::id))
            .toList();
        var rents = items.stream().map(TransactionItem::monthlyRentManwon).sorted().toList();
        var deposits = items.stream().map(TransactionItem::depositManwon).sorted().toList();
        RentSummary summary = items.isEmpty() ? null : new RentSummary(
            rents.getFirst(),
            percentile(rents, .25),
            percentile(rents, .5),
            percentile(rents, .75),
            rents.getLast(),
            percentile(deposits, .5));
        return new TransactionResult(
            new Dong(bjdCode, sgg, bjdCode.substring(5), null, null, selectedDong),
            items.size() >= 5 ? "NORMAL" : "INSUFFICIENT",
            items.size(),
            summary,
            items.stream().skip((long) page * size).limit(size).toList(),
            page,
            size,
            items.size(),
            (long) (page + 1) * size < items.size());
    }

    // Private helpers
    private Map<String, String> loadPayloadsBatch(List<String> keys) {
        Map<String, String> result = new HashMap<>(keys.size());
        if (keys.isEmpty()) {
            return result;
        }
        List<CacheEntryRow> rows = mapper.cachedByKeys(keys);
        if (rows != null && !rows.isEmpty()) {
            for (CacheEntryRow row : rows) {
                if (row != null && row.cacheKey() != null && row.payload() != null) {
                    result.put(row.cacheKey(), row.payload());
                }
            }
            return result;
        }
        // Fallback for unit tests that only stub single-key mapper.cached(...).
        for (String key : keys) {
            String value = mapper.cached(key);
            if (value != null) {
                result.put(key, value);
            }
        }
        return result;
    }

    private static List<PropertyType> expandPropertyTypes(PropertyType type) {
        return type == PropertyType.ALL
            ? List.of(
                PropertyType.APARTMENT,
                PropertyType.OFFICETEL,
                PropertyType.MULTI_FAMILY,
                PropertyType.SINGLE_FAMILY)
            : List.of(type);
    }

    private static ClusterSummary clusterSummary(List<TransactionItem> items) {
        if (items.isEmpty()) {
            return new ClusterSummary(0, null, null);
        }
        return new ClusterSummary(
            items.size(),
            percentile(items.stream().map(TransactionItem::depositManwon).sorted().toList(), .5),
            percentile(items.stream().map(TransactionItem::monthlyRentManwon).sorted().toList(), .5));
    }

    private static Long percentile(List<Long> values, double fraction) {
        return values.get((int) Math.floor((values.size() - 1) * fraction));
    }
}
