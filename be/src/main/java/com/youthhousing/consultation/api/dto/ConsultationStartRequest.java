package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.DepositInsurance;
import com.youthhousing.consultation.domain.SeniorRights;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** B-08 상담 시작. 계약·반환·입주 체크 값은 받지 않는다 (서버가 자동으로 채움). 보내지 않은 선택 항목은 질문으로 다시 묻는다 */
@Schema(name = "ConsultationStartRequest", requiredProperties = {"moveOutDate"})
public record ConsultationStartRequest(
        @Schema(description = "퇴거일 (예정일 포함)", example = "2026-12-31") @NotNull LocalDate moveOutDate,
        @Schema(description = "등기상 선순위 권리. 보내지 않으면 질문으로 묻는다", nullable = true) SeniorRights seniorRights,
        @Schema(description = "전세보증금 반환보증(HUG) 가입. 보내지 않으면 질문으로 묻는다", nullable = true) DepositInsurance depositInsurance) {
}
