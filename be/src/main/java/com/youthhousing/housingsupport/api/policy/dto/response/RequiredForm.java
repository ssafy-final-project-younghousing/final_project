package com.youthhousing.housingsupport.api.policy.dto.response;

/** 정책 AI 답변에서 신청에 필요한 서식 이름과 다운로드 링크를 표시합니다. */
public record RequiredForm(
    String title,
    String downloadUrl) {}
