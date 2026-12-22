package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LeaseSummary",
        requiredProperties = {"leaseId", "revision", "homeCard", "currentTerms", "totalRefunded", "remaining"})
public record LeaseSummary(
        @Schema(example = "7") long leaseId,
        @Schema(example = "0", minimum = "0") int revision,
        HomeCardSummary homeCard,
        @Schema(description = "현재 조건 = 가장 큰 versionNo (DEC-21)") LeaseTerms currentTerms,
        @Schema(description = "반환 누계 (원, 서버 계산)", example = "40000000") long totalRefunded,
        @Schema(description = "미반환액 = 현재 보증금 − 반환 누계 (원, 서버 계산, DEC-28)", example = "8000000") long remaining) {
}
