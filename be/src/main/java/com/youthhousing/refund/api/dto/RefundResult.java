package com.youthhousing.refund.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "RefundResult", requiredProperties = {"refundId", "totalRefunded", "remaining"})
public record RefundResult(
        @Schema(example = "3") long refundId,
        @Schema(description = "반환 누계 (원, 서버 계산)", example = "40000000") long totalRefunded,
        @Schema(description = "미반환액 = 현재 보증금 − 반환 누계 (원, 서버 계산, DEC-28)", example = "8000000") long remaining) {
}
