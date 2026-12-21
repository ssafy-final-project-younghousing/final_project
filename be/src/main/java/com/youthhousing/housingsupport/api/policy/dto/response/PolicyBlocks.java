package com.youthhousing.housingsupport.api.policy.dto.response;

/** 정책 상세에서 대상·선정 기준·혜택·신청 방법·문의 내용을 구분해 표시합니다. */
public record PolicyBlocks(
    String summaryText,
    String targetText,
    String selectionText,
    String benefitText,
    String applicationText,
    String contactText) {}
