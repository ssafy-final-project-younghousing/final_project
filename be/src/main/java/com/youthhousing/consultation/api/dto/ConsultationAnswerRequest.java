package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.FactKey;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** B-09 추가 질문 답변 */
@Schema(name = "ConsultationAnswerRequest", requiredProperties = {"questionId", "unknown"})
public record ConsultationAnswerRequest(
        @Schema(description = "지금 묻고 있는 질문(question.questionId)", example = "SENIOR_MORTGAGE_DATE") @NotNull FactKey questionId,
        @Schema(description = "unknown=false일 때 필수. DATE는 YYYY-MM-DD, CHOICE는 선택지 value", example = "2023-05-10", nullable = true) String value,
        @Schema(description = "\"모름\"이면 true") @NotNull Boolean unknown) {
}
