package com.youthhousing.consultation.domain;

/** 판단 결과 3종 (DEC-31) */
public enum Judgement {
    /** 청구 가능 */
    CLAIMABLE,
    /** 청구가 어려움 */
    DIFFICULT,
    /** 추가 확인 필요 */
    NEEDS_MORE_INFO
}
