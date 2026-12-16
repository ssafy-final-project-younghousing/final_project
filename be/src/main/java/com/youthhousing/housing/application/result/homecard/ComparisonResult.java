package com.youthhousing.housing.application.result.homecard;

import com.youthhousing.housing.application.query.LeaseType;
import com.youthhousing.housing.application.result.market.BuildingView;
import com.youthhousing.housing.application.result.market.TransactionItem;

import java.time.Instant;
import java.util.List;

public record ComparisonResult(
        long homeCardId,
        ComparisonStatus status,
        Instant asOf,
        int sampleCount,
        LeaseType leaseType,
        String areaBasis,
        ComparisonCriteria criteria,
        ComparisonSummary summary,
        BuildingView buildingSummary,
        List<TransactionItem> items) {}
