package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.Judgement;
import com.youthhousing.consultation.persistence.ConsultationSummaryRow;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.ZoneOffset;

/** 계약별 상담 목록 한 줄 (B-03) */
@Schema(name = "ConsultationSummary", requiredProperties = {"caseId", "status", "judgement", "createdAt", "updatedAt"})
public record ConsultationSummary(
        long caseId,
        ConsultationStatus status,
        @Schema(description = "최신 분석의 판단. 분석 전이면 null", nullable = true) Judgement judgement,
        Instant createdAt,
        Instant updatedAt) {

    public static ConsultationSummary from(ConsultationSummaryRow row) {
        return new ConsultationSummary(row.getCaseId(), row.getStatus(), row.getJudgement(),
                row.getCreatedAt().toInstant(ZoneOffset.UTC), row.getUpdatedAt().toInstant(ZoneOffset.UTC));
    }
}
