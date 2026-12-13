# Technical Contracts · Feature 3 (`feat3-lease-schedule`, 8 REST Endpoints)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `0.2.0` |
| 갱신일 | `2026-12-11` |
| 근거 | 원본 [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf), [`03-screen-definition.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/03-screen-definition.html), [통합 결정 로그](../../feat3-feat4-integration/reasoning/decision-log.md) `DEC-42`~`DEC-49` |

Vue 3 SPA → Spring Boot → MyBatis → MySQL 8.4. **요청·응답·오류의 정본은 OpenAPI 명세 [`feat3-feat4.yaml`](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml)의 `Leases` 태그다.** 경로·본문·인증·멱등 등 공통 규칙은 [Feature 3·4 공통 규칙](../../feat3-feat4-integration/contracts/api-and-data-contracts.md). 8개 API 모두 인증 필수다.

## 1. 내부 API 요약

| Method & Path | 화면 | 요청 | 성공 응답 | 규칙 |
|---|---|---|---|---|
| `GET /api/homes/{homeCardId}/leases` | `B-01` | 경로에 집 카드 ID | `200` 계약 목록(`LeaseSummary[]`) | 본인 집 카드만(`404 HOME_CARD_NOT_FOUND`), 삭제된 계약 제외, 시작일 내림차순 |
| `GET /api/leases` | `B-12` | 없음 | `200` 내 계약 전체 | 집 카드가 삭제된 계약도 포함(`homeCard.deleted=true`), 종료일 오름차순 |
| `POST /api/leases` | `B-02` | `homeCardId`, `deposit`, `monthlyRent`, `startDate`, `endDate` (+ 선택 `Idempotency-Key`) | `201` `leaseId`, `leaseVersionId`, `versionNo`, `revision` | 계약 + 첫 이력(`versionNo=1`) 한 트랜잭션. `endDate <= startDate`면 `400`. 삭제된 집 카드는 `404` |
| `GET /api/leases/{leaseId}` | `B-03` | 경로에 계약 ID | `200` 집 요약, 현재 조건, 이력, 입주 체크, 반환 내역, 반환 누계, 미반환액, `revision` | 현재 조건 = 가장 큰 `versionNo`. 미반환액은 서버 계산(`DEC-28`) |
| `PATCH /api/leases/{leaseId}` | `B-11` | `revision` + 바꿀 필드 | `200` 상세 | 현재 이력을 새 이력 없이 수정. `revision` 불일치 `409`. 보증금은 반환 누계보다 작아질 수 없음. v2 이상이면 시작일 > 직전 이력 종료일 (`DEC-51`) |
| `PUT /api/leases/{leaseId}/checks/{checkType}` | `B-04` | 경로에 `MOVE_IN_REPORT`·`FIXED_DATE`, 본문 `confirmedDate` | `200` 저장된 체크 항목 | 항목 하나가 한 행, 덮어쓰기. `revision`은 그대로 |
| `DELETE /api/leases/{leaseId}` | `B-06` | 경로에 계약 ID | `204` 본문 없음 | 논리 삭제 + 대기 알림 취소 한 트랜잭션 |
| `POST /api/leases/{leaseId}/versions` | `B-05` | `revision`, `deposit`, `monthlyRent`, `startDate`, `endDate` | `201` `leaseVersionId`, `versionNo`, `revision` | 새 이력 + 알림 취소·등록 한 트랜잭션. 시작일 > 현재 이력 종료일 (`DEC-51`). `revision` 불일치 `409` (3순위) |

### 주요 오류

| HTTP | 코드 |
|---|---|
| `400` | `LEASE_VALIDATION` (종료일 ≤ 시작일, 음수 금액, 보증금 < 반환 누계, 직전 이력과 기간 겹침) |
| `401` | `AUTH_REQUIRED` |
| `404` | `HOME_CARD_NOT_FOUND`, `LEASE_NOT_FOUND` (타인 소유·삭제된 것도 같은 응답) |
| `409` | `LEASE_REVISION_CONFLICT`, `IDEMPOTENCY_CONFLICT` |

### 예시

```jsonc
// POST /api/leases   (Idempotency-Key: b7e1c2d4-…)
{ "homeCardId": 42, "deposit": 48000000, "monthlyRent": 0, "startDate": "2025-01-01", "endDate": "2026-12-31" }
// → 201
{ "data": { "leaseId": 7, "leaseVersionId": 11, "versionNo": 1, "revision": 0 },
  "meta": { "requestId": "…", "asOf": null, "status": "NORMAL" } }
```

## 2. Feature 1·2에서 받는 데이터

- 계약 등록은 Feature 1 집 카드에서 시작하며 `homeCardId`만 받는다. Feature 1·2가 정의한 [`HousingContext v1.1.0`](../../feat1-feat2-integration/contracts/feat3-handoff.md)으로 주소를 자동 입력할지는 `OQ-06`.
- 집 이름·주소·제시 보증금은 `HomeCardQueryPort`로 조회해 응답 `homeCard`에 담는다 (`DEC-48`).

## 3. 데이터 계약

- 테이블 4개(`lease`, `lease_version`, `move_in_check`, `reminder`)의 컬럼, 제약, DDL 초안은 [`lease-erd.md`](./lease-erd.md).
- Feature 4가 쓰는 `refund`, `consultation_case`는 `lease_id`를 참조한다: [Feature 4 ERD](../../feat4-deposit-refund-ai/contracts/consultation-erd.md).
