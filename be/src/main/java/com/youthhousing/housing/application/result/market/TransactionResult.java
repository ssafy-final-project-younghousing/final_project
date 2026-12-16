package com.youthhousing.housing.application.result.market;

import java.util.List;

public record TransactionResult(
        Dong dong,
        String sampleStatus,
        int sampleCount,
        RentSummary summary,
        List<TransactionItem> items,
        int page,
        int size,
        long total,
        boolean hasMore) {}
