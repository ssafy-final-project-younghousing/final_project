package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 주거 지원 API의 응답 DTO입니다. */
@Schema(name = "NoticeAnswerResponse")
public record NoticeAnswerResponse(
        Long logId,
        long noticeId,
        int activeVersionNo,
        QaStatus status,
        String answer,
        List<Citation> citations,
        String metadataScopeNotice,
        String disclaimer) {}
