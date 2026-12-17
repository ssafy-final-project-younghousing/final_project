package com.youthhousing.housingsupport.api.policy.dto.response;

import com.youthhousing.housingsupport.api.profile.dto.response.HousingProfileConditionsResponse;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** 지원 조건 변경 비교에서 변경 전·후 조건과 정책별 자격 변화를 반환합니다. */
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
