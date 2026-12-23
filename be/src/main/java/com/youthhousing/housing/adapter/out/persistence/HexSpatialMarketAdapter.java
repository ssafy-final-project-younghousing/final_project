package com.youthhousing.housing.adapter.out.persistence;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.uber.h3core.H3Core;
import com.uber.h3core.util.LatLng;
import com.youthhousing.housing.adapter.out.market.ApartmentComplexCoordinateService;
import com.youthhousing.housing.adapter.out.market.ApartmentComplexCoordinateService.CoordinateChangeEvent;
import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.application.port.out.market.HexClusterPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.ClusterSummary;
import com.youthhousing.housing.application.result.market.HexClusterItem;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import com.youthhousing.housing.application.result.market.HexDiagnostics;
import com.youthhousing.housing.application.result.market.HexDongRef;
import com.youthhousing.housing.application.result.market.HexUnmatchedDong;
import com.youthhousing.housing.application.result.market.TransactionItem;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * H3 육각형 공간 집계 어댑터.
 * <ul>
 *   <li>아파트 거래는 영속 저장된 단지 대표점(apartment_complex_coordinate) 기준 H3 셀로 집계(COMPLEX_V2)</li>
 *   <li>비아파트 거래는 기존 법정동 중심점 기준 H3 셀로 집계(DONG_V1), ALL은 혼합(HYBRID_V2)</li>
 *   <li>좌표 미매칭 아파트 거래는 셀 통계에 섞지 않고 unmatchedDongs로 분리 반환</li>
 *   <li>L1 Caffeine + L2 rent_hex_summary(집계 버전 분리) + Per-Key Single-Flight</li>
 * </ul>
 */
@Component
@Profile("!api-contract")
public class HexSpatialMarketAdapter implements HexClusterPort {
    private static final Logger log = LoggerFactory.getLogger(HexSpatialMarketAdapter.class);
    private static final long SOFT_TTL_MS = Duration.ofMinutes(5).toMillis();
    private static final long DONG_CENTER_TTL_MS = Duration.ofSeconds(60).toMillis();
    private static final long VERSION_TTL_MS = Duration.ofSeconds(30).toMillis();
    public static final String AGG_COMPLEX_V2 = "COMPLEX_V2";
    public static final String AGG_HYBRID_V2 = "HYBRID_V2";
    public static final String AGG_DONG_V1 = "DONG_V1";

    // Dependencies
    private final HousingMapper mapper;
    private final JsonMapper json;
    private final H3Core h3;
    private final Cache<String, CachedHexCell> l1Cache = Caffeine.newBuilder()
        .maximumSize(5_000)
        .expireAfterWrite(Duration.ofMinutes(10))
        .build();
    private final Cache<String, List<HexUnmatchedDong>> unmatchedCache = Caffeine.newBuilder()
        .maximumSize(1_000)
        .expireAfterWrite(Duration.ofMinutes(10))
        .build();
    private final ConcurrentHashMap<String, CompletableFuture<LoadOutcome>> inFlight = new ConcurrentHashMap<>();
    private final ExecutorService swrExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private volatile CachedDongs cachedDongs;
    private volatile CachedVersion cachedVersion;

    private record DongPoint(
        String bjdCode,
        String sggCode,
        String umdName,
        double lat,
        double lng) {}

    private record CachedDongs(
        List<DongPoint> dongs,
        long expiresAtMs) {}

    private record CachedVersion(
        String version,
        long expiresAtMs) {}

    private record CachedHexCell(
        HexClusterItem item,
        String dataVersion,
        long softExpiresAtMs,
        int matchedDongCount) {}

    private record TaggedTrade(
        String sggCode,
        String umdName,
        String parcel,
        TransactionItem transaction) {}

    private record LoadOutcome(
        Map<String, CachedHexCell> loaded,
        List<HexUnmatchedDong> unmatchedDongs,
        int l2Hits,
        int computed,
        int dbQueries,
        int matchedDongCount) {}

    // Constructor
    @Autowired
    public HexSpatialMarketAdapter(
        HousingMapper mapper,
        JsonMapper json,
        @Autowired(required = false) RentCollectionService rentCollectionService,
        @Autowired(required = false) ApartmentComplexCoordinateService coordinateService) {
        this(mapper, json);
        if (rentCollectionService != null) {
            rentCollectionService.registerDistrictListener(this::evictDistrict);
        }
        if (coordinateService != null) {
            coordinateService.registerChangeListener(this::evictCoordinateChange);
        }
    }

    public HexSpatialMarketAdapter(HousingMapper mapper, JsonMapper json) {
        this.mapper = mapper;
        this.json = json;
        try {
            this.h3 = H3Core.newInstance();
        } catch (IOException e) {
            throw new IllegalStateException("H3 공간 인덱스 엔진 초기화에 실패했습니다.", e);
        }
    }

    // Business methods
    public static String aggregationVersionFor(PropertyType propertyType) {
        if (propertyType == PropertyType.APARTMENT) {
            return AGG_COMPLEX_V2;
        }
        if (propertyType == PropertyType.ALL) {
            return AGG_HYBRID_V2;
        }
        return AGG_DONG_V1;
    }

    @Override
    public HexClusterResult hexClusters(
        int resolution,
        List<String> hexIds,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        Long maxMonthlyBudgetManwon) {
        long startNs = System.nanoTime();
        for (String hexId : hexIds) {
            if (!h3.isValidCell(hexId) || h3.getResolution(hexId) != resolution) {
                throw new IllegalArgumentException("유효하지 않은 H3 셀 또는 해상도 불일치: " + hexId);
            }
        }
        String aggVersion = aggregationVersionFor(propertyType);
        String baseVersion = currentDataVersion();
        String dataVersion = aggVersion + ":" + baseVersion;
        long nowMs = System.currentTimeMillis();
        Map<String, CachedHexCell> resolved = new LinkedHashMap<>(hexIds.size());
        List<String> l1Misses = new ArrayList<>();
        List<String> staleRefresh = new ArrayList<>();
        int l1Hits = 0;
        int matchedDongs = 0;
        for (String hexId : hexIds) {
            String key = cellCacheKey(resolution, propertyType, leaseType, months, aggVersion, hexId);
            CachedHexCell entry = l1Cache.getIfPresent(key);
            if (entry != null && dataVersion.equals(entry.dataVersion())) {
                l1Hits++;
                matchedDongs += entry.matchedDongCount();
                resolved.put(hexId, entry);
                if (nowMs >= entry.softExpiresAtMs()) {
                    staleRefresh.add(hexId);
                }
            } else {
                l1Misses.add(hexId);
            }
        }
        if (!staleRefresh.isEmpty()) {
            triggerBackgroundRefresh(
                resolution, propertyType, leaseType, months, aggVersion, dataVersion, staleRefresh);
        }
        int l2Hits = 0;
        int computed = 0;
        int dbQueries = 0;
        boolean singleFlightShared = false;
        List<HexUnmatchedDong> unmatchedDongs = List.of();
        String unmatchedKey = unmatchedCacheKey(resolution, propertyType, leaseType, months, dataVersion, hexIds);
        if (!l1Misses.isEmpty()) {
            String flightKey = resolution + ":" + propertyType + ":" + leaseType + ":"
                + months + ":" + dataVersion + ":" + String.join(",", l1Misses);
            AtomicBoolean isLeader = new AtomicBoolean(false);
            CompletableFuture<LoadOutcome> future = inFlight.computeIfAbsent(flightKey, ignored -> {
                isLeader.set(true);
                return new CompletableFuture<>();
            });
            LoadOutcome outcome;
            if (isLeader.get()) {
                try {
                    outcome = loadMissingCells(
                        resolution,
                        propertyType,
                        leaseType,
                        months,
                        aggVersion,
                        dataVersion,
                        l1Misses);
                    future.complete(outcome);
                } catch (RuntimeException | Error ex) {
                    future.completeExceptionally(ex);
                    throw ex;
                } finally {
                    inFlight.remove(flightKey, future);
                }
                l2Hits = outcome.l2Hits();
                computed = outcome.computed();
                dbQueries = outcome.dbQueries();
                matchedDongs += outcome.matchedDongCount();
            } else {
                singleFlightShared = true;
                outcome = future.join();
                l2Hits = outcome.l2Hits();
                computed = outcome.computed();
                matchedDongs += outcome.matchedDongCount();
            }
            for (String hexId : l1Misses) {
                CachedHexCell cell = outcome.loaded().get(hexId);
                if (cell != null) {
                    resolved.put(hexId, cell);
                }
            }
            unmatchedDongs = outcome.unmatchedDongs();
            unmatchedCache.put(unmatchedKey, unmatchedDongs);
        } else {
            List<HexUnmatchedDong> cachedUnmatched = unmatchedCache.getIfPresent(unmatchedKey);
            if (cachedUnmatched != null) {
                unmatchedDongs = cachedUnmatched;
            }
        }
        List<HexClusterItem> items = new ArrayList<>();
        for (String hexId : hexIds) {
            CachedHexCell cell = resolved.get(hexId);
            if (cell != null && cell.item() != null) {
                items.add(applyBudget(cell.item(), leaseType, maxMonthlyBudgetManwon));
            }
        }
        int typeFactor = propertyType == PropertyType.ALL ? 4 : 1;
        int estimatedLegacyQueries = Math.max(matchedDongs, hexIds.size()) * typeFactor * months;
        String cacheTier = resolveCacheTier(singleFlightShared, l1Hits, l2Hits, computed, hexIds.size());
        String etag = buildEtag(
            aggVersion,
            dataVersion,
            resolution,
            propertyType,
            leaseType,
            months,
            maxMonthlyBudgetManwon,
            hexIds);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        HexDiagnostics diagnostics = new HexDiagnostics(
            hexIds.size(),
            l1Hits,
            l2Hits,
            computed,
            dbQueries,
            estimatedLegacyQueries,
            elapsedMs,
            cacheTier,
            singleFlightShared,
            dataVersion,
            etag);
        return new HexClusterResult(
            resolution,
            propertyType,
            leaseType,
            months,
            maxMonthlyBudgetManwon,
            aggVersion,
            items,
            unmatchedDongs,
            diagnostics);
    }

    /** 시군구 캐시 갱신 시 해당 시군구의 L1·L2 공간 집계를 원자적으로 무효화합니다. */
    public void evictDistrict(String sggCode) {
        if (sggCode == null || sggCode.isBlank()) {
            return;
        }
        l1Cache.invalidateAll();
        unmatchedCache.invalidateAll();
        cachedDongs = null;
        cachedVersion = null;
        try {
            mapper.deleteHexSummariesBySgg("%" + sggCode + "%");
        } catch (RuntimeException ex) {
            log.warn("Failed to delete rent_hex_summary for sgg {}", sggCode, ex);
        }
    }

    /**
     * 단지 좌표 신규 등록·정정 시 이전·새 셀의 모든 해상도(7·8), 빈 결과,
     * dataVersion과 ETag를 함께 무효화합니다.
     */
    public void evictCoordinateChange(CoordinateChangeEvent event) {
        if (event == null) {
            return;
        }
        l1Cache.invalidateAll();
        unmatchedCache.invalidateAll();
        cachedVersion = null;
        Set<String> res7Ids = new LinkedHashSet<>();
        if (event.oldH3Res7() != null && !event.oldH3Res7().isBlank()) {
            res7Ids.add(event.oldH3Res7());
        }
        if (event.newH3Res7() != null && !event.newH3Res7().isBlank()) {
            res7Ids.add(event.newH3Res7());
        }
        Set<String> res8Ids = new LinkedHashSet<>();
        if (event.oldH3Res8() != null && !event.oldH3Res8().isBlank()) {
            res8Ids.add(event.oldH3Res8());
        }
        if (event.newH3Res8() != null && !event.newH3Res8().isBlank()) {
            res8Ids.add(event.newH3Res8());
        }
        try {
            if (!res7Ids.isEmpty()) {
                mapper.deleteHexSummariesByHexIds(7, new ArrayList<>(res7Ids));
            }
            if (!res8Ids.isEmpty()) {
                mapper.deleteHexSummariesByHexIds(8, new ArrayList<>(res8Ids));
            }
            if (event.sggCode() != null && !event.sggCode().isBlank()) {
                mapper.deleteHexSummariesBySgg("%" + event.sggCode() + "%");
            }
        } catch (RuntimeException ex) {
            log.warn("Failed to evict rent_hex_summary for coordinate change {}", event, ex);
        }
    }

    @PreDestroy
    public void shutdown() {
        swrExecutor.shutdown();
    }

    // Private helpers
    private LoadOutcome loadMissingCells(
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        String aggVersion,
        String dataVersion,
        List<String> missingCells) {
        AtomicInteger dbQueries = new AtomicInteger(0);
        Map<String, CachedHexCell> loaded = new LinkedHashMap<>(missingCells.size());
        List<String> stillMissing = new ArrayList<>();
        int l2Hits = 0;
        int matchedDongs = 0;
        long softExpires = System.currentTimeMillis() + SOFT_TTL_MS;

        dbQueries.incrementAndGet();
        List<RentHexSummaryRow> rows = mapper.findHexSummaries(
            resolution,
            propertyType.name(),
            leaseType.name(),
            months,
            aggVersion,
            missingCells);
        Map<String, RentHexSummaryRow> byHex = new HashMap<>();
        if (rows != null) {
            for (RentHexSummaryRow row : rows) {
                if (row != null
                    && aggVersion.equals(row.aggregationVersion())
                    && dataVersion.equals(row.dataVersion())) {
                    byHex.put(row.hexId(), row);
                }
            }
        }
        for (String hexId : missingCells) {
            RentHexSummaryRow row = byHex.get(hexId);
            if (row != null) {
                HexClusterItem item = fromRow(row);
                int dongCount = item.dongs().size();
                CachedHexCell cell = new CachedHexCell(item, dataVersion, softExpires, dongCount);
                l1Cache.put(
                    cellCacheKey(resolution, propertyType, leaseType, months, aggVersion, hexId),
                    cell);
                loaded.put(hexId, cell);
                l2Hits++;
                matchedDongs += dongCount;
            } else {
                stillMissing.add(hexId);
            }
        }
        if (stillMissing.isEmpty()) {
            return new LoadOutcome(loaded, List.of(), l2Hits, 0, dbQueries.get(), matchedDongs);
        }

        List<DongPoint> allDongs = loadDongPoints();
        Map<String, List<DongPoint>> dongsByHex = new HashMap<>();
        Map<String, DongPoint> dongByKey = new HashMap<>();
        for (DongPoint dong : allDongs) {
            String cellId = h3.latLngToCellAddress(dong.lat(), dong.lng(), resolution);
            dongsByHex.computeIfAbsent(cellId, ignored -> new ArrayList<>()).add(dong);
            dongByKey.putIfAbsent(dong.sggCode() + ":" + dong.umdName(), dong);
        }

        boolean usesComplexCoords = propertyType == PropertyType.APARTMENT || propertyType == PropertyType.ALL;
        Set<String> neededSggs = new LinkedHashSet<>();
        for (String hexId : stillMissing) {
            for (DongPoint dong : dongsByHex.getOrDefault(hexId, List.of())) {
                neededSggs.add(dong.sggCode());
                matchedDongs++;
            }
        }

        Map<String, ApartmentComplexCoordinateRow> verifiedCoordsByKey = new HashMap<>();
        if (usesComplexCoords) {
            dbQueries.incrementAndGet();
            List<ApartmentComplexCoordinateRow> cellComplexes =
                mapper.findVerifiedComplexCoordinatesByH3(resolution, stillMissing);
            if (cellComplexes != null) {
                for (ApartmentComplexCoordinateRow coord : cellComplexes) {
                    if (coord != null && coord.sggCode() != null) {
                        neededSggs.add(coord.sggCode());
                        verifiedCoordsByKey.put(coord.complexKey(), coord);
                    }
                }
            }
            if (!neededSggs.isEmpty()) {
                dbQueries.incrementAndGet();
                List<ApartmentComplexCoordinateRow> sggComplexes =
                    mapper.findComplexCoordinatesBySggs(new ArrayList<>(neededSggs));
                if (sggComplexes != null) {
                    for (ApartmentComplexCoordinateRow coord : sggComplexes) {
                        if (coord != null && "VERIFIED".equals(coord.status())) {
                            verifiedCoordsByKey.put(coord.complexKey(), coord);
                        }
                    }
                }
            }
        }

        List<TaggedTrade> rawTrades = loadRawTrades(neededSggs, propertyType, months, dbQueries);
        Map<String, List<TaggedTrade>> tradesByHex = new HashMap<>();
        Map<String, Integer> unmatchedCountsByDong = new LinkedHashMap<>();
        for (TaggedTrade tagged : rawTrades) {
            TransactionItem tx = tagged.transaction();
            if (leaseType != LeaseType.ALL && leaseType != tx.leaseType()) {
                continue;
            }
            if (tx.propertyType() == PropertyType.APARTMENT && usesComplexCoords) {
                String complexKey = ApartmentComplexKey.build(
                    tagged.sggCode(), tagged.umdName(), tx.buildingName(), tagged.parcel());
                ApartmentComplexCoordinateRow coord = verifiedCoordsByKey.get(complexKey);
                String targetCell = coord == null
                    ? null
                    : (resolution == 7 ? coord.h3Res7() : coord.h3Res8());
                if (targetCell != null && !targetCell.isBlank()) {
                    tradesByHex.computeIfAbsent(targetCell, ignored -> new ArrayList<>()).add(tagged);
                } else {
                    String dongKey = tagged.sggCode() + ":" + tagged.umdName();
                    unmatchedCountsByDong.merge(dongKey, 1, Integer::sum);
                }
            } else {
                DongPoint dong = dongByKey.get(tagged.sggCode() + ":" + tagged.umdName());
                if (dong != null) {
                    String dongCell = h3.latLngToCellAddress(dong.lat(), dong.lng(), resolution);
                    tradesByHex.computeIfAbsent(dongCell, ignored -> new ArrayList<>()).add(tagged);
                }
            }
        }

        List<HexUnmatchedDong> unmatchedDongs = buildUnmatchedDongs(unmatchedCountsByDong, dongByKey);
        int computed = 0;
        for (String hexId : stillMissing) {
            List<TaggedTrade> cellTrades = tradesByHex.getOrDefault(hexId, List.of());
            if (cellTrades.isEmpty()) {
                CachedHexCell emptyCell = new CachedHexCell(null, dataVersion, softExpires, 0);
                l1Cache.put(
                    cellCacheKey(resolution, propertyType, leaseType, months, aggVersion, hexId),
                    emptyCell);
                loaded.put(hexId, emptyCell);
                continue;
            }
            HexClusterItem item = aggregateCell(hexId, resolution, cellTrades, dongByKey, leaseType);
            if (item == null) {
                CachedHexCell emptyCell = new CachedHexCell(null, dataVersion, softExpires, 0);
                l1Cache.put(
                    cellCacheKey(resolution, propertyType, leaseType, months, aggVersion, hexId),
                    emptyCell);
                loaded.put(hexId, emptyCell);
                continue;
            }
            persistSummary(item, propertyType, leaseType, months, aggVersion, dataVersion);
            CachedHexCell cell = new CachedHexCell(item, dataVersion, softExpires, item.dongs().size());
            l1Cache.put(
                cellCacheKey(resolution, propertyType, leaseType, months, aggVersion, hexId),
                cell);
            loaded.put(hexId, cell);
            computed++;
        }
        return new LoadOutcome(loaded, unmatchedDongs, l2Hits, computed, dbQueries.get(), matchedDongs);
    }

    private List<TaggedTrade> loadRawTrades(
        Set<String> sggCodes,
        PropertyType propertyType,
        int months,
        AtomicInteger dbQueries) {
        if (sggCodes.isEmpty()) {
            return List.of();
        }
        var types = propertyType == PropertyType.ALL
            ? List.of(
                PropertyType.APARTMENT,
                PropertyType.OFFICETEL,
                PropertyType.MULTI_FAMILY,
                PropertyType.SINGLE_FAMILY)
            : List.of(propertyType);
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
        dbQueries.incrementAndGet();
        List<CacheEntryRow> entries = mapper.cachedByKeys(keys);
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        List<TaggedTrade> result = new ArrayList<>();
        for (CacheEntryRow entry : entries) {
            if (entry == null || entry.cacheKey() == null || entry.payload() == null) {
                continue;
            }
            String sgg = keyToSgg.get(entry.cacheKey());
            RentCollectionService.TradeRow[] rows = json.readValue(
                entry.payload(),
                RentCollectionService.TradeRow[].class);
            for (var row : rows) {
                result.add(new TaggedTrade(sgg, row.umdName(), row.parcel(), row.transaction()));
            }
        }
        return result;
    }

    private HexClusterItem aggregateCell(
        String hexId,
        int resolution,
        List<TaggedTrade> cellTrades,
        Map<String, DongPoint> dongByKey,
        LeaseType leaseType) {
        if (cellTrades.isEmpty()) {
            return null;
        }
        List<TransactionItem> all = new ArrayList<>(cellTrades.size());
        Map<String, Integer> countByDongKey = new LinkedHashMap<>();
        for (TaggedTrade tagged : cellTrades) {
            all.add(tagged.transaction());
            countByDongKey.merge(tagged.sggCode() + ":" + tagged.umdName(), 1, Integer::sum);
        }
        List<HexDongRef> dongRefs = new ArrayList<>(countByDongKey.size());
        for (var entry : countByDongKey.entrySet()) {
            String[] parts = entry.getKey().split(":", 2);
            String sgg = parts[0];
            String umd = parts.length > 1 ? parts[1] : "";
            DongPoint dp = dongByKey.get(entry.getKey());
            dongRefs.add(new HexDongRef(dp == null ? null : dp.bjdCode(), sgg, umd, entry.getValue()));
        }
        dongRefs.sort(Comparator.comparingInt(HexDongRef::txCount).reversed()
            .thenComparing(HexDongRef::umdName));

        LatLng center = h3.cellToLatLng(hexId);
        List<TransactionItem> monthlyItems = all.stream()
            .filter(item -> item.leaseType() == LeaseType.MONTHLY_RENT)
            .toList();
        List<TransactionItem> jeonseItems = all.stream()
            .filter(item -> item.leaseType() == LeaseType.JEONSE)
            .toList();
        ClusterSummary monthly = clusterSummary(monthlyItems);
        ClusterSummary jeonse = clusterSummary(jeonseItems);
        Long medianDeposit = null;
        Long medianRent = null;
        Long p25Rent = null;
        Long p75Rent = null;
        if (leaseType != LeaseType.ALL) {
            List<Long> deposits = all.stream().map(TransactionItem::depositManwon).sorted().toList();
            List<Long> rents = all.stream().map(TransactionItem::monthlyRentManwon).sorted().toList();
            medianDeposit = percentile(deposits, .5);
            medianRent = percentile(rents, .5);
            p25Rent = percentile(rents, .25);
            p75Rent = percentile(rents, .75);
        }
        return new HexClusterItem(
            hexId,
            resolution,
            BigDecimal.valueOf(center.lat).setScale(7, RoundingMode.HALF_UP),
            BigDecimal.valueOf(center.lng).setScale(7, RoundingMode.HALF_UP),
            all.size(),
            medianDeposit,
            medianRent,
            p25Rent,
            p75Rent,
            monthly,
            jeonse,
            dongRefs,
            all.size() >= 5 ? "NORMAL" : "INSUFFICIENT",
            null);
    }

    private static List<HexUnmatchedDong> buildUnmatchedDongs(
        Map<String, Integer> unmatchedCountsByDong,
        Map<String, DongPoint> dongByKey) {
        if (unmatchedCountsByDong.isEmpty()) {
            return List.of();
        }
        List<HexUnmatchedDong> result = new ArrayList<>(unmatchedCountsByDong.size());
        for (var entry : unmatchedCountsByDong.entrySet()) {
            String[] parts = entry.getKey().split(":", 2);
            String sgg = parts[0];
            String umd = parts.length > 1 ? parts[1] : "";
            DongPoint dp = dongByKey.get(entry.getKey());
            result.add(new HexUnmatchedDong(
                dp == null ? null : dp.bjdCode(),
                sgg,
                umd,
                entry.getValue(),
                "COORDINATE_UNMATCHED"));
        }
        result.sort(Comparator.comparingInt(HexUnmatchedDong::txCount).reversed()
            .thenComparing(HexUnmatchedDong::umdName));
        return Collections.unmodifiableList(result);
    }

    private void persistSummary(
        HexClusterItem item,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        String aggVersion,
        String dataVersion) {
        Set<String> sggs = new TreeSet<>();
        for (HexDongRef ref : item.dongs()) {
            sggs.add(ref.sggCode());
        }
        RentHexSummaryRow row = new RentHexSummaryRow(
            item.resolution(),
            propertyType.name(),
            leaseType.name(),
            months,
            aggVersion,
            item.hexId(),
            item.centerLat(),
            item.centerLng(),
            item.txCount(),
            item.medianDepositManwon(),
            item.medianRentManwon(),
            item.p25RentManwon(),
            item.p75RentManwon(),
            json.writeValueAsString(item.wolseSummary()),
            json.writeValueAsString(item.jeonseSummary()),
            json.writeValueAsString(item.dongs()),
            String.join(",", sggs),
            dataVersion,
            LocalDateTime.now(ZoneOffset.UTC));
        mapper.upsertHexSummary(row);
    }

    private HexClusterItem fromRow(RentHexSummaryRow row) {
        ClusterSummary monthly = json.readValue(row.monthlyJson(), ClusterSummary.class);
        ClusterSummary jeonse = json.readValue(row.jeonseJson(), ClusterSummary.class);
        List<HexDongRef> dongs = json.readValue(row.dongsJson(), new TypeReference<>() {});
        return new HexClusterItem(
            row.hexId(),
            row.resolution(),
            row.centerLat(),
            row.centerLng(),
            row.txCount(),
            row.medianDepositManwon(),
            row.medianRentManwon(),
            row.p25RentManwon(),
            row.p75RentManwon(),
            monthly,
            jeonse,
            dongs,
            row.txCount() >= 5 ? "NORMAL" : "INSUFFICIENT",
            null);
    }

    private HexClusterItem applyBudget(
        HexClusterItem item,
        LeaseType leaseType,
        Long maxMonthlyBudgetManwon) {
        if (maxMonthlyBudgetManwon == null || leaseType == LeaseType.JEONSE) {
            return item;
        }
        Long rent = leaseType == LeaseType.MONTHLY_RENT
            ? item.medianRentManwon()
            : item.wolseSummary().medianRentManwon();
        Boolean within = rent == null ? null : rent <= maxMonthlyBudgetManwon;
        return new HexClusterItem(
            item.hexId(),
            item.resolution(),
            item.centerLat(),
            item.centerLng(),
            item.txCount(),
            item.medianDepositManwon(),
            item.medianRentManwon(),
            item.p25RentManwon(),
            item.p75RentManwon(),
            item.wolseSummary(),
            item.jeonseSummary(),
            item.dongs(),
            item.sampleStatus(),
            within);
    }

    private List<DongPoint> loadDongPoints() {
        long now = System.currentTimeMillis();
        CachedDongs current = cachedDongs;
        if (current != null && now < current.expiresAtMs()) {
            return current.dongs();
        }
        List<String> payloads = mapper.dongCenters();
        if (payloads == null || payloads.isEmpty()) {
            return List.of();
        }
        List<DongPoint> points = new ArrayList<>(payloads.size());
        for (String payload : payloads) {
            var node = json.readTree(payload);
            String code = node.path("bjdCode").asText("");
            String umdName = node.path("umdName").asText("");
            if (code.length() != 10 || umdName.isBlank()) {
                continue;
            }
            points.add(new DongPoint(
                code,
                code.substring(0, 5),
                umdName,
                node.path("centerLat").asDouble(),
                node.path("centerLng").asDouble()));
        }
        List<DongPoint> snapshot = Collections.unmodifiableList(points);
        cachedDongs = new CachedDongs(snapshot, now + DONG_CENTER_TTL_MS);
        return snapshot;
    }

    private String currentDataVersion() {
        long now = System.currentTimeMillis();
        CachedVersion current = cachedVersion;
        if (current != null && now < current.expiresAtMs()) {
            return current.version();
        }
        String raw = mapper.latestRentDataVersion();
        String version = (raw == null || raw.isBlank()) ? "v0" : raw;
        if (current != null && !current.version().equals(version)) {
            cachedDongs = null;
        }
        cachedVersion = new CachedVersion(version, now + VERSION_TTL_MS);
        return version;
    }

    private void triggerBackgroundRefresh(
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        String aggVersion,
        String dataVersion,
        List<String> staleCells) {
        swrExecutor.submit(() -> {
            try {
                loadMissingCells(
                    resolution, propertyType, leaseType, months, aggVersion, dataVersion, staleCells);
            } catch (RuntimeException ex) {
                log.debug("SWR background refresh skipped for {} cells", staleCells.size(), ex);
            }
        });
    }

    private static String cellCacheKey(
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        String aggVersion,
        String hexId) {
        return resolution + ":" + propertyType + ":" + leaseType + ":"
            + months + ":" + aggVersion + ":" + hexId;
    }

    private static String unmatchedCacheKey(
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        String dataVersion,
        List<String> hexIds) {
        return resolution + ":" + propertyType + ":" + leaseType + ":"
            + months + ":" + dataVersion + ":" + String.join(",", hexIds);
    }

    private static String resolveCacheTier(
        boolean singleFlightShared,
        int l1Hits,
        int l2Hits,
        int computed,
        int total) {
        if (singleFlightShared) {
            return "SINGLE_FLIGHT_SHARED";
        }
        if (l1Hits == total) {
            return "L1_MEMORY";
        }
        if (computed == 0 && l2Hits > 0) {
            return l1Hits > 0 ? "L1_L2_MIXED" : "L2_READ_MODEL";
        }
        if (computed > 0 && (l1Hits > 0 || l2Hits > 0)) {
            return "MIXED_COMPUTED";
        }
        return "COLD_COMPUTED";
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

    private static String buildEtag(
        String aggVersion,
        String dataVersion,
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        Long budget,
        List<String> hexIds) {
        String basis = aggVersion + "|" + dataVersion + "|" + resolution + "|" + propertyType + "|"
            + leaseType + "|" + months + "|" + (budget == null ? "" : budget) + "|"
            + String.join(",", hexIds);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(basis.getBytes(StandardCharsets.UTF_8));
            return "W/\"hex-" + dataVersion + "-" + HexFormat.of().formatHex(digest).substring(0, 12) + "\"";
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
