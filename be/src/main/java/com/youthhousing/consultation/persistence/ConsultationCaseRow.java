package com.youthhousing.consultation.persistence;

import com.youthhousing.consultation.domain.ConsultationStatus;
import com.youthhousing.consultation.domain.FailureCode;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** consultation_case 테이블 한 행. facts는 JSON 문자열 그대로 (ConsultationJson이 변환) */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsultationCaseRow {
    private Long caseId;
    private Long leaseId;
    private ConsultationStatus status;
    private Integer revision;
    private String facts;
    private FailureCode failureCode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
