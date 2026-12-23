package com.youthhousing.housing.application.result.market;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.query.PropertyType;
import java.util.List;

public record HexClusterResult(
    int resolution,
    PropertyType propertyType,
    LeaseType leaseType,
    int months,
    Long maxMonthlyBudgetManwon,
    String aggregationVersion,
    List<HexClusterItem> items,
    List<HexUnmatchedDong> unmatchedDongs,
    HexDiagnostics diagnostics) {

    public HexClusterResult(
        int resolution,
        PropertyType propertyType,
        LeaseType leaseType,
        int months,
        Long maxMonthlyBudgetManwon,
        List<HexClusterItem> items,
        HexDiagnostics diagnostics) {
        this(
            resolution,
            propertyType,
            leaseType,
            months,
            maxMonthlyBudgetManwon,
            "DONG_V1",
            items,
            List.of(),
            diagnostics);
    }
}
