package com.youthhousing.lease.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "LeaseTerms", description = "계약 조건 이력 한 건 (lease_version)",
        requiredProperties = {"leaseVersionId", "versionNo", "deposit", "monthlyRent", "startDate", "endDate"})
public record LeaseTerms(
        @Schema(example = "11") long leaseVersionId,
        @Schema(example = "1", minimum = "1") int versionNo,
        @Schema(description = "보증금 (원)", example = "48000000") long deposit,
        @Schema(description = "월세 (원)", example = "0") long monthlyRent,
        @Schema(example = "2025-01-01") LocalDate startDate,
        @Schema(example = "2026-12-31") LocalDate endDate) {
}
