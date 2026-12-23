package com.youthhousing.housing.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.uber.h3core.H3Core;
import com.youthhousing.housing.adapter.out.market.ApartmentComplexCoordinateService;
import com.youthhousing.housing.adapter.out.market.ApartmentComplexCoordinateService.ComplexCandidate;
import com.youthhousing.housing.adapter.out.market.RentCollectionService;
import com.youthhousing.housing.application.port.out.market.GeocodingPort;
import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import com.youthhousing.housing.application.result.market.AddressCoordinates;
import com.youthhousing.housing.application.result.market.HexClusterItem;
import com.youthhousing.housing.application.result.market.HexClusterResult;
import com.youthhousing.housing.application.result.market.TransactionItem;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class HexSpatialComplexAggregationTest {
    private static final double TAEPYEONG_DONG_LAT = 36.32643;
    private static final double TAEPYEONG_DONG_LNG = 127.39454;
    private static final String CELL_D_TAEPYEONG = "8830e36a01fffff";

    private static final double SAMBU2_LAT = 36.3249977;
    private static final double SAMBU2_LNG = 127.391213;
    private static final String CELL_C_SAMBU2 = "8830e36a05fffff";

    @Test
    void apartmentAggregatesByComplexPointWhileNonApartmentKeepsDongCenter() throws Exception {
        H3Core h3 = H3Core.newInstance();
        assertEquals(CELL_D_TAEPYEONG, h3.latLngToCellAddress(TAEPYEONG_DONG_LAT, TAEPYEONG_DONG_LNG, 8));
        assertEquals(CELL_C_SAMBU2, h3.latLngToCellAddress(SAMBU2_LAT, SAMBU2_LNG, 8));

        JsonMapper json = JsonMapper.builder().build();
        Map<String, String> rentStore = new LinkedHashMap<>();
        YearMonth now = YearMonth.now();
        List<RentCollectionService.TradeRow> aptRows = List.of(
            tradeRow("태평동", "407", PropertyType.APARTMENT, "삼부2차", 3000, 50, 1L),
            tradeRow("태평동", "407", PropertyType.APARTMENT, "삼부2차", 3200, 55, 2L),
            tradeRow("태평동", "407", PropertyType.APARTMENT, "삼부2차", 3500, 60, 3L),
            tradeRow("태평동", "999", PropertyType.APARTMENT, "미확인단지", 2000, 40, 4L),
            tradeRow("태평동", "999", PropertyType.APARTMENT, "미확인단지", 2100, 42, 5L));
        List<RentCollectionService.TradeRow> officetelRows = List.of(
            tradeRow("태평동", "100", PropertyType.OFFICETEL, "태평오피스텔", 1000, 45, 6L));
        rentStore.put(RentCollectionService.key("30140", PropertyType.APARTMENT, now), json.writeValueAsString(aptRows));
        rentStore.put(RentCollectionService.key("30140", PropertyType.OFFICETEL, now), json.writeValueAsString(officetelRows));

        Map<String, ApartmentComplexCoordinateRow> coordTable = new ConcurrentHashMap<>();
        String sambuKey = ApartmentComplexKey.build("30140", "태평동", "삼부2차", "407");
        coordTable.put(sambuKey, new ApartmentComplexCoordinateRow(
            sambuKey, "30140", "태평동", "삼부2차", "407", "대전 중구 태평동 407",
            BigDecimal.valueOf(SAMBU2_LAT), BigDecimal.valueOf(SAMBU2_LNG),
            h3.latLngToCellAddress(SAMBU2_LAT, SAMBU2_LNG, 7),
            CELL_C_SAMBU2, "VERIFIED_FIXTURE", "VERIFIED", 0, LocalDateTime.now(ZoneOffset.UTC)));

        Map<String, RentHexSummaryRow> l2Table = new ConcurrentHashMap<>();
        // Seed a stale DONG_V1 row at cell D to verify version isolation
        l2Table.put("8:APARTMENT:MONTHLY_RENT:1:DONG_V1:" + CELL_D_TAEPYEONG, new RentHexSummaryRow(
            8, "APARTMENT", "MONTHLY_RENT", 1, "DONG_V1", CELL_D_TAEPYEONG,
            BigDecimal.valueOf(TAEPYEONG_DONG_LAT), BigDecimal.valueOf(TAEPYEONG_DONG_LNG),
            99, 1000L, 99L, 90L, 110L,
            "{\"txCount\":99,\"medianDepositManwon\":1000,\"medianRentManwon\":99}",
            "{\"txCount\":0,\"medianDepositManwon\":null,\"medianRentManwon\":null}",
            "[{\"bjdCode\":\"3014011200\",\"sggCode\":\"30140\",\"umdName\":\"태평동\",\"txCount\":99}]",
            "30140", "DONG_V1:20261223000000", LocalDateTime.now(ZoneOffset.UTC)));

        AtomicReference<String> versionRef = new AtomicReference<>("20261223000000");
        HousingMapper mapper = mockMapper(json, rentStore, coordTable, l2Table, versionRef);
        GeocodingPort geocoding = mock(GeocodingPort.class);

        HexSpatialMarketAdapter adapter = new HexSpatialMarketAdapter(mapper, json);
        try {
            List<String> cells = List.of(CELL_C_SAMBU2, CELL_D_TAEPYEONG).stream().sorted().toList();
            HexClusterResult aptResult = adapter.hexClusters(
                8, cells, PropertyType.APARTMENT, LeaseType.MONTHLY_RENT, 1, null);

            // No external geocoding calls during map query
            verifyNoInteractions(geocoding);

            assertEquals("COMPLEX_V2", aptResult.aggregationVersion());
            // Only cell C (삼부2차) has apartment trades; cell D (태평동 중심점) must NOT receive them
            assertEquals(1, aptResult.items().size());
            HexClusterItem cellC = aptResult.items().getFirst();
            assertEquals(CELL_C_SAMBU2, cellC.hexId());
            assertEquals(3, cellC.txCount());
            assertEquals(55L, cellC.medianRentManwon());

            // Unmatched apartment trades are separated into unmatchedDongs
            assertEquals(1, aptResult.unmatchedDongs().size());
            assertEquals("태평동", aptResult.unmatchedDongs().getFirst().umdName());
            assertEquals(2, aptResult.unmatchedDongs().getFirst().txCount());

            // Conservation invariant: cell sum + unmatched sum == original raw trades (3 + 2 == 5)
            int cellSum = aptResult.items().stream().mapToInt(HexClusterItem::txCount).sum();
            int unmatchedSum = aptResult.unmatchedDongs().stream().mapToInt(u -> u.txCount()).sum();
            assertEquals(5, cellSum + unmatchedSum);

            // Non-apartment (OFFICETEL) keeps dong center cell D
            HexClusterResult offiResult = adapter.hexClusters(
                8, cells, PropertyType.OFFICETEL, LeaseType.MONTHLY_RENT, 1, null);
            assertEquals("DONG_V1", offiResult.aggregationVersion());
            assertEquals(1, offiResult.items().size());
            assertEquals(CELL_D_TAEPYEONG, offiResult.items().getFirst().hexId());
            assertEquals(1, offiResult.items().getFirst().txCount());
            assertTrue(offiResult.unmatchedDongs().isEmpty());

            // Coordinate correction invalidates old & new cells, empty cache, and ETag
            String oldEtag = aptResult.diagnostics().etag();
            versionRef.set("20261223000500");
            ApartmentComplexCoordinateService coordService = new ApartmentComplexCoordinateService(mapper, geocoding);
            coordService.registerChangeListener(adapter::evictCoordinateChange);
            coordService.upsertVerifiedCoordinate(
                "30140", "태평동", "삼부2차", "407", "대전 중구 태평동 407",
                TAEPYEONG_DONG_LAT, TAEPYEONG_DONG_LNG, "VERIFIED_CORRECTION");

            HexClusterResult afterCorrection = adapter.hexClusters(
                8, cells, PropertyType.APARTMENT, LeaseType.MONTHLY_RENT, 1, null);
            assertNotEquals(oldEtag, afterCorrection.diagnostics().etag());
            assertEquals(1, afterCorrection.items().size());
            assertEquals(CELL_D_TAEPYEONG, afterCorrection.items().getFirst().hexId());
            assertEquals(3, afterCorrection.items().getFirst().txCount());
        } finally {
            adapter.shutdown();
        }
    }

    @Test
    void batchGeocodingIsIdempotentDeduplicatesAndRespectsLimitAndRetry() throws Exception {
        JsonMapper json = JsonMapper.builder().build();
        Map<String, ApartmentComplexCoordinateRow> coordTable = new ConcurrentHashMap<>();
        HousingMapper mapper = mockMapper(json, Map.of(), coordTable, new ConcurrentHashMap<>(), new AtomicReference<>("v1"));

        AtomicInteger calls = new AtomicInteger();
        GeocodingPort geocoding = query -> {
            int n = calls.incrementAndGet();
            if (n == 1) {
                throw new RuntimeException("transient 429");
            }
            return new AddressCoordinates(
                "대전 중구 태평동 407",
                BigDecimal.valueOf(SAMBU2_LAT),
                BigDecimal.valueOf(SAMBU2_LNG),
                "3014011200",
                "30140");
        };

        ApartmentComplexCoordinateService service = new ApartmentComplexCoordinateService(mapper, geocoding);
        List<ComplexCandidate> candidates = List.of(
            new ComplexCandidate("30140", "대전광역시", "중구", "태평동", "삼부2차", "407"),
            new ComplexCandidate("30140", "대전광역시", "중구", "태평동", "삼부2차", "407"), // duplicate
            new ComplexCandidate("30140", "대전광역시", "중구", "태평동", "버드내마을", "501"));

        var first = service.syncComplexCoordinates(candidates, 5, 1, 0L);
        assertEquals(3, first.inputCandidates());
        assertEquals(2, first.uniqueComplexes());
        assertEquals(2, first.verifiedCount());
        assertEquals(0, first.failedCount());

        // Re-running must skip already-verified complexes with 0 external calls
        int callsBeforeRerun = calls.get();
        var second = service.syncComplexCoordinates(candidates, 5, 1, 0L);
        assertEquals(2, second.skippedAlreadyVerified());
        assertEquals(0, second.externalCalls());
        assertEquals(callsBeforeRerun, calls.get());
        verify(mapper, org.mockito.Mockito.atLeastOnce()).upsertApartmentComplexCoordinate(any());
    }

    @Test
    void benchmarkBeforeVsAfterColdAndWarmMetrics() throws Exception {
        H3Core h3 = H3Core.newInstance();
        JsonMapper json = JsonMapper.builder().build();
        Map<String, String> rentStore = new LinkedHashMap<>();
        Map<String, ApartmentComplexCoordinateRow> coordTable = new ConcurrentHashMap<>();
        YearMonth now = YearMonth.now();
        List<RentCollectionService.TradeRow> aptRows = new ArrayList<>();
        List<String> targetCells = new ArrayList<>();
        targetCells.add(CELL_D_TAEPYEONG);
        targetCells.add(CELL_C_SAMBU2);

        for (int i = 0; i < 100; i++) {
            boolean matched = i < 85;
            String aptName = matched ? "삼부" + (i % 5) + "차" : "미매칭단지" + (i % 3);
            String jibun = matched ? String.valueOf(400 + (i % 5)) : String.valueOf(900 + (i % 3));
            aptRows.add(tradeRow("태평동", jibun, PropertyType.APARTMENT, aptName, 2500 + (i % 10) * 100L, 45 + (i % 15), i + 1L));
            if (matched) {
                String key = ApartmentComplexKey.build("30140", "태평동", aptName, jibun);
                double lat = SAMBU2_LAT + (i % 5) * 0.0012;
                double lng = SAMBU2_LNG + (i % 5) * 0.0012;
                String res8 = h3.latLngToCellAddress(lat, lng, 8);
                if (!targetCells.contains(res8)) {
                    targetCells.add(res8);
                }
                coordTable.putIfAbsent(key, new ApartmentComplexCoordinateRow(
                    key, "30140", "태평동", aptName, jibun, "대전 중구 태평동 " + jibun,
                    BigDecimal.valueOf(lat), BigDecimal.valueOf(lng),
                    h3.latLngToCellAddress(lat, lng, 7), res8,
                    "VERIFIED_FIXTURE", "VERIFIED", 0, LocalDateTime.now(ZoneOffset.UTC)));
            }
        }
        rentStore.put(RentCollectionService.key("30140", PropertyType.APARTMENT, now), json.writeValueAsString(aptRows));
        Collections.sort(targetCells);

        int iterations = 30;
        List<Double> coldLatencies = new ArrayList<>(iterations);
        List<Double> warmLatencies = new ArrayList<>(iterations);
        int coldDbQueries = 0;
        int warmDbQueries = 0;
        int payloadBytes = 0;

        for (int i = 0; i < iterations; i++) {
            Map<String, RentHexSummaryRow> l2 = new ConcurrentHashMap<>();
            HousingMapper mapper = mockMapper(json, rentStore, coordTable, l2, new AtomicReference<>("20261223000000"));
            HexSpatialMarketAdapter adapter = new HexSpatialMarketAdapter(mapper, json);
            try {
                long t0 = System.nanoTime();
                HexClusterResult cold = adapter.hexClusters(8, targetCells, PropertyType.APARTMENT, LeaseType.MONTHLY_RENT, 1, null);
                coldLatencies.add((System.nanoTime() - t0) / 1_000_000.0);
                coldDbQueries = cold.diagnostics().dbQueries();
                if (i == 0) {
                    payloadBytes = json.writeValueAsBytes(cold).length;
                }
                long t1 = System.nanoTime();
                HexClusterResult warm = adapter.hexClusters(8, targetCells, PropertyType.APARTMENT, LeaseType.MONTHLY_RENT, 1, null);
                warmLatencies.add((System.nanoTime() - t1) / 1_000_000.0);
                warmDbQueries = warm.diagnostics().dbQueries();
                assertEquals(85, warm.items().stream().mapToInt(HexClusterItem::txCount).sum());
                assertEquals(15, warm.unmatchedDongs().stream().mapToInt(u -> u.txCount()).sum());
            } finally {
                adapter.shutdown();
            }
        }
        Collections.sort(coldLatencies);
        Collections.sort(warmLatencies);
        double coldP50 = coldLatencies.get(iterations / 2);
        double coldP95 = coldLatencies.get((int) Math.ceil(iterations * 0.95) - 1);
        double warmP50 = warmLatencies.get(iterations / 2);
        double warmP95 = warmLatencies.get((int) Math.ceil(iterations * 0.95) - 1);
        System.out.printf(
            "[COMPLEX-BENCHMARK] iter=%d cells=%d payloadBytes=%d | COLD db=%d p50=%.3fms p95=%.3fms | WARM db=%d p50=%.3fms p95=%.3fms%n",
            iterations, targetCells.size(), payloadBytes,
            coldDbQueries, coldP50, coldP95,
            warmDbQueries, warmP50, warmP95);
        assertFalse(coldLatencies.isEmpty());
    }

    private static RentCollectionService.TradeRow tradeRow(
        String umdName,
        String jibun,
        PropertyType type,
        String complexName,
        long deposit,
        long rent,
        long id) {
        return new RentCollectionService.TradeRow(
            umdName,
            new TransactionItem(
                id, type, LeaseType.MONTHLY_RENT, complexName, type.name(),
                BigDecimal.valueOf(84), "EXCLUSIVE_AREA", 5,
                LocalDate.now().minusDays(2), deposit, rent, "신규", null),
            jibun);
    }

    private static HousingMapper mockMapper(
        JsonMapper json,
        Map<String, String> rentStore,
        Map<String, ApartmentComplexCoordinateRow> coordTable,
        Map<String, RentHexSummaryRow> l2Table,
        AtomicReference<String> versionRef) {
        HousingMapper mapper = mock(HousingMapper.class);
        when(mapper.dongCenters()).thenReturn(List.of(json.writeValueAsString(Map.of(
            "bjdCode", "3014011200",
            "sidoName", "대전광역시",
            "sigunguName", "중구",
            "umdName", "태평동",
            "centerLat", TAEPYEONG_DONG_LAT,
            "centerLng", TAEPYEONG_DONG_LNG))));
        when(mapper.latestRentDataVersion()).thenAnswer(inv -> versionRef.get());
        when(mapper.cachedByKeys(anyList())).thenAnswer(inv -> {
            List<String> keys = inv.getArgument(0);
            List<CacheEntryRow> out = new ArrayList<>();
            for (String k : keys) {
                String p = rentStore.get(k);
                if (p != null) {
                    out.add(new CacheEntryRow(k, p));
                }
            }
            return out;
        });
        when(mapper.findVerifiedComplexCoordinatesByH3(anyInt(), anyList())).thenAnswer(inv -> {
            int res = inv.getArgument(0);
            List<String> hexIds = inv.getArgument(1);
            return coordTable.values().stream()
                .filter(c -> "VERIFIED".equals(c.status()))
                .filter(c -> hexIds.contains(res == 7 ? c.h3Res7() : c.h3Res8()))
                .toList();
        });
        when(mapper.findComplexCoordinatesBySggs(anyList())).thenAnswer(inv -> {
            List<String> sggs = inv.getArgument(0);
            return coordTable.values().stream()
                .filter(c -> sggs.contains(c.sggCode()))
                .toList();
        });
        when(mapper.findComplexCoordinateByKey(anyString())).thenAnswer(inv -> coordTable.get(inv.getArgument(0)));
        doAnswer(inv -> {
            ApartmentComplexCoordinateRow row = inv.getArgument(0);
            coordTable.put(row.complexKey(), row);
            return null;
        }).when(mapper).upsertApartmentComplexCoordinate(any());
        when(mapper.findHexSummaries(anyInt(), anyString(), anyString(), anyInt(), anyString(), anyList()))
            .thenAnswer(inv -> {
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
        }).when(mapper).upsertHexSummary(any());
        when(mapper.deleteHexSummariesByHexIds(anyInt(), anyList())).thenAnswer(inv -> {
            int res = inv.getArgument(0);
            List<String> hexIds = inv.getArgument(1);
            l2Table.entrySet().removeIf(e -> e.getValue().resolution() == res && hexIds.contains(e.getValue().hexId()));
            return 1;
        });
        when(mapper.deleteHexSummariesBySgg(anyString())).thenAnswer(inv -> {
            String pattern = ((String) inv.getArgument(0)).replace("%", "");
            l2Table.entrySet().removeIf(e -> e.getValue().sggCodes().contains(pattern));
            return 1;
        });
        return mapper;
    }
}
