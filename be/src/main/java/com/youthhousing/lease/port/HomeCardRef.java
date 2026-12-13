package com.youthhousing.lease.port;

import java.time.Instant;

/**
 * Feature 1 집 카드 요약.
 *
 * @param cardLabel     사용자가 붙인 이름 (NULL 가능)
 * @param depositManwon 제시 보증금 (만원). 응답에서는 ×10,000 해서 원으로 바꾼다 (DEC-40)
 * @param deletedAt     NULL이면 활성
 */
public record HomeCardRef(
        long homeCardId,
        long userId,
        String cardLabel,
        String addressText,
        int depositManwon,
        Instant deletedAt) {

    public boolean deleted() {
        return deletedAt != null;
    }

    public long offeredDepositWon() {
        return depositManwon * 10_000L;
    }
}
