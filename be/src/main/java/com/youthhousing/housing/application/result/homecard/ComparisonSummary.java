package com.youthhousing.housing.application.result.homecard;

public record ComparisonSummary(
        Long depositP25Manwon,
        Long depositMedianManwon,
        Long depositP75Manwon,
        Long rentMinManwon,
        Long rentP25Manwon,
        Long rentMedianManwon,
        Long rentP75Manwon,
        Long rentMaxManwon) {}
