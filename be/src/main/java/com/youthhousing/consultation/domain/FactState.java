package com.youthhousing.consultation.domain;

/** 사실 하나의 상태. 질문 대상은 MISSING뿐이다 (UNKNOWN은 이미 물었고 "모름"으로 답한 것) */
public enum FactState {
    /** 값 있음 */
    KNOWN,
    /** 사용자가 "모름"을 선택 */
    UNKNOWN,
    /** 아직 묻지 않음 */
    MISSING
}
