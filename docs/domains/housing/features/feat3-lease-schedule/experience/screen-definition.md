# Feature 3 화면 정의서 (`B-01` ~ `B-06`)

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`03-screen-definition.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/03-screen-definition.html), [원본 검토 기록](../../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md) |

화면 번호는 개발자 B 원본의 `B-xx`를 그대로 쓴다. `B-07`~`B-10`은 [Feature 4 화면 정의서](../../feat4-deposit-refund-ai/experience/screen-definition.md)에 있다. 예시 값은 보증금 4,800만 원 계약이다. 금액은 원 단위 정수, 날짜는 `YYYY-MM-DD`.

## 화면 지도

| 화면 | API | API 근거 | 우선순위 |
|---|---|---|---|
| `B-01` 집 카드 | `GET /api/homes/{homeCardId}/leases` | 연결 제안 | 1순위 · MVP |
| `B-02` 계약 등록 | `POST /api/leases` | 기능서 명세 | 1순위 · MVP |
| `B-03` 내 계약 상세 | `GET /api/leases/{leaseId}` | 연결 제안 | 1순위 · MVP |
| `B-04` 입주 체크 | `PUT /api/leases/{leaseId}/checks/{checkType}` | 연결 제안 | 1순위 · MVP |
| `B-05` 계약 갱신 | `POST /api/leases/{leaseId}/versions` | 기능서 명세 | 3순위 · 후속 |
| `B-06` 계약 삭제 | `DELETE /api/leases/{leaseId}` | 연결 제안 | 1순위 · MVP |

"기능서 명세"는 초기기능서의 API, "연결 제안"은 화면을 잇기 위해 원본이 추가로 제안한 API다. 경로는 `/api` 접두사를 쓴다(`DEC-42`). 요청·응답 정본은 [API 명세](../../../../../../be/src/main/resources/static/openapi/feat3-feat4.yaml)다. 모든 API가 인증 필수이고 타인 계약은 `404`다(`DEC-41`).

## 화면별 정의

### `B-01` 집 카드 · 1순위

| 구분 | 내용 |
|---|---|
| 목적 | Feature 1에서 저장한 집을 고르고, 계약이 있으면 상세로, 없으면 등록으로 간다. |
| 표시 | 집(예: 대전 서구 ○○빌라), 제시 보증금(A) 5,000만 원, 계약 상태(등록 전/등록됨) |
| API | `GET /api/homes/{homeCardId}/leases` → `200` 계약 목록 |
| 규칙 | 제시 보증금(A)과 실제 계약 보증금은 다른 값으로 둔다 (`DEC-25`). |
| 이동 | 계약 없음 → `B-02`, 계약 있음 → `B-03` |

### `B-02` 계약 등록 · 1순위

| 구분 | 내용 |
|---|---|
| 목적 | 보증금·월세·기간을 입력해 계약과 첫 계약 이력을 만든다. |
| 입력 | `homeCardId`, `deposit` 원 (예: 48,000,000), `monthlyRent` 원 (예: 0), `startDate`, `endDate` (예: 2025-01-01 ~ 2026-12-31) |
| API | `POST /api/leases` → `201 · leaseId, leaseVersionId, versionNo, revision` |
| 규칙 | 계약과 첫 이력(`version_no=1`)을 한 트랜잭션으로 저장 (`DEC-21`). 종료일이 시작일과 같거나 빠르면 `400`. |
| 이동 | 저장 → `B-03` |

### `B-03` 내 계약 상세 · 1순위

| 구분 | 내용 |
|---|---|
| 목적 | 모든 작업의 출발점. 선택한 `leaseId`를 유지해 상담 때 주소·보증금을 다시 입력하지 않는다. |
| 표시 | 보증금 4,800만 원, 반환 누계 4,000만 원, 미반환액 800만 원, 전입·확정일자 확인 완료 |
| API | `GET /api/leases/{leaseId}` → `200` 현재 조건, 갱신 이력, 입주 체크, 반환 내역, 미반환액, `revision` |
| 규칙 | 미반환액은 서버 계산값을 그대로 표시한다 (Feature 4 `DEC-28`). 저장 후 다시 열어도 보증금·기간·확인 날짜가 유지되어야 한다 (MVP 완료 기준). |
| 이동 | 입주 체크 → `B-04`, 갱신 → `B-05`, 삭제 → `B-06`, 반환금 → `B-07`, 상담 → `B-08` |

### `B-04` 입주 체크 · 1순위

| 구분 | 내용 |
|---|---|
| 목적 | 전입신고·확정일자 등 입주 절차를 확인한 날짜로 기록한다. |
| 입력 | 경로의 `checkType` (`MOVE_IN_REPORT` 전입신고, `FIXED_DATE` 확정일자), 본문 `confirmedDate` (예: 2025-01-02) |
| API | `PUT /api/leases/{leaseId}/checks/{checkType}` → `200` 저장된 체크 항목 |
| 규칙 | 항목 하나가 한 행. 상담 시작 때 `facts`로 자동 반영 (`DEC-24`). |
| 이동 | 저장 → `B-03` |

### `B-05` 계약 갱신 · 3순위

| 구분 | 내용 |
|---|---|
| 목적 | 새 계약 조건을 입력하고 갱신 이력을 확인한다. |
| 입력 | `revision` (숨김), `deposit` 원 (예: 50,000,000), `monthlyRent` 원, `startDate`, `endDate` (예: 2027-01-01 ~ 2028-12-31) |
| 표시 | 이력 `v1 → v2` |
| API | `POST /api/leases/{leaseId}/versions` → `201 · leaseVersionId, versionNo, revision` |
| 규칙 | 새 이력 저장 · 기존 알림 취소 · 새 알림 등록을 한 트랜잭션으로 (`DEC-26`). `revision`이 다르면 `409` → 최신 내용 재조회 (`DEC-22`). |
| 이동 | 갱신 이력 확인 → `B-03` |

### `B-06` 계약 삭제 · 1순위

| 구분 | 내용 |
|---|---|
| 목적 | 삭제할 계약을 확인한 뒤 목록에서 숨긴다. |
| 표시 | 집, 기간 (예: 2025-01-01 ~ 2026-12-31), "이 계약을 삭제할까요?" 삭제/취소 |
| API | `DELETE /api/leases/{leaseId}` → `204` 본문 없음 |
| 규칙 | 논리 삭제 + 대기 중인 알림 취소를 함께 처리 (`DEC-23`). |
| 이동 | 삭제 → `B-01` |
