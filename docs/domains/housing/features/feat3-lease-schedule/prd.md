# PRD: Feature 3 · 실제 계약 등록과 일정 관리

> 상태: `draft` · 2026-12-07 개발자 B 원본(초기기능서·화면정의서·워크플로우·ERD)을 정리한 구현 전 설계안 · 팀 합의 전 · 근거는 [원본 검토 기록](../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md), 시각화는 [`prd.html`](./prd.html)이다.

## 1. Executive Summary

관심 주택을 실제로 계약한 청년이 **집 카드에서 계약을 등록**하고(보증금·월세·시작일·만료일), **계약 상세에서 전입신고·확정일자를 확인한 날짜로 기록**하며, 갱신할 때는 **이전 조건을 이력으로 남긴다**. 계약은 `lease`, 최초·갱신 조건은 `lease_version`에 한 건씩 저장하고 `revision`으로 동시 수정을 막는다. 계약 상세는 Feature 4 보증금 상담의 출발점이어서, 여기 저장한 값이 상담에 그대로 쓰인다.

## 2. 고객과 User Relief

첫 독립을 한 대학생·사회초년생은 계약서의 보증금·기간, 전입신고·확정일자 날짜를 따로 보관하다가 갱신이나 퇴거 때 다시 찾느라 헤맨다. 보증금을 돌려받지 못하는 상황에서는 이 날짜들이 보호 여부를 가르는데, 기록이 없으면 상담 때마다 다시 입력해야 한다. Feature 3은 계약 한 건을 한 번 등록하면 다시 열어도 보증금·기간·확인 날짜가 유지되게 하고, 상담에서 그 값을 그대로 이어 쓴다.

## 3. User Flow (`B-01` → `B-02` → `B-03` → `B-04`)

| 단계 | 화면 | 기능 ID | 시스템 동작 | 예외 방어 |
|---|---|---|---|---|
| 1 | `B-01` 집 카드 | `F3-FEAT-01` | `GET /api/homes/{homeCardId}/leases`로 계약 유무 확인 → 없으면 `B-02`, 있으면 `B-03` | 제시 보증금(A)과 실제 보증금 분리 |
| 2 | `B-02` 계약 등록 | `F3-FEAT-02` | `POST /api/leases`: 계약 + 첫 이력(`version_no=1`)을 한 트랜잭션으로 저장 | 종료일 ≤ 시작일이면 `400` |
| 3 | `B-03` 내 계약 상세 | `F3-FEAT-03` | `GET /api/leases/{leaseId}`: 현재 조건·갱신 이력·입주 체크·반환 내역·미반환액·`revision` | 미반환액은 서버 계산값만 표시 |
| 4 | `B-04` 입주 체크 | `F3-FEAT-04` | `PUT /api/leases/{leaseId}/checks/{checkType}`: 항목 하나를 한 행으로 저장 | 상담 시작 때 `facts`로 자동 반영 |
| 5 | `B-06` 계약 삭제 | `F3-FEAT-05` | `DELETE /api/leases/{leaseId}`: 논리 삭제 + 대기 알림 취소 → `B-01` | `204` 본문 없음 |
| 6 | `B-11` 계약 조건 수정 | `F3-FEAT-08` | `PATCH /api/leases/{leaseId}`: 현재 이력을 새 이력 없이 고침, `revision` +1 → `B-03` | `revision` 불일치 `409`, 보증금 < 반환 누계면 `400` |
| 7 | `B-12` 내 계약 | `F3-FEAT-09` | `GET /api/leases`: 집 카드와 상관없이 내 계약 전체, 종료일 오름차순 → `B-03` | 집 카드가 삭제된 계약도 표시 |
| 8 | `B-05` 계약 갱신 (후속) | `F3-FEAT-06`, `F3-FEAT-07` | `POST /api/leases/{leaseId}/versions`: 새 이력 + 기존 알림 취소 + 새 알림 등록을 한 트랜잭션으로 | `revision` 불일치 `409` → 재조회 |

## 4. Scope & Features

| ID | 기능 | 핵심 동작 | 검증 상태 |
|---|---|---|---|
| `F3-FEAT-01` | 집 카드 계약 연결 | 집 카드별 계약 목록 조회 후 등록/상세 분기 | 연결 제안 · 미구현 |
| `F3-FEAT-02` | 계약 등록 | `lease` + `lease_version(version_no=1)` 한 트랜잭션, `201 · leaseId, leaseVersionId, versionNo, revision` | 기능서 명세 · 미구현 |
| `F3-FEAT-03` | 내 계약 상세 | 현재 조건 = 가장 큰 `version_no`, 이력·체크·반환·미반환액 함께 반환 | 연결 제안 · 미구현 |
| `F3-FEAT-04` | 입주 체크 | `checkType`(`MOVE_IN_REPORT`·`FIXED_DATE`) + `confirmedDate` 저장 | 연결 제안 · 미구현 |
| `F3-FEAT-05` | 계약 삭제 | `lease.deleted_at`(보완 컬럼) 논리 삭제 + `reminder` 대기 건 취소 | 연결 제안 · 미구현 |
| `F3-FEAT-06` | 계약 갱신 이력 | `revision` 확인 후 새 `lease_version` 추가, `201 · leaseVersionId, versionNo, revision` | 기능서 명세 · 3순위 |
| `F3-FEAT-07` | 만료 알림 | `reminder(due_at, status: 대기·발송·취소)`를 `lease_version_id`에 연결 | 기능서 ERD · 3순위 |
| `F3-FEAT-08` | 계약 조건 수정 (오타) | `revision` 확인 후 현재 `lease_version`을 그 자리에서 수정, `200` 상세 | 추가 API `DEC-49` |
| `F3-FEAT-09` | 내 계약 전체 | 내 집 카드 전체(삭제 포함)의 계약, 종료일 오름차순 | 추가 API `DEC-49` |

**Out-of-Scope / Non-Goals**: 계약서 원문 파일 보관·OCR, 전자계약, 등기부 자동 조회, 알림 외부 채널(문자·푸시) 연동 확정(`OQ-07`), 집 카드 제시 보증금의 자동 덮어쓰기.

## 5. API, ERD & Data Contract

- **사용 테이블**: `lease`, `lease_version`, `move_in_check`, `reminder` (+ Feature 1 `home_card` 참조, Feature 4 `refund` 합계 조회).
- **내부 REST API (8개)**: `GET /api/leases`(내 계약 전체), `PATCH /api/leases/{leaseId}`(오타 수정), `GET /api/homes/{homeCardId}/leases`, `POST /api/leases`, `GET /api/leases/{leaseId}`, `PUT /api/leases/{leaseId}/checks/{checkType}`, `DELETE /api/leases/{leaseId}`, `POST /api/leases/{leaseId}/versions`. 정본은 [API 명세](../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml) `Leases` 태그다(`DEC-42`~`DEC-49`). 인증·소유권·금액 단위 등 공통 규칙은 [Feature 3·4 통합 계약](../feat3-feat4-integration/contracts/api-and-data-contracts.md).
- 상세 계약: [`contracts/api-and-data-contracts.md`](./contracts/api-and-data-contracts.md), 테이블: [`contracts/lease-erd.md`](./contracts/lease-erd.md).

## 6. Requirements, Failure Defense & Waves

- **요구사항 (`REQ-19`~`REQ-24`) 및 실패 방어 (`FAIL-13`~`FAIL-15`)**: [`quality/task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md).
- **구현 Wave (`WAVE-8` 1순위, `WAVE-10` 후속)**: [`delivery/implementation-waves.md`](./delivery/implementation-waves.md).
- **결정 (`DEC-21`~`DEC-27`)**: [`reasoning/decision-log.md`](./reasoning/decision-log.md). 공통 결정 `DEC-37`~`DEC-49`는 [통합 결정 로그](../feat3-feat4-integration/reasoning/decision-log.md), 남은 열린 질문 `OQ-06`~`OQ-08`은 [README](./README.md#4-열린-질문).
