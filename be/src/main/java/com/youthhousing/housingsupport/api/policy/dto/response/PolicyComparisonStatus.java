package com.youthhousing.housingsupport.api.policy.dto.response;

/** 지원 조건 변경 비교 결과의 준비·동일 조건·매칭 없음·정보 부족 상태를 구분합니다. */
public enum PolicyComparisonStatus {
    READY,
    NO_CHANGE,
    NO_MATCH,
    INCOMPLETE
}
