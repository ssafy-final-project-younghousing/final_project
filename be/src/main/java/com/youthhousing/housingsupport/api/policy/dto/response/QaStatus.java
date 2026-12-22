package com.youthhousing.housingsupport.api.policy.dto.response;

/** 정책·모집공고 AI 답변의 성공 여부와 가드레일 차단 상태를 구분합니다. */
public enum QaStatus {
    SUCCEEDED,
    GUARDRAIL_BLOCKED
}
