package com.youthhousing.housing.application.result.market;

import java.math.BigDecimal;

public record ClusterItem(
        String bjdCode,
        String sggCode,
        String bjdongCode,
        String sidoName,
        String sigunguName,
        String umdName,
        BigDecimal centerLat,
        BigDecimal centerLng,
        String coordSource,
        int txCount,
        Long medianDepositManwon,
        Long medianRentManwon,
        ClusterSummary wolseSummary,
        ClusterSummary jeonseSummary,
        String sampleStatus) {}
