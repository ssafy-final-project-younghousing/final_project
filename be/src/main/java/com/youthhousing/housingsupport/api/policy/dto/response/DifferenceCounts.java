package com.youthhousing.housingsupport.api.policy.dto.response;

/** 지원 조건 변경 비교에서 새로 해당·제외·재확인·동일한 정책 수를 요약합니다. */
public record DifferenceCounts(
    int newLikely,
    int lostLikely,
    int reviewRequired,
    int unchanged) {}
