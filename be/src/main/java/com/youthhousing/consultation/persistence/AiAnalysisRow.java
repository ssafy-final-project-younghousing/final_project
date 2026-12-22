package com.youthhousing.consultation.persistence;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** ai_analysis 테이블 한 행. inputSnapshot·result는 JSON 문자열 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiAnalysisRow {
    private Long analysisId;
    private Long caseId;
    private Long leaseVersionId;
    private Integer caseRevision;
    private String inputSnapshot;
    private String result;
    private String modelVersion;
    private LocalDateTime createdAt;
}
