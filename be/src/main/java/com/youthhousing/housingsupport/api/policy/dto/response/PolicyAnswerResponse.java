package com.youthhousing.housingsupport.api.policy.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 정책 상세의 AI 질문에서 답변·원문 근거·필요 서식을 반환합니다. */
@Schema(name = "PolicyAnswerResponse")
public record PolicyAnswerResponse(
    Long logId,
    long policyId,
    long policyVersionId,
    QaStatus status,
    String answer,
    List<Citation> citations,
    List<RequiredForm> requiredForms,
    String disclaimer) {}
