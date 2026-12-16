package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** 주거 지원 API의 응답 DTO입니다. */
@Schema(name = "PolicyComparisonResponse")
public record PolicyComparisonResponse(
        Instant asOf,
        String comparisonBasisHash,
        PolicyComparisonStatus status,
        HousingProfileConditionsResponse effectiveBaseline,
        HousingProfileConditionsResponse effectiveScenario,
        List<String> changedFields,
        DifferenceCounts counts,
        List<PolicyDifference> items,
        int page,
        int size,
        long total,
        boolean hasMore) {}
