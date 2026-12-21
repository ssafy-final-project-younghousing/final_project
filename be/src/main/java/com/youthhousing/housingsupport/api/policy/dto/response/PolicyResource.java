package com.youthhousing.housingsupport.api.policy.dto.response;

/** 정책 상세에서 안내 문서·신청 서식 등 관련 자료 링크를 표시합니다. */
public record PolicyResource(
    Long id,
    String resourceType,
    String title,
    String description,
    String resourceUrl,
    int displayOrder) {}
