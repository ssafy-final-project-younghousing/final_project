package com.youthhousing.consultation.persistence;

import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.Judgement;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 상담 목록 한 줄. judgement는 최신 분석 result JSON에서 꺼낸다 (분석 전이면 null) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsultationSummaryRow {
    private Long caseId;
    private ConsultationStatus status;
    private Judgement judgement;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
