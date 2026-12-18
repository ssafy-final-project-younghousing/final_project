package com.youthhousing.consultation.api.dto;

import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.FactEntry;
import com.youthhousing.consultation.domain.Question;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/** 상담 사건 (OpenAPI ConsultationCase). 계약 값(facts의 LEASE·MOVE_IN_CHECK)은 조회 시점 기준이다 */
@Schema(name = "ConsultationCase", requiredProperties = {"caseId", "leaseId", "status", "revision", "facts", "question",
        "pendingQuestionCount", "analysis", "failure", "createdAt", "updatedAt"})
public record ConsultationView(
        long caseId,
        long leaseId,
        ConsultationStatus status,
        @Schema(description = "사실이 바뀔 때마다 1 증가 (DEC-34)") int revision,
        List<FactEntry> facts,
        @Schema(description = "NEEDS_INFO일 때 지금 답할 질문 하나. 그 외에는 null", nullable = true) Question question,
        @Schema(description = "지금 질문을 포함해 남은 질문 수 (답변에 따라 늘거나 줄 수 있음)") int pendingQuestionCount,
        @Schema(description = "최신 분석. 아직 없으면 null", nullable = true) AnalysisView analysis,
        @Schema(description = "FAILED일 때 사유. 그 외에는 null", nullable = true) FailureView failure,
        Instant createdAt,
        Instant updatedAt) {
}
