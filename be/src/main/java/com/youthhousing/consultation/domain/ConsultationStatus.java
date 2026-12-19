package com.youthhousing.consultation.domain;

/**
 * 상담 상태. 전이 규칙은 consultation-erd.md "상담 상태 전이".
 * <pre>
 * NEEDS_INFO ──(마지막 답변)──► ANALYZING ──► COMPLETED / FAILED
 * COMPLETED·FAILED ──(재분석)──► ANALYZING
 * </pre>
 */
public enum ConsultationStatus {
    /** 빠진 필수 사실이 있어 질문 중 */
    NEEDS_INFO,
    /** AI 분석 중 (fe가 2초 간격으로 폴링) */
    ANALYZING,
    /** 결과 있음 */
    COMPLETED,
    /** 분석 실패 (failure_code 참고, 재분석 가능) */
    FAILED;

    /** 재분석은 결과가 났거나 실패한 상담만 할 수 있다 */
    public boolean canReanalyze() {
        return this == COMPLETED || this == FAILED;
    }
}
