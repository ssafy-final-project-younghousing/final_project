package com.youthhousing.consultation.domain;

/** 분석 실패 사유 (consultation_case.failure_code). HTTP 오류가 아니라 응답의 failure로 나간다 */
public enum FailureCode {
    AI_UNAVAILABLE("상담 모델이나 근거 검색에 연결하지 못했습니다. 잠시 후 다시 분석해 주세요."),
    AI_TIMEOUT("분석 시간이 초과되었습니다. 다시 분석해 주세요."),
    CITATION_UNVERIFIED("원문과 일치하는 근거를 찾지 못해 결과를 보여 드릴 수 없습니다. 다시 분석해 주세요.");

    private final String message;

    FailureCode(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
