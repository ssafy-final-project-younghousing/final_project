package com.youthhousing.consultation.application;

import java.time.LocalDateTime;

/**
 * 분석 요청 이벤트. 상담이 ANALYZING으로 바뀐 트랜잭션이 커밋된 뒤에 분석을 시작한다.
 *
 * @param startedAt ANALYZING으로 바꾼 시각(consultation_case.updated_at). 결과를 저장할 때 이 값이 그대로여야 한다
 *                  (그사이 재분석·시간 초과 정리가 있었다면 이 실행의 결과는 버린다)
 */
public record AnalysisRequested(long caseId, LocalDateTime startedAt) {
}
