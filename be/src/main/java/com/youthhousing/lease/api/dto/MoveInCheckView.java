package com.youthhousing.lease.api.dto;

import com.youthhousing.lease.domain.CheckType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "MoveInCheck", requiredProperties = {"checkType", "confirmedDate"})
public record MoveInCheckView(
        @Schema(description = "MOVE_IN_REPORT 전입신고 · FIXED_DATE 확정일자") CheckType checkType,
        @Schema(example = "2025-01-02") LocalDate confirmedDate) {
}
