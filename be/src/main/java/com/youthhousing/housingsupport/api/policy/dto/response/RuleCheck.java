package com.youthhousing.housingsupport.api.policy.dto.response;

/** 정책 목록에서 자격 조건별 판정과 원문 근거를 표시합니다. */
public record RuleCheck(
    String ruleKey,
    String checkResult,
    String evidenceExcerpt) {}
