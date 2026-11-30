# docs

청년 주거 안심 AI 비서 프로젝트 문서. 현재는 Feature 1·2 담당 범위만 정리돼 있습니다. 문서 규칙은 [CONVENTIONS.md](CONVENTIONS.md).

## 가장 먼저 볼 것

**[설계 리포트 v0.1](feat1-feat2-integration/reports/2026-11-30_v0.1_feat1-2-design/index.html)** (브라우저로 열기, 다이어그램은 인터넷 연결 필요)

## 구조

기능(모듈)마다 폴더를 하나 두고, 그 안에 같은 하위 폴더를 둡니다.

```
docs/
├── CONVENTIONS.md
├── _templates/                    새 문서 템플릿 (결정 로그, API 시트, 화면 정의서, 스키마 등)
├── _skills/                       문서 정리·API 조사 스킬 (docs-organizer, feature-api-discovery)
├── feat1-market-expense/          Feature 1 · 주변 거래 비교 · 월 지출 분석
├── feat2-housing-support/         Feature 2 · 주거지원 매칭 · 최신 정책 관리
└── feat1-feat2-integration/       두 기능에 걸치는 문서와 합본 리포트
    └── (각 폴더 공통)
        ├── README.md              현재 최신 문서 지도
        ├── specs/                 기능 정의·결정 로그·API 카탈로그   YYYY-MM-DD_vX.Y_<slug>.md
        ├── evidence/              조사 근거 (날짜 고정)               YYYY-MM-DD_<slug>.md
        ├── references/            외부 문서·링크
        ├── reports/               시점별 리포트 스냅샷                YYYY-MM-DD_vX.Y_<slug>/
        └── adr/                   설계 결정 기록                      NNNN-<slug>.md
```

## 바로가기

| 보고 싶은 것 | 위치 |
|---|---|
| Feature 1 | [feat1-market-expense/](feat1-market-expense/README.md) |
| Feature 2 | [feat2-housing-support/](feat2-housing-support/README.md) |
| 두 기능의 접점, 통합 결정 | [feat1-feat2-integration/](feat1-feat2-integration/README.md) |
| 동료와 합의할 Feature 3·4 데이터 계약 | [handoff v0.1](feat1-feat2-integration/specs/2026-11-30_v0.1_handoff-to-feat3-4.md) |
| 데이터 필요 목록 (API 조사 완료 기준) | [통합 목록](feat1-feat2-integration/specs/2026-11-30_v0.1_data-need-ledger.md) |
| 기능·화면·컴포넌트·유스케이스 연결표 | [연결표](feat1-feat2-integration/specs/2026-11-30_v0.1_screen-component-map.md) |
| 기능·화면·API·테이블 추적표 | [integration 추적표](feat1-feat2-integration/specs/2026-11-30_v0.1_traceability.md) |
| 스키마 근거 대조표 (ERD 컬럼 출처) | [schema-evidence-map](feat1-feat2-integration/specs/2026-11-30_v0.1_schema-evidence-map.md) |
| 새 문서 템플릿 | [_templates](_templates/README.md) |
| 문서 정리·API 조사 스킬 | [_skills](_skills/README.md) |
| 원본 기획서와 출처 | [references](feat1-feat2-integration/references/README.md) |

## ADR 전체 목록

번호는 폴더와 관계없이 하나의 번호열입니다. 다음 번호는 0005.

| 번호 | 제목 | 위치 | 상태 |
|---|---|---|---|
| 0001 | 모듈러 모놀리스 + Python AI 서비스 | [integration](feat1-feat2-integration/adr/0001-modular-monolith-with-python-ai.md) | draft |
| 0002 | MySQL 기반 Outbox와 폴링 발행 | [feat2](feat2-housing-support/adr/0002-mysql-outbox-polling.md) | draft |
| 0003 | 정책 활성 전환은 게이트 + CAS | [feat2](feat2-housing-support/adr/0003-policy-version-activation-gate.md) | draft |
| 0004 | Redis 보류, 사전 집계 + 로컬 캐시 | [integration](feat1-feat2-integration/adr/0004-defer-redis.md) | draft |

## 아직 없는 것

화면 정의서 상세, 정식 ERD(DDL), 규칙 엔진 상세 설계, API 실측 결과. 순서는 API 활용신청과 샘플 호출(S-1~S-3) → 규칙 엔진 설계 → 화면 정의서 → ERD 확정입니다.
