package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "LeaseDetail", description = "계약 상세 (B-03). LeaseSummary에 이력·입주 체크·반환 내역을 더한 것",
        requiredProperties = {"leaseId", "revision", "homeCard", "currentTerms", "totalRefunded", "remaining",
                "versions", "checks", "refunds"})
public record LeaseDetail(
        @Schema(example = "7") long leaseId,
        @Schema(example = "0", minimum = "0") int revision,
        HomeCardSummary homeCard,
        @Schema(description = "현재 조건 = 가장 큰 versionNo (DEC-21)") LeaseTerms currentTerms,
        @Schema(description = "반환 누계 (원, 서버 계산)", example = "40000000") long totalRefunded,
        @Schema(description = "미반환액 = 현재 보증금 − 반환 누계 (원, 서버 계산, DEC-28)", example = "8000000") long remaining,
        @Schema(description = "조건 이력 전체 (versionNo 오름차순)") List<LeaseTerms> versions,
        @Schema(description = "저장된 입주 체크 (저장하지 않은 항목은 빠짐)") List<MoveInCheckView> checks,
        @Schema(description = "반환 기록 (paidOn 오름차순)") List<RefundItem> refunds) {
}
