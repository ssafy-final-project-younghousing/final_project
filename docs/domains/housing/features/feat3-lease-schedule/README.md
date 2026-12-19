# Feature 3 · 실제 계약 등록과 일정 관리 (`feat3-lease-schedule`)

| 항목 | 내용 |
| :--- | :--- |
| **구분** | Domain Feature (`domains/housing`) |
| **패키지 경로** | `docs/domains/housing/features/feat3-lease-schedule/` |
| **문서 상태** | `draft` (2026-12-07 개발자 B 원본 설계안을 패키지 형식으로 정리 · 팀 합의 전 · 미구현) |
| **최종 갱신일** | `2026-12-08` |
| **근거** | [`2026-12-08_developer-b-source-review.md`](../feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md) |

기획서 기준: 관심 주택에서 계약 등록을 선택하면 주소가 자동 입력된다. 보증금·월세·시작일·만료일을 저장하고, 계약 갱신 시 이전 계약 정보도 확인할 수 있도록 관리한다. 전입신고·확정일자 등 입주 절차를 확인하고 완료로 표시한다. 계약 만료일이 변경되면 기존 미발송 알림을 취소하고 새 일정을 등록한다. 중복 요청이나 동시 수정에도 계약과 일정이 어긋나지 않도록 처리한다.

## 1. 핵심 진입점 (Primary Artifacts)

- **Feature 3 PRD**: [`prd.md`](./prd.md)
- **Feature 3 시각화 PRD**: [`prd.html`](./prd.html)
- **짝 기능 (보증금 반환 AI 상담)**: [`../feat4-deposit-refund-ai/README.md`](../feat4-deposit-refund-ai/README.md)
- **Feature 3·4 통합 (공통 규칙 · 화면 지도 · 10테이블 · 원본 자료)**: [`../feat3-feat4-integration/README.md`](../feat3-feat4-integration/README.md)
- **Feature 1·2에서 넘어오는 계약**: [`HousingContext v1.1.0`](../feat1-feat2-integration/contracts/feat3-handoff.md)

## 2. 하위 근거 문서 지도

| 순서 | 디렉터리 | 핵심 문서 | 상태 |
| :---: | :--- | :--- | :---: |
| 1 | [`reasoning/`](./reasoning/) | [`decision-log.md`](./reasoning/decision-log.md) (`DEC-21`~`DEC-27`) | `[x]` |
| 2 | [`evidence/`](./evidence/) | [`baseline-and-metrics.md`](./evidence/baseline-and-metrics.md). 원본 검토 기록과 원본 7건은 통합 패키지 [`evidence/`](../feat3-feat4-integration/evidence/baseline-and-metrics.md) | `[x]` |
| 3 | [`experience/`](./experience/) | [`screen-definition.md`](./experience/screen-definition.md) (`B-01`~`B-06`), [`user-workflow.md`](./experience/user-workflow.md) | `[x]` |
| 4 | [`contracts/`](./contracts/) | [`api-and-data-contracts.md`](./contracts/api-and-data-contracts.md) (API 6개), [`lease-erd.md`](./contracts/lease-erd.md) (테이블 4개) | `[x]` |
| 5 | [`quality/`](./quality/) | [`task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md) (`REQ-19`~`REQ-24`) | `[x]` |
| 6 | [`delivery/`](./delivery/) | [`implementation-waves.md`](./delivery/implementation-waves.md) (`WAVE-8`, `WAVE-10`) | `[x]` |
| 참고 | [`references/`](./references/) | [`context-and-links.md`](./references/context-and-links.md) | `[x]` |

체크표시는 설계 문서 작성 완료를 뜻한다. 원본은 개발자 B의 구현 전 설계안이다. 공통 규칙(`DEC-37`~`DEC-41`)은 확정했고 기능 결정(`DEC-21`~`DEC-27`)은 초안이며, 구현은 아직이다.

## 3. 범위와 우선순위

| ID | 기능 | 화면 | 우선순위 |
|---|---|---|---|
| `F3-FEAT-01` | 집 카드 계약 연결 | `B-01` | 1순위 · MVP |
| `F3-FEAT-02` | 계약 등록 (계약 + 첫 이력) | `B-02` | 1순위 · MVP |
| `F3-FEAT-03` | 내 계약 상세 | `B-03` | 1순위 · MVP |
| `F3-FEAT-04` | 입주 체크 (전입신고·확정일자) | `B-04` | 1순위 · MVP |
| `F3-FEAT-05` | 계약 삭제 (논리 삭제 + 알림 취소) | `B-06` | 1순위 · MVP |
| `F3-FEAT-06` | 계약 갱신 이력 | `B-05` | 3순위 · 후속 |
| `F3-FEAT-07` | 만료 알림 예약·취소·발송 | (화면 없음) | 3순위 · 후속 |
| `F3-FEAT-08` | 계약 조건 수정 (오타, `DEC-49`) | `B-11` | 1순위 · MVP |
| `F3-FEAT-09` | 내 계약 전체 (`DEC-49`) | `B-12` | 1순위 · MVP |

## 4. 열린 질문

원본이 Feature 1·2 정본보다 먼저 쓰여 생긴 차이 `OQ-01`~`OQ-05`는 2026-12-08 [통합 결정 로그](../feat3-feat4-integration/reasoning/decision-log.md)에서 확정했다.

| 해소된 질문 | 결정 |
|---|---|
| `OQ-01` 집 카드 키 | `DEC-37`: `home_id` (값은 `home_card.id`) |
| `OQ-02` API 경로 | `DEC-38` → 2026-12-11 `DEC-42`로 대체: `/api/leases`, `/api/homes/{homeCardId}/leases` |
| `OQ-03` 소유권 확인 | `DEC-41`: Feature 1·2 정본. `auth_user_id` → `home_card.user_id`, 타인 계약 `404` |
| `OQ-04` 금액 단위 | `DEC-40`: 원 단위 정수, 집 카드 만원 값은 ×10,000 |
| `OQ-05` 멱등 키 | `DEC-39` → 2026-12-11 `DEC-43`으로 대체: `Idempotency-Key` 헤더 |
| `OQ-08` 입주 체크 값 | 2026-12-11: `MOVE_IN_REPORT`(전입신고), `FIXED_DATE`(확정일자) |
| `OQ-07` 만료 알림 | 2026-12-17 `DEC-52`: 앱 안 알림만, 종료일 60·30·7일 전 오전 9시(한국 시각) |

남은 질문:

| ID | 질문 | 원본 | 관련 정본 |
|---|---|---|---|
| `OQ-06` | 계약 등록 진입 시 `HousingContext v1.1.0`을 받아 주소를 자동 입력할까? | `home_id`로만 진입 | [`feat3-handoff.md`](../feat1-feat2-integration/contracts/feat3-handoff.md) |

## 5. 다른 기능과의 접점

- **Feature 1 → 3**: 집 카드(`home_card`)에서 계약 등록으로 들어온다. 계약은 집 카드를 참조하고, 집 카드의 제시 보증금과 실제 계약 보증금은 다른 값으로 둔다(`DEC-25`).
- **Feature 3 → 4**: `B-03` 내 계약 상세가 상담의 출발점이다. Feature 4는 `leaseId`를 유지해 주소·보증금을 다시 묻지 않고, 입주 체크(`move_in_check`)는 상담 `facts`로 자동 반영된다. 상세 화면의 반환 누계·미반환액은 Feature 4의 `refund`에서 계산한다.
