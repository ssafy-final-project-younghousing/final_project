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
    List<HexClusterItem> items,
    HexDiagnostics diagnostics) {}
