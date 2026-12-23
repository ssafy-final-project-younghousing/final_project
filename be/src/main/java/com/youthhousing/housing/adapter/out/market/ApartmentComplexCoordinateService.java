package com.youthhousing.housing.adapter.out.market;

import com.uber.h3core.H3Core;
import com.youthhousing.housing.adapter.out.persistence.ApartmentComplexCoordinateRow;
import com.youthhousing.housing.adapter.out.persistence.ApartmentComplexKey;
import com.youthhousing.housing.adapter.out.persistence.HousingMapper;
import com.youthhousing.housing.application.port.out.market.GeocodingPort;
import com.youthhousing.housing.application.result.market.AddressCoordinates;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * 거래가 있는 아파트 단지의 대표점 좌표를 중복 제거·속도 제한·재시도 규칙을 지켜
 * DB(apartment_complex_coordinate)에 영속 저장하는 배치 서비스.
 * 지도 조회 요청 경로에서는 외부 좌표 API를 호출하지 않고 이 테이블만 읽습니다.
 */
@Service
@Profile("!api-contract")
public class ApartmentComplexCoordinateService {
    private static final Logger log = LoggerFactory.getLogger(ApartmentComplexCoordinateService.class);
    public static final String STATUS_VERIFIED = "VERIFIED";
    public static final String STATUS_UNMATCHED = "UNMATCHED";
    public static final String STATUS_FAILED = "FAILED";

    public record ComplexCandidate(
        String sggCode,
        String sidoName,
        String sigunguName,
        String umdName,
        String aptName,
        String jibun) {}

    public record CoordinateChangeEvent(
        String sggCode,
        String oldH3Res7,
        String oldH3Res8,
        String newH3Res7,
        String newH3Res8) {}

    public record SyncReport(
        int inputCandidates,
        int uniqueComplexes,
        int skippedAlreadyVerified,
        int externalCalls,
        int verifiedCount,
        int unmatchedCount,
        int failedCount) {}

    // Dependencies
    private final HousingMapper mapper;
    private final GeocodingPort geocoding;
    private final H3Core h3;
    private final List<Consumer<CoordinateChangeEvent>> changeListeners = new CopyOnWriteArrayList<>();

    // Constructor
    public ApartmentComplexCoordinateService(HousingMapper mapper, GeocodingPort geocoding) {
        this.mapper = mapper;
        this.geocoding = geocoding;
        try {
            this.h3 = H3Core.newInstance();
        } catch (IOException e) {
            throw new IllegalStateException("H3 공간 인덱스 엔진 초기화에 실패했습니다.", e);
        }
    }

    // Business methods
    public void registerChangeListener(Consumer<CoordinateChangeEvent> listener) {
        if (listener != null) {
            changeListeners.add(listener);
        }
    }

    /**
     * 거래 단지 후보를 안정적 식별자(complex_key)와 주소 기준으로 중복 제거한 뒤
     * 호출 한도·재시도·지연 규칙을 지켜 좌표를 영속 저장합니다. 재실행에 안전합니다(idempotent).
     */
    public SyncReport syncComplexCoordinates(
        List<ComplexCandidate> candidates,
        int maxExternalCalls,
        int maxRetries,
        long minIntervalMs) {
        if (candidates == null || candidates.isEmpty()) {
            return new SyncReport(0, 0, 0, 0, 0, 0, 0);
        }
        Map<String, ComplexCandidate> uniqueByKey = new LinkedHashMap<>();
        for (ComplexCandidate c : candidates) {
            if (c == null || c.sggCode() == null || c.umdName() == null || c.aptName() == null) {
                continue;
            }
            String key = ApartmentComplexKey.build(c.sggCode(), c.umdName(), c.aptName(), c.jibun());
            uniqueByKey.putIfAbsent(key, c);
        }

        Map<String, AddressCoordinates> sessionAddressCache = new LinkedHashMap<>();
        int skipped = 0;
        int calls = 0;
        int verified = 0;
        int unmatched = 0;
        int failed = 0;
        long lastCallMs = 0L;

        for (var entry : uniqueByKey.entrySet()) {
            String key = entry.getKey();
            ComplexCandidate c = entry.getValue();
            ApartmentComplexCoordinateRow existing = mapper.findComplexCoordinateByKey(key);
            if (existing != null && STATUS_VERIFIED.equals(existing.status())
                && existing.h3Res7() != null && existing.h3Res8() != null) {
                skipped++;
                continue;
            }

            String addressQuery = ApartmentComplexKey.buildAddressQuery(
                c.sidoName(), c.sigunguName(), c.umdName(), c.jibun(), c.aptName());
            String normalizedQuery = ApartmentComplexKey.normalize(addressQuery);

            AddressCoordinates coords = sessionAddressCache.get(normalizedQuery);
            if (coords == null && !sessionAddressCache.containsKey(normalizedQuery)) {
                if (calls >= maxExternalCalls) {
                    break;
                }
                if (minIntervalMs > 0 && lastCallMs > 0) {
                    long elapsed = System.currentTimeMillis() - lastCallMs;
                    if (elapsed < minIntervalMs) {
                        sleepQuietly(minIntervalMs - elapsed);
                    }
                }
                GeocodeAttempt attempt = geocodeWithRetry(addressQuery, maxRetries, minIntervalMs);
                calls += attempt.callsUsed();
                lastCallMs = System.currentTimeMillis();
                if (attempt.failed()) {
                    failed++;
                    int nextRetry = existing == null ? 1 : existing.retryCount() + 1;
                    mapper.upsertApartmentComplexCoordinate(new ApartmentComplexCoordinateRow(
                        key, c.sggCode(), c.umdName(), c.aptName(),
                        c.jibun() == null ? "" : c.jibun().strip(),
                        addressQuery, null, null, null, null,
                        "GEOCODING_ERROR", STATUS_FAILED, nextRetry, LocalDateTime.now(ZoneOffset.UTC)));
                    continue;
                }
                coords = attempt.coordinates();
                sessionAddressCache.put(normalizedQuery, coords);
            }

            if (coords == null || coords.latitude() == null || coords.longitude() == null) {
                unmatched++;
                int nextRetry = existing == null ? 1 : existing.retryCount() + 1;
                mapper.upsertApartmentComplexCoordinate(new ApartmentComplexCoordinateRow(
                    key, c.sggCode(), c.umdName(), c.aptName(),
                    c.jibun() == null ? "" : c.jibun().strip(),
                    addressQuery, null, null, null, null,
                    "UNMATCHED", STATUS_UNMATCHED, nextRetry, LocalDateTime.now(ZoneOffset.UTC)));
                continue;
            }

            double lat = coords.latitude().doubleValue();
            double lng = coords.longitude().doubleValue();
            String res7 = h3.latLngToCellAddress(lat, lng, 7);
            String res8 = h3.latLngToCellAddress(lat, lng, 8);
            mapper.upsertApartmentComplexCoordinate(new ApartmentComplexCoordinateRow(
                key, c.sggCode(), c.umdName(), c.aptName(),
                c.jibun() == null ? "" : c.jibun().strip(),
                addressQuery,
                BigDecimal.valueOf(lat).setScale(7, RoundingMode.HALF_UP),
                BigDecimal.valueOf(lng).setScale(7, RoundingMode.HALF_UP),
                res7, res8,
                "GEOCODING_PORT", STATUS_VERIFIED, 0, LocalDateTime.now(ZoneOffset.UTC)));
            verified++;
            notifyChange(new CoordinateChangeEvent(
                c.sggCode(),
                existing == null ? null : existing.h3Res7(),
                existing == null ? null : existing.h3Res8(),
                res7,
                res8));
        }
        return new SyncReport(
            candidates.size(),
            uniqueByKey.size(),
            skipped,
            calls,
            verified,
            unmatched,
            failed);
    }

    /** 검증된 좌표를 직접 등록·정정하고 이전·새 셀의 캐시를 무효화합니다. */
    public ApartmentComplexCoordinateRow upsertVerifiedCoordinate(
        String sggCode,
        String umdName,
        String aptName,
        String jibun,
        String addressQuery,
        double lat,
        double lng,
        String source) {
        String key = ApartmentComplexKey.build(sggCode, umdName, aptName, jibun);
        ApartmentComplexCoordinateRow existing = mapper.findComplexCoordinateByKey(key);
        String res7 = h3.latLngToCellAddress(lat, lng, 7);
        String res8 = h3.latLngToCellAddress(lat, lng, 8);
        ApartmentComplexCoordinateRow row = new ApartmentComplexCoordinateRow(
            key,
            sggCode,
            umdName,
            aptName,
            jibun == null ? "" : jibun.strip(),
            addressQuery,
            BigDecimal.valueOf(lat).setScale(7, RoundingMode.HALF_UP),
            BigDecimal.valueOf(lng).setScale(7, RoundingMode.HALF_UP),
            res7,
            res8,
            source == null || source.isBlank() ? "VERIFIED_MANUAL" : source,
            STATUS_VERIFIED,
            0,
            LocalDateTime.now(ZoneOffset.UTC));
        mapper.upsertApartmentComplexCoordinate(row);
        notifyChange(new CoordinateChangeEvent(
            sggCode,
            existing == null ? null : existing.h3Res7(),
            existing == null ? null : existing.h3Res8(),
            res7,
            res8));
        return row;
    }

    // Private helpers
    private record GeocodeAttempt(AddressCoordinates coordinates, int callsUsed, boolean failed) {}

    private GeocodeAttempt geocodeWithRetry(String query, int maxRetries, long minIntervalMs) {
        int attempts = Math.max(1, maxRetries + 1);
        int callsUsed = 0;
        for (int i = 0; i < attempts; i++) {
            callsUsed++;
            try {
                AddressCoordinates coords = geocoding.coordinates(query);
                return new GeocodeAttempt(coords, callsUsed, false);
            } catch (RuntimeException ex) {
                log.debug("Geocoding attempt {}/{} failed for query", i + 1, attempts, ex);
                if (i + 1 < attempts && minIntervalMs > 0) {
                    sleepQuietly(minIntervalMs * (i + 1));
                }
            }
        }
        return new GeocodeAttempt(null, callsUsed, true);
    }

    private void notifyChange(CoordinateChangeEvent event) {
        for (Consumer<CoordinateChangeEvent> listener : changeListeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException ex) {
                log.warn("Coordinate change listener failed for sgg {}", event.sggCode(), ex);
            }
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
