package com.youthhousing.housing.application.result.homecard;

import com.youthhousing.housing.domain.HomeLeaseType;
import com.youthhousing.housing.domain.HomePropertyType;

import java.math.BigDecimal;
import java.time.Instant;

public record HomeItem(
        long homeCardId,
        String cardLabel,
        String addressText,
        String bjdCode,
        String sggCode,
        String bjdongCode,
        String platGbCd,
        String bun,
        String ji,
        String umdName,
        HomePropertyType propertyType,
        HomeLeaseType leaseType,
        BigDecimal areaM2,
        Long depositManwon,
        Long monthlyRentManwon,
        Long maintenanceFeeManwon,
        Long buildingLedgerId,
        Long latestExpenseAnalysisId,
        Instant termsUpdatedAt,
        Instant createdAt,
        Instant updatedAt) {}
