package com.youthhousing.housing.application.result.expense;

import java.math.BigDecimal;

public record RateItem(
        String bankName,
        String hfHouseTypeCode,
        BigDecimal avgAnnualRatePct,
        BigDecimal weightedAvgAnnualRatePct,
        BigDecimal minAnnualRatePct,
        BigDecimal maxAnnualRatePct,
        Integer sampleCount) {}
