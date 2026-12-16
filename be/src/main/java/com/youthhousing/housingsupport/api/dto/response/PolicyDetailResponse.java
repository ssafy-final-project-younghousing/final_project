package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/** 주거 지원 API의 응답 DTO입니다. */
@Schema(name = "PolicyDetailResponse")
public record PolicyDetailResponse(
        long policyId,
        long policyVersionId,
        int versionNo,
        String title,
        String source,
        String regionSido,
        String regionSigungu,
        String deptName,
        String supportCycle,
        String provisionType,
        String applyMethod,
        String onlineApplyYn,
        String detailUrl,
        String sourceModifiedYmd,
        String effectiveStartYmd,
        String effectiveEndYmd,
        PolicyBlocks blocks,
        List<PolicyResource> resources,
        Instant lastCheckedAt) {}
