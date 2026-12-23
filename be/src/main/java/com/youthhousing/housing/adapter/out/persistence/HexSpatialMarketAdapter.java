package com.youthhousing.housing.adapter.out.persistence;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.uber.h3core.H3Core;
import com.uber.h3core.util.LatLng;
import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.application.port.out.market.HexClusterPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.ClusterSummary;
import com.youthhousing.housing.application.result.market.HexClusterItem;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import com.youthhousing.housing.application.result.market.HexDiagnostics;
import com.youthhousing.housing.application.result.market.HexDongRef;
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
import java.time.YearMonth;
import java.time.ZoneOffset;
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
 *   <li>L1 Caffeine 인메모리 캐시(상한 5,000셀, Hard TTL 10분 / Soft TTL 5분 SWR)</li>
 *   <li>L2 DB Read-Model(rent_hex_summary, 복합 PK IN 조회)</li>
 *   <li>Per-Key Single-Flight(동시 Cold Miss 폭주 시 DB 1회만 실행)</li>
 *   <li>원본 시군구·유형·월 캐시 단일 IN 배치 조회 및 1회 JSON 파싱</li>
 * </ul>
 */
@Component
@Profile("!api-contract")
public class HexSpatialMarketAdapter implements HexClusterPort {
    private static final Logger log = LoggerFactory.getLogger(HexSpatialMarketAdapter.class);
    private static final long SOFT_TTL_MS = Duration.ofMinutes(5).toMillis();
    private static final long DONG_CENTER_TTL_MS = Duration.ofSeconds(60).toMillis();
    private static final long VERSION_TTL_MS = Duration.ofSeconds(30).toMillis();

    // Dependencies
    private final HousingMapper mapper;
    private final JsonMapper json;
    private final H3Core h3;
    private final Cache<String, CachedHexCell> l1Cache = Caffeine.newBuilder()
        .maximumSize(5_000)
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

    private record LoadOutcome(
        Map<String, CachedHexCell> loaded,
        int l2Hits,
        int computed,
        int dbQueries,
        int matchedDongCount) {}

    // Constructor
    @Autowired
    public HexSpatialMarketAdapter(
        HousingMapper mapper,
        JsonMapper json,
        RentCollectionService rentCollectionService) {
        this(mapper, json);
        if (rentCollectionService != null) {
            rentCollectionService.registerDistrictListener(this::evictDistrict);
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
        String dataVersion = currentDataVersion();
        long nowMs = System.currentTimeMillis();
        Map<String, CachedHexCell> resolved = new LinkedHashMap<>(hexIds.size());
        List<String> l1Misses = new ArrayList<>();
        List<String> staleRefresh = new ArrayList<>();
        int l1Hits = 0;
        int matchedDongs = 0;
        for (String hexId : hexIds) {
            String key = cellCacheKey(resolution, propertyType, leaseType, months, hexId);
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
            triggerBackgroundRefresh(resolution, propertyType, leaseType, months, dataVersion, staleRefresh);
        }
        int l2Hits = 0;
        int computed = 0;
        int dbQueries = 0;
        boolean singleFlightShared = false;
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
            items,
            diagnostics);
    }

    /** 시군구 캐시 갱신 시 해당 시군구의 L1·L2 공간 집계를 원자적으로 무효화합니다. */
    public void evictDistrict(String sggCode) {
        if (sggCode == null || sggCode.isBlank()) {
            return;
        }
        l1Cache.invalidateAll();
        cachedDongs = null;
        cachedVersion = null;
        try {
            mapper.deleteHexSummariesBySgg("%" + sggCode + "%");
        } catch (RuntimeException ex) {
            log.warn("Failed to delete rent_hex_summary for sgg {}", sggCode, ex);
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
            missingCells);
        Map<String, RentHexSummaryRow> byHex = new HashMap<>();
        if (rows != null) {
            for (RentHexSummaryRow row : rows) {
                if (row != null && dataVersion.equals(row.dataVersion())) {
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
                l1Cache.put(cellCacheKey(resolution, propertyType, leaseType, months, hexId), cell);
                loaded.put(hexId, cell);
                l2Hits++;
                matchedDongs += dongCount;
            } else {
                stillMissing.add(hexId);
            }
        }
        if (stillMissing.isEmpty()) {
            return new LoadOutcome(loaded, l2Hits, 0, dbQueries.get(), matchedDongs);
        }

        List<DongPoint> allDongs = loadDongPoints();
        Map<String, List<DongPoint>> dongsByHex = new HashMap<>();
        for (DongPoint dong : allDongs) {
            String cellId = h3.latLngToCellAddress(dong.lat(), dong.lng(), resolution);
            dongsByHex.computeIfAbsent(cellId, ignored -> new ArrayList<>()).add(dong);
        }
        Set<String> neededSggs = new LinkedHashSet<>();
        for (String hexId : stillMissing) {
            for (DongPoint dong : dongsByHex.getOrDefault(hexId, List.of())) {
                neededSggs.add(dong.sggCode());
                matchedDongs++;
            }
        }
        Map<String, List<TransactionItem>> tradesByDong = loadTradesByDong(
            neededSggs,
            propertyType,
            months,
            dbQueries);
        int computed = 0;
        for (String hexId : stillMissing) {
            List<DongPoint> cellDongs = dongsByHex.getOrDefault(hexId, List.of());
            if (cellDongs.isEmpty()) {
                CachedHexCell emptyCell = new CachedHexCell(null, dataVersion, softExpires, 0);
                l1Cache.put(cellCacheKey(resolution, propertyType, leaseType, months, hexId), emptyCell);
                loaded.put(hexId, emptyCell);
                continue;
            }
            HexClusterItem item = aggregateCell(
                hexId,
                resolution,
                cellDongs,
                tradesByDong,
                leaseType);
            if (item == null) {
                CachedHexCell emptyCell = new CachedHexCell(null, dataVersion, softExpires, cellDongs.size());
                l1Cache.put(cellCacheKey(resolution, propertyType, leaseType, months, hexId), emptyCell);
                loaded.put(hexId, emptyCell);
                continue;
            }
            persistSummary(item, propertyType, leaseType, months, dataVersion);
            CachedHexCell cell = new CachedHexCell(item, dataVersion, softExpires, cellDongs.size());
            l1Cache.put(cellCacheKey(resolution, propertyType, leaseType, months, hexId), cell);
            loaded.put(hexId, cell);
            computed++;
        }
        return new LoadOutcome(loaded, l2Hits, computed, dbQueries.get(), matchedDongs);
    }

    private Map<String, List<TransactionItem>> loadTradesByDong(
        Set<String> sggCodes,
        PropertyType propertyType,
        int months,
        AtomicInteger dbQueries) {
        Map<String, List<TransactionItem>> byDong = new HashMap<>();
        if (sggCodes.isEmpty()) {
            return byDong;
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
        Map<String, String> payloads = new HashMap<>();
        if (entries != null && !entries.isEmpty()) {
            for (CacheEntryRow entry : entries) {
                if (entry != null && entry.cacheKey() != null && entry.payload() != null) {
                    payloads.put(entry.cacheKey(), entry.payload());
                }
            }
        } else {
            for (String key : keys) {
                String value = mapper.cached(key);
                if (value != null) {
                    payloads.put(key, value);
                }
            }
        }
        for (var entry : payloads.entrySet()) {
            String sgg = keyToSgg.get(entry.getKey());
            RentCollectionService.TradeRow[] rows = json.readValue(
                entry.getValue(),
                RentCollectionService.TradeRow[].class);
            for (var row : rows) {
                byDong.computeIfAbsent(sgg + ":" + row.umdName(), ignored -> new ArrayList<>())
                    .add(row.transaction());
            }
        }
        return byDong;
    }

    private HexClusterItem aggregateCell(
        String hexId,
        int resolution,
        List<DongPoint> cellDongs,
        Map<String, List<TransactionItem>> tradesByDong,
        LeaseType leaseType) {
        List<TransactionItem> all = new ArrayList<>();
        List<HexDongRef> dongRefs = new ArrayList<>();
        for (DongPoint dong : cellDongs) {
            List<TransactionItem> dongTrades = tradesByDong
                .getOrDefault(dong.sggCode() + ":" + dong.umdName(), List.of())
                .stream()
                .filter(item -> leaseType == LeaseType.ALL || leaseType == item.leaseType())
                .toList();
            if (!dongTrades.isEmpty()) {
                all.addAll(dongTrades);
                dongRefs.add(new HexDongRef(dong.bjdCode(), dong.sggCode(), dong.umdName(), dongTrades.size()));
            }
        }
        if (all.isEmpty()) {
            return null;
        }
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
        dongRefs.sort(Comparator.comparingInt(HexDongRef::txCount).reversed()
            .thenComparing(HexDongRef::umdName));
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

    private void persistSummary(
        HexClusterItem item,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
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
        cachedVersion = new CachedVersion(version, now + VERSION_TTL_MS);
        return version;
    }

    private void triggerBackgroundRefresh(
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        String dataVersion,
        List<String> staleCells) {
        swrExecutor.submit(() -> {
            try {
                loadMissingCells(resolution, propertyType, leaseType, months, dataVersion, staleCells);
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
        String hexId) {
        return resolution + ":" + propertyType + ":" + leaseType + ":" + months + ":" + hexId;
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
        String dataVersion,
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        Long budget,
        List<String> hexIds) {
        String basis = dataVersion + "|" + resolution + "|" + propertyType + "|"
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
