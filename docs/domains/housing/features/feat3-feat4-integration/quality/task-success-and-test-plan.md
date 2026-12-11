# Task Success & Test Plan · Feature 3·4 통합 (`REQ-30` ~ `REQ-31`)

기능별 요구사항은 [Feature 3](../../feat3-lease-schedule/quality/task-success-and-test-plan.md)(`REQ-19`~`REQ-24`, `FAIL-13`~`FAIL-15`)과 [Feature 4](../../feat4-deposit-refund-ai/quality/task-success-and-test-plan.md)(`REQ-25`~`REQ-29`, `FAIL-16`~`FAIL-19`)에 있다. 여기는 두 기능을 함께 걸쳐야 검증되는 항목만 둔다. 검증은 모두 미실행이다.

## 요구사항

| ID | 우선순위 | 요구사항 | 범위 | 검증 방식 |
|---|---|---|---|---|
| `REQ-30` | P0 | MVP 전체 시나리오: 계약 등록 → 입주 체크 → 부분 반환 → 상세 재조회 → 상담 → 추가 질문 → 근거 있는 결과. 상담 중 주소·보증금을 다시 묻지 않음 | [전체 시나리오](../experience/screen-map-and-journey.md#mvp-전체-시나리오) 8단계 | E2E · 미실행 |
| `REQ-31` | P0 | 공통 인증·소유권: 10개 API 모두 인증 없으면 `401 AUTH_REQUIRED`, 타인 소유·삭제·미존재 계약·상담은 `404`. 본문·쿼리 `userId` 무시 | API 10개 (`DEC-41`) | contract + integration · 미실행 |

## 실패 방어

| ID | 실패 | 위험 | 방어 | 결정 |
|---|---|---|---|---|
| `FAIL-20` | 타인 계약·상담 접근 (IDOR) | 다른 사용자의 보증금·반환 내역·상담 결과 노출, ID 열거 | `lease.home_id` → `home_card.user_id = auth_user_id` 체인 확인, 실패는 모두 `404` | `DEC-41` |

## 통합 테스트 체크리스트

- 사용자 A의 계약 ID로 사용자 B가 10개 API를 호출하면 모두 `404`다 (`REQ-31`).
- 같은 `Idempotency-Key`로 반환금을 두 번 보내도 `GET /api/leases/{leaseId}`의 미반환액은 같다 (`REQ-25`, `REQ-30`).
- `B-04`에서 저장한 확정일자가 `B-08` 상담 `facts`에 입력 없이 들어간다 (`REQ-22`, `REQ-26`).
- 금액 필드는 모두 원 단위 정수다. 집 카드 제시 보증금 5,000만 원은 50,000,000으로 표시된다 (`DEC-40`).
