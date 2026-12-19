package com.youthhousing.housingsupport.api.policy.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** 지원 정책 상세에서 혜택·자격 조건·신청 방법·자료와 원문 링크를 반환합니다. */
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
