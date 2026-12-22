package com.youthhousing.housingsupport.api.policy.dto.response;

/** 정책·모집공고 AI 답변에서 인용한 원문 구간과 출처 링크를 표시합니다. */
public record Citation(
    Long resourceId,
    String sectionLabel,
    String excerpt,
    String sourceUrl) {}
