package com.youthhousing.consultation.domain;

/** 사실의 출처. LEASE·MOVE_IN_CHECK는 서버가 Feature 3 데이터에서 자동으로 채운다 */
public enum FactSource {
    LEASE,
    MOVE_IN_CHECK,
    USER
}
