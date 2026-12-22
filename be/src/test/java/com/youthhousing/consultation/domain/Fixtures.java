package com.youthhousing.consultation.domain;

import java.time.LocalDate;

/** 상담 테스트 공통 값. 보증금 48,000,000 − 반환 40,000,000 = 미반환 8,000,000 (원본 예시) */
public final class Fixtures {

    public static final LocalDate MOVE_IN = LocalDate.of(2025, 1, 2);

    private Fixtures() {
    }

    /** 입주 체크(전입신고·확정일자)가 모두 있는 계약 */
    public static AutoFacts leaseWithChecks() {
        return new AutoFacts(11L, 48_000_000L, 8_000_000L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31),
                MOVE_IN, MOVE_IN);
    }

    /** 입주 체크가 비어 있는 계약 */
    public static AutoFacts leaseWithoutChecks() {
        return new AutoFacts(11L, 48_000_000L, 8_000_000L, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31),
                null, null);
    }

    /** 퇴거일과 건물 상태(주거용·위반 없음)까지 답한 상태 */
    public static UserFacts startedWith(String moveOutDate) {
        return UserFacts.empty().with(FactKey.MOVE_OUT_DATE, FactAnswer.known(moveOutDate))
                .with(FactKey.BUILDING_STATUS, FactAnswer.known("NORMAL"));
    }
}
