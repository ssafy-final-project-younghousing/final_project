# Feature 4 사용자 워크플로우 · 보증금 미반환 상담

| 항목 | 내용 |
|---|---|
| 상태 | `draft` |
| 버전 | `0.1.0` |
| 갱신일 | `2026-12-08` |
| 근거 | 원본 [`04-user-workflow.html`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/04-user-workflow.html), [`01-initial-feature-spec.pdf`](../../feat3-feat4-integration/evidence/raw/2026-12-07_developer-b-originals/01-initial-feature-spec.pdf) 1~2장 |

Feature 3·4는 `B-03` 내 계약 상세에서 연결된다. 선택한 계약 ID를 유지하므로 상담할 때 주소와 보증금을 다시 입력하지 않는다. 계약 관리 흐름은 [Feature 3 워크플로우](../../feat3-lease-schedule/experience/user-workflow.md)에 있다.

## 기본 흐름

```text
내 계약 상세(B-03) → 반환금 기록(B-07) → 미반환액 확인 → 상담 시작(B-08) → 추가 사실 입력(B-09)
  → 법령·판례 기반 판단 → 회수 절차와 근거 확인(B-10)
```

## AI 상담 에이전트 처리 순서

금액은 Spring이 계산하고, AI는 판단과 설명만 맡는다.

| 순서 | 단계 | 담당 |
|---|---|---|
| 1 | 계약·반환 내역 조회 | Spring Boot |
| 2 | 미반환액 계산 | Spring Boot |
| 3 | 부족한 정보 질문 | AI 에이전트 |
| 4 | 법령 + 판례 RAG 검색 | 법령 RAG · 판례 RAG |
| 5 | 사실관계 비교 | 파인튜닝 모델 |
| 6 | 청구 가능성·근거·회수 절차 작성 | 파인튜닝 모델 |
| 7 | 근거와 함께 표시 | 출처 확인 → 화면 |

구성 요소별 역할은 [`ai-rag-and-tuning.md`](../contracts/ai-rag-and-tuning.md).

## 판단 결과 3종 (`DEC-31`)

| 결과 | 의미 |
|---|---|
| 청구 가능 | 확인된 사실과 근거로 청구가 가능하다고 판단 |
| 청구가 어려움 | 확인된 사실과 근거로 볼 때 청구에 장애가 있음 |
| 추가 확인 필요 | 결론에 필요한 사실이나 근거가 부족함 |

## 대표 시나리오 (MVP 경로)

계약 한 건을 등록한 사용자가 부분 반환을 기록하고 근거 있는 상담 결과를 확인한다. `B-02`·`B-04`는 Feature 3 구간이다. 집 카드 진입과 상세 재조회까지 넣은 8단계 전체 시나리오는 [통합 화면 지도](../../feat3-feat4-integration/experience/screen-map-and-journey.md#mvp-전체-시나리오)가 원본이다.

| 화면 | 사용자 행동 · 결과 | API |
|---|---|---|
| `B-02` | 보증금 4,800만 · 월세 0 · 2025-01-01 ~ 2026-12-31 등록 | `POST /api/leases` → `201` |
| `B-04` | 전입신고·확정일자 2025-01-02 확인 | `PUT /api/leases/{leaseId}/checks/{checkType}` → `200` |
| `B-07` | 2026-12-20 4,000만 원 입금 기록 | `POST /api/leases/{leaseId}/refunds` → `201` · `remaining` 8,000,000 |
| `B-08` | 퇴거일 입력, 등기 권리·보증 가입 "모름" | `POST /api/leases/{leaseId}/consultations` → `201` · `questions` |
| `B-09` | 선순위 근저당 설정일 → "모름" | `POST /api/consultations/{caseId}/answers` → `200` · `result` |
| `B-10` | 추가 확인 필요 · 미반환 800만 원 · 다음 행동: 등기사항증명서 확인 | `GET /api/consultations/{caseId}` → `200` |

## 트랜잭션과 동시 요청

| 상황 | 처리 방식 | 결정 |
|---|---|---|
| 반환금 중복 | `Idempotency-Key` 헤더 값을 `(lease_id, request_key)` 고유로 저장. 같은 요청은 한 번만 기록 | `DEC-29`, `DEC-43` |
| AI 상담 | 입력을 확정하고 트랜잭션을 끝낸 뒤 외부 API·AI 호출 | `DEC-30` |
| 결과 저장 | AI 답변과 인용 근거를 한 트랜잭션으로 저장 | `DEC-30` |
