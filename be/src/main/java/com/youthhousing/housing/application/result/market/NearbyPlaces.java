package com.youthhousing.housing.application.result.market;

import java.math.BigDecimal;
import java.util.List;

/** 선택 위치 주변 시설과 공급자가 계산한 직선 거리(m)입니다. */
public record NearbyPlaces(
    String category,
    List<Place> items,
    boolean hasMore,
    String source) {

    public record Place(
        String id,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        int distanceMeters,
        String sourceUrl,
        List<TransactionItem> trades) {
        public Place(String id, String name, String address, BigDecimal latitude, BigDecimal longitude,
                     int distanceMeters, String sourceUrl) {
            this(id, name, address, latitude, longitude, distanceMeters, sourceUrl, null);
        }
    }
}
