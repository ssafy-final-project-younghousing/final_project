package com.youthhousing.housing.application.result.market;

public record ClusterSummary(
    int txCount,
    Long medianDepositManwon,
    Long medianRentManwon) {}
