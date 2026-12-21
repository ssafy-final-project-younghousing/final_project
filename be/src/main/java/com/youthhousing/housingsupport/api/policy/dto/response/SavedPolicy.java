package com.youthhousing.housingsupport.api.policy.dto.response;

import java.time.Instant;

/** 프로필의 관심 정책 목록에서 저장한 정책 버전으로 다시 이동합니다. */
public record SavedPolicy(
    long policyId,
    long policyVersionId,
    String title,
    String source,
    String detailUrl,
    Instant savedAt) {}
