package com.youthhousing.housing.application.result.market;

public record RentSummary(
        Long minRentManwon,
        Long p25RentManwon,
        Long medianRentManwon,
        Long p75RentManwon,
        Long maxRentManwon,
        Long medianDepositManwon) {}
