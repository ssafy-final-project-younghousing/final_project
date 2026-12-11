# Feature 3·4 ERD 전체 관계 (10테이블 + Feature 1 `home_card`)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.0.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`05-mysql-erd.html`](../evidence/raw/2026-12-07_developer-b-originals/05-mysql-erd.html), [통합 결정 로그](../reasoning/decision-log.md) `DEC-37`·`DEC-41` |

테이블별 컬럼 정의는 기능 패키지 문서가 원본이다: [Feature 3 ERD](../../feat3-lease-schedule/contracts/lease-erd.md)(4개), [Feature 4 ERD](../../feat4-deposit-refund-ai/contracts/consultation-erd.md)(5개). 이 문서는 기능 사이의 관계와 소유권 경로만 다룬다.

## 관계도

```text
[Feature 1] home_card (PK id, user_id)
     │ 1
     └──o< N  lease (PK lease_id, FK home_id → home_card.id)                          [F3]
                 │ 1
                 ├──< N   lease_version (PK lease_version_id, UNIQUE(lease_id, version_no))  [F3]
                 │           │ 1
                 │           ├──o< N  reminder (FK lease_version_id)                  [F3 · 3순위]
                 │           └──o< N  ai_analysis (FK lease_version_id, 분석 기준 계약)  [F4]
                 ├──o< N  move_in_check (FK lease_id)                                 [F3]
                 ├──o< N  refund (FK lease_id, UNIQUE(lease_id, request_key))         [F4]
                 └──o< N  consultation_case (FK lease_id)                             [F4]
                             │ 1
                             └──o< N  ai_analysis (FK case_id)                        [F4]
                                         │ 1
                                         └──o< N  analysis_citation >o── 1 source_chunk  [F4]
```

## 기능 사이의 FK

| FK | 방향 | 의미 |
|---|---|---|
| `lease.home_id` → `home_card.id` | Feature 3 → 1 | 계약이 속한 집 카드. 소유자 확인의 출발점 (`DEC-37`, `DEC-41`). **물리 FK 없는 논리 참조** (2026-12-11, [Feature 3 ERD 0.2.0](../../feat3-lease-schedule/contracts/lease-erd.md)) |
| `refund.lease_id` → `lease.lease_id` | Feature 4 → 3 | 입금 한 건당 한 행 |
| `consultation_case.lease_id` → `lease.lease_id` | Feature 4 → 3 | 상담 사건 |
| `ai_analysis.lease_version_id` → `lease_version.lease_version_id` | Feature 4 → 3 | 분석 당시 기준 계약 조건 |

## 소유권 확인 경로 (`DEC-41`)

| 요청 대상 | 확인 경로 |
|---|---|
| `GET /api/homes/{homeCardId}/leases`, `POST /api/leases` | `home_card.id = {id 또는 home_id}` AND `home_card.user_id = auth_user_id` |
| `/api/leases/{leaseId}/...` | `lease.lease_id = {id}` → `lease.home_id` → `home_card.user_id = auth_user_id`, `lease.deleted_at IS NULL` |
| `/api/consultations/{caseId}/...` | `consultation_case.case_id = {id}` → `lease` → `home_card.user_id = auth_user_id` |

어느 단계에서든 맞지 않으면 `404`다. `home_card`가 소프트 삭제되어도 계약은 계속 보이며, 소유자 확인에는 삭제된 집 카드의 `user_id`도 쓴다 (2026-12-11 결정). 새 계약 등록(`POST /api/leases`)만 삭제되지 않은 집 카드를 요구한다.

### Feature 1에 요청할 포트 메서드 (2026-12-11 · 협의 필요)

Feature 3은 `home_card`를 직접 조회하지 않고 같은 Spring Boot 안의 Feature 1 공개 포트 `HomeCardQueryPort`로 읽는다 ([`feat3-handoff.md`](../../feat1-feat2-integration/contracts/feat3-handoff.md)). 위 규칙과 API 명세를 구현하려면 아래 두 메서드가 필요하다. 포트는 Feature 1 코드이므로 Feature 1 담당자가 구현하거나 시그니처를 합의한다.

```java
public interface HomeCardQueryPort {
    /** 소유자가 맞으면 반환. 소프트 삭제된 카드도 포함 (deletedAt으로 구분). 타인 소유·없음은 Optional.empty(). */
    Optional<HomeCardRef> findByIdForOwner(long homeCardId, long userId);

    /** 사용자의 집 카드 전체. 소프트 삭제된 카드 포함. GET /api/leases(내 계약 전체)에서 home_id 목록을 얻는 데 씀. */
    List<HomeCardRef> findAllByOwner(long userId);
}

public record HomeCardRef(
    long homeCardId,
    long userId,
    String cardLabel,        // NULL 가능
    String addressText,
    int depositManwon,       // 응답에서 ×10,000 → offeredDeposit(원)
    Instant deletedAt        // NULL이면 활성
) {}
```

| 메서드 | 쓰는 API |
|---|---|
| `findByIdForOwner` | `GET /api/homes/{homeCardId}/leases`, `POST /api/leases`(활성 여부 추가 확인), 모든 `/api/leases/{leaseId}/...`의 소유권 확인과 집 요약 |
| `findAllByOwner` | `GET /api/leases` |

## 인증 테이블

`users`, `refresh_token`은 공통 Auth 모듈(개발자 B) 소유다: [인증 ERD](./auth-erd.md). Feature 1·2·3·4 테이블의 `user_id`는 모두 `users.user_id`를 논리 참조한다.

## 다음 단계

컬럼 타입·NULL·인덱스를 확정한 MySQL DDL은 `WAVE-8`(Feature 3 테이블)과 `WAVE-9`(Feature 4 테이블)의 Flyway 마이그레이션으로 Feature 1·2 [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) 형식에 맞춰 작성한다.
