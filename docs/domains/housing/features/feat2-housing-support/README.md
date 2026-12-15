# Feature 2 · 내 조건에 맞는 주거 지원 · 모집공고 AI (`feat2-housing-support`)

| 항목 | 내용 |
| :--- | :--- |
| **구분** | Domain Feature (`domains/housing`) |
| **패키지 경로** | `docs/domains/housing/features/feat2-housing-support/` |
| **문서 상태** | `In Review` (2026-12-08 복지로 2종 실응답 + 마이홈 Swagger + Outbox/RAG/CAS 반영) |
| **최종 갱신일** | `2026-12-14` |

## 2026-12-14 확장 설계

- [임시 조건 변경·정책 전후 비교](../feat1-feat2-integration/specs/2026-12-14_v1.0_simulation-comparison.md) — 신규 REST 3개와 웹·모바일 UX. 설계 상태 `review`, 구현·실호출 미검증. 기존 24+4 API와 PRD HTML은 확장 이전 기준입니다.

- [확장 사용자 흐름·피그마 화면](../feat1-feat2-integration/experience/2026-12-14_v1.0_simulation-comparison-flow.md)

## 1. 핵심 진입점 (Primary Artifacts)

- **Feature 2 정본 PRD**: [`prd.md`](./prd.md)
- **Feature 2 시각화 PRD**: [`prd.html`](./prd.html)
- **통합 정본 (17테이블 DDL · 24+4 API · 8화면)**: [`../feat1-feat2-integration/prd.md`](../feat1-feat2-integration/prd.md), [`../feat1-feat2-integration/prd.html`](../feat1-feat2-integration/prd.html)

## 2. 하위 근거 문서 지도

| 순서 | 디렉터리 | 핵심 문서 | 상태 |
| :---: | :--- | :--- | :---: |
| 1 | [`reasoning/`](./reasoning/) | [`decision-log.md`](./reasoning/decision-log.md) | `[x]` |
| 2 | [`evidence/`](./evidence/) | [`baseline-and-metrics.md`](./evidence/baseline-and-metrics.md) | `[x]` |
| 3 | [`experience/`](./experience/) | [`scenarios-and-wireframes.md`](./experience/scenarios-and-wireframes.md) | `[x]` |
| 4 | [`contracts/`](./contracts/) | [`api-and-data-contracts.md`](./contracts/api-and-data-contracts.md) | `[x]` |
| 5 | [`quality/`](./quality/) | [`task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md) | `[x]` |
| 6 | [`delivery/`](./delivery/) | [`implementation-waves.md`](./delivery/implementation-waves.md) | `[x]` |
| 참고 | [`references/`](./references/) | [`context-and-links.md`](./references/context-and-links.md) | `[x]` |

## 컨트롤러·Swagger 검토판 (2026-12-15)

[27개 API·실행 방법·화면 매핑](../feat1-feat2-integration/specs/2026-12-15_v1.1_controller-openapi-contract.md) — 설계 전용이며 업무 기능은 후속 이슈에서 구현합니다.
