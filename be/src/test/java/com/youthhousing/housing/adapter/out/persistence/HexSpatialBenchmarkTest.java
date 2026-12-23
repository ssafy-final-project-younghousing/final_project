package com.youthhousing.housing.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.uber.h3core.H3Core;
import com.youthhousing.housing.adapter.in.web.HousingInputExceptionHandler;
import com.youthhousing.housing.adapter.in.web.market.HexMapController;
import com.youthhousing.housing.adapter.out.market.BuildingLedgerAdapter;
import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.HexClusterItem;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import com.youthhousing.housing.application.result.market.TransactionItem;
import com.youthhousing.housing.application.service.market.HexClusterApplicationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

class HexSpatialBenchmarkTest {
    private static final List<DongFixture> DONGS = List.of(
        new DongFixture("3014010100", "30140", "은행동", 36.3286, 127.4274),
        new DongFixture("3014010200", "30140", "선화동", 36.3324, 127.4211),
        new DongFixture("3014010300", "30140", "목동", 36.3347, 127.4090),
        new DongFixture("3014010400", "30140", "중촌동", 36.3391, 127.4163),
        new DongFixture("3014010500", "30140", "대흥동", 36.3235, 127.4258),
        new DongFixture("3014010600", "30140", "문창동", 36.3168, 127.4316),
        new DongFixture("3014010700", "30140", "석교동", 36.3075, 127.4412),
        new DongFixture("3014010800", "30140", "대사동", 36.3177, 127.4168),
        new DongFixture("3014010900", "30140", "부사동", 36.3125, 127.4281),
        new DongFixture("3014011000", "30140", "용두동", 36.3289, 127.4042),
        new DongFixture("3014011100", "30140", "오류동", 36.3231, 127.4074),
        new DongFixture("3014011200", "30140", "태평동", 36.3256, 127.3924),
        new DongFixture("3014011300", "30140", "유천동", 36.3145, 127.3912),
        new DongFixture("3014011400", "30140", "문화동", 36.3149, 127.4063),
        new DongFixture("3014011500", "30140", "산성동", 36.3055, 127.3902),
        new DongFixture("3014011600", "30140", "사정동", 36.2981, 127.3881),
        new DongFixture("3014011700", "30140", "안영동", 36.2886, 127.3790),
        new DongFixture("3014011800", "30140", "호동", 36.3016, 127.4342),
        new DongFixture("3014011900", "30140", "옥계동", 36.3029, 127.4452),
        new DongFixture("3014012000", "30140", "구완동", 36.2712, 127.4190));

    private record DongFixture(
        String bjdCode,
        String sggCode,
        String umdName,
        double lat,
        double lng) {}

    @Test
    void legacyVsOptimizedDbQueriesAndLatency() throws Exception {
        JsonMapper json = JsonMapper.builder().build();
        H3Core h3 = H3Core.newInstance();
        Map<String, String> store = buildRentCacheStore(json, 12, 80);
        List<String> dongPayloads = buildDongPayloads(json);
        List<String> hexIds = DONGS.stream()
            .map(d -> h3.latLngToCellAddress(d.lat(), d.lng(), 8))
            .distinct()
            .sorted()
            .toList();

        // 1. Legacy N x M simulation (20 dongs x 4 types x 12 months = 960 DB calls & JSON parses)
        AtomicInteger legacyDbCalls = new AtomicInteger();
        AtomicInteger legacyJsonParses = new AtomicInteger();
        var legacyTypes = List.of(
            PropertyType.APARTMENT,
            PropertyType.OFFICETEL,
            PropertyType.MULTI_FAMILY,
            PropertyType.SINGLE_FAMILY);
        YearMonth now = YearMonth.now();
        long legacyStart = System.nanoTime();
        for (DongFixture dong : DONGS) {
            for (PropertyType pt : legacyTypes) {
                for (int m = 0; m < 12; m++) {
                    String key = RentCollectionService.key(dong.sggCode(), pt, now.minusMonths(m));
                    legacyDbCalls.incrementAndGet();
                    String payload = store.get(key);
                    json.readValue(payload, RentCollectionService.TradeRow[].class);
                    legacyJsonParses.incrementAndGet();
                }
            }
        }
        double legacyMs = (System.nanoTime() - legacyStart) / 1_000_000.0;

        // 2. Optimized CachedMarketAdapter.dongClusters (single IN batch query)
        AtomicInteger batchDbCalls = new AtomicInteger();
        AtomicInteger hexFindCalls = new AtomicInteger();
        Map<String, RentHexSummaryRow> l2Table = new ConcurrentHashMap<>();
        HousingMapper mapper = mockMapper(store, dongPayloads, batchDbCalls, hexFindCalls, l2Table, 0L);

        CachedMarketAdapter market = new CachedMarketAdapter(
            mapper,
            json,
            mock(KakaoAddressAdapter.class),
            mock(BuildingLedgerAdapter.class));
        long batchStart = System.nanoTime();
        var dongResult = market.dongClusters(
            new BigDecimal("36.25"),
            new BigDecimal("127.35"),
            new BigDecimal("36.38"),
            new BigDecimal("127.47"),
            PropertyType.ALL,
            LeaseType.MONTHLY_RENT,
            "ALL",
            12);
        double batchMs = (System.nanoTime() - batchStart) / 1_000_000.0;
        assertEquals(20, dongResult.items().size());
        assertEquals(1, batchDbCalls.get(), "dongClusters must execute 1 batch IN query");

        // 3. HexSpatialMarketAdapter Cold (L2 miss -> batch compute -> L2 upsert + L1 fill)
        batchDbCalls.set(0);
        hexFindCalls.set(0);
        HexSpatialMarketAdapter hexAdapter = new HexSpatialMarketAdapter(mapper, json);
        try {
            long coldStart = System.nanoTime();
            HexClusterResult cold = hexAdapter.hexClusters(
                8,
                hexIds,
                PropertyType.ALL,
                LeaseType.MONTHLY_RENT,
                12,
                60L);
            double coldMs = (System.nanoTime() - coldStart) / 1_000_000.0;
            assertFalse(cold.items().isEmpty());
            assertTrue(cold.diagnostics().dbQueries() <= 4);
            assertEquals("COLD_COMPUTED", cold.diagnostics().cacheTier());
            assertFalse(l2Table.isEmpty(), "Cold miss must persist L2 Read-Model rows");

            // 4. HexSpatialMarketAdapter L2 Read-Model Hit (fresh adapter = empty L1, populated L2)
            HexSpatialMarketAdapter restartedPod = new HexSpatialMarketAdapter(mapper, json);
            try {
                long l2Start = System.nanoTime();
                HexClusterResult l2Hit = restartedPod.hexClusters(
                    8,
                    hexIds,
                    PropertyType.ALL,
                    LeaseType.MONTHLY_RENT,
                    12,
                    60L);
                double l2Ms = (System.nanoTime() - l2Start) / 1_000_000.0;
                assertEquals(1, l2Hit.diagnostics().dbQueries());
                assertEquals(0, l2Hit.diagnostics().computedCells());
                assertEquals(hexIds.size(), l2Hit.diagnostics().l2HitCells());
                assertEquals("L2_READ_MODEL", l2Hit.diagnostics().cacheTier());

                // 5. HexSpatialMarketAdapter Warm L1 Caffeine Hit (0 DB queries)
                long warmStart = System.nanoTime();
                HexClusterResult warm = hexAdapter.hexClusters(
                    8,
                    hexIds,
                    PropertyType.ALL,
                    LeaseType.MONTHLY_RENT,
                    12,
                    50L);
                double warmMs = (System.nanoTime() - warmStart) / 1_000_000.0;
                assertEquals(0, warm.diagnostics().dbQueries());
                assertEquals(hexIds.size(), warm.diagnostics().l1HitCells());
                assertEquals("L1_MEMORY", warm.diagnostics().cacheTier());

                System.out.printf(
                    "[HEX-BENCHMARK] dongs=20 types=4 months=12 hexCells=%d | "
                        + "LEGACY db=%d parses=%d %.2fms | "
                        + "BATCH_DONG db=%d %.2fms | "
                        + "HEX_COLD db=%d %.2fms | "
                        + "HEX_L2_READMODEL db=%d %.2fms | "
                        + "HEX_L1_WARM db=%d %.2fms%n",
                    hexIds.size(),
                    legacyDbCalls.get(),
                    legacyJsonParses.get(),
                    legacyMs,
                    batchDbCalls.get(),
                    batchMs,
                    cold.diagnostics().dbQueries(),
                    coldMs,
                    l2Hit.diagnostics().dbQueries(),
                    l2Ms,
                    warm.diagnostics().dbQueries(),
                    warmMs);
            } finally {
                restartedPod.shutdown();
            }
        } finally {
            hexAdapter.shutdown();
        }
    }

    @Test
    void singleFlightPreventsCacheStampedeUnder100ConcurrentRequests() throws Exception {
        JsonMapper json = JsonMapper.builder().build();
        H3Core h3 = H3Core.newInstance();
        Map<String, String> store = buildRentCacheStore(json, 12, 40);
        List<String> dongPayloads = buildDongPayloads(json);
        List<String> hexIds = DONGS.stream()
            .limit(6)
            .map(d -> h3.latLngToCellAddress(d.lat(), d.lng(), 8))
            .distinct()
            .sorted()
            .toList();
        AtomicInteger batchDbCalls = new AtomicInteger();
        AtomicInteger hexFindCalls = new AtomicInteger();
        Map<String, RentHexSummaryRow> l2Table = new ConcurrentHashMap<>();
        HousingMapper mapper = mockMapper(store, dongPayloads, batchDbCalls, hexFindCalls, l2Table, 40L);
        HexSpatialMarketAdapter adapter = new HexSpatialMarketAdapter(mapper, json);

        int concurrency = 100;
        CountDownLatch ready = new CountDownLatch(concurrency);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<HexClusterResult>> futures = new ArrayList<>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < concurrency; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return adapter.hexClusters(
                        8,
                        hexIds,
                        PropertyType.ALL,
                        LeaseType.MONTHLY_RENT,
                        12,
                        60L);
                }));
            }
            ready.await();
            long t0 = System.nanoTime();
            start.countDown();
            List<HexClusterResult> results = new ArrayList<>(concurrency);
            for (Future<HexClusterResult> future : futures) {
                results.add(future.get());
            }
            double totalMs = (System.nanoTime() - t0) / 1_000_000.0;
            long sharedCount = results.stream()
                .filter(r -> r.diagnostics().singleFlightShared())
                .count();
            int expectedCount = results.getFirst().items().size();
            assertEquals(1, hexFindCalls.get(), "Single-Flight must collapse 100 misses into 1 L2 DB query");
            assertEquals(1, batchDbCalls.get(), "Single-Flight must collapse 100 misses into 1 batch trade query");
            assertTrue(sharedCount >= 90, "Expected at least 90 shared followers, got " + sharedCount);
            assertTrue(results.stream().allMatch(r -> r.items().size() == expectedCount));
            System.out.printf(
                "[HEX-BENCHMARK-CONCURRENCY] threads=%d l2Queries=%d batchQueries=%d sharedFollowers=%d totalWall=%.2fms%n",
                concurrency,
                hexFindCalls.get(),
                batchDbCalls.get(),
                sharedCount,
                totalMs);
        } finally {
            adapter.shutdown();
        }
    }

    @Test
    void emptyBatchDoesNotRetryEveryMonthAndProperty() throws Exception {
        var json = JsonMapper.builder().build();
        var dong = DONGS.getFirst();
        String cell = H3Core.newInstance().latLngToCellAddress(dong.lat(), dong.lng(), 8);
        var calls = new AtomicInteger();
        HousingMapper mapper = mockMapper(Map.of(), buildDongPayloads(json), calls,
            new AtomicInteger(), new ConcurrentHashMap<>(), 0L);
        var adapter = new HexSpatialMarketAdapter(mapper, json);
        try {
            var result = new HexClusterApplicationService(adapter).hexClusters(
                8, List.of(cell), PropertyType.ALL, LeaseType.MONTHLY_RENT, 12, null);
            assertEquals(0, result.items().size());
            assertEquals(1, calls.get());
            org.mockito.Mockito.verify(mapper, org.mockito.Mockito.never()).cached(anyString());
        } finally {
            adapter.shutdown();
        }
    }

    @Test
    void budgetFilterAndEtag304Contract() throws Exception {
        JsonMapper json = JsonMapper.builder().build();
        H3Core h3 = H3Core.newInstance();
        Map<String, String> store = buildRentCacheStore(json, 1, 20);
        List<String> dongPayloads = buildDongPayloads(json);
        String cheapCell = h3.latLngToCellAddress(DONGS.getFirst().lat(), DONGS.getFirst().lng(), 8);
        String expensiveCell = h3.latLngToCellAddress(DONGS.get(4).lat(), DONGS.get(4).lng(), 8);
        List<String> cells = List.of(cheapCell, expensiveCell).stream().distinct().sorted().toList();

        AtomicInteger batchDbCalls = new AtomicInteger();
        AtomicInteger hexFindCalls = new AtomicInteger();
        Map<String, RentHexSummaryRow> l2Table = new ConcurrentHashMap<>();
        HousingMapper mapper = mockMapper(store, dongPayloads, batchDbCalls, hexFindCalls, l2Table, 0L);
        HexSpatialMarketAdapter adapter = new HexSpatialMarketAdapter(mapper, json);
        try {
            var useCase = new HexClusterApplicationService(adapter);
            HexClusterResult res = useCase.hexClusters(
                8,
                cells,
                PropertyType.APARTMENT,
                LeaseType.MONTHLY_RENT,
                1,
                45L);
            for (HexClusterItem item : res.items()) {
                assertNotNull(item.withinBudget());
                assertEquals(item.medianRentManwon() <= 45L, item.withinBudget());
            }
            // Jeonse budget flag must remain null
            HexClusterResult jeonse = useCase.hexClusters(
                8,
                cells,
                PropertyType.APARTMENT,
                LeaseType.JEONSE,
                1,
                45L);
            for (HexClusterItem item : jeonse.items()) {
                assertNull(item.withinBudget());
            }

            MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new HexMapController(useCase))
                .setControllerAdvice(new HousingInputExceptionHandler())
                .build();
            String cellsParam = String.join(",", cells);
            var first = mockMvc.perform(get("/api/map/hex-clusters")
                    .param("resolution", "8")
                    .param("cells", cellsParam)
                    .param("propertyType", "APARTMENT")
                    .param("leaseType", "MONTHLY_RENT")
                    .param("months", "1")
                    .param("maxMonthlyBudgetManwon", "45"))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
            String etag = first.getResponse().getHeader("ETag");
            assertNotNull(etag);

            mockMvc.perform(get("/api/map/hex-clusters")
                    .param("resolution", "8")
                    .param("cells", cellsParam)
                    .param("propertyType", "APARTMENT")
                    .param("leaseType", "MONTHLY_RENT")
                    .param("months", "1")
                    .param("maxMonthlyBudgetManwon", "45")
                    .header("If-None-Match", etag))
                .andExpect(status().isNotModified())
                .andExpect(header().string("ETag", etag));

            mockMvc.perform(get("/api/map/hex-clusters")
                    .param("resolution", "8")
                    .param("cells", "invalid-hex-id"))
                .andExpect(status().isBadRequest());

            String tooMany = String.join(",", h3.gridDisk(cheapCell, 7));
            mockMvc.perform(get("/api/map/hex-clusters")
                    .param("resolution", "8")
                    .param("cells", tooMany))
                .andExpect(status().isBadRequest());
        } finally {
            adapter.shutdown();
        }
    }

    private static Map<String, String> buildRentCacheStore(JsonMapper json, int months, int rowsPerFile) {
        Map<String, String> store = new LinkedHashMap<>();
        YearMonth now = YearMonth.now();
        var types = List.of(
            PropertyType.APARTMENT,
            PropertyType.OFFICETEL,
            PropertyType.MULTI_FAMILY,
            PropertyType.SINGLE_FAMILY);
        long idSeq = 1;
        for (PropertyType pt : types) {
            for (int m = 0; m < months; m++) {
                List<RentCollectionService.TradeRow> rows = new ArrayList<>(rowsPerFile);
                for (int i = 0; i < rowsPerFile; i++) {
                    DongFixture dong = DONGS.get(i % DONGS.size());
                    int dongIdx = i % DONGS.size();
                    boolean jeonse = (i / DONGS.size()) % 4 == 0;
                    long rent = jeonse ? 0L : 30L + (dongIdx * 3L) + (i % 10);
                    long deposit = jeonse ? 10000L + dongIdx * 500L : 1000L + dongIdx * 200L;
                    rows.add(new RentCollectionService.TradeRow(
                        dong.umdName(),
                        new TransactionItem(
                            idSeq++,
                            pt,
                            jeonse ? LeaseType.JEONSE : LeaseType.MONTHLY_RENT,
                            dong.umdName() + " 샘플" + i,
                            pt.name(),
                            BigDecimal.valueOf(33),
                            "EXCLUSIVE_AREA",
                            3,
                            LocalDate.now().minusDays(m * 15L + (i % 10)),
                            deposit,
                            rent,
                            "신규",
                            null)));
                }
                store.put(RentCollectionService.key("30140", pt, now.minusMonths(m)), json.writeValueAsString(rows));
            }
        }
        return store;
    }

    private static List<String> buildDongPayloads(JsonMapper json) {
        List<String> payloads = new ArrayList<>(DONGS.size());
        for (DongFixture dong : DONGS) {
            payloads.add(json.writeValueAsString(Map.of(
                "bjdCode", dong.bjdCode(),
                "sidoName", "대전광역시",
                "sigunguName", "중구",
                "umdName", dong.umdName(),
                "centerLat", dong.lat(),
                "centerLng", dong.lng())));
        }
        return payloads;
    }

    private static HousingMapper mockMapper(
        Map<String, String> store,
        List<String> dongPayloads,
        AtomicInteger batchDbCalls,
        AtomicInteger hexFindCalls,
        Map<String, RentHexSummaryRow> l2Table,
        long findDelayMs) {
        HousingMapper mapper = mock(HousingMapper.class);
        when(mapper.dongCenters()).thenReturn(dongPayloads);
        when(mapper.latestRentDataVersion()).thenReturn("20261223000000");
        when(mapper.cached(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0)));
        when(mapper.cachedByKeys(anyList())).thenAnswer(inv -> {
            batchDbCalls.incrementAndGet();
            List<String> keys = inv.getArgument(0);
            List<CacheEntryRow> result = new ArrayList<>();
            for (String key : keys) {
                String payload = store.get(key);
                if (payload != null) {
                    result.add(new CacheEntryRow(key, payload));
                }
            }
            return result;
        });
        when(mapper.findHexSummaries(anyInt(), anyString(), anyString(), anyInt(), anyString(), anyList()))
            .thenAnswer(inv -> {
                hexFindCalls.incrementAndGet();
                if (findDelayMs > 0) {
                    Thread.sleep(findDelayMs);
                }
                int res = inv.getArgument(0);
                String pt = inv.getArgument(1);
                String lt = inv.getArgument(2);
                int months = inv.getArgument(3);
                String aggVer = inv.getArgument(4);
                List<String> hexIds = inv.getArgument(5);
                List<RentHexSummaryRow> found = new ArrayList<>();
                for (String hexId : hexIds) {
                    RentHexSummaryRow row = l2Table.get(
                        res + ":" + pt + ":" + lt + ":" + months + ":" + aggVer + ":" + hexId);
                    if (row != null) {
                        found.add(row);
                    }
                }
                return found;
            });
        doAnswer(inv -> {
            RentHexSummaryRow row = inv.getArgument(0);
            l2Table.put(
                row.resolution() + ":" + row.propertyType() + ":" + row.leaseType()
                    + ":" + row.months() + ":" + row.aggregationVersion() + ":" + row.hexId(),
                row);
            return null;
        }).when(mapper).upsertHexSummary(any(RentHexSummaryRow.class));
        return mapper;
    }
}
