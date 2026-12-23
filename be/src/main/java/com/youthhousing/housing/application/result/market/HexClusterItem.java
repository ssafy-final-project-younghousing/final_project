package com.youthhousing.housing.application.result.market;

import java.math.BigDecimal;
import java.util.List;

/** H3 육각형 생활권 셀별 실거래 집계 결과. */
public record HexClusterItem(
    String hexId,
    int resolution,
    BigDecimal centerLat,
    BigDecimal centerLng,
    int txCount,
    Long medianDepositManwon,
    Long medianRentManwon,
    Long p25RentManwon,
    Long p75RentManwon,
    ClusterSummary wolseSummary,
    ClusterSummary jeonseSummary,
    List<HexDongRef> dongs,
    String sampleStatus,
    Boolean withinBudget) {}
