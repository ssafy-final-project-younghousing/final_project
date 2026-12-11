# Feature 3 사용자 워크플로우 · 계약 관리

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`04-user-workflow.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/04-user-workflow.html), [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf) 2장 |

Feature 3·4는 SPA의 `B-03` 내 계약 상세에서 연결된다. 선택한 계약 ID를 유지하므로 상담할 때 주소와 보증금을 다시 입력하지 않는다. Feature 4 흐름은 [Feature 4 워크플로우](../../feat4-deposit-refund-ai/experience/user-workflow.md)에 있다.

## 기본 흐름

```text
집 카드(B-01) → 계약 등록(B-02: 보증금·월세·기간) → 내 계약 상세(B-03) → 입주 체크(B-04: 전입신고·확정일자)
```

계약 상세에서 다음으로 이동한다.

| 분기 | 흐름 | 끝나는 곳 |
|---|---|---|
| 계약 갱신 (후속) | 새 계약 조건 입력 → 갱신 이력 확인 | `B-03` |
| 계약 삭제 | 삭제할 계약 확인 → 삭제 | `B-01` 계약 목록 |
| 반환금 기록 (Feature 4) | 입금일·금액 입력 → 미반환액 확인 | `B-03` 또는 `B-08` |
| 미반환 상담 (Feature 4) | 상담 시작 → 추가 질문 → AI 상담 결과 | `B-10` |

## 대표 시나리오 (Feature 3 구간)

| 화면 | 사용자 행동 · 결과 | API |
|---|---|---|
| `B-01` | 저장한 집을 고름. 계약 없음 → 등록으로 | `GET /api/homes/{homeCardId}/leases` → `200` (빈 목록) |
| `B-02` | 보증금 4,800만 · 월세 0 · 2025-01-01 ~ 2026-12-31 등록 | `POST /api/leases` → `201` |
| `B-04` | 전입신고·확정일자 2025-01-02 확인 | `PUT /api/leases/{leaseId}/checks/{checkType}` → `200` |
| `B-03` | 다시 열어도 보증금·기간·확인 날짜 유지 | `GET /api/leases/{leaseId}` → `200` |

이어지는 반환·상담 구간은 Feature 4 워크플로우의 대표 시나리오를 따른다.

## 트랜잭션과 동시 요청

| 상황 | 처리 방식 | 결정 |
|---|---|---|
| 계약 등록 | 계약 + 첫 계약 이력을 함께 저장 | `DEC-21` |
| 계약 갱신 | 새 이력 저장 · 기존 알림 취소 · 새 알림 등록을 한 트랜잭션으로 | `DEC-26` |
| 동시 수정 | 계약 `revision`을 확인해 먼저 반영된 수정이 있으면 `409` | `DEC-22` |
| 계약 삭제 | 논리 삭제 + 대기 중인 알림 취소 | `DEC-23` |
