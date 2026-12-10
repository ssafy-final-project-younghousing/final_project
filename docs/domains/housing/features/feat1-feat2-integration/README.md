# Feature 1·2 통합 PRD · 주거비 분석·주거지원 AI 비서 (`feat1-feat2-integration`)

| 항목 | 내용 |
| :--- | :--- |
| **구분** | Domain Feature (`domains/housing`) |
| **패키지 경로** | `docs/domains/housing/features/feat1-feat2-integration/` |
| **문서 상태** | `In Review` (2026-12-08 10개 API 감사·17테이블 ERD·엔지니어링 기둥 반영 완료) |
| **최종 갱신일** | `2026-12-08` |

## 1. 핵심 진입점 (Primary Artifacts)

- **정본 통합 PRD**: [`prd.md`](./prd.md)
- **시각화 PRD (17테이블 ERD · 사전 진입 2화면 + 핵심 8화면 + 등록 드로어 · 14기능)**: [`prd.html`](./prd.html)
- **전사 백엔드 아키텍처·보안·운영 정본**:
  - [`system-architecture.md`](../../../../architecture/system-architecture.md)
  - [`security-reliability-testing.md`](../../../../engineering/security-reliability-testing.md)
  - [`observability-and-deployment.md`](../../../../infrastructure/observability-and-deployment.md)

## 2. 7대 근거 폴더 정본 지도

| 순서 | 디렉터리 | 담기는 정보 | 핵심 문서 | 상태 |
| :---: | :--- | :--- | :--- | :---: |
| 1 | [`reasoning/`](./reasoning/) | **Why · 배경과 결정**: `DEC-01`~`DEC-20` 결정 로그 | [`decision-log.md`](./reasoning/decision-log.md) | `[x]` |
| 2 | [`evidence/`](./evidence/) | **Data · 객관적 근거**: 2026-12-08 10개 외부 API 전수 감사·무결성/브라우저·백엔드 감사 | [`2026-12-08_external-api-full-audit.md`](./evidence/2026-12-08_external-api-full-audit.md), [`2026-12-08_integrity-and-browser-validation.md`](./evidence/2026-12-08_integrity-and-browser-validation.md), [`2026-12-08_backend-prd-review.md`](./evidence/2026-12-08_backend-prd-review.md) | `[x]` |
| 3 | [`experience/`](./experience/) | **UX & Flow · 경험 설계**: 사전 진입 2화면(`S-00A`·`S-00B`) + 핵심 8화면(`S-01`~`S-08`) + P2 선택 상담 패널(`S-09`), 14기능 42장면, 워크플로우, 시각화 | [`screen-definition.md`](./experience/screen-definition.md), [`scenarios-and-wireframes.md`](./experience/scenarios-and-wireframes.md), [`visual-plan.md`](./experience/visual-plan.md) | `[x]` |
| 4 | [`contracts/`](./contracts/) | **Interface · 기술 계약**: 17테이블 MySQL 8.4 DDL, 24+4 API 계약, F3 전달 | [`mvp-erd.md`](./contracts/mvp-erd.md), [`api-and-data-contracts.md`](./contracts/api-and-data-contracts.md) | `[x]` |
| 5 | [`quality/`](./quality/) | **Task Success · 품질 게이트**: `REQ-01`~`18`, `FAIL-01`~`12` | [`task-success-and-test-plan.md`](./quality/task-success-and-test-plan.md) | `[x]` |
| 6 | [`delivery/`](./delivery/) | **Execution · 실행과 배포**: `WAVE-1`~`7` 구현 계획 | [`implementation-waves.md`](./delivery/implementation-waves.md) | `[x]` |
| 참고 | [`references/`](./references/) | **Context · 참고 자료**: 기획서·공식 포털·아키텍처 링크 | [`context-and-links.md`](./references/context-and-links.md) | `[x]` |

## 재현과 검증

- 외부 API 감사·HTML 시각화·문서 무결성 검증은 완료된 evidence와 HTML 결과물을 기준으로 확인한다.
- 모든 체크표시는 **설계 문서 작성 완료**를 뜻하며 애플리케이션 구현·운영 DB 마이그레이션은 `WAVE-1`~`7`에서 수행한다. API 10종의 설계용 표본 검증과 남은 단위·커버리지 확인은 [전수 감사 문서](./evidence/2026-12-08_external-api-full-audit.md)에서 관리한다.
