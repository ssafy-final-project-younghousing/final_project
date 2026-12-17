package com.youthhousing.housingsupport.api.policy.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** 맞춤 지원 정책 목록에서 추천 결과·프로필 완성도·페이지 정보를 반환합니다. */
@Schema(name = "PolicyRecommendationsResponse")
public record PolicyRecommendationsResponse(
    Instant asOf,
    BigDecimal profileCompleteness,
    List<PolicyItem> items,
    int page,
    int size,
    long total,
    boolean hasMore) {}
