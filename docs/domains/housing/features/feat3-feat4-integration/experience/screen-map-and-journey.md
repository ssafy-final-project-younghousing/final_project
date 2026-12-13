# Feature 3·4 화면 지도와 전체 여정 (`B-01` ~ `B-12`)

| 항목 | 내용 |
|---|---|
| 상태 | `review` |
| 버전 | `1.1.0` |
| 갱신일 | `2026-12-13` |
| 근거 | 원본 [`03-screen-definition.html`](../evidence/raw/2026-12-07_developer-b-originals/03-screen-definition.html), [`04-user-workflow.html`](../evidence/raw/2026-12-07_developer-b-originals/04-user-workflow.html) |

화면별 입력·API·규칙은 기능 패키지 화면 정의서가 원본이다: [Feature 3 (`B-01`~`B-06`, `B-11`, `B-12`)](../../feat3-lease-schedule/experience/screen-definition.md), [Feature 4 (`B-07`~`B-10`)](../../feat4-deposit-refund-ai/experience/screen-definition.md). 이 문서는 두 기능을 잇는 지도와 MVP 전체 시나리오를 다룬다.

## 화면 지도

두 기능은 `B-03` 내 계약 상세에서 이어진다. 선택한 `leaseId`를 유지하므로 상담할 때 주소와 보증금을 다시 입력하지 않는다.

```text
[F1] 집 카드 ─► B-01 집 카드 ─(계약 없음)─► B-02 계약 등록 ─► B-03 내 계약 상세
                        └──(계약 있음)────────────────────────────►    │
[메뉴] 내 계약 탭 ─► B-12 내 계약 ─(계약 선택)─────────────────────►    │
                                                                      ├─► B-04 입주 체크 ─► B-03
                                                                      ├─► B-11 계약 조건 수정 ─► B-03
              [Feature 3]                                             ├─► B-05 계약 갱신 ─► B-03   (3순위)
                                                                      ├─► B-06 계약 삭제 ─► B-01
  ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ┤
              [Feature 4]                                             ├─► B-07 반환금 기록 ─► B-03 또는 B-08
                                                                      └─► B-08 상담 시작 ─(정보 부족)─► B-09 추가 질문 ─┐
                                                                                 └─(완료)──────────────► B-10 상담 결과 ◄┘
                                                                                                            └─► B-03
```

| 화면 | 기능 | API | 우선순위 |
|---|---|---|---|
| `B-01` 집 카드 | Feature 3 | `GET /api/homes/{homeCardId}/leases` | 1순위 |
| `B-02` 계약 등록 | Feature 3 | `POST /api/leases` | 1순위 |
| `B-03` 내 계약 상세 | Feature 3 (+ Feature 4 미반환액) | `GET /api/leases/{leaseId}` | 1순위 |
| `B-04` 입주 체크 | Feature 3 | `PUT /api/leases/{leaseId}/checks/{checkType}` | 1순위 |
| `B-05` 계약 갱신 | Feature 3 | `POST /api/leases/{leaseId}/versions` | 3순위 |
| `B-06` 계약 삭제 | Feature 3 | `DELETE /api/leases/{leaseId}` | 1순위 |
| `B-07` 반환금 기록 | Feature 4 | `POST /api/leases/{leaseId}/refunds` | 2순위 |
| `B-08` 상담 시작 | Feature 4 | `POST /api/leases/{leaseId}/consultations` | 2순위 |
| `B-09` 추가 질문 | Feature 4 | `POST /api/consultations/{caseId}/answers` | 2순위 |
| `B-10` 상담 결과 | Feature 4 | `GET /api/consultations/{caseId}` | 2순위 |
| `B-11` 계약 조건 수정 | Feature 3 | `PATCH /api/leases/{leaseId}` | 1순위 |
| `B-12` 내 계약 | Feature 3 | `GET /api/leases` | 1순위 |

## MVP 전체 시나리오

계약 한 건을 등록한 사용자가 부분 반환을 기록하고 근거 있는 상담 결과를 확인한다. 이 시나리오 전체가 MVP 완료 기준이다 (`REQ-30`).

| # | 화면 | 사용자 행동 · 결과 | API | 기능 |
|---|---|---|---|---|
| 1 | `B-01` | Feature 1에서 저장한 집을 고름. 계약 없음 | `GET /api/homes/{homeCardId}/leases` → `200` | F3 |
| 2 | `B-02` | 보증금 48,000,000 · 월세 0 · 2025-01-01 ~ 2026-12-31 등록 | `POST /api/leases` → `201` | F3 |
| 3 | `B-04` | 전입신고·확정일자 2025-01-02 확인 | `PUT /api/leases/{leaseId}/checks/{checkType}` → `200` | F3 |
| 4 | `B-07` | 2026-12-20 40,000,000원 입금 기록 | `POST /api/leases/{leaseId}/refunds` → `201` · `remaining` 8,000,000 | F4 |
| 5 | `B-03` | 다시 열어도 보증금·기간·확인 날짜 유지, 미반환액 8,000,000원 표시 | `GET /api/leases/{leaseId}` → `200` | F3 + F4 |
| 6 | `B-08` | 퇴거일 2026-12-31 입력, 등기 권리·보증 가입 "모름" | `POST /api/leases/{leaseId}/consultations` → `201` · `questions` | F4 |
| 7 | `B-09` | 선순위 근저당 설정일 → "모름" | `POST /api/consultations/{caseId}/answers` → `200` · `result` | F4 |
| 8 | `B-10` | 추가 확인 필요 · 미반환 8,000,000원 · 다음 행동: 등기사항증명서 확인 | `GET /api/consultations/{caseId}` → `200` | F4 |

원본 워크플로우의 대표 시나리오(6단계)에 계약 상세 재조회(5)와 집 카드 진입(1)을 더했다. 금액은 `DEC-40`에 따라 원 단위로 적었다.

## 트랜잭션과 동시 요청 (두 기능 합본)

| 상황 | 처리 방식 | 결정 |
|---|---|---|
| 계약 등록 | 계약 + 첫 계약 이력을 함께 저장 | `DEC-21` |
| 계약 갱신 | 새 이력 저장 · 기존 알림 취소 · 새 알림 등록을 한 트랜잭션으로 | `DEC-26` |
| 동시 수정 | 조건 수정(`B-11`)·갱신(`B-05`)은 계약 `revision`을 확인해 먼저 반영된 수정이 있으면 `409` | `DEC-22` |
| 반환금 중복 | `Idempotency-Key` 헤더 값을 `(lease_id, request_key)` 고유로 저장. 같은 요청은 한 번만 기록 | `DEC-29`, `DEC-43` |
| 계약 삭제 | 논리 삭제 + 대기 중인 알림 취소 | `DEC-23` |
| AI 상담 | 입력을 확정하고 트랜잭션을 끝낸 뒤 외부 API·AI 호출 | `DEC-30` |
| 결과 저장 | AI 답변과 인용 근거를 한 트랜잭션으로 저장 | `DEC-30` |
