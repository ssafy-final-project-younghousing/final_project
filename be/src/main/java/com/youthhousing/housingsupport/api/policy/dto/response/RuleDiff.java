package com.youthhousing.housingsupport.api.policy.dto.response;

/** 지원 조건 변경 비교에서 달라진 자격 조건의 전·후 값과 근거를 표시합니다. */
public record RuleDiff(
    String ruleKey,
    String before,
    String after,
    String evidenceExcerpt) {}
