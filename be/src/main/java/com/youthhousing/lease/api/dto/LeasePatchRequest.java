package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;

@Schema(name = "LeasePatchRequest",
        description = "현재 계약 조건 수정 (오타 수정). revision과 바꿀 필드만 보냅니다. 바꿀 필드가 하나도 없으면 400.",
        requiredProperties = {"revision"})
public record LeasePatchRequest(
        @Schema(description = "마지막으로 조회한 계약의 revision", example = "0", minimum = "0")
        @NotNull(message = "revision이 필요합니다.") @PositiveOrZero
        Integer revision,

        @Schema(description = "보증금 (원)", example = "45000000", minimum = "0")
        @PositiveOrZero(message = "보증금은 0원 이상이어야 합니다.")
        Long deposit,

        @Schema(description = "월세 (원)", minimum = "0")
        @PositiveOrZero(message = "월세는 0원 이상이어야 합니다.")
        Long monthlyRent,

        @Schema(description = "계약 시작일")
        LocalDate startDate,

        @Schema(description = "계약 종료일")
        LocalDate endDate) {

    public boolean hasChanges() {
        return deposit != null || monthlyRent != null || startDate != null || endDate != null;
    }
}
