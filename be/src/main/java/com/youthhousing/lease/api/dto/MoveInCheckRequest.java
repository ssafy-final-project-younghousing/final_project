package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@Schema(name = "MoveInCheckRequest", requiredProperties = {"confirmedDate"})
public record MoveInCheckRequest(
        @Schema(description = "절차를 마친 날짜", example = "2025-01-02")
        @NotNull(message = "확인한 날짜를 입력해 주세요.")
        LocalDate confirmedDate) {
}
