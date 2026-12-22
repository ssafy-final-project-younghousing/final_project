package com.youthhousing.refund.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

@Schema(name = "RefundCreateRequest", description = "반환금 기록 요청 (B-07)", requiredProperties = {"paidOn", "amount"})
public record RefundCreateRequest(
        @Schema(description = "반환받은 날짜 (오늘 이후 불가, 한국 시간 기준)", example = "2026-12-20")
        @NotNull(message = "반환받은 날짜를 입력해 주세요.")
        LocalDate paidOn,

        @Schema(description = "반환받은 금액 (원). 현재 미반환액 이하", example = "40000000")
        @NotNull(message = "금액을 입력해 주세요.") @Positive(message = "금액은 1원 이상이어야 합니다.")
        Long amount) {
}
