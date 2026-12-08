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
| `lease.home_id` → `home_card.id` | Feature 3 → 1 | 계약이 속한 집 카드. 소유자 확인의 출발점 (`DEC-37`, `DEC-41`) |
| `refund.lease_id` → `lease.lease_id` | Feature 4 → 3 | 입금 한 건당 한 행 |
| `consultation_case.lease_id` → `lease.lease_id` | Feature 4 → 3 | 상담 사건 |
| `ai_analysis.lease_version_id` → `lease_version.lease_version_id` | Feature 4 → 3 | 분석 당시 기준 계약 조건 |

## 소유권 확인 경로 (`DEC-41`)

| 요청 대상 | 확인 경로 |
|---|---|
| `GET /homes/{id}/leases`, `POST /leases` | `home_card.id = {id 또는 home_id}` AND `home_card.user_id = auth_user_id` |
| `/leases/{id}/...` | `lease.lease_id = {id}` → `lease.home_id` → `home_card.user_id = auth_user_id`, `lease.deleted_at IS NULL` |
| `/consultations/{id}/...` | `consultation_case.case_id = {id}` → `lease` → `home_card.user_id = auth_user_id` |

어느 단계에서든 맞지 않으면 `404`다. `home_card`가 소프트 삭제된 경우 계약을 계속 보여 줄지는 원본·정본 모두 정의가 없다.

## 다음 단계

컬럼 타입·NULL·인덱스를 확정한 MySQL DDL은 `WAVE-8`(Feature 3 테이블)과 `WAVE-9`(Feature 4 테이블)의 Flyway 마이그레이션으로 Feature 1·2 [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) 형식에 맞춰 작성한다.
