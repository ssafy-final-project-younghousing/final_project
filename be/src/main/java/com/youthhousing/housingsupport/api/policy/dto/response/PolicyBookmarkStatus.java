package com.youthhousing.housingsupport.api.policy.dto.response;

/** 로그인 사용자의 정책 저장 여부와 저장 당시 버전을 반환합니다. */
public record PolicyBookmarkStatus(
    boolean saved,
    Long policyVersionId) {}
