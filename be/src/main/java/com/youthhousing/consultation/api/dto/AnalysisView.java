package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.AnalysisResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** 분석 한 건 (최신 것만 응답에 담는다). caseRevision·leaseVersionId로 어느 시점의 사실·계약으로 분석했는지 남긴다 (DEC-33) */
@Schema(name = "Analysis", requiredProperties = {"analysisId", "caseRevision", "leaseVersionId", "modelVersion", "createdAt", "result", "citations"})
public record AnalysisView(
        long analysisId,
        @Schema(description = "분석 당시 상담 revision") int caseRevision,
        @Schema(description = "분석 기준 계약 조건 이력") long leaseVersionId,
        @Schema(description = "분석에 쓴 모델", example = "deposit-consult") String modelVersion,
        Instant createdAt,
        AnalysisResult result,
        List<CitationView> citations) {
}
