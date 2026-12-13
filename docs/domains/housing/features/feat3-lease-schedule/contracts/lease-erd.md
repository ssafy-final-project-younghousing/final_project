# Feature 3 ERD · 계약·이력·입주 체크·알림 (MySQL 8.4)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`05-mysql-erd.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/05-mysql-erd.html), [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf) 4장 |

개발자 B 원본의 10개 테이블 중 Feature 3 소유 4개다. 나머지 5개(`refund`, `consultation_case`, `ai_analysis`, `source_chunk`, `analysis_citation`)는 [Feature 4 ERD](../../feat4-deposit-refund-ai/contracts/consultation-erd.md)에 있다. 원본은 초기기능서 ERD 컬럼을 그대로 따르고 구현에 꼭 필요한 컬럼 2개만 보완했다(이 문서에서는 `lease.deleted_at`). MySQL DDL은 `WAVE-8` Flyway 마이그레이션에서 Feature 1·2 [`mvp-erd.md`](../../feat1-feat2-integration/contracts/mvp-erd.md) 형식으로 쓴다.

## 관계

```text
home_card (Feature 1)  1 ──o< N  lease                 (컬럼 home_id → home_card.id, DEC-37)
lease                  1 ──< N   lease_version         (최초·갱신 조건 한 건씩)
lease                  1 ──o< N  move_in_check         (항목 하나가 한 행)
lease_version          1 ──o< N  reminder              (3순위 · 후속)
lease                  1 ──o< N  refund, consultation_case   (Feature 4)
lease_version          1 ──o< N  ai_analysis           (Feature 4, 분석 기준 계약)
```

## 테이블 정의

### `lease` 계약

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `lease_id` | `bigint` | |
| FK | `home_id` | `bigint` | 집 카드 참조. 값은 `home_card.id` (`DEC-37`) |
| | `revision` | `int` | 동시 수정 확인용 (`DEC-22`) |
| | `deleted_at` *(보완)* | `datetime` | 논리 삭제 시각 (`DEC-23`) |

### `lease_version` 계약 이력

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `lease_version_id` | `bigint` | |
| FK | `lease_id` | `bigint` | |
| | `version_no` | `int` | 계약별 이력 번호 |
| | `deposit` | `bigint` | 실제 보증금 (원) |
| | `monthly_rent` | `bigint` | 월세 (원) |
| | `start_date` | `date` | |
| | `end_date` | `date` | |

### `move_in_check` 입주 체크리스트

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `check_id` | `bigint` | |
| FK | `lease_id` | `bigint` | |
| | `check_type` | `string` | 전입신고·확정일자 등 (`OQ-08`) |
| | `confirmed_date` | `date` | 확인한 날짜 |

### `reminder` 알림 일정 · 3순위

| 키 | 컬럼 | 타입 | 설명 |
|---|---|---|---|
| PK | `reminder_id` | `bigint` | |
| FK | `lease_version_id` | `bigint` | |
| | `due_at` | `datetime` | 알림 예정 시각 |
| | `status` | `string` | 대기·발송·취소 |

## 제약과 정합성

| 대상 | 규칙 | 결정 |
|---|---|---|
| `lease_version` | `UNIQUE (lease_id, version_no)`. 현재 조건 = 가장 큰 `version_no` | `DEC-21` |
| `lease.revision` | 갱신 때 조건부 `UPDATE`. 영향 행 0이면 `409` | `DEC-22` |
| `lease.deleted_at` | 기능서의 "논리 삭제" 구현. 삭제 시 대기 `reminder`를 `취소`로 | `DEC-23` |
| `move_in_check` | 같은 계약·같은 `check_type`은 한 행이어야 `PUT`이 덮어쓰기가 된다. `UNIQUE (lease_id, check_type)`은 원본에 없어 **제안** | `DEC-24` |

## Feature 1·2 정본과의 연결

- 컬럼 이름은 원본대로 `home_id`, 가리키는 대상은 `home_card(id)`다 (`DEC-37`).
- `lease`에 `user_id`를 따로 두지 않는다. 소유자는 `home_card.user_id`로 확인한다 (`DEC-41`). 경로는 [통합 ERD](../../feat3-feat4-integration/contracts/erd-overview.md#소유권-확인-경로-dec-41).
- 금액 컬럼(`deposit`, `monthly_rent`)은 원 단위 `bigint`다 (`DEC-40`).
- Feature 1·2 테이블처럼 `created_at`, `updated_at`을 둘지는 DDL 작성 때 정한다 (원본에 없음, **제안**).
