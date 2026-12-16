package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** 주거 지원 API의 응답 DTO입니다. */
@Schema(name = "PolicyRecommendationsResponse")
public record PolicyRecommendationsResponse(
        Instant asOf,
        BigDecimal profileCompleteness,
        List<PolicyItem> items,
        int page,
        int size,
        long total,
        boolean hasMore) {}
