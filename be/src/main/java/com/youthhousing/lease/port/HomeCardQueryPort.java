package com.youthhousing.lease.port;

import java.util.List;
import java.util.Optional;

/**
 * Feature 3이 Feature 1 집 카드를 읽는 포트 (DEC-41, DEC-48).
 * <p>
 * 구현은 Feature 1(개발자 A)이 제공한다. 시그니처는
 * docs/.../feat3-feat4-integration/contracts/erd-overview.md "Feature 1에 요청할 포트 메서드"에서 합의 중이다.
 * 실제 구현이 생기기 전까지는 {@link FakeHomeCardQueryAdapter}를 쓴다.
 */
public interface HomeCardQueryPort {

    /** 소유자가 맞으면 반환한다. 소프트 삭제된 카드도 포함한다. 타인 소유·없음은 empty. */
    Optional<HomeCardRef> findByIdForOwner(long homeCardId, long userId);

    /** 사용자의 집 카드 전체. 소프트 삭제된 카드도 포함한다. */
    List<HomeCardRef> findAllByOwner(long userId);
}
