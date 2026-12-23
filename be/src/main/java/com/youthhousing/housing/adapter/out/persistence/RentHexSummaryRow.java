package com.youthhousing.housing.adapter.out.persistence;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RentHexSummaryRow(
    int resolution,
    String propertyType,
    String leaseType,
    int months,
    String aggregationVersion,
    String hexId,
    BigDecimal centerLat,
    BigDecimal centerLng,
    int txCount,
    Long medianDepositManwon,
    Long medianRentManwon,
    Long p25RentManwon,
    Long p75RentManwon,
    String monthlyJson,
    String jeonseJson,
    String dongsJson,
    String sggCodes,
    String dataVersion,
    LocalDateTime updatedAt) {}
