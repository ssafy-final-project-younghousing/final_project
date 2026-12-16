package com.youthhousing.housing.application.result.expense;

import java.time.Instant;
import java.util.List;

public record RateResult(
        String source,
        String requestedPeriod,
        Instant fetchedAt,
        RateStatus status,
        List<String> appliedFilters,
        List<String> omittedFilters,
        List<RateItem> items,
        String disclaimer) {}
