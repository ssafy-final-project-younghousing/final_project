package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;

@Schema(name = "LeaseVersionCreateRequest", description = "계약 갱신 요청 (B-05)",
        requiredProperties = {"revision", "deposit", "monthlyRent", "startDate", "endDate"})
public record LeaseVersionCreateRequest(
        @Schema(description = "마지막으로 조회한 계약의 revision", example = "0", minimum = "0")
        @NotNull(message = "revision이 필요합니다.") @PositiveOrZero
        Integer revision,

        @Schema(description = "새 보증금 (원)", example = "50000000", minimum = "0")
        @NotNull(message = "보증금을 입력해 주세요.") @PositiveOrZero(message = "보증금은 0원 이상이어야 합니다.")
        Long deposit,

        @Schema(description = "새 월세 (원)", example = "0", minimum = "0")
        @NotNull(message = "월세를 입력해 주세요.") @PositiveOrZero(message = "월세는 0원 이상이어야 합니다.")
        Long monthlyRent,

        @Schema(description = "새 계약 시작일", example = "2027-01-01")
        @NotNull(message = "시작일을 입력해 주세요.")
        LocalDate startDate,

        @Schema(description = "새 계약 종료일. startDate보다 늦어야 합니다.", example = "2028-12-31")
        @NotNull(message = "종료일을 입력해 주세요.")
        LocalDate endDate) {
}
