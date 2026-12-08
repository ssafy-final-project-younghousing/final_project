# docs

> ### ▶ [문서 포털 열기 (resources/index.html)](resources/index.html)
> 기능별 문서 전체와 설계 리포트를 웹 화면으로 봅니다. **Git 웹 화면에서 이 링크는 소스로 보입니다.** 저장소 루트에서 `./docs/_scripts/view.sh`를 실행하면 같은 포털이 브라우저에 열립니다.

청년 주거 안심 AI 비서 프로젝트 문서 정본입니다. 문서 규칙은 [CONVENTIONS.md](CONVENTIONS.md)를 따릅니다.

## 핵심 진입점

1. **통합 PRD & 인터랙티브 시각화**: [Feature 1·2 통합 PRD](domains/housing/features/feat1-feat2-integration/prd.md) · [통합 HTML 보고서 (17테이블 ERD · 8화면 · 14기능)](domains/housing/features/feat1-feat2-integration/prd.html) · [Feature 3·4 통합 PRD](domains/housing/features/feat3-feat4-integration/prd.md) · [Feature 3·4 HTML (10테이블 · 10화면 · API 10개)](domains/housing/features/feat3-feat4-integration/prd.html)
2. **개별 기능 패키지**: [Feature 1 · 주거비·건물·AI](domains/housing/features/feat1-market-expense/README.md) · [Feature 2 · 주거지원·모집공고·RAG](domains/housing/features/feat2-housing-support/README.md) · [Feature 3 · 계약 등록·일정 관리](domains/housing/features/feat3-lease-schedule/README.md) (`draft`) · [Feature 4 · 보증금 반환 AI 상담](domains/housing/features/feat4-deposit-refund-ai/README.md) (`draft`)
3. **공통 아키텍처·보안·운영 기둥**:
   - [시스템 아키텍처 (모듈러 모놀리스 · Outbox RAG · CAS)](architecture/system-architecture.md)
   - [보안 · 신뢰성 · 10대 장애 시나리오 · 테스트 전략](engineering/security-reliability-testing.md)
   - [관측성 · 배포 · Flyway `V1`~`V6` · 운영 런북](infrastructure/observability-and-deployment.md)

## 화면으로 보기

```bash
./docs/_scripts/view.sh            # 문서 포털 (docs/resources/index.html) 열기
./docs/_scripts/view.sh latest     # 통합 보고서 바로 열기
```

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

## 점검 및 재생성 명령

```bash
python3 docs/_scripts/verify_housing_api_fields.py --month 202610 --output docs/domains/housing/features/feat1-feat2-integration/evidence/2026-12-08_external-api-full-audit.json
python3 docs/_scripts/render_housing_prd.py
python3 docs/_scripts/build_index.py
python3 docs/_skills/docs-organizer/scripts/check_docs.py docs
```

## 현재 잔여 구현 게이트

- 공공 API 10종 21개 표본의 HTTP 200·업무 정상 확인, 마이홈 금액 단위·법정동 커버리지·Kakao JS SDK 도메인 등록 등 설계 단계 품질 확인 (`G-1`~`G-4`)
- Spring Boot / MyBatis / Flyway / React SPA / Python FastAPI 구현 (`WAVE-1`~`WAVE-7`)
