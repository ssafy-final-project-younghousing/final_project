package com.youthhousing.lease.port;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * <b>임시</b> 집 카드 조회. Feature 1이 {@link HomeCardQueryPort} 실제 구현을 추가하면 이 클래스를 삭제한다.
 * <p>
 * 고정 데이터 (local에서 {@code X-Dev-User-Id} 헤더와 함께 쓰기):
 * <ul>
 *   <li>집 카드 1 · 사용자 1 · 대전 서구 ○○빌라 · 제시 보증금 5,000만 원</li>
 *   <li>집 카드 2 · 사용자 1 · 삭제된 집 카드</li>
 *   <li>집 카드 3 · 사용자 2 · 다른 사용자의 집</li>
 * </ul>
 */
@Component
@Profile("!prod")
public class FakeHomeCardQueryAdapter implements HomeCardQueryPort {

    private static final Map<Long, HomeCardRef> CARDS = Map.of(
            1L, new HomeCardRef(1L, 1L, "대전 서구 ○○빌라", "대전광역시 서구 ○○로 12", 5_000, null),
            2L, new HomeCardRef(2L, 1L, "예전에 본 집", "대전광역시 유성구 △△로 3", 4_000, Instant.parse("2026-12-01T00:00:00Z")),
            3L, new HomeCardRef(3L, 2L, "다른 사람의 집", "서울특별시 강남구 □□로 7", 10_000, null));

    @Override
    public Optional<HomeCardRef> findByIdForOwner(long homeCardId, long userId) {
        return Optional.ofNullable(CARDS.get(homeCardId)).filter(card -> card.userId() == userId);
    }

    @Override
    public List<HomeCardRef> findAllByOwner(long userId) {
        return CARDS.values().stream().filter(card -> card.userId() == userId).toList();
    }
}
