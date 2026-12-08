# Technical Contracts · Feature 3 (`feat3-lease-schedule`, 6 REST Endpoints)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf), [`03-screen-definition.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/03-screen-definition.html), [원본 검토 기록](../../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md) |

React → Spring Boot → MyBatis → MySQL 8.4. 요청·응답 본문은 JSON, `{id}`는 계약 ID, 금액은 원 단위 정수, 날짜는 `YYYY-MM-DD`. 모두 구현 전 설계안이다. 경로(`DEC-38`, `/api` 접두사 없음), 집 카드 키(`DEC-37`), 금액 단위(`DEC-40`), 인증·소유권(`DEC-41`)은 [Feature 3·4 공통 규칙](../../feat3-feat4-integration/contracts/api-and-data-contracts.md)을 따른다. 6개 API 모두 인증 필수다.

## 1. 내부 API 계약

| Method & Path | 근거 | 요청 | 성공 응답 | 규칙 |
|---|---|---|---|---|
| `GET /homes/{id}/leases` | 연결 제안 | 경로에 집 카드 ID (`home_card.id`) | `200` 계약 목록 | 본인 집 카드만(`DEC-41`), 삭제된 계약(`deleted_at`) 제외 |
| `POST /leases` | 기능서 명세 | `home_id`, `deposit`, `monthly_rent`, `start_date`, `end_date` | `201` `lease_id`, `lease_version_id`, `revision` | 계약 + 첫 이력 한 트랜잭션. `end_date < start_date`면 `400` |
| `GET /leases/{id}` | 연결 제안 | 경로에 계약 ID | `200` 현재 조건, 갱신 이력, 입주 체크, 반환 내역, 미반환액, `revision` | 현재 조건 = 가장 큰 `version_no`. 미반환액은 Feature 4 규칙(`DEC-28`)으로 서버 계산 |
| `PUT /leases/{id}/checks/{type}` | 연결 제안 | 경로에 `check_type`, 본문 `confirmed_date` | `200` 저장된 체크 항목 | 항목 하나가 한 행 |
| `DELETE /leases/{id}` | 연결 제안 | 경로에 계약 ID | `204` 본문 없음 | 논리 삭제 + 대기 알림 취소 한 트랜잭션 |
| `POST /leases/{id}/versions` | 기능서 명세 | `revision`, `deposit`, `monthly_rent`, `start_date`, `end_date` | `201` `lease_version_id`, `version_no`, `revision` | 새 이력 + 알림 취소·등록 한 트랜잭션. `revision` 불일치 `409` (3순위) |

### 공통 오류

| 코드 | 의미 |
|---|---|
| `400` | 입력값 오류 (예: 종료일 < 시작일, 음수 금액) |
| `401` | `AUTH_REQUIRED`: 유효한 JWT/Session 없음 (`DEC-41`) |
| `404` | 계약 또는 집 카드 없음. 타인 소유·삭제된 것도 같은 응답 (`DEC-41`) |
| `409` | 갱신 버전(`revision`) 충돌 |

### 예시

```jsonc
// POST /leases
{ "home_id": 42, "deposit": 48000000, "monthly_rent": 0, "start_date": "2025-01-01", "end_date": "2026-12-31" }
// → 201
{ "lease_id": 7, "lease_version_id": 11, "revision": 0 }
```

`revision` 초기값(0 또는 1)은 원본에 없어서 예시 값이다.

## 2. Feature 1·2에서 받는 데이터

- 계약 등록은 Feature 1 집 카드에서 시작한다. Feature 1·2는 [`HousingContext v1.1.0`](../../feat1-feat2-integration/contracts/feat3-handoff.md)으로 `homeCardRef`(집 카드·건물 요약·월 지출 스냅샷 ID)와 정책·공고 참조를 넘기기로 정했다. 이 envelope를 받아 주소를 자동 입력할지는 `OQ-06`.
- 받는 쪽 서버 재검증, 정확 소득·좌표·대화 원문 비전달 규칙은 위 계약 문서를 그대로 따른다.

## 3. 데이터 계약

- 테이블 4개(`lease`, `lease_version`, `move_in_check`, `reminder`)의 컬럼과 제약은 [`lease-erd.md`](./lease-erd.md).
- Feature 4가 쓰는 `refund`, `consultation_case`는 `lease_id`를 참조한다: [Feature 4 ERD](../../feat4-deposit-refund-ai/contracts/consultation-erd.md).
