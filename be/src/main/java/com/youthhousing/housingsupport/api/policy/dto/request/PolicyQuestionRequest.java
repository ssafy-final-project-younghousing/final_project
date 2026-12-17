package com.youthhousing.housingsupport.api.policy.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// 이 정책의 신청 자격이 궁그금한 경우, 사용자가 질문을 작성하여 정책 담당자에게 문의할 수 있도록 하는 요청 DTO입니다.
@Schema(name = "PolicyQuestionRequest")
public record PolicyQuestionRequest(
    @Positive Long policyVersionId,
    @NotBlank @Size(min = 2, max = 500) String userQuestion) {}
