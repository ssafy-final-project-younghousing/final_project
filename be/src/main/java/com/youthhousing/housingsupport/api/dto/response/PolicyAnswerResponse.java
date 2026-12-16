package com.youthhousing.housingsupport.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 주거 지원 API의 응답 DTO입니다. */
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
