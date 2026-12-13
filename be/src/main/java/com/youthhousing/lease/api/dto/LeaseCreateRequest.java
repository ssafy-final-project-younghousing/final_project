package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;

@Schema(name = "LeaseCreateRequest", description = "계약 등록 요청 (B-02)",
        requiredProperties = {"homeCardId", "deposit", "monthlyRent", "startDate", "endDate"})
public record LeaseCreateRequest(
        @Schema(description = "계약할 집 카드 ID. lease.home_id로 저장합니다 (DEC-37).", example = "1")
        @NotNull(message = "집 카드를 선택해 주세요.") @Positive(message = "집 카드 ID가 올바르지 않습니다.")
        Long homeCardId,

        @Schema(description = "실제 계약 보증금 (원)", example = "48000000", minimum = "0")
        @NotNull(message = "보증금을 입력해 주세요.") @PositiveOrZero(message = "보증금은 0원 이상이어야 합니다.")
        Long deposit,

        @Schema(description = "월세 (원)", example = "0", minimum = "0")
        @NotNull(message = "월세를 입력해 주세요.") @PositiveOrZero(message = "월세는 0원 이상이어야 합니다.")
        Long monthlyRent,

        @Schema(description = "계약 시작일", example = "2025-01-01")
        @NotNull(message = "시작일을 입력해 주세요.")
        LocalDate startDate,

        @Schema(description = "계약 종료일. startDate보다 늦어야 합니다.", example = "2026-12-31")
        @NotNull(message = "종료일을 입력해 주세요.")
        LocalDate endDate) {
}
