# docs

> ### ▶ [문서 포털 열기 (resources/index.html)](resources/index.html)
> 기능별 문서 전체와 설계 리포트를 보관합니다. 완성된 HTML은 브라우저에서 직접 엽니다.

청년 주거 안심 AI 비서 프로젝트 문서 정본입니다. 문서 규칙은 [CONVENTIONS.md](CONVENTIONS.md)를 따릅니다.

## 핵심 진입점

### 발표·전체 이해용 기준 문서

발표하거나 서비스 전체 흐름을 확인할 때는 [청년주거안심AI비서 통합 PRD HTML](청년주거안심AI비서PRD.html)을 기준으로 봅니다. 상단 탭에서 다음 내용을 순서대로 확인할 수 있습니다.

1. **Feature 1·2**: 집 탐색, 시세·월 지출, 정책·공고 추천
2. **Feature 3·4**: 계약 등록·일정 관리, 보증금 반환·AI 상담
3. **전체 ERD**: Feature 1~4의 테이블과 관계
4. **통합 흐름**: 집 탐색부터 계약·상담까지의 사용자 여정
5. **handoff 계약**: Feature 1·2의 `home_card`에서 Feature 3의 `lease`로 이어지는 데이터 전달

문서의 용어는 다음처럼 구분합니다.

| 문서 | 설명 |
|---|---|
| 화면 정의서 | 화면별 목적, 입력값, 버튼, 상태, API와 화면 전환을 정의합니다. |
| 사용자 워크플로우 | 사용자가 어떤 순서와 조건으로 화면을 이동하는지 설명합니다. |
| ERD | 기능에서 생성되는 데이터를 테이블로 저장하고 Feature 간 관계를 연결합니다. |

발표 대본은 [Feature 1~4 통합 발표 대본](feature1-4-presentation-script.md)에 정리되어 있습니다.

### 통합 PRD 및 상세 산출물

1. **통합 PRD HTML (발표 기준)**: [청년주거안심AI비서PRD.html](청년주거안심AI비서PRD.html)
2. **Feature 1·2 상세 PRD**: [Feature 1·2 통합 PRD](domains/housing/features/feat1-feat2-integration/prd.md) · [통합 HTML 보고서](domains/housing/features/feat1-feat2-integration/prd.html)
3. **Feature 3·4 상세 PRD**: [Feature 3·4 통합 PRD](domains/housing/features/feat3-feat4-integration/prd.md) · [통합 HTML 보고서](domains/housing/features/feat3-feat4-integration/prd.html)
4. **개별 기능 패키지**: [Feature 1 · 주거비·건물·AI](domains/housing/features/feat1-market-expense/README.md) · [Feature 2 · 주거지원·모집공고·RAG](domains/housing/features/feat2-housing-support/README.md) · [Feature 3 · 계약 등록·일정 관리](domains/housing/features/feat3-lease-schedule/README.md) · [Feature 4 · 보증금 반환 AI 상담](domains/housing/features/feat4-deposit-refund-ai/README.md)
5. **공통 아키텍처·보안·운영 기둥**:
   - [시스템 아키텍처 (모듈러 모놀리스 · Outbox RAG · CAS)](architecture/system-architecture.md)
   - [보안 · 신뢰성 · 10대 장애 시나리오 · 테스트 전략](engineering/security-reliability-testing.md)
   - [관측성 · 배포 · Flyway `V1`~`V6` · 운영 런북](infrastructure/observability-and-deployment.md)

## 화면·워크플로우·ERD로 보기

통합 PRD HTML을 먼저 열고 Feature 1·2, Feature 3·4, 전체 ERD, 통합 흐름 탭을 순서대로 확인합니다. Feature 3·4의 원본 상세 산출물은 아래 링크에서 직접 열 수 있습니다.

| 산출물 | 위치 |
|---|---|
| 통합 PRD | [청년주거안심AI비서PRD.html](청년주거안심AI비서PRD.html) |
| Feature 3·4 화면 정의서 | [01_화면정의서.html](domains/housing/features/feat3-feat4-integration/feat3-feat4/01_화면정의서.html) |
| Feature 3·4 사용자 워크플로우 | [02_사용자_워크플로우.html](domains/housing/features/feat3-feat4-integration/feat3-feat4/02_사용자_워크플로우.html) |
| Feature 3·4 MySQL ERD | [03_MySQL_ERD.html](domains/housing/features/feat3-feat4-integration/feat3-feat4/03_MySQL_ERD.html) |

## 바로가기

| 보고 싶은 것 | 위치 |
|---|---|
| **Feature 1·2 통합 최종 보고서** | [통합 PRD HTML](domains/housing/features/feat1-feat2-integration/prd.html) |
| **17테이블 MySQL 8.4 DDL 정본** | [mvp-erd.md](domains/housing/features/feat1-feat2-integration/contracts/mvp-erd.md) |
| **24+4 API 계약 정본** | [api-and-data-contracts.md](domains/housing/features/feat1-feat2-integration/contracts/api-and-data-contracts.md) |
| **10개 외부 API 전수 감사 (2026-12-08)** | [2026-12-08_external-api-full-audit.md](domains/housing/features/feat1-feat2-integration/evidence/2026-12-08_external-api-full-audit.md) |
| **백엔드 설계 감사 리포트 (`backend-prd-reviewer`)** | [2026-12-08_backend-prd-review.md](domains/housing/features/feat1-feat2-integration/evidence/2026-12-08_backend-prd-review.md) |
| **8화면 정의서 (`S-01`~`S-08`)** | [screen-definition.md](domains/housing/features/feat1-feat2-integration/experience/screen-definition.md) |
| **Feature 3 전달 계약 (`HousingContext v1.1.0`)** | [feat3-handoff.md](domains/housing/features/feat1-feat2-integration/contracts/feat3-handoff.md) |
| **Feature 3·4 원본 설계 자료 검토 (개발자 B, 2026-12-07 원본 7건)** | [2026-12-08_developer-b-source-review.md](domains/housing/features/feat3-feat4-integration/evidence/2026-12-08_developer-b-source-review.md) |
| **Feature 3·4 화면 (`B-01`~`B-10`)** | [화면 지도·MVP 전체 시나리오](domains/housing/features/feat3-feat4-integration/experience/screen-map-and-journey.md) · [Feature 3 화면](domains/housing/features/feat3-lease-schedule/experience/screen-definition.md) · [Feature 4 화면](domains/housing/features/feat4-deposit-refund-ai/experience/screen-definition.md) |
| **Feature 3·4 ERD (10테이블, 논리)** | [erd-overview.md](domains/housing/features/feat3-feat4-integration/contracts/erd-overview.md) · [lease-erd.md](domains/housing/features/feat3-lease-schedule/contracts/lease-erd.md) · [consultation-erd.md](domains/housing/features/feat4-deposit-refund-ai/contracts/consultation-erd.md) |
| **Feature 3·4 공통 규칙 (`DEC-37`~`DEC-41`: 경로·키·멱등·단위·소유권)** | [api-and-data-contracts.md](domains/housing/features/feat3-feat4-integration/contracts/api-and-data-contracts.md) · [decision-log.md](domains/housing/features/feat3-feat4-integration/reasoning/decision-log.md) |
| **Feature 1~4 발표 대본** | [feature1-4-presentation-script.md](feature1-4-presentation-script.md) |

## 현재 잔여 구현 게이트

- 공공 API 10종 21개 표본의 HTTP 200·업무 정상 확인, 마이홈 금액 단위·법정동 커버리지·Kakao JS SDK 도메인 등록 등 설계 단계 품질 확인 (`G-1`~`G-4`)
- Spring Boot / MyBatis / Flyway / Vue 3 SPA / Python FastAPI 구현 (`WAVE-1`~`WAVE-7`)
