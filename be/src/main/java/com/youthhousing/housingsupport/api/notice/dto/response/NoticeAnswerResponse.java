package com.youthhousing.housingsupport.api.notice.dto.response;

import com.youthhousing.housingsupport.api.policy.dto.response.Citation;
import com.youthhousing.housingsupport.api.policy.dto.response.QaStatus;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 모집공고 상세의 AI 질문에서 답변·인용 근거·답변 범위를 반환합니다. */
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
