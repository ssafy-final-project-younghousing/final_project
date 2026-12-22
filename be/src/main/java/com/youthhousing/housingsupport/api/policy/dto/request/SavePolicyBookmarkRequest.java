package com.youthhousing.housingsupport.api.policy.dto.request;

import jakarta.validation.constraints.Positive;

/** 버전 생략 시 현재 공개된 최신 정책을 저장합니다. */
public record SavePolicyBookmarkRequest(
    @Positive Long policyVersionId) {}
