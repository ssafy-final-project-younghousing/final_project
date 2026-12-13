package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "RefundItem", description = "반환 기록 한 건 (Feature 4 refund)",
        requiredProperties = {"refundId", "paidOn", "amount"})
public record RefundItem(
        @Schema(example = "3") long refundId,
        @Schema(example = "2026-12-20") LocalDate paidOn,
        @Schema(description = "반환받은 금액 (원)", example = "40000000") long amount) {
}
