package com.youthhousing.housing.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** DB에 영속 저장된 아파트 단지 대표점 좌표 및 H3 7·8 인덱스 행. */
public record ApartmentComplexCoordinateRow(
    String complexKey,
    String sggCode,
    String umdName,
    String aptName,
    String jibun,
    String addressQuery,
    BigDecimal lat,
    BigDecimal lng,
    String h3Res7,
    String h3Res8,
    String source,
    String status,
    int retryCount,
    LocalDateTime updatedAt) {}
