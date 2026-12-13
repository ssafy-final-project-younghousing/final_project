# PRD: Feature 3·4 통합 · 계약 관리와 보증금 반환 AI 상담

> 상태: `review` · 2026-12-08 공통 규칙(`DEC-37`~`DEC-41`) 확정, 기능별 설계는 `draft` · 미구현 · 기능 PRD는 [Feature 3](../feat3-lease-schedule/prd.md), [Feature 4](../feat4-deposit-refund-ai/prd.md), 시각화는 [`prd.html`](./prd.html)이다.

## 1. Executive Summary

관심 주택을 실제로 계약한 청년이 **계약을 한 번 등록하면**(Feature 3) 그 계약으로 **반환금을 기록하고 근거 있는 보증금 상담까지 받는다**(Feature 4). 두 기능은 `B-03` 내 계약 상세에서 이어지고, 선택한 `leaseId`를 유지해 상담 때 주소·보증금을 다시 묻지 않는다. 공통 규칙은 Feature 1·2 규약에 맞춰 `/api` 경로, `Idempotency-Key` 헤더, camelCase JSON과 응답 봉투를 쓰고(2026-12-11 `DEC-42`~`DEC-44`), 금액은 원 단위, 계약 소유자 확인은 Feature 1·2 정본의 `auth_user_id` · `404` 통일 규칙을 따른다. API 정본은 [OpenAPI 명세](../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml)다.

## 2. 고객과 User Relief

첫 독립을 한 대학생·사회초년생은 계약 정보와 입주 절차 날짜를 따로 보관하다가, 보증금을 돌려받지 못하는 순간 그 기록과 법적 보호 범위를 한꺼번에 찾아야 한다. 통합 흐름은 계약 시점에 남긴 기록이 그대로 상담 근거가 되게 해서, 남은 금액과 다음 행동을 원문 근거와 함께 보여 준다. 법적 확정 판단은 제공하지 않는다.

## 3. User Flow (`B-01` → `B-02` → `B-04` → `B-07` → `B-03` → `B-08` → `B-09` → `B-10`)

| 단계 | 화면 | 기능 | 시스템 동작 | 예외 방어 |
|---|---|---|---|---|
| 1 | `B-01`~`B-02` | Feature 3 | 집 카드 소유자 확인 후 계약 + 첫 이력 저장 | 타인 집 카드 `404` (`DEC-41`) |
| 2 | `B-04` | Feature 3 | 전입신고·확정일자 저장 | 항목 하나가 한 행 |
| 3 | `B-07` | Feature 4 | 반환금 기록, 미반환액 서버 계산 | 같은 `Idempotency-Key` 재전송은 처음 결과, 다른 본문 `409`, 미반환액 초과 `400` |
| 4 | `B-03` | Feature 3 + 4 | 현재 조건·체크·반환 누계·미반환액 | 서버 계산값만 표시 |
| 5 | `B-08`~`B-09` | Feature 4 | 저장된 사실 자동 반영, 빠진 사실만 질문 | 외부 호출은 트랜잭션 밖 |
| 6 | `B-10` | Feature 4 | 3종 판단·회수 절차·원문 인용 | 원문과 일치하는 인용만 표시 |

전체 시나리오와 화면 지도: [`experience/screen-map-and-journey.md`](./experience/screen-map-and-journey.md).

## 4. Scope & Features

| 범위 | 기능 | 우선순위 |
|---|---|---|
| Feature 3 | `F3-FEAT-01`~`05` 집 카드 연결·계약 등록·상세·입주 체크·삭제 | 1순위 · MVP |
| Feature 4 | `F4-FEAT-01`~`05` 반환금·상담 시작·추가 질문·RAG·결과 | 2순위 · MVP |
| Feature 3 | `F3-FEAT-06`~`07` 갱신 이력·만료 알림 | 3순위 · 후속 |
| Feature 4 | `F4-FEAT-06` 파인튜닝 효과 검증 | 3순위 · 후속 |
| 통합 | 공통 인증·소유권(`DEC-41`), MVP 전체 E2E | 1~2순위 |

**Out-of-Scope / Non-Goals**: 법적 확정 판단·소송 대리, 배당 회수 예상액 산정, 계약서 원문 보관·전자계약, 등기부·반환보증 가입 자동 조회.

## 5. API, ERD & Data Contract

- **공통 규칙과 API 10개 카탈로그**: [`contracts/api-and-data-contracts.md`](./contracts/api-and-data-contracts.md).
- **10테이블 관계와 소유권 경로**: [`contracts/erd-overview.md`](./contracts/erd-overview.md). 컬럼 정의는 [Feature 3 ERD](../feat3-lease-schedule/contracts/lease-erd.md), [Feature 4 ERD](../feat4-deposit-refund-ai/contracts/consultation-erd.md).

## 6. Requirements, Failure Defense & Waves

- **통합 요구사항 (`REQ-30`~`REQ-31`) 및 실패 방어 (`FAIL-20`)**: [`quality/task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md). 기능별은 `REQ-19`~`REQ-29`, `FAIL-13`~`FAIL-19`.
- **구현 Wave (`WAVE-8` → `WAVE-9` → `WAVE-10`)**: [`delivery/implementation-waves.md`](./delivery/implementation-waves.md).
- **결정 (`DEC-37`~`DEC-49`)과 남은 열린 질문 (`OQ-06`~`OQ-07`)**: [`reasoning/decision-log.md`](./reasoning/decision-log.md).
